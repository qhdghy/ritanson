package com.ritanson.controller;

import com.ritanson.common.UserContext;
import com.ritanson.service.DrawService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/draw")
public class DrawController {

    private final DrawService drawService;

    public DrawController(DrawService drawService) {
        this.drawService = drawService;
    }

    @PostMapping("/orders")
    public ResponseEntity<?> createOrder(@RequestBody CreateDrawOrderDto dto) {
        Long userId = UserContext.getUserId();
        if ("fanfare".equalsIgnoreCase(dto.getMode())) {
            Map<String, Object> resp = drawService.createFanfareOrder(
                    userId,
                    dto.getPoolId(),
                    dto.getCount() != null ? dto.getCount() : 1,
                    dto.getIdempotencyKey()
            );
            if (resp == null) {
                resp = drawService.createFanfareOrder(
                        userId,
                        dto.getPoolId(),
                        dto.getCount() != null ? dto.getCount() : 1,
                        dto.getIdempotencyKey()
                );
            }
            return ResponseEntity.ok(resp);
        }
        if ("infinite".equalsIgnoreCase(dto.getMode())) {
            Map<String, Object> resp = drawService.createInfiniteOrder(
                    userId,
                    dto.getPoolId(),
                    dto.getCount() != null ? dto.getCount() : 1,
                    dto.getIdempotencyKey()
            );
            if (resp == null) {
                resp = drawService.createInfiniteOrder(
                        userId,
                        dto.getPoolId(),
                        dto.getCount() != null ? dto.getCount() : 1,
                        dto.getIdempotencyKey()
                );
            }
            return ResponseEntity.ok(resp);
        }
        return ResponseEntity.badRequest().body(Map.of("code", 4003, "msg", "暂不支持的抽奖模式"));
    }

    public static class CreateDrawOrderDto {
        private Long poolId;
        private String mode; // fanfare | infinite
        private Integer count; // 随机数量
        private int[] numbers; // 指定编号（fanfare）
        private String idempotencyKey; // 幂等键（可选）

        public Long getPoolId() { return poolId; }
        public void setPoolId(Long poolId) { this.poolId = poolId; }
        public String getMode() { return mode; }
        public void setMode(String mode) { this.mode = mode; }
        public Integer getCount() { return count; }
        public void setCount(Integer count) { this.count = count; }
        public int[] getNumbers() { return numbers; }
        public void setNumbers(int[] numbers) { this.numbers = numbers; }
        public String getIdempotencyKey() { return idempotencyKey; }
        public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    }
}
