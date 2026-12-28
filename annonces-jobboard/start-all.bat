@echo off
rem Lance Eureka, la gateway puis le service Annonces dans 3 fenetres.
rem Prerequis : JDK 17+, Maven, MySQL demarre. Definir avant : set DB_PASSWORD=...  (et JWT_SECRET si besoin)
timeout /t 25 /nobreak >nul
start "api-gateway" cmd /k "cd /d %~dp0api-gateway && mvn spring-boot:run"
timeout /t 20 /nobreak >nul
start "annonces-service" cmd /k "cd /d %~dp0annonces-service && mvn spring-boot:run"
echo Ouvrez http://localhost:8761 pour verifier l'enregistrement.
