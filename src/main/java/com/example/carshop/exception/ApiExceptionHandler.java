package com.example.carshop.exception;

import com.example.carshop.dto.ApiError;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Object> domainError(ApiException ex) {
        return error(ex.getStatus(), ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> conflict() {
        return error(HttpStatus.CONFLICT, "Duplicate value or resource still in use");
    }

    @ExceptionHandler(UncheckedIOException.class)
    public ResponseEntity<Object> storageError(UncheckedIOException ex) {
        log.error("Photo storage failed", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Photo storage failed");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
            .forEach(field -> fields.putIfAbsent(field.getField(), field.getDefaultMessage()));
        return handleExceptionInternal(ex, new ApiError(status.value(), "Validation failed", fields),
            headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
                                                           HttpStatusCode status, WebRequest request) {
        if (body instanceof ApiError) {
            return ResponseEntity.status(status).headers(headers).contentType(MediaType.APPLICATION_JSON).body(body);
        }
        String message = body instanceof ProblemDetail problem ? problem.getDetail() : null;
        if (message == null || status.is5xxServerError()) {
            message = HttpStatus.valueOf(status.value()).getReasonPhrase();
        }
        return ResponseEntity.status(status).headers(headers).contentType(MediaType.APPLICATION_JSON)
            .body(new ApiError(status.value(), message));
    }

    private ResponseEntity<Object> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
            .body(new ApiError(status.value(), message));
    }
}
