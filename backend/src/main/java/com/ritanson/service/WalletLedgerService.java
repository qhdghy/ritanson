package com.ritanson.service;

import com.ritanson.common.BusinessException;
import com.ritanson.entity.WalletLedger;
import com.ritanson.repository.WalletLedgerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class WalletLedgerService {

    private final WalletLedgerRepository walletLedgerRepository;
    private final WalletService walletService;

    public WalletLedgerService(WalletLedgerRepository walletLedgerRepository, WalletService walletService) {
        this.walletLedgerRepository = walletLedgerRepository;
        this.walletService = walletService;
    }

    public WalletLedger createPending(Long userId, long amount, String orderNo, String type, String remark) {
        WalletLedger wl = new WalletLedger();
        wl.setUserId(userId);
        wl.setChangeAmount(-Math.abs(amount));
        wl.setType(type);
        wl.setOrderNo(orderNo);
        wl.setStatus(0);
        wl.setRemark(remark);
        wl.setCreatedAt(LocalDateTime.now());
        wl.setUpdatedAt(LocalDateTime.now());
        return walletLedgerRepository.save(wl);
    }

    public void confirm(String orderNo, Long orderId) {
        walletLedgerRepository.findByOrderNo(orderNo).ifPresent(wl -> {
            wl.setStatus(1);
            wl.setOrderId(orderId);
            wl.setUpdatedAt(LocalDateTime.now());
            walletLedgerRepository.save(wl);
        });
    }

    @Transactional
    public void refundByOrderNo(String orderNo, String reason) {
        WalletLedger wl = walletLedgerRepository.findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(4001, "流水不存在"));
        // 仅允许已确认(1)状态退款；pending(0)或已回滚(2)均不允许
        if (wl.getStatus() == 2) throw new BusinessException(4002, "流水已回滚");
        if (wl.getStatus() == 0) throw new BusinessException(4003, "流水未确认，无法退款");
        if (wl.getStatus() != 1) throw new BusinessException(4004, "非法状态，不可退款");
        // 退款入账
        walletService.creditCoins(wl.getUserId(), Math.abs(wl.getChangeAmount()));
        // 标记回滚
        wl.setStatus(2);
        wl.setRemark(reason);
        wl.setUpdatedAt(LocalDateTime.now());
        walletLedgerRepository.save(wl);
    }
}


