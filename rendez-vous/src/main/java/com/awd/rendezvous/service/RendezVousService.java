package com.awd.rendezvous.service;

import com.awd.rendezvous.client.CandidatureClient;
import com.awd.rendezvous.client.CompteClient;
import com.awd.rendezvous.dto.ParticipantRequest;
import com.awd.rendezvous.dto.RendezVousRequest;
import com.awd.rendezvous.dto.RendezVousResponse;
import com.awd.rendezvous.entity.ParticipantRDV;
import com.awd.rendezvous.entity.RendezVous;
import com.awd.rendezvous.entity.Role;
import com.awd.rendezvous.entity.StatutRDV;
import com.awd.rendezvous.exception.BadRequestException;
import com.awd.rendezvous.exception.ConflictException;
import com.awd.rendezvous.exception.NotFoundException;
import com.awd.rendezvous.repository.RendezVousRepository;
import feign.FeignException;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional
public class RendezVousService {

    private static final UUID NO_EXCLUDE = new UUID(0L, 0L);

    private final RendezVousRepository repository;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm").withZone(ZoneId.of("Africa/Tunis"));

    private final CandidatureClient candidatureClient;
    private final NotificationPublisher notifications;
    private final CompteClient compteClient;

    public RendezVousService(RendezVousRepository repository, CandidatureClient candidatureClient,
                             NotificationPublisher notifications, CompteClient compteClient) {
        this.repository = repository;
        this.candidatureClient = candidatureClient;
        this.notifications = notifications;
        this.compteClient = compteClient;
    }

    // ---------- CREATE ----------
    public RendezVousResponse planifier(RendezVousRequest req) {
        checkDates(req);
        checkRolesUniques(req.participants());
        if (repository.existsByCandidatureIdAndStatut(req.candidatureId(), StatutRDV.PLANIFIE)) {
            throw new ConflictException("Un rendez-vous est deja planifie pour cette candidature");
        }
        checkCreneau(req, NO_EXCLUDE);
        checkCandidature(req.candidatureId());
        checkParticipants(req.participants());

        RendezVous rdv = new RendezVous();
        rdv.setCandidatureId(req.candidatureId());
        rdv.setDebut(req.debut());
        rdv.setFin(req.fin());
        rdv.setStatut(StatutRDV.PLANIFIE);
        req.participants().forEach(p -> rdv.addParticipant(toParticipant(p)));
        RendezVousResponse planifie = RendezVousResponse.from(repository.save(rdv));
        notifier(planifie, "Rendez-vous planifié", "Un rendez-vous est prévu le " + DATE.format(planifie.debut()) + ".");
        return planifie;
    }

    // ---------- READ ----------
    @Transactional(readOnly = true)
    public RendezVousResponse trouver(UUID id) {
        return RendezVousResponse.from(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<RendezVousResponse> lister(StatutRDV statut) {
        List<RendezVous> list = (statut == null) ? repository.findAll() : repository.findByStatut(statut);
        return list.stream().map(RendezVousResponse::from).toList();
    }

    // ---------- UPDATE ----------
    public RendezVousResponse modifier(UUID id, RendezVousRequest req) {
        RendezVous rdv = getOrThrow(id);
        if (rdv.getStatut() != StatutRDV.PLANIFIE) {
            throw new ConflictException("Seul un rendez-vous PLANIFIE peut etre modifie");
        }
        checkDates(req);
        checkRolesUniques(req.participants());
        checkCreneau(req, id);
        checkParticipants(req.participants());

        rdv.setDebut(req.debut());
        rdv.setFin(req.fin());

        Map<Role, ParticipantRDV> existants = new EnumMap<>(Role.class);
        rdv.getParticipants().forEach(p -> existants.put(p.getRole(), p));
        Set<Role> demandes = EnumSet.noneOf(Role.class);
        for (ParticipantRequest pr : req.participants()) {
            demandes.add(pr.role());
            ParticipantRDV existant = existants.get(pr.role());
            if (existant != null) {
                existant.setCompteId(pr.compteId());
            } else {
                rdv.addParticipant(toParticipant(pr));
            }
        }
        rdv.getParticipants().removeIf(p -> !demandes.contains(p.getRole()));
        RendezVousResponse modifie = RendezVousResponse.from(repository.save(rdv));
        notifier(modifie, "Rendez-vous modifié", "Votre rendez-vous est maintenant prévu le " + DATE.format(modifie.debut()) + ".");
        return modifie;
    }

    public RendezVousResponse changerStatut(UUID id, StatutRDV nouveau) {
        RendezVous rdv = getOrThrow(id);
        if (rdv.getStatut() != StatutRDV.PLANIFIE || nouveau == StatutRDV.PLANIFIE) {
            throw new ConflictException("Transition interdite : " + rdv.getStatut() + " -> " + nouveau);
        }
        rdv.setStatut(nouveau);
        RendezVousResponse change = RendezVousResponse.from(repository.save(rdv));
        notifier(change, nouveau == StatutRDV.ANNULE ? "Rendez-vous annulé" : "Rendez-vous terminé",
                "Rendez-vous du " + DATE.format(change.debut()) + ".");
        return change;
    }

    private void notifier(RendezVousResponse rdv, String titre, String message) {
        rdv.participants().forEach(p -> notifications.envoyer(p.compteId(), "RENDEZ_VOUS", titre, message));
    }

    // ---------- DELETE ----------
    public void supprimer(UUID id) {
        repository.delete(getOrThrow(id));
    }

    // ---------- Controles ----------
    private RendezVous getOrThrow(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Rendez-vous introuvable : " + id));
    }

    /** OpenFeign vers depot-condidature : 404 si la candidature n'existe pas, 503 si le service ne repond pas. */
    private void checkCandidature(String candidatureId) {
        try {
            candidatureClient.trouver(candidatureId);
        } catch (FeignException.NotFound e) {
            throw new NotFoundException("Candidature introuvable : " + candidatureId);
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "depot-condidature indisponible, impossible de verifier la candidature");
        }
    }

    /** OpenFeign vers user-service : chaque participant existe et a bien le role annonce. */
    private void checkParticipants(List<ParticipantRequest> participants) {
        for (ParticipantRequest p : participants) {
            Map<String, Object> compte;
            try {
                compte = compteClient.trouver(p.compteId());
            } catch (FeignException.NotFound e) {
                throw new NotFoundException("Compte participant introuvable : " + p.compteId());
            } catch (RuntimeException e) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                        "user-service indisponible, impossible de verifier les participants");
            }
            if (!p.role().name().equals(compte.get("role"))) {
                throw new BadRequestException("Le compte " + p.compteId() + " n'a pas le role " + p.role());
            }
        }
    }

    /** Evenement RabbitMQ de user-service : les rendez-vous planifies d'un compte supprime sont annules. */
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "rendez-vous.compte-supprime", durable = "true"),
            exchange = @Exchange(name = "jobboard.events", type = ExchangeTypes.TOPIC),
            key = "compte.supprime"))
    public void compteSupprime(String compteId) {
        repository.findPlanifiesDuCompte(compteId).forEach(rdv -> {
            rdv.setStatut(StatutRDV.ANNULE);
            rdv.getParticipants().stream().map(ParticipantRDV::getCompteId).filter(id -> !id.equals(compteId))
                    .forEach(id -> notifications.envoyer(id, "RENDEZ_VOUS", "Rendez-vous annulé",
                            "L'autre participant a supprimé son compte. Rendez-vous du " + DATE.format(rdv.getDebut()) + "."));
        });
    }

    private void checkDates(RendezVousRequest req) {
        if (!req.fin().isAfter(req.debut())) {
            throw new BadRequestException("fin doit etre posterieure a debut");
        }
    }

    private void checkRolesUniques(List<ParticipantRequest> participants) {
        Set<Role> roles = EnumSet.noneOf(Role.class);
        for (ParticipantRequest p : participants) {
            if (!roles.add(p.role())) {
                throw new BadRequestException("Chaque role ne peut apparaitre qu'une fois : " + p.role());
            }
        }
    }

    private void checkCreneau(RendezVousRequest req, UUID excludeId) {
        for (ParticipantRequest p : req.participants()) {
            if (repository.existsOverlap(p.compteId(), req.debut(), req.fin(), excludeId)) {
                throw new ConflictException("Creneau indisponible pour le participant " + p.compteId());
            }
        }
    }

    private ParticipantRDV toParticipant(ParticipantRequest p) {
        ParticipantRDV entity = new ParticipantRDV();
        entity.setCompteId(p.compteId());
        entity.setRole(p.role());
        return entity;
    }
}
