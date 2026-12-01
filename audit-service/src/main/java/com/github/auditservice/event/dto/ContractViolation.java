package com.github.auditservice.event.dto;

/**
 * Нарушенное правило контракта события
 */
public record ContractViolation(String field, String message) {
}
