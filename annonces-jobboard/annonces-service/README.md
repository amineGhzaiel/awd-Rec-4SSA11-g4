# Microservice Annonces — JobBoard

Publie, filtre et clôture les annonces d'emploi. Base dédiée MySQL `annonces_db`
(tables `annonces`, `criteres_poste`, `outbox_events`). Port : **8083**.
Nom Eureka : **ANNONCES-SERVICE** (`spring.application.name=annonces-service`).

## Contrat d'API

| Méthode | URL | Accès | Réponses |
|---|---|---|---|
| POST | `/api/annonces` | RECRUTEUR | 201 brouillon / 400 invalide / 403 interdit |
| GET | `/api/annonces?ville=&contrat=&page=&size=` | public | 200 liste publique filtrée et paginée |
| PATCH | `/api/annonces/{id}/statut` | RECRUTEUR propriétaire | 200 modifiée / 403 interdit / 409 transition |
| GET | `/api/annonces/{id}` | public si PUBLIEE, sinon propriétaire | 200 / 404 (utilisé par Dépôts via Feign) |
| GET | `/api/annonces/mes-annonces` | RECRUTEUR | 200 (brouillons inclus) |

Cycle de vie : `BROUILLON → PUBLIEE → CLOTUREE`. Toute autre transition = 409.
Le champ `ouverte` de la réponse vaut `true` uniquement si l'annonce est `PUBLIEE`.

## Lancer en local

```bash
# 1. MySQL + RabbitMQ
docker compose up -d

# 2. Serveur Eureka (ou utiliser celui de l'équipe, dossier Backend/)
cd ../eureka-server && mvn spring-boot:run        # http://localhost:8761

# 3. Le service
cd ../annonces-service && mvn spring-boot:run
```

Variables utiles : `DB_URL`, `DB_USER`, `DB_PASSWORD`, `RABBIT_HOST`, `EUREKA_URL`,
`JWT_SECRET` (**doit être identique à celui d'Identité**), `JWT_ROLE_CLAIM` (défaut `role`).

## Ajout à Eureka

Trois éléments suffisent (déjà en place) :
1. dépendance `spring-cloud-starter-netflix-eureka-client` dans le `pom.xml` ;
2. `spring.application.name: annonces-service` ;
3. `eureka.client.service-url.defaultZone: http://localhost:8761/eureka/`.

Vérification : ouvrir http://localhost:8761, la ligne **ANNONCES-SERVICE** doit être `UP`.

## Intégration avec les autres services

**Gateway dynamique** : le service déclare son chemin dans ses métadonnées Eureka
(`eureka.instance.metadata-map.gateway-path: /api/annonces/**`, déjà dans `application.yml`).
La gateway du dossier `../api-gateway` crée toute seule la route `/api/annonces/** → lb://ANNONCES-SERVICE`.
Passez par la gateway : `http://localhost:8080/api/annonces`.
Si l'équipe a sa propre gateway, copiez la classe `EurekaMetadataRouteDefinitionLocator`.

**Dépôts** appelle Annonces (OpenFeign) :
```java
@FeignClient(name = "annonces-service")
public interface AnnoncesClient {
    @GetMapping("/api/annonces/{id}")
    AnnonceDto detail(@PathVariable Long id);   // lire "ouverte" ; 404 = annonce absente ou non publiée
}
```

**Annonces** appelle user-service (le recruteur existe et a le rôle RECRUTEUR) et depot-condidature
(`GET /api/annonces/{id}/candidatures/nombre`) par OpenFeign.

## Événements RabbitMQ

Exchange topic durable `jobboard.events`, messages persistants, envoyés après validation de la transaction :

| Clé | Quand | Corps | Consommateur |
|---|---|---|---|
| `annonce.publiee` | passage à PUBLIEE | JSON `annonceId, titre, ville, recruteurId` | dossier-candidat, qui notifie les candidats |
| `annonce.cloturee` | passage à CLOTUREE | id de l'annonce | favoris-service |
| `annonce.supprimee` | suppression d'un brouillon | id de l'annonce | favoris-service |

Limite connue : pas d'outbox. Si RabbitMQ est arrêté au moment de l'envoi, l'événement est perdu (un avertissement est journalisé).

## Tester à la main

```bash
TOKEN=$(python3 scripts/generate_jwt.py rec-1 RECRUTEUR)

curl -X POST localhost:8083/api/annonces -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -d '{"titre":"Dev Java","description":"Spring Boot","ville":"Tunis","typeContrat":"CDI",
       "criteres":[{"libelle":"Java","valeur":"3 ans","obligatoire":true}]}'

curl -X PATCH localhost:8083/api/annonces/1/statut -H "Authorization: Bearer $TOKEN" \
  -H 'Content-Type: application/json' -d '{"statut":"PUBLIEE"}'

curl "localhost:8083/api/annonces?ville=Tunis&contrat=CDI"
```

`mvn test` lance 11 tests (H2, sans MySQL/RabbitMQ/Eureka) : contrat d'API, filtres, transitions, droits, outbox.

## Hypothèses à confirmer avec Identité

- JWT signé **HS256** avec un secret partagé ; si Identité utilise RSA, remplacer le bean `jwtDecoder`
  (`NimbusJwtDecoder.withPublicKey(...)` ou `jwk-set-uri`).
- `sub` = identifiant de l'utilisateur ; le rôle est dans le claim `role` (`RECRUTEUR`, `CANDIDAT`, `ADMIN`,
  avec ou sans préfixe `ROLE_`).
