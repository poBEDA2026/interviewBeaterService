package com.github.auditservice.retention;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Настройки удержания аудит-событий: сколько дней хранить и каким размером
 * порции удалять
 */
@ConfigurationProperties("audit.retention")
public record RetentionProperties(
        @DefaultValue("90") int days,
        @DefaultValue("1000") int batchSize) {
}
