package io.github.leulmulugeta.squadmanager.exception;

public class PlayerNotAvailableException extends RuntimeException {
    public PlayerNotAvailableException() {
        super("Tous les joueurs de la feuille de match doivent être actifs.");
    }
}
