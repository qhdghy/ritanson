package com.ritanson.service;

import com.ritanson.common.BusinessException;
import com.ritanson.entity.Wallet;
import com.ritanson.repository.WalletRepository;
import jakarta.persistence.OptimisticLockException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WalletService {

    private final WalletRepository walletRepository;

    public WalletService(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    @Transactional
    public void deductCoins(Long userId, long amountCoin) {
        int maxRetry = 3;
        for (int i = 0; i < maxRetry; i++) {
            Wallet wallet = walletRepository.findByUserId(userId)
                    .orElseThrow(() -> new BusinessException(1001, "未登录或钱包不存在"));
            if (wallet.getBalanceCoin() < amountCoin) {
                throw new BusinessException(1005, "余额不足");
            }
            wallet.setBalanceCoin(wallet.getBalanceCoin() - amountCoin);
            wallet.setTotalConsumption(wallet.getTotalConsumption() + amountCoin);
            try {
                walletRepository.saveAndFlush(wallet);
                return;
            } catch (OptimisticLockException e) {
                // retry
            }
        }
        throw new BusinessException(3001, "钱包并发冲突，请重试");
    }

    @Transactional
    public void creditCoins(Long userId, long amountCoin) {
        int maxRetry = 3;
        for (int i = 0; i < maxRetry; i++) {
            Wallet wallet = walletRepository.findByUserId(userId)
                    .orElseThrow(() -> new BusinessException(1001, "未登录或钱包不存在"));
            wallet.setBalanceCoin(wallet.getBalanceCoin() + Math.abs(amountCoin));
            try {
                walletRepository.saveAndFlush(wallet);
                return;
            } catch (OptimisticLockException e) {
                // retry
            }
        }
        throw new BusinessException(3001, "钱包并发冲突，请重试");
    }
}


