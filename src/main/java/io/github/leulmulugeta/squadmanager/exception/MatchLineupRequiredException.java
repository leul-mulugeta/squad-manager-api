package io.github.leulmulugeta.squadmanager.exception;

public class MatchLineupRequiredException extends RuntimeException {
    public MatchLineupRequiredException() {
        super("Une feuille de match est requise pour enregistrer le résultat.");
    }
}
