// Proxy de "npm start" : le navigateur ne parle qu'au frontend, donc aucun probleme de CORS.
import { routes } from './gateways.mjs';

export default Object.fromEntries(Object.entries(routes).map(([path, target]) => [path, {
  target,
  changeOrigin: true,
  configure: proxy => proxy.on('proxyReq', req => req.removeHeader('origin')),
}]));
