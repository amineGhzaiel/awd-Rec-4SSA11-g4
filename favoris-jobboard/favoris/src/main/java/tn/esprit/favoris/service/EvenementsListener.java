package tn.esprit.favoris.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.favoris.entity.ListeFavoris;
import tn.esprit.favoris.repository.FavoriRepository;
import tn.esprit.favoris.repository.ListeFavorisRepository;

import java.util.List;

/**
 * Evenements RabbitMQ (exchange topic jobboard.events, corps = identifiant) :
 * - annonce.cloturee / annonce.supprimee (Annonces) : l'annonce est retiree de toutes les listes ;
 * - compte.supprime (user-service) : les listes du candidat sont supprimees.
 */
@Component
public class EvenementsListener {

    private static final Logger log = LoggerFactory.getLogger(EvenementsListener.class);

    private final ListeFavorisRepository listeRepository;
    private final FavoriRepository favoriRepository;

    public EvenementsListener(ListeFavorisRepository listeRepository, FavoriRepository favoriRepository) {
        this.listeRepository = listeRepository;
        this.favoriRepository = favoriRepository;
    }

    @Transactional
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "favoris.annonce-fermee", durable = "true"),
            exchange = @Exchange(name = "jobboard.events", type = ExchangeTypes.TOPIC),
            key = {"annonce.cloturee", "annonce.supprimee"}))
    public void annonceFermee(String annonceId) {
        int retires = favoriRepository.deleteByAnnonceId(Long.valueOf(annonceId.trim()));
        log.info("Annonce {} fermee : {} favori(s) retire(s)", annonceId, retires);
    }

    @Transactional
    @RabbitListener(bindings = @QueueBinding(
            value = @Queue(name = "favoris.compte-supprime", durable = "true"),
            exchange = @Exchange(name = "jobboard.events", type = ExchangeTypes.TOPIC),
            key = "compte.supprime"))
    public void compteSupprime(String compteId) {
        List<ListeFavoris> listes = listeRepository.findByCandidatId(compteId);
        listeRepository.deleteAll(listes);
        log.info("Compte {} supprime : {} liste(s) de favoris supprimee(s)", compteId, listes.size());
    }
}
