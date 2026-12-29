package tn.esprit.favoris.health;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.esprit.favoris.repository.FavoriRepository;
import tn.esprit.favoris.repository.ListeFavorisRepository;

/**
 * HealthIndicator personnalisé (atelier Observabilité) : visible dans /actuator/health
 * sous le nom « favoris ».
 * - DOWN si la base favoris_db ne répond pas (Eureka retire alors l'instance).
 * - Indique aussi si Annonces est visible dans Eureka, sans faire tomber Favoris :
 *   la consultation et la suppression des favoris marchent même sans Annonces.
 */
@Component("favoris")
public class FavorisHealthIndicator implements HealthIndicator {

    private final ListeFavorisRepository listeRepository;
    private final FavoriRepository favoriRepository;
    private final DiscoveryClient discoveryClient;
    private final String annoncesServiceName;

    public FavorisHealthIndicator(ListeFavorisRepository listeRepository,
                                  FavoriRepository favoriRepository,
                                  DiscoveryClient discoveryClient,
                                  @Value("${favoris.annonces.service-name:annonces}") String annoncesServiceName) {
        this.listeRepository = listeRepository;
        this.favoriRepository = favoriRepository;
        this.discoveryClient = discoveryClient;
        this.annoncesServiceName = annoncesServiceName;
    }

    @Override
    public Health health() {
        try {
            int instancesAnnonces = discoveryClient.getInstances(annoncesServiceName).size();
            return Health.up()
                    .withDetail("listes", listeRepository.count())
                    .withDetail("favoris", favoriRepository.count())
                    .withDetail("instancesAnnonces", instancesAnnonces)
                    .withDetail("ajoutPossible", instancesAnnonces > 0)
                    .build();
        } catch (Exception e) {
            return Health.down(e).build();
        }
    }
}
