package com.etl.webapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * ETL Web 平台启动类。
 * Spring Boot 3 + 达梦数据库 + WebSocket + React Flow 前端。
 */
@SpringBootApplication
@EnableAsync
public class EtlWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(EtlWebApplication.class, args);
    }
}
