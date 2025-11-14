package com.ritanson.service;

import com.ritanson.common.BusinessException;
import com.ritanson.entity.*;
import com.ritanson.repository.*;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DrawServiceTest {

    private PoolRepository poolRepository;
    private PoolPrizeFixedRepository poolPrizeFixedRepository;
    private DrawOrderRepository drawOrderRepository;
    private DrawResultRepository drawResultRepository;
    private WalletService walletService;
    private PoolPrizeProbRepository poolPrizeProbRepository;
    private AuditLogRepository auditLogRepository;
    private WalletLedgerService walletLedgerService;
    private RedisRateLimitService redisRateLimitService;
    private RedisIdempotencyService redisIdempotencyService;
    private RedisInventoryService redisInventoryService;
    private com.ritanson.repository.InventoryRepository inventoryRepository;

    private DrawService drawService;

    @BeforeEach
    void setUp() {
        poolRepository = mock(PoolRepository.class);
        poolPrizeFixedRepository = mock(PoolPrizeFixedRepository.class);
        drawOrderRepository = mock(DrawOrderRepository.class);
        drawResultRepository = mock(DrawResultRepository.class);
        walletService = mock(WalletService.class);
        poolPrizeProbRepository = mock(PoolPrizeProbRepository.class);
        auditLogRepository = mock(AuditLogRepository.class);
        walletLedgerService = mock(WalletLedgerService.class);
        redisRateLimitService = mock(RedisRateLimitService.class);
        redisIdempotencyService = mock(RedisIdempotencyService.class);
        redisInventoryService = mock(RedisInventoryService.class);
        inventoryRepository = mock(com.ritanson.repository.InventoryRepository.class);

        drawService = new DrawService(
                poolRepository,
                poolPrizeFixedRepository,
                drawOrderRepository,
                drawResultRepository,
                walletService,
                poolPrizeProbRepository,
                auditLogRepository,
                walletLedgerService,
                redisRateLimitService,
                redisIdempotencyService,
                redisInventoryService,
                inventoryRepository
        );

        when(drawOrderRepository.countByUserIdAndCreatedAtAfter(anyLong(), any())).thenReturn(0L);
        // rate limits no-op
        doNothing().when(redisRateLimitService).checkBurst(anyLong(), anyLong());
        doNothing().when(redisRateLimitService).checkDailyLimit(anyLong(), anyInt());
        when(drawOrderRepository.save(any())).thenAnswer(inv -> {
            DrawOrder o = inv.getArgument(0);
            o.setId(1L);
            return o;
        });
        when(drawResultRepository.save(any())).thenAnswer(inv -> {
            DrawResult r = inv.getArgument(0);
            r.setId(1L);
            return r;
        });
        when(inventoryRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void createFanfareOrder_success() {
        Pool pool = new Pool();
        pool.setId(1L);
        pool.setType("fanfare");
        when(poolRepository.findById(1L)).thenReturn(Optional.of(pool));

        PoolPrizeFixed fixed = new PoolPrizeFixed();
        fixed.setId(10L);
        fixed.setPoolId(1L);
        fixed.setPrizeId(100L);
        fixed.setGrade("A");
        fixed.setStockLeft(1);
        when(poolPrizeFixedRepository.findAllByPoolIdAndStockLeftGreaterThanOrderByIdAsc(1L, 0))
                .thenReturn(List.of(fixed));
        when(redisInventoryService.getOrInitStock(10L, 1)).thenReturn(1);
        when(redisInventoryService.tryDecrement(10L)).thenReturn(1L);
        when(poolPrizeFixedRepository.decrementStockSafely(10L)).thenReturn(1);

        doNothing().when(walletService).deductCoins(1L, 10L);

        var resp = drawService.createFanfareOrder(1L, 1L, 1, null);
        Assertions.assertNotNull(resp);
        Assertions.assertEquals(1, ((java.util.List<?>) resp.get("results")).size());
        verify(drawResultRepository, atLeastOnce()).save(any(DrawResult.class));
        verify(auditLogRepository, atLeastOnce()).save(any(AuditLog.class));
        verify(inventoryRepository, atLeastOnce()).save(any());
    }

    @Test
    void createFanfareOrder_wrongType_shouldThrow4002() {
        Pool pool = new Pool();
        pool.setId(1L);
        pool.setType("infinite");
        when(poolRepository.findById(1L)).thenReturn(Optional.of(pool));

        BusinessException ex = Assertions.assertThrows(BusinessException.class, () ->
                drawService.createFanfareOrder(3L, 1L, 1, null));
        Assertions.assertEquals(4002, ex.getCode());
    }

    @Test
    void createInfiniteOrder_success() {
        Pool pool = new Pool();
        pool.setId(2L);
        pool.setType("infinite");
        when(poolRepository.findById(2L)).thenReturn(Optional.of(pool));

        PoolPrizeProb p1 = new PoolPrizeProb();
        p1.setId(1L); p1.setPoolId(2L); p1.setPrizeId(201L); p1.setWeight(1); p1.setRarity("epic"); p1.setVersion(1); p1.setIsActive(1);
        PoolPrizeProb p2 = new PoolPrizeProb();
        p2.setId(2L); p2.setPoolId(2L); p2.setPrizeId(202L); p2.setWeight(9); p2.setRarity("common"); p2.setVersion(1); p2.setIsActive(1);
        when(poolPrizeProbRepository.findAllByPoolIdAndIsActiveOrderByIdAsc(2L, 1)).thenReturn(List.of(p1, p2));

        doNothing().when(walletService).deductCoins(2L, 10L);

        var resp = drawService.createInfiniteOrder(2L, 2L, 1, null);
        Assertions.assertNotNull(resp);
        Assertions.assertEquals(1, ((java.util.List<?>) resp.get("results")).size());
        verify(drawResultRepository, atLeastOnce()).save(any(DrawResult.class));
        verify(auditLogRepository, atLeastOnce()).save(any(AuditLog.class));
        verify(inventoryRepository, atLeastOnce()).save(any());
    }

    @Test
    void createInfiniteOrder_wrongType_shouldThrow4002() {
        Pool pool = new Pool();
        pool.setId(2L);
        pool.setType("fanfare");
        when(poolRepository.findById(2L)).thenReturn(Optional.of(pool));
        BusinessException ex = Assertions.assertThrows(BusinessException.class, () ->
                drawService.createInfiniteOrder(1L, 2L, 1, null));
        Assertions.assertEquals(4002, ex.getCode());
    }
}


