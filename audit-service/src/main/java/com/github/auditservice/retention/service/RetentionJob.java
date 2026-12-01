package com.github.auditservice.retention.service;

import com.github.auditservice.retention.RetentionProperties;
import com.github.auditservice.retention.repository.RetentionRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

/**
 * Ежедневная зачистка: удаляет события старее audit.retention.days дней
 * по порогу received_at
 */
@Slf4j
@Component
@EnableConfigurationProperties(RetentionProperties.class)
public class RetentionJob {

    private final RetentionRepository retentionRepository;
    private final RetentionProperties properties;
    private final Clock clock;

    /**
     * Сборка задачи зачистки.
     *
     * @param retentionRepository репозиторий порционного удаления {@link RetentionRepository}
     * @param properties настройки retention {@link RetentionProperties}
     * @param clock часы для расчёта порога received_at
     */
    public RetentionJob(RetentionRepository retentionRepository, RetentionProperties properties, Clock clock) {
        this.retentionRepository = retentionRepository;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Удаление всех событий старее порога received_at порциями до исчерпания.
     */
    void deleteExpired() {
        Instant cutoff = clock.instant().minus(Duration.ofDays(properties.days()));
        int total = 0;
        int deleted;

        while ((deleted = retentionRepository.deleteBatch(cutoff, properties.batchSize())) > 0) {
            total += deleted;
        }

        if (total > 0) {
            log.info("Retention: удалено {} аудит-событий старше {}", total, cutoff);
        }
    }

    /**
     * Ежедневный запуск зачистки в 03:00 UTC.
     */
    @Scheduled(cron = "0 0 3 * * *", zone = "UTC")
    public void run() {
        deleteExpired();
    }
}
