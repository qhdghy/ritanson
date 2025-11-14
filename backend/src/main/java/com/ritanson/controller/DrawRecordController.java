package com.ritanson.controller;

import com.ritanson.entity.DrawResult;
import com.ritanson.entity.Prize;
import com.ritanson.repository.DrawResultRepository;
import com.ritanson.repository.PrizeRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/draw")
public class DrawRecordController {

    private final DrawResultRepository drawResultRepository;
    private final PrizeRepository prizeRepository;

    public DrawRecordController(DrawResultRepository drawResultRepository, PrizeRepository prizeRepository) {
        this.drawResultRepository = drawResultRepository;
        this.prizeRepository = prizeRepository;
    }

    /**
     * 获取奖池的最近抽奖记录（用于详情页展示）
     * @param poolId 奖池ID
     * @param limit 返回数量限制
     */
    @GetMapping("/records")
    public ResponseEntity<Map<String, Object>> getRecentRecords(
            @RequestParam(required = false) Long poolId,
            @RequestParam(defaultValue = "10") int limit) {
        
        // 获取最近的抽奖结果
        List<DrawResult> results;
        if (poolId != null) {
            results = drawResultRepository.findTop10ByPoolIdOrderByCreatedAtDesc(poolId);
        } else {
            results = drawResultRepository.findTop10ByOrderByCreatedAtDesc();
        }
        
        // 限制返回数量
        if (results.size() > limit) {
            results = results.subList(0, limit);
        }

        // 获取奖品信息
        List<Long> prizeIds = results.stream()
                .map(DrawResult::getPrizeId)
                .distinct()
                .collect(Collectors.toList());

        final Map<Long, Prize> prizeMap;
        if (!prizeIds.isEmpty()) {
            List<Prize> prizes = prizeRepository.findAllById(prizeIds);
            prizeMap = prizes.stream()
                    .collect(Collectors.toMap(Prize::getId, p -> p));
        } else {
            prizeMap = new HashMap<>();
        }

        final Map<Long, Prize> finalPrizeMap = prizeMap;
        List<Map<String, Object>> items = results.stream().map(result -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", result.getId());
            item.put("userId", result.getUserId());
            item.put("prizeId", result.getPrizeId());
            item.put("createdAt", result.getCreatedAt());
            
            // 格式化时间
            LocalDateTime createdAt = result.getCreatedAt();
            String timeStr = String.format("%02d:%02d", createdAt.getHour(), createdAt.getMinute());
            item.put("time", timeStr);
            
            // 用户显示（简化：使用用户ID的后3位）
            String userDisplay = "用户" + (result.getUserId() % 1000);
            item.put("user", userDisplay);

            // 奖品信息
            Prize prize = finalPrizeMap.get(result.getPrizeId());
            if (prize != null) {
                String prizeDisplay = prize.getName();
                if (result.getGrade() != null) {
                    prizeDisplay = result.getGrade() + "级 " + prizeDisplay;
                } else if (result.getRarity() != null) {
                    prizeDisplay = result.getRarity() + " " + prizeDisplay;
                }
                item.put("prize", prizeDisplay);
            } else {
                item.put("prize", "奖品ID：" + result.getPrizeId());
            }

            // 一番赏特有的编号（如果有）
            if (result.getGrade() != null) {
                // 一番赏可能包含编号信息，这里简化处理
                item.put("number", null);
            }

            return item;
        }).collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("msg", "success");
        response.put("data", items);

        return ResponseEntity.ok(response);
    }
}

