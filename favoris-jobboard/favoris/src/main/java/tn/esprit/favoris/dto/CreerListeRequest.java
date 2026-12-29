package tn.esprit.favoris.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Données pour créer une liste de favoris")
public record CreerListeRequest(
        @Schema(example = "À postuler cette semaine", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank(message = "Le nom de la liste est obligatoire")
        @Size(max = 80, message = "Le nom ne doit pas dépasser 80 caractères")
        String nom
) {
}
