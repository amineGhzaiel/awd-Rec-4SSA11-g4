# JobBoard — microservice Annonces + Eureka + API Gateway dynamique

```
 Client / Angular ──► api-gateway :8080 ──► (lb://) ANNONCES-SERVICE :8083 ──► MySQL annonces_db
                          │  ▲                    │
                          │  └── routes lues ─────┤ s'enregistre + métadonnée gateway-path
                          ▼                       ▼
                     eureka-server :8761 ◄────────┘          RabbitMQ (annonce.publiee)
```

| Dossier | Rôle | Port |
|---|---|---|
| `eureka-server` | Registre des services (à remplacer par celui de l'équipe si elle en a un) | 8761 |
| `api-gateway` | Point d'entrée unique, **routes construites dynamiquement depuis Eureka**, vérifie le JWT, CORS Angular | 8080 |
| `annonces-service` | Ton microservice | 8083 |

## Comment la gateway est « dynamique »

Aucune route n'est écrite dans la gateway. Chaque microservice annonce son chemin dans Eureka :

```yaml
eureka.instance.metadata-map.gateway-path: /api/annonces/**     # plusieurs chemins : séparés par des virgules
```

`EurekaMetadataRouteDefinitionLocator` lit le registre et crée `Path=/api/annonces/** → lb://ANNONCES-SERVICE`.
- un nouveau service (Dépôts, Dossiers…) qui ajoute cette ligne est routé **sans toucher à la gateway** ;
- un service arrêté disparaît d'Eureka puis de la gateway (≈ 30 s) ;
- plusieurs instances du même service : le LoadBalancer en choisit une à chaque requête.

Pour les autres membres de l'équipe, la seule ligne à ajouter dans leur `application.yml` :
`Identité → /api/auth/**`, `Dossiers → /api/dossiers/**`, `Dépôts → /api/candidatures/**`,
`Rendez-vous → /api/rendez-vous/**`, `Centre de messages → /api/messages/**`.

## Démarrage (Windows) — 3 terminaux, dans cet ordre

```powershell
cd eureka-server    ; mvn spring-boot:run     # 1. http://localhost:8761
cd api-gateway      ; mvn spring-boot:run     # 2. gateway
cd annonces-service ; mvn spring-boot:run     # 3. service (MySQL doit tourner)
```
ou double-clic sur `start-all.bat` (ouvre les 3 fenêtres). RabbitMQ est facultatif pour tester l'API.
Variables communes : `JWT_SECRET` (le même partout), `DB_PASSWORD`, `EUREKA_URL`.

## Vérifier

1. http://localhost:8761 : `API-GATEWAY` et `ANNONCES-SERVICE` en **UP**.
2. http://localhost:8080/actuator/gateway/routes : une route `dyn-annonces-service` (apparaît ~5-30 s après le démarrage du service).
3. Appeler **via la gateway** :
   ```powershell
   $T = python annonces-service/scripts/generate_jwt.py rec-1 RECRUTEUR
   curl.exe "http://localhost:8080/api/annonces?ville=Tunis"                       # public, sans token
   curl.exe -X POST http://localhost:8080/api/annonces -H "Authorization: Bearer $T" -H "Content-Type: application/json" -d "{\"titre\":\"Dev Java\",\"description\":\"Spring\",\"ville\":\"Tunis\",\"typeContrat\":\"CDI\"}"
   curl.exe -X POST http://localhost:8080/api/annonces -d "{}" -H "Content-Type: application/json"   # sans token : 401 (gateway)
   ```
4. Démonstration « dynamique » : arrêter `annonces-service` → après ~30 s la route disparaît ; le relancer → elle revient.

## Sécurité à la gateway

Publiques : `/api/auth/**`, `GET /api/annonces`, `GET /api/annonces/{id}`, `/actuator/health`. Tout le reste exige un JWT valide
(HS256, même secret qu'Identité). Le header `Authorization` est transmis aux services, qui revérifient rôle et propriété.
`/actuator/gateway/routes` est ouvert pour le développement : à retirer en production.
