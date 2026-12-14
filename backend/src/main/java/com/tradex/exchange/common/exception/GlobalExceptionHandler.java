package com.tradex.exchange.common.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.http.converter.HttpMessageNotReadableException;

import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import com.tradex.exchange.papertrading.exception
    .PaperQuoteUnavailableException;
import org.springframework.dao.OptimisticLockingFailureException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Handle validation errors
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(
        MethodArgumentNotValidException exception,
        HttpServletRequest request
    ) {

        Map<String, String> errors = new LinkedHashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                    errors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage()
                    )
                );

        ApiError response = new ApiError(
            Instant.now(),
            400,
            "Bad Request",
            "Request validation failed",
            request.getRequestURI(),
            errors
        );

        return ResponseEntity.badRequest().body(response);
    }

    // Handle business logic exceptions
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ApiError> handleResponseStatus(
        ResponseStatusException exception,
        HttpServletRequest request
    ) {

        int statusCode = exception.getStatusCode().value();

        HttpStatus status = HttpStatus.resolve(statusCode);

        Map<String, String> details =
            exception instanceof PaperQuoteUnavailableException
                ? Map.of(
                    "code",
                    PaperQuoteUnavailableException.CODE,
                    "outcome",
                    PaperQuoteUnavailableException.OUTCOME
                )
                : Map.of();

        ApiError response = new ApiError(
            Instant.now(),
            statusCode,
            status != null ? status.getReasonPhrase() : "Error",
            exception.getReason(),
            request.getRequestURI(),
            details
        );

        return ResponseEntity
                .status(statusCode)
                .body(response);
    }

    // Handle invalid JSON
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleInvalidJson(
        HttpMessageNotReadableException exception,
        HttpServletRequest request
    ) {

        ApiError response = new ApiError(
            Instant.now(),
            400,
            "Bad Request",
            "Invalid JSON request body",
            request.getRequestURI(),
            Map.of()
        );

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
public ResponseEntity<ApiError> handleOptimisticLocking(
    OptimisticLockingFailureException exception,
    HttpServletRequest request
) {

    ApiError response = new ApiError(
        Instant.now(),
        409,
        "Conflict",
        "Resource was modified by another request. Please retry.",
        request.getRequestURI(),
        Map.of()
    );

    return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(response);
}

    // Handle invalid parameter values
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(
        MethodArgumentTypeMismatchException exception,
        HttpServletRequest request
    ) {

        ApiError response = new ApiError(
            Instant.now(),
            400,
            "Bad Request",
            "Invalid request parameter",
            request.getRequestURI(),
            Map.of(exception.getName(), "Invalid value")
        );

        return ResponseEntity.badRequest().body(response);
    }
}