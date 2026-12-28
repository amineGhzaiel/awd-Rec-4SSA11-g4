package tn.esprit.jobboard.gateway.routing;

import java.net.URI;
import java.util.Map;
import org.springframework.cloud.client.discovery.ReactiveDiscoveryClient;
import org.springframework.cloud.gateway.handler.predicate.PredicateDefinition;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Construit les routes de la gateway a partir de ce qui est enregistre dans Eureka.
 *
 * Chaque microservice declare dans ses metadonnees Eureka le ou les chemins qu'il expose :
 * <pre>
 * eureka.instance.metadata-map.gateway-path: /api/annonces/**
 * </pre>
 * (plusieurs chemins possibles, separes par des virgules). La gateway cree alors la route
 * {@code Path=<chemins>  ->  lb://<SERVICE-ID>}. Un nouveau service qui s'enregistre est donc
 * route sans modifier ni redemarrer la gateway, et un service qui disparait d'Eureka perd sa route.
 */
@Component
public class EurekaMetadataRouteDefinitionLocator implements RouteDefinitionLocator {

    public static final String CLE_METADONNEE = "gateway-path";

    private final ReactiveDiscoveryClient discovery;

    public EurekaMetadataRouteDefinitionLocator(ReactiveDiscoveryClient discovery) {
        this.discovery = discovery;
    }

    @Override
    public Flux<RouteDefinition> getRouteDefinitions() {
        return discovery.getServices().flatMap(this::routePour);
    }

    private Mono<RouteDefinition> routePour(String serviceId) {
        return discovery.getInstances(serviceId)
                .filter(instance -> cheminsDe(instance.getMetadata()) != null)
                .next()
                .map(instance -> construire(serviceId, cheminsDe(instance.getMetadata())));
    }

    private static String cheminsDe(Map<String, String> metadata) {
        if (metadata == null) {
            return null;
        }
        String chemins = metadata.get(CLE_METADONNEE);
        return chemins == null || chemins.isBlank() ? null : chemins.trim();
    }

    static RouteDefinition construire(String serviceId, String chemins) {
        RouteDefinition route = new RouteDefinition();
        route.setId("dyn-" + serviceId.toLowerCase());
        route.setUri(URI.create("lb://" + serviceId));
        route.getPredicates().add(new PredicateDefinition("Path=" + chemins));
        return route;
    }
}
