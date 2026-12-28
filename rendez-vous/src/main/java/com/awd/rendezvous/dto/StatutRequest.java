package com.awd.rendezvous.dto;

import com.awd.rendezvous.entity.StatutRDV;
import jakarta.validation.constraints.NotNull;

public record StatutRequest(@NotNull(message = "statut est obligatoire") StatutRDV statut) {
}
