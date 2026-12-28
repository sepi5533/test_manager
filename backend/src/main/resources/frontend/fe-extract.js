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
/** Every declaration of an identifier's symbol (a property of each value of a union type has one each). */
function declsOf(id) {
  let sym = checker.getSymbolAtLocation(id);
  if (!sym) return [];
  if (sym.flags & ts.SymbolFlags.Alias) { try { sym = checker.getAliasedSymbol(sym); } catch (e) { /* ignore */ } }
  return sym.declarations || [];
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
let projectFiles = null;
function componentFile(id, fromFile) {
  const d = declOf(id);
  // a parameter or destructured loop value (({ Page }) => <Page />) is not a component of the file it is declared in
  if (!d || ts.isParameter(d) || ts.isBindingElement(d)) return null;
  const f = path.resolve(d.getSourceFile().fileName);
  if (!projectFiles) projectFiles = new Set(files.map((x) => path.resolve(x)));
  if (f.includes(`${path.sep}node_modules${path.sep}`) || !projectFiles.has(f)) {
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

// ------------------------------------------------------------------ props callbacks
// <LegacyBusinessFrame onLogout={onLogout}> and, inside the frame, `const { onLogout } = props; onLogout()`: the
// call is followed into the function the parent passes. JSX usages are indexed once, by tag name.
let jsxIndex = null;
// files of the screen being processed (its page and the components reached so far): a prop is resolved by the
// parents among them, so a shared FilterBar's onSubmit is the one this screen passes, not every screen's
let screenFiles = null;
function jsxUsages(name) {
  if (!jsxIndex) {
    jsxIndex = new Map();
    for (const f of files) {
      const sf = sourceOf(f);
      if (!sf) continue;
      const v = (n) => {
        if ((ts.isJsxOpeningElement(n) || ts.isJsxSelfClosingElement(n)) && ts.isIdentifier(n.tagName)) {
          if (!jsxIndex.has(n.tagName.text)) jsxIndex.set(n.tagName.text, []);
          jsxIndex.get(n.tagName.text).push({ open: n, file: f, abs: path.resolve(f) });
        }
        ts.forEachChild(n, v);
      };
      v(sf);
    }
  }
  return jsxIndex.get(name) || [];
}
/** Component file of a JSX usage, cached on the usage. */
function usageFile(u) {
  if (u.comp === undefined) u.comp = componentFile(u.open.tagName, u.file);
  return u.comp;
}
/** Component and prop a parameter declaration stands for: ({ onLogout }) or (props) with props.onLogout. */
function propOf(d, accessName) {
  let prop = accessName || null;
  let param = d;
  if (d && ts.isBindingElement(d)) {
    prop = d.propertyName ? propName(d.propertyName) : d.name.getText();
    param = d.parent && d.parent.parent; // ObjectBindingPattern -> Parameter
  }
  if (!prop || !param || !ts.isParameter(param)) return null;
  const fn = param.parent;
  if (!fn || fn.parameters[0] !== param) return null;
  let name = null;
  if (ts.isFunctionDeclaration(fn) && fn.name) name = fn.name.text;
  else if ((ts.isArrowFunction(fn) || ts.isFunctionExpression(fn)) && fn.parent && ts.isVariableDeclaration(fn.parent) && ts.isIdentifier(fn.parent.name)) name = fn.parent.name.text;
  if (!name || !/^[A-Z]/.test(name)) return null;
  return { file: path.resolve(fn.getSourceFile().fileName), name, prop };
}
/**
 * Functions the parents pass for a prop (at most 5 usages): an inline arrow, a named function, or again a prop of
 * the parent (prop drilling, `depth` bounded).
 */
function propCallbacks(info, depth) {
  const out = [];
  if (!info || depth > 3) return out;
  const same = (u) => usageFile(u) === info.file;
  const usages = jsxUsages(info.name);
  const own = screenFiles ? usages.filter((u) => screenFiles.has(u.abs) && same(u)) : [];
  // the parents within this screen; else the only parent in the app (a frame rendered once by App)
  let parents = own;
  if (!own.length) {
    const all = [];
    for (const u of usages) if (same(u) && all.push(u) > 1) break;
    parents = all.length === 1 ? all : [];
  }
  for (const u of parents) {
    if (out.length >= 5) break;
    const a = u.open.attributes.properties.find((x) => ts.isJsxAttribute(x) && x.name.getText() === info.prop);
    const e = a && a.initializer && ts.isJsxExpression(a.initializer) ? a.initializer.expression : null;
    if (!e) continue;
    out.push(...callableBodies(e, depth + 1));
  }
  return out;
}
/** Function bodies an expression in call position stands for: a function, a named function, or a prop callback. */
function callableBodies(e, depth) {
  depth = depth || 0;
  if (!e) return [];
  if (ts.isArrowFunction(e) || ts.isFunctionExpression(e)) return [e];
  const id = ts.isIdentifier(e) ? e : ts.isPropertyAccessExpression(e) ? e.name : null;
  if (!id) return [];
  const d = declOf(id);
  const body = functionBody(d);
  if (body) return [body];
  if (ts.isIdentifier(e)) return propCallbacks(propOf(d), depth);
  // props.onLogout(): the object is the component's first parameter
  if (ts.isPropertyAccessExpression(e) && ts.isIdentifier(e.expression)) {
    const pd = declOf(e.expression);
    return pd && ts.isParameter(pd) ? propCallbacks(propOf(pd, e.name.text), depth) : [];
  }
  return [];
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
    // init.method ?? 'GET' with a method the caller passes but that cannot be told: not the default
    if (l === ANY && ts.isPropertyAccessExpression(n.left) && n.left.name.text === 'method') return ANY;
    return l.includes(ANY) || l === '' ? evalStr(n.right, bind, depth + 1) : l;
  }
  if (ts.isConditionalExpression(n)) {
    // view === 'list' ? '' : `/${view}` with view bound (a route loop): the branch the condition picks
    const decided = evalCond(n.condition, bind, depth);
    if (decided !== null) return evalStr(decided ? n.whenTrue : n.whenFalse, bind, depth + 1);
    // both branches known: an alternation the call emitter expands; else unknown
    const a = evalStr(n.whenTrue, bind, depth + 1);
    const b = evalStr(n.whenFalse, bind, depth + 1);
    if (a === b) return a;
    const plain = (x) => !x.includes('{') && !x.includes('|') && !x.includes('}');
    if (plain(a) && plain(b)) return '{' + a + '|' + b + '}';
    // queue === 'request' ? api : api + '/stages/' + queue: the start both share, then unknown
    let pre = '';
    while (pre.length < a.length && pre.length < b.length && a[pre.length] === b[pre.length]) pre += a[pre.length];
    pre = pre.replace(/\{[^}]*$/, ''); // never cut inside a {...}
    return pre.length > 1 && pre.startsWith('/') ? pre + ANY : ANY;
  }
  if (ts.isPropertyAccessExpression(n)) {
    // init.method inside a wrapper: the options object the caller passed
    if (n.name.text === 'method' && ts.isIdentifier(n.expression)) {
      const arg = argOf(n.expression, bind);
      if (arg) return methodValue(arg.node, arg.bind, depth + 1);
    }
    const t = n.getText();
    const m = t.match(/^import\.meta\.env\.(\w+)$/) || t.match(/^process\.env\.(\w+)$/);
    if (m) return env[m[1]] !== undefined ? env[m[1]] : ANY;
    // area.path where area = occurrenceAreas[kind]: the property is declared once per value of the object
    // ({ company: { path: '/x/company' }, other: { path: '/x/other' } }), so every declaration counts, not the first
    const ds = declsOf(n.name).filter((d) => ts.isPropertyAssignment(d));
    if (!ds.length) return ANY;
    const vals = [...new Set(ds.map((d) => evalStr(d.initializer, null, depth + 1)))];
    if (vals.length === 1) return vals[0];
    const plain = (x) => !x.includes('{') && !x.includes('|') && !x.includes('}');
    return vals.length <= MAX_ALTS && vals.every(plain) ? '{' + vals.join('|') + '}' : ANY;
  }
  if (ts.isElementAccessExpression(n)) {
    // paths[scope] with scope known (a loop over ['records', 'status']): the property of a const object literal
    const key = evalStr(n.argumentExpression, bind, depth + 1);
    const obj = constObject(n.expression);
    if (obj && key.includes(ANY)) {
      // paths[scope] with scope unknown: any of the object's string values, as an alternation
      const vals = [...new Set(obj.properties.filter((p) => ts.isPropertyAssignment(p)).map((p) => evalStr(p.initializer, null, depth + 1)))];
      const plain = (x) => !x.includes('{') && !x.includes('|') && !x.includes('}');
      return vals.length === 1 ? vals[0] : vals.length > 1 && vals.length <= MAX_ALTS && vals.every(plain) ? '{' + vals.join('|') + '}' : ANY;
    }
    const v = obj ? objProp(obj, key) : null;
    return v ? evalStr(v, null, depth + 1) : ANY;
  }
  if (ts.isCallExpression(n) && ts.isPropertyAccessExpression(n.expression) && !n.arguments.length && /^to(Upper|Lower)Case$/.test(n.expression.name.text)) {
    const v = evalStr(n.expression.expression, bind, depth + 1);
    return v.includes(ANY) ? ANY : n.expression.name.text === 'toUpperCase' ? v.toUpperCase() : v.toLowerCase();
  }
  if (ts.isCallExpression(n) && ts.isIdentifier(n.expression)) {
    // path helpers: regulationPath(scope) -> `/company-regulations/${scope}`, detailPath(id) -> root + '/' + id. The
    // returned expression with the parameters bound to the evaluated arguments: an expression arrow, or a body of
    // const declarations and one return (their consts are read through declOf with the same bindings)
    const fn = functionBody(declOf(n.expression));
    let ret = null;
    let rets = null;
    if (fn && fn.body && !ts.isBlock(fn.body)) ret = fn.body;
    else if (fn && fn.body) {
      const st = fn.body.statements;
      const last = st[st.length - 1];
      const plain = st.slice(0, -1).every((x) => ts.isVariableStatement(x) && (x.declarationList.flags & ts.NodeFlags.Const));
      if (last && ts.isReturnStatement(last) && last.expression && plain) ret = last.expression;
      else rets = returnsOf(fn.body);
    }
    if (!ret && !(rets && rets.length)) return ANY;
    const b = {};
    fn.parameters.forEach((p, i) => { if (ts.isIdentifier(p.name)) b[p.name.text] = i < n.arguments.length ? evalStr(n.arguments[i], bind, depth + 1) : ANY; });
    b[ARGS] = argsOf(fn, n, bind);
    if (ret) return evalStr(ret, b, depth + 1);
    // several returns (withMenuId: `return path` / `return `${path}${sep}${query}``): the same value, else the
    // common start of them all when one return is that start itself (a suffix added only sometimes) + {*}
    const vals = [...new Set(rets.map((r) => evalStr(r, b, depth + 1)))];
    if (vals.length === 1) return vals[0];
    let pre = vals[0];
    for (const v of vals) while (!v.startsWith(pre)) pre = pre.slice(0, -1);
    return pre && vals.includes(pre) ? (pre.endsWith(ANY) ? pre : pre + ANY) : ANY;
  }
  if (ts.isIdentifier(n)) {
    if (bind && Object.prototype.hasOwnProperty.call(bind, n.text)) return bind[n.text];
    const d = declOf(n);
    // a local const may use a bound loop variable (const path = paths[scope]): keep the bindings
    if (d && ts.isVariableDeclaration(d) && d.initializer && (d.parent.flags & ts.NodeFlags.Const)) return evalStr(d.initializer, bind, depth + 1);
    return ANY;
  }
  return ANY;
}

/** arguments of the call being followed, by parameter name: { node, bind } (symbol key, so evalStr never sees it) */
const ARGS = Symbol('arguments');
function argsOf(fn, call, bind) {
  const out = {};
  (fn.parameters || []).forEach((p, i) => {
    if (!ts.isIdentifier(p.name) || p.dotDotDotToken) return;
    const a = call.arguments[i];
    const absent = !a || (ts.isIdentifier(a) && a.text === 'undefined');
    out[p.name.text] = absent ? { node: p.initializer || null, bind: null } : { node: a, bind };
  });
  return out;
}
/** The argument a parameter of the function being followed stands for; null for any other identifier. */
function argOf(id, bind) {
  const args = bind && bind[ARGS];
  if (!args || !Object.prototype.hasOwnProperty.call(args, id.text)) return null;
  const d = declOf(id);
  return d && ts.isParameter(d) ? args[id.text] : null; // not a local of the same name
}
/** HTTP method of a request options object as written, '' when it has none (the default applies), ANY when it cannot be told. */
function methodValue(n, bind, depth) {
  depth = depth || 0;
  if (!n) return '';
  if (depth > 10) return ANY;
  if (ts.isParenthesizedExpression(n) || ts.isAsExpression(n) || ts.isNonNullExpression(n) || (ts.isSatisfiesExpression && ts.isSatisfiesExpression(n))) return methodValue(n.expression, bind, depth + 1);
  if (ts.isObjectLiteralExpression(n)) {
    let v = '';
    for (const p of n.properties) { // the last one wins
      if (ts.isSpreadAssignment(p)) v = methodValue(p.expression, bind, depth + 1) || v;
      else if (p.name && propName(p.name) === 'method') {
        if (ts.isPropertyAssignment(p)) v = ts.isIdentifier(p.initializer) && p.initializer.text === 'undefined' ? '' : evalStr(p.initializer, bind, depth + 1);
        else if (ts.isShorthandPropertyAssignment(p)) v = shorthandValue(p, bind, depth + 1);
        else v = ANY;
      }
    }
    return v;
  }
  if (ts.isConditionalExpression(n)) {
    const decided = evalCond(n.condition, bind, depth);
    if (decided !== null) return methodValue(decided ? n.whenTrue : n.whenFalse, bind, depth + 1);
    const a = methodValue(n.whenTrue, bind, depth + 1);
    return a === methodValue(n.whenFalse, bind, depth + 1) ? a : ANY;
  }
  if (ts.isIdentifier(n)) {
    if (n.text === 'undefined') return '';
    const arg = argOf(n, bind);
    if (arg) return methodValue(arg.node, arg.bind, depth + 1);
    const d = declOf(n);
    if (d && ts.isVariableDeclaration(d) && d.initializer && (d.parent.flags & ts.NodeFlags.Const)) return methodValue(d.initializer, bind, depth + 1);
  }
  if (ts.isCallExpression(n) && ts.isIdentifier(n.expression)) {
    // jsonOptions('POST', body): the object the helper returns
    const fn = functionBody(declOf(n.expression));
    const rets = !fn || !fn.body ? null : ts.isBlock(fn.body) ? returnsOf(fn.body) : [fn.body];
    if (rets && rets.length) {
      const b = {};
      fn.parameters.forEach((p, i) => { if (ts.isIdentifier(p.name)) b[p.name.text] = n.arguments[i] ? evalStr(n.arguments[i], bind, depth + 1) : p.initializer ? evalStr(p.initializer, null, depth + 1) : ANY; });
      b[ARGS] = argsOf(fn, n, bind);
      const vals = [...new Set(rets.map((r) => methodValue(r, b, depth + 1)))];
      return vals.length === 1 ? vals[0] : ANY;
    }
  }
  return hasNoMethod(n) ? '' : ANY;
}
/** { method } : the value of the variable of that name */
function shorthandValue(p, bind, depth) {
  if (bind && Object.prototype.hasOwnProperty.call(bind, p.name.text)) return bind[p.name.text];
  const sym = checker.getShorthandAssignmentValueSymbol(p);
  const d = sym && (sym.declarations || [])[0];
  return d && ts.isVariableDeclaration(d) && d.initializer && (d.parent.flags & ts.NodeFlags.Const) ? evalStr(d.initializer, bind, depth) : ANY;
}
/** The type is known and has no property `method` ({ signal }). */
function hasNoMethod(n) {
  try {
    const t = checker.getTypeAtLocation(n);
    return !!t && !(t.flags & (ts.TypeFlags.Any | ts.TypeFlags.Unknown | ts.TypeFlags.TypeParameter)) && !t.isUnion() && !t.getStringIndexType() && !t.getProperty('method');
  } catch (e) { return false; }
}

/** Return expressions of a function body, not those of nested functions; null when one returns nothing. */
function returnsOf(body) {
  const out = [];
  let bare = false;
  const v = (x) => {
    if (ts.isFunctionLike(x) || ts.isClassLike(x)) return;
    if (ts.isReturnStatement(x)) { if (x.expression) out.push(x.expression); else bare = true; }
    ts.forEachChild(x, v);
  };
  ts.forEachChild(body, v);
  return bare ? null : out;
}

/** Object literal a const identifier is declared with (`export const paths = { ... } as const`), else null. */
function constObject(n) {
  if (!n || !ts.isIdentifier(n)) return null;
  const d = declOf(n);
  let i = d && ts.isVariableDeclaration(d) && (d.parent.flags & ts.NodeFlags.Const) ? d.initializer : null;
  while (i && (ts.isAsExpression(i) || ts.isParenthesizedExpression(i) || ts.isSatisfiesExpression?.(i))) i = i.expression;
  return i && ts.isObjectLiteralExpression(i) ? i : null;
}

/**
 * String values of an array literal (`['new', 'edit'] as const`), of `Object.keys(constObject)` or of a const holding
 * either; null when any element is not a plain string.
 */
/**
 * a === 'x' / a !== 'x' (either side) with a evaluating to a known string (a bound loop variable): true / false; null when
 * not such a comparison or a side is unknown.
 */
function evalCond(c, bind, depth) {
  while (c && ts.isParenthesizedExpression(c)) c = c.expression;
  if (!c || !bind || !ts.isBinaryExpression(c)) return null;
  const k = c.operatorToken.kind;
  const eq = k === ts.SyntaxKind.EqualsEqualsEqualsToken || k === ts.SyntaxKind.EqualsEqualsToken;
  const ne = k === ts.SyntaxKind.ExclamationEqualsEqualsToken || k === ts.SyntaxKind.ExclamationEqualsToken;
  if (!eq && !ne) return null;
  const known = (x) => !x.includes(ANY) && !/[{}|]/.test(x);
  const l = evalStr(c.left, bind, (depth || 0) + 1);
  const r = evalStr(c.right, bind, (depth || 0) + 1);
  if (!known(l) || !known(r)) return null;
  return eq ? l === r : l !== r;
}
function stringArray(n, depth, bind) {
  depth = depth || 0;
  while (n && (ts.isAsExpression(n) || ts.isParenthesizedExpression(n))) n = n.expression;
  if (!n || depth > 5) return null;
  if (ts.isIdentifier(n)) {
    const d = declOf(n);
    return d && ts.isVariableDeclaration(d) && (d.parent.flags & ts.NodeFlags.Const) ? stringArray(d.initializer, depth + 1, bind) : null;
  }
  if (ts.isConditionalExpression(n)) {
    // scope === 'manage' ? ['list', 'new'] : ['list']: the branch the bound loop variable picks, else both
    const decided = evalCond(n.condition, bind, depth);
    if (decided !== null) return stringArray(decided ? n.whenTrue : n.whenFalse, depth + 1, bind);
    const a = stringArray(n.whenTrue, depth + 1, bind);
    const b = stringArray(n.whenFalse, depth + 1, bind);
    return a && b ? [...new Set(a.concat(b))] : null;
  }
  if (ts.isCallExpression(n) && n.expression.getText() === 'Object.keys' && n.arguments.length === 1) {
    const obj = constObject(n.arguments[0]);
    const keys = obj ? obj.properties.map((p) => (ts.isPropertyAssignment(p) || ts.isShorthandPropertyAssignment(p) ? propName(p.name) : null)) : null;
    return keys && keys.length && keys.every((k) => k !== null) ? keys : null;
  }
  if (!ts.isArrayLiteralExpression(n) || !n.elements.length) return null;
  const out = n.elements.map((e) => (ts.isStringLiteral(e) || ts.isNoSubstitutionTemplateLiteral(e) ? e.text : null));
  return out.every((x) => x !== null) ? out : null;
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
  // seen holds the functions on the current path only (recursion guard): a function called twice from one handler
  // (request(dup-check) then request(create)) is followed each time with its own arguments
  if (!fn || depth > MAX_DEPTH || seen.has(fn)) return found;
  seen.add(fn);
  try {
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
              (body.parameters || []).forEach((p, i) => { if (ts.isIdentifier(p.name) && n.arguments[i]) b[p.name.text] = evalStr(n.arguments[i], bind); else if (ts.isIdentifier(p.name) && p.initializer) b[p.name.text] = evalStr(p.initializer); });
              b[ARGS] = argsOf(body, n, bind);
              const sub = callsFrom(body, b, chain.concat(name), depth + 1, seen);
              const wrapper = body.getSourceFile() !== fn.getSourceFile() ? name : null;
              sub.forEach((s) => { if (wrapper && !s.call.wrapper) { s.call.wrapper = wrapper; s.call.callType = s.call.callType === 'AXIOS' || s.call.callType === 'FETCH' ? 'WRAPPER' : s.call.callType; if (!s.call.params.length) s.call.params = n.arguments.length ? paramsOf(n.arguments[n.arguments.length - 1], bind) : []; } });
              found.push(...sub);
            } else if (!body && decl && (ts.isBindingElement(decl) || ts.isParameter(decl) || ts.isPropertyAccessExpression(target))) {
              // onLogout() / props.onLogout(): the functions the parents pass for that prop
              for (const cb of callableBodies(target)) found.push(...callsFrom(cb, null, chain.concat(name), depth + 1, seen));
            }
          }
        }
      }
      ts.forEachChild(n, visit);
    };
    visit(fn.body || fn);
  } finally {
    seen.delete(fn);
  }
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
    return mk('AXIOS', httpMethod(cfg, bind), objProp(cfg, 'url'), joinUrl(axiosBase(e.expression), evalStr(objProp(cfg, 'url'), bind)), objProp(cfg, 'data') || objProp(cfg, 'params'), bind, n);
  }
  if (ts.isIdentifier(e) && e.text === 'axios' && a.length && ts.isObjectLiteralExpression(a[0])) {
    return mk('AXIOS', httpMethod(a[0], bind), objProp(a[0], 'url'), evalStr(objProp(a[0], 'url'), bind), objProp(a[0], 'data') || objProp(a[0], 'params'), bind, n);
  }
  if (ts.isIdentifier(e) && e.text === 'fetch' && a.length) {
    const init = a[1];
    return mk('FETCH', httpMethod(init, bind), a[0], evalStr(a[0], bind), init ? objProp(init, 'body') : null, bind, n);
  }
  return null;
}
/** HTTP method of a call with these options; GET when they name none. */
function httpMethod(options, bind) { return (methodValue(options, bind) || 'GET').toUpperCase(); }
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
    s = { t: 'screen', file: rel(key), component: component || path.basename(key).replace(/\.\w+$/, ''), route: route || null, routes: route ? [route] : [], kind: kind || 'PAGE' };
    screens.set(key, s);
  } else if (route) {
    // one component on several routes (<AdminPage area="menus"/> on /admin/menus, /admin/codes ...): keep them all
    if (!s.route) s.route = route;
    if (!s.routes.includes(route)) s.routes.push(route);
  }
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
  // element={user ? <Page /> : <Navigate to="/login" />} / {user && <Page />}: the page, not the redirect
  if (ts.isConditionalExpression(n)) {
    const a = jsxTagOf(n.whenTrue);
    const b = jsxTagOf(n.whenFalse);
    const redirect = (t) => t && /^(Navigate|Redirect)$/.test(t.getText());
    return a && !redirect(a) ? a : b && !redirect(b) ? b : null;
  }
  if (ts.isBinaryExpression(n) && n.operatorToken.kind === ts.SyntaxKind.AmpersandAmpersandToken) return jsxTagOf(n.right);
  return null;
}
/**
 * Route path of a `path` value: a literal, or a constant expression (path={paths.reports},
 * path={`${paths.reports}/${mode}`} inside a loop over ['new', 'edit']). Null when it cannot be evaluated.
 */
function routePathOf(n, bind) {
  if (!n) return null;
  if (ts.isJsxExpression(n)) n = n.expression;
  if (!n) return null;
  const v = evalStr(n, bind);
  return v.includes(ANY) || /[{}|]/.test(v) ? null : v;
}
/** components a route loop binds: `([path, Page]) => <Route element={<Page />} />` (symbol key, so evalStr never sees it) */
const COMP = Symbol('components');
/** elements of a constant array literal (a const, `as const`, `satisfies`); null otherwise */
function constElements(n, depth) {
  depth = depth || 0;
  while (n && (ts.isAsExpression(n) || ts.isParenthesizedExpression(n) || (ts.isSatisfiesExpression && ts.isSatisfiesExpression(n)))) n = n.expression;
  if (!n || depth > 5) return null;
  if (ts.isIdentifier(n)) {
    const d = declOf(n);
    return d && ts.isVariableDeclaration(d) && (d.parent.flags & ts.NodeFlags.Const) ? constElements(d.initializer, depth + 1) : null;
  }
  return ts.isArrayLiteralExpression(n) ? n.elements : null;
}
/**
 * `['a', 'b'].map((x) => ...)` / `.flatMap`: the callback body once per value with x bound. Also tables of routes:
 * `[['/a', PageA], ['/b', PageB]].map(([path, Page]) => ...)` and `[{ path, Page, Editor }].flatMap(({ path, Page }) => ...)`,
 * the strings bound like x and the components under COMP. Null when not such a loop.
 */
function stringLoop(n, bind) {
  if (!ts.isCallExpression(n) || !ts.isPropertyAccessExpression(n.expression) || !/^(map|flatMap|forEach)$/.test(n.expression.name.text)) return null;
  const fn = n.arguments[0];
  if (!fn || !(ts.isArrowFunction(fn) || ts.isFunctionExpression(fn)) || !fn.parameters.length) return null;
  const p0 = fn.parameters[0].name;
  if (ts.isIdentifier(p0)) {
    const values = stringArray(n.expression.expression, 0, bind);
    return values ? { binds: values.map((v) => ({ [p0.text]: v })), body: fn.body } : null;
  }
  if (!ts.isArrayBindingPattern(p0) && !ts.isObjectBindingPattern(p0)) return null;
  const items = constElements(n.expression.expression);
  if (!items || !items.length) return null;
  const binds = [];
  for (const item of items) {
    const b = { [COMP]: {} };
    p0.elements.forEach((e, i) => {
      if (!ts.isBindingElement(e) || !ts.isIdentifier(e.name)) return;
      let v = null;
      if (ts.isArrayBindingPattern(p0) && ts.isArrayLiteralExpression(item)) v = item.elements[i];
      else if (ts.isObjectBindingPattern(p0) && ts.isObjectLiteralExpression(item)) {
        const key = e.propertyName ? propName(e.propertyName) : e.name.text;
        const prop = item.properties.find((q) => (ts.isPropertyAssignment(q) || ts.isShorthandPropertyAssignment(q)) && propName(q.name) === key);
        v = prop ? (ts.isPropertyAssignment(prop) ? prop.initializer : prop.name) : null;
      }
      if (!v) return;
      if (ts.isIdentifier(v) && /^[A-Z]/.test(v.text)) b[COMP][e.name.text] = v;
      else {
        const str = evalStr(v, bind);
        if (!str.includes(ANY)) b[e.name.text] = str;
      }
    });
    binds.push(b);
  }
  return { binds, body: fn.body };
}
/** file of a component tag, through the components a route loop bound (`<Page />` of `([path, Page]) => ...`) */
function boundComponentFile(t, fromFile, bind) {
  const alias = bind && bind[COMP] && bind[COMP][t.text];
  return componentFile(alias || t, fromFile);
}
function routeObjects(arr, parentRoute, parentFile, fromFile) {
  if (!arr || !ts.isArrayLiteralExpression(arr)) return;
  for (const el of arr.elements) {
    if (!ts.isObjectLiteralExpression(el)) continue;
    const p = objProp(el, 'path');
    const isIndex = objProp(el, 'index');
    const route = joinRoute(parentRoute, (p && routePathOf(p)) || '');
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
function routeJsx(node, parentRoute, parentFile, fromFile, bind) {
  const visitKids = (kids) => kids.forEach((k) => routeJsx(k, parentRoute, parentFile, fromFile, bind));
  const loop = stringLoop(node, bind);
  if (loop) {
    // [...].map((mode) => <Route path={`${paths.reports}/${mode}`} .../>): one route per value
    for (const lb of loop.binds) {
      const nb = Object.assign({}, bind, lb);
      nb[COMP] = Object.assign({}, bind && bind[COMP], lb[COMP]);
      routeJsx(loop.body, parentRoute, parentFile, fromFile, nb);
    }
    return;
  }
  if (ts.isJsxElement(node) || ts.isJsxSelfClosingElement(node)) {
    const open = ts.isJsxElement(node) ? node.openingElement : node;
    const tag = open.tagName.getText();
    if (tag === 'Route') {
      const attr = (k) => open.attributes.properties.find((a) => ts.isJsxAttribute(a) && a.name.getText() === k);
      const pa = attr('path');
      const raw = pa ? routePathOf(pa.initializer, bind) : '';
      // a path the extractor cannot evaluate gives no route (never the parent's or "/")
      const route = raw === null ? null : joinRoute(parentRoute, raw);
      const ea = attr('element') || attr('component') || attr('Component');
      let file = null;
      if (ea && ea.initializer && ts.isJsxExpression(ea.initializer)) {
        let t = jsxTagOf(ea.initializer.expression);
        // element={page} where `const page = principal ? <Requests /> : <Navigate .../>`: the JSX the local const holds
        if (!t && ea.initializer.expression && ts.isIdentifier(ea.initializer.expression)) {
          const d = declOf(ea.initializer.expression);
          if (d && ts.isVariableDeclaration(d) && d.initializer && d.getSourceFile() === node.getSourceFile()) t = jsxTagOf(d.initializer);
        }
        if (t && ts.isIdentifier(t)) file = boundComponentFile(t, fromFile, bind);
        // element={Page} / component={Page}; a lower-case local (const page = ...) is never a component of its own
        else if (ea.initializer.expression && ts.isIdentifier(ea.initializer.expression) && /^[A-Z]/.test(ea.initializer.expression.text)) file = boundComponentFile(ea.initializer.expression, fromFile, bind);
      }
      const s = file && (pa || attr('index')) ? addScreen(file, route) : null;
      if (s && parentFile) emit({ t: 'rel', from: rel(parentFile), to: s.file, relType: 'CHILD_ROUTE', line: lineOf(node) });
      if (ts.isJsxElement(node)) node.children.forEach((k) => routeJsx(k, route || parentRoute, file || parentFile, fromFile, bind));
      return;
    }
    if (ts.isJsxElement(node)) visitKids(node.children);
    return;
  }
  ts.forEachChild(node, (k) => routeJsx(k, parentRoute, parentFile, fromFile, bind));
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
    // <LegacyBusinessFrame>{routes}</LegacyBusinessFrame> / <AppLayout><Routes>...</Routes></AppLayout>: a frame around
    // every page (header, menu, logout button) becomes a LAYOUT screen of its own
    if (ts.isJsxElement(n) && ts.isIdentifier(n.openingElement.tagName) && /^[A-Z]/.test(n.openingElement.tagName.text)
        && !/^(Routes|Route|Suspense|Fragment|StrictMode|BrowserRouter|HashRouter|MemoryRouter|RouterProvider)$/.test(n.openingElement.tagName.text)
        && n.children.some((k) => holdsRoutes(k, 0))) {
      const lf = componentFile(n.openingElement.tagName, f);
      if (lf && lf !== path.resolve(f)) addScreen(lf, null, 'LAYOUT', n.openingElement.tagName.text);
    }
    if ((ts.isJsxElement(n)) && n.openingElement.tagName.getText() === 'Routes') { routeJsx(n, '', null, f); return; }
    // [...].map((mode) => <Route .../>) outside <Routes>: evaluated once per value with the loop variable bound
    if (stringLoop(n)) { routeJsx(n, '', null, f); return; }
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

/** Whether a JSX child is or holds <Routes>: directly, wrapped, or a const it names (`const routes = (<Routes>...)`). */
function holdsRoutes(n, depth) {
  if (!n || depth > 3) return false;
  if (ts.isJsxExpression(n)) {
    const e = n.expression;
    if (e && ts.isIdentifier(e)) {
      const d = declOf(e);
      return !!(d && ts.isVariableDeclaration(d) && d.initializer && holdsRoutes(d.initializer, depth + 1));
    }
    return holdsRoutes(e, depth + 1);
  }
  let found = false;
  const v = (k) => {
    if (found) return;
    if ((ts.isJsxElement(k) || ts.isJsxSelfClosingElement(k)) && (ts.isJsxElement(k) ? k.openingElement : k).tagName.getText() === 'Routes') { found = true; return; }
    ts.forEachChild(k, v);
  };
  v(n);
  return found;
}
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

const REACT_HOOKS = new Set(['useState', 'useReducer', 'useRef', 'useMemo', 'useCallback', 'useContext', 'useEffect',
  'useLayoutEffect', 'useInsertionEffect', 'useImperativeHandle', 'useTransition', 'useDeferredValue', 'useId', 'useSyncExternalStore',
  'useQuery', 'useSuspenseQuery', 'useQueries', 'useMutation', 'useForm', 'useNavigate', 'useParams', 'useSearchParams', 'useLocation']);

// one API call of a screen: wrapper calls all sit on the wrapper's line (request() in http.ts), so the URL tells them apart
const callKey = (c) => c.file + ':' + c.line + ':' + (c.method || '') + ':' + (c.url || c.urlExpr || '');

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
        calls.forEach((c) => handled.add(callKey(c.call)));
      }
    }
    // a project hook given callbacks it runs itself: useListPage({ load: (q, search) => request(...) }),
    // useFetch(() => getX(id)). Its calls belong to the screen as loads; the hook decides when to run them.
    if (ts.isCallExpression(n) && ts.isIdentifier(n.expression) && /^use[A-Z]/.test(n.expression.text)
        && !REACT_HOOKS.has(n.expression.text) && n.arguments.length) {
      const hook = n.expression.text;
      const fns = [];
      const fnOf = (x) => {
        if (!x) return null;
        if (ts.isArrowFunction(x) || ts.isFunctionExpression(x)) return x;
        if (ts.isIdentifier(x)) { const b = functionBody(declOf(x)); return b && (ts.isArrowFunction(b) || ts.isFunctionExpression(b) || ts.isFunctionDeclaration(b)) ? b : null; }
        return null;
      };
      for (const arg of n.arguments) {
        if (ts.isObjectLiteralExpression(arg)) {
          for (const p of arg.properties) {
            const name = p.name && p.name.getText();
            const fn = ts.isPropertyAssignment(p) ? fnOf(p.initializer) : ts.isShorthandPropertyAssignment(p) ? fnOf(p.name)
              : ts.isMethodDeclaration(p) ? p : null;
            if (fn) fns.push([hook + '.' + name, fn]);
          }
        } else if (fnOf(arg)) fns.push([hook, fnOf(arg)]);
      }
      for (const [name, fn] of fns) {
        const calls = callsFrom(fn, null, [name], 0, new Set()).filter((c) => !handled.has(callKey(c.call)));
        if (!calls.length) continue;
        const key = `E${++eventSeq}`;
        emit({ t: 'event', screen: screen.file, key, element: null, eventType: 'LOAD', bindType: 'HOOK', handler: name, file: rel(abs), line: lineOf(n), chain: [name] });
        calls.forEach((c) => emit(Object.assign({ t: 'call', screen: screen.file, event: key, load: true }, c.call, { chain: c.chain })));
        calls.forEach((c) => handled.add(callKey(c.call)));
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
        // onClick={onLogout} with onLogout a prop: the functions the parents pass for it
        if (!fn && (ts.isIdentifier(expr) || ts.isPropertyAccessExpression(expr))) fn = callableBodies(expr)[0] || null;
        const calls = fn ? callsFrom(fn, null, [handlerName], 0, new Set()) : [];
        emit({ t: 'event', screen: screen.file, key, element: type ? elKey : null, eventType: ev, bindType: 'JSX_PROP', handler: handlerName, file: rel(abs), line: lineOf(a), chain: calls.length ? calls[0].chain : [handlerName] });
        calls.forEach((c) => { emit(Object.assign({ t: 'call', screen: screen.file, event: key, load: false }, c.call, { chain: c.chain })); handled.add(callKey(c.call)); });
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

// ------------------------------------------------------------------ screen files
// The project files a screen uses, for the change impact (a changed file -> the screens to check again): the entry
// file, the components rendered (followed above) and what those import (hooks, API modules, utilities, styles).
const importCache = new Map();
function importsOf(abs) {
  if (importCache.has(abs)) return importCache.get(abs);
  const found = [];
  const sf = sourceOf(abs);
  if (sf) {
    const add = (spec) => {
      const r = resolveModule(abs, spec);
      if (r && !r.includes(`${path.sep}node_modules${path.sep}`) && r.startsWith(ROOT)) found.push(r);
    };
    const v = (n) => {
      if ((ts.isImportDeclaration(n) || ts.isExportDeclaration(n)) && n.moduleSpecifier && ts.isStringLiteral(n.moduleSpecifier)) add(n.moduleSpecifier.text);
      else if (ts.isCallExpression(n) && n.expression.kind === ts.SyntaxKind.ImportKeyword && n.arguments.length && ts.isStringLiteral(n.arguments[0])) add(n.arguments[0].text);
      ts.forEachChild(n, v);
    };
    v(sf);
  }
  importCache.set(abs, found);
  return found;
}
const MAX_SCREEN_FILES = 400;
function emitScreenFiles(s, entry, components) {
  const roles = new Map(); // abs -> {role, depth}
  roles.set(entry, { role: 'ENTRY', depth: 0 });
  for (const c of components) if (!roles.has(c)) roles.set(c, { role: 'COMPONENT', depth: 1 });
  let frontier = [...roles.keys()];
  for (let d = 1; frontier.length && roles.size < MAX_SCREEN_FILES; d++) {
    const next = [];
    for (const f of frontier) {
      for (const i of importsOf(f)) {
        if (roles.has(i) || (screens.has(i) && i !== entry)) continue; // another page is not part of this one
        if (roles.size >= MAX_SCREEN_FILES) break;
        roles.set(i, { role: 'IMPORT', depth: d });
        next.push(i);
      }
    }
    frontier = next;
  }
  emit({ t: 'screenFile', screen: s.file, files: [...roles.entries()].map(([f, r]) => ({ file: rel(f), role: r.role, depth: r.depth })) });
}

const done = new Set();
let progressed = true;
while (progressed) { // modals discovered while processing pages are processed too
  progressed = false;
  for (const [abs, s] of Array.from(screens.entries())) {
    if (done.has(abs)) continue;
    done.add(abs);
    progressed = true;
    const visited = new Set();
    screenFiles = visited;
    processComponent(s, abs, [s.component], 0, visited);
    screenFiles = null;
    emitScreenFiles(s, path.resolve(abs), visited);
  }
}
// ------------------------------------------------------------------ URL strings
// Every string the sources build that looks like a path (/api/v1/x/export?..., `${api}/download`), wherever it is
// used: a link href, window.open, a helper returning a URL. Not a call of a screen; the screen link judgement uses
// them only so that an endpoint some source still names is never guessed unused.
{
  const seen = new Set();
  const isStr = (n) => ts.isStringLiteral(n) || ts.isNoSubstitutionTemplateLiteral(n) || ts.isTemplateExpression(n)
    || (ts.isBinaryExpression(n) && n.operatorToken.kind === ts.SyntaxKind.PlusToken);
  for (const f of files) {
    const sf = sourceOf(f);
    if (!sf) continue;
    const v = (n) => {
      if (ts.isImportDeclaration(n) || ts.isExportDeclaration(n)) return;
      // exportUrl(paths.records, params): what a URL helper returns for these arguments (a call of a project function)
      const helper = ts.isCallExpression(n) && ts.isIdentifier(n.expression) && /^[a-z]/.test(n.expression.text) && n.arguments.length > 0;
      const top = (isStr(n) || helper) && !(n.parent && ts.isBinaryExpression(n.parent) && n.parent.operatorToken.kind === ts.SyntaxKind.PlusToken);
      if (top) {
        let val = null;
        try { val = evalStr(n); } catch (e) { val = null; }
        for (const u of expandAlts(val)) {
          // a path with at least one fixed word: "/x", "{*}/x"; not plain text, not a lone "/" or "{*}"
          if (typeof u !== 'string' || !/^(\/|\{\*\}\/)/.test(u) || /\s/.test(u)) continue;
          const p = u.replace(/[?#].*$/, '');
          if (p.replace(/\{\*\}/g, '').replace(/\//g, '').length < 3 || seen.has(p)) continue;
          seen.add(p);
          emit({ t: 'urlref', url: p, file: rel(f), line: lineOf(n) });
        }
      }
      ts.forEachChild(n, v);
    };
    v(sf);
  }
}

for (const s of screens.values()) emit(s);
fs.closeSync(out);
process.stdout.write(`screens=${screens.size} files=${files.length}\n`);
