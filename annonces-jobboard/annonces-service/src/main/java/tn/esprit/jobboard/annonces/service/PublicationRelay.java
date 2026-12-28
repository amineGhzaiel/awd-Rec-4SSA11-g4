package tn.esprit.jobboard.annonces.service;

import java.util.concurrent.TimeUnit;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PublicationRelay {
    private final PublicationRepository publications;
    private final RabbitTemplate rabbit;

    public PublicationRelay(PublicationRepository publications, RabbitTemplate rabbit) {
        this.publications = publications;
        this.rabbit = rabbit;
    }

    // The row stays in MySQL until the mandatory publish has been routed and confirmed.
    @Scheduled(fixedDelayString = "${annonces.publication.delay-ms:250}")
    @Transactional(rollbackFor = Exception.class)
    public void transmettre() throws Exception {
        var pending = publications.findFirstByOrderByIdAsc();
        if (pending.isEmpty()) return;
        var publication = pending.get();
        var receipt = new CorrelationData();
        rabbit.convertAndSend("jobboard.events", "annonce.publiee", publication.corps(), receipt);
        var confirm = receipt.getFuture().get(5, TimeUnit.SECONDS);
        if (!confirm.isAck() || receipt.getReturned() != null) {
            throw new IllegalStateException("Publication non confirmee ou sans destination");
        }
        publications.delete(publication);
    }
}
