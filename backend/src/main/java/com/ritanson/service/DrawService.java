package com.ritanson.service;

import com.ritanson.common.BusinessException;
import com.ritanson.entity.DrawOrder;
import com.ritanson.entity.DrawResult;
import com.ritanson.entity.Pool;
import com.ritanson.entity.PoolPrizeFixed;
import com.ritanson.repository.DrawOrderRepository;
import com.ritanson.repository.DrawResultRepository;
import com.ritanson.repository.PoolPrizeFixedRepository;
import com.ritanson.entity.PoolPrizeProb;
import com.ritanson.repository.PoolPrizeProbRepository;
import com.ritanson.repository.PoolRepository;
import com.ritanson.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class DrawService {

    private final PoolRepository poolRepository;
    private final PoolPrizeFixedRepository poolPrizeFixedRepository;
    private final DrawOrderRepository drawOrderRepository;
    private final DrawResultRepository drawResultRepository;
    private final WalletService walletService;
    private final PoolPrizeProbRepository poolPrizeProbRepository;
    private final WalletLedgerService walletLedgerService;
    private final AuditLogRepository auditLogRepository;
    private final RedisRateLimitService redisRateLimitService;
    private final RedisIdempotencyService redisIdempotencyService;
    private final com.ritanson.repository.InventoryRepository inventoryRepository;
    private final RedisInventoryService redisInventoryService;

    public DrawService(PoolRepository poolRepository,
                       PoolPrizeFixedRepository poolPrizeFixedRepository,
                       DrawOrderRepository drawOrderRepository,
                       DrawResultRepository drawResultRepository,
                       WalletService walletService,
                       PoolPrizeProbRepository poolPrizeProbRepository,
                       AuditLogRepository auditLogRepository,
                       WalletLedgerService walletLedgerService,
                       RedisRateLimitService redisRateLimitService,
                       RedisIdempotencyService redisIdempotencyService,
                       RedisInventoryService redisInventoryService,
                       com.ritanson.repository.InventoryRepository inventoryRepository) {
        this.poolRepository = poolRepository;
        this.poolPrizeFixedRepository = poolPrizeFixedRepository;
        this.drawOrderRepository = drawOrderRepository;
        this.drawResultRepository = drawResultRepository;
        this.walletService = walletService;
        this.poolPrizeProbRepository = poolPrizeProbRepository;
        this.auditLogRepository = auditLogRepository;
        this.walletLedgerService = walletLedgerService;
        this.redisRateLimitService = redisRateLimitService;
        this.redisIdempotencyService = redisIdempotencyService;
        this.redisInventoryService = redisInventoryService;
        this.inventoryRepository = inventoryRepository;
    }

    private static final int DAILY_DRAW_LIMIT = 1000;
    private void checkRateLimit(Long userId) { redisRateLimitService.checkBurst(userId, 300); }
    private void checkDailyLimit(Long userId) { redisRateLimitService.checkDailyLimit(userId, DAILY_DRAW_LIMIT); }

    @Transactional
    public Map<String, Object> createFanfareOrder(Long userId, Long poolId, int count, String idempotencyKey) {
        Pool pool = poolRepository.findById(poolId).orElseThrow(() -> new BusinessException(2001, "奖池不存在"));
        if (!"fanfare".equalsIgnoreCase(pool.getType())) {
            throw new BusinessException(4002, "奖池类型错误，应为一番赏");
        }
        // 类型校验通过后再做限频/日上限，避免用例之间互相影响
        checkRateLimit(userId);
        checkDailyLimit(userId);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            // Redis 幂等防抖：2 分钟内相同键仅处理一次
            redisIdempotencyService.tryAcquire("idem:draw:" + idempotencyKey, 120_000);
            return drawOrderRepository.findByIdempotencyKey(idempotencyKey)
                    .map(existing -> {
                        List<DrawResult> existingResults = drawResultRepository.findAllByOrderId(existing.getId());
                        List<Map<String, Object>> items = new ArrayList<>();
                        for (DrawResult r : existingResults) {
                            Map<String, Object> it = new HashMap<>();
                            it.put("prize_id", r.getPrizeId());
                            it.put("grade", r.getGrade());
                            items.add(it);
                        }
                        Map<String, Object> resp = new HashMap<>();
                        resp.put("order_no", existing.getOrderNo());
                        resp.put("results", items);
                        resp.put("success", items.size());
                        return resp;
                    })
                    .orElse(null);
        }

        String orderNo = generateOrderNo();
        long amountCoin = count * 1L; // 1 抽 = 1 妖气币（按1:1汇率）
        // 先创建钱包扣费流水（待确认），再扣费
        walletLedgerService.createPending(userId, amountCoin, orderNo, "draw", "fanfare");
        // 扣费（事务内），不足将抛错回滚
        walletService.deductCoins(userId, amountCoin);

        DrawOrder order = new DrawOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setPoolId(poolId);
        order.setDrawType("fanfare");
        order.setDrawCount(count);
        order.setAmountCoin(amountCoin); // 1 抽 = 1 妖气币（按1:1汇率）
        order.setStatus(1);
        order.setIdempotencyKey(idempotencyKey);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        drawOrderRepository.save(order);

        // 确认钱包流水
        walletLedgerService.confirm(orderNo, order.getId());

        // 审计日志
        com.ritanson.entity.AuditLog log = new com.ritanson.entity.AuditLog();
        log.setUserId(userId);
        log.setAction("DRAW_ORDER_CREATE");
        log.setEntity("draw_order");
        log.setEntityId(order.getId());
        log.setAfterData("{\"order_no\":\"" + orderNo + "\",\"type\":\"fanfare\"}");
        log.setCreatedAt(LocalDateTime.now());
        auditLogRepository.save(log);

        List<Map<String, Object>> results = new ArrayList<>();
        int success = 0;
        for (int i = 0; i < count; i++) {
            List<PoolPrizeFixed> availables = poolPrizeFixedRepository
                    .findAllByPoolIdAndStockLeftGreaterThanOrderByIdAsc(poolId, 0);
            if (availables.isEmpty()) break;

            // 使用 Redis 库存计算权重
            int totalLeft = 0;
            Map<Long, Integer> idToLeft = new HashMap<>();
            for (PoolPrizeFixed it : availables) {
                int left = redisInventoryService.getOrInitStock(it.getId(), it.getStockLeft());
                if (left > 0) {
                    idToLeft.put(it.getId(), left);
                    totalLeft += left;
                }
            }
            if (totalLeft <= 0) break;

            int rnd = new Random().nextInt(totalLeft) + 1;
            PoolPrizeFixed picked = null;
            int acc = 0;
            for (PoolPrizeFixed it : availables) {
                Integer left = idToLeft.get(it.getId());
                if (left == null || left <= 0) continue;
                acc += left;
                if (rnd <= acc) { picked = it; break; }
            }
            if (picked == null) break;

            long redisAfter = redisInventoryService.tryDecrement(picked.getId());
            if (redisAfter == 0L || redisAfter == -1L) { i--; continue; }

            int updated = poolPrizeFixedRepository.decrementStockSafely(picked.getId());
            if (updated == 0) {
                // DB 扣减失败，回滚 Redis
                redisInventoryService.increment(picked.getId());
                i--;
                continue;
            }

            DrawResult dr = new DrawResult();
            dr.setOrderId(order.getId());
            dr.setUserId(userId);
            dr.setPoolId(poolId);
            dr.setPrizeId(picked.getPrizeId());
            dr.setGrade(picked.getGrade());
            dr.setCreatedAt(LocalDateTime.now());
            drawResultRepository.save(dr);
            
            // 创建库存记录
            com.ritanson.entity.Inventory inv = new com.ritanson.entity.Inventory();
            inv.setUserId(userId);
            inv.setPrizeId(picked.getPrizeId());
            inv.setSourceOrderId(order.getId());
            inv.setSourceDrawId(dr.getId());
            inv.setQuantity(1);
            inv.setStatus(1); // 库存中
            inv.setCreatedAt(LocalDateTime.now());
            inv.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(inv);

            Map<String, Object> item = new HashMap<>();
            item.put("prize_id", picked.getPrizeId());
            item.put("grade", picked.getGrade());
            results.add(item);
            success++;
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("order_no", orderNo);
        resp.put("results", results);
        resp.put("success", success);
        return resp;
    }

    private String generateOrderNo() {
        return "D" + System.currentTimeMillis();
    }

    @Transactional
    public Map<String, Object> createInfiniteOrder(Long userId, Long poolId, int count, String idempotencyKey) {
        Pool pool = poolRepository.findById(poolId).orElseThrow(() -> new BusinessException(2001, "奖池不存在"));
        if (!"infinite".equalsIgnoreCase(pool.getType())) {
            throw new BusinessException(4002, "奖池类型错误，应为无限赏");
        }
        checkRateLimit(userId);
        checkDailyLimit(userId);

        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            redisIdempotencyService.tryAcquire("idem:draw:" + idempotencyKey, 120_000);
            return drawOrderRepository.findByIdempotencyKey(idempotencyKey)
                    .map(existing -> {
                        List<DrawResult> existingResults = drawResultRepository.findAllByOrderId(existing.getId());
                        List<Map<String, Object>> items = new ArrayList<>();
                        for (DrawResult r : existingResults) {
                            Map<String, Object> it = new HashMap<>();
                            it.put("prize_id", r.getPrizeId());
                            it.put("rarity", r.getRarity());
                            items.add(it);
                        }
                        Map<String, Object> resp = new HashMap<>();
                        resp.put("order_no", existing.getOrderNo());
                        resp.put("results", items);
                        resp.put("success", items.size());
                        return resp;
                    })
                    .orElse(null);
        }

        List<PoolPrizeProb> probs = poolPrizeProbRepository.findAllByPoolIdAndIsActiveOrderByIdAsc(poolId, 1);
        if (probs.isEmpty()) {
            throw new BusinessException(2002, "奖池未开启或未配置概率");
        }

        String orderNo = generateOrderNo();
        long amountCoin = count * 1L; // 1 抽 = 1 妖气币（按1:1汇率）
        walletLedgerService.createPending(userId, amountCoin, orderNo, "draw", "infinite");
        walletService.deductCoins(userId, amountCoin);

        DrawOrder order = new DrawOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setPoolId(poolId);
        order.setDrawType("infinite");
        order.setDrawCount(count);
        order.setAmountCoin(amountCoin);
        order.setStatus(1);
        order.setIdempotencyKey(idempotencyKey);
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        drawOrderRepository.save(order);

        // 确认钱包流水
        walletLedgerService.confirm(orderNo, order.getId());

        // 审计日志
        com.ritanson.entity.AuditLog log = new com.ritanson.entity.AuditLog();
        log.setUserId(userId);
        log.setAction("DRAW_ORDER_CREATE");
        log.setEntity("draw_order");
        log.setEntityId(order.getId());
        log.setAfterData("{\"order_no\":\"" + orderNo + "\",\"type\":\"infinite\"}");
        log.setCreatedAt(LocalDateTime.now());
        auditLogRepository.save(log);

        int totalWeight = probs.stream().mapToInt(PoolPrizeProb::getWeight).sum();
        Random random = new Random();

        List<Map<String, Object>> results = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            int rnd = random.nextInt(totalWeight) + 1;
            PoolPrizeProb picked = null;
            int acc = 0;
            for (PoolPrizeProb p : probs) { acc += p.getWeight(); if (rnd <= acc) { picked = p; break; } }
            if (picked == null) { continue; }

            DrawResult dr = new DrawResult();
            dr.setOrderId(order.getId());
            dr.setUserId(userId);
            dr.setPoolId(poolId);
            dr.setPrizeId(picked.getPrizeId());
            dr.setRarity(picked.getRarity());
            dr.setCreatedAt(LocalDateTime.now());
            drawResultRepository.save(dr);
            
            // 创建库存记录
            com.ritanson.entity.Inventory inv = new com.ritanson.entity.Inventory();
            inv.setUserId(userId);
            inv.setPrizeId(picked.getPrizeId());
            inv.setSourceOrderId(order.getId());
            inv.setSourceDrawId(dr.getId());
            inv.setQuantity(1);
            inv.setStatus(1); // 库存中
            inv.setCreatedAt(LocalDateTime.now());
            inv.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(inv);

            Map<String, Object> item = new HashMap<>();
            item.put("prize_id", picked.getPrizeId());
            item.put("rarity", picked.getRarity());
            results.add(item);
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("order_no", orderNo);
        resp.put("results", results);
        resp.put("success", results.size());
        return resp;
    }
}


