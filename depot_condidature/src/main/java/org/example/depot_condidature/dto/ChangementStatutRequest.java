package org.example.depot_condidature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.example.depot_condidature.enums.StatutDossier;

public record ChangementStatutRequest(
        @NotNull StatutDossier statut,
        @NotBlank String auteurId
) {
}
