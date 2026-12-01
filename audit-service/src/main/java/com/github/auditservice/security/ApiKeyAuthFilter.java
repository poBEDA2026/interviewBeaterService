package com.github.auditservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

/**
 * Аутентификация по заголовку X-Api-Key
 */
public class ApiKeyAuthFilter extends OncePerRequestFilter {

    static final String API_KEY_HEADER = "X-Api-Key";

    private final ApiKeyProperties properties;

    /**
     * Создание фильтра на ключах доступа.
     *
     * @param properties ключи API {@link ApiKeyProperties}
     */
    public ApiKeyAuthFilter(ApiKeyProperties properties) {
        this.properties = properties;
    }

    /**
     * Извлечение X-Api-Key, установка authority INGEST/QUERY и продолжение цепочки.
     *
     * @param request HTTP-запрос
     * @param response HTTP-ответ
     * @param filterChain цепочка фильтров
     * @throws ServletException если последующий фильтр или обработчик бросит исключение
     * @throws IOException если последующий фильтр или обработчик бросит исключение
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String apiKey = request.getHeader(API_KEY_HEADER);

        if (apiKey != null && !apiKey.isBlank()) {
            if (matches(apiKey, properties.ingestKey())) {
                setAuthentication("ingest", "INGEST");
            } else if (matches(apiKey, properties.queryKey())) {
                setAuthentication("query", "QUERY");
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Сравнение ключей в постоянном времени для защиты от timing-атак.
     *
     * @param presented предъявленный ключ
     * @param expected ожидаемый ключ
     * @return true, если ключи совпадают
     */
    private static boolean matches(String presented, String expected) {
        return expected != null && MessageDigest.isEqual(
                presented.getBytes(StandardCharsets.UTF_8), expected.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Установка аутентификации с одним правом в SecurityContext.
     *
     * @param principal имя principal (ingest или query)
     * @param authority выдаваемое право
     */
    private static void setAuthentication(String principal, String authority) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority(authority)));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
