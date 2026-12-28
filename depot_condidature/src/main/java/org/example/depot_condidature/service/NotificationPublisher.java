package org.example.depot_condidature.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Envoie une notification au centre de notifications (notification-service) par RabbitMQ. */
@Component
public class NotificationPublisher {

    private static final Logger log = LoggerFactory.getLogger(NotificationPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper json;

    public NotificationPublisher(RabbitTemplate rabbitTemplate, ObjectMapper json) {
        this.rabbitTemplate = rabbitTemplate;
        this.json = json;
    }

    /** Une panne de RabbitMQ ne fait jamais echouer l'operation metier. */
    public void envoyer(String destinataireId, String type, String titre, String message) {
        try {
            rabbitTemplate.convertAndSend("jobboard.events", "notification.envoyer", json.writeValueAsString(
                    Map.of("destinataireId", destinataireId, "type", type, "titre", titre, "message", message)));
        } catch (Exception e) {
            log.warn("Notification non envoyee : {}", e.getMessage());
        }
    }
}
