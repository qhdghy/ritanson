package com.ritanson;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class RitansonBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(RitansonBackendApplication.class, args);
    }

    @Bean
    public CommandLineRunner startupRunner() {
        return args -> {
            System.out.println("========================================");
            System.out.println("======后台服务启动成功！！！======");
            System.out.println("========================================");
            System.out.println("服务地址: http://localhost:8080/api");
            System.out.println("健康检查: http://localhost:8080/api/health");
            System.out.println("========================================");
        };
    }

    @RestController
    static class HealthController {
        @GetMapping("/health")
        public String health() {
            return "OK";
        }
    }
}
