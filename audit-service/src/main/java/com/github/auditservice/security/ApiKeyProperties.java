package com.github.auditservice.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Ключи доступа к API: отдельные для приёма (ingest) и чтения (query)
 */
@ConfigurationProperties("audit.security")
public record ApiKeyProperties(String ingestKey, String queryKey) {

    /**
     * Fail-fast проверка заполненности обоих ключей.
     *
     * @throws IllegalStateException если ingest-key или query-key пуст
     */
    public void assertConfigured() {
        if (isBlank(ingestKey())) {
            throw new IllegalStateException("audit.security.ingest-key не задан (env AUDIT_INGEST_API_KEY)");
        }

        if (isBlank(queryKey())) {
            throw new IllegalStateException("audit.security.query-key не задан (env AUDIT_QUERY_API_KEY)");
        }
    }

    /**
     * Проверка, что строка пустая или состоит из одних пробелов.
     *
     * @param value проверяемая строка
     * @return true, если строка null или пустая
     */
    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
