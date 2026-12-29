package tn.esprit.favoris.exception;

/** 409 : la requête est valide mais contredit l'état actuel (nom déjà utilisé, annonce déjà présente). */
public class ConflitException extends RuntimeException {
    public ConflitException(String message) {
        super(message);
    }
}
