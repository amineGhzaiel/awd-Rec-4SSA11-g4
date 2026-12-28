package tn.esprit.jobboard.annonces.entity;

import jakarta.persistence.*;

/** Critere attache a une annonce (competence, niveau d'etudes, experience...). */
@Entity
@Table(name = "criteres_poste")
public class CriterePoste {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String libelle;

    @Column(length = 100)
    private String valeur;

    @Column(nullable = false)
    private boolean obligatoire;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "annonce_id", nullable = false)
    private Annonce annonce;

    public CriterePoste() {}

    public CriterePoste(String libelle, String valeur, boolean obligatoire) {
        this.libelle = libelle;
        this.valeur = valeur;
        this.obligatoire = obligatoire;
    }

    public Long getId() { return id; }
    public String getLibelle() { return libelle; }
    public String getValeur() { return valeur; }
    public boolean isObligatoire() { return obligatoire; }
    public Annonce getAnnonce() { return annonce; }
    void setAnnonce(Annonce annonce) { this.annonce = annonce; }
}
