package tn.esprit.microservices.user.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

/** Appel synchrone vers depot-condidature : candidatures d'un compte. */
@FeignClient(name = "depot-condidature", path = "/api/candidatures")
public interface CandidatureClient {

    @GetMapping
    List<Map<String, Object>> lister(@RequestParam(name = "candidatId", required = false) String candidatId,
                                     @RequestParam(name = "recruteurId", required = false) String recruteurId);
}
