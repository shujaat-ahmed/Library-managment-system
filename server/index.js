import http from 'node:http';
import { readFile, stat } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { routeApi } from './api/routes.js';
import { AppError } from './domain/errors.js';
import { initializeStore } from './services/seed.js';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const publicDir = path.join(root, 'public');
const mime = { '.html': 'text/html; charset=utf-8', '.css': 'text/css; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.json': 'application/json; charset=utf-8', '.svg': 'image/svg+xml', '.png': 'image/png', '.ico': 'image/x-icon' };

async function bodyJson(request) {
  let content = '';
  for await (const chunk of request) {
    content += chunk;
    if (content.length > 1024 * 1024) throw new AppError('Request body is too large.', 413);
  }
  if (!content) return {};
  try { return JSON.parse(content); } catch { throw new AppError('Request body must be valid JSON.'); }
}

async function serveStatic(url, response) {
  let pathname = decodeURIComponent(url.pathname);
  if (pathname === '/') pathname = '/index.html';
  const target = path.resolve(publicDir, `.${pathname}`);
  if (!target.startsWith(`${publicDir}${path.sep}`) && target !== publicDir) throw new AppError('Not found.', 404);
  let info;
  try { info = await stat(target); } catch { throw new AppError('Page not found.', 404); }
  if (!info.isFile()) throw new AppError('Page not found.', 404);
  response.writeHead(200, { 'Content-Type': mime[path.extname(target)] || 'application/octet-stream', 'X-Content-Type-Options': 'nosniff', 'Cache-Control': 'no-cache' });
  response.end(await readFile(target));
}

const server = http.createServer(async (request, response) => {
  response.setHeader('X-Content-Type-Options', 'nosniff');
  response.setHeader('Referrer-Policy', 'same-origin');
  try {
    const url = new URL(request.url, `http://${request.headers.host || 'localhost'}`);
    if (url.pathname.startsWith('/api/')) {
      const body = ['POST', 'PUT', 'PATCH'].includes(request.method) ? await bodyJson(request) : {};
      const result = await routeApi(request, response, url, body);
      if (!response.headersSent) response.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
      response.end(JSON.stringify(result));
      return;
    }
    if (!['GET', 'HEAD'].includes(request.method)) throw new AppError('Method not allowed.', 405);
    await serveStatic(url, response);
  } catch (error) {
    const status = error instanceof AppError ? error.status : 500;
    if (status === 500) console.error(error);
    if (!response.headersSent) response.writeHead(status, { 'Content-Type': 'application/json; charset=utf-8', 'Cache-Control': 'no-store' });
    response.end(JSON.stringify({ error: status === 500 ? 'Server error. Check server logs.' : error.message }));
  }
});

await initializeStore();
const port = Number(process.env.PORT || 3000);
server.listen(port, () => console.log(`Athenaeum Library running at http://localhost:${port}`));
for (const signal of ['SIGINT', 'SIGTERM']) process.on(signal, () => server.close(() => process.exit(0)));
