package io.github.leulmulugeta.squadmanager.exception;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.exc.MismatchedInputException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Order(-1)
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleInvalidRequestBody(HttpMessageNotReadableException ex) {
        ProblemDetail problem = ProblemDetail
                .forStatusAndDetail(HttpStatus.BAD_REQUEST, "Le corps de la requête est absent ou invalide.");
        problem.setProperty("code", "INVALID_REQUEST_BODY");

        if (ex.getCause() instanceof MismatchedInputException cause && !cause.getPath().isEmpty()) {
            String field = cause.getPath().getFirst().getPropertyName();
            if (field != null) {
                problem.setDetail("Un champ contient une valeur invalide.");
                problem.setProperty("errors", Map.of(field, "La valeur fournie est invalide."));
            }
        }

        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        List<FieldError> fieldErrors = ex.getFieldErrors();
        Map<String, String> messagesByField = new HashMap<>();

        for (FieldError error : fieldErrors) {
            String code = error.getCode();

            boolean priorityError = "NotNull".equals(code)
                    || "NotBlank".equals(code)
                    || "NotEmpty".equals(code)
                    || "Past".equals(code);

            if (priorityError) {
                messagesByField.putIfAbsent(error.getField(), error.getDefaultMessage());
            }
        }

        for (FieldError error : fieldErrors) {
            messagesByField.putIfAbsent(error.getField(), error.getDefaultMessage());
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
