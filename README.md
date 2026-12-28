# Atelier : Rendez-vous de recrutement (Eureka + Gateway + CRUD)

| Projet | Port | Role |
|---|---|---|
| eureka | 8761 | Serveur de decouverte |
| rendez-vous | 8086 | Microservice CRUD (MySQL rendez_vous_db) |
| gateway | 8888 | API Gateway (route /api/rendez-vous/** -> lb://rendez-vous) |

## Ordre de lancement
1. MySQL (puis, optionnel : executer rendez-vous/database/rendez_vous_db.sql)
2. eureka  -> http://localhost:8761
3. rendez-vous -> http://localhost:8086/swagger-ui.html
4. gateway -> http://localhost:8888/api/rendez-vous

## Ouvrir dans IntelliJ
Un projet par fenetre (File > Open > dossier contenant pom.xml, puis "New Window").
JDK 17 ou plus (File > Project Structure > SDK), puis Maven > Reload project.

## Deuxieme instance (UP (2) dans Eureka)
Copier la configuration de RendezVousApplication, VM options : -Dserver.port=8096

## Equipe
Noms des membres : (a completer)
