package tn.esprit.jobboard.annonces.entity;

/**
 * Cycle de vie d'une annonce : BROUILLON -> PUBLIEE -> CLOTUREE.
 * Toute autre transition est refusee (HTTP 409).
 */
public enum StatutAnnonce {
    BROUILLON, PUBLIEE, CLOTUREE;

    public boolean peutPasserA(StatutAnnonce cible) {
        return switch (this) {
            case BROUILLON -> cible == PUBLIEE;
            case PUBLIEE -> cible == CLOTUREE;
            case CLOTUREE -> false;
        };
    }
}
