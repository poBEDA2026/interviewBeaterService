package com.github.auditservice.query.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Событие не найдено по eventId
 */
public class EventNotFoundException extends ResponseStatusException {

    /**
     * Создание исключения 404 с сообщением о ненайденном событии.
     *
     * @param eventId идентификатор события для текста ошибки
     */
    public EventNotFoundException(String eventId) {
        super(HttpStatus.NOT_FOUND, "Аудит-событие не найдено: " + eventId);
    }
}
