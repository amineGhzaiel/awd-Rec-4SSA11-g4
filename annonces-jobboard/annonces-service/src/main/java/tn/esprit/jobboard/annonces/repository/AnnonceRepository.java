package tn.esprit.jobboard.annonces.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import tn.esprit.jobboard.annonces.entity.Annonce;

public interface AnnonceRepository extends JpaRepository<Annonce, Long>, JpaSpecificationExecutor<Annonce> {

    Page<Annonce> findByRecruteurId(String recruteurId, Pageable pageable);
}
