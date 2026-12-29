package tn.esprit.favoris.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.esprit.favoris.entity.ListeFavoris;

import java.util.List;
import java.util.UUID;

public interface ListeFavorisRepository extends JpaRepository<ListeFavoris, UUID> {

    boolean existsByCandidatIdAndNomIgnoreCase(String candidatId, String nom);

    Page<ListeFavoris> findByCandidatId(String candidatId, Pageable pageable);

    List<ListeFavoris> findByCandidatId(String candidatId);
}
