package org.example.depot_condidature.mapper;

import org.example.depot_condidature.dto.CandidatureRequest;
import org.example.depot_condidature.dto.CandidatureResponse;
import org.example.depot_condidature.dto.EntreeStatutResponse;
import org.example.depot_condidature.entity.Candidature;
import org.example.depot_condidature.entity.EntreeStatut;
import org.springframework.stereotype.Component;

import java.util.List;

/** Mapper unique pour les deux entites. */
@Component
public class CandidatureMapper {

    public Candidature toEntity(CandidatureRequest request) {
        Candidature c = new Candidature();
        c.setAnnonceId(request.annonceId());
        c.setCandidatId(request.candidatId());
        c.setRecruteurId(request.recruteurId());
        c.setCvId(request.cvId());
        return c;
    }

    public CandidatureResponse toResponse(Candidature c) {
        return new CandidatureResponse(
                c.getId(),
                c.getAnnonceId(),
                c.getCandidatId(),
                c.getRecruteurId(),
                c.getCvId(),
                c.getStatut(),
                toEntreeResponses(c.getId(), c.getHistorique())
        );
    }

    public List<CandidatureResponse> toResponses(List<Candidature> candidatures) {
        return candidatures.stream().map(this::toResponse).toList();
    }

    public EntreeStatutResponse toEntreeResponse(String candidatureId, EntreeStatut e) {
        return new EntreeStatutResponse(
                e.getId(),
                candidatureId,
                e.getStatut(),
                e.getAuteurId(),
                e.getDate()
        );
    }

    public List<EntreeStatutResponse> toEntreeResponses(String candidatureId, List<EntreeStatut> entrees) {
        return entrees.stream().map(e -> toEntreeResponse(candidatureId, e)).toList();
    }
}
