package com.ritanson.controller;

import com.ritanson.common.BusinessException;
import com.ritanson.common.UserContext;
import com.ritanson.entity.Inventory;
import com.ritanson.entity.Prize;
import com.ritanson.entity.RedeemRequest;
import com.ritanson.repository.InventoryRepository;
import com.ritanson.repository.PrizeRepository;
import com.ritanson.repository.RedeemRequestRepository;
import com.ritanson.service.WalletLedgerService;
import com.ritanson.service.WalletService;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/inventory")
public class InventoryController {

    private final InventoryRepository inventoryRepository;
    private final PrizeRepository prizeRepository;
    private final RedeemRequestRepository redeemRequestRepository;
    private final WalletService walletService;
    private final WalletLedgerService walletLedgerService;

    public InventoryController(InventoryRepository inventoryRepository,
                             PrizeRepository prizeRepository,
                             RedeemRequestRepository redeemRequestRepository,
                             WalletService walletService,
                             WalletLedgerService walletLedgerService) {
        this.inventoryRepository = inventoryRepository;
        this.prizeRepository = prizeRepository;
        this.redeemRequestRepository = redeemRequestRepository;
        this.walletService = walletService;
        this.walletLedgerService = walletLedgerService;
    }

    /**
     * 申请发货
     * @param body 包含 resultIds（抽奖结果ID列表）
     */
    @PostMapping("/ship")
    @Transactional
    public ResponseEntity<Map<String, Object>> requestShip(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(1001, "用户未登录");
        }

        @SuppressWarnings("unchecked")
        List<Long> resultIds = (List<Long>) body.get("resultIds");
        if (resultIds == null || resultIds.isEmpty()) {
            throw new BusinessException(4001, "请选择要发货的物品");
        }

        // 1. 验证resultIds属于当前用户，并获取对应的inventory记录
        List<Inventory> inventories = inventoryRepository.findAllBySourceDrawIdIn(resultIds);
        for (Inventory inv : inventories) {
            if (!inv.getUserId().equals(userId)) {
                throw new BusinessException(4002, "无权操作其他用户的物品");
            }
            if (inv.getStatus() != 1) { // 1=库存中
                throw new BusinessException(4003, "所选物品状态异常，无法申请发货");
            }
        }

        // 2. 为每个物品创建发货申请记录
        int count = 0;
        for (Inventory inv : inventories) {
            String requestNo = "REQ" + System.currentTimeMillis() + count;
            
            RedeemRequest request = new RedeemRequest();
            request.setRequestNo(requestNo);
            request.setUserId(userId);
            request.setInventoryId(inv.getId());
            request.setPrizeId(inv.getPrizeId());
            request.setQuantity(inv.getQuantity());
            request.setStatus(0); // 待审核
            request.setCreatedAt(LocalDateTime.now());
            request.setUpdatedAt(LocalDateTime.now());
            redeemRequestRepository.save(request);

            // 3. 更新inventory状态为"申请发放中"
            inv.setStatus(2); // 申请发放中
            inv.setRedeemRequestId(request.getId());
            inventoryRepository.save(inv);
            
            count++;
        }

        return ResponseEntity.ok(Map.of(
                "code", 0,
                "msg", "发货申请已提交",
                "count", count
        ));
    }

    /**
     * 分解物品
     * @param body 包含 resultIds（抽奖结果ID列表）
     */
    @PostMapping("/decompose")
    @Transactional
    public ResponseEntity<Map<String, Object>> decompose(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(1001, "用户未登录");
        }

        @SuppressWarnings("unchecked")
        List<Long> resultIds = (List<Long>) body.get("resultIds");
        if (resultIds == null || resultIds.isEmpty()) {
            throw new BusinessException(4001, "请选择要分解的物品");
        }

        // 1. 验证resultIds属于当前用户，并获取对应的inventory记录
        List<Inventory> inventories = inventoryRepository.findAllBySourceDrawIdIn(resultIds);
        for (Inventory inv : inventories) {
            if (!inv.getUserId().equals(userId)) {
                throw new BusinessException(4002, "无权操作其他用户的物品");
            }
            if (inv.getStatus() != 1) { // 1=库存中
                throw new BusinessException(4003, "所选物品状态异常，无法分解");
            }
        }

        // 2. 根据物品稀有度计算获得的妖气币
        List<Long> prizeIds = inventories.stream()
                .map(Inventory::getPrizeId)
                .distinct()
                .collect(Collectors.toList());
        
        Map<Long, Prize> prizeMap = prizeRepository.findAllById(prizeIds).stream()
                .collect(Collectors.toMap(Prize::getId, p -> p));

        long totalCoinsEarned = 0;
        for (Inventory inv : inventories) {
            Prize prize = prizeMap.get(inv.getPrizeId());
            long coinsPerItem = 10; // 默认值
            
            // 根据稀有度计算分解获得的妖气币
            if (prize != null && prize.getRarity() != null) {
                switch (prize.getRarity().toLowerCase()) {
                    case "legendary":
                        coinsPerItem = 50; // 传说级：50币
                        break;
                    case "epic":
                        coinsPerItem = 30; // 史诗级：30币
                        break;
                    case "rare":
                        coinsPerItem = 15; // 稀有级：15币
                        break;
                    case "common":
                    default:
                        coinsPerItem = 10; // 普通级：10币
                        break;
                }
            }
            totalCoinsEarned += coinsPerItem * inv.getQuantity();
        }

        // 3. 增加钱包余额
        walletService.creditCoins(userId, totalCoinsEarned);

        // 4. 记录钱包流水
        String ledgerNo = "DECOMPOSE" + System.currentTimeMillis();
        walletLedgerService.createPending(userId, totalCoinsEarned, ledgerNo, "decompose", "物品分解");
        walletLedgerService.confirm(ledgerNo, null);

        // 5. 更新inventory状态为已分解
        for (Inventory inv : inventories) {
            inv.setStatus(4); // 已分解
            inv.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(inv);
        }

        return ResponseEntity.ok(Map.of(
                "code", 0,
                "msg", "分解成功",
                "count", inventories.size(),
                "coinsEarned", totalCoinsEarned
        ));
    }
}

