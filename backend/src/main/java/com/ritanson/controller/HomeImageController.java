package com.ritanson.controller;

import com.ritanson.entity.HomeImageConfig;
import com.ritanson.repository.HomeImageConfigRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 首页图片公开接口（小程序使用）
 */
@RestController
@RequestMapping("/home-images")
public class HomeImageController {
    private final HomeImageConfigRepository homeImageConfigRepository;

    public HomeImageController(HomeImageConfigRepository homeImageConfigRepository) {
        this.homeImageConfigRepository = homeImageConfigRepository;
    }

    /**
     * 根据分类获取已选中的图片（小程序公开接口）
     */
    @GetMapping
    public Map<String, Object> getHomeImage(@RequestParam(value = "category", required = false, defaultValue = "carousel") String category) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // 查询该分类下所有已选中的图片（selected=1）
            List<HomeImageConfig> configs = homeImageConfigRepository.findAllByCategoryAndSelectedOrderBySortOrderAsc(category, 1);
            
            if (configs != null && !configs.isEmpty()) {
                // 如果是轮播图（carousel），返回数组
                if ("carousel".equals(category)) {
                    List<Map<String, Object>> images = configs.stream().map(config -> {
                        Map<String, Object> item = new HashMap<>();
                        item.put("id", config.getId());
                        item.put("url", config.getImageUrl());
                        item.put("sortOrder", config.getSortOrder() != null ? config.getSortOrder() : 0);
                        return item;
                    }).collect(Collectors.toList());
                    result.put("code", 0);
                    result.put("data", images);
                    result.put("count", images.size());
                } else {
                    // 其他分类（福利中心、排行榜、一番赏、导航栏背景等）只返回第一张
                    HomeImageConfig config = configs.get(0);
                    Map<String, Object> data = new HashMap<>();
                    data.put("id", config.getId());
                    data.put("url", config.getImageUrl());
                    data.put("sortOrder", config.getSortOrder() != null ? config.getSortOrder() : 0);
                    result.put("code", 0);
                    result.put("data", data);
                }
            } else {
                // 没有找到图片
                result.put("code", 0);
                if ("carousel".equals(category)) {
                    result.put("data", List.of());
                    result.put("count", 0);
                } else {
                    result.put("data", null);
                }
            }
        } catch (Exception e) {
            System.err.println("查询首页图片失败: category=" + category + ", error=" + e.getMessage());
            e.printStackTrace();
            result.put("code", 500);
            result.put("msg", "查询失败: " + e.getMessage());
            if ("carousel".equals(category)) {
                result.put("data", List.of());
                result.put("count", 0);
            } else {
                result.put("data", null);
            }
        }
        
        return result;
    }
}

