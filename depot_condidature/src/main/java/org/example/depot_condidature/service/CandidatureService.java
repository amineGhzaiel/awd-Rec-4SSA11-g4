package org.example.depot_condidature.service;

import feign.FeignException;
import org.example.depot_condidature.client.AnnonceClient;
import org.example.depot_condidature.client.DossierClient;
import org.example.depot_condidature.dto.CandidatureRequest;
import org.example.depot_condidature.dto.CandidatureResponse;
import org.example.depot_condidature.dto.ChangementStatutRequest;
import org.example.depot_condidature.entity.Candidature;
import org.example.depot_condidature.entity.EntreeStatut;
import org.example.depot_condidature.enums.StatutDossier;
import org.example.depot_condidature.exception.DuplicateCandidatureException;
import org.example.depot_condidature.exception.ResourceNotFoundException;
import org.example.depot_condidature.exception.ServiceIndisponibleException;
import org.example.depot_condidature.mapper.CandidatureMapper;
import org.example.depot_condidature.repository.CandidatureRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class CandidatureService {

    private static final Logger log = LoggerFactory.getLogger(CandidatureService.class);

    private final CandidatureRepository repository;
    private final CandidatureMapper mapper;
    private final AnnonceClient annonceClient;
    private final DossierClient dossierClient;
    private final NotificationPublisher notifications;

    public CandidatureService(CandidatureRepository repository, CandidatureMapper mapper,
                              AnnonceClient annonceClient, DossierClient dossierClient,
                              NotificationPublisher notifications) {
        this.repository = repository;
        this.mapper = mapper;
        this.annonceClient = annonceClient;
        this.dossierClient = dossierClient;
        this.notifications = notifications;
    }

    public CandidatureResponse creer(CandidatureRequest request) {
        if (repository.existsByAnnonceIdAndCandidatId(request.annonceId(), request.candidatId())) {
            throw new DuplicateCandidatureException(
                    "Le candidat " + request.candidatId() + " a deja postule a l'annonce " + request.annonceId());
        }
        AnnonceClient.AnnonceResume annonce = chargerAnnonceOuverte(request.annonceId());
        verifierCv(request.cvId());

        Candidature candidature = mapper.toEntity(request);
        // Le recruteur est celui de l'annonce (source de verite : annonces-service)
        candidature.setRecruteurId(annonce.recruteurId());
        candidature.setStatut(StatutDossier.SOUMIS);
        candidature.addEntree(new EntreeStatut(StatutDossier.SOUMIS, request.candidatId(), Instant.now()));
        CandidatureResponse creee = mapper.toResponse(repository.save(candidature));
        notifications.envoyer(annonce.recruteurId(), "CANDIDATURE", "Nouvelle candidature",
                "Un candidat a postulé à votre annonce « " + annonce.titre() + " ».");
        return creee;
    }

    public List<CandidatureResponse> lister(String candidatId, Long annonceId, String recruteurId) {
        List<Candidature> resultat;
        if (candidatId != null) {
            resultat = repository.findByCandidatId(candidatId);
        } else if (annonceId != null) {
            resultat = repository.findByAnnonceId(annonceId);
        } else if (recruteurId != null) {
            resultat = repository.findByRecruteurId(recruteurId);
        } else {
            resultat = repository.findAll();
        }
        return mapper.toResponses(resultat);
    }

    public CandidatureResponse trouver(String id) {
        return mapper.toResponse(chargerOuErreur(id));
    }

    public CandidatureResponse changerStatut(String id, ChangementStatutRequest request) {
        Candidature candidature = chargerOuErreur(id);
        candidature.setStatut(request.statut());
        candidature.addEntree(new EntreeStatut(request.statut(), request.auteurId(), Instant.now()));
        CandidatureResponse modifiee = mapper.toResponse(repository.save(candidature));
        boolean parLeCandidat = request.auteurId().equals(candidature.getCandidatId());
        notifications.envoyer(parLeCandidat ? candidature.getRecruteurId() : candidature.getCandidatId(),
                "CANDIDATURE", "Candidature mise à jour",
                "La candidature à l'annonce n°" + candidature.getAnnonceId() + " est maintenant : " + request.statut() + ".");
        return modifiee;
    }

    public void supprimer(String id) {
        repository.delete(chargerOuErreur(id));
    }

    /** Evenement RabbitMQ de user-service : les candidatures d'un compte supprime sont supprimees. */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "depot-condidature.compte-supprime", durable = "true"),
            exchange = @Exchange(name = "jobboard.events", type = ExchangeTypes.TOPIC),
            key = "compte.supprime"))
    public void compteSupprime(String compteId) {
        repository.deleteByCandidatId(compteId);
        log.info("Candidatures du compte supprime {} retirees", compteId);
    }

    private Candidature chargerOuErreur(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
    }

    /** OpenFeign vers annonces-service : 404 si l'annonce n'existe pas ou n'est pas publiee. */
    private AnnonceClient.AnnonceResume chargerAnnonceOuverte(Long annonceId) {
        try {
            AnnonceClient.AnnonceResume annonce = annonceClient.trouverParId(annonceId);
            if (!annonce.ouverte()) {
                throw new ResourceNotFoundException("L'annonce " + annonceId + " n'accepte plus de candidatures");
            }
            return annonce;
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Annonce introuvable ou non publiee : " + annonceId);
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("Appel vers annonces-service impossible : {}", e.getMessage());
            throw new ServiceIndisponibleException("annonces-service indisponible, impossible de verifier l'annonce");
        }
    }

    /** OpenFeign vers dossier-candidat : 404 si la version de CV n'existe pas. */
    private void verifierCv(String cvId) {
        try {
            dossierClient.trouverVersionCv(cvId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Version de CV introuvable : " + cvId);
        } catch (RuntimeException e) {
            log.warn("Appel vers dossier-candidat impossible : {}", e.getMessage());
            throw new ServiceIndisponibleException("dossier-candidat indisponible, impossible de verifier le CV");
        }
    }
}
