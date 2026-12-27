package io.github.leulmulugeta.squadmanager.exception;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Order(-1)
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static void collectFieldErrors(List<FieldError> fieldErrors,
                                           String prefix,
                                           Map<String, String> messagesByField) {
        for (FieldError error : fieldErrors) {
            String code = error.getCode();

            boolean priorityError = "NotNull".equals(code)
                    || "NotBlank".equals(code)
                    || "NotEmpty".equals(code)
                    || "Past".equals(code);

            if (priorityError) {
                String key = prefix != null ? prefix + "." + error.getField() : error.getField();
                messagesByField.putIfAbsent(key, error.getDefaultMessage());
            }
        }

        for (FieldError error : fieldErrors) {
            String key = prefix != null ? prefix + "." + error.getField() : error.getField();
            messagesByField.putIfAbsent(key, error.getDefaultMessage());
        }
    }

    private static String extractFieldPath(List<JacksonException.Reference> path) {
        StringBuilder sb = new StringBuilder();
        for (JacksonException.Reference reference : path) {
            if (reference.getPropertyName() != null) {
                if (!sb.isEmpty()) {
                    sb.append('.');
                }
                sb.append(reference.getPropertyName());
            } else if (reference.getIndex() >= 0) {
                sb.append('[').append(reference.getIndex()).append(']');
            }
        }
        return sb.isEmpty() ? null : sb.toString();
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleInvalidRequestBody(HttpMessageNotReadableException ex) {
        ProblemDetail problem = ProblemDetail
                .forStatusAndDetail(HttpStatus.BAD_REQUEST, "Le corps de la requête est absent ou invalide.");
        problem.setProperty("code", "INVALID_REQUEST_BODY");

        if (ex.getCause() instanceof MismatchedInputException cause && !cause.getPath().isEmpty()) {
            String field = extractFieldPath(cause.getPath());
            if (field != null) {
                problem.setDetail("Un champ contient une valeur invalide.");
                problem.setProperty("errors", Map.of(field, "La valeur fournie est invalide."));
            }
        }

        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> messagesByField = new HashMap<>();
        collectFieldErrors(ex.getFieldErrors(), null, messagesByField);

        ProblemDetail response = ex.getBody();
        response.setProperty("errors", messagesByField);
        return response;
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ProblemDetail handleMethodValidation(HandlerMethodValidationException ex) {
        Map<String, String> messagesByField = new HashMap<>();

        for (ParameterValidationResult result : ex.getParameterValidationResults()) {
            String indexPrefix = result.getContainerIndex() != null
                    ? "[" + result.getContainerIndex() + "]"
                    : null;

            if (result instanceof ParameterErrors parameterErrors) {
                collectFieldErrors(parameterErrors.getFieldErrors(), indexPrefix, messagesByField);
            } else {
                String key = indexPrefix != null
                        ? indexPrefix
                        : result.getMethodParameter().getParameterName();
                if (key == null) {
                    key = "body";
                }
                for (MessageSourceResolvable error : result.getResolvableErrors()) {
                    messagesByField.putIfAbsent(key, error.getDefaultMessage());
                }
            }
        }

        ProblemDetail response = ex.getBody();
        response.setProperty("errors", messagesByField);
        return response;
    }

    @ExceptionHandler(EmptyUpdateException.class)
    public ProblemDetail handleEmptyUpdate(EmptyUpdateException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setProperty("code", "VALIDATION_ERROR");
        return problem;
    }
}
