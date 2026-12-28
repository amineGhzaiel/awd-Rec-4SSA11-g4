package org.example.depot_condidature.entity;

import org.example.depot_condidature.enums.StatutDossier;

import java.time.Instant;
import java.util.UUID;

/** Sous-document embarque dans Candidature.historique. */
public class EntreeStatut {

    private String id = UUID.randomUUID().toString();

    private StatutDossier statut;

    private String auteurId;

    private Instant date;

    public EntreeStatut() {
    }

    public EntreeStatut(StatutDossier statut, String auteurId, Instant date) {
        this.statut = statut;
        this.auteurId = auteurId;
        this.date = date;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public StatutDossier getStatut() { return statut; }
    public void setStatut(StatutDossier statut) { this.statut = statut; }

    public String getAuteurId() { return auteurId; }
    public void setAuteurId(String auteurId) { this.auteurId = auteurId; }

    public Instant getDate() { return date; }
    public void setDate(Instant date) { this.date = date; }
}
