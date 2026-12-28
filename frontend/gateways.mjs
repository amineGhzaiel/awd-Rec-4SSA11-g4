// Chaque appel /api part vers la gateway du projet qui possede la ressource.
// Autre PC : GATEWAY_USER=http://10.139.33.x:8094 (idem ANNONCES, DOSSIER, FAVORIS, DEPOT, RENDEZVOUS, COMMUNE).
const docker = process.env.GATEWAY_IN_DOCKER === 'true';
const gateway = (nom, conteneur, port) =>
  process.env[`GATEWAY_${nom}`] || `http://${docker ? conteneur : '127.0.0.1'}:${port}`;

const user = gateway('USER', 'user-gateway', 8094);
const annonces = gateway('ANNONCES', 'annonces-gateway', 8090);
const dossier = gateway('DOSSIER', 'dossier-gateway', 8092);
const favoris = gateway('FAVORIS', 'favoris-gateway', 8085);
const depot = gateway('DEPOT', 'depot-gateway', 8091);
const rendezvous = gateway('RENDEZVOUS', 'rendezvous-gateway', 8096);
const commune = gateway('COMMUNE', 'api-gateway', 8080);

export const routes = {
  '/api/auth': user,
  '/api/comptes': user,
  '/api/annonces': annonces,
  '/api/dossiers-candidats': dossier,
  '/api/versions-cv': dossier,
  '/api/listes': favoris,
  '/api/favoris': favoris,
  '/api/candidatures': depot,
  '/api/rendez-vous': rendezvous,
  '/api/notifications': commune,
};
