package tn.esprit.favoris.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.favoris.entity.Favori;

import java.util.UUID;

public interface FavoriRepository extends JpaRepository<Favori, UUID> {

    boolean existsByListeIdAndAnnonceId(UUID listeId, Long annonceId);

    @Modifying
    @Query("delete from Favori f where f.annonceId = :annonceId")
    int deleteByAnnonceId(@Param("annonceId") Long annonceId);
}
