package com.example.webhookdelivery.common;

import java.util.Map;
import java.util.TreeMap;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Returns RFC 9457 problem details for errors, and adds a name -> message map
 * to validation failures so clients can see what was wrong.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    /** Thrown when only a @Valid request body has constraints. */
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        addFieldErrors(ex.getBindingResult(), errors);
        return validationProblem(ex, ex.getBody(), errors, headers, status, request);
    }

    /**
     * Thrown instead of the above when the method also has constraints directly on
     * parameters, e.g. {@code @NotBlank} on the Idempotency-Key header.
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new TreeMap<>();
        for (ParameterValidationResult result : ex.getAllValidationResults()) {
            if (result instanceof ParameterErrors parameterErrors) {
                addFieldErrors(parameterErrors, errors);
            } else {
                String name = parameterName(result);
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    merge(errors, name, error.getDefaultMessage());
                }
            }
        }
        return validationProblem(ex, ex.getBody(), errors, headers, status, request);
    }

    private ResponseEntity<Object> validationProblem(Exception ex, ProblemDetail body, Map<String, String> errors,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        body.setDetail("Request validation failed");
        body.setProperty("errors", errors);
        return handleExceptionInternal(ex, body, headers, status, request);
    }

    private static void addFieldErrors(Errors source, Map<String, String> errors) {
        for (FieldError error : source.getFieldErrors()) {
            merge(errors, error.getField(), error.getDefaultMessage());
        }
    }

    private static String parameterName(ParameterValidationResult result) {
        RequestHeader header = result.getMethodParameter().getParameterAnnotation(RequestHeader.class);
        if (header != null && !header.value().isEmpty()) {
            return header.value();
        }
        return result.getMethodParameter().getParameterName();
    }

    private static void merge(Map<String, String> errors, String name, String message) {
        errors.merge(name, message, (a, b) -> a + "; " + b);
    }
}
