package com.ritanson.controller;

import com.ritanson.entity.Banner;
import com.ritanson.entity.HomeImageConfig;
import com.ritanson.repository.HomeImageConfigRepository;
import com.ritanson.service.BannerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/banners")
public class BannerController {
    private final BannerService bannerService;
    private final HomeImageConfigRepository homeImageConfigRepository;

    public BannerController(BannerService bannerService, HomeImageConfigRepository homeImageConfigRepository) {
        this.bannerService = bannerService;
        this.homeImageConfigRepository = homeImageConfigRepository;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        // 优先从home_image_config获取轮播图（carousel类别，已选中的图片）
        try {
            List<HomeImageConfig> carouselConfigs = homeImageConfigRepository.findAllByCategoryAndSelectedOrderBySortOrderAsc("carousel", 1);
            
            if (carouselConfigs != null && !carouselConfigs.isEmpty()) {
                // 使用轮播图配置，但需要验证文件是否存在
                List<Map<String, Object>> banners = new ArrayList<>();
                String projectRoot = System.getProperty("user.dir");
                Path currentPath = Paths.get(projectRoot);
                String assetsBasePath;
                
                // 确定assets基础路径
                if (currentPath.getFileName() != null && currentPath.getFileName().toString().equals("backend")) {
                    assetsBasePath = projectRoot + File.separator + "miniprogram" + File.separator + "assets";
                } else {
                    Path backendPath = currentPath.resolve("backend");
                    if (java.nio.file.Files.exists(backendPath)) {
                        assetsBasePath = backendPath.toString() + File.separator + "miniprogram" + File.separator + "assets";
                    } else {
                        assetsBasePath = projectRoot + File.separator + "miniprogram" + File.separator + "assets";
                    }
                }
                
                for (HomeImageConfig config : carouselConfigs) {
                    String imageUrl = config.getImageUrl();
                    
                    // 验证文件是否存在
                    if (imageUrl != null && imageUrl.startsWith("/assets/")) {
                        // 转换为物理路径
                        String relativePath = imageUrl.substring("/assets/".length());
                        Path filePath = Paths.get(assetsBasePath, relativePath).normalize();
                        File imageFile = filePath.toFile();
                        
                        if (!imageFile.exists() || !imageFile.isFile()) {
                            continue; // 跳过不存在的文件
                        }
                    }
                    
                    Map<String, Object> banner = new HashMap<>();
                    banner.put("id", config.getId());
                    banner.put("imageUrl", config.getImageUrl());
                    banner.put("src", config.getImageUrl()); // 兼容banner-swiper组件
                    banner.put("title", ""); // 轮播图可以没有标题
                    banner.put("linkUrl", ""); // 轮播图可以没有链接
                    banner.put("sortOrder", config.getSortOrder() != null ? config.getSortOrder() : 0);
                    banners.add(banner);
                }
                
                // 如果过滤后还有数据，返回；否则fallback到Banner表
                if (!banners.isEmpty()) {
                    return banners;
                }
            }
            
            // 如果没有轮播图配置，返回Banner表的数据（向后兼容）
            List<Banner> oldBanners = bannerService.listActiveBanners();
            List<Map<String, Object>> banners = new ArrayList<>();
            for (Banner banner : oldBanners) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", banner.getId());
                item.put("imageUrl", banner.getImageUrl());
                item.put("src", banner.getImageUrl());
                item.put("title", banner.getTitle());
                item.put("linkUrl", banner.getLinkUrl());
                item.put("sortOrder", banner.getSortOrder());
                banners.add(item);
            }
            return banners;
        } catch (Exception e) {
            System.err.println("查询轮播图配置异常: " + e.getMessage());
            // 异常时返回Banner表数据
            List<Banner> oldBanners = bannerService.listActiveBanners();
            List<Map<String, Object>> banners = new ArrayList<>();
            for (Banner banner : oldBanners) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", banner.getId());
                item.put("imageUrl", banner.getImageUrl());
                item.put("src", banner.getImageUrl());
                item.put("title", banner.getTitle());
                item.put("linkUrl", banner.getLinkUrl());
                item.put("sortOrder", banner.getSortOrder());
                banners.add(item);
            }
            return banners;
        }
    }
}
