package com.ritanson.controller;

import com.ritanson.common.BusinessException;
import com.ritanson.common.UserContext;
import com.ritanson.entity.DrawResult;
import com.ritanson.entity.Prize;
import com.ritanson.repository.DrawResultRepository;
import com.ritanson.repository.PrizeRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/draw")
public class DrawResultController {

    private final DrawResultRepository drawResultRepository;
    private final PrizeRepository prizeRepository;

    public DrawResultController(DrawResultRepository drawResultRepository, PrizeRepository prizeRepository) {
        this.drawResultRepository = drawResultRepository;
        this.prizeRepository = prizeRepository;
    }

    @GetMapping("/results")
    public ResponseEntity<Map<String, Object>> getMyResults(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(1001, "用户未登录");
        }

        // 使用简单查询方法
        List<DrawResult> allResults = drawResultRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        
        // 手动分页
        int fromIndex = page * size;
        int toIndex = Math.min(fromIndex + size, allResults.size());
        List<DrawResult> results = fromIndex < allResults.size() 
                ? allResults.subList(fromIndex, toIndex)
                : List.of();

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
            item.put("orderId", result.getOrderId());
            item.put("poolId", result.getPoolId());
            item.put("prizeId", result.getPrizeId());
            item.put("grade", result.getGrade());
            item.put("rarity", result.getRarity());
            item.put("createdAt", result.getCreatedAt());

            Prize prize = finalPrizeMap.get(result.getPrizeId());
            if (prize != null) {
                item.put("title", prize.getName());
                item.put("image", prize.getIconUrl());
                item.put("quality", result.getGrade() != null ? result.getGrade() : result.getRarity());
            } else {
                item.put("title", "奖品ID：" + result.getPrizeId());
                item.put("image", "");
                item.put("quality", result.getGrade() != null ? result.getGrade() : result.getRarity());
            }

            return item;
        }).collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("msg", "success");
        response.put("data", items);
        response.put("page", page);
        response.put("size", size);
        response.put("total", allResults.size());
        response.put("totalPages", (allResults.size() + size - 1) / size);

        return ResponseEntity.ok(response);
    }
}

