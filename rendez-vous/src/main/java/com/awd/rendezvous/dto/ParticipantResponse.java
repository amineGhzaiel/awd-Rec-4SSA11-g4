package com.awd.rendezvous.dto;

import com.awd.rendezvous.entity.ParticipantRDV;
import com.awd.rendezvous.entity.Role;

import java.util.UUID;

public record ParticipantResponse(UUID id, String compteId, Role role) {

    public static ParticipantResponse from(ParticipantRDV p) {
        return new ParticipantResponse(p.getId(), p.getCompteId(), p.getRole());
    }
}
