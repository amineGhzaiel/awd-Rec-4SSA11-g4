package org.example.depot_condidature.controller;

import jakarta.validation.Valid;
import org.example.depot_condidature.dto.CandidatureRequest;
import org.example.depot_condidature.dto.CandidatureResponse;
import org.example.depot_condidature.dto.ChangementStatutRequest;
import org.example.depot_condidature.service.CandidatureService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidatures")
public class CandidatureController {

    private final CandidatureService service;

    public CandidatureController(CandidatureService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CandidatureResponse> creer(@Valid @RequestBody CandidatureRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.creer(request));
    }

    @GetMapping
    public List<CandidatureResponse> lister(@RequestParam(required = false) String candidatId,
                                            @RequestParam(required = false) Long annonceId,
                                            @RequestParam(required = false) String recruteurId) {
        return service.lister(candidatId, annonceId, recruteurId);
    }

    @GetMapping("/{id}")
    public CandidatureResponse trouver(@PathVariable String id) {
        return service.trouver(id);
    }

    @PatchMapping("/{id}/statut")
    public CandidatureResponse changerStatut(@PathVariable String id,
                                             @Valid @RequestBody ChangementStatutRequest request) {
        return service.changerStatut(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable String id) {
        service.supprimer(id);
    }
}
