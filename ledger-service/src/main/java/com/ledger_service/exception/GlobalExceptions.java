package com.ledger_service.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptions {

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
}
