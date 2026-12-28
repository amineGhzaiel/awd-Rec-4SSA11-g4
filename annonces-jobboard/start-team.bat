@echo off
rem ==========================================================================
rem  start-team.bat — demarre UNIQUEMENT annonces-service contre
rem  l'infrastructure partagee de l'equipe (Eureka + Gateway sur 10.139.33.100).
rem  Ne PAS lancer start-all.bat pour le travail en equipe : il demarre un
rem  second Eureka + une seconde gateway en local, ce qui cree la confusion.
rem
rem  Prerequis : MySQL demarre, ZeroTier OK, set DB_PASSWORD=... si necessaire.
rem ==========================================================================

rem IP ZeroTier de ce PC — verifier avec : zerotier-cli listnetworks
set ZT_IP=10.139.33.248

rem Eureka partage (PC hote)
set EUREKA_URL=http://10.139.33.100:8761/eureka/

echo Verifiez d'abord : Test-NetConnection 10.139.33.100 -Port 8761
start "annonces-service" cmd /k "cd /d %~dp0annonces-service && mvn spring-boot:run"
echo.
echo Service demarre. Verifiez http://10.139.33.100:8761 (ANNONCES-SERVICE doit etre UP)
