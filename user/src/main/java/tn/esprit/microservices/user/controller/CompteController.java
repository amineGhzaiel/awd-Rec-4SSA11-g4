package tn.esprit.microservices.user.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.esprit.microservices.user.domain.Compte;
import tn.esprit.microservices.user.service.ActiviteService;
import tn.esprit.microservices.user.service.CompteService;

import java.util.List;

@RestController
@RequestMapping("/api/comptes")
public class CompteController {

    private final CompteService service;
    private final ActiviteService activiteService;

    public CompteController(CompteService service, ActiviteService activiteService) {
        this.service = service;
        this.activiteService = activiteService;
    }

    @GetMapping
    public List<Compte> findAll() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    public Compte findById(@PathVariable String id) {
        return service.findById(id);
    }

    /** Dossier et candidatures du compte (OpenFeign vers dossier-candidat et depot-condidature). */
    @GetMapping("/{id}/activite")
    public ActiviteService.Activite activite(@PathVariable String id) {
        return activiteService.activite(id);
    }

    @GetMapping("/by-email")
    public Compte findByEmail(@RequestParam String email) {
        return service.findByEmail(email);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Compte create(@Valid @RequestBody Compte compte) {
        return service.create(compte);
    }

    @PutMapping("/{id}")
    public Compte update(@PathVariable String id, @Valid @RequestBody Compte compte) {
        return service.update(id, compte);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        service.delete(id);
    }
}
