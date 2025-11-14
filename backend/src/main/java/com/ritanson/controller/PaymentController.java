package com.ritanson.controller;

import com.ritanson.common.BusinessException;
import com.ritanson.common.UserContext;
import com.ritanson.entity.RechargeOrder;
import com.ritanson.repository.RechargeOrderRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/payment")
public class PaymentController {

    private final RechargeOrderRepository rechargeOrderRepository;

    public PaymentController(RechargeOrderRepository rechargeOrderRepository) {
        this.rechargeOrderRepository = rechargeOrderRepository;
    }

    @PostMapping("/recharge")
    @Transactional
    public ResponseEntity<Map<String, Object>> recharge(@RequestBody Map<String, Object> body) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(1001, "用户未登录");
        }
        
        Integer amount = (Integer) body.get("amount");
        if (amount == null || amount <= 0) {
            throw new BusinessException(2001, "充值金额无效");
        }
        
        // 生成订单号
        String orderNo = "R" + System.currentTimeMillis();
        
        // 创建充值订单记录
        RechargeOrder order = new RechargeOrder();
        order.setOrderNo(orderNo);
        order.setUserId(userId);
        order.setAmount(amount.longValue() * 100); // 转换为分
        order.setCoins(amount.longValue()); // 1元 = 1币
        order.setPayType("wxpay");
        order.setStatus(0); // 待支付
        order.setCreatedAt(java.time.LocalDateTime.now());
        order.setUpdatedAt(java.time.LocalDateTime.now());
        rechargeOrderRepository.save(order);
        
        // TODO: 调用微信支付统一下单API，获取 paymentParams
        // 当前占位：返回订单信息，实际应返回微信支付参数供前端调用支付
        
        return ResponseEntity.ok(Map.of(
                "code", 0,
                "msg", "success",
                "orderNo", orderNo,
                "amount", amount,
                "coins", amount, // 1元 = 1币
                "paymentParams", null // 占位：实际应返回微信支付参数
        ));
    }

    @PostMapping("/notify")
    public ResponseEntity<String> payNotify(@RequestBody String notifyData) {
        // TODO: 处理微信支付回调
        // 1. 验证签名
        // 2. 更新订单状态
        // 3. 增加钱包余额
        // 4. 记录钱包流水
        return ResponseEntity.ok("<xml><return_code><![CDATA[SUCCESS]]></return_code></xml>");
    }
}

