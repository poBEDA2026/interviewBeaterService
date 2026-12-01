package com.github.auditservice.security;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Юнит-тесты API-key фильтра: выдача прав INGEST/QUERY по ключу
 * и неаутентифицированное состояние без валидного ключа.
 */
class ApiKeyAuthFilterTest {

    private static final String INGEST_KEY = "test-ingest-key";
    private static final String QUERY_KEY = "test-query-key";

    private final ApiKeyAuthFilter filter = new ApiKeyAuthFilter(new ApiKeyProperties(INGEST_KEY, QUERY_KEY));

    /**
     * Очистка SecurityContext после каждого теста, чтобы проверки не зависели от порядка.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @DisplayName("Ingest-ключ аутентифицирует запрос как ingest с правом INGEST")
    @Test
    void ingestKeyGrantsIngestAuthority() throws ServletException, IOException {
        MockHttpServletRequest request = requestWithKey(INGEST_KEY);

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> { });

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getName()).isEqualTo("ingest");
        assertThat(authentication.getAuthorities())
                .extracting(Object::toString)
                .containsExactly("INGEST");
    }

    @DisplayName("Query-ключ аутентифицирует запрос как query с правом QUERY")
    @Test
    void queryKeyGrantsQueryAuthority() throws ServletException, IOException {
        MockHttpServletRequest request = requestWithKey(QUERY_KEY);

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> { });

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.getName()).isEqualTo("query");
        assertThat(authentication.getAuthorities())
                .extracting(Object::toString)
                .containsExactly("QUERY");
    }

    @DisplayName("Чужой ключ оставляет запрос неаутентифицированным")
    @Test
    void wrongKeyLeavesRequestUnauthenticated() throws ServletException, IOException {
        MockHttpServletRequest request = requestWithKey("someone-elses-key");

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> { });

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @DisplayName("Отсутствие заголовка X-Api-Key оставляет запрос неаутентифицированным")
    @Test
    void missingHeaderLeavesRequestUnauthenticated() throws ServletException, IOException {
        MockHttpServletRequest request = new MockHttpServletRequest();

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> { });

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    /**
     * Сборка запроса с заголовком X-Api-Key.
     *
     * @param apiKey значение ключа для заголовка
     * @return запрос с заданным ключом в заголовке
     */
    private static MockHttpServletRequest requestWithKey(String apiKey) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Api-Key", apiKey);
        return request;
    }
}
