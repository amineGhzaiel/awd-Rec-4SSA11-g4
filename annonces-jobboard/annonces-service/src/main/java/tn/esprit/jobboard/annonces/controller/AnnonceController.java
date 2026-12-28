package tn.esprit.jobboard.annonces.controller;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.Map;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tn.esprit.jobboard.annonces.dto.AnnonceResponse;
import tn.esprit.jobboard.annonces.dto.ChangerStatutRequest;
import tn.esprit.jobboard.annonces.dto.CreerAnnonceRequest;
import tn.esprit.jobboard.annonces.dto.PageResponse;
import tn.esprit.jobboard.annonces.entity.TypeContrat;
import tn.esprit.jobboard.annonces.service.AnnonceService;

@RestController
@RequestMapping("/api/annonces")
public class AnnonceController {

    private static final int TAILLE_MAX = 50;

    private final AnnonceService service;

    public AnnonceController(AnnonceService service) {
        this.service = service;
    }

    /** 201 brouillon ou annonce immédiatement publiée selon le champ publier */
    @PostMapping
    public ResponseEntity<AnnonceResponse> creer(@Valid @RequestBody CreerAnnonceRequest req,
                                                 @RequestParam String recruteurId) {
        AnnonceResponse cree = service.creer(req, recruteurId);
        return ResponseEntity.created(URI.create("/api/annonces/" + cree.id())).body(cree);
    }

    /** 200 liste publique filtree et paginee (ville, contrat). */
    @GetMapping
    public PageResponse<AnnonceResponse> lister(@RequestParam(required = false) String ville,
                                                @RequestParam(required = false) TypeContrat contrat,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return PageResponse.de(service.rechercher(ville, contrat, pageable(page, size, "datePublication")));
    }

    /** Annonces d'un recruteur (brouillons inclus). */
    @GetMapping("/mes-annonces")
    public PageResponse<AnnonceResponse> mesAnnonces(@RequestParam String recruteurId,
                                                     @RequestParam(defaultValue = "0") int page,
                                                     @RequestParam(defaultValue = "10") int size) {
        return PageResponse.de(service.mesAnnonces(recruteurId, pageable(page, size, "dateCreation")));
    }

    /** Detail d'une annonce : utilise aussi par Depots (OpenFeign) via le champ "ouverte". */
    @GetMapping("/{id}")
    public AnnonceResponse detail(@PathVariable Long id,
                                  @RequestParam(required = false) String recruteurId) {
        return service.obtenir(id, recruteurId);
    }

    /** Nombre de candidatures recues (OpenFeign vers depot-condidature). */
    @GetMapping("/{id}/candidatures/nombre")
    public Map<String, Integer> nombreCandidatures(@PathVariable Long id, @RequestParam String recruteurId) {
        return Map.of("nombre", service.compterCandidatures(id, recruteurId));
    }

    /** 200 modifiee / 403 interdit / 409 transition */
    @PatchMapping("/{id}/statut")
    public AnnonceResponse changerStatut(@PathVariable Long id,
                                         @Valid @RequestBody ChangerStatutRequest req,
                                         @RequestParam String recruteurId) {
        return service.changerStatut(id, req.statut(), recruteurId);
    }

    /** 200 modifiee / 400 invalide / 403 interdit / 404 / 409 si l'annonce n'est plus un brouillon */
    @PutMapping("/{id}")
    public AnnonceResponse modifier(@PathVariable Long id,
                                    @Valid @RequestBody CreerAnnonceRequest req,
                                    @RequestParam String recruteurId) {
        return service.modifier(id, req, recruteurId);
    }

    /** 204 supprimee / 403 interdit / 404 / 409 si l'annonce n'est plus un brouillon */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(@PathVariable Long id,
                                          @RequestParam String recruteurId) {
        service.supprimer(id, recruteurId);
        return ResponseEntity.noContent().build();
    }

    private PageRequest pageable(int page, int size, String tri) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), TAILLE_MAX),
                Sort.by(Sort.Direction.DESC, tri).and(Sort.by(Sort.Direction.DESC, "id")));
    }
}