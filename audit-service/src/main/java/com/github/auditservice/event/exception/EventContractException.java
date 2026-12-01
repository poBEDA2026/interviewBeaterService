package com.github.auditservice.event.exception;

import com.github.auditservice.event.dto.ContractViolation;

import java.util.List;

/**
 * Бросается, когда событие не проходит контрактную валидацию
 */
public class EventContractException extends RuntimeException {

    private final List<ContractViolation> violations;

    /**
     * Создание исключения со списком нарушений.
     *
     * @param violations нарушения контракта {@link ContractViolation}
     */
    public EventContractException(List<ContractViolation> violations) {
        super("Нарушение контракта события: " + violations);
        this.violations = List.copyOf(violations);
    }

    /**
     * Нарушения контракта, из-за которых событие отклонено.
     *
     * @return неизменяемый список нарушений {@link ContractViolation}
     */
    public List<ContractViolation> getViolations() {
        return violations;
    }
}
