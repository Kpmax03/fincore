package com.user_service.exception;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptions {

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateEmail(DuplicateEmailException exception, HttpServletRequest servletRequest){
        return buildErrorResponse(exception,servletRequest,HttpStatus.CONFLICT);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthenticationException(AuthenticationException exception, HttpServletRequest servletRequest){
        return buildErrorResponse(exception,servletRequest,HttpStatus.CONFLICT);
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleUserNotFoundException(UserNotFoundException exception,HttpServletRequest servletRequest){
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
//    @ExceptionHandler(MethodArgumentNotValidException.class)
//    public ResponseEntity<ErrorResponse> handleValidationErrors(
//            MethodArgumentNotValidException ex,
//            HttpServletRequest request) {
//
//        String message = ex.getBindingResult()
//                .getFieldErrors()
//                .stream()
//                .map(error -> error.getField() + ": " + error.getDefaultMessage())
//                .collect(Collectors.joining(", "));
//
//        return buildErrorResponse(
//                HttpStatus.BAD_REQUEST,
//                message,
//                request.getRequestURI()
//        );
//    }
//
//    @ExceptionHandler(Exception.class)
//    public ResponseEntity<ErrorResponse> handleGeneralException(
//            Exception ex,
//            HttpServletRequest request) {
//
//        return buildErrorResponse(
//                HttpStatus.INTERNAL_SERVER_ERROR,
//                "An unexpected error occurred",
//                request.getRequestURI()
//        );
//    }
    
}
