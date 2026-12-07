package ru.practicum.ewm.main.api;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataConflict(DataIntegrityViolationException exception, WebRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(logAndCreateError(
                exception, HttpStatus.CONFLICT, "The operation violates a data constraint", List.of(), request));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiError> handleConstraintViolation(ConstraintViolationException exception, WebRequest request) {
        List<String> errors = exception.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .sorted()
                .toList();
        return ResponseEntity.badRequest().body(logAndCreateError(
                exception, HttpStatus.BAD_REQUEST, "Request parameters failed validation", errors, request));
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, Object body, HttpHeaders headers,
                                                            HttpStatusCode statusCode, WebRequest request) {
        HttpStatus status = HttpStatus.valueOf(statusCode.value());
        String message = status.getReasonPhrase();
        List<String> errors = List.of();
        if (exception instanceof ResponseStatusException responseException && responseException.getReason() != null) {
            message = responseException.getReason();
        } else if (exception instanceof MethodArgumentNotValidException validationException) {
            message = "Request body failed validation";
            errors = validationException.getBindingResult().getFieldErrors().stream()
                    .map(field -> field.getField() + ": " + field.getDefaultMessage())
                    .toList();
        }
        ApiError apiError = logAndCreateError(exception, status, message, errors, request);
        return super.handleExceptionInternal(exception, apiError, headers, statusCode, request);
    }

    private ApiError logAndCreateError(Exception exception, HttpStatus status, String message,
                                       List<String> errors, WebRequest request) {
        String endpoint = request.getDescription(false);
        if (request instanceof ServletWebRequest servletWebRequest) {
            var servletRequest = servletWebRequest.getRequest();
            endpoint = servletRequest.getMethod() + " " + servletRequest.getRequestURI();
        }
        if (status.is5xxServerError()) {
            LOG.error("HTTP {} {}: {}", status.value(), endpoint, message, exception);
        } else {
            LOG.warn("HTTP {} {} ({}): {}", status.value(), endpoint, exception.getClass().getSimpleName(), message);
        }
        return new ApiError(status.name(), status.getReasonPhrase(), message, ApiTime.now(), errors);
    }

    public record ApiError(String status, String reason, String message, LocalDateTime timestamp, List<String> errors) {
    }
}
