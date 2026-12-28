package tn.esprit.jobboard.annonces.dto;

import jakarta.validation.constraints.NotNull;
import tn.esprit.jobboard.annonces.entity.StatutAnnonce;

public record ChangerStatutRequest(@NotNull StatutAnnonce statut) {
}
