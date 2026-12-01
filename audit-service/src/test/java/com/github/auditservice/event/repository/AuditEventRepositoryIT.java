package com.github.auditservice.event.repository;

import com.github.auditservice.TestDbConfig;
import com.github.auditservice.event.entity.AuditEvent;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Интеграционные тесты репозитория
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestDbConfig.class)
class AuditEventRepositoryIT {

    @Autowired
    private AuditEventRepository repository;

    @Autowired
    private EntityManager entityManager;

    @DisplayName("Сохранённое событие читается по eventId со всеми своими полями")
    @Test
    void savesAndFindsByEventId() {
        UUID eventId = UUID.randomUUID();

        AuditEvent event = sampleEvent(eventId);
        repository.saveAndFlush(event);
        entityManager.clear();

        AuditEvent found = repository.findByEventId(eventId).orElseThrow();
        assertThat(found.getId()).isNotNull();
        assertThat(found.getEventId()).isEqualTo(eventId);
        assertThat(found.getSchemaVersion()).isEqualTo(1);
        assertThat(found.getOccurredAt()).isEqualTo(Instant.parse("2026-11-24T10:15:30Z"));
        assertThat(found.getReceivedAt()).isEqualTo(Instant.parse("2026-11-24T10:15:31Z"));
        assertThat(found.getServiceName()).isEqualTo("interviewbeater");
        assertThat(found.getEventType()).isEqualTo("question.answered");
        assertThat(found.getActorUserId()).isEqualTo("user-42");
        assertThat(found.getSubjectType()).isEqualTo("question");
        assertThat(found.getSubjectId()).isEqualTo("q-17");
    }

    @DisplayName("Повторная вставка события с тем же eventId отвергается уникальным ограничением БД")
    @Test
    void duplicateEventIdRejected() {
        UUID eventId = UUID.randomUUID();

        repository.saveAndFlush(sampleEvent(eventId));

        assertThrows(DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(sampleEvent(eventId)));
    }

    /**
     * Сборка корректного события с заданным идентификатором.
     *
     * @param eventId идентификатор события
     * @return заполненное событие {@link AuditEvent}
     */
    private AuditEvent sampleEvent(UUID eventId) {
        AuditEvent event = new AuditEvent();
        event.setEventId(eventId);
        event.setSchemaVersion(1);
        event.setOccurredAt(Instant.parse("2026-11-24T10:15:30Z"));
        event.setReceivedAt(Instant.parse("2026-11-24T10:15:31Z"));
        event.setServiceName("interviewbeater");
        event.setEventType("question.answered");
        event.setActorUserId("user-42");
        event.setSubjectType("question");
        event.setSubjectId("q-17");
        return event;
    }
}
