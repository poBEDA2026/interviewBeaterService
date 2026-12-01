package com.github.auditservice.ingestion.service;

import com.github.auditservice.TestDbConfig;
import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.event.repository.AuditEventRepository;
import com.github.auditservice.event.exception.EventContractException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверки приёма событий
 */
@SpringBootTest(properties = {
        "audit.security.ingest-key=test-ingest",
        "audit.security.query-key=test-query"
})
@AutoConfigureMockMvc
@Import(TestDbConfig.class)
class IngestionServiceIT {

    @Autowired
    private IngestionService ingestionService;

    @Autowired
    private AuditEventRepository repository;

    @Autowired
    private MockMvc mockMvc;

    @DisplayName("Вставка валидного события возвращает 1 и строку с заполненными полями")
    @Test
    void ingestReturnsOneAndRowPersisted() {
        UUID eventId = UUID.randomUUID();

        int inserted = ingestionService.ingest(List.of(validEvent(eventId, pastInstant())));

        assertThat(inserted).isEqualTo(1);
        AuditEvent stored = repository.findByEventId(eventId).orElseThrow();
        assertThat(stored.getSchemaVersion()).isEqualTo(1);
        assertThat(stored.getServiceName()).isEqualTo("interviewbeater");
        assertThat(stored.getEventType()).isEqualTo("USER_LOGIN");
        assertThat(stored.getReceivedAt()).isNotNull();
    }

    @DisplayName("Повторный приём события с тем же eventId возвращает 0 и оставляет в БД одну строку")
    @Test
    void ingestSameEventIdTwiceInsertsOnce() {
        UUID eventId = UUID.randomUUID();

        int first = ingestionService.ingest(List.of(validEvent(eventId, pastInstant())));
        int second = ingestionService.ingest(List.of(validEvent(eventId, pastInstant())));

        assertThat(first).isEqualTo(1);
        assertThat(second).isEqualTo(0);
        assertThat(repository.findByEventId(eventId)).isPresent();
    }

    @DisplayName("Партия с невалидным событием не записывает в БД ничего, включая валидные события")
    @Test
    void batchWithOneInvalidWritesNothing() {
        UUID validId = UUID.randomUUID();
        UUID invalidId = UUID.randomUUID();
        AuditEvent invalid = validEvent(invalidId, Instant.now().plusSeconds(3600));

        assertThrows(EventContractException.class,
                () -> ingestionService.ingest(List.of(validEvent(validId, pastInstant()), invalid)));

        assertThat(repository.findByEventId(validId)).isEmpty();
        assertThat(repository.findByEventId(invalidId)).isEmpty();
    }

    @DisplayName("Счётчик вставленных учитывает только новые события, дубликаты пропускаются")
    @Test
    void insertedCountSkipsDuplicates() {
        UUID existingId = UUID.randomUUID();
        UUID newId = UUID.randomUUID();
        ingestionService.ingest(List.of(validEvent(existingId, pastInstant())));

        int inserted = ingestionService.ingest(List.of(
                validEvent(existingId, pastInstant()),
                validEvent(newId, pastInstant())));

        assertThat(inserted).isEqualTo(1);
        assertThat(repository.findByEventId(newId)).isPresent();
    }

    @DisplayName("POST через REST пишет строку и возвращает 202 с пустым телом; повторный POST не создаёт вторую строку")
    @Test
    void restPostPersistsRowAndRepeatKeepsSingleRow() throws Exception {
        UUID eventId = UUID.randomUUID();
        String body = """
                {
                  "eventId": "%s",
                  "schemaVersion": 1,
                  "occurredAt": "%s",
                  "serviceName": "interviewbeater",
                  "eventType": "USER_LOGIN",
                  "actorUserId": "user-42",
                  "subject": {"type": "question", "id": "q-17"}
                }
                """.formatted(eventId, Instant.now().minusSeconds(120));

        mockMvc.perform(post("/api/v1/audit/events")
                        .header("X-Api-Key", "test-ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        AuditEvent stored = repository.findByEventId(eventId).orElseThrow();
        assertThat(stored.getActorUserId()).isEqualTo("user-42");

        mockMvc.perform(post("/api/v1/audit/events")
                        .header("X-Api-Key", "test-ingest")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isAccepted());

        assertThat(repository.countByEventId(eventId)).isEqualTo(1);
    }

    /**
     * Время на две минуты раньше текущего — валидный occurredAt.
     */
    private static Instant pastInstant() {
        return Instant.now().minusSeconds(120);
    }

    /**
     * Сборка валидного события с заданными идентификатором и временем.
     *
     * @param eventId идентификатор события
     * @param occurredAt время возникновения события
     * @return заполненное событие {@link AuditEvent}
     */
    private AuditEvent validEvent(UUID eventId, Instant occurredAt) {
        AuditEvent event = new AuditEvent();
        event.setEventId(eventId);
        event.setSchemaVersion(1);
        event.setOccurredAt(occurredAt);
        event.setServiceName("interviewbeater");
        event.setEventType("USER_LOGIN");
        event.setActorUserId("user-42");
        event.setSubjectType("question");
        event.setSubjectId("q-17");
        return event;
    }
}
