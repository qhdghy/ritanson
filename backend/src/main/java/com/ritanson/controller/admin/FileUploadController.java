package com.ritanson.controller.admin;

import com.ritanson.entity.HomeImageConfig;
import com.ritanson.repository.HomeImageConfigRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/admin/images")
public class FileUploadController {

    private final String uploadRoot;
    private final String homeImagePath;
    private final HomeImageConfigRepository configRepository;

    // 图片分类定义
    private static final Map<String, String> CATEGORY_LABELS = new HashMap<>() {{
        put("carousel", "轮播区");
        put("welfare", "福利中心");
        put("rank", "排行榜");
        put("fanfare", "一番赏");
        put("nav_background", "导航栏背景");
        put("nav_home_1", "导航-首页1");
        put("nav_home_2", "导航-首页2");
        put("nav_fanfare_1", "导航一番赏1");
        put("nav_fanfare_2", "导航一番赏2");
        put("nav_infinite_1", "导航一无限赏1");
        put("nav_infinite_2", "导航一无限赏2");
        put("nav_mine_1", "导航一我的1");
        put("nav_mine_2", "导航一我的2");
    }};
    
    // 图片分类尺寸和文件大小要求
    // 按照首页布局比例计算：
    // - 轮图区：42% 屏幕高度（约560rpx，换算为750×560px）
    // - 福利中心/排行榜：22% 屏幕高度（约293rpx，单侧约367×293px）
    // - 一番赏：22% 屏幕高度（约293rpx，换算为750×293px）
    // - 导航栏背景：120rpx 高度（换算为750×120px @2x），按钮图标叠加在背景上
    // - 导航按钮图标：81×81px（@2x），透明PNG格式，叠加在导航栏背景上
    private static final Map<String, Map<String, String>> CATEGORY_REQUIREMENTS = new HashMap<>() {{
        put("carousel", new HashMap<>() {{
            put("size", "750×560px");
            put("fileSize", "建议 < 500KB");
            put("format", "JPG/PNG");
            put("desc", "轮播图区域（约42%屏幕高度），横向比例 1.34:1");
        }});
        put("welfare", new HashMap<>() {{
            put("size", "367×293px");
            put("fileSize", "建议 < 150KB");
            put("format", "PNG（透明背景）");
            put("desc", "福利中心图标（约22%屏幕高度，左侧）");
        }});
        put("rank", new HashMap<>() {{
            put("size", "367×293px");
            put("fileSize", "建议 < 150KB");
            put("format", "PNG（透明背景）");
            put("desc", "排行榜图标（约22%屏幕高度，右侧）");
        }});
        put("fanfare", new HashMap<>() {{
            put("size", "750×293px");
            put("fileSize", "建议 < 300KB");
            put("format", "JPG/PNG");
            put("desc", "一番赏展示图（约22%屏幕高度），横向比例 2.56:1");
        }});
        put("nav_background", new HashMap<>() {{
            put("size", "750×150px（@2x）或 1125×225px（@3x）");
            put("fileSize", "建议 < 250KB");
            put("format", "PNG/JPG");
            put("desc", "导航栏背景图（全屏宽度，高度150px@2x），按钮图标（110×110px）将叠加在此背景上。推荐750×150px");
        }});
        put("nav_home_1", new HashMap<>() {{
            put("size", "110×110px（@2x）或 220×220px（@3x）");
            put("fileSize", "建议 < 40KB");
            put("format", "PNG（透明背景）");
            put("desc", "底部导航-首页（未选中状态），推荐110×110px");
        }});
        put("nav_home_2", new HashMap<>() {{
            put("size", "110×110px（@2x）或 220×220px（@3x）");
            put("fileSize", "建议 < 40KB");
            put("format", "PNG（透明背景）");
            put("desc", "底部导航-首页（选中状态），推荐110×110px");
        }});
        put("nav_fanfare_1", new HashMap<>() {{
            put("size", "110×110px（@2x）或 220×220px（@3x）");
            put("fileSize", "建议 < 40KB");
            put("format", "PNG（透明背景）");
            put("desc", "底部导航-一番赏（未选中状态），推荐110×110px");
        }});
        put("nav_fanfare_2", new HashMap<>() {{
            put("size", "110×110px（@2x）或 220×220px（@3x）");
            put("fileSize", "建议 < 40KB");
            put("format", "PNG（透明背景）");
            put("desc", "底部导航-一番赏（选中状态），推荐110×110px");
        }});
        put("nav_infinite_1", new HashMap<>() {{
            put("size", "110×110px（@2x）或 220×220px（@3x）");
            put("fileSize", "建议 < 40KB");
            put("format", "PNG（透明背景）");
            put("desc", "底部导航-无限赏（未选中状态），推荐110×110px");
        }});
        put("nav_infinite_2", new HashMap<>() {{
            put("size", "110×110px（@2x）或 220×220px（@3x）");
            put("fileSize", "建议 < 40KB");
            put("format", "PNG（透明背景）");
            put("desc", "底部导航-无限赏（选中状态），推荐110×110px");
        }});
        put("nav_mine_1", new HashMap<>() {{
            put("size", "110×110px（@2x）或 220×220px（@3x）");
            put("fileSize", "建议 < 40KB");
            put("format", "PNG（透明背景）");
            put("desc", "底部导航-我的（未选中状态），推荐110×110px");
        }});
        put("nav_mine_2", new HashMap<>() {{
            put("size", "110×110px（@2x）或 220×220px（@3x）");
            put("fileSize", "建议 < 40KB");
            put("format", "PNG（透明背景）");
            put("desc", "底部导航-我的（选中状态），推荐110×110px");
        }});
    }};

    public FileUploadController(
            @org.springframework.beans.factory.annotation.Value("${file.upload.path:uploads}") String uploadRoot,
            HomeImageConfigRepository configRepository) {
        this.uploadRoot = uploadRoot;
        this.configRepository = configRepository;
        // 首页图片存储在 miniprogram/assets/images/home/ 目录
        // 注意：文件实际存储在 backend/miniprogram/assets/images/home/ 目录
        String projectRoot = System.getProperty("user.dir");
        Path currentPath = Paths.get(projectRoot);
        
        // 文件实际存储在backend目录下，所以如果当前是backend目录，直接使用；否则尝试查找
        if (currentPath.getFileName() != null && currentPath.getFileName().toString().equals("backend")) {
            // 从backend目录启动，文件就在backend/miniprogram下
            this.homeImagePath = Paths.get(projectRoot, "miniprogram", "assets", "images", "home").toString();
        } else {
            // 不是从backend启动，尝试查找backend目录
            Path backendPath = Paths.get(projectRoot, "backend");
            if (java.nio.file.Files.exists(backendPath)) {
                this.homeImagePath = Paths.get(backendPath.toString(), "miniprogram", "assets", "images", "home").toString();
            } else {
                // 回退到项目根目录
                this.homeImagePath = Paths.get(projectRoot, "miniprogram", "assets", "images", "home").toString();
            }
        }
        
        // 验证路径是否存在，如果不存在则创建
        try {
            java.nio.file.Files.createDirectories(Paths.get(this.homeImagePath));
        } catch (IOException e) {
            System.err.println("警告: 无法创建首页图片存储目录: " + this.homeImagePath + ", 错误: " + e.getMessage());
        }
    }

    /**
     * 上传单个图片
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "category", required = false, defaultValue = "general") String category,
            @RequestParam(value = "filename", required = false) String filename) throws IOException {
        if (file == null || file.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("code", 4001, "msg", "文件为空"));
        }

        // 确定目标目录和文件名
        Path targetDir;
        String finalFilename;
        
        // 检查是否是首页相关分类
        boolean isHomeCategory = CATEGORY_LABELS.containsKey(category);
        
        if (isHomeCategory) {
            // 首页图片：保存到 assets/images/home/
            targetDir = Paths.get(homeImagePath);
            Files.createDirectories(targetDir);
            finalFilename = filename != null ? filename : file.getOriginalFilename();
            if (finalFilename == null) finalFilename = "image.png";
        } else {
            // 其他图片：按日期存储
            String date = LocalDate.now().toString();
            targetDir = Paths.get(uploadRoot, date);
            Files.createDirectories(targetDir);
            String originalName = file.getOriginalFilename();
            if (originalName == null) originalName = "file";
            String original = StringUtils.cleanPath(originalName);
            String ext = "";
            int i = original.lastIndexOf('.');
            if (i > 0) ext = original.substring(i);
            finalFilename = System.currentTimeMillis() + "_" + Math.round(Math.random() * 100000) + ext;
        }

        Path target = targetDir.resolve(finalFilename);
        
        // 检查文件是否已存在
        boolean exists = Files.exists(target);
        
        // 保存文件
        file.transferTo(target.toFile());
        
        // 获取实际存储的文件名（确保与存储路径一致）
        String actualStoredFilename = target.getFileName().toString();

        String url;
        if (isHomeCategory) {
            url = "/assets/images/home/" + actualStoredFilename;
        } else {
            String date = LocalDate.now().toString();
            url = "/uploads/" + date + "/" + actualStoredFilename;
        }

        // 如果是首页分类，自动添加到配置表
        if (isHomeCategory) {
            HomeImageConfig existing = configRepository.findByCategoryAndImageUrl(category, url);
            if (existing == null) {
                HomeImageConfig config = new HomeImageConfig();
                config.setCategory(category);
                config.setImageUrl(url);
                config.setSelected(0);
                config.setSortOrder(0);
                configRepository.save(config);
            }
        }

        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("url", url);
        response.put("filename", actualStoredFilename); // 返回实际存储的文件名，确保一致性
        response.put("existed", exists);
        response.put("msg", exists ? "文件已替换" : "上传成功");

        return ResponseEntity.ok(response);
    }

    /**
     * 批量上传图片
     */
    @PostMapping("/upload/batch")
    public ResponseEntity<Map<String, Object>> batchUpload(
            @RequestParam("files") MultipartFile[] files,
            @RequestParam(value = "category", required = false, defaultValue = "general") String category,
            @RequestParam(value = "replace", required = false, defaultValue = "false") String replace) throws IOException {
        if (files == null || files.length == 0) {
            return ResponseEntity.badRequest().body(Map.of("code", 4001, "msg", "文件为空"));
        }

        boolean allowReplace = "true".equalsIgnoreCase(replace);
        List<Map<String, Object>> results = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file.isEmpty()) continue;
            
            try {
                String originalName = file.getOriginalFilename();
                String finalFilename = originalName != null ? originalName : "image.png";
                
                Path targetDir = Paths.get(homeImagePath);
                Files.createDirectories(targetDir);
                boolean isHomeCategory = CATEGORY_LABELS.containsKey(category);
                if (!isHomeCategory) {
                    String date = LocalDate.now().toString();
                    targetDir = Paths.get(uploadRoot, date);
                    Files.createDirectories(targetDir);
                    String ext = "";
                    int i = finalFilename.lastIndexOf('.');
                    if (i > 0) ext = finalFilename.substring(i);
                    finalFilename = System.currentTimeMillis() + "_" + Math.round(Math.random() * 100000) + ext;
                }

                Path target = targetDir.resolve(finalFilename);
                boolean exists = Files.exists(target);
                
                // 如果文件存在且不允许替换，跳过
                if (exists && !allowReplace) {
                    // 即使文件已存在，也要获取实际存储的文件名
                    String actualStoredFilename = target.getFileName().toString();
                    Map<String, Object> result = new HashMap<>();
                    result.put("filename", actualStoredFilename);
                    result.put("success", false);
                    result.put("error", "文件已存在，未启用替换模式");
                    results.add(result);
                    continue;
                }
                
                file.transferTo(target.toFile());
                
                // 验证文件是否真的存储成功
                String actualStoredFilename = target.getFileName().toString();
                
                // 确保URL中的文件名与实际存储的文件名一致
                String urlFilename = actualStoredFilename; // 使用实际存储的文件名

                String url;
                if (isHomeCategory) {
                    url = "/assets/images/home/" + urlFilename;
                    
                    // 自动添加到配置表（确保图片有分类标识）
                    HomeImageConfig config = configRepository.findByCategoryAndImageUrl(category, url);
                    if (config == null) {
                        config = new HomeImageConfig();
                        config.setCategory(category);
                        config.setImageUrl(url);
                        config.setSelected(0);
                        config.setSortOrder(0);
                        configRepository.save(config);
                    }
                } else {
                    String date = LocalDate.now().toString();
                    url = "/uploads/" + date + "/" + urlFilename; // 也使用实际存储的文件名
                }

                Map<String, Object> result = new HashMap<>();
                // 使用实际存储的文件名（可能与finalFilename相同，但确保一致性）
                result.put("filename", actualStoredFilename);
                result.put("url", url);
                result.put("existed", exists);
                result.put("success", true);
                results.add(result);
            } catch (Exception e) {
                Map<String, Object> result = new HashMap<>();
                result.put("filename", file.getOriginalFilename());
                result.put("success", false);
                result.put("error", e.getMessage());
                results.add(result);
            }
        }

        return ResponseEntity.ok(Map.of(
                "code", 0,
                "results", results,
                "total", files.length,
                "success", (int) results.stream().filter(r -> (Boolean) r.getOrDefault("success", false)).count()
        ));
    }

    /**
     * 获取图片列表（包含选中状态）
     */
    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> listImages(
            @RequestParam(value = "category", required = false, defaultValue = "carousel") String category) throws IOException {
        boolean isHomeCategory = CATEGORY_LABELS.containsKey(category);
        Path imageDir = Paths.get(homeImagePath);
        String urlPrefix = "/assets/images/home/";

        List<Map<String, Object>> images = new ArrayList<>();
        
        if (Files.exists(imageDir) && Files.isDirectory(imageDir)) {
            // 获取所有图片的配置映射：imageUrl -> category（可能一张图片在多个分类中都有配置，这里只记录第一次出现的）
            Map<String, String> imageToCategoryMap = new HashMap<>(); // imageUrl -> category
            if (isHomeCategory) {
                List<HomeImageConfig> allConfigs = configRepository.findAll();
                for (HomeImageConfig config : allConfigs) {
                    // 如果图片已经在映射中，不覆盖（保持第一次的配置）
                    if (!imageToCategoryMap.containsKey(config.getImageUrl())) {
                        imageToCategoryMap.put(config.getImageUrl(), config.getCategory());
                    }
                }
            }
            
            try (Stream<Path> paths = Files.walk(imageDir)) {
                images = paths
                        .filter(Files::isRegularFile)
                        .filter(p -> {
                            String name = p.getFileName().toString().toLowerCase();
                            return name.endsWith(".jpg") || name.endsWith(".jpeg") || 
                                   name.endsWith(".png") || name.endsWith(".gif") || 
                                   name.endsWith(".webp");
                        })
                        .map(p -> {
                            Map<String, Object> img = new HashMap<>();
                            String filename = p.getFileName().toString();
                            String url = urlPrefix + filename; // URL路径使用原始文件名，由浏览器处理编码
                            img.put("filename", filename);
                            img.put("url", url);
                            
            // 获取文件信息（大小和修改时间）
            try {
                long fileSize = Files.size(p);
                long modifiedTime = Files.getLastModifiedTime(p).toMillis();
                img.put("size", fileSize);
                img.put("modified", modifiedTime);
            } catch (IOException e) {
                System.err.println("获取文件信息失败: " + p.toString() + ", 错误: " + e.getMessage());
                img.put("size", 0L);
                img.put("modified", System.currentTimeMillis());
            }
            
            // 查询选中状态和分类配置
            if (isHomeCategory) {
                // 查找该图片在当前分类的配置
                HomeImageConfig currentCategoryConfig = configRepository.findByCategoryAndImageUrl(category, url);
                
                // 如果当前分类有配置，说明图片属于当前分类，显示
                if (currentCategoryConfig != null) {
                    img.put("selected", currentCategoryConfig.getSelected() == 1 ? 1 : 0);
                    img.put("configId", currentCategoryConfig.getId());
                    img.put("sortOrder", currentCategoryConfig.getSortOrder() != null ? currentCategoryConfig.getSortOrder() : 0);
                    return img; // 图片属于当前分类，显示
                }
                
                // 如果当前分类没有配置，检查是否在其他分类有配置
                String imageCategory = imageToCategoryMap.get(url);
                if (imageCategory != null && !category.equals(imageCategory)) {
                    // 图片在其他分类有配置，不在当前分类显示
                    return null;
                }
                
                // 图片未配置到任何分类，显示（用于新图片选择）
                img.put("selected", 0);
                img.put("configId", null);
                img.put("sortOrder", 0);
            } else {
                img.put("selected", 0);
            }
            
            // 文件信息（大小和修改时间）已在上面获取，这里直接返回
            return img;
        })
        .filter(img -> img != null) // 过滤掉被标记为不显示的图片
        .collect(Collectors.toList());
            }
        }

        // 按选中状态和排序排序
        images.sort((a, b) -> {
            int selectedCompare = Integer.compare(
                    (Integer) b.getOrDefault("selected", 0),
                    (Integer) a.getOrDefault("selected", 0)
            );
            if (selectedCompare != 0) return selectedCompare;
            return Integer.compare(
                    (Integer) a.getOrDefault("sortOrder", 0),
                    (Integer) b.getOrDefault("sortOrder", 0)
            );
        });

        Map<String, Object> response = new HashMap<>();
        response.put("code", 0);
        response.put("data", images);
        response.put("total", images.size());
        response.put("category", category);
        response.put("label", CATEGORY_LABELS.getOrDefault(category, category));
        response.put("multiSelect", "carousel".equals(category));
        
        // 添加尺寸和文件大小要求（确保所有分类都有返回）
        Map<String, String> requirements = CATEGORY_REQUIREMENTS.get(category);
        if (requirements == null) {
            // 如果找不到对应分类的要求，创建一个默认的
            requirements = new java.util.HashMap<>();
            requirements.put("size", "请参考分类说明");
            requirements.put("fileSize", "建议合理大小");
            requirements.put("format", "JPG/PNG");
            requirements.put("desc", "请根据实际使用场景调整");
        }
        response.put("requirements", requirements);
        
        return ResponseEntity.ok(response);
    }

    /**
     * 检查图片是否存在
     */
    @GetMapping("/check")
    public ResponseEntity<Map<String, Object>> checkImage(
            @RequestParam("filename") String filename,
            @RequestParam(value = "category", required = false, defaultValue = "home") String category) {
        Path imageDir;
        if (category.equals("home") || category.equals("tabbar")) {
            imageDir = Paths.get(homeImagePath, category);
        } else {
            imageDir = Paths.get(uploadRoot);
        }

        Path target = imageDir.resolve(filename);
        boolean exists = Files.exists(target);

        return ResponseEntity.ok(Map.of(
                "code", 0,
                "exists", exists,
                "filename", filename
        ));
    }

    /**
     * 设置图片选中状态
     */
    @PostMapping("/select")
    public ResponseEntity<Map<String, Object>> selectImage(
            @RequestParam("category") String category,
            @RequestParam("imageUrl") String imageUrl,
            @RequestParam(value = "selected", defaultValue = "1") Integer selected) {
        
        if (!CATEGORY_LABELS.containsKey(category)) {
            return ResponseEntity.badRequest().body(Map.of("code", 4001, "msg", "无效的分类"));
        }

        // 如果是单选分类，先取消该分类下所有其他图片的选中状态
        boolean isMultiSelect = "carousel".equals(category);
        if (!isMultiSelect && selected == 1) {
            List<HomeImageConfig> allConfigs = configRepository.findAllByCategoryOrderBySortOrderAsc(category);
            for (HomeImageConfig config : allConfigs) {
                if (!config.getImageUrl().equals(imageUrl)) {
                    config.setSelected(0);
                    configRepository.save(config);
                }
            }
        }

        HomeImageConfig config = configRepository.findByCategoryAndImageUrl(category, imageUrl);
        if (config == null) {
            config = new HomeImageConfig();
            config.setCategory(category);
            config.setImageUrl(imageUrl);
            config.setSelected(selected);
            config.setSortOrder(0);
        } else {
            config.setSelected(selected);
        }
        configRepository.save(config);

        return ResponseEntity.ok(Map.of("code", 0, "msg", selected == 1 ? "已选中" : "已取消选中"));
    }

    /**
     * 批量设置选中状态
     */
    @PostMapping("/select/batch")
    public ResponseEntity<Map<String, Object>> batchSelectImages(
            @RequestParam("category") String category,
            @RequestBody Map<String, Object> request) {
        
        @SuppressWarnings("unchecked")
        List<String> imageUrls = (List<String>) request.get("imageUrls");
        Integer selected = (Integer) request.getOrDefault("selected", 1);

        if (imageUrls == null || imageUrls.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("code", 4001, "msg", "图片列表为空"));
        }

        int successCount = 0;
        for (String imageUrl : imageUrls) {
            HomeImageConfig config = configRepository.findByCategoryAndImageUrl(category, imageUrl);
            if (config == null) {
                config = new HomeImageConfig();
                config.setCategory(category);
                config.setImageUrl(imageUrl);
                config.setSelected(selected);
                config.setSortOrder(0);
            } else {
                config.setSelected(selected);
            }
            configRepository.save(config);
            successCount++;
        }

        return ResponseEntity.ok(Map.of("code", 0, "msg", "批量设置成功", "success", successCount));
    }

    /**
     * 删除图片
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Map<String, Object>> deleteImage(
            @RequestParam("filename") String filename,
            @RequestParam(value = "category", required = false, defaultValue = "carousel") String category) throws IOException {
        
        Path imageDir = Paths.get(homeImagePath);
        Path target = imageDir.resolve(filename);
        
        // 删除配置记录
        String url = "/assets/images/home/" + filename;
        if (CATEGORY_LABELS.containsKey(category)) {
            HomeImageConfig config = configRepository.findByCategoryAndImageUrl(category, url);
            if (config != null) {
                configRepository.delete(config);
            }
        }

        if (Files.exists(target)) {
            Files.delete(target);
            return ResponseEntity.ok(Map.of("code", 0, "msg", "删除成功"));
        } else {
            return ResponseEntity.badRequest().body(Map.of("code", 4001, "msg", "文件不存在"));
        }
    }
}


