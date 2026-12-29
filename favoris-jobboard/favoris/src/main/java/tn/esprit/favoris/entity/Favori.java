package tn.esprit.favoris.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Annonce rangée dans une liste. listeId est une clé étrangère vers listes_favoris.
 * annonceId est une simple référence vers le microservice Annonces (pas de clé étrangère :
 * chaque microservice possède sa propre base).
 */
@Entity
@Table(name = "favoris",
        uniqueConstraints = @UniqueConstraint(name = "uk_favori_liste_annonce",
                columnNames = {"liste_id", "annonce_id"}))
public class Favori {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 36)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "liste_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_favori_liste"))
    private ListeFavoris liste;

    @Column(name = "annonce_id", nullable = false)
    private Long annonceId;

    @Column(name = "date_ajout", nullable = false)
    private LocalDateTime dateAjout;

    protected Favori() {
    }

    Favori(ListeFavoris liste, Long annonceId) {
        this.liste = liste;
        this.annonceId = annonceId;
        this.dateAjout = LocalDateTime.now();
    }

    public UUID getId() { return id; }
    public ListeFavoris getListe() { return liste; }
    public Long getAnnonceId() { return annonceId; }
    public LocalDateTime getDateAjout() { return dateAjout; }
}
