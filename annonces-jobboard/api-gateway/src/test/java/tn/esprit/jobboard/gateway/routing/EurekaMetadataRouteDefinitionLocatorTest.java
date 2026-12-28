package tn.esprit.jobboard.gateway.routing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.ReactiveDiscoveryClient;
import org.springframework.cloud.gateway.route.RouteDefinition;
import reactor.core.publisher.Flux;

class EurekaMetadataRouteDefinitionLocatorTest {

    private static DefaultServiceInstance instance(String id, String service, Map<String, String> meta) {
        return new DefaultServiceInstance(id, service, "localhost", 8080, false, meta);
    }

    @Test
    void creeUneRouteParServiceQuiDeclareGatewayPath() {
        ReactiveDiscoveryClient dc = mock(ReactiveDiscoveryClient.class);
        when(dc.getServices()).thenReturn(Flux.just("ANNONCES-SERVICE", "SANS-METADONNEE"));
        when(dc.getInstances("ANNONCES-SERVICE")).thenReturn(Flux.just(
                instance("a1", "ANNONCES-SERVICE", Map.of("gateway-path", "/api/annonces/**"))));
        when(dc.getInstances("SANS-METADONNEE")).thenReturn(Flux.just(
                instance("s1", "SANS-METADONNEE", Map.of())));

        List<RouteDefinition> routes =
                new EurekaMetadataRouteDefinitionLocator(dc).getRouteDefinitions().collectList().block();

        assertThat(routes).hasSize(1);
        RouteDefinition route = routes.get(0);
        assertThat(route.getId()).isEqualTo("dyn-annonces-service");
        assertThat(route.getUri().toString()).isEqualTo("lb://ANNONCES-SERVICE");
        assertThat(route.getPredicates()).hasSize(1);
        assertThat(route.getPredicates().get(0).getName()).isEqualTo("Path");
        assertThat(route.getPredicates().get(0).getArgs().values()).containsExactly("/api/annonces/**");
    }

    @Test
    void accepteSeulementLesInstancesQuiPortentLaMetadonnee() {
        ReactiveDiscoveryClient dc = mock(ReactiveDiscoveryClient.class);
        when(dc.getServices()).thenReturn(Flux.just("DEPOTS-SERVICE"));
        when(dc.getInstances("DEPOTS-SERVICE")).thenReturn(Flux.just(
                instance("d1", "DEPOTS-SERVICE", Map.of()),
                instance("d2", "DEPOTS-SERVICE", Map.of("gateway-path", "/api/candidatures/**"))));

        List<RouteDefinition> routes =
                new EurekaMetadataRouteDefinitionLocator(dc).getRouteDefinitions().collectList().block();

        assertThat(routes).hasSize(1);
        assertThat(routes.get(0).getPredicates().get(0).getArgs().values())
                .containsExactly("/api/candidatures/**");
    }

    @Test
    void plusieursCheminsSontSepares() {
        RouteDefinition route = EurekaMetadataRouteDefinitionLocator
                .construire("IDENTITE-SERVICE", "/api/auth/**,/api/comptes/**");
        assertThat(route.getPredicates().get(0).getArgs().values())
                .containsExactly("/api/auth/**", "/api/comptes/**");
    }

    @Test
    void aucuneRouteSiEurekaEstVide() {
        ReactiveDiscoveryClient dc = mock(ReactiveDiscoveryClient.class);
        when(dc.getServices()).thenReturn(Flux.empty());
        assertThat(new EurekaMetadataRouteDefinitionLocator(dc).getRouteDefinitions().collectList().block())
                .isEmpty();
    }
}
