package ru.practicum.ewm.main.api;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.LocalDateTime;
import java.util.List;

@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleDataConflict(DataIntegrityViolationException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error(
                HttpStatus.CONFLICT, "The operation violates a data constraint", List.of()));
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
        return super.handleExceptionInternal(exception, error(status, message, errors), headers, statusCode, request);
    }

    private ApiError error(HttpStatus status, String message, List<String> errors) {
        return new ApiError(status.name(), status.getReasonPhrase(), message, ApiTime.now(), errors);
    }

    public record ApiError(String status, String reason, String message, LocalDateTime timestamp, List<String> errors) {
    }
}
