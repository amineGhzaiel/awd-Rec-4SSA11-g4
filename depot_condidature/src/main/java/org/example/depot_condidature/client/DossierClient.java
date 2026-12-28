package org.example.depot_condidature.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

/** Appel synchrone vers dossier-candidat (nom Eureka) : la version de CV jointe existe-t-elle ? */
@FeignClient(name = "dossier-candidat", path = "/api/versions-cv")
public interface DossierClient {

    @GetMapping("/{id}")
    Map<String, Object> trouverVersionCv(@PathVariable("id") String id);
}
