/**
 * Step-5 test execution screen (step5_autotest_design_plan 5-A, 5-B, 5-C):
 *   실행       pick scenarios / TCs, environment, method (자동·보조·수동), kind and AI options, then start a run
 *   실행 이력   runs with progress (polled), cancel, rerun FAIL/BLOCK
 *   결과 조회   result search; a result opens the detail with steps, verification queries, AI analysis,
 *              the panel of a step waiting for a person (보조·수동), evidence, defect registration, invalidation
 * The LLM (LM Studio) builds requests, suggests verdicts for sentence-only checks and analyses failures;
 * PASS / FAIL / BLOCK come from rules or from the person. Server text is inserted as text only.
 */
(() => {
  const { $, el, button, field, input, select, dt, badge } = Tg;
  const enc = encodeURIComponent;
  const RES = {
    QUEUED: ['대기', 'b-none'], RUNNING: ['실행 중', 'b-run'], WAITING: ['확인 대기', 'b-wait'],
    PASS: ['PASS', 'b-pass'], FAIL: ['FAIL', 'b-fail'], BLOCK: ['BLOCK', 'b-block'],
  };
  const STEP = { ...RES, WAITING_USER: ['확인 대기', 'b-wait'], SKIP: ['생략', 'b-none'], WARN: ['참고', 'b-wait'] };
  const RUN = {
    QUEUED: ['대기', 'b-none'], PRECHECK: ['환경 점검', 'b-run'], RUNNING: ['실행 중', 'b-run'], WAITING_USER: ['확인 대기', 'b-wait'],
    DONE: ['완료', 'b-confirmed'], CANCELLED: ['취소', 'b-none'], FAILED: ['실패', 'b-stale'],
  };
  const MODE = { AUTO: '자동', ASSIST: '보조', MANUAL: '수동' };
  const KIND = { OFFICIAL: '정식', TRIAL: '시험' };
  const BY = { AUTO: '자동', USER: '사람', AI: 'AI', RUNNER: '실행기' };
  const ACTION = { PREP: '데이터 준비',
    OPEN_MENU: '화면 열기', UI_INPUT: '입력', UI_ACTION: '버튼/처리', VERIFY_UI: '화면 확인', API_CALL: 'API 호출',
    MQ_SEND: 'MQ 발행', BATCH_RUN: '배치 실행', UNIT_CALL: 'JUnit 실행', VERIFY_DB: 'DB 확인', VERIFY_EXT: '외부 연계 확인', VERIFY_DIFF: '전후 비교',
  };
  const TABS = [['run', '실행'], ['runs', '실행 이력'], ['results', '결과 조회']];
  const timers = new Set();
  let tab = 'run';
  let state = {}; // hash parameters: run, result

  const project = () => $('ex-project').value;
  const pj = () => '/api/v1/projects/' + enc(project());
  /** Analysis RUN filter of every list (sep '?' or '&'); '' = 전체 RUN. */
  const runQ = (sep) => ($('ex-run').value ? sep + 'analysisRunId=' + enc($('ex-run').value) : '');

  function later(fn, ms) {
    const t = setTimeout(() => {
      timers.delete(t);
      fn();
    }, ms);
    timers.add(t);
  }

  function setHash(extra) {
    const h = new URLSearchParams();
    if (project()) h.set('project', project());
    h.set('tab', tab);
    Object.entries(extra || {}).forEach(([k, v]) => v != null && v !== '' && h.set(k, v));
    history.replaceState(null, '', '#' + h.toString());
  }

  function go(t, extra) {
    tab = t;
    state = extra || {};
    setHash(state);
    render();
  }

  function box(title, parent) {
    const b = el('div', 'ex-box');
    if (title) b.appendChild(el('h3', null, title));
    (parent || $('ex-main')).appendChild(b);
    return b;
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

  function pre(obj) {
    return el('pre', 'ex-pre', typeof obj === 'string' ? obj : JSON.stringify(obj, null, 2));
  }

  function kv(obj) {
    const t = el('table', 'ex-kv');
    const entries = Object.entries(obj || {});
    for (const [k, v] of entries) {
      const tr = el('tr');
      tr.appendChild(el('th', null, k));
      tr.appendChild(el('td', null, v != null && typeof v === 'object' ? JSON.stringify(v) : String(v ?? '')));
      t.appendChild(tr);
    }
    if (!entries.length) t.appendChild(el('tr')).appendChild(el('td', 'muted', '없음'));
    return t;
  }

  function bar(p, f, b, w, total) {
    const d = el('div', 'ex-bar');
    const t = Math.max(total || p + f + b + w, 1);
    [['p', p], ['f', f], ['b', b], ['w', w]].forEach(([c, n]) => {
      if (!n) return;
      const i = el('i', c);
      i.style.width = (100 * n / t) + '%';
      d.appendChild(i);
    });
    return d;
  }

  const ms = (v) => (v == null ? '' : v >= 1000 ? (v / 1000).toFixed(1) + 's' : v + 'ms');

  async function busy(btn, fn) {
    btn.disabled = true;
    try {
      await fn();
    } catch (e) {
      Tg.showError(e);
    } finally {
      btn.disabled = false;
    }
  }

  // ================================================================== header

  async function drawStats() {
    const s = $('ex-stats');
    s.textContent = '';
    if (!project()) return;
    try {
      const st = await Api.get(pj() + '/test-stats' + runQ('?'));
      const add = (label, v, cls) => {
        const d = el('div', 'ex-stat');
        d.appendChild(el('b', cls || null, v == null ? '-' : String(v)));
        d.appendChild(el('span', null, label));
        s.appendChild(d);
      };
      add('TC (확정)', st.tcTotal + ' (' + st.tcReady + ')');
      add('PASS', st.latest.PASS || 0, 'pass');
      add('FAIL', st.latest.FAIL || 0, 'fail');
      add('BLOCK', st.latest.BLOCK || 0, 'block');
      add('통과율(정식 최신)', st.passRate == null ? '-' : st.passRate + '%');
      add('확인 대기', st.waiting, 'wait');
      const d = el('div', 'ex-stat');
      const a = el('a', null, String(st.openDefects));
      a.href = 'defect.html#project=' + enc(project());
      d.appendChild(Object.assign(el('b'), {})).appendChild(a);
      d.appendChild(el('span', null, '진행 중 결함'));
      s.appendChild(d);
    } catch (e) {
      s.appendChild(el('span', 'tg-err', e.message));
    }
  }

  function renderTabs() {
    const n = $('ex-tabs');
    n.textContent = '';
    for (const [id, label] of TABS) {
      const a = el('a', id === tab || (tab === 'detail' && id === 'results') ? 'on' : null, label);
      a.dataset.testid = 'ex-tab-' + id;
      a.addEventListener('click', () => go(id));
      n.appendChild(a);
    }
  }

  function render() {
    timers.forEach((t) => clearTimeout(t));
    timers.clear();
    renderTabs();
    $('ex-main').textContent = '';
    if (!project()) {
      box().appendChild(el('p', 'ex-empty', '프로젝트가 없습니다. 작업 지시 화면에서 분석·테스트 케이스 생성을 먼저 진행하세요.'));
      return;
    }
    if (tab === 'run') renderRun();
    else if (tab === 'runs') renderRuns();
    else if (tab === 'detail' && state.result) renderDetail(state.result);
    else renderResults();
  }

  // ================================================================== 실행

  async function renderRun() {
    const grid = el('div', 'ex-grid');
    $('ex-main').appendChild(grid);
    const left = box('실행 대상 (시나리오 › 테스트 케이스)', grid);
    const right = box('실행 설정', grid);

    const filters = el('div', 'ex-filters');
    const q = input('search', '', { placeholder: 'TC·시나리오 이름 검색' });
    q.dataset.testid = 'ex-run-q';
    const only = select([['READY', '확정(READY)만'], ['ALL', '초안 포함']], localStorage.getItem('TM_EX_ONLY') || 'READY');
    only.dataset.testid = 'ex-run-only';
    const last = select([['', '최근 결과 전체'], ['NONE', '미실행'], ['FAIL', 'FAIL'], ['BLOCK', 'BLOCK'], ['PASS', 'PASS']], '');
    filters.append(field('검색', q), field('TC 상태', only), field('최근 결과', last));
    left.appendChild(filters);
    const tools = el('div', 'ex-actions');
    const count = el('span', 'muted', '');
    left.appendChild(tools);
    const tree = el('div', 'ex-tree');
    tree.dataset.testid = 'ex-run-tree';
    left.appendChild(tree);

    let data = { scenarios: [] };
    const checked = new Set(JSON.parse(sessionStorage.getItem('TM_EX_SEL_' + project()) || '[]'));
    const persist = () => {
      sessionStorage.setItem('TM_EX_SEL_' + project(), JSON.stringify([...checked]));
      count.textContent = checked.size + '건 선택';
      startBtn.textContent = '실행 시작 (' + checked.size + '건)';
      manualBtn.disabled = checked.size !== 1;
    };
    const allowed = (c) => only.value === 'ALL' ? c.tcStatus !== 'RETIRED' : c.tcStatus === 'READY';
    const visible = (sc, c) => {
      const t = q.value.trim().toLowerCase();
      if (t && !((c.tcName || '') + ' ' + c.tcId + ' ' + (sc.scenarioName || '')).toLowerCase().includes(t)) return false;
      if (last.value === 'NONE') return !c.lastStatus;
      if (last.value) return c.lastStatus === last.value;
      return true;
    };
    function drawTree() {
      tree.textContent = '';
      let shown = 0;
      let menu = null;
      let nth = 0;
      let headed = null;
      for (const sc of data.scenarios) {
        const cases = sc.cases.filter((c) => visible(sc, c));
        if (sc.menuKey !== menu) {
          menu = sc.menuKey;
          nth = 0;
        }
        nth++;
        if (!cases.length) continue;
        if (sc.menuKey && headed !== sc.menuKey) {
          headed = sc.menuKey;
          // screen heading: its functions run in this order (조회 → 등록 → 수정 → 엑셀 → 삭제, or as saved)
          const h = el('div', 'ex-menu');
          h.dataset.menu = sc.menuKey;
          const same = data.scenarios.filter((x) => x.menuKey === sc.menuKey);
          h.append(el('span', 'grow', sc.menuPath), el('span', 'muted', same.length + '개 기능 · ' + (same.some((x) => x.execOrder != null) ? '지정 순서' : '기본 순서')));
          if (same.length > 1) h.appendChild(button('실행 순서', 'btn-sm btn-sec', () => orderDialog(sc.menuKey, sc.menuPath), 'ex-order-' + same[0].scenarioId));
          tree.appendChild(h);
        }
        const d = el('details');
        d.open = data.scenarios.length <= 8 || !!q.value.trim();
        const s = el('summary');
        const all = el('input');
        all.type = 'checkbox';
        const selectable = cases.filter(allowed);
        all.checked = selectable.length > 0 && selectable.every((c) => checked.has(c.tcId));
        all.disabled = !selectable.length;
        all.addEventListener('click', (e) => e.stopPropagation());
        all.addEventListener('change', () => {
          selectable.forEach((c) => (all.checked ? checked.add(c.tcId) : checked.delete(c.tcId)));
          persist();
          drawTree();
        });
        if (sc.menuKey) s.appendChild(el('span', 'ex-ord', String(nth)));
        s.append(all, el('span', 'grow', (sc.bizCode ? '[' + sc.bizCode + '] ' : '') + sc.scenarioName),
          badge(Tg.STATUS, sc.status), el('span', 'muted', cases.length + 'TC'));
        if (sc.kind) s.appendChild(el('span', 'badge b-none', sc.kind));
        if (sc.stale) s.appendChild(el('span', 'badge b-stale', '소스 변경'));
        d.appendChild(s);
        for (const c of cases) {
          shown++;
          const l = el('label', 'tc' + (allowed(c) ? '' : ' off'));
          const cb = el('input');
          cb.type = 'checkbox';
          cb.checked = checked.has(c.tcId);
          cb.disabled = !allowed(c);
          cb.dataset.testid = 'ex-tc-' + c.tcId;
          cb.addEventListener('change', () => {
            cb.checked ? checked.add(c.tcId) : checked.delete(c.tcId);
            persist();
          });
          l.append(cb, el('span', 'muted', '#' + c.tcNo), el('span', 'grow', c.tcName), el('span', 'badge b-none', c.execChannel),
            el('span', 'muted', (Tg.TYPE[c.tcType] || c.tcType) + ' · ' + (c.stepCnt || 0) + '단계'));
          if (c.tcStatus !== 'READY') l.appendChild(badge(Tg.STATUS, c.tcStatus));
          if (c.lastStatus) {
            const b = badge(RES, c.lastStatus);
            b.title = '최근 결과 ' + dt(c.lastDate) + ' ' + c.lastResultId;
            b.style.cursor = 'pointer';
            b.addEventListener('click', (e) => {
              e.preventDefault();
              go('detail', { result: c.lastResultId });
            });
            l.appendChild(b);
          }
          d.appendChild(l);
        }
        tree.appendChild(d);
      }
      if (!shown) {
        tree.appendChild(el('p', 'ex-empty', data.scenarios.length
          ? '조건에 맞는 TC가 없습니다.' : '테스트 케이스가 없습니다. 작업 지시 › 5~7단계(시나리오·케이스·데이터 생성)를 먼저 진행하세요.'));
      }
    }
    async function reload() {
      data = await Api.get(pj() + '/exec-targets' + runQ('?'));
      drawTree();
    }

    /** Run order of one screen's functions: ▲▼ to move, [기본 순서] back to 조회 → 등록 → 수정 → 엑셀 → 삭제. */
    async function orderDialog(menuKey, menuPath) {
      if (!Tg.needUser()) return;
      let g;
      try {
        g = (await Api.get(pj() + '/exec-order' + runQ('?'))).groups.find((x) => x.menuKey === menuKey);
      } catch (e) {
        Tg.showError(e, '실행 순서 불러오기 실패');
        return;
      }
      if (!g) return;
      const items = g.scenarios.slice();
      const body = el('div', 'ex-order');
      body.appendChild(el('p', 'muted', menuPath + ' — 한 번에 실행할 때 위에서부터 차례로 실행합니다. '
        + '등록한 데이터를 수정·삭제가 이어서 쓰도록 등록 → 수정 → 삭제 순서를 권장합니다.'));
      const list = el('ol', 'ex-order-list');
      body.appendChild(list);
      const draw = () => {
        list.textContent = '';
        items.forEach((s, i) => {
          const li = el('li');
          li.dataset.testid = 'ex-order-item-' + s.scenarioId;
          const up = button('▲', 'btn-sm btn-sec', () => { [items[i - 1], items[i]] = [items[i], items[i - 1]]; draw(); }, 'ex-order-up-' + s.scenarioId);
          const down = button('▼', 'btn-sm btn-sec', () => { [items[i + 1], items[i]] = [items[i], items[i + 1]]; draw(); }, 'ex-order-down-' + s.scenarioId);
          up.disabled = i === 0;
          down.disabled = i === items.length - 1;
          li.append(el('span', 'grow', s.scenarioName + ' '), el('span', 'badge b-none', s.kind), el('span', 'muted', s.scenarioId), up, down);
          list.appendChild(li);
        });
      };
      draw();
      const r = await Tg.dialog('화면 기능 실행 순서', body, [['저장', 'save', 'ex-order-save'], ['기본 순서로', 'reset', 'ex-order-reset'], ['취소', false]], null, true);
      if (!r) return;
      try {
        await Api.put(pj() + '/exec-order', r === 'reset' ? { menuKey, reset: true } : { menuKey, scenarioIds: items.map((s) => s.scenarioId) });
        await reload();
      } catch (e) {
        Tg.showError(e, '실행 순서 저장 실패');
      }
    }

    tools.append(
      button('보이는 TC 모두 선택', 'btn-sm btn-sec', () => {
        data.scenarios.forEach((sc) => sc.cases.filter((c) => visible(sc, c) && allowed(c)).forEach((c) => checked.add(c.tcId)));
        persist();
        drawTree();
      }, 'ex-sel-all'),
      button('선택 해제', 'btn-sm btn-sec', () => {
        checked.clear();
        persist();
        drawTree();
      }, 'ex-sel-none'),
      count);
    [q, last].forEach((x) => x.addEventListener('input', drawTree));
    only.addEventListener('change', () => {
      localStorage.setItem('TM_EX_ONLY', only.value);
      if (only.value === 'READY') {
        data.scenarios.forEach((sc) => sc.cases.forEach((c) => !allowed(c) && checked.delete(c.tcId)));
      }
      kindSel.value = only.value === 'ALL' ? 'TRIAL' : kindSel.value;
      persist();
      drawTree();
    });

    // ---- settings
    const saved = JSON.parse(localStorage.getItem('TM_EX_OPTS') || '{}');
    const opts = el('div', 'ex-opts');
    right.appendChild(opts);
    const envSel = select([['', '불러오는 중…']], '');
    envSel.dataset.testid = 'ex-env';
    const envHint = el('p', 'ex-hint', '');
    const envRow = el('div');
    envRow.append(field('테스트 환경 (테스트 대상 서버)', envSel), envHint);
    const envLink = el('a', null, '테스트 환경 설정 (Test Manager 홈)');
    envLink.href = '../index.html#settings-test-env';
    envRow.appendChild(envLink);
    opts.appendChild(envRow);
    const modeSel = select([['AUTO', '자동 — Test Manager가 API 호출·DB 확인·판정'], ['ASSIST', '보조 — 사람이 화면 조작, 확인은 자동'],
      ['MANUAL', '수동 — 사람이 수행하고 판정 기록']], saved.mode || 'AUTO');
    modeSel.dataset.testid = 'ex-mode';
    const kindSel = select([['OFFICIAL', '정식 실행 (확정 TC, 통계 반영)'], ['TRIAL', '시험 실행 (초안 TC 허용, 통계 제외)']],
      only.value === 'ALL' ? 'TRIAL' : saved.kind || 'OFFICIAL');
    kindSel.dataset.testid = 'ex-kind';
    const r1 = el('div', 'row');
    r1.append(field('실행 방법', modeSel), field('실행 구분', kindSel));
    opts.appendChild(r1);
    const modeHint = el('p', 'ex-hint', '');
    opts.appendChild(modeHint);
    const syncMode = () => {
      modeHint.textContent = {
        AUTO: 'API·버튼 처리 단계는 대상 서버에 HTTP 요청으로 실행하고, DB 확인은 검증 SQL로 판정합니다. 배치는 시스템 규칙의 실행 요청으로 실행하고 실행 전후 데이터를 비교합니다. 화면만 확인하는 단계와 MQ는 사람 확인을 기다립니다.',
        ASSIST: '화면 조작 단계마다 안내(메뉴·입력값·버튼·기대 결과)를 보여주고 사람이 판정합니다. DB 확인 단계는 자동으로 판정합니다.',
        MANUAL: '모든 단계를 사람이 수행·판정합니다 (DB 확인 단계는 검증 DB가 있으면 자동). 환경 없이도 실행할 수 있습니다.',
      }[modeSel.value];
    };
    modeSel.addEventListener('change', syncMode);
    syncMode();

    // AI
    const aiBox = el('div', 'ex-ai');
    aiBox.appendChild(el('h4', null, 'AI (LLM) 사용'));
    const aiSel = select([['AUTO', '설정값 사용'], ['ON', 'AI 사용'], ['OFF', 'AI 끄기 (규칙만)']], saved.ai || 'AUTO');
    aiSel.dataset.testid = 'ex-ai';
    aiBox.appendChild(field('AI', aiSel));
    const aiInfo = el('p', 'note', '');
    aiBox.appendChild(aiInfo);
    const chk = (key, label, desc, dflt) => {
      const l = el('label', 'ex-check');
      const c = el('input');
      c.type = 'checkbox';
      c.checked = saved[key] ?? dflt;
      c.dataset.testid = 'ex-opt-' + key;
      const t = el('span', null, label);
      t.appendChild(el('small', null, desc));
      l.append(c, t);
      aiBox.appendChild(l);
      return c;
    };
    const aiRequest = chk('aiRequest', '요청 구성 보조', 'API 메서드·전송 방식·파라미터를 AI가 다듬습니다 (명세에 없는 파라미터는 버림).', true);
    const aiAnalyze = chk('aiAnalyze', '실패 원인 분석', 'FAIL·BLOCK 결과의 원인 분류(APP/SPEC/ENV/DATA)와 결함 초안을 만듭니다.', true);
    const aiAuto = chk('aiAutoConfirm', '문장 기대 결과 자동 확정 (신뢰도 높음일 때)',
      '끄면 AI 판정은 "제안"으로만 표시되고 사람이 확정합니다 (권장).', false);
    opts.appendChild(aiBox);
    // test data: fit the search inputs of query TCs to the DB, add data for the login user when there is none
    const dataBox = el('div', 'ex-ai');
    dataBox.appendChild(el('h4', null, '테스트 데이터'));
    const dchk = (key, label, desc, dflt) => {
      const l = el('label', 'ex-check');
      const c = el('input');
      c.type = 'checkbox';
      c.checked = saved[key] ?? dflt;
      c.dataset.testid = 'ex-opt-' + key;
      const t = el('span', null, label);
      t.appendChild(el('small', null, desc));
      l.append(c, t);
      dataBox.appendChild(l);
      return c;
    };
    const dataFit = dchk('dataFit', '조회 조건을 실제 데이터에 맞춤',
      '실행 전에 화면의 조회 SQL로 대상 DB를 확인해, 조회되지 않는 검색 조건(연도·종류 등)을 데이터가 있는 값으로 바꿉니다.', true);
    const dataGen = dchk('dataGen', '데이터가 없으면 테스트 데이터 생성 (대상 DB에 INSERT)',
      '로그인 사용자로 조회되는 데이터가 전혀 없으면, 다른 사용자의 행을 로그인 사용자로 복사해 넣습니다. 넣은 행과 삭제 SQL은 실행 결과에 남습니다.', true);
    dataFit.addEventListener('change', () => { dataGen.disabled = !dataFit.checked; });
    dataGen.disabled = !dataFit.checked;
    opts.appendChild(dataBox);
    const base = select([['AUTO', '자동 (INSERT 검증은 실행 전·후 차이로 판정)'], ['NONE', '사용 안 함']], saved.baseline || 'AUTO');
    opts.appendChild(field('기준선', base));

    const acts = el('div', 'ex-actions');
    const startBtn = button('실행 시작', null, () => busy(startBtn, start), 'ex-start');
    const manualBtn = button('수동 결과 등록', 'btn-sec', () => manualResult([...checked][0], envSel.value), 'ex-manual');
    acts.append(startBtn, manualBtn);
    right.appendChild(acts);
    right.appendChild(el('p', 'ex-hint', '판정 원칙: PASS·FAIL·BLOCK은 HTTP 결과·검증 SQL 기대값(규칙) 또는 사람이 정합니다. '
      + 'AI는 요청 구성·판정 제안·원인 분석만 하며 결과에 "AI 제안"으로 표시됩니다.'));

    async function start() {
      if (!checked.size) {
        Tg.info('실행 대상 없음', '왼쪽에서 실행할 테스트 케이스를 선택하세요.');
        return;
      }
      if (!Tg.needUser()) return;
      if (modeSel.value !== 'MANUAL' && !envSel.value) {
        Tg.info('테스트 환경 필요', '자동·보조 실행에는 테스트 환경이 필요합니다. Test Manager 홈에서 테스트 환경을 등록하세요.');
        return;
      }
      const o = {
        mode: modeSel.value, kind: kindSel.value, ai: aiSel.value, aiRequest: aiRequest.checked, aiAnalyze: aiAnalyze.checked,
        aiAutoConfirm: aiAuto.checked, baseline: base.value, dataFit: dataFit.checked, dataGen: dataFit.checked && dataGen.checked,
      };
      localStorage.setItem('TM_EX_OPTS', JSON.stringify(o));
      const run = await Api.post(pj() + '/exec-runs', {
        envId: envSel.value || null, mode: o.mode, kind: o.kind, tcIds: [...checked], analysisRunId: $('ex-run').value || null,
        options: { ai: o.ai, aiRequest: o.aiRequest, aiAnalyze: o.aiAnalyze, aiAutoConfirm: o.aiAutoConfirm, baseline: o.baseline,
          dataFit: o.dataFit, dataGen: o.dataGen },
      });
      if (run.skipped && run.skipped.length) {
        await Tg.info('일부 TC 제외', el('div', null, run.skipped.map((s) => s.tcId + ': ' + s.reason).join('\n')));
      }
      go('runs', { run: run.execRunId });
    }

    persist();
    try {
      const [t, envs, runs] = await Promise.all([
        Api.get(pj() + '/exec-targets' + runQ('?')), Api.get(pj() + '/test-envs'), Api.get(pj() + '/exec-runs?limit=1' + runQ('&'))]);
      data = t;
      drawTree();
      envSel.textContent = '';
      envSel.appendChild(Object.assign(el('option', null, envs.envs.length ? '선택' : '등록된 환경 없음 (수동만 가능)'), { value: '' }));
      for (const e of envs.envs.filter((x) => x.useYn !== 'N')) {
        envSel.appendChild(Object.assign(el('option', null, e.envName + ' · ' + e.baseUrl), { value: e.envId }));
      }
      // last choice > the system's default environment (system management › 실행 환경) > the only environment
      const sys = await Tg.systemInfo(project());
      const has = (id) => id && [...envSel.options].some((o) => o.value === String(id));
      if (has(saved.envId)) envSel.value = String(saved.envId);
      else if (sys && has(sys.defaultEnvId)) envSel.value = String(sys.defaultEnvId);
      else if (envs.envs.length === 1) envSel.value = String(envs.envs[0].envId);
      const showEnv = () => {
        const e = envs.envs.find((x) => String(x.envId) === envSel.value);
        envHint.textContent = !e ? '' : '인증 ' + (e.authKind || 'NONE') + ' · 검증 DB ' + ({ GLOBAL: '홈 대상 DB', OWN: '환경 전용 DB', NONE: '없음 (DB 확인은 사람이)' }[e.dbMode] || e.dbMode)
          + (e.lastCheckOk === 'N' ? ' · 마지막 점검 실패' : e.lastCheckOk === 'Y' ? ' · 마지막 점검 정상' : '');
        const o = JSON.parse(localStorage.getItem('TM_EX_OPTS') || '{}');
        o.envId = envSel.value;
        localStorage.setItem('TM_EX_OPTS', JSON.stringify(o));
      };
      envSel.addEventListener('change', showEnv);
      showEnv();
      const ai = runs.ai || {};
      aiInfo.textContent = ai.enabled ? '사용 모델: ' + ai.engine + ' · ' + ai.model + ' (Test Manager 홈 › AI 설정)' : 'AI 꺼짐: ' + (ai.reason || '설정에서 AI가 비활성화됨');
    } catch (e) {
      tree.appendChild(el('p', 'tg-err', e.message));
    }
  }

  // ---- R3 manual registration

  async function manualResult(tcId, envId) {
    if (!tcId || !Tg.needUser()) return;
    const body = el('div', 'ex-form');
    const st = select([['PASS', 'PASS'], ['FAIL', 'FAIL'], ['BLOCK', 'BLOCK (수행 불가)']], 'PASS');
    const kind = select([['OFFICIAL', '정식'], ['TRIAL', '시험']], 'OFFICIAL');
    const date = input('date', new Date().toISOString().slice(0, 10));
    const sum = input('textarea', '', { placeholder: '수행 내용과 결과 (필수)' });
    const note = input('textarea', '', { placeholder: '비고' });
    body.append(el('p', 'full muted', 'TC ' + tcId + ' 의 수행 결과를 직접 기록합니다 (실행 방법: 수동). 증빙은 등록 후 결과 상세에서 첨부합니다.'),
      field('판정', st), field('구분', kind), field('수행일', date));
    const f1 = field('결과 요약', sum);
    f1.classList.add('full');
    const f2 = field('비고', note);
    f2.classList.add('full');
    body.append(f1, f2);
    const ok = await Tg.dialog('수동 결과 등록', body, [['등록', true, 'ex-manual-ok'], ['취소', false]], () => {
      if (!sum.value.trim()) {
        sum.focus();
        return false;
      }
      return true;
    }, true);
    if (!ok) return;
    try {
      const r = await Api.post(pj() + '/test-results', {
        tcId, status: st.value, kind: kind.value, execDate: date.value, summary: sum.value.trim(), note: note.value.trim(), envId: envId || null,
      });
      go('detail', { result: r.result.resultId });
    } catch (e) {
      Tg.showError(e, '등록 실패');
    }
  }

  // ================================================================== 실행 이력

  async function renderRuns() {
    const grid = el('div', 'ex-grid');
    $('ex-main').appendChild(grid);
    const left = box('실행 작업', grid);
    const right = box(null, grid);
    const wrap = el('div', 'ex-scroll');
    left.appendChild(wrap);
    let sel = state.run ? Number(state.run) : null;

    async function drawList() {
      let data;
      try {
        data = await Api.get(pj() + '/exec-runs?limit=50' + runQ('&'));
      } catch (e) {
        wrap.textContent = '';
        wrap.appendChild(el('p', 'tg-err', e.message));
        return;
      }
      wrap.textContent = '';
      const t = table(['#', '상태', '환경', '방법', '구분', '진행', '요청', '시작']);
      t.dataset.testid = 'ex-runs';
      for (const r of data.runs) {
        const prog = el('div');
        prog.appendChild(bar(r.passCnt, r.failCnt, r.blockCnt, r.waitCnt, r.totalCnt));
        prog.appendChild(el('span', 'muted', r.doneCnt + '/' + r.totalCnt + ' · P' + r.passCnt + ' F' + r.failCnt + ' B' + r.blockCnt
          + (r.waitCnt ? ' · 대기 ' + r.waitCnt : '')));
        const tr = row(t, [String(r.execRunId), badge(RUN, r.status), r.envName || '-', MODE[r.execMode], KIND[r.runKind], prog, r.requestedBy,
          dt(r.startedAt || r.requestedAt)], 'click' + (r.execRunId === sel ? ' sel' : ''));
        tr.addEventListener('click', () => {
          sel = r.execRunId;
          setHash({ run: sel });
          drawList();
        });
      }
      if (!data.runs.length) wrap.appendChild(el('p', 'ex-empty', '실행 이력이 없습니다. [실행] 탭에서 시작하세요.'));
      else wrap.appendChild(t);
      if (!sel && data.runs.length) sel = data.runs[0].execRunId;
      await drawRun();
      if (data.runs.some((r) => ['QUEUED', 'PRECHECK', 'RUNNING'].includes(r.status) || r.active)) later(drawList, 3000);
    }

    async function drawRun() {
      right.textContent = '';
      if (!sel) {
        right.appendChild(el('p', 'ex-empty', '실행 작업을 선택하세요.'));
        return;
      }
      let d;
      try {
        d = await Api.get('/api/v1/exec-runs/' + sel);
      } catch (e) {
        right.appendChild(el('p', 'tg-err', e.message));
        return;
      }
      const r = d.run;
      const head = el('div', 'ex-head');
      head.append(el('h2', null, '실행 #' + r.execRunId), badge(RUN, r.status), el('span', 'muted', MODE[r.execMode] + ' · ' + KIND[r.runKind]));
      right.appendChild(head);
      const meta = el('div', 'ex-meta');
      const m = (k, v) => {
        const s = el('div');
        s.append(el('span', null, k), document.createTextNode(v == null ? '-' : String(v)));
        meta.appendChild(s);
      };
      m('환경', r.envName || '(없음)');
      m('요청', r.requestedBy + ' · ' + dt(r.requestedAt));
      m('종료', dt(r.finishedAt));
      m('AI', (r.options && r.options.ai) || 'AUTO');
      if (r.sourceRunId) m('원 실행', '#' + r.sourceRunId);
      right.appendChild(meta);
      right.appendChild(bar(r.passCnt, r.failCnt, r.blockCnt, r.waitCnt, r.totalCnt));
      if (r.errorMsg) right.appendChild(el('p', 'tg-err', r.errorMsg));
      if (r.precheck && r.precheck.steps) {
        const ul = el('ul', 'ex-judge');
        r.precheck.steps.forEach((s) => ul.appendChild(el('li', s.result === 'FAIL' ? 'ng' : 'ok', (s.label || s.key) + ' ' + s.result + ' — ' + (s.message || ''))));
        const det = el('details');
        det.appendChild(el('summary', null, '환경 사전 점검 ' + (r.precheck.ok === false ? '실패' : '결과')));
        det.appendChild(ul);
        det.open = r.precheck.ok === false;
        right.appendChild(det);
      }
      const acts = el('div', 'ex-actions');
      if (!['DONE', 'CANCELLED', 'FAILED'].includes(r.status)) {
        const c = button('실행 취소', 'btn-sec', () => busy(c, async () => {
          if (!Tg.needUser()) return;
          if (!(await Tg.dialog('실행 취소', el('p', null, '진행 중인 TC는 현재 단계 후 멈추고, 남은 TC는 BLOCK(취소)으로 끝납니다.'), [['취소 실행', true], ['닫기', false]]))) return;
          await Api.post('/api/v1/exec-runs/' + r.execRunId + '/cancel');
          drawList();
        }), 'ex-run-cancel');
        acts.appendChild(c);
      }
      if (r.failCnt + r.blockCnt > 0 && ['DONE', 'CANCELLED', 'FAILED', 'WAITING_USER'].includes(r.status)) {
        const b = button('FAIL·BLOCK 다시 실행', null, () => busy(b, async () => {
          if (!Tg.needUser()) return;
          const n = await Api.post('/api/v1/exec-runs/' + r.execRunId + '/rerun', {});
          sel = n.execRunId;
          setHash({ run: sel });
          drawList();
        }), 'ex-run-rerun');
        acts.appendChild(b);
      }
      const fl = button('결과 조회에서 보기', 'btn-sec', () => go('results', { runId: r.execRunId }));
      acts.appendChild(fl);
      right.appendChild(acts);
      const t = table(['#', '결과', 'TC', '요약', '시간']);
      for (const x of d.results) {
        const tr = row(t, [x.seqInRun, badge(RES, x.execStatus), x.tcName, x.resultSummary || '', ms(x.elapsedMs)],
          'click' + (x.validYn === 'N' ? ' invalid' : ''));
        tr.title = x.tcId + ' · ' + x.resultId;
        tr.addEventListener('click', () => go('detail', { result: x.resultId, back: 'runs', run: r.execRunId }));
      }
      const sc = el('div', 'ex-scroll');
      sc.appendChild(t);
      right.appendChild(sc);
      if (d.results.some((x) => x.execStatus === 'WAITING')) {
        right.appendChild(el('p', 'ex-hint', '확인 대기 결과를 눌러 대기 중인 단계를 판정하면 이어서 실행됩니다.'));
      }
    }
    drawList();
  }

  // ================================================================== 결과 조회

  async function renderResults() {
    const b = box('테스트 결과');
    const f = el('div', 'ex-filters');
    const saved = { status: '', kind: '', valid: 'Y', q: '', from: '', to: '', ...state };
    const st = select([['', '전체'], ['PASS', 'PASS'], ['FAIL', 'FAIL'], ['BLOCK', 'BLOCK'], ['WAITING', '확인 대기'], ['RUNNING', '실행 중']], saved.status);
    const kind = select([['', '전체'], ['OFFICIAL', '정식'], ['TRIAL', '시험']], saved.kind);
    const valid = select([['Y', '유효'], ['N', '무효'], ['', '전체']], saved.valid);
    const q = input('search', saved.q, { placeholder: 'TC·시나리오·결과 ID' });
    const from = input('date', saved.from);
    const to = input('date', saved.to);
    const runId = input('text', saved.runId || '', { placeholder: '#', size: 5 });
    f.append(field('결과', st), field('구분', kind), field('유효', valid), field('검색', q), field('시작일', from), field('종료일', to), field('실행 #', runId));
    const s = button('조회', null, () => draw(), 'ex-res-search');
    f.appendChild(s);
    b.appendChild(f);
    const wrap = el('div', 'ex-scroll');
    b.appendChild(wrap);
    q.addEventListener('keydown', (e) => e.key === 'Enter' && draw());
    async function draw() {
      const p = new URLSearchParams();
      const v = { status: st.value, kind: kind.value, valid: valid.value, q: q.value.trim(), from: from.value, to: to.value, runId: runId.value.trim() };
      Object.entries(v).forEach(([k, x]) => x && p.set(k, x));
      state = v;
      setHash(v);
      wrap.textContent = '';
      try {
        if ($('ex-run').value) p.set('analysisRunId', $('ex-run').value);
        const d = await Api.get(pj() + '/test-results?' + p.toString());
        const t = table(['결과 ID', '판정', 'TC', '시나리오', '방법', '구분', '실행', '수행자', '실행일', '요약', '결함']);
        t.dataset.testid = 'ex-results';
        for (const x of d.results) {
          const tr = row(t, [x.resultId, badge(RES, x.execStatus), x.tcName, x.scenarioName, MODE[x.execMode], KIND[x.resultKind],
            x.execRunId ? '#' + x.execRunId : '수동', x.executorId, dt(x.execDate), x.resultSummary || '', x.defectCnt ? String(x.defectCnt) : ''],
          'click' + (x.validYn === 'N' ? ' invalid' : ''));
          tr.addEventListener('click', () => go('detail', { result: x.resultId, back: 'results' }));
        }
        if (!d.results.length) wrap.appendChild(el('p', 'ex-empty', '결과가 없습니다.'));
        else wrap.appendChild(t);
      } catch (e) {
        wrap.appendChild(el('p', 'tg-err', e.message));
      }
    }
    draw();
  }

  // ================================================================== 결과 상세

  async function renderDetail(resultId) {
    const main = $('ex-main');
    let d;
    try {
      d = await Api.get('/api/v1/test-results/' + enc(resultId));
    } catch (e) {
      box().appendChild(el('p', 'tg-err', e.message));
      return;
    }
    if (tab !== 'detail' || state.result !== resultId) return;
    main.textContent = '';
    const r = d.result;
    const b = box(null);
    const head = el('div', 'ex-head');
    const back = button('← 목록', 'btn-sm btn-sec', () => (state.back === 'runs' ? go('runs', { run: state.run }) : go('results')), 'ex-back');
    head.append(back, el('h2', null, r.tcName), badge(RES, r.execStatus), el('span', 'muted', r.resultId));
    if (r.validYn === 'N') head.appendChild(el('span', 'badge b-stale', '무효'));
    if (r.staleYn === 'Y') head.appendChild(el('span', 'badge b-warn', '실행 당시 소스 변경 감지'));
    b.appendChild(head);
    const meta = el('div', 'ex-meta');
    const m = (k, v) => {
      const s = el('div');
      s.append(el('span', null, k), document.createTextNode(v == null || v === '' ? '-' : String(v)));
      meta.appendChild(s);
    };
    m('TC', r.tcId);
    m('시나리오', r.scenarioName);
    m('유형/기대', (Tg.TYPE[r.tcType] || r.tcType) + ' / ' + (Tg.EXPECT[r.expectedKind] || r.expectedKind));
    m('채널', r.execChannel);
    m('방법/구분', MODE[r.execMode] + ' / ' + KIND[r.resultKind]);
    m('환경', r.envName);
    m('실행', r.execRunId ? '#' + r.execRunId : '수동 등록');
    m('수행자', r.executorId);
    m('실행일', dt(r.execDate));
    m('소요', ms(r.elapsedMs));
    m('명세 버전', r.specVersion);
    m('판정 규칙', r.judgeVer);
    b.appendChild(meta);
    if (r.resultSummary) b.appendChild(el('p', null, r.resultSummary));
    if (r.validYn === 'N') b.appendChild(el('p', 'tg-err', '무효 사유: ' + r.invalidReason + ' (' + r.invalidBy + ' · ' + dt(r.invalidAt) + ')'));

    // actions
    const acts = el('div', 'ex-actions');
    if (['FAIL', 'BLOCK'].includes(r.execStatus) && r.validYn !== 'N') {
      acts.appendChild(button('결함 등록', null, () => defectDialog(r), 'ex-defect'));
    }
    if (['PASS', 'FAIL', 'BLOCK'].includes(r.execStatus)) {
      const again = button('다시 실행', 'btn-sec', () => busy(again, async () => {
        if (!Tg.needUser()) return;
        const run = await Api.post(pj() + '/exec-runs', {
          envId: r.envId || null, mode: r.execMode, kind: r.resultKind, tcIds: [r.tcId], options: JSON.parse(localStorage.getItem('TM_EX_OPTS') || '{}'),
        });
        go('runs', { run: run.execRunId });
      }), 'ex-again');
      acts.appendChild(again);
      if (r.validYn !== 'N') acts.appendChild(button('무효 처리', 'btn-sec', () => invalidate(r), 'ex-invalidate'));
    }
    const up = button('증빙 첨부', 'btn-sec', () => uploadEvidence('/api/v1/test-results/' + enc(r.resultId) + '/evidence', () => renderDetail(resultId)), 'ex-upload');
    acts.appendChild(up);
    if (r.execStatus === 'WAITING' || r.execStatus === 'RUNNING' || r.execStatus === 'QUEUED') {
      acts.appendChild(button('새로 고침', 'btn-sec', () => renderDetail(resultId)));
    }
    b.appendChild(acts);

    // AI analysis
    if (r.aiAnalysis) b.appendChild(aiAnalysis(r.aiAnalysis));

    // steps
    const sb = box('실행 단계', main);
    const queries = d.queries || [];
    const specSteps = (r.spec && r.spec.steps) || [];
    const recorded = new Map(d.steps.map((s) => [s.stepSeq, s]));
    if (recorded.has(0)) {
      // data preparation before the steps (precondition: the target row of an UPDATE / DELETE test)
      const prep = (r.spec && r.spec.dataPrep) || {};
      sb.appendChild(stepView(r, { seq: 0, action: 'PREP', desc: '테스트 데이터 준비 — ' + (prep.note || '대상 행 선택') }, recorded.get(0), [], []));
    }
    for (const sp of specSteps) {
      const s = recorded.get(sp.seq);
      sb.appendChild(stepView(r, sp, s, queries.filter((q) => q.stepSeq === sp.seq),
        (d.evidence || []).filter((e) => e.stepSeq === sp.seq && e.kind === 'SCREENSHOT')));
    }
    if (d.diffs && d.diffs.length) main.appendChild(diffBox(d.diffs));
    if (!specSteps.length) sb.appendChild(el('p', 'ex-empty', r.execMode === 'MANUAL' && !r.execRunId ? '수동 등록 결과입니다 (단계 기록 없음).' : '단계 없음'));

    // evidence + defects + history
    const grid = el('div', 'ex-grid');
    main.appendChild(grid);
    const eb = box('증빙', grid);
    if (!d.evidence.length) eb.appendChild(el('p', 'muted', '첨부 없음 (HTTP 요청·응답과 SQL 결과는 단계 기록에 저장됩니다)'));
    for (const e of d.evidence) {
      const a = el('a', null, e.fileName);
      a.href = Api.base + '/api/v1/evidence/' + e.evidenceId;
      Tg.viewerLink(a);
      const p = el('p');
      p.append(a, el('span', 'muted', ' ' + e.kind + (e.stepSeq ? ' · 단계 ' + e.stepSeq : '') + ' · ' + e.regId + ' · ' + dt(e.regDt)));
      eb.appendChild(p);
    }
    const db = box('결함 · 같은 TC 이력', grid);
    for (const x of d.defects) {
      const a = el('a', null, x.defectId + ' ' + x.defectTitle);
      a.href = 'defect.html#project=' + enc(project()) + '&defect=' + enc(x.defectId);
      const p = el('p');
      p.append(a, el('span', 'muted', ' ' + x.status + ' · ' + x.relation));
      db.appendChild(p);
    }
    if (!d.defects.length) db.appendChild(el('p', 'muted', '연결된 결함 없음'));
    const t = table(['결과', '판정', '구분', '방법', '실행일']);
    for (const h of d.history) {
      const tr = row(t, [h.resultId, badge(RES, h.execStatus), KIND[h.resultKind], MODE[h.execMode], dt(h.execDate)],
        'click' + (h.resultId === r.resultId ? ' sel' : '') + (h.validYn === 'N' ? ' invalid' : ''));
      tr.addEventListener('click', () => go('detail', { result: h.resultId, back: state.back }));
    }
    db.appendChild(t);

    if (['WAITING', 'RUNNING', 'QUEUED'].includes(r.execStatus) && r.execRunId) {
      later(() => tab === 'detail' && state.result === resultId && !document.querySelector('.ex-assist textarea:focus') && renderDetail(resultId),
        r.execStatus === 'WAITING' ? 8000 : 2500);
    }
  }

  function aiAnalysis(a) {
    const box = el('div', 'ex-ai');
    box.dataset.testid = 'ex-ai-analysis';
    box.appendChild(el('h4', null, 'AI 실패 원인 분석 (제안 · 판정에 쓰지 않음)'));
    if (a.error) {
      box.appendChild(el('p', 'muted', '분석 실패: ' + a.error));
      return box;
    }
    const cat = { APP: '애플리케이션 결함', SPEC: '테스트 명세 문제', ENV: '환경 문제', DATA: '테스트 데이터 문제' };
    box.appendChild(el('p', null, '분류: ' + (cat[a.category] || a.category || '-') + ' · 심각도 제안: ' + (a.severity || '-')));
    if (a.summary) box.appendChild(el('p', null, a.summary));
    if (a.cause) box.appendChild(el('p', null, '원인: ' + a.cause));
    if (Array.isArray(a.nextAction) && a.nextAction.length) {
      const ul = el('ul');
      a.nextAction.forEach((x) => ul.appendChild(el('li', null, x)));
      box.appendChild(ul);
    }
    box.appendChild(el('p', 'note', (a._model || '') + (a._latencyMs ? ' · ' + ms(a._latencyMs) : '')));
    return box;
  }

  function stepView(r, sp, s, qs, shots) {
    const waiting = s && s.status === 'WAITING_USER' && r.execStatus === 'WAITING' && r.waitingSeq === sp.seq;
    const w = el('div', 'ex-step' + (waiting ? ' waiting' : ''));
    w.dataset.testid = 'ex-step-' + sp.seq;
    const h = el('header');
    h.append(el('span', 'seq', String(sp.seq)), s ? badge(STEP, s.status) : el('span', 'badge b-none', '미실행'),
      el('span', 'badge b-none', ACTION[sp.action] || sp.action), el('span', 'msg', (s && s.message) || sp.desc || ''));
    if (s) h.appendChild(el('span', 'muted', (BY[s.executedBy] || s.executedBy) + (s.userId ? ' ' + s.userId : '') + ' · ' + ms(s.elapsedMs)));
    if (s && s.aiSuggest) h.appendChild(el('span', 'badge b-ai', 'AI ' + s.aiSuggest.verdict));
    h.addEventListener('click', () => w.classList.toggle('open'));
    w.appendChild(h);
    const body = el('div', 'body');
    w.appendChild(body);
    body.appendChild(el('p', null, sp.desc || ''));
    if (sp.expected) body.appendChild(el('p', null, '기대 결과: ' + (typeof sp.expected === 'string' ? sp.expected : JSON.stringify(sp.expected))));
    if (s && s.userNote) body.appendChild(el('p', null, '판정 메모: ' + s.userNote));
    if (waiting) body.appendChild(assistPanel(r, sp, s));
    if (s && s.aiSuggest && !waiting) body.appendChild(suggestion(s.aiSuggest));
    if (s && s.response && s.response.diff) body.appendChild(unitView(s.request || {}, s.response));
    if (s && s.request && !waiting && !(s.response && s.response.diff)) {
      body.appendChild(el('b', null, s.status === 'WAITING_USER' || s.executedBy === 'USER' ? '안내' : '요청'));
      body.appendChild(pre(s.request));
    }
    if (s && s.decision && s.decision.source !== 'RULE') {
      const det = el('details');
      det.appendChild(el('summary', null, '요청 결정 근거 (' + (s.decision.used === 'AI' ? 'AI 보조' : '규칙') + ')'));
      det.appendChild(pre(s.decision));
      body.appendChild(det);
    }
    if (s && s.response && s.response.bodyHead !== undefined) {
      body.appendChild(el('b', null, '응답 HTTP ' + s.response.status + (s.response.title ? ' · ' + s.response.title : '')));
      if (s.response.alerts) body.appendChild(el('p', 'tg-err', 'alert: ' + s.response.alerts.join(' / ')));
      body.appendChild(pre(s.response.bodyHead || ''));
    } else if (s && s.response && !waiting && !s.response.diff) {
      body.appendChild(browserView(s.response));
    }
    if (s && s.decision && s.decision.source === 'RULE') body.appendChild(ruleView(s.decision));
    if (shots && shots.length) body.appendChild(shotsView(shots));
    for (const q of qs) body.appendChild(queryView(q));
    return w;
  }

  /** A method run as a JUnit test: input values, then expected and actual result per item, differences first. */
  function unitView(q, r) {
    const b = el('div');
    b.dataset.testid = 'ex-unit';
    const SENT = { result: '결과', toEmail: '받는 주소', fromEmail: '보내는 주소', toUserName: '받는 사람 이름', fromUserName: '보내는 사람 이름', subject: '제목', body: '본문',
      contentType: '형식', attachments: '첨부' };
    const name = (p) => p.startsWith('sent') ? '외부 발송' + p.slice(4).replace(/\.(\w+)/g, (all, k) => SENT[k] ? ' ' + SENT[k] : all) : p.replace(/^return/, '반환값').replace(/^throws/, '예외').replace(/^calls/, '의존 서비스 호출');
    const val = (x, k) => (x[k] == null ? '' : x[k]) + (x[k + 'Type'] && x[k + 'Type'] !== '목록' ? ' (' + x[k + 'Type'] + ')' : '');
    const put = (title, t) => {
      const wrap = el('div', 'ex-scroll');
      wrap.appendChild(t);
      b.append(el('b', null, title), wrap);
    };
    if (q.outside) b.appendChild(el('p', 'muted', '상대 시스템: 모의 ' + (q.outside.kind === 'MAIL' ? '메일' : 'HTTP') + ' 서버, ' + Tg.outside(q.outside) + '. 실제로 보내지 않음'));
    (q.notes || []).forEach((n) => b.appendChild(el('p', 'tg-err', n)));
    if ((q.inputs || []).length) {
      const t = table(['입력값', '타입', '값']);
      q.inputs.forEach((x) => row(t, [x.path, x.type, x.value]));
      put('입력값', t);
    }
    const t = table(['항목', '기대값', '실제값', '판정']);
    const J = { SAME: '일치', DIFF: '불일치', SKIP: '비교 제외' };
    r.diff.slice().sort((x, y) => (y.result === 'DIFF') - (x.result === 'DIFF'))
      .forEach((x) => row(t, [name(x.path), val(x, 'want'), val(x, 'got'), el('span', x.result === 'DIFF' ? 'tg-err' : null, J[x.result])], x.result === 'DIFF' ? 'sel' : null));
    put('기대값과 실제값', t);
    if (r.thrownAt) b.appendChild(el('p', 'muted', '예외 발생 위치: ' + r.thrownAt.join(' ← ')));
    return b;
  }

  /** Rows a batch changed, per table; opened on demand. The cleanup SQL is text only: a person runs it. */
  function diffBox(diffs) {
    const ROLE = { WRITE: '처리 대상', READ: '읽기만', SIDE: '실행 기록' };
    const b = el('div', 'ex-box');
    b.dataset.testid = 'ex-diffs';
    b.appendChild(el('h3', null, '실행 전후 데이터'));
    const wrap = el('div', 'ex-scroll');
    const t = table(['회차', '테이블', '구분', '실행 전', '실행 후', '추가', '변경', '삭제', '비고']);
    const changed = (x) => (x.compareKind === 'COUNT' ? x.beforeCnt !== x.afterCnt : x.insCnt + x.updCnt + x.delCnt > 0);
    const same = diffs.filter((x) => x.tableRole === 'READ' && x.compareKind !== 'ERROR' && !changed(x));
    diffs.filter((x) => !same.includes(x)).forEach((x) => row(t, [x.runNo, x.tableName, ROLE[x.tableRole], x.beforeCnt, x.afterCnt, x.insCnt, x.updCnt, x.delCnt, x.note],
      changed(x) ? 'sel' : null));
    wrap.appendChild(t);
    b.appendChild(wrap);
    if (same.length) {
      const det = el('details');
      det.append(el('summary', null, '읽기만 하는 테이블 비교 ' + same.length + '건: 변화 없음'), el('p', 'muted', [...new Set(same.map((x) => x.tableName))].join(', ')));
      b.appendChild(det);
    }
    const rowText = (r) => Object.entries(r).filter(([, v]) => v != null).map(([k, v]) => k + '=' + v).join(', ');
    for (const x of diffs.filter((y) => y.rows)) {
      const det = el('details');
      det.appendChild(el('summary', null, x.tableName + (x.runNo > 1 ? ' (' + x.runNo + '회차)' : '') + ' 바뀐 행 보기'));
      [['inserted', '추가'], ['deleted', '삭제']].forEach(([k, label]) => (x.rows[k] || []).forEach((r) => det.appendChild(el('p', null, label + ': ' + rowText(r)))));
      (x.rows.updated || []).forEach((r) => det.appendChild(el('p', null, '변경: ' + rowText(r.key) + ' · '
        + Object.keys(r.before).map((c) => c + ' ' + (r.before[c] ?? '(없음)') + ' → ' + (r.after[c] ?? '(없음)')).join(', '))));
      b.appendChild(det);
    }
    const sql = diffs.filter((x) => x.cleanupSql).reverse().map((x) => '-- ' + x.tableName + (x.runNo > 1 ? ' ' + x.runNo + '회차' : '') + '\n' + x.cleanupSql);
    if (sql.length) {
      const det = el('details');
      det.append(el('summary', null, '추가된 행 정리 SQL'),
        el('p', 'ex-hint', 'Test Manager는 이 SQL을 실행하지 않습니다. 업무 DB 계정으로 확인한 뒤 직접 실행하세요. 외래 키가 있으면 순서를 바꿔야 할 수 있습니다.'),
        pre(sql.join('\n\n')));
      b.appendChild(det);
    }
    b.appendChild(el('p', 'ex-hint', '개인정보로 지정된 값은 ****로 표시합니다. 비교는 가리기 전 값으로 했습니다.'));
    return b;
  }

  /** What the browser runner (Phase 4) or the HTTP rule observed: page, HTTP status, dialogs, messages, input fields. */
  function browserView(o) {
    const box = el('div', 'ex-browser');
    const line = [o.url || o.responseUrl, o.title, o.status != null ? 'HTTP ' + o.status : (o.requestSent === false ? '요청 미전송' : null)]
      .filter(Boolean).join(' · ');
    if (line) box.appendChild(el('b', null, '화면: ' + line));
    const dl = (o.dialogs || []).map((d) => (d.type ? d.type + ' ' : '') + "'" + (d.message != null ? d.message : d) + "'");
    if (dl.length) box.appendChild(el('p', 'tg-err', '대화상자: ' + dl.join(' / ')));
    if (o.messages && o.messages.length) box.appendChild(el('p', null, '화면 메시지: ' + o.messages.join(' / ')));
    if (Array.isArray(o.fields) && o.fields.length) {
      const t = el('table', 'ex-kv');
      const hr = el('tr');
      ['항목', '결과', '요소'].forEach((c) => hr.appendChild(el('th', null, c)));
      t.appendChild(hr);
      o.fields.forEach((f) => {
        const tr = el('tr');
        tr.append(el('td', null, f.key), el('td', f.ok ? null : 'tg-err', f.ok ? (f.how || 'OK') : (f.skipped || f.error || '실패')),
          el('td', null, f.locator || (f.tried ? f.tried.slice(0, 3).join(' | ') : '')));
        t.appendChild(tr);
      });
      box.appendChild(t);
    }
    if (o.tried) box.appendChild(el('p', 'muted', '시도한 위치: ' + o.tried.slice(0, 6).join(' | ')));
    return box;
  }

  function ruleView(j) {
    const box = el('div', 'ex-ai ex-rule');
    box.appendChild(el('h4', null, '규칙 판정: ' + j.verdict + ' (신뢰도 ' + (j.confidence || '-') + ')'));
    box.appendChild(el('p', null, j.reason || ''));
    return box;
  }

  function shotsView(shots) {
    const box = el('div', 'ex-shots');
    shots.forEach((e) => {
      const a = el('a');
      a.href = Api.base + '/api/v1/evidence/' + e.evidenceId;
      Tg.viewerLink(a);
      a.title = e.fileName;
      const img = el('img');
      img.src = a.href;
      img.alt = e.fileName;
      img.loading = 'lazy';
      a.appendChild(img);
      box.appendChild(a);
    });
    return box;
  }

  function suggestion(a) {
    const box = el('div', 'ex-ai');
    box.appendChild(el('h4', null, 'AI 판정 제안: ' + a.verdict + ' (신뢰도 ' + (a.confidence || '-') + ')'));
    box.appendChild(el('p', null, a.reason || ''));
    if (a._model) box.appendChild(el('p', 'note', a._model));
    return box;
  }

  function queryView(q) {
    const w = el('div');
    const h = el('p');
    h.append(badge(STEP, q.status), document.createTextNode(' 검증 쿼리 ' + q.querySeq + ' · ' + (q.targetTable || '') + ' · 행 ' + (q.rowCount ?? '-')
      + (q.baselineMode === 'DELTA' ? ' (기준선 ' + q.baselineRows + '행 → 증가분 ' + q.judgedRows + '행)' : '') + ' · 시도 ' + q.attempts + ' · ' + ms(q.elapsedMs)));
    w.appendChild(h);
    if (q.errorMsg) w.appendChild(el('p', 'tg-err', q.errorMsg));
    if (Array.isArray(q.judge) && q.judge.length) {
      const ul = el('ul', 'ex-judge');
      q.judge.forEach((j) => ul.appendChild(j.target === 'note' ? el('li', 'muted', 'ℹ ' + j.note) : el('li', j.pass ? 'ok' : 'ng', (j.pass ? '✔ ' : '✘ ') + j.target + ' ' + j.op + ' 기대 ' + JSON.stringify(j.expected)
        + ' / 실제 ' + JSON.stringify(j.actual) + (j.note ? ' (' + j.note + ')' : ''))));
      w.appendChild(ul);
    }
    const det = el('details');
    det.appendChild(el('summary', null, 'SQL · 바인드 · 조회 행'));
    det.appendChild(pre(q.sqlText || ''));
    if (q.bindValues) det.appendChild(kv(q.bindValues));
    if (q.rows && q.rows.columns) {
      const t = el('table', 'ex-kv');
      const hr = el('tr');
      q.rows.columns.forEach((c) => hr.appendChild(el('th', null, c)));
      t.appendChild(hr);
      (q.rows.rows || []).forEach((rr) => {
        const tr = el('tr');
        rr.forEach((v) => tr.appendChild(el('td', null, v == null ? 'NULL' : String(v))));
        t.appendChild(tr);
      });
      det.appendChild(t);
    }
    w.appendChild(det);
    return w;
  }

  /** ASSIST / MANUAL panel of the waiting step: guide, AI suggestion, PASS/FAIL/BLOCK/SKIP with a note. */
  function assistPanel(r, sp, s) {
    const g = s.request || {};
    const p = el('div', 'ex-assist');
    p.dataset.testid = 'ex-assist';
    p.appendChild(el('h4', null, '사람 확인 필요 — ' + (g.instruction || s.message || '')));
    if (g.menuPath) p.appendChild(el('p', null, '메뉴: ' + g.menuPath));
    if (g.target && (g.target.locator || g.target.url || g.target.waitForResponse)) {
      p.appendChild(el('p', null, '대상: ' + [g.target.method, g.target.url, g.target.locator, g.target.waitForResponse].filter(Boolean).join(' ')));
    }
    if (g.input && Object.keys(g.input).length) {
      p.appendChild(el('b', null, '입력값'));
      p.appendChild(kv(g.input));
    }
    if (g.inputError) p.appendChild(el('p', 'tg-err', '입력값 해석 실패: ' + g.inputError));
    if (g.expected) p.appendChild(el('p', null, '기대 결과: ' + (typeof g.expected === 'string' ? g.expected : JSON.stringify(g.expected))));
    if (Array.isArray(g.queries) && g.queries.length) {
      const det = el('details');
      det.appendChild(el('summary', null, '확인용 SQL ' + g.queries.length + '건'));
      g.queries.forEach((q) => det.appendChild(pre((q.table ? '-- ' + q.table + '\n' : '') + (q.sql || q.expectedText || JSON.stringify(q)))));
      p.appendChild(det);
    }
    if (g.observed) {
      p.appendChild(el('b', null, '실행 중 관찰된 결과'));
      p.appendChild(browserView(g.observed));
    }
    if (g.ruleSuggest) p.appendChild(ruleView(g.ruleSuggest));
    if (s.aiSuggest) p.appendChild(suggestion(s.aiSuggest));
    const note = input('textarea', '', { placeholder: '판정 메모 (FAIL·BLOCK은 필수: 실제 결과·사유)' });
    note.dataset.testid = 'ex-assist-note';
    p.appendChild(note);
    const acts = el('div', 'ex-actions');
    const send = (status, acceptAi) => async (ev) => {
      if (!Tg.needUser()) return;
      if ((status === 'FAIL' || status === 'BLOCK') && !note.value.trim() && !acceptAi) {
        note.focus();
        note.placeholder = 'FAIL·BLOCK 판정에는 사유가 필요합니다';
        return;
      }
      const btn = ev.currentTarget;
      await busy(btn, async () => {
        await Api.post('/api/v1/test-results/' + enc(r.resultId) + '/steps/' + sp.seq + '/complete', {
          status, note: note.value.trim() || (acceptAi ? s.aiSuggest.reason : ''), acceptAi: !!acceptAi,
        });
        later(() => renderDetail(r.resultId), 1200);
      });
    };
    if (g.ruleSuggest && ['PASS', 'FAIL'].includes(g.ruleSuggest.verdict)) {
      acts.appendChild(button('규칙 제안 수락 (' + g.ruleSuggest.verdict + ')', null, async (ev) => {
        if (!note.value.trim()) note.value = '규칙 제안 수락: ' + (g.ruleSuggest.reason || '');
        return send(g.ruleSuggest.verdict)(ev);
      }, 'ex-assist-rule'));
    }
    if (s.aiSuggest && ['PASS', 'FAIL'].includes(s.aiSuggest.verdict)) {
      acts.appendChild(button('AI 제안 수락 (' + s.aiSuggest.verdict + ')', null, send(s.aiSuggest.verdict, true), 'ex-assist-accept'));
    }
    acts.append(
      button('PASS', null, send('PASS'), 'ex-assist-pass'),
      button('FAIL', 'btn-sec', send('FAIL'), 'ex-assist-fail'),
      button('BLOCK (수행 불가)', 'btn-sec', send('BLOCK'), 'ex-assist-block'),
      button('생략', 'btn-sec', send('SKIP'), 'ex-assist-skip'));
    p.appendChild(acts);
    p.appendChild(el('p', 'ex-hint', '판정하면 다음 단계부터 이어서 실행합니다. 화면 캡처는 [증빙 첨부]로 올리세요.'));
    return p;
  }

  async function invalidate(r) {
    if (!Tg.needUser()) return;
    const reason = input('textarea', '', { placeholder: '무효 사유 (예: 환경 장애, 잘못된 데이터로 실행)' });
    const body = el('div');
    body.append(el('p', null, '결과는 삭제되지 않고 "무효"로 표시되어 통계에서 빠집니다.'), reason);
    const ok = await Tg.dialog('결과 무효 처리', body, [['무효 처리', true], ['취소', false]], () => !!reason.value.trim() || (reason.focus(), false));
    if (!ok) return;
    try {
      await Api.post('/api/v1/test-results/' + enc(r.resultId) + '/invalidate', { reason: reason.value.trim() });
      renderDetail(r.resultId);
    } catch (e) {
      Tg.showError(e, '무효 처리 실패');
    }
  }

  async function uploadEvidence(url, done) {
    if (!Tg.needUser()) return;
    const f = el('input');
    f.type = 'file';
    f.addEventListener('change', async () => {
      if (!f.files.length) return;
      const fd = new FormData();
      fd.append('file', f.files[0]);
      try {
        await Api.upload(url, fd);
        done();
      } catch (e) {
        Tg.showError(e, '첨부 실패');
      }
    });
    f.click();
  }

  async function defectDialog(r) {
    if (!Tg.needUser()) return;
    let d;
    try {
      d = await Api.get('/api/v1/test-results/' + enc(r.resultId) + '/defect-draft');
    } catch (e) {
      Tg.showError(e);
      return;
    }
    const body = el('div', 'ex-form');
    if (d.source === 'AI') body.appendChild(Object.assign(el('p', 'full ex-hint', 'AI 분석으로 채운 초안입니다 (' + (d.aiModel || '') + '). 확인 후 고치세요.')));
    const title = input('text', d.title || '', { maxLength: 300 });
    const desc = input('textarea', d.desc || '');
    const cause = input('textarea', d.cause || '');
    const sev = select([['CRITICAL', '치명'], ['MAJOR', '중대'], ['MINOR', '경미'], ['TRIVIAL', '사소']], d.severity || 'MAJOR');
    const pri = select([['H', '높음'], ['M', '보통'], ['L', '낮음']], 'M');
    const cat = select([['', '미분류'], ['APP', '애플리케이션'], ['SPEC', '테스트 명세'], ['ENV', '환경'], ['DATA', '데이터']], d.category || '');
    const asg = input('text', d.assignee || '', { placeholder: '조치 담당자 ID' });
    const full = (lbl, i) => {
      const x = field(lbl, i);
      x.classList.add('full');
      return x;
    };
    body.append(full('제목', title), field('심각도', sev), field('우선순위', pri), field('분류', cat), field('담당자', asg), full('내용', desc), full('추정 원인', cause));
    let linkTo = null;
    if (d.duplicates && d.duplicates.length) {
      const dup = select([['', '새 결함으로 등록'], ...d.duplicates.map((x) => [x.defectId, '기존 결함에 연결: ' + x.defectId + ' ' + x.defectTitle + ' (' + x.status + ')'])], '');
      body.appendChild(full('같은 TC의 진행 중 결함 ' + d.duplicates.length + '건', dup));
      dup.addEventListener('change', () => (linkTo = dup.value || null));
    }
    const ok = await Tg.dialog('결함 등록 — ' + r.tcName, body, [['등록', true, 'ex-defect-ok'], ['취소', false]],
      () => linkTo || (!!title.value.trim() && !!desc.value.trim()), true);
    if (!ok) return;
    try {
      const res = await Api.post('/api/v1/defects', {
        resultId: r.resultId, linkTo, title: title.value.trim(), desc: desc.value.trim(), cause: cause.value.trim(), severity: sev.value, priority: pri.value,
        category: cat.value || null, assignee: asg.value.trim() || null, source: d.source,
      });
      await Tg.info('결함 등록', '결함 ' + res.defect.defectId + (linkTo ? ' 에 결과를 연결했습니다.' : ' 를 등록했습니다.'));
      renderDetail(r.resultId);
    } catch (e) {
      Tg.showError(e, '결함 등록 실패');
    }
  }

  // ================================================================== init

  async function init() {
    const h = new URLSearchParams(location.hash.slice(1));
    tab = ['run', 'runs', 'results', 'detail'].includes(h.get('tab')) ? h.get('tab') : h.get('result') ? 'detail' : 'run';
    state = Object.fromEntries([...h.entries()].filter(([k]) => !['tab', 'project'].includes(k)));
    $('ex-user').textContent = Api.user() ? '사용자: ' + Api.user() : '사용자 ID 미설정 (실행 시 입력)';
    const refresh = () => {
      state = {};
      go(tab === 'detail' ? 'results' : tab);
      drawStats();
    };
    await Tg.fillProjects($('ex-project'), async () => {
      await Tg.fillRuns($('ex-run'), project(), refresh);
      refresh();
    });
    await Tg.fillRuns($('ex-run'), project(), refresh, h.get('analysisRun'));
    drawStats();
    render();
  }

  init();
})();
