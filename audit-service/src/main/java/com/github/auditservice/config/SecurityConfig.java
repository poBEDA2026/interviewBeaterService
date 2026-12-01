package com.github.auditservice.config;

import com.github.auditservice.security.ApiKeyAuthFilter;
import com.github.auditservice.security.ApiKeyProperties;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import tools.jackson.databind.ObjectMapper;

/**
 * Stateless security-цепочка: X-Api-Key → authority INGEST/QUERY.
 * Фильтр создаётся инлайн (не как bean), чтобы Boot не регистрировал его повторно
 * в servlet-цепочке. 401/403 отдаются в формате RFC 9457 ProblemDetail.
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(ApiKeyProperties.class)
public class SecurityConfig {

    private final ApiKeyProperties properties;
    private final ObjectMapper objectMapper;

    /**
     * Сборка конфигурации безопасности.
     *
     * @param properties ключи доступа API для фильтра X-Api-Key {@link ApiKeyProperties}
     * @param objectMapper маппер для записи ProblemDetail в ответ
     */
    public SecurityConfig(ApiKeyProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /**
     * Построение stateless security-цепочки: фильтр X-Api-Key, права INGEST/QUERY
     * и permitAll на health, документацию и /error.
     *
     * @param http конструктор security-цепочки
     * @return собранная security-цепочка {@link SecurityFilterChain}
     * @throws Exception если настройка HTTP Security не может быть применена
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        properties.assertConfigured();
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new ApiKeyAuthFilter(properties), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.POST, "/api/v1/audit/events", "/api/v1/audit/events/batch")
                            .hasAuthority("INGEST")
                        .requestMatchers(HttpMethod.GET, "/api/v1/audit/events", "/api/v1/audit/events/*")
                            .hasAuthority("QUERY")
                        .requestMatchers("/actuator/health", "/api/docs/**", "/api/swagger-ui.html",
                                "/api/swagger-ui/**", "/error").permitAll()
                        .anyRequest().denyAll())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(problemEntryPoint())
                        .accessDeniedHandler(problemAccessDeniedHandler()));

        return http.build();
    }

    /**
     * Обработчик неаутентифицированного доступа: 401 в формате ProblemDetail.
     *
     * @return точка входа для 401
     */
    private AuthenticationEntryPoint problemEntryPoint() {
        return (request, response, authenticationException) -> writeProblem(response, HttpStatus.UNAUTHORIZED,
                "Требуется действующий заголовок X-Api-Key");
    }

    /**
     * Обработчик отказа в доступе: 403 в формате ProblemDetail.
     *
     * @return обработчик 403
     */
    private AccessDeniedHandler problemAccessDeniedHandler() {
        return (request, response, accessDeniedException) -> writeProblem(response, HttpStatus.FORBIDDEN,
                "Ключ не имеет прав на эту операцию");
    }

    /**
     * Запись ProblemDetail с заданным статусом в HTTP-ответ.
     *
     * @param response HTTP-ответ
     * @param status HTTP-статус ошибки
     * @param typeUri URI типа ошибки
     * @param detail человекочитаемое описание ошибки
     * @throws IOException если запись тела в ответ не удалась
     */
    private void writeProblem(HttpServletResponse response, HttpStatus status, String detail)
            throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(status.getReasonPhrase());

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());

        objectMapper.writeValue(response.getWriter(), problem);
    }
}
