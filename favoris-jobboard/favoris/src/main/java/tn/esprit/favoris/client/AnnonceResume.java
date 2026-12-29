package tn.esprit.favoris.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;


/** Seuls les champs utiles à Favoris sont lus ; les autres champs d'Annonces sont ignorés. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AnnonceResume(Long id, String titre, String statut) {
}
