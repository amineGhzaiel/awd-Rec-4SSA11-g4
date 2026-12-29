package tn.esprit.favoris.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Liste créée par un candidat (ex. « À postuler cette semaine », « Stages »).
 * Un même candidat ne peut pas avoir deux listes du même nom.
 */
@Entity
@Table(name = "listes_favoris",
        uniqueConstraints = @UniqueConstraint(name = "uk_liste_candidat_nom",
                columnNames = {"candidat_id", "nom"}))
public class ListeFavoris {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    /** Id du compte candidat (user-service, claim "sub" du JWT). */
    @Column(name = "candidat_id", length = 64, nullable = false)
    private String candidatId;

    @Column(nullable = false, length = 80)
    private String nom;

    @Column(name = "date_creation", nullable = false)
    private LocalDateTime dateCreation;

    @OneToMany(mappedBy = "liste", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dateAjout DESC")
    @BatchSize(size = 20)
    private List<Favori> favoris = new ArrayList<>();

    protected ListeFavoris() {
    }

    public ListeFavoris(String candidatId, String nom) {
        this.candidatId = candidatId;
        this.nom = nom;
    }

    @PrePersist
    void avantCreation() {
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }
    }

    public Favori ajouterFavori(Long annonceId) {
        Favori favori = new Favori(this, annonceId);
        favoris.add(favori);
        return favori;
    }

    public void retirerFavori(Favori favori) {
        favoris.remove(favori);
    }

    public boolean appartientA(String candidat) {
        return candidatId.equals(candidat);
    }

    public UUID getId() { return id; }
    public String getCandidatId() { return candidatId; }
    public String getNom() { return nom; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public List<Favori> getFavoris() { return favoris; }
}
