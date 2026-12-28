package tn.esprit.jobboard.annonces.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CritereRequest(
        @NotBlank @Size(max = 100) String libelle,
        @Size(max = 100) String valeur,
        boolean obligatoire) {
}
