package com.example.embabel;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Embabel Java Agent Tutorial — 启动入口。
 *
 * <p>基于 Spring Boot + Embabel Agent 框架，以标准的 Servlet 容器模式运行，
 * 自动扫描并部署所有 {@code @Agent} 注解的代理类。
 */
@SpringBootApplication
class EmbabelApplication {
    public static void main(String[] args) {
        SpringApplication.run(EmbabelApplication.class, args);
    }
}
