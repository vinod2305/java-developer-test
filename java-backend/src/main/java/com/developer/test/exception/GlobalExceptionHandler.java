package com.developer.test.exception;

import com.developer.test.dto.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Centralised exception handler that converts unhandled exceptions into
 * structured {@link ErrorResponse} JSON rather than Spring's default
 * whitelabel error page.
 *
 * <p>Controllers handle expected validation errors inline; this class covers
 * the unexpected cases (malformed JSON, wrong path variable type, etc.).
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Handles malformed or unreadable JSON request bodies.
     * Example: {@code POST /api/users} with {@code body = "{bad json}"}.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMalformedJson(HttpMessageNotReadableException ex) {
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse("Malformed JSON request body"));
    }

    /**
     * Handles path variable type mismatches.
     * Example: {@code GET /api/users/abc} where {@code abc} cannot be parsed as {@code int}.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = "Invalid value '" + ex.getValue() + "' for parameter '" + ex.getName() + "'";
        return ResponseEntity
                .badRequest()
                .body(new ErrorResponse(message));
    }

    /**
     * Catch-all for any unhandled exception — returns 500 without leaking
     * internal stack trace details to the client.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex) {
        log.error("Unhandled exception: {}", ex.getMessage(), ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("Internal server error"));
    }
}
