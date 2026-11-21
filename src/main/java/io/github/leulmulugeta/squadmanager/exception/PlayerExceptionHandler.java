package io.github.leulmulugeta.squadmanager.exception;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class PlayerExceptionHandler {

    @ExceptionHandler(LicenseNumberAlreadyUsedException.class)
    public ProblemDetail handleLicenseNumberAlreadyUsed() {
        return licenseConflictResponse();
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleDatabaseConstraint(ConstraintViolationException ex) {
        String constraintName = ex.getConstraintName();

        boolean licenseConflict = "uk_player_license_number".equals(constraintName)
                || (constraintName != null
                && constraintName.endsWith(".uk_player_license_number"));

        if (!licenseConflict) {
            throw ex;
        }

        return licenseConflictResponse();
    }

    private ProblemDetail licenseConflictResponse() {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "Ce numéro de licence est déjà utilisé."
        );
        problem.setProperty("code", "LICENSE_NUMBER_ALREADY_USED");
        return problem;
    }

    @ExceptionHandler(PlayerNotFoundException.class)
    public ProblemDetail handlePlayerNotFound(PlayerNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setProperty("code", "PLAYER_NOT_FOUND");
        return problem;
    }
}
