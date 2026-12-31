/**
 * Test data management (step4_gen_agent_design_plan 15.2): scenario → TC tree, the step table of the
 * selected TC (drag to reorder, add, delete, inline edit), the input-parameter form (json-form.js)
 * with a raw JSON tab, and the verify-query editor (table, SQL with line numbers, bind table, filled-in
 * SQL preview, expected rows/columns, guard check). Saving is per TC: queries of existing steps first
 * (their stored step numbers), then the step list. Values are inserted as text only.
 */
(() => {
  const { $, el, button, badge, field, input, select } = Tg;
  const enc = encodeURIComponent;
  const ACTIONS = ['OPEN_MENU', 'UI_INPUT', 'UI_ACTION', 'API_CALL', 'MQ_SEND', 'BATCH_RUN', 'UNIT_CALL', 'VERIFY_DB', 'VERIFY_EXT', 'VERIFY_UI', 'VERIFY_DIFF'];
  const RULES = [['eq', '='], ['gte', '≥'], ['lte', '≤'], ['notNull', 'NOT NULL'], ['isNull', 'NULL']];
  const SRC = [['param', '파라미터'], ['capture', '캡처'], ['literal', '값']];

  let scenarios = [];
  const cache = {}; // scenarioId → detail
  let tc = null; // GET /test-cases/{id}
  let steps = []; // working copy: { ...step, origStepSeq, queries (working), qDirty }
  let stepsDirty = false;
  let sel = 0;
  let tab = 'input';
  let inputMode = 'form';
  let form = null;

  const hash = () => new URLSearchParams(location.hash.slice(1));
  const editable = () => tc && tc.scenarioStatus === 'DRAFT' && tc.status !== 'RETIRED';
  const dirty = () => stepsDirty || steps.some((s) => s.qDirty);
  const clone = (x) => (x == null ? x : JSON.parse(JSON.stringify(x)));

  function setHash(scenarioId, tcId) {
    const h = new URLSearchParams();
    if ($('f-project').value) h.set('project', $('f-project').value);
    if (scenarioId) h.set('scenario', scenarioId);
    if (tcId) h.set('tc', tcId);
    history.replaceState(null, '', '#' + h.toString());
  }

  // ================================================================== tree

  async function loadTree() {
    const project = $('f-project').value;
    $('tree').textContent = '';
    if (!project) return;
    try {
      const run = $('f-run').value;
      const r = await Api.get('/api/v1/projects/' + enc(project) + '/scenarios?size=500' + (run ? '&analysisRunId=' + enc(run) : ''));
      scenarios = r.items || [];
    } catch (e) {
      $('tree').appendChild(el('p', 'tg-err', '조회 실패: ' + e.message));
      return;
    }
    renderTree();
  }

  async function scenarioDetail(id, force) {
    if (!cache[id] || force) cache[id] = await Api.get('/api/v1/scenarios/' + enc(id));
    return cache[id];
  }

  function renderTree() {
    const q = $('f-q').value.trim().toLowerCase();
    const box = $('tree');
    box.textContent = '';
    const want = hash();
    for (const s of scenarios) {
      const detail = cache[s.scenarioId];
      const hitCases = q && detail ? detail.cases.filter((c) => (c.tcId + ' ' + c.tcName).toLowerCase().includes(q)) : [];
      if (q && !(s.scenarioId + ' ' + s.scenarioName).toLowerCase().includes(q) && !hitCases.length) continue;
      const det = el('details');
      det.dataset.id = s.scenarioId;
      const sum = el('summary');
      sum.appendChild(badge(Tg.STATUS, s.status));
      sum.appendChild(document.createTextNode(' ' + s.scenarioId + ' · ' + (s.scenarioName || '')));
      det.appendChild(sum);
      const ul = el('ul');
      det.appendChild(ul);
      const fill = async () => {
        if (ul.dataset.done) return;
        ul.dataset.done = '1';
        try {
          const d = await scenarioDetail(s.scenarioId);
          for (const c of d.cases) {
            if (q && hitCases.length && !hitCases.includes(c)) continue;
            const li = el('li');
            const a = el('a', tc && tc.tcId === c.tcId ? 'on' : null, String(c.tcNo).padStart(2, '0') + ' ' + c.tcName);
            a.title = c.tcId + ' · ' + (Tg.TYPE[c.tcType] || c.tcType) + ' · ' + c.status;
            if (c.status === 'RETIRED') a.style.textDecoration = 'line-through';
            a.dataset.testid = 'td-tc-' + c.tcId;
            a.addEventListener('click', () => openTc(c.tcId));
            li.appendChild(a);
            ul.appendChild(li);
          }
          if (!d.cases.length) ul.appendChild(el('li', 'muted', 'TC 없음'));
        } catch (e) {
          ul.appendChild(el('li', 'tg-err', e.message));
        }
      };
      det.addEventListener('toggle', () => det.open && fill());
      if (want.get('scenario') === s.scenarioId || hitCases.length) {
        det.open = true;
        fill();
      }
      box.appendChild(det);
    }
    if (!box.children.length) box.appendChild(el('p', 'muted', scenarios.length ? '검색 결과 없음' : '시나리오 없음'));
  }

  // ================================================================== TC

  async function openTc(tcId, force) {
    if (!force && tc && tc.tcId !== tcId && dirty() && !confirm('저장하지 않은 변경이 있습니다. 버리고 이동할까요?')) return;
    try {
      tc = await Api.get('/api/v1/test-cases/' + enc(tcId));
    } catch (e) {
      return Tg.showError(e, 'TC 조회 실패');
    }
    steps = (tc.steps || []).map((s) => ({ ...clone(s), origStepSeq: s.stepSeq, queries: clone(s.queries || []), qDirty: false }));
    stepsDirty = false;
    if (sel >= steps.length || force !== true) sel = Math.max(0, steps.findIndex((s) => s.input && Object.keys(s.input).length));
    setHash(tc.scenarioId, tc.tcId);
    document.querySelectorAll('#tree a.on').forEach((a) => a.classList.remove('on'));
    const a = document.querySelector('[data-testid="td-tc-' + CSS.escape(tc.tcId) + '"]');
    if (a) a.classList.add('on');
    render();
  }

  function markSteps() {
    stepsDirty = true;
    renderHead();
  }

  function render() {
    const main = $('td-main');
    main.textContent = '';
    const head = el('div', 'tg-panel');
    head.id = 'td-head';
    main.appendChild(head);
    const table = el('div', 'tg-panel');
    table.id = 'td-steps';
    main.appendChild(table);
    const detail = el('div', 'tg-panel');
    detail.id = 'td-step';
    main.appendChild(detail);
    renderHead();
    renderSteps();
    renderStep();
  }

  function renderHead() {
    const box = $('td-head');
    if (!box) return;
    box.textContent = '';
    const h = el('div', 'uf-head');
    h.appendChild(el('h2', null, tc.tcId));
    h.appendChild(badge(Tg.STATUS, tc.status));
    h.appendChild(badge(Tg.SOURCE, tc.source));
    h.appendChild(el('span', null, (Tg.TYPE[tc.tcType] || tc.tcType) + ' · ' + tc.tcName));
    h.appendChild(el('span', 'spacer'));
    if (dirty()) h.appendChild(el('span', 'badge b-draft', '저장 안 됨'));
    if (editable()) {
      h.appendChild(button('저장', null, save, 'td-save'));
      h.appendChild(button('되돌리기', 'btn-sec', () => {
        if (!dirty() || confirm('변경을 버릴까요?')) openTc(tc.tcId, true);
      }, 'td-revert'));
    }
    const back = el('a', null, '시나리오 →');
    back.href = 'scenario.html#project=' + enc($('f-project').value) + '&scenario=' + enc(tc.scenarioId) + '&tc=' + enc(tc.tcId);
    back.style.color = 'var(--primary)';
    h.appendChild(back);
    box.appendChild(h);
    const meta = el('div', 'tg-meta');
    meta.appendChild(el('span', null, tc.scenarioId + ' · ' + (tc.scenarioName || '')));
    meta.appendChild(el('span', null, '실행 ' + tc.execChannel + (tc.menuId ? ' · 메뉴 ' + tc.menuId : '')));
    meta.appendChild(el('span', null, '기대 ' + (Tg.EXPECT[tc.expectedKind] || tc.expectedKind)));
    if (tc.purpose) meta.appendChild(el('span', null, '목적 ' + tc.purpose));
    box.appendChild(meta);
    if (!editable()) {
      const b = el('div', 'uf-banner info');
      b.appendChild(el('span', null, tc.scenarioStatus === 'DRAFT' ? '폐기된 TC입니다 (읽기 전용).' : '확정(READY) 명세는 읽기 전용입니다. 시나리오 화면에서 [수정 시작] 후 편집하세요.'));
      box.appendChild(b);
    }
  }

  // ------------------------------------------------------------------ step table

  function renderSteps() {
    const box = $('td-steps');
    box.textContent = '';
    const ed = editable();
    const h = el('h3', null, '절차 단계');
    if (ed) {
      const kind = select(ACTIONS, 'VERIFY_UI');
      kind.style.marginLeft = 'auto';
      h.appendChild(kind);
      h.appendChild(button('+ 단계', 'btn-sm btn-sec', () => {
        steps.push({ stepSeq: null, origStepSeq: null, actionKind: kind.value, actionDesc: '', screenKey: null, target: null, input: null,
          uiBinding: null, capture: null, expectedDesc: '', source: 'USER', queries: [], qDirty: false });
        sel = steps.length - 1;
        markSteps();
        renderSteps();
        renderStep();
      }, 'td-add-step'));
    }
    box.appendChild(h);
    const t = el('table', 'tg-steps-table');
    const hr = el('tr');
    ['', '#', '동작', '설명', '화면', '입력', '검증', '기대', ''].forEach((x) => hr.appendChild(el('th', null, x)));
    t.appendChild(hr);
    steps.forEach((s, i) => {
      const tr = el('tr', i === sel ? 'sel' : null);
      tr.dataset.testid = 'td-step-' + (i + 1);
      const grip = el('td', 'grip', ed ? '⋮⋮' : '');
      tr.appendChild(grip);
      tr.appendChild(el('td', null, String(i + 1) + (s.origStepSeq && s.origStepSeq !== i + 1 ? ' (' + s.origStepSeq + ')' : '')));
      const kind = select(ACTIONS, s.actionKind, { disabled: !ed });
      kind.addEventListener('change', () => {
        s.actionKind = kind.value;
        markSteps();
      });
      const desc = input('text', s.actionDesc, { maxLength: 1000, readOnly: !ed });
      desc.addEventListener('input', () => {
        s.actionDesc = desc.value;
        markSteps();
      });
      const screen = input('text', s.screenKey, { maxLength: 500, readOnly: !ed });
      screen.addEventListener('input', () => {
        s.screenKey = screen.value || null;
        markSteps();
      });
      const exp = input('text', s.expectedDesc, { maxLength: 1000, readOnly: !ed });
      exp.addEventListener('input', () => {
        s.expectedDesc = exp.value;
        markSteps();
      });
      for (const node of [kind, desc, screen]) {
        const td = el('td');
        td.appendChild(node);
        tr.appendChild(td);
      }
      tr.appendChild(el('td', null, s.input && Object.keys(s.input).length ? Object.keys(JsonForm.flatten(s.input)).length + '개' : ''));
      tr.appendChild(el('td', null, (s.queries || []).length ? (s.queries.length + '건' + (s.qDirty ? ' *' : '')) : ''));
      const tdE = el('td');
      tdE.appendChild(exp);
      tr.appendChild(tdE);
      const tdX = el('td');
      if (ed) {
        tdX.appendChild(button('×', 'btn-sm btn-sec', (e) => {
          e.stopPropagation();
          if ((s.queries || []).length && !confirm('검증 쿼리 ' + s.queries.length + '건이 있는 단계입니다. 삭제할까요?')) return;
          steps.splice(i, 1);
          sel = Math.min(sel, steps.length - 1);
          markSteps();
          renderSteps();
          renderStep();
        }));
      }
      tr.appendChild(tdX);
      tr.addEventListener('click', (e) => {
        if (['INPUT', 'SELECT', 'BUTTON'].includes(e.target.tagName)) {
          if (sel === i) return;
        }
        if (sel !== i) {
          sel = i;
          t.querySelectorAll('tr.sel').forEach((r) => r.classList.remove('sel'));
          tr.classList.add('sel');
          renderStep();
        }
      });
      if (ed) dragRow(tr, grip, i);
      t.appendChild(tr);
    });
    box.appendChild(t);
    if (!steps.length) box.appendChild(el('p', 'muted', '단계 없음'));
  }

  let dragFrom = null;
  function dragRow(tr, grip, i) {
    grip.draggable = true;
    grip.addEventListener('dragstart', (e) => {
      dragFrom = i;
      tr.classList.add('dragging');
      e.dataTransfer.effectAllowed = 'move';
      e.dataTransfer.setData('text/plain', String(i));
    });
    grip.addEventListener('dragend', () => tr.classList.remove('dragging'));
    tr.addEventListener('dragover', (e) => {
      if (dragFrom == null) return;
      e.preventDefault();
      tr.classList.add('drop');
    });
    tr.addEventListener('dragleave', () => tr.classList.remove('drop'));
    tr.addEventListener('drop', (e) => {
      e.preventDefault();
      tr.classList.remove('drop');
      if (dragFrom == null || dragFrom === i) return;
      const [m] = steps.splice(dragFrom, 1);
      steps.splice(i, 0, m);
      sel = i;
      dragFrom = null;
      markSteps();
      renderSteps();
      renderStep();
    });
  }

  // ------------------------------------------------------------------ step detail

  function renderStep() {
    const box = $('td-step');
    box.textContent = '';
    const s = steps[sel];
    if (!s) return;
    const tabs = el('div', 'tg-tabs');
    const TABS = [['input', '입력 파라미터'], ['query', '검증 쿼리 ' + (s.queries || []).length], ['raw', '캡처 · 대상']];
    for (const [k, label] of TABS) {
      tabs.appendChild(button(label, tab === k ? 'on' : null, () => {
        syncRaw();
        tab = k;
        renderStep();
      }, 'td-tab-' + k));
    }
    tabs.appendChild(el('span', 'muted', '  #' + (sel + 1) + ' ' + s.actionKind + ' · ' + (s.actionDesc || '')));
    box.appendChild(tabs);
    const body = el('div');
    box.appendChild(body);
    if (tab === 'input') renderInput(body, s);
    else if (tab === 'query') renderQueries(body, s);
    else renderRaw(body, s);
  }

  let rawSync = null; // pending raw JSON editors: () => boolean
  function syncRaw() {
    if (rawSync) {
      rawSync();
      rawSync = null;
    }
  }

  function jsonArea(value, readOnly, testid) {
    const ta = el('textarea', 'tg-code');
    ta.value = value == null ? '' : JSON.stringify(value, null, 2);
    ta.readOnly = readOnly;
    ta.spellcheck = false;
    if (testid) ta.dataset.testid = testid;
    return ta;
  }

  function parseJson(ta, errEl) {
    const t = ta.value.trim();
    if (!t) return { ok: true, value: null };
    try {
      const v = JSON.parse(t);
      if (v === null || typeof v !== 'object' || Array.isArray(v)) throw new Error('객체({ … })여야 함');
      errEl.textContent = '';
      return { ok: true, value: v };
    } catch (e) {
      errEl.textContent = 'JSON 오류: ' + e.message;
      return { ok: false };
    }
  }

  function renderInput(body, s) {
    const ed = editable();
    if (!s.paramSchema && !s.input) {
      body.appendChild(el('p', 'muted', '이 단계에는 입력 파라미터가 없습니다.' + (ed ? ' 원문 JSON으로 직접 추가할 수 있습니다.' : '')));
    }
    const modes = el('div', 'toolbar');
    modes.appendChild(button('폼', 'btn-sm ' + (inputMode === 'form' ? '' : 'btn-sec'), () => {
      syncRaw();
      inputMode = 'form';
      renderStep();
    }, 'td-input-form'));
    modes.appendChild(button('원문 JSON', 'btn-sm ' + (inputMode === 'json' ? '' : 'btn-sec'), () => {
      inputMode = 'json';
      renderStep();
    }, 'td-input-json'));
    if (s.uiBinding && Object.keys(s.uiBinding).length) modes.appendChild(el('span', 'muted', '화면 바인딩 ' + Object.keys(s.uiBinding).length + '개'));
    modes.appendChild(el('span', 'muted', '표현식: ${today} ${today±Nd} ${now} ${uuid8} ${seq} ${capture.이름}'));
    body.appendChild(modes);
    if (inputMode === 'json') {
      const ta = jsonArea(s.input, !ed, 'td-input-raw');
      const err = el('div', 'tg-err');
      ta.addEventListener('input', () => {
        const r = parseJson(ta, err);
        if (r.ok) {
          s.input = r.value;
          markSteps();
        }
      });
      body.append(ta, err);
      return;
    }
    const holder = el('div');
    body.appendChild(holder);
    if (!s.paramSchema && !s.input) return;
    form = JsonForm.create(holder, {
      schema: s.paramSchema || { properties: {} },
      value: s.input || {},
      origin: s.originInput || null,
      uiBinding: s.uiBinding || {},
      readOnly: !ed,
      onChange: () => {
        s.input = form.value();
        if (s.uiBinding) s.uiBinding = form.uiBinding();
        markSteps();
      },
    });
    const errs = form.errors();
    if (errs.length && ['NORMAL', 'ALTERNATE'].includes(tc.tcType)) {
      holder.appendChild(el('p', 'tg-err', '스키마와 맞지 않는 값 ' + errs.length + '건 — 정상·대안 TC는 저장 후 검증 오류(E3)가 됩니다.'));
    }
  }

  function renderRaw(body, s) {
    const ed = editable();
    const parts = [['capture', '캡처 (다음 단계에서 ${capture.이름}으로 사용)'], ['target', '대상 (API·메뉴·트리거 등)']];
    const editors = [];
    for (const [k, label] of parts) {
      const ta = jsonArea(s[k], !ed, 'td-raw-' + k);
      const err = el('div', 'tg-err');
      ta.addEventListener('input', () => {
        const r = parseJson(ta, err);
        if (r.ok) {
          s[k] = r.value;
          markSteps();
        }
      });
      body.append(field(label, ta), err);
      editors.push(ta);
    }
    if (s.uiBinding) {
      body.appendChild(field('화면 바인딩 (읽기)', jsonArea(s.uiBinding, true)));
    }
  }

  // ------------------------------------------------------------------ queries

  function flatInputs() {
    const out = {};
    for (const s of steps) if (s.input) Object.assign(out, JsonForm.flatten(s.input));
    return out;
  }

  function renderQueries(body, s) {
    const ed = editable() && s.origStepSeq != null;
    if (s.origStepSeq == null) body.appendChild(el('p', 'muted', '새 단계입니다. 먼저 저장한 뒤 검증 쿼리를 추가할 수 있습니다.'));
    (s.queries || []).forEach((q, i) => body.appendChild(queryEditor(s, q, i, ed)));
    if (!(s.queries || []).length) body.appendChild(el('p', 'muted', '검증 쿼리 없음'));
    if (ed) {
      body.appendChild(button('+ 검증 쿼리', 'btn-sm btn-sec', () => {
        s.queries.push({ querySeq: null, verifyKind: 'SQL', targetTable: '', verifySql: 'SELECT COUNT(*) AS CNT\n  FROM \n WHERE ',
          bind: {}, expected: { rowCount: { op: '=', value: 1 } }, expectedResult: '', sqlSource: 'USER' });
        s.qDirty = true;
        renderHead();
        renderStep();
      }, 'td-add-query'));
    }
  }

  function queryEditor(s, q, i, ed) {
    const box = el('div', 'tg-query');
    box.dataset.testid = 'td-query-' + (i + 1);
    const touch = () => {
      s.qDirty = true;
      q.guardStatus = null;
      renderHead();
    };
    const head = el('div', 'tg-query-head');
    head.appendChild(el('b', null, '#' + (i + 1)));
    const kind = select(['SQL', 'EXT_IF', 'MANUAL'], q.verifyKind || 'SQL', { disabled: !ed });
    kind.addEventListener('change', () => {
      q.verifyKind = kind.value;
      touch();
    });
    const table = input('text', q.targetTable || '', { placeholder: '대상 테이블', readOnly: !ed, size: 22 });
    table.addEventListener('input', () => {
      q.targetTable = table.value.toUpperCase();
      touch();
    });
    head.append(kind, table);
    head.appendChild(badge(Tg.SOURCE, q.sqlSource));
    if (q.confidence) head.appendChild(el('span', 'badge ' + (q.confidence === 'HIGH' ? 'b-confirmed' : q.confidence === 'LOW' ? 'b-stale' : 'b-none'), '신뢰도 ' + q.confidence));
    if (q.guardStatus) head.appendChild(el('span', 'badge ' + (q.guardStatus === 'OK' ? 'b-confirmed' : 'b-stale'), '안전 ' + q.guardStatus));
    if (q.review) head.appendChild(el('span', 'badge b-warn', '검토 필요'));
    head.appendChild(el('span', 'spacer'));
    const guardOut = el('div');
    head.appendChild(button('안전 검사', 'btn-sm btn-sec', async () => {
      guardOut.textContent = '';
      try {
        const r = await Api.post('/api/v1/verify-queries/check', { sql: q.verifySql, tables: q.targetTable ? [q.targetTable] : [], binds: q.bind || {} });
        const g = r.guard || {};
        guardOut.appendChild(el('div', g.status === 'OK' ? 'tg-ok' : 'tg-err', '안전 검사 ' + g.status + (r.explain ? ' · 문법 확인(EXPLAIN) ' + r.explain.status : '')));
        (g.violations || []).forEach((v) => guardOut.appendChild(el('div', 'tg-err', v.code + ' ' + v.message)));
      } catch (e) {
        guardOut.appendChild(el('div', 'tg-err', e.message));
      }
    }, 'td-check-' + (i + 1)));
    if (ed) {
      head.appendChild(button('삭제', 'btn-sm btn-danger', () => {
        if (!confirm('검증 쿼리 #' + (i + 1) + '을 삭제할까요?')) return;
        s.queries.splice(i, 1);
        s.qDirty = true;
        renderHead();
        renderStep();
      }));
    }
    box.appendChild(head);
    if (q.review) box.appendChild(el('div', 'uf-banner warn', '원 DML이 바뀌었습니다: ' + (typeof q.review === 'string' ? q.review : JSON.stringify(q.review))));
    if (q.warning) box.appendChild(el('div', 'uf-banner warn', String(q.warning)));
    (q.guard || []).forEach((v) => box.appendChild(el('div', 'tg-err', (v.code || '') + ' ' + (v.message || ''))));
    box.appendChild(guardOut);

    if ((q.verifyKind || 'SQL') === 'SQL') {
      const wrap = el('div', 'tg-code-wrap');
      const gutter = el('div', 'gutter');
      const ta = el('textarea', 'tg-code');
      ta.value = q.verifySql || '';
      ta.readOnly = !ed;
      ta.spellcheck = false;
      ta.rows = Math.min(16, Math.max(5, (q.verifySql || '').split('\n').length + 1));
      ta.dataset.testid = 'td-sql-' + (i + 1);
      const lines = () => (gutter.textContent = ta.value.split('\n').map((_, n) => n + 1).join('\n'));
      lines();
      ta.addEventListener('scroll', () => (gutter.scrollTop = ta.scrollTop));
      ta.addEventListener('input', () => {
        q.verifySql = ta.value;
        lines();
        touch();
        syncBinds();
      });
      wrap.append(gutter, ta);
      box.appendChild(wrap);

      // bind table
      const binds = el('table', 'tg-kv');
      const syncBinds = () => {
        const names = [...new Set([...(q.verifySql || '').matchAll(/(?<![:\w]):([A-Za-z][A-Za-z0-9_]*)/g)].map((m) => m[1]))];
        q.bind = q.bind || {};
        for (const n of names) if (!q.bind[n]) q.bind[n] = { param: n };
        for (const n of Object.keys(q.bind)) if (!names.includes(n)) delete q.bind[n];
        drawBinds();
      };
      const drawBinds = () => {
        binds.textContent = '';
        const hr = el('tr');
        ['바인드', '출처', '값 / 경로', ''].forEach((x) => hr.appendChild(el('th', null, x)));
        binds.appendChild(hr);
        for (const [name, src] of Object.entries(q.bind || {})) {
          const tr = el('tr');
          tr.appendChild(el('td', null, ':' + name));
          const kindKey = src.param != null ? 'param' : src.capture != null ? 'capture' : 'literal';
          const ks = select(SRC, kindKey, { disabled: !ed });
          const val = input('text', String(src[kindKey] ?? ''), { readOnly: !ed });
          const upd = () => {
            q.bind[name] = { [ks.value]: val.value };
            touch();
            preview();
          };
          ks.addEventListener('change', upd);
          val.addEventListener('input', upd);
          for (const n of [ks, val]) {
            const td = el('td');
            td.appendChild(n);
            tr.appendChild(td);
          }
          const flat = flatInputs();
          tr.appendChild(el('td', 'muted', kindKey === 'param' ? (flat[src.param] !== undefined ? '= ' + flat[src.param] : '입력에 없음') : ''));
          binds.appendChild(tr);
        }
        if (!Object.keys(q.bind || {}).length) {
          const tr = el('tr');
          const td = el('td', 'muted', '바인드 없음');
          td.colSpan = 4;
          tr.appendChild(td);
          binds.appendChild(tr);
        }
      };
      drawBinds();
      box.appendChild(binds);

      // filled-in SQL
      const pre = el('pre', 'tg-rendered hidden');
      const preview = () => {
        if (pre.classList.contains('hidden')) return;
        const flat = flatInputs();
        const lit = (v) => (v == null ? 'NULL' : typeof v === 'number' ? String(v) : "'" + String(v).replace(/'/g, "''") + "'");
        pre.textContent = (q.verifySql || '').replace(/(?<![:\w]):([A-Za-z][A-Za-z0-9_]*)/g, (m, n) => {
          const src = (q.bind || {})[n] || {};
          if (src.capture != null) return '/*capture.' + src.capture + '*/ NULL';
          if (src.literal != null) return lit(src.literal);
          const v = flat[src.param != null ? src.param : n];
          return v === undefined ? m : lit(v);
        });
      };
      const bar = el('div', 'toolbar');
      bar.appendChild(button('값 채운 SQL 보기', 'btn-sm btn-sec', () => {
        pre.classList.toggle('hidden');
        preview();
      }, 'td-render-' + (i + 1)));
      bar.appendChild(button('복사', 'btn-sm btn-sec', () => {
        pre.classList.remove('hidden');
        preview();
        navigator.clipboard && navigator.clipboard.writeText(pre.textContent);
      }));
      box.append(bar, pre);
    }

    // expected
    box.appendChild(expectedEditor(q, ed, touch));
    const er = input('textarea', q.expectedResult || '', { maxLength: 4000, rows: 2, readOnly: !ed });
    er.addEventListener('input', () => {
      q.expectedResult = er.value;
      touch();
    });
    box.appendChild(field('기대 결과 (문장)', er));
    return box;
  }

  function expectedEditor(q, ed, touch) {
    const wrap = el('div');
    q.expected = q.expected || {};
    const rc = q.expected.rowCount || {};
    const bar = el('div', 'toolbar');
    const op = select(['=', '>=', '<=', '>'], rc.op || '=', { disabled: !ed });
    const n = input('number', rc.value != null ? rc.value : 1, { min: 0, readOnly: !ed, style: 'width:6rem' });
    const upd = () => {
      q.expected.rowCount = { op: op.value, value: Number(n.value) };
      touch();
    };
    op.addEventListener('change', upd);
    n.addEventListener('input', upd);
    bar.append(el('span', 'muted', '기대 행 수'), op, n);
    wrap.appendChild(bar);

    const t = el('table', 'tg-kv');
    const draw = () => {
      t.textContent = '';
      const hr = el('tr');
      ['컬럼', '판정', '출처', '값 / 경로', ''].forEach((x) => hr.appendChild(el('th', null, x)));
      t.appendChild(hr);
      const cols = q.expected.columns || {};
      for (const [col, rule] of Object.entries(cols)) {
        const tr = el('tr');
        const key = Object.keys(rule || {})[0] || 'eq';
        const name = input('text', col, { readOnly: !ed });
        const rs = select(RULES, key, { disabled: !ed });
        const srcObj = rule && typeof rule[key] === 'object' ? rule[key] : {};
        const srcKey = srcObj.param != null ? 'param' : srcObj.capture != null ? 'capture' : 'literal';
        const ss = select(SRC, srcKey, { disabled: !ed });
        const val = input('text', String(srcObj[srcKey] ?? ''), { readOnly: !ed });
        const needsValue = () => !['notNull', 'isNull'].includes(rs.value);
        const apply = () => {
          ss.disabled = !ed || !needsValue();
          val.disabled = !ed || !needsValue();
          const cur = { ...(q.expected.columns || {}) };
          delete cur[col];
          const nm = name.value.trim().toUpperCase() || col;
          cur[nm] = needsValue() ? { [rs.value]: { [ss.value]: ss.value === 'literal' && val.value !== '' && !isNaN(Number(val.value)) ? Number(val.value) : val.value } } : { [rs.value]: true };
          q.expected.columns = cur;
          touch();
        };
        ss.disabled = !ed || !needsValue();
        val.disabled = !ed || !needsValue();
        [rs, ss].forEach((x) => x.addEventListener('change', apply));
        val.addEventListener('input', apply);
        name.addEventListener('change', () => {
          apply();
          draw();
        });
        for (const x of [name, rs, ss, val]) {
          const td = el('td');
          td.appendChild(x);
          tr.appendChild(td);
        }
        const td = el('td');
        if (ed) {
          td.appendChild(button('×', 'btn-sm btn-sec', () => {
            const cur = { ...(q.expected.columns || {}) };
            delete cur[col];
            q.expected.columns = cur;
            touch();
            draw();
          }));
        }
        tr.appendChild(td);
        t.appendChild(tr);
      }
    };
    draw();
    wrap.appendChild(t);
    if (ed) {
      wrap.appendChild(button('+ 컬럼 판정', 'btn-sm btn-sec', () => {
        const cur = { ...(q.expected.columns || {}) };
        let k = 'COL';
        let i = 1;
        while (cur[k]) k = 'COL' + ++i;
        cur[k] = { notNull: true };
        q.expected.columns = cur;
        touch();
        draw();
      }));
    }
    return wrap;
  }

  // ================================================================== save

  async function save() {
    syncRaw();
    if (!Tg.needUser()) return;
    let lockVersion = tc.lockVersion;
    const id = tc.tcId;
    try {
      // 1) queries of steps that exist in the DB, addressed by their stored number
      for (const s of steps) {
        if (!s.qDirty || s.origStepSeq == null) continue;
        const body = {
          lockVersion,
          queries: s.queries.map((q) => ({
            origQuerySeq: q.querySeq, verifyKind: q.verifyKind || 'SQL', targetTable: q.targetTable || null, verifySql: q.verifySql || null,
            bind: q.bind || {}, expected: q.expected || {}, expectedResult: q.expectedResult || null,
          })),
        };
        const r = await Api.put('/api/v1/test-cases/' + enc(id) + '/steps/' + s.origStepSeq + '/queries', body);
        lockVersion = r.lockVersion;
        const rejected = (r.queries || []).filter((x) => x.guardStatus !== 'OK');
        if (rejected.length) await Tg.info('안전 검사 실패', '단계 ' + s.origStepSeq + ': 쿼리 ' + rejected.map((x) => '#' + x.querySeq).join(', ') + ' 가 저장되었지만 REJECTED 상태입니다 (확정 차단).');
      }
      // 2) the step list (order, add, delete, fields); queries follow their step by origStepSeq
      let validation = null;
      if (stepsDirty) {
        const body = {
          lockVersion,
          steps: steps.map((s) => ({
            origStepSeq: s.origStepSeq, actionKind: s.actionKind, actionDesc: s.actionDesc, screenKey: s.screenKey || null, target: s.target || null,
            input: s.input || null, uiBinding: s.uiBinding || null, capture: s.capture || null, expectedDesc: s.expectedDesc || null,
          })),
        };
        const r = await Api.put('/api/v1/test-cases/' + enc(id) + '/steps', body);
        lockVersion = r.lockVersion;
        validation = r.validation;
      }
      delete cache[tc.scenarioId];
      await openTc(id, true);
      if (validation && ((validation.errors || []).length || (validation.warnings || []).length)) {
        const b = el('div');
        b.appendChild(el('p', null, '저장했습니다. 이 TC의 검증 결과:'));
        b.appendChild(Tg.findings([...(validation.errors || []), ...(validation.warnings || [])]));
        Tg.info('저장 완료', b);
      }
    } catch (e) {
      await Tg.showError(e, '저장 실패');
      if (e.status === 409 && confirm('다른 사용자의 변경이 있습니다. 서버 값으로 다시 불러올까요? (현재 변경은 사라집니다)')) openTc(id, true);
      else tc.lockVersion = lockVersion; // partial save: keep going from the last good version
    }
  }

  // ================================================================== init

  async function init() {
    const reset = () => {
      tc = null;
      $('td-main').textContent = '';
      loadTree();
    };
    await Tg.fillProjects($('f-project'), async () => {
      await Tg.fillRuns($('f-run'), $('f-project').value, reset);
      reset();
    });
    await Tg.fillRuns($('f-run'), $('f-project').value, reset);
    $('f-q').addEventListener('input', () => {
      clearTimeout(init.t);
      init.t = setTimeout(renderTree, 200);
    });
    window.addEventListener('beforeunload', (e) => {
      if (dirty()) {
        e.preventDefault();
        e.returnValue = '';
      }
    });
    await loadTree();
    const want = hash().get('tc');
    if (want) openTc(want);
  }

  init();
})();
