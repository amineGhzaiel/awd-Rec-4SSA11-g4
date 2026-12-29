package tn.esprit.favoris.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;


@Schema(description = "Annonce à ranger dans la liste")
public record AjouterFavoriRequest(
        @Schema(example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
        @NotNull(message = "L'identifiant de l'annonce est obligatoire")
        Long annonceId
) {
}
