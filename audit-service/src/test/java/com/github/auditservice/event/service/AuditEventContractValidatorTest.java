package com.github.auditservice.event.service;

import com.github.auditservice.event.dto.ContractViolation;
import com.github.auditservice.event.entity.AuditEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Юнит-тесты контрактного валидатора на фиксированных часах: каждое правило контракта
 * и граничные значения окна occurredAt.
 */
class AuditEventContractValidatorTest {

    private static final Instant NOW = Instant.parse("2026-11-24T12:00:00Z");

    private final AuditEventContractValidator validator =
            new AuditEventContractValidator(Clock.fixed(NOW, ZoneOffset.UTC));

    @DisplayName("Валидное событие проходит проверку без нарушений")
    @Test
    void validEventPasses() {
        assertThat(validator.validate(validEvent())).isEmpty();
    }

    @DisplayName("occurredAt ровно на границе допустимого сдвига в будущее принимается")
    @Test
    void occurredAtAtSkewBoundaryIsAccepted() {
        AuditEvent event = validEvent();
        event.setOccurredAt(NOW.plus(Duration.ofMinutes(5)));
        assertThat(validator.validate(event)).isEmpty();
    }

    @DisplayName("occurredAt дальше границы допустимого сдвига в будущее отвергается")
    @Test
    void tooFutureOccurredAtRejected() {
        AuditEvent event = validEvent();
        event.setOccurredAt(NOW.plus(Duration.ofMinutes(6)));
        assertThat(fields(validator.validate(event))).contains("occurredAt");
    }

    @DisplayName("null в occurredAt отвергается")
    @Test
    void nullOccurredAtRejected() {
        AuditEvent event = validEvent();
        event.setOccurredAt(null);
        assertThat(fields(validator.validate(event))).contains("occurredAt");
    }

    @DisplayName("schemaVersion, отличная от единицы, отвергается")
    @Test
    void unsupportedSchemaVersionRejected() {
        AuditEvent event = validEvent();
        event.setSchemaVersion(2);
        assertThat(fields(validator.validate(event))).contains("schemaVersion");
    }

    @DisplayName("null в eventId отвергается")
    @Test
    void nullEventIdRejected() {
        AuditEvent event = validEvent();
        event.setEventId(null);
        assertThat(fields(validator.validate(event))).contains("eventId");
    }

    @DisplayName("serviceName из одних пробелов отвергается")
    @Test
    void blankServiceNameRejected() {
        AuditEvent event = validEvent();
        event.setServiceName(" ");
        assertThat(fields(validator.validate(event))).contains("serviceName");
    }

    @DisplayName("serviceName длиннее 100 символов отвергается")
    @Test
    void longServiceNameRejected() {
        AuditEvent event = validEvent();
        event.setServiceName("s".repeat(101));
        assertThat(fields(validator.validate(event))).contains("serviceName");
    }

    @DisplayName("eventType со строчными буквами и подчёркиванием отвергается")
    @Test
    void lowercaseEventTypeRejected() {
        AuditEvent event = validEvent();
        event.setEventType("user_login");
        assertThat(fields(validator.validate(event))).contains("eventType");
    }

    @DisplayName("actorUserId длиннее 64 символов отвергается")
    @Test
    void longActorUserIdRejected() {
        AuditEvent event = validEvent();
        event.setActorUserId("u".repeat(65));
        assertThat(fields(validator.validate(event))).contains("actorUserId");
    }

    @DisplayName("actorUserId из одних пробелов отвергается")
    @Test
    void blankActorUserIdRejected() {
        AuditEvent event = validEvent();
        event.setActorUserId(" ");
        assertThat(fields(validator.validate(event))).contains("actorUserId");
    }

    @DisplayName("null в actorUserId допускается")
    @Test
    void nullActorUserIdAccepted() {
        AuditEvent event = validEvent();
        event.setActorUserId(null);
        assertThat(validator.validate(event)).isEmpty();
    }

    @DisplayName("subject.type длиннее 64 символов отвергается")
    @Test
    void longSubjectTypeRejected() {
        AuditEvent event = validEvent();
        event.setSubjectType("t".repeat(65));
        assertThat(fields(validator.validate(event))).contains("subject.type");
    }

    @DisplayName("subject.id длиннее 64 символов отвергается")
    @Test
    void longSubjectIdRejected() {
        AuditEvent event = validEvent();
        event.setSubjectId("i".repeat(65));
        assertThat(fields(validator.validate(event))).contains("subject.id");
    }

    /**
     * Список имён полей из списка нарушений.
     *
     * @param violations нарушения валидатора {@link ContractViolation}
     * @return имена полей нарушений
     */
    private List<String> fields(List<ContractViolation> violations) {
        return violations.stream().map(ContractViolation::field).toList();
    }

    /**
     * Сборка валидного события, которое тесты далее ломают по одному полю.
     *
     * @return заполненное валидное событие {@link AuditEvent}
     */
    private AuditEvent validEvent() {
        AuditEvent event = new AuditEvent();
        event.setEventId(UUID.randomUUID());
        event.setSchemaVersion(1);
        event.setOccurredAt(NOW.minus(Duration.ofMinutes(1)));
        event.setReceivedAt(NOW);
        event.setServiceName("interviewbeater");
        event.setEventType("USER_LOGIN");
        event.setActorUserId("user-42");
        event.setSubjectType("question");
        event.setSubjectId("q-17");
        return event;
    }
}
