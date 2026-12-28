package com.awd.rendezvous.controller;

import com.awd.rendezvous.dto.RendezVousRequest;
import com.awd.rendezvous.dto.RendezVousResponse;
import com.awd.rendezvous.dto.StatutRequest;
import com.awd.rendezvous.entity.StatutRDV;
import com.awd.rendezvous.service.RendezVousService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/rendez-vous")
@Tag(name = "Rendez-vous", description = "Planification des rendez-vous de recrutement")
public class RendezVousController {

    private final RendezVousService service;

    public RendezVousController(RendezVousService service) {
        this.service = service;
    }

    @Operation(summary = "Planifier un rendez-vous")
    @ApiResponse(responseCode = "201", description = "Rendez-vous planifie")
    @ApiResponse(responseCode = "400", description = "Donnees invalides")
    @ApiResponse(responseCode = "409", description = "Creneau indisponible ou rendez-vous deja planifie")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RendezVousResponse planifier(@Valid @RequestBody RendezVousRequest request) {
        return service.planifier(request);
    }

    @Operation(summary = "Lister les rendez-vous (filtre optionnel ?statut=)")
    @GetMapping
    public List<RendezVousResponse> lister(@RequestParam(required = false) StatutRDV statut) {
        return service.lister(statut);
    }

    @Operation(summary = "Detail d'un rendez-vous")
    @ApiResponse(responseCode = "200", description = "Detail")
    @ApiResponse(responseCode = "404", description = "Introuvable")
    @GetMapping("/{id}")
    public RendezVousResponse detail(@PathVariable UUID id) {
        return service.trouver(id);
    }

    @Operation(summary = "Modifier un rendez-vous planifie")
    @ApiResponse(responseCode = "200", description = "Modifie")
    @ApiResponse(responseCode = "409", description = "Non modifiable ou creneau indisponible")
    @PutMapping("/{id}")
    public RendezVousResponse modifier(@PathVariable UUID id, @Valid @RequestBody RendezVousRequest request) {
        return service.modifier(id, request);
    }

    @Operation(summary = "Changer le statut (annuler, terminer)")
    @ApiResponse(responseCode = "200", description = "Modifie")
    @ApiResponse(responseCode = "409", description = "Transition interdite")
    @PatchMapping("/{id}/statut")
    public RendezVousResponse changerStatut(@PathVariable UUID id, @Valid @RequestBody StatutRequest request) {
        return service.changerStatut(id, request.statut());
    }

    @Operation(summary = "Supprimer un rendez-vous")
    @ApiResponse(responseCode = "204", description = "Supprime")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable UUID id) {
        service.supprimer(id);
    }
}
