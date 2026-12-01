package com.github.auditservice.ingestion.controller;

import com.github.auditservice.event.entity.AuditEvent;
import com.github.auditservice.event.service.AuditEventContractValidator;
import com.github.auditservice.ingestion.dto.IngestEventRequest;
import com.github.auditservice.ingestion.mapper.IngestEventMapper;
import com.github.auditservice.ingestion.service.IngestionService;
import com.github.auditservice.security.ApiKeyAuthFilter;
import com.github.auditservice.security.ApiKeyProperties;
import com.github.auditservice.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверки контроллера приёма: авторизация по X-Api-Key, контракт ошибок problem+json
 * и маппинг запроса в {@link AuditEvent}.
 */
@WebMvcTest(controllers = IngestionController.class, properties = {
        "audit.security.ingest-key=test-ingest",
        "audit.security.query-key=test-query"
})
@Import({SecurityConfig.class, ApiKeyAuthFilter.class, AuditEventContractValidator.class, IngestEventMapper.class})
@EnableConfigurationProperties(ApiKeyProperties.class)
class IngestionControllerTest {

    private static final String API_KEY_HEADER = "X-Api-Key";
    private static final String INGEST_KEY = "test-ingest";
    private static final String QUERY_KEY = "test-query";
    private static final Instant FIXED_NOW = Instant.parse("2026-11-25T12:00:00Z");

    private static final String EVENT_ID = "7e5a1a26-0e6b-4c8e-9dbf-1a1e0f9e8d21";

    private static final String VALID_EVENT_JSON = """
            {
              "eventId": "%s",
              "schemaVersion": 1,
              "occurredAt": "2026-11-25T11:58:00Z",
              "serviceName": "interviewbeater",
              "eventType": "USER_LOGIN",
              "actorUserId": "user-42",
              "subject": {"type": "question", "id": "q-17"}
            }
            """.formatted(EVENT_ID);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IngestionService ingestionService;

    @DisplayName("Фиксированные часы для валидатора, чтобы срез не зависел от реального времени")
    @TestConfiguration
    static class FixedClockConfig {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        }
    }

    @DisplayName("Приём валидного события с ingest-ключом: 202 и все поля запроса доезжают до сервиса")
    @Test
    void validEventWithIngestKeyIsAccepted() throws Exception {
        mockMvc.perform(post("/api/v1/audit/events")
                        .header(API_KEY_HEADER, INGEST_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isAccepted());

        ArgumentCaptor<List<AuditEvent>> captor = ArgumentCaptor.captor();
        verify(ingestionService).ingest(captor.capture());
        AuditEvent event = captor.getValue().get(0);
        assertThat(event.getEventId()).isEqualTo(UUID.fromString(EVENT_ID));
        assertThat(event.getSchemaVersion()).isEqualTo(1);
        assertThat(event.getOccurredAt()).isEqualTo(Instant.parse("2026-11-25T11:58:00Z"));
        assertThat(event.getServiceName()).isEqualTo("interviewbeater");
        assertThat(event.getEventType()).isEqualTo("USER_LOGIN");
        assertThat(event.getActorUserId()).isEqualTo("user-42");
        assertThat(event.getSubjectType()).isEqualTo("question");
        assertThat(event.getSubjectId()).isEqualTo("q-17");
    }

    @DisplayName("Приём с query-ключом вместо ingest-ключа отклоняется с 403 и problem+json")
    @Test
    void validEventWithQueryKeyIsForbidden() throws Exception {
        mockMvc.perform(post("/api/v1/audit/events")
                        .header(API_KEY_HEADER, QUERY_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @DisplayName("Приём без заголовка X-Api-Key отклоняется с 401 и problem+json")
    @Test
    void validEventWithoutKeyIsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/v1/audit/events")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_EVENT_JSON))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @DisplayName("occurredAt в будущем отвергается с 400, полем occurredAt в problem+json и без вызова сервиса")
    @Test
    void futureOccurredAtIsRejectedWithField() throws Exception {
        String futureJson = VALID_EVENT_JSON
                .replace("2026-11-25T11:58:00Z", "2026-11-25T13:00:00Z");

        mockMvc.perform(post("/api/v1/audit/events")
                        .header(API_KEY_HEADER, INGEST_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(futureJson))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("occurredAt"));

        verifyNoInteractions(ingestionService);
    }

    @DisplayName("Партия больше 100 событий отвергается с 400 и полем batch, сервис не вызывается")
    @Test
    void batchOver100EventsIsRejected() throws Exception {
        String batch = "[" + String.join(",", Collections.nCopies(101, VALID_EVENT_JSON)) + "]";

        mockMvc.perform(post("/api/v1/audit/events/batch")
                        .header(API_KEY_HEADER, INGEST_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batch))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("batch"));

        verifyNoInteractions(ingestionService);
    }

    @DisplayName("Битый JSON отвергается с 400 и problem+json, сервис не вызывается")
    @Test
    void malformedJsonBodyIsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/audit/events")
                        .header(API_KEY_HEADER, INGEST_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"eventId\": не-json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(ingestionService);
    }

    @DisplayName("Маппер переносит все поля запроса в событие")
    @Test
    void toAuditEventMapsAllFields() {
        IngestEventRequest request = new IngestEventRequest(
                UUID.fromString(EVENT_ID),
                1,
                Instant.parse("2026-11-25T11:58:00Z"),
                "interviewbeater",
                "USER_LOGIN",
                "user-42",
                new IngestEventRequest.Subject("question", "q-17"));

        AuditEvent event = new IngestEventMapper().toAuditEvent(request);

        assertThat(event.getEventId()).isEqualTo(UUID.fromString(EVENT_ID));
        assertThat(event.getSchemaVersion()).isEqualTo(1);
        assertThat(event.getOccurredAt()).isEqualTo(Instant.parse("2026-11-25T11:58:00Z"));
        assertThat(event.getServiceName()).isEqualTo("interviewbeater");
        assertThat(event.getEventType()).isEqualTo("USER_LOGIN");
        assertThat(event.getActorUserId()).isEqualTo("user-42");
        assertThat(event.getSubjectType()).isEqualTo("question");
        assertThat(event.getSubjectId()).isEqualTo("q-17");
    }
}
