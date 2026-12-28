package tn.esprit.jobboard.annonces.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "annonces", indexes = {
        @Index(name = "idx_annonce_statut_ville_contrat", columnList = "statut, ville, type_contrat"),
        @Index(name = "idx_annonce_recruteur", columnList = "recruteur_id")
})
public class Annonce {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(nullable = false, length = 4000)
    private String description;

    @Column(nullable = false, length = 80)
    private String ville;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_contrat", nullable = false, length = 20)
    private TypeContrat typeContrat;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutAnnonce statut = StatutAnnonce.BROUILLON;

    /** Identifiant du recruteur (claim "sub" du JWT emis par Identite). */
    @Column(name = "recruteur_id", nullable = false, length = 64)
    private String recruteurId;

    @Column(name = "date_creation", nullable = false, updatable = false)
    private Instant dateCreation = Instant.now();

    @Column(name = "date_publication")
    private Instant datePublication;

    @Column(name = "date_cloture")
    private Instant dateCloture;

    @BatchSize(size = 50)
    @OneToMany(mappedBy = "annonce", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CriterePoste> criteres = new ArrayList<>();

    public void ajouterCritere(CriterePoste critere) {
        critere.setAnnonce(this);
        this.criteres.add(critere);
    }

    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getVille() { return ville; }
    public void setVille(String ville) { this.ville = ville; }
    public TypeContrat getTypeContrat() { return typeContrat; }
    public void setTypeContrat(TypeContrat typeContrat) { this.typeContrat = typeContrat; }
    public StatutAnnonce getStatut() { return statut; }
    public void setStatut(StatutAnnonce statut) { this.statut = statut; }
    public String getRecruteurId() { return recruteurId; }
    public void setRecruteurId(String recruteurId) { this.recruteurId = recruteurId; }
    public Instant getDateCreation() { return dateCreation; }
    public Instant getDatePublication() { return datePublication; }
    public void setDatePublication(Instant datePublication) { this.datePublication = datePublication; }
    public Instant getDateCloture() { return dateCloture; }
    public void setDateCloture(Instant dateCloture) { this.dateCloture = dateCloture; }
    public List<CriterePoste> getCriteres() { return criteres; }
}
