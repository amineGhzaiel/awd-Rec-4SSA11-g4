package tn.esprit.favoris.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.favoris.dto.FavoriResponse;
import tn.esprit.favoris.dto.ListeResponse;
import tn.esprit.favoris.entity.Favori;
import tn.esprit.favoris.entity.ListeFavoris;
import tn.esprit.favoris.exception.AccesInterditException;
import tn.esprit.favoris.exception.ConflitException;
import tn.esprit.favoris.exception.RessourceIntrouvableException;
import tn.esprit.favoris.repository.FavoriRepository;
import tn.esprit.favoris.repository.ListeFavorisRepository;

import java.util.UUID;

@Service
public class FavorisService {

    private final ListeFavorisRepository listeRepository;
    private final FavoriRepository favoriRepository;
    private final AnnonceVerifier annonceVerifier;

    public FavorisService(ListeFavorisRepository listeRepository,
                          FavoriRepository favoriRepository,
                          AnnonceVerifier annonceVerifier) {
        this.listeRepository = listeRepository;
        this.favoriRepository = favoriRepository;
        this.annonceVerifier = annonceVerifier;
    }

    /** POST /api/listes */
    @Transactional
    public ListeResponse creerListe(String candidatId, String nom) {
        String nomPropre = nom.trim();
        if (listeRepository.existsByCandidatIdAndNomIgnoreCase(candidatId, nomPropre)) {
            throw new ConflitException("Vous avez déjà une liste nommée « " + nomPropre + " ».");
        }
        try {
            ListeFavoris liste = listeRepository.saveAndFlush(new ListeFavoris(candidatId, nomPropre));
            return ListeResponse.from(liste);
        } catch (DataIntegrityViolationException e) {
            // Deux créations simultanées : la contrainte UNIQUE (candidat_id, nom) tranche.
            throw new ConflitException("Vous avez déjà une liste nommée « " + nomPropre + " ».");
        }
    }

    /** GET /api/listes : uniquement les listes du candidat connecté. */
    @Transactional(readOnly = true)
    public Page<ListeResponse> mesListes(String candidatId, Pageable pageable) {
        return listeRepository.findByCandidatId(candidatId, pageable).map(ListeResponse::from);
    }

    /** GET /api/listes/{id} : cible de l'en-tête Location renvoyé à la création. */
    @Transactional(readOnly = true)
    public ListeResponse uneListe(String candidatId, UUID listeId) {
        return ListeResponse.from(listeDuCandidat(candidatId, listeId));
    }

    private ListeFavoris listeDuCandidat(String candidatId, UUID listeId) {
        ListeFavoris liste = listeRepository.findById(listeId)
                .orElseThrow(() -> new RessourceIntrouvableException("La liste " + listeId + " n'existe pas."));
        if (!liste.appartientA(candidatId)) {
            throw new AccesInterditException("Cette liste appartient à un autre candidat.");
        }
        return liste;
    }

    /** POST /api/listes/{id}/favoris */
    @Transactional
    public FavoriResponse ajouterFavori(String candidatId, UUID listeId, Long annonceId) {
        ListeFavoris liste = listeDuCandidat(candidatId, listeId);
        if (favoriRepository.existsByListeIdAndAnnonceId(listeId, annonceId)) {
            throw new ConflitException("Cette annonce est déjà dans la liste « " + liste.getNom() + " ».");
        }
        // Appel synchrone (OpenFeign) vers Annonces : 404 si l'annonce n'existe pas
        annonceVerifier.verifierExistence(annonceId);

        Favori favori = liste.ajouterFavori(annonceId);
        try {
            // persist explicite du nouveau favori : il reçoit son id immédiatement
            favori = favoriRepository.saveAndFlush(favori);
        } catch (DataIntegrityViolationException e) {
            throw new ConflitException("Cette annonce est déjà dans la liste « " + liste.getNom() + " ».");
        }
        return FavoriResponse.from(favori);
    }

    /** DELETE /api/favoris/{id} */
    @Transactional
    public void supprimerFavori(String candidatId, UUID favoriId) {
        Favori favori = favoriRepository.findById(favoriId)
                .orElseThrow(() -> new RessourceIntrouvableException("Le favori " + favoriId + " n'existe pas."));
        ListeFavoris liste = favori.getListe();
        if (!liste.appartientA(candidatId)) {
            throw new AccesInterditException("Ce favori appartient à un autre candidat.");
        }
        liste.retirerFavori(favori);
    }
}
