package tn.esprit.favoris.dto;

import tn.esprit.favoris.entity.Favori;

import java.time.LocalDateTime;
import java.util.UUID;

public record FavoriResponse(UUID id, UUID listeId, Long annonceId, LocalDateTime dateAjout) {

    public static FavoriResponse from(Favori f) {
        return new FavoriResponse(f.getId(), f.getListe().getId(), f.getAnnonceId(), f.getDateAjout());
    }
}
