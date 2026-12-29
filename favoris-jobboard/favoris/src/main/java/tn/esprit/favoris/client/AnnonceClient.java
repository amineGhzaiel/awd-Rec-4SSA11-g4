package tn.esprit.favoris.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;


/**
 * Appel synchrone vers le microservice Annonces, retrouvé par son nom dans Eureka
 * (pas d'adresse écrite en dur). Utilisé pour vérifier qu'une annonce existe avant
 * de l'ajouter aux favoris.
 * Prérequis côté Annonces : exposer GET /api/annonces/{id} (200 si trouvée, 404 sinon).
 */
@FeignClient(name = "${favoris.annonces.service-name:annonces}", path = "/api/annonces")
public interface AnnonceClient {

    @GetMapping("/{id}")
    AnnonceResume trouverParId(@PathVariable("id") Long id);
}
