// Sert la version compilee (npm run build) et relaie /api vers les gateways. Aucune dependance.
import { createReadStream, existsSync, statSync } from 'node:fs';
import http from 'node:http';
import { extname, join, normalize, sep } from 'node:path';
import { fileURLToPath } from 'node:url';
import { routes } from './gateways.mjs';

const root = join(fileURLToPath(new URL('.', import.meta.url)), 'dist', 'browser');
const port = Number(process.env.PORT || 4205);
const types = { '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css', '.ico': 'image/x-icon', '.svg': 'image/svg+xml' };

http.createServer((req, res) => {
  const path = req.url.split('?')[0];
  const prefix = Object.keys(routes).find(p => path === p || path.startsWith(p + '/'));
  if (prefix) return relay(req, res, routes[prefix]);

  if (path === '/config.json') {
    res.writeHead(200, { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' });
    return res.end(JSON.stringify({ keycloakUrl: process.env.KEYCLOAK_URL || 'http://localhost:8098' }));
  }

  let file;
  try {
    file = normalize(join(root, decodeURIComponent(path)));
  } catch {
    return res.writeHead(400).end();
  }
  // Une route Angular (/comptes, /login...) renvoie index.html
  if (!file.startsWith(root + sep) || !existsSync(file) || !statSync(file).isFile()) file = join(root, 'index.html');
  if (!existsSync(file)) return res.writeHead(500, { 'Content-Type': 'text/plain' }).end('Lancez d\'abord : npm run build');
  res.writeHead(200, { 'Content-Type': types[extname(file)] || 'application/octet-stream' });
  createReadStream(file).pipe(res);
}).listen(port, () => console.log(`Frontend : http://localhost:${port}`));

function relay(req, res, target) {
  const { origin, ...headers } = req.headers;
  const url = new URL(req.url, target);
  const out = http.request(url, { method: req.method, headers: { ...headers, host: url.host } }, r => {
    res.writeHead(r.statusCode, r.headers);
    r.pipe(res);
  });
  out.on('error', () => {
    if (res.headersSent) return res.destroy();
    res.writeHead(503, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ status: 503, message: `La gateway ${target} ne répond pas.` }));
  });
  req.pipe(out);
}
