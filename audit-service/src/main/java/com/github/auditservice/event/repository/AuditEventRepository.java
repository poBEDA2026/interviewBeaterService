package com.github.auditservice.event.repository;

import com.github.auditservice.event.entity.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;
import java.util.UUID;

/**
 * JPA-репозиторий аудит-событий: поиск и подсчёт по eventId, Specification-запросы для фильтров.
 */
public interface AuditEventRepository extends JpaRepository<AuditEvent, Long>, JpaSpecificationExecutor<AuditEvent> {

    /**
     * Поиск события по его внешнему идентификатору.
     *
     * @param eventId идентификатор события
     * @return найденное событие {@link AuditEvent}, если есть
     */
    Optional<AuditEvent> findByEventId(UUID eventId);

    /**
     * Подсчёт строк с данным eventId.
     *
     * @param eventId идентификатор события
     * @return число строк с данным идентификатором
     */
    long countByEventId(UUID eventId);
}
