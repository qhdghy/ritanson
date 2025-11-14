package com.ritanson.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 静态资源代理控制器
 * 用于处理小程序访问静态资源时没有/api前缀的情况
 * 由于context path是/api，实际路径会是/api/assets/...，但小程序可能直接请求/assets/...
 * 注意：这个控制器需要在小程序请求路径不包含/api时才生效
 * 如果小程序请求包含/api，则会被ResourceHandler处理
 */
@Controller
public class StaticResourceController {
    
    private String getAssetsBasePath() {
        // 优先检查 Docker 环境：/app/miniprogram/assets（Dockerfile 中复制的位置）
        java.nio.file.Path dockerAssetsPath = java.nio.file.Paths.get("/app/miniprogram/assets");
        if (java.nio.file.Files.exists(dockerAssetsPath)) {
            return "/app/miniprogram/assets/";
        }
        
        String projectRoot = System.getProperty("user.dir");
        java.nio.file.Path currentPath = java.nio.file.Paths.get(projectRoot);
        
        String assetsBasePath;
        if (currentPath.getFileName() != null && currentPath.getFileName().toString().equals("backend")) {
            assetsBasePath = projectRoot + File.separator + "miniprogram" + File.separator + "assets" + File.separator;
        } else {
            java.nio.file.Path backendPath = currentPath.resolve("backend");
            if (java.nio.file.Files.exists(backendPath)) {
                assetsBasePath = backendPath.toString() + File.separator + "miniprogram" + File.separator + "assets" + File.separator;
            } else {
                assetsBasePath = projectRoot + File.separator + "miniprogram" + File.separator + "assets" + File.separator;
            }
        }
        return assetsBasePath.replace('\\', '/');
    }
    
    @GetMapping({"/assets/**", "/api/assets/**"})
    public ResponseEntity<Resource> serveAsset(HttpServletRequest request) {
        try {
            String path = request.getRequestURI();
            
            // 移除/api/assets或/assets前缀
            String relativePath = path;
            if (relativePath.startsWith("/api/assets/")) {
                relativePath = relativePath.substring("/api/assets/".length());
            } else if (relativePath.startsWith("/assets/")) {
                relativePath = relativePath.substring("/assets/".length());
            } else if (relativePath.equals("/assets") || relativePath.equals("/api/assets")) {
                return ResponseEntity.notFound().build();
            }
            if (relativePath.startsWith("/")) {
                relativePath = relativePath.substring(1);
            }
            
            // URL解码，处理中文文件名
            try {
                String decodedPath = java.net.URLDecoder.decode(relativePath, "UTF-8");
                relativePath = decodedPath;
            } catch (Exception e) {
                // URL解码失败，使用原始路径
            }
            
            String assetsBasePath = getAssetsBasePath();
            
            // 使用Paths.get确保路径正确处理
            Path filePath = Paths.get(assetsBasePath, relativePath).normalize();
            
            // 安全检查：确保文件路径在assets目录内
            Path assetsPath = Paths.get(assetsBasePath).normalize();
            if (!filePath.startsWith(assetsPath)) {
                return ResponseEntity.notFound().build();
            }
            
            File file = filePath.toFile();
            
            if (!file.exists() || !file.isFile()) {
                return ResponseEntity.notFound().build();
            }
        
        // 确定Content-Type
        String contentType = Files.probeContentType(filePath);
        if (contentType == null) {
            String filename = file.getName().toLowerCase();
            if (filename.endsWith(".png")) {
                contentType = "image/png";
            } else if (filename.endsWith(".jpg") || filename.endsWith(".jpeg")) {
                contentType = "image/jpeg";
            } else if (filename.endsWith(".gif")) {
                contentType = "image/gif";
            } else if (filename.endsWith(".webp")) {
                contentType = "image/webp";
            } else {
                contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
            }
        }
        
        Resource resource = new FileSystemResource(file);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(contentType));
        headers.setContentLength(file.length());
        headers.setCacheControl("public, max-age=3600");
        
        return ResponseEntity.ok()
                .headers(headers)
                .body(resource);
        } catch (Exception e) {
            // 任何异常都返回404，避免500错误
            System.err.println("静态资源请求异常: " + request.getRequestURI() + ", 错误: " + e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }
}

