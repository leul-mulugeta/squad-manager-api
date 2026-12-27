package io.github.leulmulugeta.squadmanager.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class MatchExceptionHandler {

    @ExceptionHandler(MatchNotFoundException.class)
    public ProblemDetail handleMatchNotFound(MatchNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setProperty("code", "MATCH_NOT_FOUND");
        return problem;
    }

    @ExceptionHandler(MatchStatusConflictException.class)
    public ProblemDetail handleMatchStatusConflict(MatchStatusConflictException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setProperty("code", "MATCH_STATUS_CONFLICT");
        return problem;
    }

    @ExceptionHandler(MatchNotStartedException.class)
    public ProblemDetail handleMatchNotStarted(MatchNotStartedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setProperty("code", "MATCH_NOT_STARTED");
        return problem;
    }

    @ExceptionHandler(MatchLineupRequiredException.class)
    public ProblemDetail handleMatchLineupRequired(MatchLineupRequiredException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setProperty("code", "MATCH_LINEUP_REQUIRED");
        return problem;
    }
}
