package tn.esprit.microservices.user.service;

import feign.FeignException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.microservices.user.client.CandidatureClient;
import tn.esprit.microservices.user.client.DossierClient;
import tn.esprit.microservices.user.domain.Compte;
import tn.esprit.microservices.user.domain.RoleCompte;

import java.util.function.Supplier;

/** Vue d'ensemble d'un compte, composee par deux appels OpenFeign (dossier-candidat, depot-condidature). */
@Service
public class ActiviteService {

    /** dossierId est null pour un compte sans dossier. candidatures : deposees (candidat) ou recues (recruteur). */
    public record Activite(String compteId, RoleCompte role, String dossierId, int candidatures) {
    }

    private final CompteService compteService;
    private final DossierClient dossierClient;
    private final CandidatureClient candidatureClient;

    public ActiviteService(CompteService compteService, DossierClient dossierClient, CandidatureClient candidatureClient) {
        this.compteService = compteService;
        this.dossierClient = dossierClient;
        this.candidatureClient = candidatureClient;
    }

    public Activite activite(String id) {
        Compte compte = compteService.findById(id);
        boolean recruteur = compte.getRole() == RoleCompte.RECRUTEUR;
        String dossierId = appeler("dossier-candidat", () -> {
            try {
                return (String) dossierClient.parCompte(id).get("id");
            } catch (FeignException.NotFound e) {
                return null;
            }
        });
        int candidatures = appeler("depot-condidature",
                () -> candidatureClient.lister(recruteur ? null : id, recruteur ? id : null).size());
        return new Activite(id, compte.getRole(), dossierId, candidatures);
    }

    private static <T> T appeler(String service, Supplier<T> appel) {
        try {
            return appel.get();
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, service + " indisponible", e);
        }
    }
}
