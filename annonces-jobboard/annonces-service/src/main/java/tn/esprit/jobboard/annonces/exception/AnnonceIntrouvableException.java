package tn.esprit.jobboard.annonces.exception;

public class AnnonceIntrouvableException extends RuntimeException {
    public AnnonceIntrouvableException(Long id) {
        super("Annonce introuvable : " + id);
    }
}
