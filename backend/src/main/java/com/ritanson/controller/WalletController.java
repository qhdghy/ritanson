package com.ritanson.controller;

import com.ritanson.common.BusinessException;
import com.ritanson.common.UserContext;
import com.ritanson.entity.Wallet;
import com.ritanson.repository.WalletRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/wallet")
public class WalletController {

    private final WalletRepository walletRepository;

    public WalletController(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    @GetMapping("/balance")
    public ResponseEntity<Map<String, Object>> getBalance() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(1001, "用户未登录");
        }

        Wallet wallet = walletRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(1001, "钱包不存在"));

        return ResponseEntity.ok(Map.of(
                "code", 0,
                "msg", "success",
                "balance", wallet.getBalanceCoin(),
                "totalRecharge", wallet.getTotalRecharge(),
                "totalConsumption", wallet.getTotalConsumption(),
                "points", wallet.getPoints()
        ));
    }
}

