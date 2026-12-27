package io.github.leulmulugeta.squadmanager.exception;

public class PlayerNotFoundException extends RuntimeException {
    public PlayerNotFoundException() {
        super("Le joueur n'existe pas.");
    }

    public PlayerNotFoundException(String message) {
        super(message);
    }
}
