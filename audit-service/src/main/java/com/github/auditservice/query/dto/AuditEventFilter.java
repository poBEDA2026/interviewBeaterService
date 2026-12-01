package com.github.auditservice.query.dto;

import java.time.Instant;

/**
 * Фильтр выборки аудит-событий
 */
public record AuditEventFilter(String serviceName, String eventType, String actorUserId, Instant from, Instant to) {
}
