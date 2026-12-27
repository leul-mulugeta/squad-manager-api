package io.github.leulmulugeta.squadmanager.exception;

public class PlayerCommentNotFoundException extends RuntimeException {
    public PlayerCommentNotFoundException() {
        super("Le commentaire n'existe pas.");
    }
}
