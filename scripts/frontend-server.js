#!/usr/bin/env node
/**
 * Static file server for frontend/ (stands in for VS Code Live Server; no npm packages).
 * Usage: node scripts/frontend-server.js [--port 5510] [--host 127.0.0.1] [--root frontend]
 * The pages call the API on :8080 (js/api.js uses :8080 whenever the page is not on :8080; CORS allows it).
 */
'use strict';
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');

const arg = (name, def) => {
  const i = process.argv.indexOf('--' + name);
  return i > 0 && process.argv[i + 1] ? process.argv[i + 1] : def;
};
const port = Number(arg('port', process.env.FRONTEND_PORT || 5510));
const host = arg('host', process.env.FRONTEND_HOST || '127.0.0.1');
const root = path.resolve(arg('root', path.join(__dirname, '..', 'frontend')));

const TYPES = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript; charset=utf-8', '.mjs': 'text/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8', '.json': 'application/json; charset=utf-8', '.svg': 'image/svg+xml',
  '.png': 'image/png', '.jpg': 'image/jpeg', '.jpeg': 'image/jpeg', '.gif': 'image/gif', '.ico': 'image/x-icon',
  '.woff': 'font/woff', '.woff2': 'font/woff2', '.map': 'application/json', '.txt': 'text/plain; charset=utf-8',
};

function send(res, status, body, type) {
  res.writeHead(status, { 'Content-Type': type || 'text/plain; charset=utf-8', 'Cache-Control': 'no-cache', 'X-Content-Type-Options': 'nosniff' });
  res.end(body);
}

const server = http.createServer((req, res) => {
  if (req.method !== 'GET' && req.method !== 'HEAD') return send(res, 405, 'Method Not Allowed');
  let rel;
  try {
    rel = decodeURIComponent(new URL(req.url, 'http://x').pathname);
  } catch (e) {
    return send(res, 400, 'Bad Request');
  }
  let file = path.resolve(root, '.' + rel);
  if (file !== root && !file.startsWith(root + path.sep)) return send(res, 403, 'Forbidden');
  fs.stat(file, (err, st) => {
    if (!err && st.isDirectory()) {
      if (!rel.endsWith('/')) {
        res.writeHead(301, { Location: rel + '/' });
        return res.end();
      }
      file = path.join(file, 'index.html');
    }
    fs.readFile(file, (e2, data) => {
      if (e2) return send(res, 404, 'Not Found: ' + rel);
      const type = TYPES[path.extname(file).toLowerCase()] || 'application/octet-stream';
      if (req.method === 'HEAD') return send(res, 200, '', type);
      send(res, 200, data, type);
    });
  });
});

server.on('error', (e) => {
  console.error('frontend server error: ' + e.message);
  process.exit(1);
});
server.listen(port, host, () => {
  console.log('frontend: http://' + (host === '0.0.0.0' ? 'localhost' : host) + ':' + port + '/  (root ' + root + ')');
});
