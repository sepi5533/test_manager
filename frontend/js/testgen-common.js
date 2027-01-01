/**
 * Shared helpers of the step-4 pages (step4_gen_agent_design_plan 15장): DOM helpers (text only, no
 * innerHTML), the project selector, modal dialogs, badges and ProblemDetail display.
 */
const Tg = (() => {
  const $ = (id) => document.getElementById(id);

  /** Element with an optional class and text content (never HTML). */
  function el(tag, cls, text) {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    return e;
  }

  function button(label, cls, onClick, testid) {
    const b = el('button', cls, label);
    b.type = 'button';
    if (testid) b.dataset.testid = testid;
    if (onClick) b.addEventListener('click', onClick);
    return b;
  }

  const dt = (s) => (s ? String(s).replace('T', ' ').slice(0, 16) : '');

  const STATUS = { DRAFT: ['편집 중', 'b-draft'], READY: ['확정', 'b-confirmed'], RETIRED: ['폐기', 'b-none'] };
  const TYPE = { NORMAL: '정상', ALTERNATE: '대안', EXCEPTION: '예외', BOUNDARY: '경계' };
  const EXPECT = { REFLECTED: '반영됨', NOT_REFLECTED: '반영 안 됨', ERROR_LOGGED: '오류 기록' };
  const SOURCE = { RULE: ['규칙', 'b-none'], AI: ['AI', 'b-ai'], USER: ['사람', 'b-new'] };

  function badge(map, value) {
    const [label, cls] = map[value] || [value || '-', 'b-none'];
    return el('span', 'badge ' + cls, label);
  }

  // ---------------------------------------------------------------- project

  const projectKey = 'TM_PROJECT';
  const project = () => new URLSearchParams(location.hash.slice(1)).get('project') || localStorage.getItem(projectKey) || '';

  /** Label of a system: "name (code)", or the code when the name is the code. */
  const systemLabel = (s) => (s.systemName && s.systemName !== s.systemCode ? s.systemName + ' (' + s.systemCode + ')' : s.systemCode);

  /**
   * Fills a select with the registered systems (system master, the project code is the system code); falls back to
   * the project codes of completed analysis runs. Keeps the choice in localStorage.
   */
  async function fillProjects(sel, onChange) {
    let items = [];
    let fromSystems = false;
    try {
      const r = await Api.get('/api/v1/systems');
      items = (r.systems || []).map((s) => [s.systemCode, systemLabel(s)]);
      fromSystems = items.length > 0;
    } catch (e) {
      /* system master unavailable: RUN project codes below */
    }
    if (!items.length) {
      try {
        const page = await Api.get('/api/v1/runs?status=COMPLETED&size=100');
        items = [...new Set((page.content || []).map((r) => r.projectCode).filter(Boolean))].map((c) => [c, c]);
      } catch (e) {
        /* list stays empty */
      }
    }
    let cur = project();
    if (cur && !items.some(([c]) => c === cur)) {
      if (fromSystems) {
        // a remembered (or linked #project=) code whose system was deleted: forget it and take a registered one
        localStorage.removeItem(projectKey);
        const h = new URLSearchParams(location.hash.slice(1));
        if (h.get('project') === cur) {
          h.delete('project');
          history.replaceState(null, '', '#' + h.toString());
        }
        cur = items.length ? items[0][0] : '';
      } else {
        items.unshift([cur, cur]);
      }
    }
    sel.textContent = '';
    for (const [c, label] of items) sel.appendChild(Object.assign(el('option', null, label), { value: c }));
    if (!items.length) sel.appendChild(Object.assign(el('option', null, '프로젝트 없음'), { value: '' }));
    if (cur) sel.value = cur;
    if (sel.value) localStorage.setItem(projectKey, sel.value);
    sel.addEventListener('change', () => {
      localStorage.setItem(projectKey, sel.value);
      onChange && onChange(sel.value);
    });
    return sel.value;
  }

  const systemCache = new Map();

  /**
   * System detail of a project code (baseline RUNs, default environment, scope), cached per page; null when the code
   * is not a registered system or the request fails.
   */
  function systemInfo(code, reload) {
    if (!code) return Promise.resolve(null);
    if (reload || !systemCache.has(code)) {
      systemCache.set(code, Api.get('/api/v1/systems/' + encodeURIComponent(code)).catch(() => null));
    }
    return systemCache.get(code);
  }

  // ---------------------------------------------------------------- analysis RUN of the test menus

  const runKey = (code) => 'tm.analysisRun.' + code;
  const runCache = new Map();

  /** Completed backend / full analysis RUNs of a project, newest first (cached per page). */
  function analysisRuns(code) {
    if (!code) return Promise.resolve([]);
    if (!runCache.has(code)) {
      runCache.set(code, Api.get('/api/v1/runs?status=COMPLETED&size=100')
        .then((page) => (page.content || []).filter((r) => r.projectCode === code && r.sourceKind !== 'FRONTEND'))
        .catch(() => []));
    }
    return runCache.get(code);
  }

  /** Remembers the analysis RUN the user works on, shared by the flow list and every test menu. */
  function rememberRun(code, runId) {
    if (code) localStorage.setItem(runKey(code), runId == null ? '' : String(runId));
  }

  /**
   * Fills the "분석 RUN" select of a test menu: '' = 전체 RUN, else one RUN. Starts from want, else the RUN last chosen in
   * any menu, else the system's baseline backend RUN, else the newest. Returns the chosen value ('' or a RUN id).
   */
  async function fillRuns(sel, code, onChange, want) {
    const [runs, sys] = await Promise.all([analysisRuns(code), systemInfo(code)]);
    const base = sys && sys.baseBeRunId;
    sel.textContent = '';
    sel.appendChild(Object.assign(el('option', null, '전체 RUN'), { value: '' }));
    for (const r of runs) {
      const label = '#' + r.runId + ' · ' + (r.sourceKind || '') + ' · ' + String(r.createdAt || '').replace('T', ' ').slice(0, 16)
        + (r.runId === base ? ' · 기준' : '');
      sel.appendChild(Object.assign(el('option', null, label), { value: String(r.runId) }));
    }
    const ok = (v) => v === '' || runs.some((r) => String(r.runId) === v);
    let cur = want != null && ok(String(want)) ? String(want) : localStorage.getItem(runKey(code));
    if (cur == null || !ok(cur)) cur = runs.some((r) => r.runId === base) ? String(base) : runs.length ? String(runs[0].runId) : '';
    sel.value = cur;
    sel.dataset.code = code || '';
    rememberRun(code, cur);
    if (!sel.dataset.bound) {
      sel.dataset.bound = '1';
      sel.addEventListener('change', () => {
        rememberRun(sel.dataset.code, sel.value);
        onChange && onChange(sel.value);
      });
    }
    return sel.value;
  }

  // ---------------------------------------------------------------- business modules (AI work by module)

  /** Business modules of a system (TB_SYS_MODULE); [] when none or on error. */
  async function modules(code) {
    if (!code) return [];
    try {
      return (await Api.get('/api/v1/systems/' + encodeURIComponent(code) + '/modules')) || [];
    } catch (e) {
      return [];
    }
  }

  /** Fills a list filter select: '' = 전체, module codes, _NONE = 모듈 없음. Disabled when the system has no modules. */
  async function fillModules(sel, code, want) {
    const cur = want != null ? want : sel.value;
    const mods = await modules(code);
    sel.textContent = '';
    sel.appendChild(Object.assign(el('option', null, mods.length ? '전체' : '(등록된 모듈 없음)'), { value: '' }));
    for (const m of mods) {
      sel.appendChild(Object.assign(el('option', null, m.moduleCode + (m.moduleName && m.moduleName !== m.moduleCode ? ' · ' + m.moduleName : '')),
        { value: m.moduleCode }));
    }
    if (mods.length) sel.appendChild(Object.assign(el('option', null, '(어느 모듈에도 속하지 않음)'), { value: '_NONE' }));
    sel.disabled = !mods.length;
    sel.value = [...sel.options].some((o) => o.value === cur) ? cur : '';
    return mods;
  }

  /**
   * Module checklist of a dialog. rows: [{moduleCode, moduleName, inScope, ...counts}] from …/modules/run-flows or
   * …/modules/confirmed-flows; cols: [[header, row => value]], the first being the count that makes a row selectable.
   * checkedFn(row) gives the initial check. values() returns the checked module codes.
   */
  function moduleChecklist(rows, cols, checkedFn, opts) {
    const o = opts || {};
    const box = el('div', 'tg-modlist');
    const t = el('table', 'tg-modgrid');
    const h = el('tr');
    const all = Object.assign(el('input'), { type: 'checkbox' });
    const th = el('th');
    th.appendChild(all);
    h.appendChild(th);
    [o.title || '업무 모듈'].concat(cols.map((c) => c[0])).forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    const checks = [];
    for (const r of rows) {
      const tr = el('tr');
      const c = Object.assign(el('input'), { type: 'checkbox' });
      c.disabled = o.enabled ? !o.enabled(r) : !Number(cols[0][1](r));
      c.checked = !c.disabled && !!(checkedFn && checkedFn(r));
      c.dataset.testid = 'tg-mod-' + r.moduleCode;
      checks.push([c, r]);
      const td = el('td');
      td.appendChild(c);
      tr.appendChild(td);
      const name = o.name ? o.name(r) : r.moduleCode === '_NONE' ? r.moduleName
        : r.moduleCode + (r.moduleName && r.moduleName !== r.moduleCode ? ' · ' + r.moduleName : '');
      tr.appendChild(el('td', r.inScope === false ? 'muted' : null, name + (r.inScope === false ? ' (범위 밖)' : '')));
      cols.forEach((col) => tr.appendChild(el('td', null, String(col[1](r)))));
      t.appendChild(tr);
    }
    all.addEventListener('change', () => checks.forEach(([c]) => { if (!c.disabled) c.checked = all.checked; }));
    box.appendChild(t);
    return { box, values: () => checks.filter(([c]) => c.checked && !c.disabled).map(([, r]) => r.moduleCode),
      rows: () => checks.filter(([c]) => c.checked && !c.disabled).map(([, r]) => r) };
  }

  // ---------------------------------------------------------------- dialogs

  /** Dialog element with title / body / actions parts; the shared one keeps its ids (other screens close it by id). */
  function newDialogEl(shared) {
    const d = el('dialog', 'uf-dialog tg-dlg');
    if (shared) d.id = 'tg-dlg';
    d.dataset.testid = shared ? 'tg-dialog' : 'tg-dialog-nested';
    d.appendChild(Object.assign(el('h3'), shared ? { id: 'tg-dlg-title' } : {}));
    d.appendChild(Object.assign(el('div', 'tg-dlg-body'), shared ? { id: 'tg-dlg-body' } : {}));
    d.appendChild(Object.assign(el('div', 'actions'), shared ? { id: 'tg-dlg-actions' } : {}));
    // resize grip: the dialog leaves its centred place for its current one, then the corner follows the pointer
    // (the width cap of 760px / 980px wide is lifted up to the window)
    const grip = el('div', 'tg-dlg-grip');
    grip.title = '끌어서 창 크기 조절';
    // the dialog leaves its centred place for where it is now (its size kept), so it can follow the pointer
    const pin = () => {
      const r = d.getBoundingClientRect();
      Object.assign(d.style, { left: r.left + 'px', top: r.top + 'px', right: 'auto', bottom: 'auto', width: r.width + 'px', height: r.height + 'px' });
      d.classList.add('tg-resized');
      return r;
    };
    const drag = (handle, onMove) => handle.addEventListener('pointerdown', (e) => {
      if (e.button !== 0 || e.target.closest('button, a, input, select, textarea')) return;
      e.preventDefault();
      const r = pin();
      handle.setPointerCapture(e.pointerId);
      const move = (m) => onMove(r, m.clientX - e.clientX, m.clientY - e.clientY);
      const up = () => {
        handle.removeEventListener('pointermove', move);
        handle.removeEventListener('pointerup', up);
        handle.removeEventListener('pointercancel', up);
      };
      handle.addEventListener('pointermove', move);
      handle.addEventListener('pointerup', up);
      handle.addEventListener('pointercancel', up);
    });
    // lower right grip: the corner follows the pointer
    drag(grip, (r, dx, dy) => {
      d.style.width = Math.max(320, Math.min(window.innerWidth - r.left - 8, r.width + dx)) + 'px';
      d.style.height = Math.max(200, Math.min(window.innerHeight - r.top - 8, r.height + dy)) + 'px';
    });
    // title bar: moves the dialog, kept with its title on screen
    drag(d.firstChild, (r, dx, dy) => {
      d.style.left = Math.max(-r.width + 80, Math.min(window.innerWidth - 80, r.left + dx)) + 'px';
      d.style.top = Math.max(0, Math.min(window.innerHeight - 40, r.top + dy)) + 'px';
    });
    d.appendChild(grip);
    document.body.appendChild(d);
    return d;
  }

  function dialogEl() {
    return $('tg-dlg') || newDialogEl(true);
  }

  /**
   * Modal dialog. actions = [[label, value, testid?]]; value false = cancel. validator() may veto a
   * non-cancel action. Resolves with the chosen value (false on Esc). A dialog opened while another one is
   * open (e.g. the folder picker from the source unit editor) gets its own element on top, so the first one
   * keeps its content and its pending result.
   */
  function dialog(title, body, actions, validator, wide) {
    return new Promise((resolve) => {
      const shared = dialogEl();
      const nested = shared.open;
      const d = nested ? newDialogEl(false) : shared;
      const [titleEl, b, acts] = d.children; // the grip comes after them
      d.classList.toggle('tg-wide', !!wide);
      // each opening starts at the default size again
      d.classList.remove('tg-resized');
      for (const p of ['left', 'top', 'right', 'bottom', 'width', 'height']) d.style[p] = '';
      titleEl.textContent = title;
      b.textContent = '';
      b.appendChild(body);
      acts.textContent = '';
      let done = false;
      for (const [label, value, testid] of actions) {
        acts.appendChild(button(label, value === false ? 'btn-sec' : null, async () => {
          if (value !== false && validator && !(await validator(value))) return;
          done = true;
          d.close();
          resolve(value);
        }, testid));
      }
      d.onclose = () => {
        if (!done) resolve(false);
        if (nested) d.remove();
      };
      d.showModal();
    });
  }

  const info = (title, body) => dialog(title, typeof body === 'string' ? el('p', null, body) : body, [['닫기', true]]);

  /** Findings list [{code, message, tcId?, stepSeq?, querySeq?}]; onPick(finding) makes the target a link. */
  function findings(items, onPick) {
    const ul = el('ul', 'list uf-validation');
    for (const f of items || []) {
      const li = el('li');
      li.appendChild(el('b', null, f.code + ' '));
      if (f.tcId) {
        const where = f.tcId + (f.stepSeq ? ' #' + f.stepSeq : '') + (f.querySeq ? '.' + f.querySeq : '');
        if (onPick) {
          const a = el('a', null, where);
          a.addEventListener('click', () => onPick(f));
          li.appendChild(a);
        } else li.appendChild(el('span', 'muted', where));
        li.appendChild(document.createTextNode(' '));
      }
      li.appendChild(document.createTextNode(f.message || ''));
      ul.appendChild(li);
    }
    if (!items || !items.length) ul.appendChild(el('li', 'muted', '없음'));
    return ul;
  }

  /** Shows an API error: the message and, from the ProblemDetail, any errors / warnings lists. */
  function showError(e, title) {
    const body = el('div');
    body.appendChild(el('p', null, (e.code ? '[' + e.code + '] ' : '') + e.message));
    const d = e.data || {};
    if (Array.isArray(d.errors) && d.errors.length) {
      body.appendChild(el('p', null, '오류 ' + d.errors.length + '건'));
      body.appendChild(findings(d.errors));
    }
    if (Array.isArray(d.warnings) && d.warnings.length) {
      body.appendChild(el('p', null, '경고 ' + d.warnings.length + '건'));
      body.appendChild(findings(d.warnings));
    }
    if (e.status === 409) body.appendChild(el('p', 'muted', '다른 사용자가 먼저 변경했습니다. 새로고침 후 다시 시도하세요.'));
    return info(title || '요청 실패', body);
  }

  /** Writes need a user id (X-User). */
  /** What the mock server of an interface test does, in words. */
  function outside(o) {
    return { ACCEPT: '모두 받음', REJECT_TO: o.rejectTo ? '수신자 ' + o.rejectTo + '만 거부' : '모든 수신자를 거부', REJECT_DATA: '내용을 거부', ANSWER: 'HTTP ' + o.status + ' 응답',
      SILENT: '15초 동안 응답하지 않음', DOWN: '연결할 수 없음' }[o.mode] || o.mode;
  }

  function needUser() {
    const u = Api.ensureUser();
    if (!u) info('사용자 ID 필요', '변경 작업에는 사용자 ID가 필요합니다.');
    return u;
  }

  function download(name, obj) {
    const blob = new Blob([JSON.stringify(obj, null, 2)], { type: 'application/json' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = name;
    a.click();
    setTimeout(() => URL.revokeObjectURL(a.href), 1000);
  }

  function field(label, input) {
    const l = el('label', 'tg-field');
    l.appendChild(el('span', null, label));
    l.appendChild(input);
    return l;
  }

  function input(type, value, attrs) {
    const i = el(type === 'textarea' ? 'textarea' : 'input');
    if (type !== 'textarea') i.type = type || 'text';
    if (value != null) i.value = value;
    Object.assign(i, attrs || {});
    return i;
  }

  function select(options, value, attrs) {
    const s = el('select');
    for (const o of options) {
      const [v, label] = Array.isArray(o) ? o : [o, o];
      s.appendChild(Object.assign(el('option', null, label), { value: v }));
    }
    if (value != null) s.value = value;
    Object.assign(s, attrs || {});
    return s;
  }

  /**
   * Names the AI of the Test Manager settings in an AI select ('' = setting, ON, OFF): internal LLM or
   * external Claude, with the model. Failure leaves the labels as they are.
   */
  async function describeAi(sel) {
    try {
      const s = (await Api.get('/api/v1/settings')).ai;
      const target = s.provider === 'CLAUDE'
        ? '외부 Claude · ' + s.claude.model
        : '내부 LLM · ' + (s.local.engine === 'ollama' ? 'Ollama' : 'LM Studio/vLLM') + ' · ' + s.local.qualityModel;
      for (const o of sel.options) {
        if (o.value === 'ON') o.textContent = 'AI 사용 (' + target + ')';
        if (o.value === '') o.textContent = '설정값 사용 (' + (s.aiEnabledDefault ? 'AI 켜짐' : 'AI 꺼짐 → 규칙만') + ')';
      }
      sel.title = 'AI 종류는 Test Manager 홈 › 테스트 케이스 생성 AI 에서 바꿉니다';
    } catch (e) {
      // labels stay generic
    }
  }

  /**
   * Column widths of a plain table adjustable by dragging the right edge of a header cell; widths are
   * kept in localStorage under key (per browser). Double-click a handle to reset to automatic widths.
   * Only the dragged column changes: the last one fills what is left and the table scrolls when it gets wider than its box.
   */
  function resizableTable(table, key) {
    const ths = Array.from(table.querySelectorAll('tr:first-child > th'));
    if (!ths.length) return table;
    table.classList.add('tg-resizable');
    const storeKey = key ? 'tm.colw.' + key : null;
    let saved = null;
    try {
      saved = storeKey ? JSON.parse(localStorage.getItem(storeKey) || 'null') : null;
    } catch (e) {
      saved = null;
    }
    const apply = (widths) => {
      table.style.tableLayout = widths ? 'fixed' : '';
      ths.forEach((th, i) => {
        th.style.width = widths && widths[i] && i < ths.length - 1 ? widths[i] + 'px' : '';
      });
      table.style.minWidth = widths ? widths.reduce((a, w) => a + (w || 0), 0) + 'px' : '';
    };
    if (Array.isArray(saved) && saved.length === ths.length) apply(saved);
    const save = () => {
      if (storeKey) localStorage.setItem(storeKey, JSON.stringify(ths.map((th) => Math.round(th.getBoundingClientRect().width))));
    };
    ths.forEach((th, i) => {
      if (i === ths.length - 1) return;
      const h = el('span', 'tg-col-handle');
      h.title = '끌어서 열 너비 조절 · 더블클릭: 자동 너비';
      th.appendChild(h);
      h.addEventListener('dblclick', (e) => {
        e.stopPropagation();
        apply(null);
        if (storeKey) localStorage.removeItem(storeKey);
      });
      h.addEventListener('mousedown', (e) => {
        e.preventDefault();
        e.stopPropagation();
        // freeze the current widths, then let this column follow the mouse
        const widths = ths.map((x) => x.getBoundingClientRect().width);
        apply(widths);
        const x0 = e.clientX;
        const w0 = widths[i];
        document.body.classList.add('tg-resizing');
        const move = (ev) => {
          widths[i] = Math.max(40, w0 + ev.clientX - x0);
          apply(widths);
        };
        const up = () => {
          document.removeEventListener('mousemove', move);
          document.removeEventListener('mouseup', up);
          document.body.classList.remove('tg-resizing');
          save();
        };
        document.addEventListener('mousemove', move);
        document.addEventListener('mouseup', up);
      });
    });
    return table;
  }

  /** Screen link badge: label and class. */
  const SCREEN_LINK_BADGE = {
    LINKED: ['화면 연결', 'b-confirmed'],
    DEFINED_ONLY: ['미호출 함수', 'b-warn'],
    SERVER_ONLY: ['서버 호출', 'b-none'],
    UNLINKED: ['화면 없음', 'b-none'],
    NO_SCREEN: ['화면 없는 시스템', 'b-none'],
  };

  /** Module of a flow for the backend-only list: the URL path without its file name, else the entry type. */
  function flowModule(f) {
    const e = f.entry || {};
    const url = (e.url || '').split(',')[0];
    const i = url.lastIndexOf('/');
    return i > 0 ? url.slice(0, i) : e.type || '(기타)';
  }

  function flowViewNote(page, shown) {
    if (page.hasScreens === false) return '화면이 없는 시스템 유형(' + (page.systemType || '-') + ')입니다 — 모든 흐름을 화면 미적용 흐름(백엔드 API·인터페이스 테스트)으로 다룹니다.';
    if (page.linkRunId == null) return '화면 연결 판정 결과가 없습니다 — 화면 분석(FRONTEND RUN)을 실행하거나 판정을 다시 만들면 화면 연결 / 화면 미적용으로 나뉩니다.';
    if (shown === 'BACKEND') return '화면 버튼·이벤트·메뉴에서 호출하지 않는 진입점입니다 (상속만 받은 공통 처리, 호출되지 않는 JS 함수 안의 URL, 배치·MQ). 백엔드 API 테스트(권한·응답·DB 반영)로 만듭니다.';
    return '화면 버튼·이벤트·메뉴에서 실제로 호출되는 진입점입니다 (form 제출, ajax 모두 포함). 화면 시나리오 테스트로 만듭니다. (판정: 화면 분석 RUN ' + page.linkRunId + ')';
  }

  /** Tabs of the two process flow kinds; a system without screens only has the backend one. */
  function flowViewTabs(box, page, shown, onPick) {
    box.textContent = '';
    const counts = page.viewCounts || {};
    const tabsOf = page.hasScreens === false ? [['BACKEND', '화면 미적용 흐름']]
      : page.linkRunId == null ? [['ALL', '전체 흐름 (판정 전)']]
        : [['SCREEN', '화면 연결 흐름'], ['BACKEND', '화면 미적용 흐름'], ['ALL', '전체']];
    for (const [v, label] of tabsOf) {
      const b = el('button', 'btn' + (v === shown ? '' : ' btn-sec'), label + (counts[v] != null ? ' (' + counts[v] + ')' : v === shown ? ' (' + page.total + ')' : ''));
      b.type = 'button';
      b.dataset.view = v;
      b.disabled = v === shown;
      b.addEventListener('click', () => onPick(v));
      box.appendChild(b);
    }
  }

  /** View shown for a flow list response: BACKEND without screens, ALL before any judgment, else the requested one. */
  function flowViewShown(page, requested) {
    return page.hasScreens === false ? 'BACKEND' : page.linkRunId == null ? 'ALL' : requested;
  }

  /**
   * Makes an evidence link open in one shared viewer window: the first click opens it, later clicks replace
   * its content and bring it to the front, so screenshots do not pile up as tabs. Ctrl/Shift/middle click
   * keep the browser's own behaviour.
   */
  const VIEWER = 'tm-evidence-viewer';
  function viewerLink(a) {
    a.target = VIEWER;
    a.addEventListener('click', (e) => {
      if (e.button !== 0 || e.ctrlKey || e.metaKey || e.shiftKey || e.altKey) return;
      e.preventDefault();
      const w = window.open(a.href, VIEWER);
      if (w) w.focus();
    });
    return a;
  }

  return {
    $, el, button, dt, badge, STATUS, TYPE, EXPECT, SOURCE, project, fillProjects, systemInfo, systemLabel, dialog, info, findings, showError,
    needUser, outside, download, field, input, select, describeAi, modules, fillModules, moduleChecklist, resizableTable,
    SCREEN_LINK_BADGE, flowModule, flowViewNote, flowViewTabs, flowViewShown, analysisRuns, fillRuns, rememberRun, viewerLink,
  };
})();
