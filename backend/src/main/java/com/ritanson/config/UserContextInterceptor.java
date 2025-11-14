package com.ritanson.config;

import com.ritanson.common.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.web.servlet.HandlerInterceptor;

public class UserContextInterceptor implements HandlerInterceptor {
    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        // 如果是静态资源请求，直接放行
        // 注意：由于context path是/api，实际路径可能是/api/assets/...，需要检查完整路径
        String path = request.getRequestURI();
        if (path != null) {
            // 移除context path前缀（如果有）
            String normalizedPath = path;
            if (normalizedPath.startsWith("/api")) {
                normalizedPath = normalizedPath.substring(4); // 移除"/api"
            }
            // 检查是否是静态资源路径
            if (normalizedPath.startsWith("/assets/") || normalizedPath.startsWith("/uploads/") || normalizedPath.startsWith("/pages/")) {
                return true;
            }
        }
        
        String userIdStr = request.getHeader("X-User-Id");
        Long userId = 1L; // 默认测试用户
        if (userIdStr != null && !userIdStr.isBlank()) {
            try { userId = Long.parseLong(userIdStr); } catch (NumberFormatException ignored) {}
        }
        UserContext.setUserId(userId);
        return true;
    }

    @Override
    public void afterCompletion(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler, @Nullable Exception ex) {
        UserContext.clear();
    }
}


