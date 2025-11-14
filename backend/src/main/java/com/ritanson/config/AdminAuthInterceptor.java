package com.ritanson.config;

import com.ritanson.common.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 简易管理端鉴权：要求请求头携带 X-Admin-Token。
 * 支持从 application.properties 读取 admin.api-key，或环境变量 ADMIN_API_KEY。
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {
    private final String configToken;

    public AdminAuthInterceptor(@Value("${admin.api-key:}") String configToken) {
        this.configToken = configToken == null ? "" : configToken.trim();
    }

    @Override
    public boolean preHandle(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull Object handler) {
        String token = request.getHeader("X-Admin-Token");
        if (token == null || token.isBlank()) {
            throw new BusinessException(1003, "权限不足");
        }
        // 优先使用 application.properties 中的 admin.api-key；否则使用环境变量 ADMIN_API_KEY；都未配置则仅要求非空
        String expected = (configToken != null && !configToken.isBlank()) ? configToken : System.getenv("ADMIN_API_KEY");
        if (expected != null && !expected.isBlank()) {
            if (!token.equals(expected)) {
                throw new BusinessException(1003, "权限不足");
            }
        }
        return true;
    }
}


