package io.github.leulmulugeta.squadmanager.exception;

public class MatchNotFoundException extends RuntimeException {
    public MatchNotFoundException() {
        super("Le match n'existe pas.");
    }
}
