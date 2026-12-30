package com.payment_service.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
public class PaymentGlobalException {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFoundException(ResourceNotFoundException exception,HttpServletRequest servletRequest){
        return buildErrorResponse(exception,servletRequest,HttpStatus.NOT_FOUND);
    }

    private ResponseEntity<ErrorResponse> buildErrorResponse(Exception exception,HttpServletRequest servletRequest,HttpStatus httpStatus){
        ErrorResponse errorResponse = ErrorResponse.builder()
                .message(exception.getMessage())
                .path(servletRequest.getRequestURI())
                .status(httpStatus.value())
                .timestamp(Instant.now())
                .build();
        return ResponseEntity
                .status(httpStatus.value())
                .body(errorResponse);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleInvalidRequest(
            IllegalArgumentException exception,
            HttpServletRequest request
    ) {
        return buildErrorResponse(exception, request, HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleConflict(
            IllegalStateException exception,
            HttpServletRequest request
    ) {
        return buildErrorResponse(exception, request, HttpStatus.CONFLICT);
    }
    @ExceptionHandler(WalletValidationException.class)
    public ResponseEntity<ErrorResponse> handleWalletValidation(
            WalletValidationException exception,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                exception,
                request,
                HttpStatus.BAD_REQUEST
        );
    }

    @ExceptionHandler(PaymentProcessingException.class)
    public ResponseEntity<ErrorResponse> handlePaymentProcessing(
            PaymentProcessingException exception,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                exception,
                request,
                HttpStatus.SERVICE_UNAVAILABLE
        );
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationErrors(
            MethodArgumentNotValidException exception,
            HttpServletRequest request
    ) {
        String message = exception.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));

        return buildErrorResponse(
                new IllegalArgumentException(message),
                request,
                HttpStatus.BAD_REQUEST
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMalformedRequest(
            HttpMessageNotReadableException exception,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                new IllegalArgumentException("Request body is missing or malformed"),
                request,
                HttpStatus.BAD_REQUEST
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleDataConflict(
            DataIntegrityViolationException exception,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                new IllegalStateException("Request conflicts with existing data"),
                request,
                HttpStatus.CONFLICT
        );
    }

    @ExceptionHandler(TrustedServiceRequiredException.class)
    public ResponseEntity<ErrorResponse> handleUntrustedService(
            TrustedServiceRequiredException exception,
            HttpServletRequest request
    ) {
        return buildErrorResponse(
                exception,
                request,
                HttpStatus.FORBIDDEN
        );
    }
}
