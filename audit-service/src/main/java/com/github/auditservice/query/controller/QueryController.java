package com.github.auditservice.query.controller;

import com.github.auditservice.query.dto.AuditEventFilter;
import com.github.auditservice.query.dto.AuditEventView;
import com.github.auditservice.query.dto.PageResponse;
import com.github.auditservice.query.exception.EventNotFoundException;
import com.github.auditservice.query.service.QueryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

/**
 * REST-контроллер чтения событий
 */
@RestController
@RequestMapping("/api/v1/audit/events")
public class QueryController {

    static final int MAX_PAGE_SIZE = 100;

    private final QueryService queryService;

    /**
     * Сборка контроллера чтения.
     *
     * @param queryService сервис чтения {@link QueryService}
     */
    public QueryController(QueryService queryService) {
        this.queryService = queryService;
    }

    /**
     * Постраничный список событий с фильтрацией и сортировкой occurredAt по убыванию.
     *
     * @param service имя сервиса-источника, опционально
     * @param type тип события, опционально
     * @param actorUserId идентификатор пользователя-актёра, опционально
     * @param from нижняя граница occurredAt включительно, опционально
     * @param to верхняя граница occurredAt включительно, опционально
     * @param page номер страницы, начиная с нуля
     * @param size размер страницы, 1..100
     * @return страница представлений {@link PageResponse} из {@link AuditEventView}
     * @throws IllegalArgumentException если page отрицательный или size вне диапазона 1..100
     */
    @GetMapping
    public PageResponse<AuditEventView> list(
            @RequestParam(required = false) String service,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String actorUserId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page должен быть ≥ 0: " + page);
        }

        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size должен быть в диапазоне 1.." + MAX_PAGE_SIZE + ": " + size);
        }

        AuditEventFilter filter = new AuditEventFilter(service, type, actorUserId, from, to);

        return queryService.findEvents(filter, page, size);
    }

    /**
     * Чтение одного события по eventId.
     *
     * @param eventId идентификатор события
     * @return представление события {@link AuditEventView}
     * @throws EventNotFoundException если событие не найдено {@link EventNotFoundException}
     */
    @GetMapping("/{eventId}")
    public AuditEventView getByEventId(@PathVariable UUID eventId) {
        return queryService.findByEventId(eventId)
                .orElseThrow(() -> new EventNotFoundException(eventId.toString()));
    }
}
