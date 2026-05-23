package com.debate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LiveBackendApplication {
    public static void main(String[] args) {
        SpringApplication.run(LiveBackendApplication.class, args);
        System.out.println("═══════════════════════════════════════");
        System.out.println("🚀 直播辩论系统后端服务已启动");
        System.out.println("📡 服务地址: http://localhost:8000");
        System.out.println("📡 WebSocket: ws://localhost:8000/ws");
        System.out.println("═══════════════════════════════════════");
    }
}
