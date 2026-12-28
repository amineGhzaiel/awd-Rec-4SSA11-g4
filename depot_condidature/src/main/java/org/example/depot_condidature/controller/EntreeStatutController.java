package org.example.depot_condidature.controller;

import org.example.depot_condidature.dto.EntreeStatutResponse;
import org.example.depot_condidature.service.EntreeStatutService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/candidatures/{candidatureId}/historique")
public class EntreeStatutController {

    private final EntreeStatutService service;

    public EntreeStatutController(EntreeStatutService service) {
        this.service = service;
    }

    @GetMapping
    public List<EntreeStatutResponse> historique(@PathVariable String candidatureId) {
        return service.historique(candidatureId);
    }
}
