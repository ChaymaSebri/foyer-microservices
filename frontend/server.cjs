const http = require('node:http');
const { readFileSync } = require('node:fs');
const { join } = require('node:path');

const gateway = new URL(process.env.GATEWAY_URL || 'http://localhost:8080');
const port = Number(process.env.FRONTEND_PORT || 3000);
const assets = new Map([
  ['/', ['index.html', 'text/html']],
  ['/style.css', ['style.css', 'text/css']],
  ['/app.js', ['app.js', 'text/javascript']]
].map(([route, [file, type]]) => [
  route, { body: readFileSync(join(__dirname, 'public', file)), type }
]));
const routes = new Set([
  'POST /api/blocs/add',
  'POST /api/chambres/add',
  'GET /api/chambres/get',
  'GET /api/chambres/status',
  'PUT /api/blocs/affecter-chambre-bloc'
]);

http.createServer(async (req, res) => {
  res.setHeader('Cache-Control', 'no-store');
  res.setHeader('X-Content-Type-Options', 'nosniff');

  try {
    const { pathname, search } = new URL(req.url, 'http://localhost');
    const asset = assets.get(pathname);
    if (req.method === 'GET' && asset) {
      res.setHeader('Content-Type', asset.type + '; charset=utf-8');
      return res.end(asset.body);
    }
    if (!routes.has(req.method + ' ' + pathname)) {
      return res.writeHead(404).end();
    }
    if (req.headers.origin && new URL(req.headers.origin).host !== req.headers.host) {
      return res.writeHead(403).end();
    }

    const chunks = [];
    let bytes = 0;
    for await (const chunk of req) {
      bytes += chunk.length;
      if (bytes <= 16384) chunks.push(chunk);
    }
    if (bytes > 16384) return res.writeHead(413).end();

    const headers = { Accept: 'application/json' };
    if (req.headers.authorization) headers.Authorization = req.headers.authorization;
    if (bytes) headers['Content-Type'] = 'application/json';
    const upstream = await fetch(new URL(pathname + search, gateway), {
      method: req.method,
      headers,
      body: bytes ? Buffer.concat(chunks) : undefined,
      redirect: 'error',
      signal: AbortSignal.timeout(25000)
    });
    const body = Buffer.from(await upstream.arrayBuffer());
    res.setHeader('Content-Type', 'application/json; charset=utf-8');
    return res.writeHead(upstream.status).end(body);
  } catch (error) {
    const timeout = error.name === 'TimeoutError';
    return res.writeHead(timeout ? 504 : 502).end();
  }
}).listen(port, '127.0.0.1', () => {
  console.log('Foyer : http://127.0.0.1:' + port);
});
