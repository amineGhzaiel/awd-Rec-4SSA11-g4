package tn.esprit.jobboard.annonces.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import tn.esprit.jobboard.annonces.entity.TypeContrat;

public record CreerAnnonceRequest(
        @NotBlank @Size(max = 150) String titre,
        @NotBlank @Size(max = 4000) String description,
        @NotBlank @Size(max = 80) String ville,
        @NotNull TypeContrat typeContrat,
        @Valid @Size(max = 30) List<CritereRequest> criteres,
        boolean publier) {
}
