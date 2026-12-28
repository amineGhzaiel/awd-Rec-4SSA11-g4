package com.awd.rendezvous.repository;

import com.awd.rendezvous.entity.RendezVous;
import com.awd.rendezvous.entity.StatutRDV;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface RendezVousRepository extends JpaRepository<RendezVous, UUID> {

    List<RendezVous> findByStatut(StatutRDV statut);

    boolean existsByCandidatureIdAndStatut(String candidatureId, StatutRDV statut);

    @Query("select r from RendezVous r join r.participants p where p.compteId = :compteId and r.statut = com.awd.rendezvous.entity.StatutRDV.PLANIFIE")
    List<RendezVous> findPlanifiesDuCompte(@Param("compteId") String compteId);

    /** Vrai si le compte a deja un rendez-vous PLANIFIE qui chevauche [debut, fin[. */
    @Query("""
           select count(r) > 0 from RendezVous r join r.participants p
           where p.compteId = :compteId
             and r.statut = com.awd.rendezvous.entity.StatutRDV.PLANIFIE
             and r.id <> :excludeId
             and r.debut < :fin and r.fin > :debut
           """)
    boolean existsOverlap(@Param("compteId") String compteId,
                          @Param("debut") Instant debut,
                          @Param("fin") Instant fin,
                          @Param("excludeId") UUID excludeId);
}
