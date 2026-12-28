package org.example.depot_condidature.security;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.ExchangeTypes;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Etat du controle JWT (actif / desactive pour les tests), pilote par le bouton de la page Eureka.
 * Un changement arrive tout de suite par RabbitMQ (exchange fanout jobboard.jwt) ; l'etat est aussi
 * relu regulierement sur Eureka (/jwt/status), donc le bouton marche meme sans RabbitMQ.
 * Si Eureka ne repond pas, le dernier etat connu est conserve.
 */
@Component
public class JwtState {

    private static final Logger log = LoggerFactory.getLogger(JwtState.class);
    private static final int POLL_SECONDS = 5;

    private final AtomicBoolean enabled;
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build();
    private final ScheduledExecutorService poller = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "jwt-state");
        thread.setDaemon(true);
        return thread;
    });

    public JwtState(@Value("${jwt.enabled:true}") boolean enabled,
                    @Value("${jwt.status-url:}") String statusUrl) {
        this.enabled = new AtomicBoolean(enabled);
        if (!statusUrl.isBlank()) {
            poller.scheduleWithFixedDelay(() -> lireEtat(statusUrl), 0, POLL_SECONDS, TimeUnit.SECONDS);
        }
    }

    public boolean isEnabled() {
        return enabled.get();
    }

    @RabbitListener(bindings = @QueueBinding(
            value = @Queue,
            exchange = @Exchange(name = "jobboard.jwt", type = ExchangeTypes.FANOUT)))
    public void onToggle(String value) {
        changer(Boolean.parseBoolean(value.trim()));
    }

    @PreDestroy
    void stop() {
        poller.shutdownNow();
    }

    private void changer(boolean actif) {
        if (enabled.getAndSet(actif) != actif) {
            log.info("Controle JWT {}", actif ? "ACTIVE" : "DESACTIVE");
        }
    }

    private void lireEtat(String statusUrl) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(statusUrl)).timeout(Duration.ofSeconds(2)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                changer(!response.body().contains("false"));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.debug("Etat JWT non lu sur {} : {}", statusUrl, e.getMessage());
        }
    }
}
