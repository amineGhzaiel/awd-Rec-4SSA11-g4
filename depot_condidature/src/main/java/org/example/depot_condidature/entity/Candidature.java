package org.example.depot_condidature.entity;

import org.example.depot_condidature.enums.StatutDossier;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

@Document(collection = "candidatures")
@CompoundIndex(name = "uk_annonce_candidat", def = "{'annonceId': 1, 'candidatId': 1}", unique = true)
public class Candidature {

    @Id
    private String id;

    @Indexed
    private Long annonceId;

    @Indexed
    private String candidatId;

    @Indexed
    private String recruteurId;

    /** ObjectId MongoDB (24 caracteres hexadecimaux) */
    private String cvId;

    private StatutDossier statut = StatutDossier.SOUMIS;

    /** Historique embarque dans le document candidature (trie par date croissante). */
    private List<EntreeStatut> historique = new ArrayList<>();

    public Candidature() {
    }

    /** Ajoute une entree d'historique en gardant les deux cotes de la relation synchronises. */
    public void addEntree(EntreeStatut entree) {
        historique.add(entree);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public Long getAnnonceId() { return annonceId; }
    public void setAnnonceId(Long annonceId) { this.annonceId = annonceId; }

    public String getCandidatId() { return candidatId; }
    public void setCandidatId(String candidatId) { this.candidatId = candidatId; }

    public String getRecruteurId() { return recruteurId; }
    public void setRecruteurId(String recruteurId) { this.recruteurId = recruteurId; }

    public String getCvId() { return cvId; }
    public void setCvId(String cvId) { this.cvId = cvId; }

    public StatutDossier getStatut() { return statut; }
    public void setStatut(StatutDossier statut) { this.statut = statut; }

    public List<EntreeStatut> getHistorique() { return historique; }
    public void setHistorique(List<EntreeStatut> historique) { this.historique = historique; }
}
