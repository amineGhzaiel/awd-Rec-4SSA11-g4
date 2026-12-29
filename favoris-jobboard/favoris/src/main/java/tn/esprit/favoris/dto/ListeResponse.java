package tn.esprit.favoris.dto;

import tn.esprit.favoris.entity.ListeFavoris;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ListeResponse(UUID id, String nom, LocalDateTime dateCreation,
                            int nombreFavoris, List<FavoriResponse> favoris) {

    public static ListeResponse from(ListeFavoris l) {
        List<FavoriResponse> favoris = l.getFavoris().stream().map(FavoriResponse::from).toList();
        return new ListeResponse(l.getId(), l.getNom(), l.getDateCreation(), favoris.size(), favoris);
    }
}
