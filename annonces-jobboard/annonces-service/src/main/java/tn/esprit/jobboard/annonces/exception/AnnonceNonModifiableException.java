package tn.esprit.jobboard.annonces.exception;

import tn.esprit.jobboard.annonces.entity.StatutAnnonce;

public class AnnonceNonModifiableException extends RuntimeException {
    public AnnonceNonModifiableException(StatutAnnonce statut) {
        super("Seule une annonce en BROUILLON peut etre modifiee ou supprimee (statut actuel : " + statut + ")");
    }
}