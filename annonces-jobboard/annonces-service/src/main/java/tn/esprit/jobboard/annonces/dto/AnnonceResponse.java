package tn.esprit.jobboard.annonces.dto;

import java.time.Instant;
import java.util.List;
import tn.esprit.jobboard.annonces.entity.Annonce;
import tn.esprit.jobboard.annonces.entity.StatutAnnonce;
import tn.esprit.jobboard.annonces.entity.TypeContrat;

/**
 * Representation d'une annonce. Le champ {@code ouverte} est utilise par le service Depots
 * (appel OpenFeign) pour savoir si le poste accepte encore des candidatures.
 */
public record AnnonceResponse(
        Long id,
        String titre,
        String description,
        String ville,
        TypeContrat typeContrat,
        StatutAnnonce statut,
        boolean ouverte,
        String recruteurId,
        Instant dateCreation,
        Instant datePublication,
        Instant dateCloture,
        List<CritereResponse> criteres) {

    public static AnnonceResponse de(Annonce a) {
        return new AnnonceResponse(
                a.getId(), a.getTitre(), a.getDescription(), a.getVille(), a.getTypeContrat(),
                a.getStatut(), a.getStatut() == StatutAnnonce.PUBLIEE, a.getRecruteurId(),
                a.getDateCreation(), a.getDatePublication(), a.getDateCloture(),
                a.getCriteres().stream()
                        .map(c -> new CritereResponse(c.getId(), c.getLibelle(), c.getValeur(), c.isObligatoire()))
                        .toList());
    }
}
