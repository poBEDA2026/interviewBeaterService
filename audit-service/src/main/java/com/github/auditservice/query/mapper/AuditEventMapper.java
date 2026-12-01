package com.github.auditservice.query.mapper;

import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.query.dto.AuditEventView;
import org.springframework.stereotype.Component;

/**
 * Копирует сущность в отдаваемое наружу представление.
 */
@Component
public class AuditEventMapper {

    /**
     * Копирование всех полей сущности в отдаваемое наружу представление.
     *
     * @param event сущность {@link AuditEvent}
     * @return представление события {@link AuditEventView}
     */
    public AuditEventView toView(AuditEvent event) {
        return new AuditEventView(
                event.getEventId(),
                event.getSchemaVersion(),
                event.getOccurredAt(),
                event.getReceivedAt(),
                event.getServiceName(),
                event.getEventType(),
                event.getActorUserId(),
                event.getSubjectType(),
                event.getSubjectId());
    }
}
