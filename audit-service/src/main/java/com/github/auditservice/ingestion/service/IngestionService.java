package com.github.auditservice.ingestion.service;

import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.event.service.AuditEventContractValidator;
import com.github.auditservice.event.dto.ContractViolation;
import com.github.auditservice.event.exception.EventContractException;
import com.github.auditservice.event.repository.AuditEventInsertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Сервис обработки записей, валидирующий и записывающий батчи ивентов
 */
@Service
public class IngestionService {

    private final AuditEventContractValidator validator;
    private final AuditEventInsertRepository insertRepository;

    /**
     * Сборка сервиса приёма.
     *
     * @param validator валидатор контракта {@link AuditEventContractValidator}
     * @param insertRepository репозиторий идемпотентной вставки {@link AuditEventInsertRepository}
     */
    public IngestionService(AuditEventContractValidator validator, AuditEventInsertRepository insertRepository) {
        this.validator = validator;
        this.insertRepository = insertRepository;
    }

    /**
     * Атомарная запись батча: валидация всех событий, затем идемпотентная вставка.
     *
     * @param events батч событий {@link AuditEvent}
     * @return число фактически вставленных событий
     * @throws EventContractException если хотя бы одно событие нарушает контракт {@link EventContractException}
     */
    @Transactional
    public int ingest(List<AuditEvent> events) {
        List<ContractViolation> violations = new ArrayList<>();

        for (AuditEvent event : events) {
            violations.addAll(validator.validate(event));
        }

        if (!violations.isEmpty()) {
            throw new EventContractException(violations);
        }

        return insertRepository.insertAll(events);
    }
}
