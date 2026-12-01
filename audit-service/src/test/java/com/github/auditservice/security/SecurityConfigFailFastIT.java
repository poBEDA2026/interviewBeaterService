package com.github.auditservice.security;

import com.github.auditservice.config.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Проверки старта контекста
 */
class SecurityConfigFailFastIT {

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withUserConfiguration(SecurityConfig.class)
            .withBean(ObjectMapper.class, () -> JsonMapper.shared());

    @DisplayName("Контекст не стартует, когда ingest-key не задан")
    @Test
    void contextFailsToStartWhenIngestKeyIsBlank() {
        runner.run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .hasMessageContaining("audit.security.ingest-key не задан");
        });
    }

    @DisplayName("Контекст не стартует, когда задан только ingest-key, а query-key пуст")
    @Test
    void contextFailsToStartWhenQueryKeyIsBlank() {
        runner.withPropertyValues("audit.security.ingest-key=real-ingest").run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .hasMessageContaining("audit.security.query-key не задан");
        });
    }

    @DisplayName("Контекст стартует и содержит бин securityFilterChain, когда оба ключа заданы")
    @Test
    void contextStartsWithBothKeysConfigured() {
        runner.withPropertyValues(
                "audit.security.ingest-key=real-ingest",
                "audit.security.query-key=real-query").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasBean("securityFilterChain");
            assertThat(context.getBean("securityFilterChain")).isInstanceOf(SecurityFilterChain.class);
        });
    }
}
