package com.github.auditservice.query.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Отдаваемое наружу представление события. Копирование из сущности —
 * {@link com.github.auditservice.query.mapper.AuditEventMapper}.
 */
public record AuditEventView(
        UUID eventId,
        int schemaVersion,
        Instant occurredAt,
        Instant receivedAt,
        String serviceName,
        String eventType,
        String actorUserId,
        String subjectType,
        String subjectId) {
}
