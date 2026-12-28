package com.awd.rendezvous.dto;

import com.awd.rendezvous.entity.RendezVous;
import com.awd.rendezvous.entity.StatutRDV;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RendezVousResponse(UUID id, String candidatureId, Instant debut, Instant fin,
                                 StatutRDV statut, List<ParticipantResponse> participants) {

    public static RendezVousResponse from(RendezVous r) {
        return new RendezVousResponse(r.getId(), r.getCandidatureId(), r.getDebut(), r.getFin(),
                r.getStatut(), r.getParticipants().stream().map(ParticipantResponse::from).toList());
    }
}
