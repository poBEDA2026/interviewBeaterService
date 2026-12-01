package com.github.auditservice.exception;

import com.github.auditservice.event.exception.EventContractException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Централизованная обработка исключений REST: все ошибки отдаются в формате RFC 9457 ProblemDetail.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Нарушение контракта события: 400 со списком нарушений в свойстве errors.
     *
     * @param exception исключение {@link EventContractException}
     * @return ответ problem+json с 400
     */
    @ExceptionHandler(EventContractException.class)
    public ProblemDetail eventContract(EventContractException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Событие не проходит контрактную валидацию");
        problem.setTitle("Нарушение контракта события");
        problem.setProperty("errors", exception.getViolations());

        return problem;
    }

    /**
     * Битый JSON в теле запроса: 400.
     *
     * @param exception исключение чтения тела запроса
     * @return ответ problem+json с 400
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail notReadable(HttpMessageNotReadableException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Тело запроса не является корректным JSON");
        problem.setTitle("Некорректный запрос");

        return problem;
    }

    /**
     * Параметр запроса не конвертируется в требуемый тип: 400 с именем параметра.
     *
     * @param exception исключение несовпадения типов
     * @return ответ problem+json с 400
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail typeMismatch(MethodArgumentTypeMismatchException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Некорректное значение параметра " + exception.getName());
        problem.setTitle("Некорректный запрос");

        return problem;
    }

    /**
     * Некорректные аргументы бизнес-логики: 400 с текстом исключения.
     *
     * @param exception исключение {@link IllegalArgumentException}
     * @return ответ problem+json с 400
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail illegalArgument(IllegalArgumentException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
        problem.setTitle("Некорректный запрос");

        return problem;
    }

    /**
     * Ошибка с заданным HTTP-статусом: ProblemDetail с её статусом и reason.
     *
     * @param exception исключение {@link ResponseStatusException}
     * @return ответ problem+json со статусом исключения
     */
    @ExceptionHandler(ResponseStatusException.class)
    public ProblemDetail responseStatus(ResponseStatusException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(exception.getStatusCode(),
                exception.getReason() != null ? exception.getReason() : "Ошибка обработки запроса");
        problem.setTitle(titleFor(exception.getStatusCode().value()));

        return problem;
    }

    /**
     * Все прочие ошибки: 500; ErrorResponse перепробрасывается, чтобы Spring отдал свой ответ.
     *
     * @param exception неперехваченное исключение
     * @return ответ problem+json с 500
     * @throws Exception если ошибка является ErrorResponse и перепробрасывается
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail unexpected(Exception exception) throws Exception {
        if (exception instanceof ErrorResponse) {
            throw exception;
        }

        log.error("Необработанная ошибка запроса", exception);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                "Внутренняя ошибка сервера");
        problem.setTitle("Внутренняя ошибка");

        return problem;
    }

    /**
     * Подбор заголовка ProblemDetail по HTTP-коду статуса.
     *
     * @param statusCode код статуса
     * @return стандартная reason-фраза или «Ошибка»
     */
    private static String titleFor(int statusCode) {
        HttpStatus status = HttpStatus.resolve(statusCode);

        return status != null ? status.getReasonPhrase() : "Ошибка";
    }
}
