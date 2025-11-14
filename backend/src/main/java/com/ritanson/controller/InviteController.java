package com.ritanson.controller;

import com.ritanson.common.UserContext;
import com.ritanson.service.InviteService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/invite")
public class InviteController {

    private final InviteService inviteService;

    public InviteController(InviteService inviteService) {
        this.inviteService = inviteService;
    }

    /**
     * 创建分享（生成邀请码）
     */
    @PostMapping("/share")
    public ResponseEntity<Map<String, Object>> createShare() {
        Long userId = UserContext.getUserId();
        Map<String, Object> result = inviteService.createShare(userId);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("data", result);
        return ResponseEntity.ok(response);
    }

    /**
     * 获取我的邀请列表
     */
    @GetMapping("/my-invites")
    public ResponseEntity<Map<String, Object>> getMyInvites() {
        Long userId = UserContext.getUserId();
        Map<String, Object> result = inviteService.getInviteList(userId);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("data", result);
        return ResponseEntity.ok(response);
    }

    /**
     * 处理邀请登录（由登录接口调用）
     */
    @PostMapping("/handle-login")
    public ResponseEntity<Map<String, Object>> handleInviteeLogin(@RequestBody Map<String, String> body) {
        String inviteCode = body.get("inviteCode");
        Long inviteeId = Long.parseLong(body.get("inviteeId"));
        
        inviteService.handleInviteeLogin(inviteCode, inviteeId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("msg", "处理成功");
        return ResponseEntity.ok(response);
    }
}

