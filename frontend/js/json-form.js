/**
 * Form from a step's PARAM_SCHEMA_JSON (step4_gen_agent_design_plan 15.2): one row per flat path
 * (properties keyed "vo.a" / "items[0].name"), typed inputs, required mark, length counter, inline
 * checks, expression helper (${today} …), reserved-value marks, "generated value" reset and the UI
 * element binding (locator + candidate choice). Values are text only (no innerHTML).
 *
 * const f = JsonForm.create(container, { schema, value, origin, uiBinding, readOnly, onChange });
 * f.value()      → nested input map (omitted keys removed)
 * f.uiBinding()  → binding map with the chosen locators
 * f.errors()     → [{ path, message }]
 */
const JsonForm = (() => {
  const EXPRESSIONS = ['${today}', '${today+1d}', '${today-1d}', '${now}', '${uuid8}', '${seq}', '${capture.}'];
  const RESERVED = [/^900101-1000001$/, /^9999000000000000$/, /^99900000000000$/, /^010-0000-0000$/, /@example\.invalid$/, /^\$\{secret:/];
  const isExpr = (v) => typeof v === 'string' && /^\$\{[^}]+\}$/.test(v.trim());

  function el(tag, cls, text) {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    return e;
  }

  // ------------------------------------------------------------------ flat <-> nested (InputAssembler)

  function flatten(obj, prefix = '', out = {}) {
    if (obj == null) return out;
    if (Array.isArray(obj)) {
      obj.forEach((v, i) => flattenValue(v, prefix + '[' + i + ']', out));
      return out;
    }
    for (const [k, v] of Object.entries(obj)) flattenValue(v, prefix ? prefix + '.' + k : k, out);
    return out;
  }

  function flattenValue(v, path, out) {
    if (v != null && typeof v === 'object') {
      if ((Array.isArray(v) && v.length) || (!Array.isArray(v) && Object.keys(v).length)) flatten(v, path, out);
      else out[path] = v;
    } else out[path] = v;
  }

  function nest(flat) {
    const root = {};
    for (const [path, v] of Object.entries(flat)) {
      const parts = [];
      path.split('.').forEach((seg) => {
        const m = seg.match(/^([^[]*)((?:\[\d+\])*)$/);
        if (!m) return parts.push(seg);
        if (m[1]) parts.push(m[1]);
        (m[2].match(/\d+/g) || []).forEach((n) => parts.push(Number(n)));
      });
      let cur = root;
      parts.forEach((p, i) => {
        if (i === parts.length - 1) {
          cur[p] = v;
          return;
        }
        if (cur[p] == null) cur[p] = typeof parts[i + 1] === 'number' ? [] : {};
        cur = cur[p];
      });
    }
    return root;
  }

  // ------------------------------------------------------------------ checks

  function check(p, required, v) {
    if (v === undefined || v === null || v === '') return required ? '필수 값' : null;
    if (isExpr(v)) return null;
    const t = p.type;
    if (t === 'integer' && !(Number.isInteger(v) || /^-?\d+$/.test(String(v)))) return '정수가 아님';
    if (t === 'number' && isNaN(Number(v))) return '숫자가 아님';
    if (t === 'integer' || t === 'number') {
      const n = Number(v);
      if (p.minimum != null && n < p.minimum) return '최소 ' + p.minimum;
      if (p.maximum != null && n > p.maximum) return '최대 ' + p.maximum;
      return null;
    }
    const s = String(v);
    if (p.maxLength != null && s.length > p.maxLength) return '최대 ' + p.maxLength + '자 초과';
    if (p.minLength != null && s.length < p.minLength) return '최소 ' + p.minLength + '자';
    if (p.pattern) {
      try {
        if (!new RegExp('^(?:' + p.pattern + ')$').test(s)) return '형식 불일치 (' + p.pattern + ')';
      } catch (e) {
        /* Java-only pattern: not checked here */
      }
    }
    if (p.format === 'email' && !/^[^@\s]+@[^@\s]+$/.test(s)) return '이메일 형식 아님';
    return null;
  }

  function coerce(p, raw) {
    if (raw === '') return '';
    if (isExpr(raw)) return raw;
    if ((p.type === 'integer' || p.type === 'number') && raw.trim() !== '' && !isNaN(Number(raw))) return Number(raw);
    if (p.type === 'boolean') return raw === 'true' ? true : raw === 'false' ? false : raw;
    return raw;
  }

  let uid = 0;

  function create(container, opts) {
    const schema = opts.schema || {};
    const props = schema.properties || {};
    const required = new Set(schema.required || []);
    const flat = flatten(opts.value || {});
    const originFlat = opts.origin ? flatten(opts.origin) : null;
    const binding = JSON.parse(JSON.stringify(opts.uiBinding || {}));
    const omitted = new Set();
    const rows = {};
    const listId = 'jf-expr-' + ++uid;

    container.textContent = '';
    const dl = el('datalist');
    dl.id = listId;
    EXPRESSIONS.forEach((x) => dl.appendChild(Object.assign(el('option'), { value: x })));
    container.appendChild(dl);
    const form = el('div', 'jf');
    container.appendChild(form);

    // schema paths first, then input keys the schema does not know (kept, shown as free text)
    const paths = [...Object.keys(props)];
    for (const k of Object.keys(flat)) if (!props[k]) paths.push(k);
    if (!paths.length) form.appendChild(el('p', 'muted', '입력 파라미터 없음'));
    for (const path of paths) {
      if (!(path in flat)) omitted.add(path);
      form.appendChild(row(path, props[path] || { type: 'string', 'x-source': 'INPUT' }));
    }

    function row(path, p) {
      const r = el('div', 'jf-row');
      r.dataset.path = path;
      const label = el('div', 'jf-label');
      label.appendChild(document.createTextNode(p.title || path.split('.').pop()));
      if (required.has(path)) label.appendChild(el('span', 'req', '*'));
      label.appendChild(el('span', 'path', path + (p['x-id'] ? ' · ' + p['x-id'] : '') + (p['x-in'] ? ' · ' + p['x-in'] : '')));
      r.appendChild(label);

      const box = el('div', 'jf-input');
      let inp;
      const v = flat[path];
      if (p.type === 'boolean') {
        inp = el('select');
        [['', ''], ['true', 'true'], ['false', 'false']].forEach(([val, l]) => inp.appendChild(Object.assign(el('option', null, l), { value: val })));
        inp.value = v == null ? '' : String(v);
      } else {
        inp = el('input');
        inp.type = 'text';
        inp.setAttribute('list', listId);
        inp.value = v == null ? '' : typeof v === 'object' ? JSON.stringify(v) : String(v);
        if (p.maxLength) inp.placeholder = '최대 ' + p.maxLength + '자';
        if (p.type === 'integer' || p.type === 'number') inp.inputMode = 'decimal';
        if (p.type === 'date') inp.placeholder = 'yyyyMMdd 또는 ${today}';
      }
      inp.dataset.testid = 'jf-' + path;
      inp.readOnly = !!opts.readOnly;
      if (opts.readOnly && inp.tagName === 'SELECT') inp.disabled = true;
      box.appendChild(inp);
      const hint = el('div', 'jf-hint');
      box.appendChild(hint);
      r.appendChild(box);

      const side = el('div', 'jf-side');
      const omit = el('label', 'jf-omit');
      const omitBox = el('input');
      omitBox.type = 'checkbox';
      omitBox.checked = omitted.has(path);
      omitBox.disabled = !!opts.readOnly;
      omitBox.title = '키를 보내지 않음 (필수값 누락 예외 TC 등)';
      omit.append(omitBox, el('span', null, '생략'));
      side.appendChild(omit);
      const b = binding[path];
      if (b) {
        const cands = (b.candidates || []).map((c) => (typeof c === 'string' ? c : c.locator || c.value)).filter(Boolean);
        if (cands.length > 1 && !opts.readOnly) {
          const sel = el('select');
          sel.title = '화면 요소 locator';
          const all = [...new Set([b.locator, ...cands].filter(Boolean))];
          all.forEach((c) => sel.appendChild(Object.assign(el('option', null, c), { value: c })));
          sel.value = b.locator || all[0];
          sel.addEventListener('change', () => {
            b.locator = sel.value;
            opts.onChange && opts.onChange();
          });
          side.appendChild(sel);
        } else side.appendChild(el('span', 'bind', b.locator || b.elementKey || ''));
        side.title = '화면 바인딩 ' + JSON.stringify(b);
      }
      if (originFlat && !opts.readOnly) {
        const reset = el('button', 'btn-sm btn-sec', '↺');
        reset.type = 'button';
        reset.title = '생성값으로 되돌리기';
        reset.addEventListener('click', () => {
          const o = originFlat[path];
          if (o === undefined) omitBox.checked = true;
          else {
            omitBox.checked = false;
            inp.value = o == null ? '' : String(o);
          }
          update();
          opts.onChange && opts.onChange();
        });
        side.appendChild(reset);
      }
      r.appendChild(side);

      function update() {
        const isOmit = omitBox.checked;
        inp.disabled = isOmit || (opts.readOnly && inp.tagName === 'SELECT');
        if (isOmit) omitted.add(path);
        else omitted.delete(path);
        const val = isOmit ? undefined : coerce(p, inp.value);
        const msg = isOmit ? (required.has(path) ? '생략됨 (필수 — 누락 예외 확인용)' : null) : check(p, required.has(path), val);
        box.classList.toggle('bad', !!msg && !isOmit);
        hint.textContent = '';
        if (p.maxLength && !isOmit && !isExpr(inp.value)) {
          hint.appendChild(el('span', 'count' + (inp.value.length > p.maxLength ? ' over' : ''), inp.value.length + '/' + p.maxLength));
        }
        if (p.type && p.type !== 'string') hint.appendChild(el('span', null, p.type + (p.format ? ' · ' + p.format : '')));
        if (p['x-source']) hint.appendChild(el('span', null, p['x-source']));
        if (!isOmit && RESERVED.some((re) => re.test(String(inp.value)))) hint.appendChild(el('span', 'pii', '예약 값 (개인정보 대체)'));
        if (originFlat && !isOmit && originFlat[path] !== undefined && String(originFlat[path] ?? '') !== inp.value) {
          hint.appendChild(el('span', null, '생성값: ' + String(originFlat[path] ?? '')));
        }
        if (msg) hint.appendChild(el('span', 'msg', msg));
        rows[path] = { p, val, msg: isOmit ? null : msg, omit: isOmit };
      }
      inp.addEventListener('input', () => {
        update();
        opts.onChange && opts.onChange();
      });
      inp.addEventListener('change', () => {
        update();
        opts.onChange && opts.onChange();
      });
      omitBox.addEventListener('change', () => {
        update();
        opts.onChange && opts.onChange();
      });
      update();
      return r;
    }

    return {
      value() {
        const out = {};
        for (const [path, r] of Object.entries(rows)) if (!r.omit) out[path] = r.val === undefined ? '' : r.val;
        return nest(out);
      },
      uiBinding: () => binding,
      errors: () => Object.entries(rows).filter(([, r]) => r.msg).map(([path, r]) => ({ path, message: r.msg })),
    };
  }

  return { create, flatten, nest, check, isExpr };
})();
if (typeof module !== 'undefined' && module.exports) module.exports = JsonForm;
