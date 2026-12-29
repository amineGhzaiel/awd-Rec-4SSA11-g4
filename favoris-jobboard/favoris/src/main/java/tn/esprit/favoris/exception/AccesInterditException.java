package tn.esprit.favoris.exception;

/** 403 : la ressource existe mais appartient à un autre candidat. */
public class AccesInterditException extends RuntimeException {
    public AccesInterditException(String message) {
        super(message);
    }
}
