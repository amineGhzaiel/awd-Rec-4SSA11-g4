package org.example.depot_condidature.dto;

import org.example.depot_condidature.enums.StatutDossier;

import java.time.Instant;

public record EntreeStatutResponse(
        String id,
        String candidatureId,
        StatutDossier statut,
        String auteurId,
        Instant date
) {
}
