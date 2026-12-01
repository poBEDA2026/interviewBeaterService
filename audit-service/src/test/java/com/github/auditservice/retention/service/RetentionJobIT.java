package com.github.auditservice.retention.service;

import com.github.auditservice.TestDbConfig;
import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.event.repository.AuditEventRepository;
import com.github.auditservice.ingestion.service.IngestionService;
import com.github.auditservice.retention.RetentionProperties;
import com.github.auditservice.retention.repository.RetentionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Проверка чистки устаревших событий
 */
@SpringBootTest(properties = {
        "audit.security.ingest-key=test-ingest",
        "audit.security.query-key=test-query"
})
@Import(TestDbConfig.class)
@Transactional
class RetentionJobIT {

    @Autowired
    private IngestionService ingestionService;

    @Autowired
    private AuditEventRepository repository;

    @Autowired
    private RetentionRepository retentionRepository;

    @Autowired
    private Clock clock;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @DisplayName("Удаление стирает события старше 90 дней по received_at порциями по batchSize, " +
                 "оставляет свежие события и событие с древним occurredAt при свежем received_at")
    @Test
    void deleteExpiredRemovesOldReceivedAtInBatchesAndKeepsFresh() {
        UUID old1 = UUID.randomUUID();
        UUID old2 = UUID.randomUUID();
        UUID old3 = UUID.randomUUID();
        UUID fresh1 = UUID.randomUUID();
        UUID fresh2 = UUID.randomUUID();
        UUID oldOccurredFreshReceived = UUID.randomUUID();

        List<AuditEvent> events = new ArrayList<>(List.of(
                event(old1), event(old2), event(old3), event(fresh1), event(fresh2)));
        AuditEvent ancient = event(oldOccurredFreshReceived);
        ancient.setOccurredAt(clock.instant().minus(Duration.ofDays(400)));
        events.add(ancient);
        assertThat(ingestionService.ingest(events)).isEqualTo(6);

        jdbcTemplate.update(
                "UPDATE audit_event SET received_at = now() - interval '91 days' WHERE event_id IN (?, ?, ?)",
                old1, old2, old3);

        RetentionJob job = new RetentionJob(retentionRepository, new RetentionProperties(90, 2), clock);

        job.deleteExpired();

        assertThat(repository.countByEventId(old1)).isZero();
        assertThat(repository.countByEventId(old2)).isZero();
        assertThat(repository.countByEventId(old3)).isZero();
        assertThat(repository.countByEventId(fresh1)).isEqualTo(1);
        assertThat(repository.countByEventId(fresh2)).isEqualTo(1);
        assertThat(repository.countByEventId(oldOccurredFreshReceived))
                .as("старый occurredAt при свежем received_at не является причиной удаления")
                .isEqualTo(1);
    }

    /**
     * Сборка свежего события с заданным идентификатором.
     *
     * @param eventId идентификатор события
     * @return заполненное событие {@link AuditEvent}
     */
    private AuditEvent event(UUID eventId) {
        AuditEvent event = new AuditEvent();
        event.setEventId(eventId);
        event.setSchemaVersion(1);
        event.setOccurredAt(Instant.now().minusSeconds(120));
        event.setServiceName("interviewbeater");
        event.setEventType("USER_LOGIN");
        event.setActorUserId("user-42");
        event.setSubjectType("question");
        event.setSubjectId("q-17");
        return event;
    }
}
