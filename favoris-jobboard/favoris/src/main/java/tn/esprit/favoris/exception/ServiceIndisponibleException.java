package tn.esprit.favoris.exception;

/** 503 : le microservice Annonces ne répond pas, on ne peut pas vérifier l'annonce. */
public class ServiceIndisponibleException extends RuntimeException {
    public ServiceIndisponibleException(String message) {
        super(message);
    }
}
