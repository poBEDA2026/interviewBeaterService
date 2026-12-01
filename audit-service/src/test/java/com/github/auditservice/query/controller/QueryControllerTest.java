package com.github.auditservice.query.controller;

import com.github.auditservice.config.SecurityConfig;
import com.github.auditservice.query.dto.AuditEventFilter;
import com.github.auditservice.query.dto.AuditEventView;
import com.github.auditservice.query.dto.PageResponse;
import com.github.auditservice.query.service.QueryService;
import com.github.auditservice.security.ApiKeyAuthFilter;
import com.github.auditservice.security.ApiKeyProperties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Проверки контроллера чтения: авторизация по X-Api-Key, валидация параметров
 * пагинации и дат, JSON {@link PageResponse} и {@link AuditEventView}.
 */
@WebMvcTest(controllers = QueryController.class, properties = {
        "audit.security.ingest-key=test-ingest",
        "audit.security.query-key=test-query"
})
@Import({SecurityConfig.class, ApiKeyAuthFilter.class})
@EnableConfigurationProperties(ApiKeyProperties.class)
class QueryControllerTest {

    private static final String API_KEY_HEADER = "X-Api-Key";
    private static final String INGEST_KEY = "test-ingest";
    private static final String QUERY_KEY = "test-query";
    private static final String EVENT_ID = "7e5a1a26-0e6b-4c8e-9dbf-1a1e0f9e8d21";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private QueryService queryService;

    @DisplayName("Список с query-ключом возвращает JSON страницы и передаёт фильтр из параметров запроса в сервис")
    @Test
    void listWithQueryKeyReturnsPageResponseJson() throws Exception {
        when(queryService.findEvents(any(AuditEventFilter.class), eq(0), eq(20)))
                .thenReturn(new PageResponse<>(List.of(view()), 0, 20, 1, 1, true));

        mockMvc.perform(get("/api/v1/audit/events")
                        .header(API_KEY_HEADER, QUERY_KEY)
                        .param("service", "interviewbeater")
                        .param("type", "USER_LOGIN")
                        .param("from", "2026-11-01T00:00:00Z")
                        .param("to", "2026-11-30T00:00:00Z")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.last").value(true))
                .andExpect(jsonPath("$.content[0].eventId").value(EVENT_ID))
                .andExpect(jsonPath("$.content[0].serviceName").value("interviewbeater"))
                .andExpect(jsonPath("$.content[0].actorUserId").value("user-42"));

        ArgumentCaptor<AuditEventFilter> captor = ArgumentCaptor.captor();
        verify(queryService).findEvents(captor.capture(), eq(0), eq(20));
        AuditEventFilter filter = captor.getValue();

        assertThat(filter.serviceName()).isEqualTo("interviewbeater");
        assertThat(filter.eventType()).isEqualTo("USER_LOGIN");
        assertThat(filter.from()).isEqualTo(Instant.parse("2026-11-01T00:00:00Z"));
        assertThat(filter.to()).isEqualTo(Instant.parse("2026-11-30T00:00:00Z"));
    }

    @DisplayName("Список с ingest-ключом вместо query-ключа отклоняется с 403 и problem+json")
    @Test
    void listWithIngestKeyIsForbidden() throws Exception {
        mockMvc.perform(get("/api/v1/audit/events")
                        .header(API_KEY_HEADER, INGEST_KEY))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(queryService);
    }

    @DisplayName("Список без ключа отклоняется с 401 и problem+json")
    @Test
    void listWithoutKeyIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/audit/events"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(queryService);
    }

    @DisplayName("size=0 отвергается с 400 и problem+json")
    @Test
    void zeroSizeIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/audit/events")
                        .header(API_KEY_HEADER, QUERY_KEY)
                        .param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(queryService);
    }

    @DisplayName("size больше 100 отвергается с 400 и problem+json")
    @Test
    void oversizeIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/audit/events")
                        .header(API_KEY_HEADER, QUERY_KEY)
                        .param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(queryService);
    }

    @DisplayName("Отрицательный page отвергается с 400 и problem+json")
    @Test
    void negativePageIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/audit/events")
                        .header(API_KEY_HEADER, QUERY_KEY)
                        .param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(queryService);
    }

    @DisplayName("from позже to: IllegalArgumentException сервиса оборачивается в 400 с её сообщением")
    @Test
    void fromAfterToIsBadRequest() throws Exception {
        when(queryService.findEvents(any(AuditEventFilter.class), anyInt(), anyInt()))
                .thenThrow(new IllegalArgumentException("from позже to"));

        mockMvc.perform(get("/api/v1/audit/events")
                        .header(API_KEY_HEADER, QUERY_KEY)
                        .param("from", "2026-01-02T00:00:00Z")
                        .param("to", "2026-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("from позже to"));
    }

    @DisplayName("Некорректный from, не парсящийся в Instant, отвергается с 400 и problem+json")
    @Test
    void malformedFromIsBadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/audit/events")
                        .header(API_KEY_HEADER, QUERY_KEY)
                        .param("from", "not-an-instant"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        verifyNoInteractions(queryService);
    }

    @DisplayName("Неизвестный eventId возвращает 404 problem+json с сообщением о событии")
    @Test
    void unknownEventIdIsNotFound() throws Exception {
        when(queryService.findByEventId(UUID.fromString(EVENT_ID))).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/v1/audit/events/" + EVENT_ID)
                        .header(API_KEY_HEADER, QUERY_KEY))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Аудит-событие не найдено: " + EVENT_ID));
    }

    @DisplayName("Известный eventId возвращает 200 с JSON представления события")
    @Test
    void knownEventIdReturnsViewJson() throws Exception {
        when(queryService.findByEventId(UUID.fromString(EVENT_ID))).thenReturn(Optional.of(view()));

        mockMvc.perform(get("/api/v1/audit/events/" + EVENT_ID)
                        .header(API_KEY_HEADER, QUERY_KEY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value(EVENT_ID))
                .andExpect(jsonPath("$.serviceName").value("interviewbeater"))
                .andExpect(jsonPath("$.actorUserId").value("user-42"));
    }

    /**
     * Сборка тестового представления события {@link AuditEventView}.
     *
     * @return заполненное представление события
     */
    private static AuditEventView view() {
        return new AuditEventView(
                UUID.fromString(EVENT_ID),
                1,
                Instant.parse("2026-11-25T11:58:00Z"),
                Instant.parse("2026-11-25T12:00:01Z"),
                "interviewbeater",
                "USER_LOGIN",
                "user-42",
                "question",
                "q-17");
    }
}
