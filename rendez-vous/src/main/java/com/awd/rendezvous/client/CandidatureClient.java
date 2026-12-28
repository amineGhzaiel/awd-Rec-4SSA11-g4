package com.awd.rendezvous.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

/** Appel synchrone vers depot-condidature (nom Eureka) : la candidature existe-t-elle ? */
@FeignClient(name = "depot-condidature", path = "/api/candidatures")
public interface CandidatureClient {

    @GetMapping("/{id}")
    Map<String, Object> trouver(@PathVariable("id") String id);
}
