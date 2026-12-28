package org.example.depot_condidature.dto;

import org.example.depot_condidature.enums.StatutDossier;

import java.util.List;

public record CandidatureResponse(
        String id,
        Long annonceId,
        String candidatId,
        String recruteurId,
        String cvId,
        StatutDossier statut,
        List<EntreeStatutResponse> historique
) {
}
