package com.github.auditservice.event.repository;

import com.github.auditservice.event.entity.AuditEvent;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Идемпотентная батч-запись событий: дубликаты по event_id пропускаются
 */
@Repository
public class AuditEventInsertRepository {

    private static final String INSERT_SQL = """
            INSERT INTO audit_event (event_id, schema_version, occurred_at, received_at, service_name,
                                     event_type, actor_user_id, subject_type, subject_id)
            VALUES (?, ?, ?, now(), ?, ?, ?, ?, ?)
            ON CONFLICT (event_id) DO NOTHING
            """;

    private final JdbcTemplate jdbcTemplate;

    /**
     * Создание репозитория на JDBC-шаблоне.
     *
     * @param jdbcTemplate шаблон JDBC для батч-вставки
     */
    public AuditEventInsertRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Идемпотентная вставка батча: события с уже существующим event_id пропускаются.
     *
     * @param events события для вставки {@link AuditEvent}
     * @return число фактически вставленных строк
     */
    public int insertAll(List<AuditEvent> events) {
        if (events.isEmpty()) {
            return 0;
        }

        int[] results = jdbcTemplate.batchUpdate(INSERT_SQL, new BatchPreparedStatementSetter() {
            @Override
            public void setValues(PreparedStatement ps, int i) throws SQLException {
                AuditEvent event = events.get(i);
                ps.setObject(1, event.getEventId());
                ps.setInt(2, event.getSchemaVersion());
                ps.setObject(3, OffsetDateTime.ofInstant(event.getOccurredAt(), ZoneOffset.UTC));
                ps.setString(4, event.getServiceName());
                ps.setString(5, event.getEventType());
                setNullableString(ps, 6, event.getActorUserId());
                setNullableString(ps, 7, event.getSubjectType());
                setNullableString(ps, 8, event.getSubjectId());
            }

            @Override
            public int getBatchSize() {
                return events.size();
            }
        });
        int inserted = 0;

        for (int result : results) {
            if (result > 0) {
                inserted++;
            }
        }

        return inserted;
    }

    /**
     * Установка строкового параметра запроса с учётом null.
     *
     * @param ps подготовленный запрос
     * @param index позиция параметра, начиная с 1
     * @param value значение параметра или null
     * @throws SQLException если установка параметра не удалась
     */
    private static void setNullableString(PreparedStatement ps, int index, String value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.VARCHAR);
        } else {
            ps.setString(index, value);
        }
    }
}
