package com.awd.rendezvous.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "participants_rdv",
       uniqueConstraints = @UniqueConstraint(name = "uq_rdv_role", columnNames = {"rdv_id", "role"}))
public class ParticipantRDV {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36, columnDefinition = "CHAR(36)")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rdv_id", nullable = false)
    private RendezVous rdv;

    @Column(name = "compte_id", nullable = false, length = 64)
    private String compteId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public RendezVous getRdv() { return rdv; }
    public void setRdv(RendezVous rdv) { this.rdv = rdv; }
    public String getCompteId() { return compteId; }
    public void setCompteId(String compteId) { this.compteId = compteId; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
