package org.example.depot_condidature.repository;

import org.example.depot_condidature.entity.Candidature;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CandidatureRepository extends MongoRepository<Candidature, String> {

    List<Candidature> findByCandidatId(String candidatId);

    List<Candidature> findByAnnonceId(Long annonceId);

    List<Candidature> findByRecruteurId(String recruteurId);

    boolean existsByAnnonceIdAndCandidatId(Long annonceId, String candidatId);

    void deleteByCandidatId(String candidatId);
}
