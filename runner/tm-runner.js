#!/usr/bin/env node
/*
 * Test Manager UI runner (step5 design 12, Phase 4).
 *
 * One fixed runner for every TC: the backend starts `node tm-runner.js`, writes one JSON command per line on
 * stdin and reads one JSON answer per line on stdout ({"id":..,"ok":true|false,...}). The runner never decides
 * PASS / FAIL: it only drives Chromium and reports what it observed (HTTP status, URL, dialogs, visible
 * messages, screenshots). No network callback is used, so a closed network needs no firewall change.
 *
 * Commands
 *   init    {baseUrl, cookies:{name:value}, evidenceDir, headless, timeoutMs, allowedHosts:[], viewport:{width,height}}
 *   goto    {seq, url, method?:'POST', form?:{name:value}}  POST = hidden form submitted from the current page (no query string)
 *   fill    {seq, fields:[{key, value, locators:[], label, inputType}]}
 *   click   {seq, text, locators:[], waitFor:{method, url}, timeoutMs}
 *   observe {seq}
 *   close   {}
 * `node tm-runner.js --selftest` launches Chromium, renders a page, takes a screenshot and prints one JSON line.
 */
'use strict';

const fs = require('fs');
const path = require('path');
const readline = require('readline');

let chromium;
try {
  ({ chromium } = require('playwright'));
} catch (e) {
  process.stdout.write(JSON.stringify({ event: 'fatal', ok: false, error: 'playwright 패키지 없음: ' + e.message }) + '\n');
  process.exit(2);
}

const VERSION = 'tm-runner/1.0';
const MESSAGE_SELECTORS = ['[role=alert]', '[role=alertdialog]', '.alert', '.toast', '.toast-body', '.error', '.err', '.errorMsg',
  '.msg', '.message', '.invalid-feedback', '.validation', '.ui-dialog-content', '.modal.show .modal-body', '.swal2-html-container',
  '.layer_pop', '.layerPop', '.pop_cont'];

const S = { browser: null, context: null, page: null, dialogs: [], evidenceDir: null, timeoutMs: 15000, baseUrl: null, allowed: [] };

function out(o) {
  process.stdout.write(JSON.stringify(o) + '\n');
}

function log(...a) {
  process.stderr.write('[tm-runner] ' + a.join(' ') + '\n');
}

function hostOf(u) {
  try {
    return new URL(u).host.toLowerCase();
  } catch (e) {
    return null;
  }
}

const ATTACHED = new WeakSet();

function attachPage(page) {
  S.page = page;
  // the first page comes both from newPage() and from the context's 'page' event: one listener per page
  if (ATTACHED.has(page)) return;
  ATTACHED.add(page);
  page.on('dialog', (d) => {
    S.dialogs.push({ type: d.type(), message: d.message() });
    d.accept().catch(() => {});
  });
}

async function init(c) {
  S.baseUrl = c.baseUrl;
  S.timeoutMs = c.timeoutMs || 15000;
  S.evidenceDir = c.evidenceDir || null;
  if (S.evidenceDir) fs.mkdirSync(S.evidenceDir, { recursive: true });
  S.allowed = [hostOf(c.baseUrl)].concat((c.allowedHosts || []).map((h) => String(h).toLowerCase())).filter(Boolean);
  S.browser = await chromium.launch({ headless: c.headless !== false });
  const vp = c.viewport || { width: 1440, height: 900 };
  S.context = await S.browser.newContext({ viewport: vp, locale: 'ko-KR', timezoneId: 'Asia/Seoul', ignoreHTTPSErrors: true });
  S.context.setDefaultTimeout(S.timeoutMs);
  const cookies = Object.entries(c.cookies || {}).map(([name, value]) => ({ name, value: String(value), url: c.baseUrl }));
  if (cookies.length) await S.context.addCookies(cookies);
  // a navigation to a host outside the environment is refused (sub-resources are left alone)
  await S.context.route('**/*', (route) => {
    const r = route.request();
    const h = hostOf(r.url());
    if (r.isNavigationRequest() && h && !S.allowed.includes(h) && !r.url().startsWith('about:') && !r.url().startsWith('data:')) {
      log('blocked navigation', r.url());
      return route.abort('blockedbyclient');
    }
    return route.continue();
  });
  S.context.on('page', (p) => {
    log('new page', p.url());
    attachPage(p);
  });
  attachPage(await S.context.newPage());
  return { version: VERSION, browser: S.browser.version() };
}

function abs(u) {
  if (!u) return S.baseUrl;
  if (/^https?:/i.test(u)) return u;
  return S.baseUrl.replace(/\/+$/, '') + '/' + String(u).replace(/^\/+/, '');
}

async function shot(seq, tag) {
  if (!S.evidenceDir || !S.page) return null;
  let file = path.join(S.evidenceDir, String(seq).padStart(2, '0') + '_' + tag + '.png');
  for (let k = 2; fs.existsSync(file); k++) file = path.join(S.evidenceDir, String(seq).padStart(2, '0') + '_' + tag + '_' + k + '.png');
  try {
    await S.page.screenshot({ path: file, fullPage: true, timeout: 10000 });
    return file;
  } catch (e) {
    log('screenshot failed', e.message);
    return null;
  }
}

async function dom(seq, tag) {
  if (!S.evidenceDir || !S.page) return null;
  const file = path.join(S.evidenceDir, String(seq).padStart(2, '0') + '_' + tag + '.html');
  try {
    fs.writeFileSync(file, await S.page.content(), 'utf8');
    return file;
  } catch (e) {
    return null;
  }
}

async function messages() {
  const found = [];
  for (const sel of MESSAGE_SELECTORS) {
    let loc;
    try {
      loc = S.page.locator(sel);
      const n = Math.min(await loc.count(), 5);
      for (let i = 0; i < n && found.length < 8; i++) {
        const el = loc.nth(i);
        if (!(await el.isVisible().catch(() => false))) continue;
        const t = ((await el.innerText().catch(() => '')) || '').replace(/\s+/g, ' ').trim();
        if (t && t.length <= 300 && !found.includes(t)) found.push(t);
      }
    } catch (e) {
      // selector not supported by the page
    }
  }
  return found;
}

async function snapshot() {
  let title = '';
  try {
    title = await S.page.title();
  } catch (e) {
    // page closed
  }
  return { url: S.page.url(), title, messages: await messages() };
}

function takeDialogs() {
  const d = S.dialogs.slice();
  S.dialogs.length = 0;
  return d;
}

/** "getByRole('button', { name: 'x' })" / getByText / getByLabel / getByTestId / getByPlaceholder / text=… / CSS. */
function locate(expr) {
  const p = S.page;
  const m = /^getBy(Role|Text|Label|TestId|Placeholder)\(\s*'([^']*)'\s*(?:,\s*\{\s*name\s*:\s*'([^']*)'\s*\})?\s*\)$/.exec(String(expr).trim());
  if (m) {
    switch (m[1]) {
      case 'Role': return m[3] != null ? p.getByRole(m[2], { name: m[3] }) : p.getByRole(m[2]);
      case 'Text': return p.getByText(m[2]);
      case 'Label': return p.getByLabel(m[2]);
      case 'TestId': return p.getByTestId(m[2]);
      default: return p.getByPlaceholder(m[2]);
    }
  }
  return p.locator(String(expr));
}

async function firstMatch(exprs, wantVisible) {
  for (const e of exprs) {
    if (!e) continue;
    let loc;
    try {
      loc = locate(e);
      const n = await loc.count();
      if (n === 0) continue;
      for (let i = 0; i < Math.min(n, 5); i++) {
        const el = loc.nth(i);
        if (!wantVisible || await el.isVisible().catch(() => false)) return { el, expr: e, count: n };
      }
      if (!wantVisible) return { el: loc.first(), expr: e, count: n };
    } catch (err) {
      // invalid selector for this page: try the next one
    }
  }
  return null;
}

async function fill(c) {
  const results = [];
  for (const f of c.fields || []) {
    const r = { key: f.key, ok: false };
    if (f.value !== null && typeof f.value === 'object') {
      r.skipped = '배열·객체 값은 화면 입력 대상이 아님';
      results.push(r);
      continue;
    }
    const exprs = (f.locators || []).slice();
    if (f.label) exprs.push("getByLabel('" + String(f.label).replace(/'/g, '') + "')");
    const hit = await firstMatch(exprs, false);
    if (!hit) {
      r.error = '요소를 찾지 못함';
      r.tried = exprs;
      results.push(r);
      continue;
    }
    r.locator = hit.expr;
    try {
      const info = await hit.el.evaluate((n) => ({ tag: n.tagName.toLowerCase(), type: (n.getAttribute('type') || '').toLowerCase(),
        disabled: !!n.disabled, readOnly: !!n.readOnly }));
      const visible = await hit.el.isVisible().catch(() => false);
      const v = f.value == null ? '' : String(f.value);
      if (info.disabled && info.type !== 'hidden') {
        // a disabled field is not submitted: writing into it would show a value the server never gets
        r.disabled = true;
        r.error = '비활성 항목 (전송되지 않음)';
        results.push(r);
        continue;
      }
      if (info.tag === 'select') {
        // pick from the options the page has: by value, then by label; ALL / 전체 = the "all" option. A value the
        // list does not offer fails at once (selectOption would wait for it until the timeout, per field)
        const opts = await hit.el.evaluate((n) => Array.from(n.options).map((o) => ({ value: o.value, label: (o.textContent || '').trim() })));
        const all = /^(all|전체|\*)$/i.test(v) || v === '';
        const pick = opts.find((o) => o.value === v) || opts.find((o) => o.label === v)
          || (all ? opts.find((o) => o.value === '' || /^(전체|all)$/i.test(o.label)) : null);
        if (!pick) {
          r.error = "선택지에 없는 값 '" + v + "' (선택지: " + opts.slice(0, 10).map((o) => o.label || o.value).join(', ') + ')';
          results.push(r);
          continue;
        }
        await hit.el.selectOption(pick.value, { timeout: 5000 });
        r.how = 'select';
        if (pick.value !== v) r.chosen = pick.label || pick.value;
      } else if (info.type === 'checkbox' || info.type === 'radio') {
        const on = !(v === '' || v === 'N' || v === 'false' || v === '0');
        if (on) await hit.el.check({ force: !visible }); else await hit.el.uncheck({ force: !visible }).catch(() => {});
        r.how = 'check';
      } else if (!visible || info.type === 'hidden' || info.readOnly) {
        await hit.el.evaluate((n, val) => {
          n.value = val;
          n.dispatchEvent(new Event('input', { bubbles: true }));
          n.dispatchEvent(new Event('change', { bubbles: true }));
        }, v);
        r.how = 'script';
      } else {
        await hit.el.fill(v);
        r.how = 'fill';
      }
      r.ok = true;
    } catch (e) {
      r.error = e.message.split('\n')[0];
    }
    results.push(r);
  }
  return { fields: results, screenshot: await shot(c.seq, 'input') };
}

function urlMatches(resUrl, want) {
  if (!want) return false;
  const raw = String(want).split('?')[0];
  const path0 = raw.replace(/\{[^}]+}/g, '');
  try {
    const u = new URL(resUrl);
    if (/\/\{[^}]+}/.test(raw)) { // a path variable stands for one path segment: /approvals/{*}/display
      const re = raw.split(/(\/\{[^}]+})/).map((p) => (p.startsWith('/{') ? '/[^/]+'
        : p.replace(/\{[^}]+}/g, '').replace(/[.*+?^${}()|[\]\\]/g, '\\$&'))).join('');
      return new RegExp(re + '(?:/|$)').test(u.pathname);
    }
    return u.pathname === path0 || u.pathname.endsWith(path0) || (path0.length > 3 && u.pathname.includes(path0));
  } catch (e) {
    return false;
  }
}

/** The next response of the wanted request, null when it does not come in time. */
function waitResponse(want, wantMethod, timeout) {
  const method = wantMethod && wantMethod !== 'ANY' ? String(wantMethod).toUpperCase() : null;
  return S.context.waitForEvent('response', {
    predicate: (r) => urlMatches(r.url(), want) && (!method || r.request().method() === method), timeout,
  }).catch(() => null);
}

function responseOf(r) {
  return r ? { status: r.status(), url: r.url(), method: r.request().method() } : null;
}

async function click(c) {
  takeDialogs();
  const exprs = (c.locators || []).slice();
  if (c.text) {
    const t = String(c.text).replace(/'/g, '');
    exprs.push("getByRole('button', { name: '" + t + "' })", "getByRole('link', { name: '" + t + "' })",
      "input[type=button][value='" + t + "']", "input[type=submit][value='" + t + "']", 'text=' + t);
  }
  const hit = await firstMatch(exprs, true);
  if (!hit) {
    return { ok: false, error: '클릭할 요소를 찾지 못함', tried: exprs, screenshot: await shot(c.seq, 'notfound'), dom: await dom(c.seq, 'notfound'),
      ...(await snapshot()) };
  }
  const timeout = c.timeoutMs || S.timeoutMs;
  const want = c.waitFor && c.waitFor.url;
  const waiter = want ? waitResponse(want, c.waitFor.method, timeout) : null;
  try {
    await hit.el.click({ timeout });
  } catch (e) {
    return { ok: false, error: '클릭 실패: ' + e.message.split('\n')[0], locator: hit.expr, screenshot: await shot(c.seq, 'clickfail'),
      dom: await dom(c.seq, 'clickfail'), ...(await snapshot()) };
  }
  const response = waiter ? responseOf(await waiter) : null;
  await S.page.waitForLoadState('domcontentloaded', { timeout: 5000 }).catch(() => {});
  await S.page.waitForTimeout(800);
  return { ok: true, locator: hit.expr, response, responseWaited: !!want, dialogs: takeDialogs(), screenshot: await shot(c.seq, 'action'),
    ...(await snapshot()) };
}

/**
 * Navigates the way legacy screens do (goAction / form submit): a hidden POST form built in the current page, so the
 * session cookie and Referer go along and the address carries no query string. From a blank page the base URL is
 * opened first (a POST from an opaque origin would drop SameSite=Lax session cookies).
 */
async function postForm(url, form) {
  if (hostOf(S.page.url()) !== hostOf(url)) {
    await S.page.goto(S.baseUrl, { waitUntil: 'domcontentloaded', timeout: S.timeoutMs });
  }
  const [resp] = await Promise.all([
    S.page.waitForNavigation({ waitUntil: 'domcontentloaded', timeout: S.timeoutMs }),
    S.page.evaluate(({ u, f }) => {
      const fm = document.createElement('form');
      fm.method = 'post';
      fm.action = u;
      fm.style.display = 'none';
      Object.entries(f).forEach(([k, v]) => {
        const i = document.createElement('input');
        i.type = 'hidden';
        i.name = k;
        i.value = v == null ? '' : String(v);
        fm.appendChild(i);
      });
      document.body.appendChild(fm);
      HTMLFormElement.prototype.submit.call(fm);
    }, { u: url, f: form }),
  ]);
  return resp ? resp.status() : null;
}

async function gotoUrl(c) {
  takeDialogs();
  let status = null;
  const want = c.waitFor && c.waitFor.url;
  const waiter = want ? waitResponse(want, c.waitFor.method, c.timeoutMs || S.timeoutMs) : null;
  try {
    if (String(c.method || 'GET').toUpperCase() === 'POST') {
      status = await postForm(abs(c.url), c.form || {});
    } else {
      const r = await S.page.goto(abs(c.url), { waitUntil: 'domcontentloaded', timeout: S.timeoutMs });
      status = r ? r.status() : null;
    }
  } catch (e) {
    return { ok: false, error: '이동 실패: ' + e.message.split('\n')[0], screenshot: await shot(c.seq, 'goto'), ...(await snapshot()) };
  }
  const response = waiter ? responseOf(await waiter) : null;
  await S.page.waitForLoadState('networkidle', { timeout: 5000 }).catch(() => {});
  return { ok: true, status, response, responseWaited: !!want, dialogs: takeDialogs(), screenshot: await shot(c.seq, 'open'), ...(await snapshot()) };
}

async function observe(c) {
  await S.page.waitForTimeout(300);
  return { ok: true, dialogs: takeDialogs(), screenshot: await shot(c.seq, 'verify'), ...(await snapshot()) };
}

/**
 * Re-query after the action with the state the action wrote (DEL_AT = 'Y' → search condition srchDelAt = Y): a list that
 * hides stopped rows by default then shows the processed row. filters: [{names[], value}], find: texts to look for.
 * Evidence only – the verdict is not changed.
 */
async function research(c) {
  takeDialogs();
  const applied = [];
  for (const f of c.filters || []) {
    for (const n of f.names || []) {
      const el = S.page.locator("[name='" + n + "'], #" + n).first();
      if (!(await el.count().catch(() => 0))) continue;
      const tag = await el.evaluate((x) => x.tagName.toLowerCase()).catch(() => '');
      try {
        if (tag === 'select') {
          await el.selectOption(String(f.value)).catch(async () => el.selectOption({ label: String(f.value) }));
        } else {
          await el.evaluate((x, v) => { x.value = v; x.dispatchEvent(new Event('change', { bubbles: true })); }, String(f.value));
        }
        applied.push({ name: n, value: f.value });
        break;
      } catch (e) {
        log('research filter', n, e.message.split('\n')[0]);
      }
    }
  }
  if (!applied.length) return { ok: true, applied, searched: false };
  const exprs = (c.search || []).concat(['.btn_search', "button:has-text('검색')", "a:has-text('검색')", "input[type=button][value='검색']",
    "input[type=submit][value='검색']", "getByRole('button', { name: '검색' })"]);
  const hit = await firstMatch(exprs, true);
  if (!hit) return { ok: true, applied, searched: false, error: '검색 버튼을 찾지 못함', screenshot: await shot(c.seq, 'research') };
  try {
    await Promise.all([
      S.page.waitForNavigation({ waitUntil: 'domcontentloaded', timeout: 5000 }).catch(() => {}), // ajax search: no navigation
      hit.el.click({ timeout: c.timeoutMs || S.timeoutMs }),
    ]);
  } catch (e) {
    return { ok: true, applied, searched: false, error: '검색 클릭 실패: ' + e.message.split('\n')[0] };
  }
  await S.page.waitForLoadState('networkidle', { timeout: 5000 }).catch(() => {});
  await S.page.waitForTimeout(500);
  const body = await S.page.evaluate(() => document.body ? document.body.innerText : '').catch(() => '');
  const found = (c.find || []).filter((t) => t && body.includes(String(t)));
  return { ok: true, applied, searched: true, locator: hit.expr, found, dialogs: takeDialogs(), screenshot: await shot(c.seq, 'research'),
    ...(await snapshot()) };
}

async function handle(c) {
  switch (c.cmd) {
    case 'init': return { ok: true, ...(await init(c)) };
    case 'goto': return gotoUrl(c);
    case 'fill': return { ok: true, ...(await fill(c)) };
    case 'click': return click(c);
    case 'observe': return observe(c);
    case 'research': return research(c);
    case 'close':
      if (S.browser) await S.browser.close().catch(() => {});
      S.browser = null;
      return { ok: true };
    default: return { ok: false, error: 'unknown cmd ' + c.cmd };
  }
}

async function selftest() {
  const dir = fs.mkdtempSync(path.join(require('os').tmpdir(), 'tm-runner-'));
  const t0 = Date.now();
  const b = await chromium.launch({ headless: true });
  const p = await b.newPage();
  await p.setContent('<html><body><h1>tm-runner self test</h1><button onclick="alert(\'ok\')">확인</button></body></html>');
  let dialog = null;
  p.on('dialog', (d) => { dialog = d.message(); d.accept(); });
  await p.getByRole('button', { name: '확인' }).click();
  const file = path.join(dir, 'selftest.png');
  await p.screenshot({ path: file });
  const v = b.version();
  await b.close();
  out({ ok: dialog === 'ok' && fs.existsSync(file), version: VERSION, browser: v, node: process.version, dialog, screenshot: file,
    elapsedMs: Date.now() - t0 });
}

/** --capture in.html out.png: a page made by Test Manager (batch result), without script and network. */
async function capture(html, png) {
  const b = await chromium.launch({ headless: true });
  try {
    const ctx = await b.newContext({ viewport: { width: 1200, height: 800 }, javaScriptEnabled: false, offline: true });
    const p = await ctx.newPage();
    await p.setContent(fs.readFileSync(html, 'utf8'));
    await p.screenshot({ path: png, fullPage: true });
  } finally {
    await b.close();
  }
}

if (process.argv[2] === '--capture') {
  capture(process.argv[3], process.argv[4]).catch((e) => {
    out({ ok: false, error: e.message.split('\n')[0] });
    process.exit(2);
  });
} else if (process.argv.includes('--selftest')) {
  selftest().catch((e) => {
    out({ ok: false, version: VERSION, node: process.version, error: e.message.split('\n')[0] });
    process.exit(2);
  });
} else {
  const rl = readline.createInterface({ input: process.stdin, terminal: false });
  let chain = Promise.resolve();
  rl.on('line', (line) => {
    if (!line.trim()) return;
    chain = chain.then(async () => {
      let c;
      try {
        c = JSON.parse(line);
      } catch (e) {
        out({ ok: false, error: 'bad json' });
        return;
      }
      try {
        const r = await handle(c);
        out({ id: c.id, cmd: c.cmd, seq: c.seq, ...r });
      } catch (e) {
        out({ id: c.id, cmd: c.cmd, seq: c.seq, ok: false, error: e.message.split('\n')[0] });
      }
      if (c.cmd === 'close') process.exit(0);
    });
  });
  rl.on('close', () => {
    chain.then(async () => {
      if (S.browser) await S.browser.close().catch(() => {});
      process.exit(0);
    });
  });
}
