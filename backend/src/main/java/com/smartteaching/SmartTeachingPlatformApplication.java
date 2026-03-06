package com.smartteaching;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableJpaAuditing
@EnableScheduling  // 启用定时任务
public class SmartTeachingPlatformApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartTeachingPlatformApplication.class, args);
    }
}
