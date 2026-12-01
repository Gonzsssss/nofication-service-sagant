package com.sagant.techtest.api;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.sagant.techtest.api.NotificationExceptionHandler.ValidationErrorResponse.FieldError;

@RestControllerAdvice 
public class NotificationExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ValidationErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
            .map(error -> new ValidationErrorResponse.FieldError(error.getField(), error.getDefaultMessage()))
            .toList();

        return ResponseEntity.badRequest().body(new ValidationErrorResponse(HttpStatus.BAD_REQUEST.value(), errors));
    }

    public record ValidationErrorResponse(int status, List<FieldError> errors) {
        public record FieldError(String field, String message) {}
    }
}
