package io.github.leulmulugeta.squadmanager.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class PlayerCommentExceptionHandler {

    @ExceptionHandler(PlayerCommentNotFoundException.class)
    public ProblemDetail handlePlayerCommentNotFound(PlayerCommentNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setProperty("code", "PLAYER_COMMENT_NOT_FOUND");
        return problem;
    }
}
