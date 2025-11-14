package com.ritanson.controller;

import com.ritanson.common.UserContext;
import com.ritanson.service.WelfareService;
import com.ritanson.entity.WelfareActivity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/welfare")
public class WelfareController {

    private final WelfareService welfareService;

    public WelfareController(WelfareService welfareService) {
        this.welfareService = welfareService;
    }

    /**
     * 获取所有进行中的福利活动列表
     */
    @GetMapping("/activities")
    public ResponseEntity<Map<String, Object>> getActivities() {
        List<WelfareActivity> activities = welfareService.getActiveActivities();
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("data", activities);
        result.put("count", activities.size());
        return ResponseEntity.ok(result);
    }

    /**
     * 获取福利活动详情
     */
    @GetMapping("/activities/{id}")
    public ResponseEntity<Map<String, Object>> getActivityDetail(@PathVariable Long id) {
        Map<String, Object> detail = welfareService.getActivityDetail(id);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("data", detail);
        return ResponseEntity.ok(result);
    }

    /**
     * 检查是否可以参与活动
     */
    @GetMapping("/activities/{id}/can-participate")
    public ResponseEntity<Map<String, Object>> canParticipate(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        boolean can = welfareService.canParticipate(userId, id);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("data", Map.of("canParticipate", can));
        return ResponseEntity.ok(result);
    }

    /**
     * 参与福利活动
     */
    @PostMapping("/activities/{id}/participate")
    public ResponseEntity<Map<String, Object>> participate(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        Map<String, Object> result = welfareService.participate(userId, id);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("data", result);
        return ResponseEntity.ok(response);
    }
}

