#!/usr/bin/env node
/*
 * fe-extract.js — React + TypeScript + Vite screen extractor (frontend_screen_analyzer_design 6).
 *
 * One script, two runners (external Node or GraalJS). It reads the project with the official
 * TypeScript Compiler API and writes JSON Lines facts in the common model (design 3.4):
 *   {"t":"config"}   vite alias/proxy rewrites, env values
 *   {"t":"screen"}   route page or modal component
 *   {"t":"rel"}      CHILD_ROUTE / MODAL / NAVIGATE
 *   {"t":"element"}  JSX input/button/link/form (and configured UI components)
 *   {"t":"event"}    JSX handler props and load effects (useEffect / useQuery)
 *   {"t":"call"}     axios / fetch / api wrapper calls with URL, method and parameters
 *
 * Usage: node fe-extract.js --root <project> --out <facts.jsonl> [--ts <typescript.js>] [--config <json>]
 * Source code never leaves the machine; only the facts file is written.
 */
'use strict';
const fs = require('fs');
const path = require('path');

// ------------------------------------------------------------------ arguments
const args = {};
for (let i = 2; i < process.argv.length; i += 2) args[process.argv[i].replace(/^--/, '')] = process.argv[i + 1];
const ROOT = path.resolve(args.root || '.');
const OUT = args.out || path.join(ROOT, 'fe-facts.jsonl');
const CFG = args.config ? JSON.parse(fs.readFileSync(args.config, 'utf8')) : {};
const UI = Object.assign({ TextField: 'INPUT', Button: 'BUTTON' }, CFG.uiComponents || {});
const MAX_DEPTH = 5;

let ts;
try {
  ts = require(args.ts || path.join(ROOT, 'node_modules', 'typescript'));
} catch (e) {
  try { ts = require('typescript'); } catch (e2) {
    process.stderr.write('typescript not found: pass --ts <path to typescript.js>\n');
    process.exit(2);
  }
}

const out = fs.openSync(OUT, 'w');
const relSeen = new Map(); // from|to|line -> emitted rel (the element-bound one wins)
// `cond ? '/a' : '/b'` evaluates to the alternation {/a|/b} (see evalStr); a call or route with alternatives is
// written once per alternative, so `${own ? '/api/v1/x' : '/api/v1/admin/x'}/detail` reaches both handlers
const ALT = /\{([^{}*|]*(?:\|[^{}*|]*)+)\}/;
const MAX_ALTS = 8;
function expandAlts(s) {
  if (typeof s !== 'string' || !ALT.test(s)) return [s];
  let acc = [s];
  while (acc.some((x) => ALT.test(x))) {
    const next = [];
    for (const x of acc) {
      const m = x.match(ALT);
      if (!m) { next.push(x); continue; }
      for (const alt of m[1].split('|')) next.push(x.slice(0, m.index) + alt + x.slice(m.index + m[0].length));
    }
    if (next.length > MAX_ALTS) return [s.replace(new RegExp(ALT.source, 'g'), '{*}')];
    acc = next;
  }
  return acc.map((x) => x.replace(/([^:])\/{2,}/g, '$1/'));
}
const emit = (o) => {
  if ((o.t === 'call' && ALT.test(o.url || '')) || (o.t === 'rel' && ALT.test(o.toRoute || ''))) {
    const key = o.t === 'call' ? 'url' : 'toRoute';
    for (const v of expandAlts(o[key])) emit(Object.assign({}, o, { [key]: v }));
    return;
  }
  if (o.t === 'rel') {
    const k = [o.from, o.to || o.toRoute, o.relType, o.line].join('|');
    if (relSeen.has(k)) return;
    relSeen.set(k, o);
  }
  fs.writeSync(out, JSON.stringify(o) + '\n');
};
const rel = (f) => path.relative(ROOT, f).split(path.sep).join('/');

// ------------------------------------------------------------------ files
const SKIP = new Set(['node_modules', 'dist', 'build', '.git', 'coverage', 'target', '.next', 'out']);
function walk(dir, acc) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    if (e.isDirectory()) { if (!SKIP.has(e.name)) walk(path.join(dir, e.name), acc); }
    else if (/\.(tsx?|jsx?)$/.test(e.name) && !/\.d\.ts$/.test(e.name) && !/^vite\.config\./.test(e.name)
      && !/\.(test|spec|stories)\./.test(e.name)) acc.push(path.join(dir, e.name));
  }
  return acc;
}
const srcDir = fs.existsSync(path.join(ROOT, 'src')) ? path.join(ROOT, 'src') : ROOT;
const files = walk(srcDir, []);

// ------------------------------------------------------------------ env, tsconfig, vite
const env = {};
for (const name of ['.env', '.env.production', '.env.local']) {
  const f = path.join(ROOT, name);
  if (!fs.existsSync(f)) continue;
  for (const line of fs.readFileSync(f, 'utf8').split(/\r?\n/)) {
    const m = line.match(/^\s*([A-Za-z_][\w]*)\s*=\s*(.*)\s*$/);
    if (m) env[m[1]] = m[2].replace(/^['"]|['"]$/g, '');
  }
}
const aliases = {}; // '@' -> abs dir
let baseUrl = null;
const tsconfigPath = ['tsconfig.app.json', 'tsconfig.json'].map((n) => path.join(ROOT, n)).find((f) => fs.existsSync(f));
if (tsconfigPath) {
  const tc = ts.readConfigFile(tsconfigPath, ts.sys.readFile).config || {};
  const co = tc.compilerOptions || {};
  if (co.baseUrl) baseUrl = path.resolve(path.dirname(tsconfigPath), co.baseUrl);
  for (const [k, v] of Object.entries(co.paths || {})) {
    const key = k.replace(/\/\*$/, '');
    const target = String((v || [])[0] || '').replace(/\/\*$/, '');
    aliases[key] = path.resolve(baseUrl || path.dirname(tsconfigPath), target);
  }
}
const proxies = [];
const viteFile = ['vite.config.ts', 'vite.config.js', 'vite.config.mts', 'vite.config.mjs'].map((n) => path.join(ROOT, n)).find((f) => fs.existsSync(f));
if (viteFile) {
  const sf = ts.createSourceFile(viteFile, fs.readFileSync(viteFile, 'utf8'), ts.ScriptTarget.Latest, true);
  const visit = (n) => {
    if (ts.isPropertyAssignment(n) && propName(n.name) === 'alias') {
      const init = n.initializer;
      if (ts.isObjectLiteralExpression(init)) {
        for (const p of init.properties) {
          if (!ts.isPropertyAssignment(p)) continue;
          const dir = strArgs(p.initializer).filter((s) => !/^__dirname$/.test(s)).pop();
          if (dir) aliases[propName(p.name)] = path.resolve(ROOT, dir.replace(/^\.?\//, '')); // vite '/src' is project-relative
        }
      } else if (ts.isArrayLiteralExpression(init)) {
        for (const el of init.elements) {
          if (!ts.isObjectLiteralExpression(el)) continue;
          const find = objStr(el, 'find');
          const repl = el.properties.find((p) => ts.isPropertyAssignment(p) && propName(p.name) === 'replacement');
          const dir = repl ? strArgs(repl.initializer).pop() : null;
          if (find && dir) aliases[find] = path.resolve(ROOT, dir.replace(/^\.?\//, ''));
        }
      }
    }
    if (ts.isPropertyAssignment(n) && propName(n.name) === 'proxy' && ts.isObjectLiteralExpression(n.initializer)) {
      for (const p of n.initializer.properties) {
        if (!ts.isPropertyAssignment(p)) continue;
        const prefix = propName(p.name);
        let rewrite = null;
        if (ts.isObjectLiteralExpression(p.initializer)) {
          const rw = p.initializer.properties.find((q) => ts.isPropertyAssignment(q) && propName(q.name) === 'rewrite');
          if (rw) {
            const txt = rw.initializer.getText(sf);
            const m = txt.match(/replace\(\s*\/\^?\\?(\/[^/]*?)\/[gimsuy]*\s*,\s*['"`]([^'"`]*)['"`]\s*\)/);
            if (m) rewrite = m[2]; else rewrite = '';
          }
        }
        proxies.push({ prefix: prefix.replace(/^\^/, ''), rewrite });
      }
    }
    ts.forEachChild(n, visit);
  };
  visit(sf);
}
emit({ t: 'config', proxies, env: Object.keys(env), aliases: Object.fromEntries(Object.entries(aliases).map(([k, v]) => [k, rel(v)])) });

// ------------------------------------------------------------------ program
const program = ts.createProgram(files, {
  allowJs: true, jsx: ts.JsxEmit.Preserve, target: ts.ScriptTarget.ES2020, module: ts.ModuleKind.ESNext,
  moduleResolution: ts.ModuleResolutionKind.Bundler || ts.ModuleResolutionKind.NodeJs, baseUrl: baseUrl || undefined,
  paths: Object.fromEntries(Object.entries(aliases).map(([k, v]) => [k + '/*', [v + '/*']])), noEmit: true, skipLibCheck: true,
});
const checker = program.getTypeChecker();
const sourceOf = (f) => program.getSourceFile(f);

// ------------------------------------------------------------------ helpers
function propName(n) {
  if (!n) return null;
  if (ts.isIdentifier(n) || ts.isPrivateIdentifier(n)) return n.text;
  if (ts.isStringLiteral(n) || ts.isNumericLiteral(n) || ts.isNoSubstitutionTemplateLiteral(n)) return n.text;
  return null;
}
function strArgs(n) {
  const acc = [];
  const v = (x) => { if (ts.isStringLiteral(x) || ts.isNoSubstitutionTemplateLiteral(x)) acc.push(x.text); else if (ts.isIdentifier(x)) acc.push(x.text); ts.forEachChild(x, v); };
  v(n);
  return acc;
}
function objStr(obj, key) {
  const p = obj.properties.find((q) => ts.isPropertyAssignment(q) && propName(q.name) === key);
  return p && (ts.isStringLiteral(p.initializer) || ts.isNoSubstitutionTemplateLiteral(p.initializer)) ? p.initializer.text : null;
}
function objProp(obj, key) {
  if (!obj || !ts.isObjectLiteralExpression(obj)) return null;
  for (const p of obj.properties) {
    if (ts.isPropertyAssignment(p) && propName(p.name) === key) return p.initializer;
    if (ts.isShorthandPropertyAssignment(p) && p.name.text === key) return p.name;
    if (ts.isMethodDeclaration(p) && propName(p.name) === key) return p;
  }
  return null;
}
const lineOf = (n) => n.getSourceFile().getLineAndCharacterOfPosition(n.getStart()).line + 1;
const textOf = (n) => n.getText().replace(/\s+/g, ' ').slice(0, 2000);

function resolveModule(from, spec) {
  let base = null;
  if (spec.startsWith('.')) base = path.resolve(path.dirname(from), spec);
  else {
    for (const [k, dir] of Object.entries(aliases)) {
      if (spec === k || spec.startsWith(k + '/')) { base = path.join(dir, spec.slice(k.length)); break; }
    }
    if (!base && baseUrl && fs.existsSync(path.join(baseUrl, spec.split('/')[0]))) base = path.join(baseUrl, spec);
  }
  if (!base) return null;
  for (const c of [base, ...['.tsx', '.ts', '.jsx', '.js'].map((e) => base + e), ...['.tsx', '.ts', '.jsx', '.js'].map((e) => path.join(base, 'index' + e))]) {
    if (fs.existsSync(c) && fs.statSync(c).isFile()) return path.resolve(c);
  }
  return null;
}

/** Declaration node of an identifier (follows imports through the checker). */
function declOf(id) {
  let sym = checker.getSymbolAtLocation(id);
  if (!sym) return null;
  if (sym.flags & ts.SymbolFlags.Alias) { try { sym = checker.getAliasedSymbol(sym); } catch (e) { /* ignore */ } }
  const d = (sym.declarations || [])[0];
  return d || null;
}
function functionBody(decl) {
  if (!decl) return null;
  if (ts.isFunctionDeclaration(decl) || ts.isMethodDeclaration(decl)) return decl;
  if (ts.isVariableDeclaration(decl) && decl.initializer) {
    let i = decl.initializer;
    if (ts.isCallExpression(i) && i.arguments.length && (ts.isArrowFunction(i.arguments[0]) || ts.isFunctionExpression(i.arguments[0]))) i = i.arguments[0]; // useCallback(fn)
    if (ts.isArrowFunction(i) || ts.isFunctionExpression(i)) return i;
  }
  if (ts.isPropertyAssignment(decl) && (ts.isArrowFunction(decl.initializer) || ts.isFunctionExpression(decl.initializer))) return decl.initializer;
  if (ts.isArrowFunction(decl) || ts.isFunctionExpression(decl)) return decl;
  return null;
}
function componentFile(id, fromFile) {
  const d = declOf(id);
  if (!d) return null;
  const f = path.resolve(d.getSourceFile().fileName);
  if (f.includes(`${path.sep}node_modules${path.sep}`) || !files.map((x) => path.resolve(x)).includes(f)) {
    // lazy(() => import('./X'))
    if (ts.isVariableDeclaration(d) && d.initializer && ts.isCallExpression(d.initializer)) {
      const m = d.initializer.getText().match(/import\(\s*['"]([^'"]+)['"]\s*\)/);
      if (m) return resolveModule(fromFile, m[1]);
    }
    return null;
  }
  if (ts.isVariableDeclaration(d) && d.initializer && ts.isCallExpression(d.initializer)) {
    const m = d.initializer.getText().match(/import\(\s*['"]([^'"]+)['"]\s*\)/);
    if (m) return resolveModule(fromFile, m[1]);
  }
  return f;
}

// ------------------------------------------------------------------ value evaluation
const ANY = '{*}';
function evalStr(n, bind, depth) {
  depth = depth || 0;
  if (!n || depth > 10) return ANY;
  if (ts.isStringLiteral(n) || ts.isNoSubstitutionTemplateLiteral(n)) return n.text;
  if (ts.isNumericLiteral(n)) return n.text;
  if (ts.isParenthesizedExpression(n) || ts.isAsExpression(n) || ts.isNonNullExpression(n)) return evalStr(n.expression, bind, depth + 1);
  if (ts.isTemplateExpression(n)) {
    let s = n.head.text;
    for (const sp of n.templateSpans) s += evalStr(sp.expression, bind, depth + 1) + sp.literal.text;
    return s;
  }
  if (ts.isBinaryExpression(n) && n.operatorToken.kind === ts.SyntaxKind.PlusToken) return evalStr(n.left, bind, depth + 1) + evalStr(n.right, bind, depth + 1);
  if (ts.isBinaryExpression(n) && (n.operatorToken.kind === ts.SyntaxKind.BarBarToken || n.operatorToken.kind === ts.SyntaxKind.QuestionQuestionToken)) {
    const l = evalStr(n.left, bind, depth + 1);
    return l.includes(ANY) || l === '' ? evalStr(n.right, bind, depth + 1) : l;
  }
  if (ts.isConditionalExpression(n)) {
    // both branches known: an alternation the call emitter expands; else unknown
    const a = evalStr(n.whenTrue, bind, depth + 1);
    const b = evalStr(n.whenFalse, bind, depth + 1);
    if (a === b) return a;
    const plain = (x) => !x.includes('{') && !x.includes('|') && !x.includes('}');
    return plain(a) && plain(b) ? '{' + a + '|' + b + '}' : ANY;
  }
  if (ts.isPropertyAccessExpression(n)) {
    const t = n.getText();
    const m = t.match(/^import\.meta\.env\.(\w+)$/) || t.match(/^process\.env\.(\w+)$/);
    if (m) return env[m[1]] !== undefined ? env[m[1]] : ANY;
    const d = declOf(n.name);
    if (d && ts.isPropertyAssignment(d)) return evalStr(d.initializer, null, depth + 1);
    return ANY;
  }
  if (ts.isIdentifier(n)) {
    if (bind && Object.prototype.hasOwnProperty.call(bind, n.text)) return bind[n.text];
    const d = declOf(n);
    if (d && ts.isVariableDeclaration(d) && d.initializer && (d.parent.flags & ts.NodeFlags.Const)) return evalStr(d.initializer, null, depth + 1);
    return ANY;
  }
  return ANY;
}

/** axios instances: identifier declared as axios.create({ baseURL }) (any module). */
function axiosBase(id) {
  if (!id || !ts.isIdentifier(id)) return null;
  if (id.text === 'axios') return '';
  const d = declOf(id);
  if (d && ts.isVariableDeclaration(d) && d.initializer && ts.isCallExpression(d.initializer)) {
    const c = d.initializer;
    if (/^axios\.create$/.test(c.expression.getText())) return c.arguments.length ? (evalOrNull(objProp(c.arguments[0], 'baseURL')) || '') : '';
  }
  if (d && (ts.isImportClause(d) || ts.isImportSpecifier(d)) && /^(axios|api|http|client|instance|request)$/i.test(id.text)) return '';
  return /^(api|http|client|axiosInstance|instance|request)$/.test(id.text) ? '' : null;
}
function evalOrNull(n) { return n ? evalStr(n) : null; }
function joinUrl(base, url) {
  if (!base || /^https?:\/\//.test(url)) return url;
  if (url.startsWith(ANY)) return url;
  return (base.replace(/\/$/, '') + '/' + url.replace(/^\//, '')).replace(/\/{2,}/g, '/');
}

function paramsOf(data, bind) {
  const out = [];
  if (!data) return out;
  if (ts.isObjectLiteralExpression(data)) {
    for (const p of data.properties) {
      if (ts.isPropertyAssignment(p) || ts.isShorthandPropertyAssignment(p)) {
        const v = ts.isPropertyAssignment(p) ? p.initializer : p.name;
        const lit = ts.isStringLiteral(v) || ts.isNumericLiteral(v);
        out.push({ name: propName(p.name), source: lit ? 'CONST' : 'STATE', value: lit ? v.text : null, tsType: typeText(v) });
      } else if (ts.isSpreadAssignment(p)) out.push(...typeProps(p.expression));
    }
  } else if (ts.isIdentifier(data) || ts.isPropertyAccessExpression(data)) out.push(...typeProps(data));
  return out.filter((p) => p.name);
}
function typeText(n) { try { return checker.typeToString(checker.getTypeAtLocation(n)).slice(0, 300); } catch (e) { return null; } }
function typeProps(n) {
  try {
    const t = checker.getTypeAtLocation(n);
    if (!t || checker.typeToString(t) === 'any') return [];
    return t.getProperties().slice(0, 100).map((s) => ({ name: s.name, source: 'STATE', tsType: (() => { try { return checker.typeToString(checker.getTypeOfSymbolAtLocation(s, n)).slice(0, 300); } catch (e) { return null; } })() }));
  } catch (e) { return []; }
}

const HTTP = { get: 'GET', post: 'POST', put: 'PUT', patch: 'PATCH', delete: 'DELETE', head: 'HEAD' };

/**
 * Server calls reachable from a function body: direct axios/fetch, local functions, imported api
 * functions (wrappers), react-query mutation functions. Returns [{call, chain}].
 */
function callsFrom(fn, bind, chain, depth, seen) {
  const found = [];
  if (!fn || depth > MAX_DEPTH || seen.has(fn)) return found;
  seen.add(fn);
  const visit = (n) => {
    if (n !== fn && (ts.isFunctionDeclaration(n))) return; // nested declarations are reached by calls
    if (ts.isCallExpression(n)) {
      const c = asApiCall(n, bind);
      if (c) found.push({ call: c, chain });
      else {
        // follow user functions: foo(), api.saveX(), mutation.mutate()
        let target = n.expression;
        let name = target.getText();
        if (ts.isPropertyAccessExpression(target) && /^(mutate|mutateAsync)$/.test(target.name.text)) {
          const m = mutationFnOf(target.expression);
          if (m) found.push(...callsFrom(m, null, chain.concat(name), depth + 1, seen));
        } else {
          const id = ts.isPropertyAccessExpression(target) ? target.name : ts.isIdentifier(target) ? target : null;
          const decl = id ? declOf(id) : null;
          const body = functionBody(decl);
          if (body && !body.getSourceFile().fileName.includes('node_modules')) {
            const b = {};
            (body.parameters || []).forEach((p, i) => { if (ts.isIdentifier(p.name) && n.arguments[i]) b[p.name.text] = evalStr(n.arguments[i], bind); });
            const sub = callsFrom(body, b, chain.concat(name), depth + 1, seen);
            const wrapper = body.getSourceFile() !== fn.getSourceFile() ? name : null;
            sub.forEach((s) => { if (wrapper && !s.call.wrapper) { s.call.wrapper = wrapper; s.call.callType = s.call.callType === 'AXIOS' || s.call.callType === 'FETCH' ? 'WRAPPER' : s.call.callType; if (!s.call.params.length) s.call.params = n.arguments.length ? paramsOf(n.arguments[n.arguments.length - 1], bind) : []; } });
            found.push(...sub);
          }
        }
      }
    }
    ts.forEachChild(n, visit);
  };
  visit(fn.body || fn);
  return found;
}
function asApiCall(n, bind) {
  const e = n.expression;
  const a = n.arguments;
  if (ts.isPropertyAccessExpression(e) && HTTP[e.name.text] !== undefined) {
    const base = axiosBase(e.expression);
    if (base !== null && a.length) {
      const m = HTTP[e.name.text];
      const data = m === 'GET' || m === 'DELETE' ? objProp(a[1], 'params') : a[1];
      return mk('AXIOS', m, a[0], joinUrl(base, evalStr(a[0], bind)), data, bind, n);
    }
  }
  if (ts.isPropertyAccessExpression(e) && e.name.text === 'request' && axiosBase(e.expression) !== null && a.length) {
    const cfg = a[0];
    return mk('AXIOS', (evalOrNull(objProp(cfg, 'method')) || 'GET').toUpperCase(), objProp(cfg, 'url'), joinUrl(axiosBase(e.expression), evalStr(objProp(cfg, 'url'), bind)), objProp(cfg, 'data') || objProp(cfg, 'params'), bind, n);
  }
  if (ts.isIdentifier(e) && e.text === 'axios' && a.length && ts.isObjectLiteralExpression(a[0])) {
    return mk('AXIOS', (evalOrNull(objProp(a[0], 'method')) || 'GET').toUpperCase(), objProp(a[0], 'url'), evalStr(objProp(a[0], 'url'), bind), objProp(a[0], 'data') || objProp(a[0], 'params'), bind, n);
  }
  if (ts.isIdentifier(e) && e.text === 'fetch' && a.length) {
    const init = a[1];
    return mk('FETCH', ((init && evalOrNull(objProp(init, 'method'))) || 'GET').toUpperCase(), a[0], evalStr(a[0], bind), init ? objProp(init, 'body') : null, bind, n);
  }
  return null;
}
function mk(callType, method, urlNode, url, data, bind, node) {
  let d = data;
  if (d && ts.isCallExpression(d) && /JSON\.stringify$/.test(d.expression.getText()) && d.arguments.length) d = d.arguments[0];
  const m = /[{|]/.test(method || '') ? ANY : method; // `x ? 'POST' : 'DELETE'`: method unknown, the URL decides
  return { callType, method: m, urlExpr: urlNode ? textOf(urlNode) : null, url, params: paramsOf(d, bind), file: rel(node.getSourceFile().fileName), line: lineOf(node), purpose: /download|excel|file/i.test(url) ? 'FILE' : 'DATA' };
}
function mutationFnOf(expr) {
  // const mutation = useMutation({ mutationFn }) / const { mutate } = useMutation(...)
  const id = ts.isIdentifier(expr) ? expr : null;
  const d = id ? declOf(id) : null;
  let init = d && ts.isVariableDeclaration(d) ? d.initializer : null;
  if (!init && d && ts.isBindingElement(d)) init = d.parent.parent.initializer;
  if (init && ts.isCallExpression(init) && /useMutation$/.test(init.expression.getText())) {
    const a0 = init.arguments[0];
    const fn = ts.isObjectLiteralExpression(a0 || {}) ? objProp(a0, 'mutationFn') : a0;
    if (fn && (ts.isArrowFunction(fn) || ts.isFunctionExpression(fn))) return fn;
    if (fn && ts.isIdentifier(fn)) return functionBody(declOf(fn));
  }
  return null;
}

// ------------------------------------------------------------------ routes → screens
const screens = new Map(); // abs file -> screen
const CATCH_ALL = /^\/?\*$/;
function addScreen(file, route, kind, component) {
  if (!file) return null;
  if (route && CATCH_ALL.test(route)) return null; // path="*": app shell or not-found page, not a business screen
  const key = path.resolve(file);
  let s = screens.get(key);
  if (!s) {
    s = { t: 'screen', file: rel(key), component: component || path.basename(key).replace(/\.\w+$/, ''), route: route || null, kind: kind || 'PAGE' };
    screens.set(key, s);
  } else if (route && !s.route) s.route = route;
  return s;
}
const joinRoute = (a, b) => {
  if (!b) return a || '/';
  if (b.startsWith('/')) return b;
  return ((a || '').replace(/\/$/, '') + '/' + b).replace(/\/{2,}/g, '/');
};
function jsxTagOf(n) {
  if (!n) return null;
  if (ts.isParenthesizedExpression(n)) return jsxTagOf(n.expression);
  if (ts.isJsxElement(n)) return n.openingElement.tagName;
  if (ts.isJsxSelfClosingElement(n)) return n.tagName;
  return null;
}
function routeObjects(arr, parentRoute, parentFile, fromFile) {
  if (!arr || !ts.isArrayLiteralExpression(arr)) return;
  for (const el of arr.elements) {
    if (!ts.isObjectLiteralExpression(el)) continue;
    const p = objProp(el, 'path');
    const isIndex = objProp(el, 'index');
    const route = joinRoute(parentRoute, p && (ts.isStringLiteral(p) || ts.isNoSubstitutionTemplateLiteral(p)) ? p.text : isIndex ? '' : '');
    let file = null;
    const element = objProp(el, 'element');
    const comp = objProp(el, 'Component');
    const lazy = objProp(el, 'lazy');
    let tag = jsxTagOf(element);
    // <Suspense><X/></Suspense> / <Layout><X/></Layout>: take the innermost component
    if (tag && ts.isIdentifier(tag) && /^(Suspense|ProtectedRoute|PrivateRoute|RequireAuth|AuthGuard)$/.test(tag.text) && ts.isJsxElement(element)) {
      const inner = element.children.map(jsxTagOf).find((x) => x);
      if (inner) tag = inner;
    }
    if (tag && ts.isIdentifier(tag)) file = componentFile(tag, fromFile);
    else if (comp && ts.isIdentifier(comp)) file = componentFile(comp, fromFile);
    else if (lazy) { const m = lazy.getText().match(/import\(\s*['"]([^'"]+)['"]\s*\)/); if (m) file = resolveModule(fromFile, m[1]); }
    const children = objProp(el, 'children');
    const s = file && (p || isIndex) ? addScreen(file, route, null, tag && ts.isIdentifier(tag) ? tag.text : null) : null;
    if (s && parentFile && children === null) emit({ t: 'rel', from: rel(parentFile), to: s.file, relType: 'CHILD_ROUTE', line: lineOf(el) });
    routeObjects(children, route, file || parentFile, fromFile);
  }
}
function routeJsx(node, parentRoute, parentFile, fromFile) {
  const visitKids = (kids) => kids.forEach((k) => routeJsx(k, parentRoute, parentFile, fromFile));
  if (ts.isJsxElement(node) || ts.isJsxSelfClosingElement(node)) {
    const open = ts.isJsxElement(node) ? node.openingElement : node;
    const tag = open.tagName.getText();
    if (tag === 'Route') {
      const attr = (k) => open.attributes.properties.find((a) => ts.isJsxAttribute(a) && a.name.getText() === k);
      const pa = attr('path');
      const route = joinRoute(parentRoute, pa && pa.initializer && ts.isStringLiteral(pa.initializer) ? pa.initializer.text : '');
      const ea = attr('element') || attr('component') || attr('Component');
      let file = null;
      if (ea && ea.initializer && ts.isJsxExpression(ea.initializer)) {
        const t = jsxTagOf(ea.initializer.expression);
        if (t && ts.isIdentifier(t)) file = componentFile(t, fromFile);
        else if (ea.initializer.expression && ts.isIdentifier(ea.initializer.expression)) file = componentFile(ea.initializer.expression, fromFile);
      }
      const s = file && (pa || attr('index')) ? addScreen(file, route) : null;
      if (s && parentFile) emit({ t: 'rel', from: rel(parentFile), to: s.file, relType: 'CHILD_ROUTE', line: lineOf(node) });
      if (ts.isJsxElement(node)) node.children.forEach((k) => routeJsx(k, route, file || parentFile, fromFile));
      return;
    }
    if (ts.isJsxElement(node)) visitKids(node.children);
    return;
  }
  ts.forEachChild(node, (k) => routeJsx(k, parentRoute, parentFile, fromFile));
}
for (const f of files) {
  const sf = sourceOf(f);
  if (!sf) continue;
  const visit = (n) => {
    if (ts.isCallExpression(n) && /^(createBrowserRouter|createHashRouter|createMemoryRouter|useRoutes)$/.test(n.expression.getText()) && n.arguments.length) {
      let arr = n.arguments[0];
      if (ts.isIdentifier(arr)) { const d = declOf(arr); arr = d && ts.isVariableDeclaration(d) ? d.initializer : null; }
      routeObjects(arr, '', null, f);
    }
    if ((ts.isJsxElement(n)) && n.openingElement.tagName.getText() === 'Routes') { routeJsx(n, '', null, f); return; }
    // <Route> built outside <Routes>, e.g. a feature routes.tsx returning [<Route .../>, ...] that the app mounts at run time
    if ((ts.isJsxElement(n) || ts.isJsxSelfClosingElement(n)) && (ts.isJsxElement(n) ? n.openingElement : n).tagName.getText() === 'Route') { routeJsx(n, '', null, f); return; }
    ts.forEachChild(n, visit);
  };
  visit(sf);
}

// ------------------------------------------------------------------ legacy URL → route tables
// `legacyPaths = { '/cosy/restde/list.do': '/system-admin/holidays' }` (const or object property):
// a migrated app maps the old menu URLs to its routes; the linker uses it to reach the screen of such a menu.
const LEGACY_TABLE = /^legacy\w*Paths$/;
for (const f of files) {
  const sf = sourceOf(f);
  if (!sf) continue;
  const visit = (n) => {
    let name = null;
    let init = null;
    if (ts.isVariableDeclaration(n) && ts.isIdentifier(n.name)) { name = n.name.text; init = n.initializer; }
    else if (ts.isPropertyAssignment(n) && (ts.isIdentifier(n.name) || ts.isStringLiteral(n.name))) { name = n.name.text; init = n.initializer; }
    while (init && (ts.isAsExpression(init) || ts.isParenthesizedExpression(init) || (ts.isSatisfiesExpression && ts.isSatisfiesExpression(init)))) init = init.expression;
    if (name && LEGACY_TABLE.test(name) && init && ts.isObjectLiteralExpression(init)) {
      for (const p of init.properties) {
        if (!ts.isPropertyAssignment(p) || !(ts.isStringLiteral(p.name) || ts.isNoSubstitutionTemplateLiteral(p.name))) continue;
        // value: literal, constant or template of constants (`${formsPath}/detail`); skip run-time values
        const to = p.initializer ? evalStr(p.initializer) : '';
        if (p.name.text.startsWith('/') && to.startsWith('/') && !to.includes(ANY)) {
          emit({ t: 'alias', from: p.name.text, to, file: rel(f), line: lineOf(p) });
        }
      }
      return;
    }
    ts.forEachChild(n, visit);
  };
  visit(sf);
}

// ------------------------------------------------------------------ components, elements, events, calls
const MODAL_NAME = /(Modal|Dialog|Popup|Pop)$/;
let eventSeq = 0;
function attrOf(open, name) {
  const a = open.attributes.properties.find((x) => ts.isJsxAttribute(x) && x.name.getText() === name);
  if (!a) return undefined;
  if (!a.initializer) return true;
  if (ts.isStringLiteral(a.initializer)) return a.initializer.text;
  if (ts.isJsxExpression(a.initializer) && a.initializer.expression) {
    const v = evalStr(a.initializer.expression);
    return v.includes(ANY) ? { expr: a.initializer.expression } : v;
  }
  return undefined;
}
function spreadRegister(open) {
  for (const p of open.attributes.properties) {
    if (ts.isJsxSpreadAttribute(p) && ts.isCallExpression(p.expression) && /register$/.test(p.expression.expression.getText()) && p.expression.arguments.length) return evalStr(p.expression.arguments[0]);
  }
  return null;
}
function jsxText(node) {
  if (!ts.isJsxElement(node)) return null;
  const parts = [];
  const v = (n) => { if (ts.isJsxText(n)) parts.push(n.text.trim()); else if (ts.isJsxExpression(n) && n.expression && ts.isCallExpression(n.expression) && /^t$/.test(n.expression.expression.getText()) && n.expression.arguments.length) parts.push(evalStr(n.expression.arguments[0])); ts.forEachChild(n, v); };
  node.children.forEach(v);
  const s = parts.filter(Boolean).join(' ').trim();
  return s || null;
}
function isConditional(n) {
  for (let p = n.parent; p; p = p.parent) {
    if (ts.isConditionalExpression(p) || (ts.isBinaryExpression(p) && p.operatorToken.kind === ts.SyntaxKind.AmpersandAmpersandToken)) return true;
    if (ts.isFunctionDeclaration(p) || ts.isArrowFunction(p) && ts.isVariableDeclaration(p.parent)) return false;
  }
  return false;
}
function elementType(tag, open) {
  const t = tag.toLowerCase();
  if (t === 'form') return 'FORM';
  if (t === 'select') return 'SELECT';
  if (t === 'textarea') return 'TEXTAREA';
  if (t === 'button') return 'BUTTON';
  if (t === 'a' || tag === 'Link' || tag === 'NavLink') return 'LINK';
  if (t === 'input') {
    const ty = String(attrOf(open, 'type') || 'text').toLowerCase();
    return ty === 'checkbox' ? 'CHECK' : ty === 'radio' ? 'RADIO' : ty === 'file' ? 'FILE' : /^(submit|button|reset|image)$/.test(ty) ? 'BUTTON' : 'INPUT';
  }
  const base = tag.split('.').pop();
  return UI[tag] || UI[base] || null;
}

function processComponent(screen, file, compPath, depth, visited) {
  const abs = path.resolve(file);
  if (visited.has(abs) || depth > 6) return;
  visited.add(abs);
  const sf = sourceOf(abs) || sourceOf(file);
  if (!sf) return;
  const comps = [];
  const handled = new Set();
  const visit = (n) => {
    // load effects: useEffect(() => {...}) / useQuery({ queryFn }) / useQuery(key, fn)
    if (ts.isCallExpression(n) && /^(useEffect|useLayoutEffect|useQuery|useSuspenseQuery|useQueries)$/.test(n.expression.getText().replace(/^React\./, ''))) {
      const name = n.expression.getText().replace(/^React\./, '');
      let fn = null;
      if (/Effect$/.test(name)) fn = n.arguments[0];
      else {
        const a0 = n.arguments[0];
        fn = ts.isObjectLiteralExpression(a0 || {}) ? objProp(a0, 'queryFn') : n.arguments[1];
        if (fn && ts.isIdentifier(fn)) fn = functionBody(declOf(fn));
      }
      if (fn && (ts.isArrowFunction(fn) || ts.isFunctionExpression(fn) || ts.isFunctionDeclaration(fn))) {
        const key = `E${++eventSeq}`;
        const calls = callsFrom(fn, null, [name], 0, new Set());
        emit({ t: 'event', screen: screen.file, key, element: null, eventType: 'LOAD', bindType: 'EFFECT', handler: name, file: rel(abs), line: lineOf(n), chain: [name] });
        calls.forEach((c) => emit(Object.assign({ t: 'call', screen: screen.file, event: key, load: true }, c.call, { chain: c.chain })));
        calls.forEach((c) => handled.add(c.call.file + ':' + c.call.line));
      }
    }
    // navigate('/x')
    if (ts.isCallExpression(n) && ts.isIdentifier(n.expression) && n.arguments.length) {
      const d = declOf(n.expression);
      if (d && ts.isVariableDeclaration(d) && d.initializer && /useNavigate\(\)$/.test(d.initializer.getText())) {
        const to = evalStr(n.arguments[0]);
        if (!to.startsWith(ANY)) emit({ t: 'rel', from: screen.file, toRoute: to, relType: 'NAVIGATE', line: lineOf(n) });
      }
    }
    if (ts.isJsxElement(n) || ts.isJsxSelfClosingElement(n)) {
      const open = ts.isJsxElement(n) ? n.openingElement : n;
      const tag = open.tagName.getText();
      const type = elementType(tag, open);
      const elKey = `${rel(abs)}:${lineOf(n)}:${n.getStart()}`;
      if (type) {
        const name = attrOf(open, 'name');
        const label = attrOf(open, 'label') || attrOf(open, 'aria-label') || attrOf(open, 'placeholder');
        emit({ t: 'element', screen: screen.file, key: elKey, componentPath: compPath.join(' > '), file: rel(abs), line: lineOf(n), tag, type,
          id: typeof attrOf(open, 'id') === 'string' ? attrOf(open, 'id') : null,
          name: typeof name === 'string' ? name : spreadRegister(open),
          testId: typeof attrOf(open, 'data-testid') === 'string' ? attrOf(open, 'data-testid') : null,
          inputType: type === 'INPUT' ? String(typeof attrOf(open, 'type') === 'string' ? attrOf(open, 'type') : 'text') : null,
          label: typeof label === 'string' ? label : null, text: jsxText(n) || (typeof attrOf(open, 'value') === 'string' ? attrOf(open, 'value') : null),
          required: attrOf(open, 'required') === true || attrOf(open, 'required') === 'true', conditional: isConditional(n) });
        if (tag === 'Link' || tag === 'NavLink') {
          const to = attrOf(open, 'to');
          if (typeof to === 'string') emit({ t: 'rel', from: screen.file, toRoute: to, relType: 'NAVIGATE', line: lineOf(n), element: elKey });
        }
      }
      if (tag === 'Controller') {
        const nm = attrOf(open, 'name');
        if (typeof nm === 'string') emit({ t: 'element', screen: screen.file, key: elKey, componentPath: compPath.join(' > '), file: rel(abs), line: lineOf(n), tag, type: 'INPUT', name: nm, label: null, conditional: isConditional(n) });
      }
      // handler props
      for (const a of open.attributes.properties) {
        if (!ts.isJsxAttribute(a) || !a.initializer || !ts.isJsxExpression(a.initializer) || !a.initializer.expression) continue;
        const prop = a.name.getText();
        if (!/^on[A-Z]/.test(prop)) continue;
        const ev = /^on(Click|DoubleClick)$/.test(prop) ? 'CLICK' : prop === 'onSubmit' || prop === 'onFinish' ? 'SUBMIT' : /^on(Change|Input|Select)$/.test(prop) ? 'CHANGE' : /^on(KeyDown|KeyUp|PressEnter|Search)$/.test(prop) ? 'ENTER' : 'CUSTOM';
        let expr = a.initializer.expression;
        let handlerName = null;
        let fn = null;
        if (ts.isCallExpression(expr) && /handleSubmit$/.test(expr.expression.getText()) && expr.arguments.length) expr = expr.arguments[0]; // react-hook-form
        if (ts.isArrowFunction(expr) || ts.isFunctionExpression(expr)) { fn = expr; handlerName = '(inline)'; }
        else if (ts.isIdentifier(expr) || ts.isPropertyAccessExpression(expr)) { handlerName = expr.getText(); fn = functionBody(declOf(ts.isIdentifier(expr) ? expr : expr.name)); }
        const key = `E${++eventSeq}`;
        const calls = fn ? callsFrom(fn, null, [handlerName], 0, new Set()) : [];
        emit({ t: 'event', screen: screen.file, key, element: type ? elKey : null, eventType: ev, bindType: 'JSX_PROP', handler: handlerName, file: rel(abs), line: lineOf(a), chain: calls.length ? calls[0].chain : [handlerName] });
        calls.forEach((c) => { emit(Object.assign({ t: 'call', screen: screen.file, event: key, load: false }, c.call, { chain: c.chain })); handled.add(c.call.file + ':' + c.call.line); });
        if (fn) {
          // navigate('/x') inside the handler
          const nv = (k) => { if (ts.isCallExpression(k) && ts.isIdentifier(k.expression)) { const d = declOf(k.expression); if (d && ts.isVariableDeclaration(d) && d.initializer && /useNavigate\(\)$/.test(d.initializer.getText()) && k.arguments.length) { const to = evalStr(k.arguments[0]); if (!to.startsWith(ANY)) emit({ t: 'rel', from: screen.file, toRoute: to, relType: 'NAVIGATE', line: lineOf(k), element: type ? elKey : null }); } } ts.forEachChild(k, nv); };
          nv(fn.body || fn);
        }
      }
      // child components inside the project
      const t = open.tagName;
      if (ts.isIdentifier(t) && /^[A-Z]/.test(t.text) && !elementType(t.text, open) && !/^(Routes|Route|Link|NavLink|Outlet|Suspense|Fragment|Controller)$/.test(t.text)) {
        const cf = componentFile(t, abs);
        if (cf && cf !== abs) comps.push({ name: t.text, file: cf, line: lineOf(n) });
      }
    }
    ts.forEachChild(n, visit);
  };
  visit(sf);
  for (const c of comps) {
    if (MODAL_NAME.test(c.name)) {
      const m = addScreen(c.file, null, 'MODAL', c.name);
      emit({ t: 'rel', from: screen.file, to: m.file, relType: 'MODAL', line: c.line });
      continue;
    }
    if (screens.has(path.resolve(c.file))) continue; // another page
    processComponent(screen, c.file, compPath.concat(c.name), depth + 1, visited);
  }
}

const done = new Set();
let progressed = true;
while (progressed) { // modals discovered while processing pages are processed too
  progressed = false;
  for (const [abs, s] of Array.from(screens.entries())) {
    if (done.has(abs)) continue;
    done.add(abs);
    progressed = true;
    processComponent(s, abs, [s.component], 0, new Set());
  }
}
for (const s of screens.values()) emit(s);
fs.closeSync(out);
process.stdout.write(`screens=${screens.size} files=${files.length}\n`);
