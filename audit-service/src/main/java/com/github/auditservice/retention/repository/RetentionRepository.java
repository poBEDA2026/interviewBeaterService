package com.github.auditservice.retention.repository;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

/**
 * Порционное удаление старых событий
 */
@Repository
public class RetentionRepository {

    private static final String DELETE_BATCH_SQL = """
            DELETE FROM audit_event WHERE id IN (
                SELECT id FROM audit_event WHERE received_at < :cutoff ORDER BY id LIMIT :limit
            )
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    /**
     * Создание репозитория на JDBC-шаблоне с именованными параметрами.
     *
     * @param jdbcTemplate шаблон JDBC для порционного удаления
     */
    public RetentionRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Удаление одной порции событий старее порога по received_at.
     *
     * @param cutoff порог received_at: события с временем раньше него удаляются
     * @param limit максимальный размер порции
     * @return число строк, удалённых этой порцией
     */
    @Transactional
    public int deleteBatch(Instant cutoff, int limit) {
        return jdbcTemplate.update(DELETE_BATCH_SQL, Map.of(
                "cutoff", OffsetDateTime.ofInstant(cutoff, ZoneOffset.UTC),
                "limit", limit));
    }
}
