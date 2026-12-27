package io.github.leulmulugeta.squadmanager.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class MatchParticipantExceptionHandler {

    @ExceptionHandler(InvalidMatchLineupException.class)
    public ProblemDetail handleInvalidMatchLineup(InvalidMatchLineupException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setProperty("code", "INVALID_MATCH_LINEUP");
        return problem;
    }

    @ExceptionHandler(PlayerNotAvailableException.class)
    public ProblemDetail handlePlayerNotAvailable(PlayerNotAvailableException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setProperty("code", "PLAYER_NOT_AVAILABLE");
        return problem;
    }
}
