package com.github.auditservice.ingestion.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO приёма одного события
 */
public record IngestEventRequest(
        UUID eventId,
        int schemaVersion,
        Instant occurredAt,
        String serviceName,
        String eventType,
        String actorUserId,
        Subject subject) {

    /**
     * Объект, к которому относится событие
     *
     * @param type тип объекта
     * @param id идентификатор объекта
     */
    public record Subject(String type, String id) {
    }
}
