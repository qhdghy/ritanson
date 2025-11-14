package com.ritanson.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AdminAuthInterceptor adminAuthInterceptor;

    public WebConfig(AdminAuthInterceptor adminAuthInterceptor) {
        this.adminAuthInterceptor = adminAuthInterceptor;
    }

    @Override
    public void addInterceptors(@NonNull InterceptorRegistry registry) {
        // UserContextInterceptor 排除静态资源路径
        registry.addInterceptor(new UserContextInterceptor())
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/assets/**",
                        "/uploads/**",
                        "/pages/**",
                        "/admin/index.html",
                        "/admin/app.js",
                        "/admin/styles.css"
                );
        
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns("/admin/**")
                .excludePathPatterns(
                        "/admin/index.html",
                        "/admin/app.js",
                        "/admin/styles.css"
                );
    }

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        // 获取项目根目录（文件实际存储在backend目录下）
        String projectRoot = System.getProperty("user.dir");
        java.nio.file.Path currentPath = java.nio.file.Paths.get(projectRoot);
        
        // 文件实际存储在backend/miniprogram下，所以如果当前是backend目录，直接使用；否则尝试查找
        String assetsBasePath;
        
        // 优先检查 Docker 环境：/app/miniprogram/assets（Dockerfile 中复制的位置）
        java.nio.file.Path dockerAssetsPath = java.nio.file.Paths.get("/app/miniprogram/assets");
        if (java.nio.file.Files.exists(dockerAssetsPath)) {
            assetsBasePath = "/app/miniprogram/assets/";
            System.out.println("静态资源映射 - 检测到 Docker 环境，使用路径: " + assetsBasePath);
        } else if (currentPath.getFileName() != null && currentPath.getFileName().toString().equals("backend")) {
            // 从backend目录启动，文件就在backend/miniprogram下
            assetsBasePath = projectRoot + java.io.File.separator + "miniprogram" + java.io.File.separator + "assets" + java.io.File.separator;
            System.out.println("静态资源映射 - 检测到从backend目录启动，使用路径: " + assetsBasePath);
        } else {
            // 不是从backend启动，尝试查找backend目录
            java.nio.file.Path backendPath = currentPath.resolve("backend");
            if (java.nio.file.Files.exists(backendPath)) {
                assetsBasePath = backendPath.toString() + java.io.File.separator + "miniprogram" + java.io.File.separator + "assets" + java.io.File.separator;
                System.out.println("静态资源映射 - 查找backend目录，使用路径: " + assetsBasePath);
            } else {
                // 回退到项目根目录
                assetsBasePath = projectRoot + java.io.File.separator + "miniprogram" + java.io.File.separator + "assets" + java.io.File.separator;
                System.out.println("静态资源映射 - 使用项目根目录路径: " + assetsBasePath);
            }
        }
        
        // 映射本地上传目录为静态资源 /uploads/**
        // 优先检查 Docker 环境：/app/uploads
        String uploadPath;
        java.nio.file.Path dockerUploadPath = java.nio.file.Paths.get("/app/uploads");
        if (java.nio.file.Files.exists(dockerUploadPath)) {
            uploadPath = "/app/uploads/";
        } else {
            uploadPath = projectRoot + java.io.File.separator + "uploads" + java.io.File.separator;
        }
        String normalizedUploadPath = uploadPath.replace('\\', '/');
        if (!normalizedUploadPath.endsWith("/")) {
            normalizedUploadPath += "/";
        }
        registry.addResourceHandler("/uploads/**").addResourceLocations("file:" + normalizedUploadPath);
        
        // 映射小程序资源目录，用于首页预览和图片访问
        // 设置缓存时间，并确保支持中文文件名
        // 注意：Windows路径需要转换为正斜杠或使用file:前缀，并且路径末尾必须加/
        String normalizedAssetsPath = assetsBasePath.replace('\\', '/');
        if (!normalizedAssetsPath.endsWith("/")) {
            normalizedAssetsPath += "/";
        }
        // 由于context path是/api，实际访问路径会是/api/assets/**
        // 但静态资源映射的路径是相对于context path的，所以配置/assets/**即可
        // 注意：小程序可能直接访问/assets/...路径，但Spring Boot会自动加上context path
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("file:" + normalizedAssetsPath)
                .setCachePeriod(3600); // 缓存1小时
        
        // 同时映射不带context path的路径（如果可能的话，通过另一个端口或配置）
        // 但Spring Boot的context path是全局的，不能同时支持带/不带前缀
        // 所以需要确保小程序请求路径包含/api前缀，或者移除context path配置
        
        System.out.println("静态资源映射 - 规范化后的assets路径: file:" + normalizedAssetsPath);
        System.out.println("注意：由于context path是/api，实际访问路径必须是: /api/assets/**");
        
        // 映射小程序页面，用于首页预览
        String pagesPath = projectRoot + java.io.File.separator + "miniprogram" + java.io.File.separator + "pages" + java.io.File.separator;
        registry.addResourceHandler("/pages/**").addResourceLocations("file:" + pagesPath);
        
        System.out.println("静态资源映射 - assets路径: " + assetsBasePath);
        System.out.println("静态资源映射 - uploads路径: " + uploadPath);
        System.out.println("静态资源映射 - pages路径: " + pagesPath);
    }
}


