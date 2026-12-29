# JobBoard – Microservice Favoris

**Responsable :** Sarra Ben Nejma · Équipe JobBoard 4SSA11 · Module AWD 2026-2027

Le candidat crée des **listes** (« À postuler cette semaine », « Stages »…) et y range les annonces qui l'intéressent.

| Élément | Valeur |
|---|---|
| Nom dans Eureka | `FAVORIS` (`spring.application.name=favoris`) |
| Port | `8088` (à changer si un autre service l'utilise déjà) |
| Base | MySQL `favoris_db` (créée automatiquement) |
| Tables | `listes_favoris` (id, candidat_id, nom, date_creation) et `favoris` (id, liste_id **FK**, annonce_id, date_ajout) |
| Relation | 1 liste → N favoris |
| Contraintes | UNIQUE (candidat_id, nom) et UNIQUE (liste_id, annonce_id) |
| Stack | Spring Boot 3.5.6, Spring Cloud 2025.0.0, JDK 17, comme dans les ateliers |

## Contrat d'API REST

Chaque requête porte l'en-tête **`X-User-Id`** : l'identifiant (UUID) du candidat connecté. Toutes les erreurs sont renvoyées au format **Problem Details** (`application/problem+json`), comme dans le Workshop 1.

| Méthode et URI | Codes |
|---|---|
| `POST /api/listes` | 201 créée (+ `Location`) · 400 invalide · 409 nom déjà utilisé |
| `GET /api/listes?page=0&size=10` | 200 mes listes avec leurs favoris, paginée |
| `GET /api/listes/{id}` | 200 · 403 interdit · 404 introuvable *(cible de l'en-tête Location)* |
| `POST /api/listes/{id}/favoris` | 201 ajouté (+ `Location`) · 403 interdit · 404 annonce ou liste introuvable · 409 déjà dans la liste · 503 Annonces indisponible |
| `DELETE /api/favoris/{id}` | 204 supprimé · 403 interdit · 404 introuvable |

Autres codes communs : 401 si `X-User-Id` est absent, 400 si un identifiant n'est pas un UUID.

## Communication

- **Synchrone (OpenFeign)** : avant d'ajouter un favori, Favoris appelle `GET /api/annonces/{id}` sur le service **annonces**, retrouvé par son nom dans Eureka (pas d'URL en dur).
  - Annonces répond 404 → Favoris renvoie 404 « annonce introuvable ».
  - Annonces est arrêté ou absent d'Eureka → Favoris renvoie 503, et le reste du service continue de fonctionner.
- **Asynchrone (RabbitMQ)** : la publication de `FavoriAjoute.v1` vers le Centre de messages est facultative et n'est **pas encore faite**. On l'ajoutera quand le cours abordera RabbitMQ.

### ⚠️ Prérequis côté Annonces

Le microservice Annonces doit exposer la consultation d'une annonce par son id :

```java
@GetMapping("/{id}")   // dans le contrôleur mappé sur /api/annonces
public AnnonceResponse getAnnonce(@PathVariable UUID id) {
    return annonceService.findById(id);   // lève une exception mappée en 404 si absente
}
```

Si les ids d'Annonces ne sont pas des UUID (par exemple `Long`), remplacez `UUID` par `Long` pour `annonceId` dans Favoris : entité `Favori`, DTO, `AnnonceClient`.

## Lancer le service

Ordre de démarrage (atelier Observabilité) : **MySQL (XAMPP/WAMP) → Eureka (8761) → Annonces → Favoris → Gateway**.

1. Ouvrir le dossier `favoris` dans IntelliJ IDEA comme projet Maven, puis faire un *Reload Maven project*.
2. Si votre compte MySQL n'est pas `root` sans mot de passe, adapter `spring.datasource.username` et `spring.datasource.password` dans `src/main/resources/application.properties`.
3. Lancer `FavorisApplication` (ou `mvn spring-boot:run`).
4. Vérifier :
   - Dashboard Eureka : http://localhost:8761 → **FAVORIS** est UP.
   - Swagger : http://localhost:8088/swagger-ui.html
   - Santé : http://localhost:8088/actuator/health (composants `db`, `discoveryComposite`, et `favoris` qui est le HealthIndicator personnalisé)
   - Infos : http://localhost:8088/actuator/info

Deuxième instance (montée en charge) : VM option `-Dserver.port=8098`.

Tests automatiques (base H2, Annonces simulé) : `mvn test`.

## Brancher Favoris sur la Gateway

Les routes sont déjà dans `../gateway/src/main/resources/application.properties` :

- la route `lb://favoris` pour `/api/listes/**` et `/api/favoris/**` ;
- la route de documentation `/favoris/v3/api-docs` ;
- l'entrée « Favoris » du portail Swagger unifié.

## Tester avec Postman

Importer [`../postman/Favoris.postman_collection.json`](../postman/Favoris.postman_collection.json), puis :

1. Dans les variables de la collection, mettre dans `annonceId` l'id d'une annonce qui existe vraiment.
2. Vérifier `gateway` : par défaut `http://localhost:8085`, le port de la Gateway dans l'atelier.
3. Lancer la collection (*Run collection*). Les 11 requêtes couvrent le scénario nominal et les erreurs 400, 403, 404 et 409.

## Sécurité (étape suivante)

Pour l'instant, l'identité du candidat vient de l'en-tête `X-User-Id`, que l'on saisit à la main dans Postman. Quand le JWT sera en place, la **Gateway** vérifiera le token et remplira elle-même `X-User-Id` à partir du JWT. Le code de Favoris ne changera pas. Il faudra seulement que la Gateway supprime un `X-User-Id` envoyé par le client, pour qu'on ne puisse pas se faire passer pour un autre candidat.

## Organisation du code

```
src/main/java/tn/esprit/favoris
├── FavorisApplication.java        @EnableDiscoveryClient, @EnableFeignClients
├── entity/                         ListeFavoris (1) ── (N) Favori
├── repository/                     Spring Data JPA
├── dto/                            requêtes et réponses (records)
├── service/FavorisService.java     règles métier : propriétaire, doublons, appel Annonces
├── service/AnnonceVerifier.java    traduit les réponses Feign en 404 / 503
├── client/AnnonceClient.java       @FeignClient("annonces")
├── controller/FavorisController    endpoints REST + annotations OpenAPI
├── exception/                      Problem Details (RFC 9457)
├── health/FavorisHealthIndicator   HealthIndicator personnalisé
└── config/OpenApiConfig            titre et description Swagger
```
