package com.github.auditservice.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Проверки ключей записи/чтения
 */
class ApiKeyPropertiesTest {

    @DisplayName("Пустой ingest-key отвергается IllegalStateException с упоминанием свойства")
    @Test
    void blankIngestKeyFailsFast() {
        ApiKeyProperties properties = new ApiKeyProperties("", "query-key");

        assertThatThrownBy(properties::assertConfigured)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ingest-key");
    }

    @DisplayName("Пустой query-key отвергается IllegalStateException с упоминанием свойства")
    @Test
    void blankQueryKeyFailsFast() {
        ApiKeyProperties properties = new ApiKeyProperties("ingest-key", " ");

        assertThatThrownBy(properties::assertConfigured)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("query-key");
    }

    @DisplayName("Оба заполненных ключа проходят проверку без исключения")
    @Test
    void bothKeysConfiguredDoesNotThrow() {
        ApiKeyProperties properties = new ApiKeyProperties("ingest-key", "query-key");

        assertThatCode(properties::assertConfigured).doesNotThrowAnyException();
    }
}
