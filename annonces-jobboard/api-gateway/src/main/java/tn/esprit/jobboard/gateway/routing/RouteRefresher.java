package tn.esprit.jobboard.gateway.routing;

import org.springframework.cloud.gateway.event.RefreshRoutesEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Filet de securite : demande periodiquement a la gateway de recalculer ses routes depuis Eureka,
 * en plus du rafraichissement automatique declenche par les changements du registre.
 */
@Component
public class RouteRefresher {

    private final ApplicationEventPublisher publisher;

    public RouteRefresher(ApplicationEventPublisher publisher) {
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${jobboard.routing.refresh-delay-ms:30000}")
    public void rafraichir() {
        publisher.publishEvent(new RefreshRoutesEvent(this));
    }
}
