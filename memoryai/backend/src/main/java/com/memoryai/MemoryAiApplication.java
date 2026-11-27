package com.memoryai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@EnableAsync
@SpringBootApplication
public class MemoryAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(MemoryAiApplication.class, args);
    }
}
