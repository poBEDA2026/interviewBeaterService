package com.github.auditservice.ingestion.controller;

import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.event.service.AuditEventContractValidator;
import com.github.auditservice.event.dto.ContractViolation;
import com.github.auditservice.event.exception.EventContractException;
import com.github.auditservice.ingestion.dto.IngestEventRequest;
import com.github.auditservice.ingestion.mapper.IngestEventMapper;
import com.github.auditservice.ingestion.service.IngestionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * REST-адаптер приёма. Валидирует контракт до передачи в сервис
 */
@RestController
@RequestMapping("/api/v1/audit/events")
public class IngestionController {

    static final int MAX_BATCH_SIZE = 100;

    private final IngestionService ingestionService;
    private final AuditEventContractValidator validator;
    private final IngestEventMapper ingestEventMapper;

    /**
     * Сборка контроллера приёма.
     *
     * @param ingestionService сервис идемпотентной записи {@link IngestionService}
     * @param validator валидатор контракта {@link AuditEventContractValidator}
     * @param ingestEventMapper маппер запроса в сущность {@link IngestEventMapper}
     */
    public IngestionController(IngestionService ingestionService, AuditEventContractValidator validator,
                               IngestEventMapper ingestEventMapper) {
        this.ingestionService = ingestionService;
        this.validator = validator;
        this.ingestEventMapper = ingestEventMapper;
    }

    /**
     * Приём одного события: 202 при успешной записи.
     *
     * @param request тело запроса {@link IngestEventRequest}
     * @return пустой ответ 202
     * @throws EventContractException если событие нарушает контракт {@link EventContractException}
     */
    @PostMapping
    public ResponseEntity<Void> ingestSingle(@RequestBody IngestEventRequest request) {
        AuditEvent event = ingestEventMapper.toAuditEvent(request);
        validate(List.of(event));
        ingestionService.ingest(List.of(event));

        return ResponseEntity.accepted().build();
    }

    /**
     * Приём батча до 100 событий: 202 с числом фактически вставленных.
     *
     * @param requests список запросов {@link IngestEventRequest}
     * @return тело с полем accepted — число вставленных событий
     * @throws EventContractException если батч больше 100 или событие нарушает контракт {@link EventContractException}
     */
    @PostMapping("/batch")
    public ResponseEntity<Map<String, Integer>> ingestBatch(@RequestBody List<IngestEventRequest> requests) {
        if (requests.size() > MAX_BATCH_SIZE) {
            throw new EventContractException(List.of(
                    new ContractViolation("batch", "не более 100 событий")));
        }

        List<AuditEvent> events = new ArrayList<>(requests.size());
        for (IngestEventRequest request : requests) {
            events.add(ingestEventMapper.toAuditEvent(request));
        }

        validate(events);
        int accepted = ingestionService.ingest(events);

        return ResponseEntity.accepted().body(Map.of("accepted", accepted));
    }

    /**
     * Валидация всех событий со сбором нарушений в одно исключение.
     *
     * @param events события {@link AuditEvent}
     * @throws EventContractException если хотя бы одно событие нарушает контракт {@link EventContractException}
     */
    private void validate(List<AuditEvent> events) {
        List<ContractViolation> violations = new ArrayList<>();

        for (AuditEvent event : events) {
            violations.addAll(validator.validate(event));
        }

        if (!violations.isEmpty()) {
            throw new EventContractException(violations);
        }
    }
}
