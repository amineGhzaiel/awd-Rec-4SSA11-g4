package org.example.depot_condidature.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record CandidatureRequest(
        @NotNull Long annonceId,
        /** Id du compte candidat (user-service). */
        @NotBlank String candidatId,
        /** Optionnel : renseigne automatiquement a partir de l'annonce. */
        String recruteurId,
        @NotBlank
        @Pattern(regexp = "^[0-9a-fA-F]{24}$", message = "cvId doit etre un ObjectId de 24 caracteres hexadecimaux")
        String cvId
) {
}
