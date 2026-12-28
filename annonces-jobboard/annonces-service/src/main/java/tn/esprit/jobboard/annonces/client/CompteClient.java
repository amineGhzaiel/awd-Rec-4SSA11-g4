package tn.esprit.jobboard.annonces.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

/** Appel synchrone vers user-service : le recruteur existe-t-il ? */
@FeignClient(name = "user-service", path = "/api/comptes")
public interface CompteClient {

    @GetMapping("/{id}")
    Map<String, Object> trouver(@PathVariable("id") String id);
}
