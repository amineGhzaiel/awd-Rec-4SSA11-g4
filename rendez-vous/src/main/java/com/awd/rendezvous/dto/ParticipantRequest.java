package com.awd.rendezvous.dto;

import com.awd.rendezvous.entity.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;


public record ParticipantRequest(
        @NotBlank(message = "compteId est obligatoire") String compteId,
        @NotNull(message = "role est obligatoire (CANDIDAT ou RECRUTEUR)") Role role) {
}
