# JobBoard – Microservices (AWD 2026-2027, 4SSA11)

Le dossier regroupe tout ce qu'il faut pour lancer et tester le microservice **Favoris**.

```
jobboard/
├── pom.xml            POM racine : ouvre les 3 projets ensemble dans IntelliJ
├── eureka-server/     Serveur de découverte        → port 8761
├── gateway/           API Gateway (routes lb://)    → port 8085
├── favoris/           Microservice Favoris (Sarra)  → port 8088, base MySQL favoris_db
└── postman/           Collection Postman (11 requêtes via la Gateway)
```

## Ouvrir dans IntelliJ IDEA
*File → Open* → choisir le **fichier `pom.xml` à la racine** de `jobboard` → *Open as Project*.
Les trois modules apparaissent dans la vue Maven. Faire *Reload All Maven Projects* si besoin.

## Lancer (dans cet ordre)
1. **MySQL** dans XAMPP (port **3307**)
2. `eureka-server` → `EurekaApplication` → http://localhost:8761
3. `favoris` → `FavorisApplication` → http://localhost:8088/swagger-ui.html
4. `gateway` → `GatewayApplication`

## Vérifier
| Quoi | Adresse | Résultat attendu |
|---|---|---|
| Dashboard Eureka | http://localhost:8761 | FAVORIS et GATEWAY sont UP |
| Santé de Favoris | http://localhost:8088/actuator/health | `"status": "UP"` |
| Favoris via la Gateway | `GET http://localhost:8085/api/listes` + en-tête `X-User-Id: 11111111-1111-1111-1111-111111111111` | 200 |
| Swagger unifié | http://localhost:8085/swagger-ui.html | sélecteur Favoris / Annonces |

Ajouter un favori nécessite que le microservice **Annonces** soit lancé et expose `GET /api/annonces/{id}`. Sinon, la réponse est 503, et c'est normal.

## Postman
Importer `postman/Favoris.postman_collection.json`. Dans les variables de la collection, mettre dans `annonceId` l'id d'une vraie annonce, puis *Run collection*.

Détails du microservice : voir `favoris/README.md`.
