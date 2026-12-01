package com.github.auditservice.query.service;

import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.event.repository.AuditEventRepository;
import com.github.auditservice.query.dto.AuditEventFilter;
import com.github.auditservice.query.dto.AuditEventView;
import com.github.auditservice.query.dto.PageResponse;
import com.github.auditservice.query.mapper.AuditEventMapper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

/**
 * Сервис чтения аудит-событий
 */
@Service
public class QueryService {

    private final AuditEventRepository repository;
    private final AuditEventMapper mapper;

    /**
     * Сборка сервиса чтения.
     *
     * @param repository репозиторий событий {@link AuditEventRepository}
     * @param mapper маппер в представление {@link AuditEventMapper}
     */
    public QueryService(AuditEventRepository repository, AuditEventMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    /**
     * Поиск событий с фильтром по Specification и фиксированной сортировкой occurredAt DESC.
     *
     * @param filter фильтр выборки {@link AuditEventFilter}
     * @param page номер страницы, начиная с нуля
     * @param size размер страницы
     * @return страница представлений {@link PageResponse} из {@link AuditEventView}
     * @throws IllegalArgumentException если from позже to
     */
    public PageResponse<AuditEventView> findEvents(AuditEventFilter filter, int page, int size) {
        if (filter.from() != null && filter.to() != null && filter.from().isAfter(filter.to())) {
            throw new IllegalArgumentException(
                    "from позже to: " + filter.from() + " > " + filter.to());
        }
        Specification<AuditEvent> specification = (root, query, criteriaBuilder) -> {
            ArrayList<Predicate> predicates = new ArrayList<>();

            if (filter.serviceName() != null) {
                predicates.add(criteriaBuilder.equal(root.get("serviceName"), filter.serviceName()));
            }

            if (filter.eventType() != null) {
                predicates.add(criteriaBuilder.equal(root.get("eventType"), filter.eventType()));
            }

            if (filter.actorUserId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("actorUserId"), filter.actorUserId()));
            }

            if (filter.from() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("occurredAt"), filter.from()));
            }

            if (filter.to() != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("occurredAt"), filter.to()));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "occurredAt").and(Sort.by(Sort.Direction.DESC, "id")));

        return PageResponse.from(repository.findAll(specification, pageable).map(mapper::toView));
    }

    /**
     * Поиск одного события по eventId.
     *
     * @param eventId идентификатор события
     * @return представление события {@link AuditEventView}, если найдено
     */
    public Optional<AuditEventView> findByEventId(UUID eventId) {
        return repository.findByEventId(eventId).map(mapper::toView);
    }
}
