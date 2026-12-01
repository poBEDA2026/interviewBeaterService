package com.github.auditservice.event.service;

import com.github.auditservice.event.dto.ContractViolation;
import com.github.auditservice.event.entity.AuditEvent;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Контрактная валидация одного события (правила дизайн-документа, раздел «Контракт события»).
 * Пустой список нарушений = событие валидно.
 */
@Component
public class AuditEventContractValidator {

    private static final Pattern EVENT_TYPE_PATTERN = Pattern.compile("^[A-Z][A-Z0-9_]{0,99}$");
    private static final int MAX_SERVICE_NAME = 100;
    private static final int MAX_FIELD_LENGTH = 64;
    private static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(5);

    private final Clock clock;

    /**
     * Создание валидатора на заданных часах.
     *
     * @param clock часы для проверки сдвига occurredAt в будущее
     */
    public AuditEventContractValidator(Clock clock) {
        this.clock = clock;
    }

    /**
     * Проверка события на соблюдение всех правил контракта.
     *
     * @param event событие {@link AuditEvent}
     * @return список нарушений {@link ContractViolation}, пустой для валидного события
     */
    public List<ContractViolation> validate(AuditEvent event) {
        List<ContractViolation> violations = new ArrayList<>();

        if (event.getEventId() == null) {
            violations.add(new ContractViolation("eventId", "обязателен (UUID)"));
        }

        if (event.getOccurredAt() == null) {
            violations.add(new ContractViolation("occurredAt", "обязателен (ISO-8601)"));
        } else if (event.getOccurredAt().isAfter(clock.instant().plus(MAX_FUTURE_SKEW))) {
            violations.add(new ContractViolation("occurredAt",
                    "не может быть в будущем далее чем на %d минут".formatted(MAX_FUTURE_SKEW.toMinutes())));
        }

        if (isBlank(event.getServiceName())) {
            violations.add(new ContractViolation("serviceName", "обязателен (1..100 символов)"));
        } else if (event.getServiceName().length() > MAX_SERVICE_NAME) {
            violations.add(new ContractViolation("serviceName",
                    "длиннее %d символов".formatted(MAX_SERVICE_NAME)));
        }

        if (isBlank(event.getEventType())) {
            violations.add(new ContractViolation("eventType", "обязателен: ^[A-Z][A-Z0-9_]{0,99}$"));
        } else if (!EVENT_TYPE_PATTERN.matcher(event.getEventType()).matches()) {
            violations.add(new ContractViolation("eventType",
                    "должен матчить ^[A-Z][A-Z0-9_]{0,99}$ (верхний регистр, цифры, подчёркивание)"));
        }

        if (event.getActorUserId() != null) {
            if (isBlank(event.getActorUserId())) {
                violations.add(new ContractViolation("actorUserId",
                        "пустой, когда задан (строка 1..%d)".formatted(MAX_FIELD_LENGTH)));
            } else if (event.getActorUserId().length() > MAX_FIELD_LENGTH) {
                violations.add(new ContractViolation("actorUserId",
                        "длиннее %d символов".formatted(MAX_FIELD_LENGTH)));
            }
        }

        if (event.getSubjectType() != null && event.getSubjectType().length() > MAX_FIELD_LENGTH) {
            violations.add(new ContractViolation("subject.type",
                    "длиннее %d символов".formatted(MAX_FIELD_LENGTH)));
        }
        if (event.getSubjectId() != null && event.getSubjectId().length() > MAX_FIELD_LENGTH) {
            violations.add(new ContractViolation("subject.id",
                    "длиннее %d символов".formatted(MAX_FIELD_LENGTH)));
        }

        return violations;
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
