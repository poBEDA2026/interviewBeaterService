package com.github.auditservice.ingestion.mapper;

import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.ingestion.dto.IngestEventRequest;
import org.springframework.stereotype.Component;

/**
 * Копирует поля DTO приёма в сущность.
 */
@Component
public class IngestEventMapper {

    /**
     * Перенос всех полей запроса в новую сущность события.
     *
     * @param request запрос приёма {@link IngestEventRequest}
     * @return сущность {@link AuditEvent} с полями запроса
     */
    public AuditEvent toAuditEvent(IngestEventRequest request) {
        AuditEvent event = new AuditEvent();
        event.setEventId(request.eventId());
        event.setSchemaVersion(request.schemaVersion());
        event.setOccurredAt(request.occurredAt());
        event.setServiceName(request.serviceName());
        event.setEventType(request.eventType());
        event.setActorUserId(request.actorUserId());

        if (request.subject() != null) {
            event.setSubjectType(request.subject().type());
            event.setSubjectId(request.subject().id());
        }

        return event;
    }
}
