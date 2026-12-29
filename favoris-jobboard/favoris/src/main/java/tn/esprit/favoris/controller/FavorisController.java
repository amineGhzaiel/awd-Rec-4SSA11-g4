package tn.esprit.favoris.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import tn.esprit.favoris.dto.AjouterFavoriRequest;
import tn.esprit.favoris.dto.CreerListeRequest;
import tn.esprit.favoris.dto.FavoriResponse;
import tn.esprit.favoris.dto.ListeResponse;
import tn.esprit.favoris.service.FavorisService;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api")
@Tag(name = "Favoris", description = "Listes d'annonces sauvegardées par le candidat")
public class FavorisController {

    /** Identifiant du candidat connecté (rempli par la Gateway une fois le JWT vérifié). */
    static final String USER_HEADER = "X-User-Id";

    private final FavorisService service;

    public FavorisController(FavorisService service) {
        this.service = service;
    }

    @Operation(summary = "Créer une liste de favoris")
    @Parameter(name = USER_HEADER, in = ParameterIn.HEADER, required = true,
            description = "Identifiant (UUID) du candidat connecté", example = "11111111-1111-1111-1111-111111111111")
    @ApiResponse(responseCode = "201", description = "Liste créée (en-tête Location)")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Nom de liste déjà utilisé par ce candidat",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/listes")
    public ResponseEntity<ListeResponse> creerListe(@RequestHeader(USER_HEADER) String candidatId,
                                                    @Valid @RequestBody CreerListeRequest request) {
        ListeResponse liste = service.creerListe(candidatId, request.nom());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(liste.id()).toUri();
        return ResponseEntity.created(location).body(liste);
    }

    @Operation(summary = "Lister mes listes avec leurs favoris (paginé)")
    @Parameter(name = USER_HEADER, in = ParameterIn.HEADER, required = true,
            description = "Identifiant (UUID) du candidat connecté", example = "11111111-1111-1111-1111-111111111111")
    @ApiResponse(responseCode = "200", description = "Page de listes du candidat")
    @GetMapping("/listes")
    public Page<ListeResponse> mesListes(@RequestHeader(USER_HEADER) String candidatId,
                                         @ParameterObject
                                         @PageableDefault(size = 10, sort = "dateCreation", direction = Sort.Direction.DESC)
                                         Pageable pageable) {
        return service.mesListes(candidatId, pageable);
    }

    @Operation(summary = "Consulter une de mes listes")
    @Parameter(name = USER_HEADER, in = ParameterIn.HEADER, required = true,
            description = "Identifiant (UUID) du candidat connecté", example = "11111111-1111-1111-1111-111111111111")
    @ApiResponse(responseCode = "200", description = "Liste trouvée")
    @ApiResponse(responseCode = "403", description = "La liste appartient à un autre candidat",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Liste introuvable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @GetMapping("/listes/{id}")
    public ListeResponse uneListe(@RequestHeader(USER_HEADER) String candidatId,
                                  @PathVariable("id") UUID listeId) {
        return service.uneListe(candidatId, listeId);
    }

    @Operation(summary = "Ajouter une annonce à une liste",
            description = "Vérifie auprès du microservice Annonces (OpenFeign) que l'annonce existe.")
    @Parameter(name = USER_HEADER, in = ParameterIn.HEADER, required = true,
            description = "Identifiant (UUID) du candidat connecté", example = "11111111-1111-1111-1111-111111111111")
    @ApiResponse(responseCode = "201", description = "Annonce ajoutée (en-tête Location)")
    @ApiResponse(responseCode = "403", description = "La liste appartient à un autre candidat",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Liste ou annonce introuvable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Annonce déjà dans la liste",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "503", description = "Service Annonces indisponible",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @PostMapping("/listes/{id}/favoris")
    public ResponseEntity<FavoriResponse> ajouterFavori(@RequestHeader(USER_HEADER) String candidatId,
                                                        @PathVariable("id") UUID listeId,
                                                        @Valid @RequestBody AjouterFavoriRequest request) {
        FavoriResponse favori = service.ajouterFavori(candidatId, listeId, request.annonceId());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/favoris/{id}").buildAndExpand(favori.id()).toUri();
        return ResponseEntity.created(location).body(favori);
    }

    @Operation(summary = "Retirer une annonce de sa liste")
    @Parameter(name = USER_HEADER, in = ParameterIn.HEADER, required = true,
            description = "Identifiant (UUID) du candidat connecté", example = "11111111-1111-1111-1111-111111111111")
    @ApiResponse(responseCode = "204", description = "Favori supprimé")
    @ApiResponse(responseCode = "403", description = "Le favori appartient à un autre candidat",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "Favori introuvable",
            content = @Content(mediaType = "application/problem+json", schema = @Schema(implementation = ProblemDetail.class)))
    @DeleteMapping("/favoris/{id}")
    public ResponseEntity<Void> supprimerFavori(@RequestHeader(USER_HEADER) String candidatId,
                                                @PathVariable("id") UUID favoriId) {
        service.supprimerFavori(candidatId, favoriId);
        return ResponseEntity.noContent().build();
    }
}
