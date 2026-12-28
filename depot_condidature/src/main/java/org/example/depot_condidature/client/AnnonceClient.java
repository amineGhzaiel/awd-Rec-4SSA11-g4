package org.example.depot_condidature.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Appel synchrone vers annonces-service (nom Eureka) : l'annonce existe-t-elle et est-elle ouverte ? */
@FeignClient(name = "annonces-service", path = "/api/annonces")
public interface AnnonceClient {

    @GetMapping("/{id}")
    AnnonceResume trouverParId(@PathVariable("id") Long id);

    @JsonIgnoreProperties(ignoreUnknown = true)
    record AnnonceResume(Long id, String titre, boolean ouverte, String recruteurId) {
    }
}
