package io.github.leulmulugeta.squadmanager.exception;

public class MatchNotStartedException extends RuntimeException {
    public MatchNotStartedException() {
        super("Impossible d'enregistrer le résultat d'un match à venir.");
    }
}
