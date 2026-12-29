package tn.esprit.favoris.exception;

/** 404 : la liste, le favori ou l'annonce n'existe pas. */
public class RessourceIntrouvableException extends RuntimeException {
    public RessourceIntrouvableException(String message) {
        super(message);
    }
}
