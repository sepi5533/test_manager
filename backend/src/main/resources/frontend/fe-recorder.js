#!/usr/bin/env node
/*
 * fe-recorder — runtime capture for the frontend analyzer (design 7.1).
 *
 *   node fe-recorder.js --url http://test-host:8080/ctx/ --out capture.jsonl [--menu COM_010301] [--trace trace.zip]
 *
 * Opens a headed browser. The tester opens menus and performs the main actions; closing the browser
 * ends the session. Records NAVIGATE / ACTION / REQUEST lines (JSONL). Values are never written:
 * request bodies and query strings are reduced to parameter keys, headers are dropped, password
 * inputs lose their text (MASK_RULE_VER M1). Upload the file with
 *   POST /api/v1/runs/{runId}/fe/captures (multipart: file, baseUrl, menuId, capturedBy)
 * Requires the playwright package already brought in for test step 4 (no extra download).
 */
const fs = require('fs');
const { chromium } = require('playwright');

function arg(name, def) {
  const i = process.argv.indexOf('--' + name);
  return i > 0 ? process.argv[i + 1] : def;
}
const url = arg('url');
const out = arg('out', 'capture.jsonl');
const trace = arg('trace');
if (!url) {
  console.error('usage: node fe-recorder.js --url <start url> [--out capture.jsonl] [--trace trace.zip]');
  process.exit(2);
}
const sink = fs.createWriteStream(out, { encoding: 'utf8' });
const write = (rec) => sink.write(JSON.stringify(rec) + '\n');

function keysOfQuery(u) {
  try { return [...new URL(u).searchParams.keys()]; } catch (e) { return []; }
}
function keysOfBody(req) {
  const body = req.postData();
  if (!body) return [];
  const ct = (req.headers()['content-type'] || '').toLowerCase();
  try {
    if (ct.includes('json')) return Object.keys(JSON.parse(body) || {});
    if (ct.includes('multipart')) return [...body.matchAll(/name="([^"]+)"/g)].map((m) => m[1]);
    return [...new URLSearchParams(body).keys()];
  } catch (e) { return []; }
}
function strip(u) { return (u || '').replace(/[?#].*$/, ''); }

(async () => {
  const browser = await chromium.launch({ headless: false });
  const context = await browser.newContext();
  if (trace) await context.tracing.start({ screenshots: true, snapshots: true });

  await context.exposeBinding('__feRecord', ({ page }, rec) => {
    write({ kind: 'ACTION', ts: Date.now(), pageUrl: strip(page.url()), action: rec.action, target: rec.target });
  });
  await context.addInitScript(() => {
    const attrs = (el) => {
      if (!el || !el.tagName) return {};
      const type = (el.getAttribute('type') || '').toLowerCase();
      const label = el.labels && el.labels[0] ? el.labels[0].innerText : el.getAttribute('aria-label');
      return {
        tag: el.tagName.toLowerCase(), id: el.id || undefined, name: el.getAttribute('name') || undefined,
        testid: el.getAttribute('data-testid') || undefined, type: type || undefined,
        role: el.getAttribute('role') || undefined, label: label ? label.trim().slice(0, 100) : undefined,
        text: type === 'password' ? undefined : ((el.innerText || el.value || '').trim().slice(0, 100) || undefined),
      };
    };
    const target = (e) => {
      let el = e.target;
      while (el && el !== document.body && !/^(a|button|input|select|textarea|label)$/i.test(el.tagName) && !el.onclick) el = el.parentElement;
      return attrs(el && el !== document.body ? el : e.target);
    };
    const send = (action, e) => { try { window.__feRecord({ action, target: target(e) }); } catch (x) { /* page closing */ } };
    document.addEventListener('click', (e) => send('CLICK', e), true);
    document.addEventListener('change', (e) => {
      const t = (e.target.type || '').toLowerCase();
      send(e.target.tagName === 'SELECT' ? 'SELECT' : (t === 'checkbox' || t === 'radio') ? 'CHECK' : 'FILL', e);
    }, true);
    document.addEventListener('submit', (e) => send('SUBMIT', e), true);
  });

  context.on('page', (page) => {
    page.on('framenavigated', (f) => {
      if (f === page.mainFrame()) write({ kind: 'NAVIGATE', ts: Date.now(), pageUrl: strip(f.url()) });
    });
  });
  context.on('request', (req) => {
    req._feTs = Date.now();
  });
  context.on('requestfinished', async (req) => {
    const type = req.resourceType();
    if (['image', 'stylesheet', 'font', 'media'].includes(type)) return;
    let status = null;
    try { const r = await req.response(); status = r ? r.status() : null; } catch (e) { /* ignore */ }
    const frame = req.frame();
    write({
      kind: 'REQUEST', ts: req._feTs || Date.now(), pageUrl: strip(frame ? frame.url() : ''), method: req.method(),
      url: strip(req.url()), paramKeys: [...new Set([...keysOfQuery(req.url()), ...keysOfBody(req)])], status, resourceType: type,
    });
  });

  const page = await context.newPage();
  await page.goto(url);
  console.log('Recording. Close the browser window to finish.');
  // finish when the last page closes (trace still writable) or the browser goes away
  await new Promise((resolve) => {
    browser.on('disconnected', resolve);
    const check = () => { if (context.pages().length === 0) resolve(); };
    context.on('page', (p) => p.on('close', check));
    page.on('close', check);
  });
  if (trace) { try { await context.tracing.stop({ path: trace }); } catch (e) { /* browser already closed */ } }
  try { await browser.close(); } catch (e) { /* closed */ }
  sink.end();
  console.log('Saved ' + out);
})().catch((e) => { console.error(e); process.exit(1); });
