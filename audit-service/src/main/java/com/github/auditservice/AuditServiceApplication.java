package com.github.auditservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;

/**
 * Точка входа audit-service: поднятие Spring Boot-приложения с включённым планировщиком задач.
 */
@SpringBootApplication
@EnableScheduling
public class AuditServiceApplication {

    /**
     * Запуск audit-service.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        SpringApplication.run(AuditServiceApplication.class, args);
    }

    /**
     * Системные UTC-часы для бизнес-логики: окна occurredAt в валидаторе и порога retention.
     *
     * @return системные UTC-часы
     */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
