package com.awd.rendezvous.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public record RendezVousRequest(
        @NotBlank(message = "candidatureId est obligatoire") String candidatureId,
        @NotNull(message = "debut est obligatoire") @Future(message = "debut doit etre dans le futur") Instant debut,
        @NotNull(message = "fin est obligatoire") Instant fin,
        @NotEmpty(message = "au moins un participant est obligatoire")
        @Size(max = 2, message = "2 participants maximum (un par role)")
        List<@Valid ParticipantRequest> participants) {
}
