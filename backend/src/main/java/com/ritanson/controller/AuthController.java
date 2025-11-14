package com.ritanson.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
public class AuthController {

    /**
     * 微信登录（简化版）
     * 实际生产环境需要：
     * 1. 使用code调用微信API获取openId
     * 2. 根据openId查找或创建用户
     * 3. 生成JWT token
     * 
     * 当前简化实现：根据code生成固定的userId用于开发测试
     */
    @PostMapping("/login/wechat")
    public ResponseEntity<Map<String, Object>> wechatLogin(@RequestBody Map<String, Object> body) {
        String code = (String) body.get("code");
        if (code == null || code.isEmpty()) {
            throw new com.ritanson.common.BusinessException(4001, "缺少code参数");
        }

        // 简化实现：根据code的hash生成userId（开发测试用）
        // 实际应该调用微信API: https://api.weixin.qq.com/sns/jscode2session
        long userId = Math.abs(code.hashCode() % 10000) + 1; // 生成1-10000之间的userId
        
        // 生成简单的token（实际应该使用JWT）
        String token = UUID.randomUUID().toString();

        Map<String, Object> user = new HashMap<>();
        user.put("id", userId);
        user.put("nickname", "用户" + userId);
        user.put("avatar", "");
        user.put("level", 1);

        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("msg", "success");
        response.put("token", token);
        response.put("user", user);
        response.put("userId", userId);

        return ResponseEntity.ok(response);
    }

    /**
     * 刷新Token（占位）
     */
    @PostMapping("/refresh")
    public ResponseEntity<Map<String, Object>> refreshToken(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        // TODO: 验证refresh token并生成新的access token
        String newToken = UUID.randomUUID().toString();
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("msg", "success");
        response.put("token", newToken);

        return ResponseEntity.ok(response);
    }
}

