package com.ritanson.controller;

import com.ritanson.common.BusinessException;
import com.ritanson.common.UserContext;
import com.ritanson.entity.RedeemRequest;
import com.ritanson.entity.Prize;
import com.ritanson.repository.RedeemRequestRepository;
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
@RequestMapping("/redeem")
public class RedeemController {

    private final RedeemRequestRepository redeemRequestRepository;
    private final PrizeRepository prizeRepository;

    public RedeemController(RedeemRequestRepository redeemRequestRepository, PrizeRepository prizeRepository) {
        this.redeemRequestRepository = redeemRequestRepository;
        this.prizeRepository = prizeRepository;
    }

    @GetMapping("/records")
    public ResponseEntity<Map<String, Object>> getMyRecords(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(1001, "用户未登录");
        }

        List<RedeemRequest> allRequests = redeemRequestRepository.findAllByUserIdOrderByCreatedAtDesc(userId);
        
        // 手动分页
        int fromIndex = page * size;
        int toIndex = Math.min(fromIndex + size, allRequests.size());
        List<RedeemRequest> requests = fromIndex < allRequests.size() 
                ? allRequests.subList(fromIndex, toIndex)
                : List.of();

        // 获取奖品信息
        List<Long> prizeIds = requests.stream()
                .map(RedeemRequest::getPrizeId)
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
        List<Map<String, Object>> items = requests.stream().map(request -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", request.getId());
            item.put("requestNo", request.getRequestNo());
            item.put("prizeId", request.getPrizeId());
            item.put("quantity", request.getQuantity());
            item.put("status", request.getStatus());
            item.put("createdAt", request.getCreatedAt());
            item.put("reviewedAt", request.getReviewedAt());

            // 状态中文映射
            String statusText = "未知";
            String statusClass = "unknown";
            switch (request.getStatus()) {
                case 0:
                    statusText = "待审核";
                    statusClass = "pending";
                    break;
                case 1:
                    statusText = "审核通过";
                    statusClass = "approved";
                    break;
                case 2:
                    statusText = "审核拒绝";
                    statusClass = "rejected";
                    break;
                case 3:
                    statusText = "已发放";
                    statusClass = "shipped";
                    break;
            }
            item.put("statusText", statusText);
            item.put("statusClass", statusClass);

            // 奖品信息
            Prize prize = finalPrizeMap.get(request.getPrizeId());
            if (prize != null) {
                item.put("item", prize.getName());
                item.put("itemIcon", prize.getIconUrl());
            } else {
                item.put("item", "奖品ID：" + request.getPrizeId());
                item.put("itemIcon", "");
            }

            return item;
        }).collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("msg", "success");
        response.put("data", items);
        response.put("page", page);
        response.put("size", size);
        response.put("total", allRequests.size());
        response.put("totalPages", (allRequests.size() + size - 1) / size);

        return ResponseEntity.ok(response);
    }
}

