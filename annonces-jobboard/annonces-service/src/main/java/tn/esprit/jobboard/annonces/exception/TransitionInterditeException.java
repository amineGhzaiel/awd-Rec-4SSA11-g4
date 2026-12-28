package tn.esprit.jobboard.annonces.exception;

import tn.esprit.jobboard.annonces.entity.StatutAnnonce;

public class TransitionInterditeException extends RuntimeException {
    public TransitionInterditeException(StatutAnnonce de, StatutAnnonce vers) {
        super("Transition interdite : " + de + " -> " + vers);
    }
}
