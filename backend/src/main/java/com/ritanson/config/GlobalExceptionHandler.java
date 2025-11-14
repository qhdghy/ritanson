package com.ritanson.config;

import com.ritanson.common.BusinessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Map<String, Object>> handleBusiness(BusinessException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("code", ex.getCode());
        body.put("msg", ex.getMessage());
        body.put("data", null);
        body.put("timestamp", System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArg(IllegalArgumentException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("code", 4002);
        body.put("msg", ex.getMessage());
        body.put("data", null);
        body.put("timestamp", System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Void> handleNoResource(NoResourceFoundException ex) {
        // 静态资源未找到，返回404，让浏览器处理
        return ResponseEntity.notFound().build();
    }
    
    @ExceptionHandler(Exception.class)
    public ResponseEntity<?> handleOther(Exception ex) {
        // 检查是否是静态资源请求的异常
        String requestPath = "";
        try {
            org.springframework.web.context.request.RequestAttributes attrs = org.springframework.web.context.request.RequestContextHolder.getRequestAttributes();
            if (attrs != null) {
                jakarta.servlet.http.HttpServletRequest request = ((org.springframework.web.context.request.ServletRequestAttributes) attrs).getRequest();
                requestPath = request.getRequestURI();
            }
        } catch (Exception ignored) {}
        
        // 如果是静态资源路径的异常，返回404而不是JSON错误响应
        if (requestPath != null && (requestPath.contains("/assets/") || requestPath.contains("/uploads/") || requestPath.contains("/pages/"))) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        
        // 其他请求返回JSON错误响应
        Map<String, Object> body = new HashMap<>();
        body.put("code", 3001);
        body.put("msg", "系统繁忙");
        body.put("data", null);
        body.put("timestamp", System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.OK);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDataIntegrity(DataIntegrityViolationException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("code", 4007);
        body.put("msg", "数据约束错误：可能的外键不存在或数据不合法");
        body.put("data", null);
        body.put("timestamp", System.currentTimeMillis());
        return new ResponseEntity<>(body, HttpStatus.OK);
    }
}


