package com.ritanson.controller;

import com.ritanson.entity.WelfareMallItem;
import com.ritanson.repository.WelfareMallItemRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/welfare-mall")
public class WelfareMallController {

    private final WelfareMallItemRepository mallItemRepository;

    public WelfareMallController(WelfareMallItemRepository mallItemRepository) {
        this.mallItemRepository = mallItemRepository;
    }

    /**
     * 获取福利商城商品列表
     */
    @GetMapping("/items")
    public ResponseEntity<Map<String, Object>> getItems() {
        List<WelfareMallItem> items = mallItemRepository.findByStatusOrderBySortOrderAsc(1);
        Map<String, Object> result = new HashMap<>();
        result.put("code", 0);
        result.put("data", items);
        result.put("count", items.size());
        return ResponseEntity.ok(result);
    }

    /**
     * 获取商品详情
     */
    @GetMapping("/items/{id}")
    public ResponseEntity<Map<String, Object>> getItemDetail(@PathVariable Long id) {
        WelfareMallItem item = mallItemRepository.findById(id)
                .orElse(null);
        Map<String, Object> result = new HashMap<>();
        if (item != null) {
            result.put("code", 0);
            result.put("data", item);
        } else {
            result.put("code", 4001);
            result.put("msg", "商品不存在");
        }
        return ResponseEntity.ok(result);
    }
}

