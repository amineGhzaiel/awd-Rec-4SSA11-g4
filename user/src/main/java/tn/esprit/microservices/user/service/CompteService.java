package tn.esprit.microservices.user.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.microservices.user.domain.Compte;
import tn.esprit.microservices.user.repository.CompteRepository;
import tn.esprit.microservices.user.security.KeycloakClient;

import java.util.List;

@Service
public class CompteService {

    /** Exchange topic commun : compte.cree.CANDIDAT / compte.cree.RECRUTEUR / compte.supprime (corps = id du compte). */
    static final String EVENTS_EXCHANGE = "jobboard.events";

    private static final Logger log = LoggerFactory.getLogger(CompteService.class);

    private final CompteRepository repository;
    private final RabbitTemplate rabbitTemplate;
    private final KeycloakClient keycloak;

    public CompteService(CompteRepository repository, RabbitTemplate rabbitTemplate, KeycloakClient keycloak) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
        this.keycloak = keycloak;
    }

    public List<Compte> findAll() {
        return repository.findAll();
    }

    public Compte findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable"));
    }

    public Compte findByEmail(String email) {
        return repository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable"));
    }

    /** L'utilisateur est cree dans Keycloak ; son identifiant devient celui du compte. */
    public Compte create(Compte compte) {
        if (compte.getMotDePasse() == null || compte.getMotDePasse().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "motDePasse est obligatoire");
        }
        repository.findByEmail(compte.getEmail()).ifPresent(existing -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email deja utilise: " + compte.getEmail());
        });
        compte.setId(keycloak.creer(compte));
        Compte cree;
        try {
            cree = repository.insert(compte);
        } catch (RuntimeException e) {
            keycloak.supprimer(compte.getId());
            throw e;
        }
        publier("compte.cree." + cree.getRole().name(), cree.getId());
        return cree;
    }

    public Compte update(String id, Compte updated) {
        Compte existing = findById(id);
        repository.findByEmail(updated.getEmail())
                .filter(autre -> !autre.getId().equals(id))
                .ifPresent(autre -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email deja utilise: " + updated.getEmail());
                });
        keycloak.modifier(id, updated);
        existing.setNom(updated.getNom());
        existing.setPrenom(updated.getPrenom());
        existing.setEmail(updated.getEmail());
        existing.setRole(updated.getRole());
        return repository.save(existing);
    }

    public void delete(String id) {
        Compte compte = findById(id);
        keycloak.supprimer(id);
        repository.delete(compte);
        publier("compte.supprime", id);
    }

    private void publier(String routingKey, String compteId) {
        try {
            rabbitTemplate.convertAndSend(EVENTS_EXCHANGE, routingKey, compteId);
        } catch (Exception e) {
            log.warn("Evenement {} non publie (RabbitMQ indisponible) : {}", routingKey, e.getMessage());
        }
    }
}
