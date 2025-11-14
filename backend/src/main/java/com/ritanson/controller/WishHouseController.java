package com.ritanson.controller;

import com.ritanson.entity.WishHouse;
import com.ritanson.entity.WishHousePrize;
import com.ritanson.entity.Prize;
import com.ritanson.repository.WishHouseRepository;
import com.ritanson.repository.WishHousePrizeRepository;
import com.ritanson.repository.PrizeRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/wish")
public class WishHouseController {

    private final WishHouseRepository wishHouseRepository;
    private final WishHousePrizeRepository wishHousePrizeRepository;
    private final PrizeRepository prizeRepository;

    public WishHouseController(WishHouseRepository wishHouseRepository,
                               WishHousePrizeRepository wishHousePrizeRepository,
                               PrizeRepository prizeRepository) {
        this.wishHouseRepository = wishHouseRepository;
        this.wishHousePrizeRepository = wishHousePrizeRepository;
        this.prizeRepository = prizeRepository;
    }

    @GetMapping("/houses")
    public ResponseEntity<Map<String, Object>> getHouses() {
        // 获取进行中和已结束的赏屋（排除已关闭的）
        List<WishHouse> houses = wishHouseRepository.findAllByStatusInOrderByCreatedAtDesc(List.of(1, 2));

        List<Map<String, Object>> items = houses.stream().map(house -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", house.getId());
            item.put("title", house.getTitle());
            item.put("tier", house.getTier());
            item.put("cover", house.getCoverImage());
            item.put("people", house.getParticipationCount());
            item.put("status", house.getStatus());
            
            // 格式化规则显示
            String rule = "";
            if (house.getConditionType() != null && house.getConditionType().contains("revenue")) {
                String value = house.getConditionValue() != null ? house.getConditionValue() : "";
                if (value.contains("1000")) {
                    rule = "满50人开奖";
                } else if (value.contains("3000")) {
                    rule = "满100人或20:00开奖";
                } else if (value.contains("5000")) {
                    rule = "满200人开奖";
                } else {
                    rule = value;
                }
            } else if (house.getEndTime() != null) {
                rule = "指定时间开奖";
            } else {
                rule = "满" + (house.getParticipationCount() + 1) + "人开奖";
            }
            item.put("rule", rule);
            
            return item;
        }).collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("msg", "success");
        response.put("data", items);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/houses/{id}")
    public ResponseEntity<Map<String, Object>> getHouseDetail(@PathVariable Long id) {
        WishHouse house = wishHouseRepository.findById(id)
                .orElseThrow(() -> new com.ritanson.common.BusinessException(2001, "赏屋不存在"));

        Map<String, Object> detail = new HashMap<>();
        detail.put("id", house.getId());
        detail.put("title", house.getTitle());
        detail.put("tier", house.getTier());
        detail.put("description", house.getDescription());
        detail.put("cover", house.getCoverImage());
        detail.put("people", house.getParticipationCount());
        detail.put("status", house.getStatus());
        detail.put("startTime", house.getStartTime());
        detail.put("endTime", house.getEndTime());

        // 格式化规则
        String rule = "";
        if (house.getConditionType() != null && house.getConditionType().contains("revenue")) {
            String value = house.getConditionValue() != null ? house.getConditionValue() : "";
            if (value.contains("1000")) {
                rule = "满50人开奖";
            } else if (value.contains("3000")) {
                rule = "满100人或20:00开奖";
            } else if (value.contains("5000")) {
                rule = "满200人开奖";
            } else {
                rule = value;
            }
        } else if (house.getEndTime() != null) {
            rule = "指定时间开奖：" + house.getEndTime();
        } else {
            rule = "满" + (house.getParticipationCount() + 1) + "人开奖";
        }
        detail.put("rule", rule);

        // 加载奖品列表
        List<WishHousePrize> housePrizes = wishHousePrizeRepository.findAllByHouseIdOrderBySortOrderAsc(id);
        List<Long> prizeIds = housePrizes.stream()
                .map(WishHousePrize::getPrizeId)
                .distinct()
                .collect(Collectors.toList());

        List<Map<String, Object>> prizes = new java.util.ArrayList<>();
        if (!prizeIds.isEmpty()) {
            List<Prize> prizeList = prizeRepository.findAllById(prizeIds);
            java.util.Map<Long, Prize> prizeMap = prizeList.stream()
                    .collect(Collectors.toMap(Prize::getId, p -> p));
            
            for (WishHousePrize hp : housePrizes) {
                Prize prize = prizeMap.get(hp.getPrizeId());
                if (prize != null) {
                    Map<String, Object> prizeItem = new HashMap<>();
                    prizeItem.put("id", prize.getId());
                    prizeItem.put("name", prize.getName());
                    prizeItem.put("iconUrl", prize.getIconUrl());
                    prizeItem.put("rarity", prize.getRarity());
                    prizeItem.put("weightOrStock", hp.getWeightOrStock());
                    prizeItem.put("sortOrder", hp.getSortOrder());
                    prizes.add(prizeItem);
                }
            }
        }
        detail.put("prizes", prizes);

        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("msg", "success");
        response.put("data", detail);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/participate")
    public ResponseEntity<Map<String, Object>> participate(@RequestBody Map<String, Object> body) {
        Long userId = com.ritanson.common.UserContext.getUserId();
        if (userId == null) {
            throw new com.ritanson.common.BusinessException(1001, "用户未登录");
        }

        Long houseId = null;
        Object houseIdObj = body.get("houseId");
        if (houseIdObj instanceof Number) {
            houseId = ((Number) houseIdObj).longValue();
        } else if (houseIdObj instanceof String) {
            try {
                houseId = Long.parseLong((String) houseIdObj);
            } catch (NumberFormatException e) {
                throw new com.ritanson.common.BusinessException(4001, "赏屋ID无效");
            }
        }

        if (houseId == null) {
            throw new com.ritanson.common.BusinessException(4001, "缺少赏屋ID");
        }

        WishHouse house = wishHouseRepository.findById(houseId)
                .orElseThrow(() -> new com.ritanson.common.BusinessException(2001, "赏屋不存在"));

        if (house.getStatus() != 1) {
            throw new com.ritanson.common.BusinessException(2002, "赏屋未开启");
        }

        // TODO: 实现参与逻辑
        // 1. 检查用户是否已参与（wish_participation 表）
        // 2. 记录参与记录
        // 3. 增加参与人数
        // 4. 检查是否满足开奖条件（人数/时间）
        // 5. 如果满足，触发开奖流程

        // 占位实现：增加参与人数
        house.setParticipationCount(house.getParticipationCount() + 1);
        wishHouseRepository.save(house);

        return ResponseEntity.ok(Map.of(
                "code", 0,
                "msg", "参与成功",
                "houseId", houseId,
                "participationCount", house.getParticipationCount()
        ));
    }
}

