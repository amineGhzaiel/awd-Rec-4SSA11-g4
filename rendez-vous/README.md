# Microservice Rendez-vous de recrutement

Spring Boot 3.2.5 / Spring Cloud 2023.0.4 / Java 17 / MySQL 8 / Eureka client.

- Nom Eureka : RENDEZ-VOUS, port 8086
- Base : `rendez_vous_db` (script : `database/rendez_vous_db.sql`)
- Via la Gateway : `http://localhost:8080/api/rendez-vous`

## Lancement
1. MySQL demarre, puis (optionnel) executer `database/rendez_vous_db.sql`
2. Eureka (8761)
3. `mvnw spring-boot:run` dans ce dossier
4. Ajouter les lignes de `gateway-routes.properties` a la Gateway, puis la lancer

## Endpoints
| Methode | URL | Codes |
|---|---|---|
| POST | /api/rendez-vous | 201, 400, 409 |
| GET | /api/rendez-vous?statut=PLANIFIE | 200 |
| GET | /api/rendez-vous/{id} | 200, 404 |
| PUT | /api/rendez-vous/{id} | 200, 400, 404, 409 |
| PATCH | /api/rendez-vous/{id}/statut | 200, 404, 409 |
| DELETE | /api/rendez-vous/{id} | 204, 404 |

## Exemple POST
```json
{
  "candidatureId": "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1",
  "debut": "2027-02-10T09:00:00Z",
  "fin": "2027-02-10T10:00:00Z",
  "participants": [
    {"compteId": "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1", "role": "CANDIDAT"},
    {"compteId": "cccccccc-cccc-cccc-cccc-ccccccccccc1", "role": "RECRUTEUR"}
  ]
}
```
PATCH : `{"statut": "ANNULE"}`
