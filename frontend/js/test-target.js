/**
 * Test targets without a screen (화면 없는 기능): batch, external interfaces, APIs no screen calls and common functions of a
 * backend RUN. Counts per type, the list with filters, and a dialog per target where a person changes its type or leaves
 * it out with a reason. The list comes from the server's rules; server text is inserted as text only.
 */
(() => {
  const { $, el, button, input, select, badge, dt } = Tg;
  const enc = encodeURIComponent;
  const TYPE = { BATCH: ['배치', 'b-run'], EXTERNAL: ['대외 인터페이스', 'b-wait'], API: ['화면 미연결 API', 'b-none'], COMMON: ['공통 기능', 'b-ai'] };
  const SUB = { SCHEDULED: '스케줄 실행', JOB: '업무 배치', QUARTZ: 'Quartz', STARTUP: '시작 시 실행', REGISTRY: '등록 정보', HTTP: 'HTTP 호출',
    MQ_SEND: '메시지 발행', MAIL: '메일 발송', EXT_IF: '외부 연계', MQ: '메시지 수신', REST: 'REST', CUSTOM: '사내 진입점', EVENT: '이벤트 처리', HTTP_IN: '외부에서 받는 호출',
    METHOD: '공통 메서드' };
  const STATES = [['', '전체'], ['ACTIVE', '제외하지 않은 것'], ['EXCLUDED', '제외한 것'], ['NO_TC', 'TC 없음'], ['FAILED', '최근 결과 실패'],
    ['WRITES', '데이터를 바꿈'], ['CONDITIONAL', '실행 조건 있음'], ['NOT_RUNNABLE', '이 환경에서 실행 안 됨'], ['SOURCE_ONLY', '배치: 소스만 있음'],
    ['REGISTRY_ONLY', '배치: 등록만 있음'], ['UNUSED_GUESS', '사용하지 않는 API 후보'], ['READ_ONLY', 'API: 조회만 함']];
  /** Why no screen is linked to an API → [label, badge class, what to do]. */
  const CAUSE = { CUSTOMER: ['다른 고객 전용', 'b-none', '이 환경에서는 실행되지 않습니다. 해당 고객의 환경에서 테스트하세요.'],
    URL_TEXT: ['화면 소스에 주소 있음', 'b-wait', '화면이 쓰는 API로 보입니다. 화면 분석이 연결하지 못했습니다.'],
    AMBIGUOUS: ['화면 호출 대상이 여럿', 'b-wait', '화면 호출 하나가 여러 API에 맞아 하나로 정하지 못했습니다.'],
    PARTIAL: ['화면 주소 일부만 확인', 'b-wait', '화면이 만드는 주소의 일부만 알 수 있어 연결을 확정하지 못했습니다.'],
    UNUSED: ['사용하지 않는 후보', 'b-fail', '화면에서 쓰는 흔적이 없습니다. 담당자가 확인한 뒤 사유를 적고 제외하세요.'],
    UNKNOWN: ['원인 모름', 'b-block', '화면 분석 정보가 없어 원인을 나누지 못했습니다.'] };
  const RESULT = { PASS: ['PASS', 'b-pass'], FAIL: ['FAIL', 'b-fail'], BLOCK: ['BLOCK', 'b-block'] };
  const SIZE = 50;

  const project = () => $('tt-project').value;
  const base = () => '/api/v1/systems/' + enc(project()) + '/test-targets';
  const filter = { type: '', state: '', cause: '', module: '', q: '', page: 0 };
  let asked = 0; // number of the newest list request: a slower older answer is dropped

  function setHash() {
    const h = new URLSearchParams();
    if (project()) h.set('project', project());
    ['type', 'state', 'cause', 'module', 'q'].forEach((k) => filter[k] && h.set(k, filter[k]));
    history.replaceState(null, '', '#' + h.toString());
  }

  async function load() {
    const main = $('tt-main');
    setHash();
    if (!project()) {
      main.textContent = '';
      main.appendChild(el('p', 'ex-empty', '등록된 시스템이 없습니다. 시스템 관리에서 먼저 등록하세요.'));
      return;
    }
    const me = ++asked;
    const qs = new URLSearchParams({ page: filter.page, size: SIZE });
    ['type', 'state', 'cause', 'module', 'q'].forEach((k) => filter[k] && qs.set(k, filter[k]));
    if ($('tt-run').value) qs.set('runId', $('tt-run').value);
    let d;
    try {
      d = await Api.get(base() + '?' + qs);
    } catch (e) {
      if (me !== asked) return;
      main.textContent = '';
      main.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    if (me === asked) render(d);
  }

  function render(d) {
    const main = $('tt-main');
    main.textContent = '';
    const box = el('div', 'ex-box');
    main.appendChild(box);
    const bar = el('div', 'ex-actions');
    const b = d.build;
    bar.append(button(b ? '목록 다시 만들기' : '목록 만들기', 'btn-sec', () => rebuild(d.runId), 'tt-rebuild'),
      el('span', 'muted', b ? '백엔드 RUN #' + d.runId + (b.feRunId ? ' · 화면 연결은 RUN #' + b.feRunId : '') + ' · ' + dt(b.builtAt) + ' 작성 · 공통 기능 기준 '
        + b.minCallers + '개 이상 클래스가 호출' : '백엔드 RUN #' + d.runId + '의 목록이 아직 없습니다.'));
    box.appendChild(bar);
    if (!b) return;
    b.notes.forEach((n) => box.appendChild(el('p', 'tg-err', n)));

    const t = table(['유형', '전체', '제외', 'TC 있음', '실행함', '최근 실패']);
    t.dataset.testid = 'tt-summary';
    const sum = (k) => d.summary.reduce((a, s) => a + s[k], 0);
    const line = (type, label, s) => {
      const tr = row(t, [label, s.total, s.excluded, s.withTc, s.executed, s.failed], 'click' + (filter.type === type ? ' sel' : ''));
      tr.addEventListener('click', () => set({ type, cause: '' }));
    };
    d.summary.forEach((s) => line(s.type, TYPE[s.type][0], s));
    line('', '합계', { total: sum('total'), excluded: sum('excluded'), withTc: sum('withTc'), executed: sum('executed'), failed: sum('failed') });
    box.appendChild(t);
    if (d.causes.some((c) => c.total)) {
      const ct = table(['화면에 연결되지 않은 원인', '전체', '조회만 함', 'TC 있음', '제외', '할 일']);
      ct.dataset.testid = 'tt-causes';
      d.causes.filter((c) => c.total).forEach((c) => {
        const tr = row(ct, [CAUSE[c.cause][0], c.total, c.readOnly, c.withTc, c.excluded, CAUSE[c.cause][2]], 'click' + (filter.cause === c.cause ? ' sel' : ''));
        tr.addEventListener('click', () => set({ type: 'API', cause: filter.cause === c.cause ? '' : c.cause }));
      });
      ct.style.marginTop = '0.9rem';
      box.appendChild(ct);
    }

    const filters = el('div', 'ex-filters');
    const type = select([['', '전체']].concat(Object.entries(TYPE).map(([k, v]) => [k, v[0]])), filter.type);
    const state = select(STATES, filter.state);
    const mod = select([['', '전체']].concat((d.modules || []).map((m) => [m.code, m.name])), filter.module);
    const q = input('search', filter.q, { placeholder: '이름, 클래스, 테이블, 배치 이름' });
    q.dataset.testid = 'tt-q';
    type.addEventListener('change', () => set({ type: type.value, cause: '' }));
    state.addEventListener('change', () => set({ state: state.value }));
    mod.addEventListener('change', () => set({ module: mod.value }));
    q.addEventListener('change', () => set({ q: q.value.trim() }));
    filters.append(Tg.field('유형', type), Tg.field('상태', state), Tg.field('업무 모듈', mod), Tg.field('검색', q));
    filters.style.marginTop = '0.9rem';
    box.append(filters, el('p', 'ex-hint', d.total + '건 · 행을 누르면 상세를 보고 분류를 바꾸거나 제외할 수 있습니다'));

    if (d.items.some(canApi)) {
      const make = button('이 쪽의 조회 API로 테스트 케이스 만들기', 'btn-sec', () => bulkApi(d.items.filter(canApi).map((x) => x.targetId), make), 'tt-api-bulk');
      box.appendChild(make);
    }

    const list = table(['유형', '이름', '업무 모듈', '상태', '호출 클래스', '읽는 테이블', '바꾸는 테이블', '리스크', 'TC', '최근 결과']);
    list.dataset.testid = 'tt-list';
    for (const x of d.items) {
      const kind = el('div');
      kind.append(badge(TYPE, x.type), el('div', 'muted', SUB[x.subKind] || x.subKind));
      const name = el('div', 'tt-wrap name');
      name.append(el('b', null, x.name), el('div', 'muted', where(x)));
      const tr = row(list, [kind, name, x.moduleName || x.moduleCode || '', marks(x), x.type === 'COMMON' ? x.callerCount : '', el('div', 'tt-wrap', few(x.readTables)), el('div', 'tt-wrap', few(x.writeTables)),
        x.risk || '', x.tcCount || '', x.lastResult ? badge(RESULT, x.lastResult) : ''], 'click');
      tr.dataset.id = x.targetId;
      tr.tabIndex = 0;
      tr.addEventListener('click', () => open(x.targetId));
      tr.addEventListener('keydown', (e) => e.key === 'Enter' && open(x.targetId));
    }
    if (!d.items.length) box.appendChild(el('p', 'ex-empty', '조건에 맞는 대상이 없습니다.'));
    else {
      const wrap = el('div', 'ex-scroll');
      wrap.appendChild(list);
      box.appendChild(wrap);
    }
    const pages = Math.ceil(d.total / SIZE);
    if (pages > 1) {
      const nav = el('div', 'ex-actions');
      const prev = button('이전', 'btn-sec', () => set({ page: filter.page - 1 }));
      const next = button('다음', 'btn-sec', () => set({ page: filter.page + 1 }));
      prev.disabled = filter.page <= 0;
      next.disabled = filter.page >= pages - 1;
      nav.append(prev, el('span', 'muted', (filter.page + 1) + ' / ' + pages), next);
      box.appendChild(nav);
    }
  }

  function set(change) {
    Object.assign(filter, { page: 0 }, change);
    load();
  }

  function table(headers) {
    const t = el('table', 'ex-table');
    const tr = el('tr');
    headers.forEach((h) => tr.appendChild(el('th', null, h)));
    t.appendChild(tr);
    return t;
  }

  function row(t, cells, cls) {
    const tr = el('tr', cls || null);
    for (const c of cells) {
      const td = el('td');
      if (c instanceof Node) td.appendChild(c);
      else td.textContent = c == null ? '' : String(c);
      tr.appendChild(td);
    }
    t.appendChild(tr);
    return tr;
  }

  const few = (names) => (names.length > 3 ? names.slice(0, 3).join(', ') + ' 외 ' + (names.length - 3) : names.join(', '));

  function where(x) {
    if (!x.classFqn) return '소스에서 찾지 못함' + (x.execName ? ' · 실행 이름 ' + x.execName : '');
    return x.classFqn.split('.').pop() + '.' + x.methodName + (x.line ? ':' + x.line : '') + (x.execName ? ' · 실행 이름 ' + x.execName : '');
  }

  /** State marks of a target, one per line. */
  function marks(x) {
    const box = el('div');
    const add = (text, cls, title) => {
      const s = el('span', 'badge ' + cls, text);
      if (title) s.title = title;
      const line = el('div');
      line.appendChild(s);
      box.appendChild(line);
    };
    if (x.excluded) add('제외', 'b-none', x.reason);
    if (x.type !== x.ruleType) add('분류 변경', 'b-new', '규칙 분류: ' + TYPE[x.ruleType][0]);
    if (x.registryState === 'REGISTRY_ONLY') add('배치 등록만 있음', 'b-fail');
    if (x.registryState === 'SOURCE_ONLY') add('소스만 있음', 'b-block');
    if (x.runnable === false && x.registryState !== 'REGISTRY_ONLY') add('실행 조건 안 맞음', 'b-block', x.runCondition);
    if (x.runnable == null && x.runCondition) add('실행 조건 확인', 'b-wait', x.runCondition);
    if (x.cause) add(CAUSE[x.cause][0], CAUSE[x.cause][1], x.causeNote || CAUSE[x.cause][2]);
    if (x.unusedHint && !x.cause) add('미사용 후보', 'b-none', x.unusedHint);
    return box;
  }

  async function rebuild(runId) {
    if (!Tg.needUser()) return;
    try {
      await Api.post(base() + '/rebuild?runId=' + runId);
      load();
    } catch (e) {
      Tg.showError(e, '목록을 만들지 못했습니다');
    }
  }

  // ------------------------------------------------------------------ detail and decision

  async function open(id) {
    let x;
    try {
      x = await Api.get(base() + '/' + id);
    } catch (e) {
      Tg.showError(e);
      return;
    }
    const box = el('div');
    const kv = el('table', 'ex-kv');
    const add = (k, v) => {
      if (v == null || v === '') return;
      const tr = el('tr');
      const td = el('td');
      if (v instanceof Node) td.appendChild(v);
      else td.textContent = v;
      tr.append(el('th', null, k), td);
      kv.appendChild(tr);
    };
    add('유형', TYPE[x.type][0] + ' · ' + (SUB[x.subKind] || x.subKind) + (x.type !== x.ruleType ? ' (규칙 분류: ' + TYPE[x.ruleType][0] + ')' : ''));
    add('함께 해당', x.traits.map((t) => TYPE[t][0]).join(', '));
    add('소스', x.filePath ? x.filePath + (x.line ? ':' + x.line : '') : '소스에서 찾지 못함');
    add('실행 정보', x.entryDetail);
    add('실행 조건', x.runCondition && x.runCondition + (x.runnable === false ? ' → 이 환경에서는 실행되지 않음' : x.runnable == null ? ' → 자동 판단 불가' : ''));
    add('배치 등록', x.registryId ? x.registryId + ' ' + (x.registryName || '') + (x.registryUseYn ? ' · 사용 ' + x.registryUseYn : '')
      : x.registryState === 'SOURCE_ONLY' ? '등록 테이블에 없음' : '');
    add('실행 이름', x.execName);
    add('읽는 테이블', x.readTables.join(', '));
    add('바꾸는 테이블', x.writeTables.join(', '));
    if (x.cause) add('연결되지 않은 원인', CAUSE[x.cause][0] + '. ' + CAUSE[x.cause][2]);
    add('판단 근거', x.causeNote);
    add('미사용 판단 근거', x.unusedHint);
    add('리스크', x.risk);
    if (x.flowId) {
      const a = el('a', null, '업무 흐름 열기 (확정하면 시나리오·TC를 만들 수 있음)');
      a.href = 'flow-editor.html#flow=' + x.flowId;
      a.dataset.testid = 'tt-flow';
      add('업무 흐름', a);
    } else if (x.classFqn) add('업무 흐름', '없음 (진입점이 아니어서 이 기능을 호출하는 흐름 안에서만 분석됨)');
    if (x.decidedBy) add('담당자 결정', x.decidedBy + ' · ' + dt(x.decidedAt));
    box.appendChild(kv);

    const part = (title, body, open) => {
      const d = el('details');
      d.open = !!open;
      d.append(el('summary', null, title), body);
      box.appendChild(d);
    };
    if (x.externalCalls && x.externalCalls.length) {
      const ul = el('ul');
      x.externalCalls.forEach((c) => ul.appendChild(el('li', null, (SUB[c.kind] || c.kind) + ' · ' + (c.type || '') + '.' + c.method + ' (' + c.line + '행)')));
      part('외부로 나가는 호출 ' + x.externalCalls.length + '건', ul, true);
    }
    if (x.callers && x.callers.length) {
      const ul = el('ul');
      x.callers.forEach((c) => ul.appendChild(el('li', null, c.classFqn + '.' + c.method + (c.line ? ':' + c.line : ''))));
      part('호출하는 곳 ' + x.callers.length + (x.callers.length === 200 ? '건 이상' : '건'), ul);
    }
    if (x.source && x.source.code) part('소스 보기', el('pre', 'ex-pre', x.source.code));

    if (x.type === 'BATCH' && x.registryState === 'MATCHED' && x.runnable !== false && !x.excluded) box.appendChild(batchCases(id));
    if (canApi(x)) box.appendChild(apiCases(id));
    else if (x.type === 'API' && x.subKind === 'REST' && !x.readOnly) {
      box.append(el('h4', null, 'API 테스트'), el('p', 'ex-hint', '데이터를 바꾸는 API입니다. 위의 업무 흐름을 확정한 뒤 시나리오를 만들면 DB 반영까지 확인합니다.'));
    }

    const type = select(Object.entries(TYPE).map(([k, v]) => [k, v[0] + (k === x.ruleType ? ' (규칙 분류)' : '')]), x.type);
    type.dataset.testid = 'tt-type';
    const out = input('checkbox');
    out.checked = x.excluded;
    out.dataset.testid = 'tt-excluded';
    const chk = el('label', 'ex-check');
    chk.append(out, el('span', null, '테스트 대상에서 제외'));
    const reason = input('textarea', x.reason || '', { maxLength: 1000, rows: 2, placeholder: '제외하려면 사유가 필요합니다' });
    reason.dataset.testid = 'tt-reason';
    const err = el('p', 'tg-err');
    const form = el('div', 'ex-form');
    const rf = Tg.field('사유', reason);
    rf.classList.add('full');
    form.append(Tg.field('분류', type), chk, rf);
    box.append(el('h4', null, '분류와 제외'), form, err);
    const saved = await Tg.dialog(x.name, box, [['저장', true, 'tt-save'], ['닫기', false]], async () => {
      if (!Tg.needUser()) return false;
      try {
        await Api.put(base() + '/' + id + '/decision', { type: type.value, excluded: out.checked, reason: reason.value.trim() || null });
        return true;
      } catch (e) {
        err.textContent = e.message;
        return false;
      }
    }, true);
    if (saved) load();
  }

  const canApi = (x) => x.type === 'API' && x.subKind === 'REST' && x.readOnly && x.runnable !== false && !x.excluded;
  const runPage = () => {
    const a = el('a', null, '실행 화면 열기');
    a.href = 'result.html#project=' + enc(project()) + '&tab=run';
    return a;
  };

  async function bulkApi(ids, make) {
    if (!Tg.needUser()) return;
    make.disabled = true;
    try {
      const r = await Api.post(base() + '/api-cases', { targetIds: ids });
      const box = el('div');
      const p = el('p', null, 'API ' + r.scenarios + '개에 테스트 케이스 ' + r.created + '건을 초안으로 만들었습니다' + (r.kept ? ' (이미 있는 ' + r.kept + '건은 그대로 둠)' : '') + '. ');
      p.appendChild(runPage());
      box.appendChild(p);
      const no = r.items.filter((i) => i.skipped);
      if (no.length) {
        const ul = el('ul');
        no.forEach((i) => ul.appendChild(el('li', null, i.name + ': ' + i.skipped)));
        box.append(el('p', null, '만들지 않은 것 ' + no.length + '개'), ul);
      }
      await Tg.dialog('API 테스트 케이스', box, [['닫기', false]]);
      load();
    } catch (e) {
      Tg.showError(e, '테스트 케이스를 만들지 못했습니다');
    } finally {
      make.disabled = false;
    }
  }

  function apiCases(id) {
    const box = el('div');
    const msg = el('p', 'ex-hint', '정상 조회, 미로그인, 권한 없음, 없는 자료, 필수값, 형식, 길이 중 이 API에 맞는 TC를 초안으로 만듭니다. 만들기만 하고 실행하지 않습니다.');
    const make = button('API 테스트 케이스 만들기', 'btn-sec', async () => {
      if (!Tg.needUser()) return;
      make.disabled = true;
      msg.className = 'ex-hint';
      try {
        const r = (await Api.post(base() + '/api-cases', { targetIds: [id] })).items[0];
        msg.textContent = r.skipped || r.scenarioId + ': ' + r.created + '건을 만들었습니다' + (r.kept ? ' (이미 있는 ' + r.kept + '건은 그대로 둠)' : '') + '. ';
        if (!r.skipped) msg.appendChild(runPage());
      } catch (e) {
        msg.className = 'tg-err';
        msg.textContent = e.message;
      } finally {
        make.disabled = false;
      }
    }, 'tt-api-cases');
    box.append(el('h4', null, 'API 테스트'), make, msg);
    return box;
  }

  /** Makes the draft test cases of a batch; running them is done on the execution screen. */
  function batchCases(id) {
    const box = el('div');
    const day = input('date', '');
    day.dataset.testid = 'tt-job-date';
    const empty = input('date', '1900-01-01');
    const msg = el('p', 'ex-hint', '정상, 대상 없음, 재실행, 월말, 윤일, 날짜 오류, 없는 배치, 동시 실행 TC를 초안으로 만듭니다. 만들기만 하고 실행하지 않습니다.');
    const make = button('배치 테스트 케이스 만들기', 'btn-sec', async () => {
      if (!Tg.needUser()) return;
      make.disabled = true;
      msg.className = 'ex-hint';
      try {
        const r = await Api.post(base() + '/' + id + '/batch-cases', { jobDate: day.value || null, emptyDate: empty.value || null });
        msg.textContent = r.scenarioId + ': ' + r.created + '건을 만들었습니다' + (r.kept ? ' (이미 있는 ' + r.kept + '건은 그대로 둠)' : '') + '. ';
        const a = el('a', null, '실행 화면 열기');
        a.href = 'result.html#project=' + enc(project()) + '&tab=run';
        msg.appendChild(a);
      } catch (e) {
        msg.className = 'tg-err';
        msg.textContent = e.message;
      } finally {
        make.disabled = false;
      }
    }, 'tt-batch-cases');
    const form = el('div', 'ex-form');
    form.append(Tg.field('정상 처리 기준일 (비우면 오늘)', day), Tg.field('대상이 없는 기준일', empty));
    box.append(el('h4', null, '배치 테스트'), form, make, msg);
    return box;
  }

  // ------------------------------------------------------------------ start

  async function changeProject() {
    Object.assign(filter, { module: '', page: 0 });
    await Tg.fillRuns($('tt-run'), project(), () => set({}));
    load();
  }

  (async () => {
    const h = new URLSearchParams(location.hash.slice(1));
    ['type', 'state', 'cause', 'module', 'q'].forEach((k) => { filter[k] = h.get(k) || ''; });
    await Tg.fillProjects($('tt-project'), changeProject);
    if (project()) await Tg.fillRuns($('tt-run'), project(), () => set({}));
    load();
  })();
})();
