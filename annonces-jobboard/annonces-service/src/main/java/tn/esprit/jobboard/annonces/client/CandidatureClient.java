package tn.esprit.jobboard.annonces.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/** Appel synchrone vers depot-condidature : candidatures recues par une annonce. */
@FeignClient(name = "depot-condidature", path = "/api/candidatures")
public interface CandidatureClient {

    @GetMapping
    List<Map<String, Object>> parAnnonce(@RequestParam("annonceId") Long annonceId);
}
