package org.example.depot_condidature.service;

import org.example.depot_condidature.dto.EntreeStatutResponse;
import org.example.depot_condidature.entity.Candidature;
import org.example.depot_condidature.entity.EntreeStatut;
import org.example.depot_condidature.exception.ResourceNotFoundException;
import org.example.depot_condidature.mapper.CandidatureMapper;
import org.example.depot_condidature.repository.CandidatureRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class EntreeStatutService {

    private final CandidatureRepository candidatureRepository;
    private final CandidatureMapper mapper;

    public EntreeStatutService(CandidatureRepository candidatureRepository,
                               CandidatureMapper mapper) {
        this.candidatureRepository = candidatureRepository;
        this.mapper = mapper;
    }

    public List<EntreeStatutResponse> historique(String candidatureId) {
        Candidature candidature = candidatureRepository.findById(candidatureId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + candidatureId));
        List<EntreeStatut> entrees = candidature.getHistorique().stream()
                .sorted(Comparator.comparing(EntreeStatut::getDate))
                .toList();
        return mapper.toEntreeResponses(candidature.getId(), entrees);
    }
}
