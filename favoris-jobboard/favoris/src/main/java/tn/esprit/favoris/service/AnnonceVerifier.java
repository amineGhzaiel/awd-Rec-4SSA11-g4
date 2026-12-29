package tn.esprit.favoris.service;

import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tn.esprit.favoris.client.AnnonceClient;
import tn.esprit.favoris.exception.RessourceIntrouvableException;
import tn.esprit.favoris.exception.ServiceIndisponibleException;


/** Traduit les réponses de Annonces en exceptions métier de Favoris. */
@Component
public class AnnonceVerifier {

    private static final Logger log = LoggerFactory.getLogger(AnnonceVerifier.class);

    private final AnnonceClient annonceClient;

    public AnnonceVerifier(AnnonceClient annonceClient) {
        this.annonceClient = annonceClient;
    }

    public void verifierExistence(Long annonceId) {
        try {
            annonceClient.trouverParId(annonceId);
        } catch (FeignException.NotFound e) {
            throw new RessourceIntrouvableException("L'annonce " + annonceId + " n'existe pas.");
        } catch (FeignException e) {
            // 5xx, délai dépassé, aucune instance dans Eureka...
            log.warn("Annonces indisponible (statut {}) : {}", e.status(), e.getMessage());
            throw new ServiceIndisponibleException(
                    "Le service Annonces ne répond pas, impossible de vérifier l'annonce. Réessayez plus tard.");
        } catch (RuntimeException e) {
            // Exemple : « No servers available for service: annonces » (Annonces non démarré)
            log.warn("Appel vers Annonces impossible : {}", e.getMessage());
            throw new ServiceIndisponibleException(
                    "Le service Annonces est introuvable dans Eureka, impossible de vérifier l'annonce.");
        }
    }
}
