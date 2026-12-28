package tn.esprit.jobboard.annonces.repository;

import org.springframework.data.jpa.domain.Specification;
import tn.esprit.jobboard.annonces.entity.Annonce;
import tn.esprit.jobboard.annonces.entity.StatutAnnonce;
import tn.esprit.jobboard.annonces.entity.TypeContrat;

public final class AnnonceSpecifications {

    private AnnonceSpecifications() {}

    public static Specification<Annonce> publiee() {
        return (root, query, cb) -> cb.equal(root.get("statut"), StatutAnnonce.PUBLIEE);
    }

    public static Specification<Annonce> villeEgale(String ville) {
        return (root, query, cb) ->
                ville == null || ville.isBlank()
                        ? null
                        : cb.equal(cb.lower(root.get("ville")), ville.trim().toLowerCase());
    }

    public static Specification<Annonce> contratEgal(TypeContrat contrat) {
        return (root, query, cb) -> contrat == null ? null : cb.equal(root.get("typeContrat"), contrat);
    }
}
