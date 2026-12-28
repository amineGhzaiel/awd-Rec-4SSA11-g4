package com.awd.rendezvous.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "rendez_vous")
public class RendezVous {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @Column(name = "candidature_id", nullable = false, length = 64)
    private String candidatureId;

    @Column(nullable = false)
    private Instant debut;

    @Column(nullable = false)
    private Instant fin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutRDV statut;

    @OneToMany(mappedBy = "rdv", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ParticipantRDV> participants = new ArrayList<>();

    public void addParticipant(ParticipantRDV p) {
        p.setRdv(this);
        participants.add(p);
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getCandidatureId() { return candidatureId; }
    public void setCandidatureId(String candidatureId) { this.candidatureId = candidatureId; }
    public Instant getDebut() { return debut; }
    public void setDebut(Instant debut) { this.debut = debut; }
    public Instant getFin() { return fin; }
    public void setFin(Instant fin) { this.fin = fin; }
    public StatutRDV getStatut() { return statut; }
    public void setStatut(StatutRDV statut) { this.statut = statut; }
    public List<ParticipantRDV> getParticipants() { return participants; }
    public void setParticipants(List<ParticipantRDV> participants) { this.participants = participants; }
}
