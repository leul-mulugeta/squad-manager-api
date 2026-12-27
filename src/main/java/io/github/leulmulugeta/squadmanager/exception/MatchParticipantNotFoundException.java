package io.github.leulmulugeta.squadmanager.exception;

public class MatchParticipantNotFoundException extends RuntimeException {
    public MatchParticipantNotFoundException() {
        super("Un ou plusieurs joueurs ne figurent pas sur la feuille de match.");
    }
}
