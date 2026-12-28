package tn.esprit.jobboard.annonces.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.jobboard.annonces.client.CandidatureClient;
import tn.esprit.jobboard.annonces.client.CompteClient;
import tn.esprit.jobboard.annonces.dto.AnnonceResponse;
import tn.esprit.jobboard.annonces.dto.CreerAnnonceRequest;
import tn.esprit.jobboard.annonces.dto.CritereRequest;
import tn.esprit.jobboard.annonces.entity.Annonce;
import tn.esprit.jobboard.annonces.entity.CriterePoste;
import tn.esprit.jobboard.annonces.entity.StatutAnnonce;
import tn.esprit.jobboard.annonces.entity.TypeContrat;
import tn.esprit.jobboard.annonces.exception.AccesInterditException;
import tn.esprit.jobboard.annonces.exception.AnnonceIntrouvableException;
import tn.esprit.jobboard.annonces.exception.AnnonceNonModifiableException;
import tn.esprit.jobboard.annonces.exception.TransitionInterditeException;
import tn.esprit.jobboard.annonces.repository.AnnonceRepository;
import tn.esprit.jobboard.annonces.repository.AnnonceSpecifications;

@Service
public class AnnonceService {

    /**
     * Exchange topic commun : annonce.publiee (corps JSON : annonceId, titre, ville, recruteurId),
     * annonce.cloturee / annonce.supprimee (corps = id de l'annonce).
     */
    private static final String EVENTS_EXCHANGE = "jobboard.events";

    private static final Logger log = LoggerFactory.getLogger(AnnonceService.class);

    private final AnnonceRepository repository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper json;
    private final PublicationRepository publications;
    private final CompteClient compteClient;
    private final CandidatureClient candidatureClient;

    public AnnonceService(AnnonceRepository repository, RabbitTemplate rabbitTemplate, ObjectMapper json,
                          CompteClient compteClient, CandidatureClient candidatureClient, PublicationRepository publications) {
        this.publications = publications;
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
        this.json = json;
        this.compteClient = compteClient;
        this.candidatureClient = candidatureClient;
    }

    /** L'evenement part seulement si la transaction reussit : aucun message pour un changement annule. */
    private void publierApresCommit(String routingKey, String corps) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                publier(routingKey, corps);
            }
        });
    }

    private void publier(String routingKey, String corps) {
        try {
            rabbitTemplate.convertAndSend(EVENTS_EXCHANGE, routingKey, corps);
        } catch (Exception e) {
            log.warn("Evenement {} non publie (RabbitMQ indisponible) : {}", routingKey, e.getMessage());
        }
    }

    private String publication(Annonce a) {
        try {
            return json.writeValueAsString(Map.of("annonceId", a.getId(), "titre", a.getTitre(),
                    "ville", a.getVille(), "recruteurId", a.getRecruteurId()));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    /** OpenFeign vers user-service : 400 compte inconnu, 403 si ce n'est pas un recruteur, 503 si le service ne repond pas. */
    private void verifierRecruteur(String recruteurId) {
        Map<String, Object> compte;
        try {
            compte = compteClient.trouver(recruteurId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Compte recruteur introuvable : " + recruteurId);
        } catch (RuntimeException e) {
            log.warn("Appel vers user-service impossible : {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "user-service indisponible, impossible de verifier le recruteur");
        }
        if (!"RECRUTEUR".equals(compte.get("role"))) {
            throw new AccesInterditException("Seul un compte RECRUTEUR peut creer une annonce");
        }
    }

    /** OpenFeign vers depot-condidature : nombre de candidatures recues (proprietaire uniquement). */
    public int compterCandidatures(Long id, String recruteurId) {
        Annonce a = repository.findById(id).orElseThrow(() -> new AnnonceIntrouvableException(id));
        if (!a.getRecruteurId().equals(recruteurId)) {
            throw new AccesInterditException("Seul le recruteur proprietaire peut voir les candidatures de cette annonce");
        }
        try {
            return candidatureClient.parAnnonce(id).size();
        } catch (RuntimeException e) {
            log.warn("Appel vers depot-condidature impossible : {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "depot-condidature indisponible");
        }
    }

    @Transactional
    public AnnonceResponse creer(CreerAnnonceRequest req, String recruteurId) {
        verifierRecruteur(recruteurId);
        Annonce a = new Annonce();
        a.setTitre(req.titre().trim());
        a.setDescription(req.description().trim());
        a.setVille(req.ville().trim());
        a.setTypeContrat(req.typeContrat());
        a.setRecruteurId(recruteurId);
        a.setStatut(StatutAnnonce.BROUILLON);
        List<CritereRequest> criteres = req.criteres() == null ? List.of() : req.criteres();
        criteres.forEach(c -> a.ajouterCritere(new CriterePoste(c.libelle().trim(), c.valeur(), c.obligatoire())));
        Annonce saved = repository.save(a);
        if (req.publier()) {
            return changerStatut(saved.getId(), StatutAnnonce.PUBLIEE, recruteurId);
        }
        return AnnonceResponse.de(saved);
    }

    /** Liste publique : uniquement les annonces PUBLIEE, filtrables par ville et type de contrat. */
    @Transactional(readOnly = true)
    public Page<AnnonceResponse> rechercher(String ville, TypeContrat contrat, Pageable pageable) {
        Specification<Annonce> spec = Specification.where(AnnonceSpecifications.publiee())
                .and(AnnonceSpecifications.villeEgale(ville))
                .and(AnnonceSpecifications.contratEgal(contrat));
        return repository.findAll(spec, pageable).map(AnnonceResponse::de);
    }

    @Transactional(readOnly = true)
    public Page<AnnonceResponse> mesAnnonces(String recruteurId, Pageable pageable) {
        return repository.findByRecruteurId(recruteurId, pageable).map(AnnonceResponse::de);
    }

    /**
     * Detail d'une annonce. Une annonce non publiee n'est visible que par son recruteur ;
     * pour les autres elle apparait comme introuvable (404) afin de ne pas reveler son existence.
     */
    @Transactional(readOnly = true)
    public AnnonceResponse obtenir(Long id, String demandeurId) {
        Annonce a = repository.findById(id).orElseThrow(() -> new AnnonceIntrouvableException(id));
        boolean proprietaire = demandeurId != null && demandeurId.equals(a.getRecruteurId());
        if (a.getStatut() != StatutAnnonce.PUBLIEE && !proprietaire) {
            throw new AnnonceIntrouvableException(id);
        }
        return AnnonceResponse.de(a);
    }

    @Transactional
    public AnnonceResponse changerStatut(Long id, StatutAnnonce cible, String recruteurId) {
        Annonce a = repository.findById(id).orElseThrow(() -> new AnnonceIntrouvableException(id));
        if (!a.getRecruteurId().equals(recruteurId)) {
            throw new AccesInterditException("Seul le recruteur proprietaire peut modifier cette annonce");
        }
        if (!a.getStatut().peutPasserA(cible)) {
            throw new TransitionInterditeException(a.getStatut(), cible);
        }
        a.setStatut(cible);
        Instant maintenant = Instant.now();
        if (cible == StatutAnnonce.PUBLIEE) {
            a.setDatePublication(maintenant);
            publications.save(new PublicationEnAttente(publication(a)));
        } else if (cible == StatutAnnonce.CLOTUREE) {
            a.setDateCloture(maintenant);
            publierApresCommit("annonce.cloturee", String.valueOf(id));
        }
        return AnnonceResponse.de(a);
    }

    /** Modifie le contenu d'un BROUILLON (proprietaire uniquement). Les criteres sont remplaces. */
    @Transactional
    public AnnonceResponse modifier(Long id, CreerAnnonceRequest req, String recruteurId) {
        Annonce a = chargerPourModification(id, recruteurId);
        a.setTitre(req.titre().trim());
        a.setDescription(req.description().trim());
        a.setVille(req.ville().trim());
        a.setTypeContrat(req.typeContrat());
        a.getCriteres().clear();
        List<CritereRequest> criteres = req.criteres() == null ? List.of() : req.criteres();
        criteres.forEach(c -> a.ajouterCritere(new CriterePoste(c.libelle().trim(), c.valeur(), c.obligatoire())));
        return AnnonceResponse.de(repository.saveAndFlush(a));
    }

    /** Supprime un BROUILLON (proprietaire uniquement). Une annonce publiee se cloture, elle ne se supprime pas. */
    @Transactional
    public void supprimer(Long id, String recruteurId) {
        repository.delete(chargerPourModification(id, recruteurId));
        publierApresCommit("annonce.supprimee", String.valueOf(id));
    }

    /** Ordre des controles : 404 (inexistante), 403 (pas le proprietaire), 409 (plus un brouillon). */
    private Annonce chargerPourModification(Long id, String recruteurId) {
        Annonce a = repository.findById(id).orElseThrow(() -> new AnnonceIntrouvableException(id));
        if (!a.getRecruteurId().equals(recruteurId)) {
            throw new AccesInterditException("Seul le recruteur proprietaire peut modifier cette annonce");
        }
        if (a.getStatut() != StatutAnnonce.BROUILLON) {
            throw new AnnonceNonModifiableException(a.getStatut());
        }
        return a;
    }
}