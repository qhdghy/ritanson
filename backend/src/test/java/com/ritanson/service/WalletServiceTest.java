package com.ritanson.service;

import com.ritanson.common.BusinessException;
import com.ritanson.entity.Wallet;
import com.ritanson.repository.WalletRepository;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Optional;

import static org.mockito.Mockito.*;

class WalletServiceTest {

    private WalletRepository walletRepository;
    private WalletService walletService;

    @BeforeEach
    void setUp() {
        walletRepository = mock(WalletRepository.class);
        walletService = new WalletService(walletRepository);
    }

    @Test
    void deductCoins_insufficientBalance_shouldThrow1005() {
        Wallet wallet = new Wallet();
        wallet.setUserId(1L);
        wallet.setBalanceCoin(50L);
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(wallet));

        BusinessException ex = Assertions.assertThrows(BusinessException.class, () -> walletService.deductCoins(1L, 100L));
        Assertions.assertEquals(1005, ex.getCode());
        verify(walletRepository, never()).saveAndFlush(any());
    }

    @Test
    void deductCoins_success_shouldPersist() {
        Wallet wallet = new Wallet();
        wallet.setUserId(1L);
        wallet.setBalanceCoin(200L);
        wallet.setTotalConsumption(0L);
        when(walletRepository.findByUserId(1L)).thenReturn(Optional.of(wallet));

        walletService.deductCoins(1L, 100L);

        ArgumentCaptor<Wallet> captor = ArgumentCaptor.forClass(Wallet.class);
        verify(walletRepository, atLeastOnce()).saveAndFlush(captor.capture());
        Wallet saved = captor.getValue();
        Assertions.assertEquals(100L, saved.getBalanceCoin());
        Assertions.assertEquals(100L, saved.getTotalConsumption());
    }
}


