package tn.esprit.microservices.user.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/** Appel synchrone vers dossier-candidat : dossier d'un compte. */
@FeignClient(name = "dossier-candidat", path = "/api/dossiers-candidats")
public interface DossierClient {

    @GetMapping("/by-compte")
    Map<String, Object> parCompte(@RequestParam("compteId") String compteId);
}
