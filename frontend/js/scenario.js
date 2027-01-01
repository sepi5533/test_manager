/**
 * Scenario management (step4_gen_agent_design_plan 15.1, 15.3, 15.4): scenario list, detail with the
 * header fields, validation panel and call flow, the TC grid with inline edits and a TC detail pane,
 * and the toolbar (edit / validate / confirm / regenerate / add / versions / edit log / delete).
 * Generated values are inserted as text only. Every write sends lockVersion (409 on conflict).
 */
(() => {
  const { $, el, button, dt, badge, field, input, select } = Tg;
  const TYPES = [['NORMAL', '정상'], ['ALTERNATE', '대안'], ['EXCEPTION', '예외'], ['BOUNDARY', '경계']];
  const PRIOS = [['H', '높음'], ['M', '보통'], ['L', '낮음']];
  const CHANNELS = ['UI', 'API', 'MQ', 'BATCH', 'UNIT'];
  const EXPECTS = [['REFLECTED', '반영됨'], ['NOT_REFLECTED', '반영 안 됨'], ['ERROR_LOGGED', '오류 기록']];

  let listTable = null;
  let lastChecked = null; // row of the last checkbox click: start of a Shift range
  let tcTable = null;
  let d = null; // detail response
  let lockVersion = null;
  let selectedTc = null;
  let xp = null; // execution method choices (step5): GET /scenarios/{id}/exec-prefs
  const enc = encodeURIComponent;
  const XMODE = { AUTO: '자동', ASSIST: '보조', MANUAL: '수동' };
  const XSRC = { TC: 'TC 개별', SCENARIO: '시나리오 기본', DEFAULT: '채널별 기본' };
  /** Scenario standard header items (guide chapter 3) edited in the "표준 항목" box: element id hh-{key}. */
  const HKEYS = ['reqId', 'bizAreaName', 'menuPath', 'screenPath', 'testType', 'riskLevel', 'riskReasons', 'extSystems', 'precondition',
    'coreTables', 'sideTables', 'remark', 'businessSteps'];
  const REVIEW = { NONE: '검토 미요청', REQUESTED: '검토 요청됨', APPROVED: '검토 승인', REJECTED: '검토 반려' };
  const CATEGORIES = [['NORMAL', '정상'], ['BRANCH', '업무 분기'], ['INPUT_ERROR', '입력 오류'], ['BOUNDARY', '경계값'],
    ['PROCESS_ERROR', '처리 오류'], ['EXT_FAIL', '연계 장애'], ['NOT_FOUND', '대상 없음'], ['ALREADY_DONE', '이미 처리된 대상'],
    ['DUPLICATE', '중복 요청'], ['AUTH', '권한']];
  const COVERAGE = { NONE: '시나리오 없음', NOT_RUN: '미실행', PARTIAL: '일부 실행', PASS: '통과', FAIL: '실패·차단 있음' };

  /**
   * Generation warning grade: info (nothing to do), check (a person should look), impact (execution / verification affected).
   * W4 = verify SQL could not bind everything, W2 = verify points / column meta, W3 = screen / menu mapping, W6 = information.
   */
  function warnGrade(w) {
    const code = String(w).split(':')[0];
    if (/^E/.test(code) || code === 'W4') return 'impact';
    if (code === 'W6') return 'info';
    return 'check';
  }

  /** TCs a warning affects: W4:S27 → TCs with a step of confirmed-flow step 27. */
  function warnCases(w) {
    const m = /^W4:S(\d+)/.exec(String(w));
    if (!m || !d) return [];
    const seq = Number(m[1]);
    return d.cases.filter((c) => (c.steps || []).some((st) => Number(st.uflowStepSeq) === seq)).map((c) => c.tcId);
  }

  function warningsBox(gw) {
    const det = el('details');
    const grades = { impact: [], check: [], info: [] };
    gw.forEach((w) => grades[warnGrade(w)].push(w));
    det.appendChild(el('summary', null, '생성 경고 ' + gw.length + '건 — 실행 영향 ' + grades.impact.length + ' · 확인 필요 '
      + grades.check.length + ' · 정보 ' + grades.info.length));
    det.open = grades.impact.length > 0;
    const label = { impact: '실행 영향 (검증 SQL·실행 결과에 영향 — 조치 필요)', check: '확인 필요 (화면·메뉴 연결 등 사람이 확인)', info: '정보 (조치 불필요)' };
    for (const g of ['impact', 'check', 'info']) {
      if (!grades[g].length) continue;
      const box = el('div', 'tg-warn-group tg-warn-' + g);
      box.appendChild(el('b', null, label[g]));
      const ul = el('ul', 'tg-steps');
      grades[g].forEach((w) => {
        const li = el('li', null, String(w).replace(/^[A-Z]\d+:/, ''));
        const tcs = warnCases(w);
        if (tcs.length) li.appendChild(el('span', 'tg-warn-tc', ' → 영향 TC: ' + tcs.join(', ')
          + ' · [데이터·쿼리 편집]에서 바인드 값을 연결하세요'));
        ul.appendChild(li);
      });
      box.appendChild(ul);
      det.appendChild(box);
    }
    return det;
  }

  function downloadXlsx(path) {
    const a = document.createElement('a');
    a.href = Api.base + path;
    a.target = '_blank';
    document.body.appendChild(a);
    a.click();
    a.remove();
  }

  const hash = () => new URLSearchParams(location.hash.slice(1));
  const editable = () => d && d.scenario.status === 'DRAFT';

  function setHash(params) {
    const h = new URLSearchParams();
    if ($('f-project').value) h.set('project', $('f-project').value);
    for (const [k, v] of Object.entries(params)) if (v) h.set(k, v);
    history.replaceState(null, '', '#' + h.toString());
  }

  // ================================================================== list

  function listQuery(page, size) {
    const p = new URLSearchParams({ page: String(page - 1), size: String(size) });
    if ($('f-q').value.trim()) p.set('q', $('f-q').value.trim());
    if ($('f-biz').value.trim()) p.set('bizCode', $('f-biz').value.trim().toUpperCase());
    if ($('f-module').value) p.set('module', $('f-module').value);
    if ($('f-status').value) p.set('status', $('f-status').value);
    if ($('f-stale').checked) p.set('stale', 'true');
    if ($('f-run').value) {
      p.set('analysisRunId', $('f-run').value);
      if ($('f-other').checked) p.set('otherRuns', 'true');
    }
    return p.toString();
  }

  /**
   * Checkbox of a list row: a click adds or removes that row only, Shift+click adds the rows in between. (The grid's own
   * rowSelection cell treats a click as a row click in 'click' range mode, which drops the other checked rows.)
   */
  function checkCell(cell) {
    const row = cell.getRow();
    const box = el('input');
    box.type = 'checkbox';
    box.setAttribute('aria-label', '시나리오 선택');
    box.checked = row.isSelected();
    const td = cell.getElement();
    // the whole cell works as the checkbox: a click just beside it must not count as a row click
    td.onclick = (e) => {
      e.stopPropagation();
      const rows = listTable.getRows();
      const at = rows.indexOf(row);
      const from = lastChecked ? rows.indexOf(lastChecked) : -1;
      if (e.shiftKey && from >= 0) rows.slice(Math.min(from, at), Math.max(from, at) + 1).forEach((x) => x.select());
      else row.toggleSelect();
      lastChecked = row;
      box.checked = row.isSelected();
    };
    td.ondblclick = (e) => e.stopPropagation();
    return box;
  }

  function markCheck(row) {
    const box = row.getElement().querySelector('input[type=checkbox]');
    if (box) box.checked = row.isSelected();
  }

  function buildList() {
    listTable = new Tabulator('#sc-grid', {
      layout: 'fitColumns',
      height: 'calc(100vh - 390px)',
      placeholder: '시나리오 없음 — [TC 생성]으로 확정 흐름에서 만듭니다',
      pagination: true,
      paginationMode: 'remote',
      paginationSize: 50,
      paginationSizeSelector: [25, 50, 100, 200],
      selectableRows: true,
      selectableRowsRangeMode: 'click',
      ajaxURL: 'scenarios',
      ajaxRequestFunc: async (url, config, params) => {
        const project = $('f-project').value;
        if (!project) return { last_page: 1, data: [] };
        const res = await Api.get('/api/v1/projects/' + enc(project) + '/scenarios?' + listQuery(params.page || 1, params.size || 50));
        const rc = res.runCounts;
        $('f-runnote').textContent = rc ? 'RUN #' + rc.analysisRunId + ' 시나리오 ' + rc.thisRun + '건 · 이전 RUN ' + rc.otherRuns + '건' : '';
        return { last_page: Math.max(1, Math.ceil(res.total / res.size)), last_row: res.total, data: res.items };
      },
      columns: [
        { formatter: checkCell, titleFormatter: 'rowSelection', hozAlign: 'center', headerHozAlign: 'center', headerSort: false, width: 40 },
        { title: '시나리오 ID', field: 'scenarioId', width: 140, formatter: (c) => {
          const a = el('a', null, c.getValue());
          a.href = '#project=' + enc($('f-project').value) + '&scenario=' + enc(c.getValue());
          a.style.color = 'var(--primary)';
          a.dataset.testid = 'sc-open-' + c.getValue();
          return a;
        } },
        { title: '시나리오명', field: 'scenarioName', minWidth: 220 },
        { title: '요구사항 ID', field: 'reqId', width: 170, formatter: (c) => {
          const v = c.getValue();
          if (!v) return el('span', 'muted', '미연결');
          const span = el('span', null, v);
          span.title = v;
          return span;
        } },
        { title: 'RUN', field: 'analysisRunId', width: 70, hozAlign: 'right', formatter: (c) => (c.getValue() ? '#' + c.getValue() : '-') },
        { title: '구분', field: 'testKind', width: 90, formatter: (c) => {
          const v = c.getValue();
          const span = document.createElement('span');
          span.className = 'badge ' + (v === 'BACKEND' ? 'b-warn' : v === 'SCREEN' ? 'b-confirmed' : 'b-none');
          span.textContent = v === 'BACKEND' ? '백엔드 API' : v === 'SCREEN' ? '화면' : '판정 전';
          span.title = v === 'BACKEND' ? '화면에서 호출하지 않는 진입점 — 권한·응답·DB 반영을 직접 호출로 확인' : v === 'SCREEN' ? '화면 버튼·이벤트에서 호출되는 기능' : '화면 연결 판정이 없을 때 생성됨 — 화면 분석 후 재생성하면 구분됨';
          return span;
        } },
        { title: '업무 코드', field: 'bizCode', width: 100 },
        { title: '상태', field: 'status', width: 90, formatter: (c) => badge(Tg.STATUS, c.getValue()) },
        { title: '명세', field: 'specVersion', width: 70, hozAlign: 'right', formatter: (c) => el('span', null, 'v' + c.getValue()) },
        { title: '흐름 버전', field: 'flowVersionNo', width: 110, formatter: (c) => {
          const r = c.getRow().getData();
          if (r.stale) return el('span', 'badge b-stale', 'v' + r.flowVersionNo + ' → v' + (r.latestVersionNo || '?'));
          return el('span', null, 'v' + c.getValue());
        } },
        { title: 'TC', field: 'caseCount', width: 60, hozAlign: 'right' },
        { title: '쿼리', field: 'queryCount', width: 60, hozAlign: 'right' },
        { title: '오류 / 경고', field: 'errorCount', width: 100, formatter: (c) => {
          const r = c.getRow().getData();
          const box = el('span');
          box.appendChild(el('span', r.errorCount ? 'badge b-err' : 'muted', String(r.errorCount || 0)));
          box.appendChild(document.createTextNode(' / '));
          box.appendChild(el('span', r.warningCount ? 'badge b-warn' : 'muted', String(r.warningCount || 0)));
          return box;
        } },
        { title: '담당', field: 'ownerId', width: 90 },
        { title: '수정일', field: 'modDt', width: 130, formatter: (c) => el('span', 'muted', dt(c.getValue())) },
      ],
    });
    listTable.on('rowDblClick', (e, row) => openScenario(row.getData().scenarioId));
    listTable.on('rowSelected', markCheck);
    listTable.on('rowDeselected', markCheck);
    listTable.on('rowSelectionChanged', selNote);
    listTable.on('dataProcessed', selNote);
  }

  // ================================================================== bulk validate / confirm

  const BULK_RESULT = {
    OK: ['b-confirmed', '정상'], WARNING: ['b-warn', '경고'], ERROR: ['b-err', '오류'], CONFIRMED: ['b-confirmed', '확정'],
    STATE: ['b-none', '건너뜀'], REVIEW: ['b-warn', '검토 필요'], CONFLICT: ['b-err', '충돌'], NOT_FOUND: ['b-err', '없음'], FAILED: ['b-err', '실패'],
  };

  function selNote() {
    if (!listTable) return;
    const n = listTable.getSelectedData().length;
    $('sc-selnote').textContent = n ? n + '건 선택됨'
      : '체크박스로 여러 건 선택 (Shift+클릭: 범위) — 선택이 없으면 현재 페이지 ' + listTable.getData().length + '건 전체가 대상';
  }

  /** [TC 생성]: the checked scenarios when there are any, else the dialog's own scopes (menu, module, project …). */
  async function generate() {
    const sel = listTable.getSelectedData();
    const scenarios = sel.filter((r) => r.latestUflowId)
      .map((r) => ({ scenarioId: r.scenarioId, scenarioName: r.scenarioName, status: r.status, uflowId: r.latestUflowId }));
    if (scenarios.length < sel.length) {
      // made from [화면 없는 기능] (API, batch, JUnit): no confirmed flow to generate from
      const none = sel.filter((r) => !r.latestUflowId).map((r) => r.scenarioId);
      const text = '확정 흐름이 없어 여기서 재생성할 수 없는 시나리오 ' + none.length + '건: ' + none.slice(0, 10).join(', ') + (none.length > 10 ? ' …' : '')
        + '. 화면 없는 기능의 시나리오는 [테스트 설계 > 화면 없는 기능]에서 만듭니다.';
      if (!scenarios.length) return Tg.info('재생성 대상 없음', text);
      await Tg.info('일부 제외', text + ' 나머지 ' + scenarios.length + '건만 진행합니다.');
    }
    return TgRun.open({ projectCode: $('f-project').value, scenarios, runId: Number($('f-run').value) || undefined,
      onDone: () => listTable.setData() });
  }

  /** The rows a bulk action works on: the selection, or the whole page. */
  function bulkRows() {
    const sel = listTable.getSelectedData();
    return { rows: sel.length ? sel : listTable.getData(), picked: sel.length > 0 };
  }

  function bulkTable(items, names, rank) {
    const sorted = [...items].sort((a, b) => (rank[a.result] ?? 0) - (rank[b.result] ?? 0)); // problems first
    const t = el('table', 'tg-rtm');
    const head = el('tr');
    ['시나리오 ID', '시나리오명', '결과', '오류', '경고', '내용'].forEach((h) => head.appendChild(el('th', null, h)));
    t.appendChild(head);
    for (const it of sorted) {
      const tr = el('tr');
      const a = el('a', null, it.scenarioId);
      a.href = '#project=' + enc($('f-project').value) + '&scenario=' + enc(it.scenarioId);
      a.addEventListener('click', () => document.querySelectorAll('dialog[open]').forEach((x) => x.close()));
      const id = el('td');
      id.appendChild(a);
      tr.appendChild(id);
      tr.appendChild(el('td', null, names[it.scenarioId] || ''));
      const [cls, label] = BULK_RESULT[it.result] || ['b-none', it.result];
      const r = el('td');
      r.appendChild(el('span', 'badge ' + cls, label + (it.specVersion ? ' v' + it.specVersion : '')));
      tr.appendChild(r);
      tr.appendChild(el('td', it.errorCount ? 'tg-err' : 'muted', it.errorCount == null ? '' : String(it.errorCount)));
      tr.appendChild(el('td', 'muted', it.warningCount == null ? '' : String(it.warningCount)));
      tr.appendChild(el('td', 'muted', it.result === 'CONFIRMED' ? 'TC ' + (it.caseCount ?? 0) + '건 실행 대상' : it.message || ''));
      t.appendChild(tr);
    }
    const box = el('div');
    box.style.maxHeight = '55vh';
    box.style.overflow = 'auto';
    box.appendChild(t);
    return box;
  }

  async function bulkValidate() {
    const { rows, picked } = bulkRows();
    if (!rows.length) return Tg.info('일괄 검증', '대상 시나리오가 없습니다.');
    if (!picked && !confirm('선택한 시나리오가 없습니다. 현재 페이지 ' + rows.length + '건을 모두 검증할까요?')) return;
    const names = Object.fromEntries(rows.map((r) => [r.scenarioId, r.scenarioName]));
    $('sc-bulk-validate').disabled = true;
    try {
      const r = await Api.post('/api/v1/scenarios/bulk-validate', { scenarioIds: rows.map((x) => x.scenarioId) });
      const body = el('div');
      body.appendChild(el('p', null, '총 ' + r.total + '건 · 정상 ' + r.ok + ' · 경고 ' + r.warning + ' · 오류 ' + r.error
        + (r.failed ? ' · 처리 실패 ' + r.failed : '')));
      if (r.error) body.appendChild(el('p', 'muted', '오류가 있는 시나리오는 확정할 수 없습니다. 시나리오 ID를 눌러 상세에서 오류 내용을 확인하세요.'));
      body.appendChild(bulkTable(r.items, names, { ERROR: 0, FAILED: 0, NOT_FOUND: 0, WARNING: 1, OK: 2 }));
      await Tg.dialog('일괄 검증 결과', body, [['닫기', true]], null, true);
    } catch (e) {
      await Tg.showError(e, '일괄 검증 실패');
    } finally {
      $('sc-bulk-validate').disabled = false;
      listTable.setData();
    }
  }

  async function bulkConfirm() {
    if (!Tg.needUser()) return;
    const { rows, picked } = bulkRows();
    if (!rows.length) return Tg.info('일괄 확정', '대상 시나리오가 없습니다.');
    const drafts = rows.filter((x) => x.status === 'DRAFT');
    const body = el('div', 'tg-form');
    body.appendChild(el('p', null, (picked ? '선택한 ' : '현재 페이지 ') + rows.length + '건 중 편집 중(DRAFT) ' + drafts.length + '건을 확정합니다.'
      + (rows.length > drafts.length ? ' 확정·폐기 상태 ' + (rows.length - drafts.length) + '건은 건너뜁니다.' : '')));
    if (!drafts.length) {
      body.appendChild(el('p', 'tg-err', '확정할 편집 중(DRAFT) 시나리오가 없습니다.'));
      return Tg.dialog('일괄 확정', body, [['닫기', false]], null, true);
    }
    body.appendChild(el('p', 'muted', '시나리오마다 검증을 다시 실행하고, 오류가 있는 시나리오는 확정하지 않습니다. '
      + '확정하면 명세 버전 스냅샷이 저장되고 TC가 실행 대상(READY)이 됩니다.'));
    const ack = input('checkbox');
    ack.dataset.testid = 'sc-bulk-ack';
    const l = el('label', 'tg-field inline');
    l.append(ack, el('span', null, '경고가 있는 시나리오도 확정 (경고 내용을 확인했습니다)'));
    body.appendChild(l);
    const memo = input('text', '', { maxLength: 1000, placeholder: '확정 메모 (선택 · 모든 시나리오에 같은 메모)' });
    memo.dataset.testid = 'sc-bulk-memo';
    body.appendChild(field('메모', memo));
    const ok = await Tg.dialog('일괄 확정', body, [['취소', false], ['확정 ' + drafts.length + '건', true, 'sc-bulk-ok']], null, true);
    if (!ok) return;
    const names = Object.fromEntries(rows.map((r) => [r.scenarioId, r.scenarioName]));
    $('sc-bulk-confirm').disabled = true;
    try {
      const r = await Api.post('/api/v1/scenarios/bulk-confirm', { scenarioIds: drafts.map((x) => x.scenarioId),
        acknowledgeWarnings: ack.checked, memo: memo.value || null });
      const out = el('div');
      out.appendChild(el('p', null, '확정 ' + r.confirmed + '건' + (r.skipped ? ' · 건너뜀 ' + r.skipped : '') + (r.failed ? ' · 확정 못함 ' + r.failed : '')));
      if (r.items.some((x) => x.result === 'WARNING')) {
        out.appendChild(el('p', 'muted', '경고가 있는 시나리오는 "경고가 있는 시나리오도 확정"을 체크하고 다시 실행해야 확정됩니다.'));
      }
      out.appendChild(bulkTable(r.items, names, { ERROR: 0, FAILED: 0, CONFLICT: 0, NOT_FOUND: 0, REVIEW: 1, WARNING: 1, STATE: 2, CONFIRMED: 3 }));
      await Tg.dialog('일괄 확정 결과', out, [['닫기', true]], null, true);
    } catch (e) {
      await Tg.showError(e, '일괄 확정 실패');
    } finally {
      $('sc-bulk-confirm').disabled = false;
      listTable.setData();
    }
  }

  let timer = null;
  function reloadList() {
    setHash({ q: $('f-q').value, biz: $('f-biz').value, module: $('f-module').value, status: $('f-status').value, stale: $('f-stale').checked ? '1' : '',
      run: $('f-run').value, other: $('f-other').checked ? '1' : '' });
    $('f-other').disabled = !$('f-run').value;
    clearTimeout(timer);
    timer = setTimeout(() => listTable && listTable.setData(), 250);
  }

  function openScenario(id) {
    location.hash = 'project=' + enc($('f-project').value) + '&scenario=' + enc(id);
  }

  // ================================================================== detail

  async function loadDetail(id, keepTc) {
    try {
      d = await Api.get('/api/v1/scenarios/' + enc(id));
    } catch (e) {
      await Tg.showError(e, '시나리오 조회 실패');
      location.hash = 'project=' + enc($('f-project').value);
      return;
    }
    lockVersion = d.scenario.lockVersion;
    await loadExec();
    renderDetail();
    const want = keepTc && d.cases.some((c) => c.tcId === keepTc) ? keepTc : null;
    renderCases(want);
  }

  const reload = () => loadDetail(d.scenario.scenarioId, selectedTc);

  // ------------------------------------------------------------------ execution method (step5)

  async function loadExec() {
    try {
      xp = await Api.get('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/exec-prefs');
    } catch (e) {
      xp = null;
    }
  }

  const xcase = (tcId) => (xp ? xp.cases.find((x) => x.tcId === tcId) : null);
  const envName = (id) => {
    const e = xp && xp.envs.find((x) => x.envId === id);
    return e ? e.envName : id ? '#' + id : '';
  };

  function envOptions(sel, value, firstLabel) {
    sel.textContent = '';
    sel.appendChild(new Option(firstLabel, ''));
    (xp ? xp.envs : []).forEach((e) => sel.appendChild(new Option(e.envName + ' (' + e.envKind + ' · ' + e.baseUrl + ')'
      + (e.lastCheckOk === 'N' ? ' — 점검 실패' : e.lastCheckOk === 'Y' ? '' : ' — 점검 전'), e.envId)));
    sel.value = value == null ? '' : String(value);
  }

  function modeBadge(x) {
    const box = el('span');
    if (!x) return box;
    const b = el('span', 'tg-xm ' + x.effectiveMode + (x.modeSource === 'TC' ? '' : ' dflt'), XMODE[x.effectiveMode] || x.effectiveMode);
    b.title = XSRC[x.modeSource] + (x.effectiveEnvId ? ' · 환경 ' + envName(x.effectiveEnvId) : ' · 환경 없음');
    box.appendChild(b);
    if (x.warnings.length) {
      const w = el('span', 'tg-xwarn', '⚠');
      w.title = x.warnings.join('\n');
      box.appendChild(w);
    }
    return box;
  }

  function renderExec() {
    const bar = $('d-exec');
    if (!xp) {
      bar.hidden = true;
      return;
    }
    bar.hidden = d.scenario.status === 'RETIRED';
    if (xp.defaultLabel) $('x-mode-default').textContent = xp.defaultLabel;
    $('x-mode').value = xp.scenario.execMode || '';
    envOptions($('x-env'), xp.scenario.envId,
      xp.envs.length === 1 ? '자동 선택 (' + xp.envs[0].envName + ')' : xp.envs.length ? '선택 안 함' : '등록된 환경 없음');
    $('x-all').checked = false;
    const cnt = { AUTO: 0, ASSIST: 0, MANUAL: 0 };
    xp.cases.forEach((x) => cnt[x.effectiveMode]++);
    const warn = xp.cases.filter((x) => x.warnings.length).length;
    $('x-summary').textContent = '자동 ' + cnt.AUTO + ' · 보조 ' + cnt.ASSIST + ' · 수동 ' + cnt.MANUAL
      + (warn ? ' · 확인 필요 ' + warn + '건' : '') + (xp.envs.length ? '' : ' · 홈 화면에서 테스트 실행 환경을 먼저 등록하세요');
  }

  function refreshExecCells() {
    if (tcTable) tcTable.getRows().forEach((r) => r.update({ xMode: '' }));
  }

  async function saveExecScenario() {
    if (!Tg.needUser()) return;
    const body = { execMode: $('x-mode').value || null, envId: $('x-env').value || null, applyToCases: $('x-all').checked };
    if (body.applyToCases && xp.cases.some((x) => x.modeSource === 'TC' || x.envId)
      && !confirm('TC별로 따로 고른 실행 방법·환경을 지우고 모든 TC에 시나리오 값을 적용합니다. 계속할까요?')) return;
    try {
      xp = await Api.put('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/exec-pref', body);
      renderExec();
      refreshExecCells();
      renderTcDetail();
    } catch (e) {
      await Tg.showError(e, '실행 방법 저장 실패');
    }
  }

  async function saveExecCase(tcId, execMode, envId) {
    if (!Tg.needUser()) return false;
    try {
      xp = await Api.put('/api/v1/test-cases/' + enc(tcId) + '/exec-pref', { execMode: execMode || null, envId: envId || null });
      renderExec();
      refreshExecCells();
      if (selectedTc === tcId) renderTcDetail();
      return true;
    } catch (e) {
      await Tg.showError(e, '실행 방법 저장 실패');
      return false;
    }
  }

  function execBox(c) {
    const x = xcase(c.tcId);
    const box = el('div', 'tg-exec-box');
    box.dataset.testid = 'sc-tc-exec';
    if (!x) {
      box.appendChild(el('span', 'muted', c.status === 'RETIRED' ? '폐기된 TC는 실행하지 않습니다.' : '실행 방법 정보를 불러오지 못했습니다.'));
      return box;
    }
    const modes = [['', '시나리오 기본 따름']].concat(xp.modes.filter((m) => m.code !== 'AUTO' || x.autoAllowed)
      .map((m) => [m.code, m.label + ' — ' + m.description]));
    const ms = select(modes, x.execMode || '');
    ms.dataset.testid = 'sc-tc-exec-mode';
    const es = el('select');
    es.dataset.testid = 'sc-tc-exec-env';
    envOptions(es, x.envId, '시나리오 기본 따름');
    const grid = el('div', 'tg-head-grid');
    grid.append(field('테스트 실행 방법', ms), field('테스트 환경', es));
    box.appendChild(grid);
    const line = el('div', 'toolbar');
    line.appendChild(el('span', null, '적용: '));
    line.appendChild(modeBadge(x));
    line.appendChild(el('span', 'muted', ' ' + XSRC[x.modeSource] + ' · 채널 ' + c.execChannel
      + ' · 환경 ' + (x.effectiveEnvId ? envName(x.effectiveEnvId) : '없음')));
    line.appendChild(button('실행 방법 저장', 'btn-sm', () => saveExecCase(c.tcId, ms.value, es.value), 'sc-tc-exec-save'));
    box.appendChild(line);
    if (x.warnings.length) {
      const ul = el('ul');
      x.warnings.forEach((w) => ul.appendChild(el('li', null, w)));
      box.appendChild(ul);
    }
    return box;
  }

  function isStale() {
    const s = d.scenario;
    return s.staleYn === 'Y' || (d.latestFlow && Number(d.latestFlow.uflowId) !== Number(s.flowId));
  }

  function renderDetail() {
    const s = d.scenario;
    $('d-title').textContent = s.scenarioId + ' · ' + (s.scenarioName || '');
    $('d-status').textContent = '';
    $('d-status').appendChild(badge(Tg.STATUS, s.status));
    $('d-stale').textContent = '';
    if (isStale()) $('d-stale').appendChild(el('span', 'badge b-stale', '흐름 v' + s.flowVersionNo + ' → v' + (d.latestFlow ? d.latestFlow.versionNo : '?')));
    const meta = $('d-meta');
    meta.textContent = '';
    const m = (k, v) => v != null && v !== '' && meta.appendChild(el('span', null, k + ' ' + v));
    m('업무 코드', s.bizCode + (d.origin && d.origin.bizCodeSource && d.origin.bizCodeSource !== 'null' ? ' (' + d.origin.bizCodeSource + ')' : ''));
    m('명세', 'v' + s.specVersion);
    m('흐름', '#' + s.flowId + ' v' + s.flowVersionNo);
    m('출처', s.source);
    m('생성 작업', s.genRunId ? '#' + s.genRunId : null);
    m('프롬프트', s.promptVer);
    m('모델', s.aiModel);
    m('확정', s.confirmedBy ? s.confirmedBy + ' · ' + dt(s.confirmedAt) : null);
    if (s.reviewStatus && s.reviewStatus !== 'NONE') {
      meta.appendChild(el('span', 'badge b-review-' + s.reviewStatus, REVIEW[s.reviewStatus]
        + (s.reviewStatus === 'REQUESTED' ? ' (' + (s.reviewReqBy || '') + ')' : s.reviewerId ? ' (' + s.reviewerId + ')' : '')));
    }
    m('수정', s.modId ? s.modId + ' · ' + dt(s.modDt) : null);

    const banner = $('d-banner');
    banner.textContent = '';
    const addBanner = (cls, text, btn) => {
      const b = el('div', 'uf-banner ' + cls);
      b.appendChild(el('span', null, text));
      if (btn) b.appendChild(btn);
      banner.appendChild(b);
    };
    if (isStale()) addBanner('warn', '확정 흐름이 바뀌었습니다. 재생성하면 담당자 수정은 보존하고 새 흐름을 병합합니다.', button('재생성', 'btn-sm', regenerate));
    if (s.status === 'READY') addBanner('info', '확정된 명세입니다. 편집하려면 [수정 시작]으로 DRAFT로 바꿉니다 (다음 확정 때 새 버전).');
    if (s.status === 'RETIRED') addBanner('err', '폐기된 시나리오입니다 (읽기 전용).');
    if (s.reviewStatus === 'REQUESTED') addBanner('info', '검토 요청됨 — ' + (s.reviewReqBy || '') + (s.reviewComment ? ': ' + s.reviewComment : '')
      + ' · 다른 담당자가 [승인·반려]를 합니다.');
    if (s.reviewStatus === 'REJECTED') addBanner('err', '검토 반려 (' + (s.reviewerId || '') + '): ' + (s.reviewComment || '') + ' · 수정 후 다시 검토 요청하세요.');
    if (s.reviewStatus === 'APPROVED' && s.status === 'DRAFT') addBanner('info', '검토 승인 (' + (s.reviewerId || '') + ')'
      + (s.reviewComment ? ': ' + s.reviewComment : '') + ' — 확정할 수 있습니다. 내용을 고치면 다시 검토가 필요합니다.');
    const gw = (d.origin && d.origin.genWarnings) || [];
    if (gw.length) {
      const b = el('div', 'uf-banner warn');
      b.appendChild(warningsBox(gw));
      banner.appendChild(b);
    }

    $('h-name').value = s.scenarioName || '';
    $('h-desc').value = s.bizDesc || '';
    $('h-proc').value = s.procProcedure || '';
    $('h-owner').value = s.ownerId || '';
    const ed = editable();
    const hd = s.header || {};
    for (const k of HKEYS) {
      const i = $('hh-' + k);
      i.value = hd[k] == null ? '' : hd[k];
      if (i.tagName === 'SELECT') i.disabled = !ed; else i.readOnly = !ed;
    }
    ['h-name', 'h-desc', 'h-proc', 'h-owner'].forEach((id) => ($(id).readOnly = !ed));
    $('hh-reqPick').disabled = !ed;
    showReqNames();
    $('h-save').disabled = !ed;
    note(ed ? '' : '읽기 전용 — 편집 중(DRAFT) 상태에서만 저장할 수 있습니다', 'muted');

    $('t-edit').disabled = s.status !== 'READY';
    $('t-confirm').disabled = !ed;
    $('t-review-req').disabled = !ed || s.reviewStatus === 'REQUESTED';
    $('t-review').disabled = !ed || s.reviewStatus !== 'REQUESTED';
    $('t-add').disabled = !ed;
    $('t-regen').disabled = false;
    $('t-regen').textContent = s.status === 'RETIRED' ? '복원·재생성' : '재생성';
    $('t-delete').disabled = s.status === 'RETIRED';
    $('t-delete').textContent = s.specVersion > 0 ? '폐기' : '삭제';

    renderValidation(d.validation);
    renderCaseRules((d.origin && d.origin.caseRules) || null);
    renderExec();
    $('d-callflow').textContent = '';
    $('d-callflow').dataset.done = '';
    if ($('d-flow').open) renderCallFlow();
  }

  /** "TC 생성 근거": each candidate rule with what the facts gave it and how many TCs it made. */
  function renderCaseRules(r) {
    const box = $('d-rules');
    const sum = box.querySelector('summary');
    const body = box.querySelector('div');
    body.textContent = '';
    if (!r || !Array.isArray(r.rows)) {
      sum.textContent = 'TC 생성 근거 — 기록 없음 (재생성하면 표시)';
      return;
    }
    sum.textContent = 'TC 생성 근거 — 가능 ' + r.possible + '건 중 ' + r.made + '건 생성 (시나리오당 최대 ' + r.maxCases + '건'
      + (r.cutByMax > 0 ? ', ' + r.cutByMax + '건은 최대치로 제외' : '') + ')';
    const t = el('table');
    const hr = el('tr');
    ['규칙', '가능', '생성', '근거'].forEach((h) => hr.appendChild(el('th', null, h)));
    t.appendChild(hr);
    r.rows.forEach((row) => {
      const tr = el('tr', row.possible ? null : 'zero');
      tr.appendChild(el('td', null, row.label));
      tr.appendChild(el('td', 'num', String(row.possible)));
      tr.appendChild(el('td', 'num', String(row.made)));
      tr.appendChild(el('td', null, row.detail));
      t.appendChild(tr);
    });
    body.appendChild(t);
    const sc = r.sqlConstraints;
    if (sc) {
      body.appendChild(el('div', 'tg-rules-note', '변경 SQL ' + sc.dmlStatements + '개 · 파라미터 연결 ' + sc.mappedBinds + '개'
        + ' · 컬럼 메타 있음 ' + (sc.tablesWithMeta || []).length + ' / 없음 ' + (sc.tablesWithoutMeta || []).length + ' 테이블'));
      const reasons = sc.reasons || {};
      const keys = Object.keys(reasons);
      if (keys.length) {
        const ul = el('ul');
        keys.forEach((k) => ul.appendChild(el('li', null, k + ' ← ' + (reasons[k] || []).join(', '))));
        body.appendChild(ul);
      }
    }
  }

  function renderValidation(v) {
    const box = $('d-validation');
    const sum = box.querySelector('summary');
    sum.textContent = '';
    sum.appendChild(el('span', null, '검증 '));
    sum.appendChild(el('span', v.errorCount ? 'badge b-err' : 'badge b-confirmed', '오류 ' + v.errorCount));
    sum.appendChild(document.createTextNode(' '));
    sum.appendChild(el('span', v.warningCount ? 'badge b-warn' : 'badge b-none', '경고 ' + v.warningCount));
    const body = box.querySelector('div');
    body.textContent = '';
    if (v.errorCount) body.appendChild(Tg.findings(v.errors, pickFinding));
    if (v.warningCount) body.appendChild(Tg.findings(v.warnings, pickFinding));
    if (!v.errorCount && !v.warningCount) body.appendChild(el('p', 'muted', '문제 없음'));
  }

  function pickFinding(f) {
    if ($('tg-dlg') && $('tg-dlg').open) $('tg-dlg').close();
    if (f.tcId) selectCase(f.tcId, true);
  }

  async function refreshValidation() {
    try {
      d.validation = await Api.post('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/validate');
      renderValidation(d.validation);
    } catch (e) {
      /* the next reload shows it */
    }
  }

  function renderCallFlow() {
    const box = $('d-callflow');
    if (box.dataset.done) return;
    box.dataset.done = '1';
    if (!d.scenario.callFlowText) {
      box.appendChild(el('p', 'muted', '호출 흐름 없음'));
      return;
    }
    FlowDiagram.renderText(box, d.scenario.callFlowText, 'tg-callflow-svg');
  }

  // ------------------------------------------------------------------ TC grid

  function caseRows() {
    const all = $('c-retired').checked;
    return d.cases.filter((c) => all || c.status !== 'RETIRED');
  }

  function renderCases(selectId) {
    const rows = caseRows();
    $('c-count').textContent = rows.length + '건';
    const ed = editable();
    const canEdit = (cell) => ed && cell.getRow().getData().status !== 'RETIRED';
    const cols = [
      { title: 'No', field: 'tcNo', width: 55, hozAlign: 'right' },
      { title: '유형', field: 'tcType', width: 80, editor: 'list', editable: canEdit,
        editorParams: { values: Object.fromEntries(TYPES) }, formatter: (c) => el('span', null, Tg.TYPE[c.getValue()] || c.getValue()) },
      { title: 'TC명', field: 'tcName', minWidth: 200, editor: 'input', editable: canEdit, editorParams: { elementAttributes: { maxlength: '255' } },
        formatter: (c) => {
          const r = c.getRow().getData();
          const box = el('span');
          if (r.edited) box.appendChild(el('span', 'tg-edited', '● '));
          box.appendChild(document.createTextNode(c.getValue() || ''));
          return box;
        } },
      { title: '채널', field: 'execChannel', width: 65 },
      { title: '실행 방법', field: 'xMode', width: 95, headerTooltip: '테스트 실행 방법 (명세 상태와 관계없이 변경 가능). 점선 = 기본값을 따름',
        editor: 'list', editable: (cell) => !!xcase(cell.getRow().getData().tcId),
        editorParams: (cell) => {
          const x = xcase(cell.getRow().getData().tcId);
          const v = { '': '시나리오 기본', AUTO: '자동', ASSIST: '보조', MANUAL: '수동' };
          if (x && !x.autoAllowed) delete v.AUTO;
          return { values: v };
        },
        mutator: (v, row) => {
          const x = xcase(row.tcId);
          return x ? x.execMode || '' : '';
        },
        formatter: (c) => modeBadge(xcase(c.getRow().getData().tcId)) },
      { title: '메뉴', field: 'menuId', width: 90 },
      { title: '우선', field: 'priority', width: 70, editor: 'list', editable: canEdit, editorParams: { values: Object.fromEntries(PRIOS) },
        formatter: (c) => el('span', null, (PRIOS.find((p) => p[0] === c.getValue()) || [, c.getValue()])[1]) },
      { title: '테스터', field: 'testerId', width: 90, editor: 'input', editable: canEdit },
      { title: '상태', field: 'status', width: 90, formatter: (c) => {
        const r = c.getRow().getData();
        const box = el('span');
        box.appendChild(badge(Tg.STATUS, c.getValue()));
        if (r.newYn === 'Y') box.appendChild(el('span', 'badge b-new', 'NEW'));
        return box;
      } },
      { title: '출처', field: 'source', width: 65, formatter: (c) => badge(Tg.SOURCE, c.getValue()) },
      { title: '쿼리', field: 'queryCount', width: 60, hozAlign: 'right' },
    ];
    if (tcTable) tcTable.destroy();
    tcTable = new Tabulator('#tc-grid', {
      data: rows,
      index: 'tcId',
      layout: 'fitColumns',
      height: 'calc(100vh - 600px)',
      placeholder: 'TC 없음',
      columns: cols,
      rowFormatter: (row) => {
        row.getElement().classList.toggle('tg-retired', row.getData().status === 'RETIRED');
        row.getElement().classList.toggle('tg-selected', row.getData().tcId === selectedTc);
        row.getElement().dataset.testid = 'sc-tc-' + row.getData().tcId;
      },
    });
    tcTable.on('rowClick', (e, row) => selectCase(row.getData().tcId));
    tcTable.on('cellEdited', (cell) => saveCell(cell));
    tcTable.on('tableBuilt', () => {
      if (selectId) selectCase(selectId, true);
      else if (!selectedTc || !rows.some((r) => r.tcId === selectedTc)) {
        selectedTc = null;
        renderTcDetail();
      } else renderTcDetail();
    });
  }

  async function saveCell(cell) {
    if (cell.getValue() === cell.getOldValue()) return;
    if (cell.getField() === 'xMode') {
      const tcId = cell.getRow().getData().tcId;
      const x = xcase(tcId);
      if (!(await saveExecCase(tcId, cell.getValue(), x && x.envId))) cell.restoreOldValue();
      return;
    }
    if (!Tg.needUser()) return cell.restoreOldValue();
    const tcId = cell.getRow().getData().tcId;
    const body = { lockVersion, [cell.getField()]: cell.getValue() };
    try {
      const r = await Api.put('/api/v1/test-cases/' + enc(tcId), body);
      lockVersion = r.lockVersion;
      const c = d.cases.find((x) => x.tcId === tcId);
      if (c) {
        c[cell.getField()] = cell.getValue();
        if (['tcName', 'tcType', 'priority'].includes(cell.getField())) c.edited = true;
      }
      cell.getRow().reformat();
      refreshValidation();
      if (selectedTc === tcId) renderTcDetail();
    } catch (e) {
      cell.restoreOldValue();
      await Tg.showError(e, 'TC 저장 실패');
      if (e.status === 409) reload();
    }
  }

  function selectCase(tcId, scroll) {
    selectedTc = tcId;
    if (tcTable) {
      tcTable.getRows().forEach((r) => r.reformat());
      if (scroll) {
        const row = tcTable.getRow(tcId);
        if (row) row.scrollTo();
        else if (!$('c-retired').checked && d.cases.some((c) => c.tcId === tcId && c.status === 'RETIRED')) {
          $('c-retired').checked = true;
          renderCases(tcId);
          return;
        }
      }
    }
    renderTcDetail();
  }

  // ------------------------------------------------------------------ TC detail

  function renderTcDetail() {
    const box = $('tc-detail');
    box.textContent = '';
    const c = d.cases.find((x) => x.tcId === selectedTc);
    if (!c) {
      box.appendChild(el('p', 'muted', 'TC를 선택하세요.'));
      return;
    }
    const ed = editable() && c.status !== 'RETIRED';
    const h = el('h3');
    h.appendChild(el('span', null, c.tcId));
    h.appendChild(badge(Tg.STATUS, c.status));
    h.appendChild(badge(Tg.SOURCE, c.source));
    if (c.edited) h.appendChild(el('span', 'badge b-new', '수정됨'));
    box.appendChild(h);
    const meta = el('div', 'tg-meta');
    meta.appendChild(el('span', null, 'TC 키 ' + (c.tcKey || '')));
    if (c.branch) meta.appendChild(el('span', null, '분기 ' + JSON.stringify(c.branch)));
    if ((c.evidence || []).length) meta.appendChild(el('span', null, '근거 ' + c.evidence.join(', ')));
    box.appendChild(meta);

    const f = {
      purpose: input('textarea', c.purpose, { maxLength: 1000, rows: 2, readOnly: !ed }),
      precondition: input('textarea', c.precondition, { maxLength: 1000, rows: 2, readOnly: !ed }),
      verifyMethod: input('textarea', c.verifyMethod, { maxLength: 1000, rows: 3, readOnly: !ed }),
      expectedKind: select(EXPECTS, c.expectedKind, { disabled: !ed }),
      execChannel: select(CHANNELS, c.execChannel, { disabled: !ed }),
      menuId: input('text', c.menuId, { maxLength: 100, readOnly: !ed }),
      devId: input('text', c.devId, { maxLength: 100, readOnly: !ed }),
      reviewerId: input('text', c.reviewerId, { maxLength: 100, readOnly: !ed }),
    };
    Object.entries(f).forEach(([k, i]) => (i.dataset.testid = 'sc-tc-' + k));
    const ch = c.header || {};
    const hf = {
      reqId: input('text', ch.reqId, { maxLength: 500, readOnly: !ed }),
      testCategory: select([['', '-'], ...CATEGORIES], ch.testCategory || '', { disabled: !ed }),
      extSystems: input('text', ch.extSystems, { maxLength: 500, readOnly: !ed }),
    };
    const prepText = input('textarea', c.dataPrep ? JSON.stringify(c.dataPrep, null, 2) : '', { rows: 5, readOnly: !ed,
      className: 'tg-prep', placeholder: '없음 — 명세의 입력값 그대로 실행. 예: {"mode":"PICK_EXISTING","sql":"SELECT ...","map":{"입력경로":"컬럼"}}' });
    prepText.dataset.testid = 'sc-tc-dataPrep';
    const form = el('div', 'tg-form');
    form.append(field('목적', f.purpose), field('사전 조건', f.precondition), field('검증 방안', f.verifyMethod));
    const hdr = el('div', 'tg-head-grid');
    hdr.append(field('요구사항 ID', hf.reqId), field('테스트 분류', hf.testCategory), field('연계 시스템', hf.extSystems),
      field('우선순위', el('span', null, (PRIOS.find((p) => p[0] === c.priority) || [null, c.priority])[1] + ' (시나리오 위험도 연동)')));
    form.appendChild(hdr);
    const prepField = field('테스트 데이터 준비 (실행 전에 대상 행을 골라 키 값을 입력에 넣음)', prepText);
    if (c.dataPrep && c.dataPrep.note) prepField.appendChild(el('small', 'muted', c.dataPrep.note));
    form.appendChild(prepField);
    const two = el('div', 'tg-head-grid');
    two.append(field('기대 결과', f.expectedKind), field('실행 방식', f.execChannel), field('메뉴 ID', f.menuId), field('개발자', f.devId),
      field('검토자', f.reviewerId));
    form.appendChild(two);
    box.appendChild(form);
    box.appendChild(execBox(c));

    const bar = el('div', 'toolbar');
    if (ed) {
      bar.appendChild(button('TC 저장', 'btn-sm', async () => {
        if (!Tg.needUser()) return;
        const body = { lockVersion };
        for (const [k, i] of Object.entries(f)) {
          const v = i.value === '' ? null : i.value;
          if ((c[k] ?? null) !== v) body[k] = v;
        }
        const header = {};
        for (const [k, i] of Object.entries(hf)) {
          const v = i.value === '' ? null : i.value;
          if (((c.header || {})[k] ?? null) !== v) header[k] = v;
        }
        if (Object.keys(header).length) body.header = header;
        const before = c.dataPrep ? JSON.stringify(c.dataPrep, null, 2) : '';
        if (prepText.value.trim() !== before.trim()) {
          try {
            body.dataPrep = prepText.value.trim() ? JSON.parse(prepText.value) : null;
          } catch (err) {
            Tg.info('데이터 준비 형식 오류', 'JSON 형식이 아닙니다: ' + err.message);
            return;
          }
        }
        if (Object.keys(body).length === 1) return;
        try {
          const r = await Api.put('/api/v1/test-cases/' + enc(c.tcId), body);
          lockVersion = r.lockVersion;
          reload();
        } catch (e) {
          await Tg.showError(e, 'TC 저장 실패');
          if (e.status === 409) reload();
        }
      }, 'sc-tc-save'));
    }
    const edit = el('a', null, '데이터·쿼리 편집 →');
    edit.href = 'testdata.html#project=' + enc($('f-project').value) + '&scenario=' + enc(d.scenario.scenarioId) + '&tc=' + enc(c.tcId);
    edit.className = 'btn-link';
    edit.style.color = 'var(--primary)';
    edit.dataset.testid = 'sc-tc-testdata';
    bar.appendChild(edit);
    bar.appendChild(button('내보내기', 'btn-sm btn-sec', async () => {
      try {
        Tg.download(c.tcId + '.json', await Api.get('/api/v1/test-cases/' + enc(c.tcId) + '/export?format=json'));
      } catch (e) {
        Tg.showError(e, '내보내기 실패');
      }
    }, 'sc-tc-export'));
    if (ed) {
      bar.appendChild(button(c.everReadyYn === 'Y' ? '폐기' : '삭제', 'btn-sm btn-danger', async () => {
        if (!Tg.needUser()) return;
        if (!confirm(c.tcId + (c.everReadyYn === 'Y' ? ' 를 폐기할까요? (확정 이력이 있어 RETIRED로 남습니다)' : ' 를 삭제할까요?'))) return;
        try {
          await Api.del('/api/v1/test-cases/' + enc(c.tcId) + '?lockVersion=' + lockVersion);
          selectedTc = null;
          reload();
        } catch (e) {
          await Tg.showError(e, 'TC 삭제 실패');
          if (e.status === 409) reload();
        }
      }, 'sc-tc-delete'));
    }
    box.appendChild(bar);

    box.appendChild(el('h3', null, '절차 ' + (c.steps || []).length + '단계 · 검증 쿼리 ' + c.queryCount));
    const ol = el('ol', 'tg-steps');
    for (const st of c.steps || []) {
      const li = el('li');
      li.appendChild(el('span', 'kind', st.actionKind));
      li.appendChild(document.createTextNode(st.actionDesc || ''));
      const extra = [];
      if (st.input && Object.keys(st.input).length) extra.push('입력 ' + Object.keys(st.input).length);
      if ((st.queries || []).length) extra.push('쿼리 ' + st.queries.length);
      if (st.source === 'USER') extra.push('사람 추가');
      if (extra.length) li.appendChild(el('span', 'muted', ' (' + extra.join(' · ') + ')'));
      if (st.expectedDesc) li.appendChild(el('div', 'muted', '→ ' + st.expectedDesc));
      ol.appendChild(li);
    }
    box.appendChild(ol);
    const v = d.validation;
    const mine = [...(v.errors || []), ...(v.warnings || [])].filter((x) => x.tcId === c.tcId);
    if (mine.length) {
      box.appendChild(el('h3', null, '이 TC의 검증 결과'));
      box.appendChild(Tg.findings(mine));
    }
  }

  // ================================================================== toolbar

  function note(text, cls) {
    const n = $('h-note');
    n.textContent = text;
    n.className = 'tg-readonly-note ' + (cls === 'ok' ? 'tg-ok' : cls === 'warn' ? 'tg-warn' : 'muted');
  }

  async function saveHeader() {
    if (!Tg.needUser()) return;
    const s = d.scenario;
    const body = { lockVersion };
    const pairs = [['scenarioName', 'h-name'], ['bizDesc', 'h-desc'], ['procProcedure', 'h-proc'], ['ownerId', 'h-owner']];
    for (const [k, id] of pairs) if ((s[k] || '') !== $(id).value) body[k] = $(id).value;
    const hd = s.header || {};
    const header = {};
    for (const k of HKEYS) {
      const v = $('hh-' + k).value;
      if ((hd[k] == null ? '' : String(hd[k])) !== v) header[k] = v === '' ? null : v;
    }
    if (Object.keys(header).length) body.header = header;
    const changed = Object.keys(body).filter((k) => k !== 'lockVersion' && k !== 'header').length + Object.keys(header).length;
    if (!changed) {
      note('바뀐 내용이 없어 저장하지 않았습니다', 'muted');
      return;
    }
    try {
      const r = await Api.put('/api/v1/scenarios/' + enc(s.scenarioId), body);
      lockVersion = r.lockVersion;
      await reload();
      note('시나리오 정보 ' + changed + '개 항목을 저장했습니다 (' + new Date().toLocaleTimeString() + ')'
        + (header.reqId !== undefined ? ' · TC 요구사항 ID도 함께 바뀜' : '') + (s.reviewStatus && s.reviewStatus !== 'NONE' ? ' · 리뷰 상태 초기화' : ''), 'ok');
    } catch (e) {
      await Tg.showError(e, '저장 실패');
      if (e.status === 409) reload();
    }
  }

  async function startEdit() {
    if (!Tg.needUser()) return;
    try {
      await Api.post('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/edit', { lockVersion });
      reload();
    } catch (e) {
      await Tg.showError(e, '수정 시작 실패');
      if (e.status === 409) reload();
    }
  }

  async function validate() {
    try {
      const v = await Api.post('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/validate');
      d.validation = v;
      renderValidation(v);
      const body = el('div');
      body.appendChild(el('p', null, '오류 ' + v.errorCount + '건 (확정 차단)'));
      body.appendChild(Tg.findings(v.errors, pickFinding));
      body.appendChild(el('p', null, '경고 ' + v.warningCount + '건 (확인 후 확정 가능)'));
      body.appendChild(Tg.findings(v.warnings, pickFinding));
      Tg.dialog('명세 검증', body, [['닫기', true]], null, true);
    } catch (e) {
      Tg.showError(e, '검증 실패');
    }
  }

  async function confirmSpec() {
    if (!Tg.needUser()) return;
    let v;
    try {
      v = await Api.post('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/validate');
    } catch (e) {
      return Tg.showError(e, '검증 실패');
    }
    d.validation = v;
    renderValidation(v);
    const body = el('div', 'tg-form');
    if (v.errorCount) {
      body.appendChild(el('p', 'tg-err', '오류 ' + v.errorCount + '건이 있어 확정할 수 없습니다.'));
      body.appendChild(Tg.findings(v.errors, pickFinding));
      return Tg.dialog('확정 불가', body, [['닫기', false]], null, true);
    }
    body.appendChild(el('p', null, '확정하면 명세 v' + (d.scenario.specVersion + 1) + ' 스냅샷이 저장되고, TC가 실행 대상(READY)이 됩니다.'));
    const ack = input('checkbox');
    ack.dataset.testid = 'sc-confirm-ack';
    if (v.warningCount) {
      body.appendChild(el('p', null, '경고 ' + v.warningCount + '건'));
      body.appendChild(Tg.findings(v.warnings, pickFinding));
      const l = el('label', 'tg-field inline');
      l.append(ack, el('span', null, '경고를 확인했습니다'));
      body.appendChild(l);
    }
    const memo = input('text', '', { maxLength: 1000, placeholder: '확정 메모 (선택)' });
    memo.dataset.testid = 'sc-confirm-memo';
    body.appendChild(field('메모', memo));
    const ok = await Tg.dialog('명세 확정', body, [['취소', false], ['확정', true, 'sc-confirm-ok']], () => {
      if (v.warningCount && !ack.checked) {
        ack.focus();
        return false;
      }
      return true;
    }, true);
    if (!ok) return;
    try {
      const r = await Api.post('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/confirm',
        { lockVersion, memo: memo.value || null, acknowledgeWarnings: ack.checked });
      await Tg.info('확정 완료', '명세 v' + r.specVersion + ' · TC ' + r.caseCount + '건 · 검증 쿼리 ' + r.queryCount + '건');
      reload();
    } catch (e) {
      await Tg.showError(e, '확정 실패');
      reload();
    }
  }

  async function requestReview() {
    if (!Tg.needUser()) return;
    const body = el('div', 'tg-form');
    body.appendChild(el('p', 'muted', '작성을 마친 명세를 다른 담당자에게 검토 요청합니다. 검토자는 [승인·반려]로 결과를 남기고, 요청자 본인은 승인할 수 없습니다.'));
    const memo = input('textarea', '', { rows: 3, maxLength: 2000, placeholder: '검토 요청 메모 (선택)' });
    body.appendChild(memo);
    if (!await Tg.dialog('검토 요청 — ' + d.scenario.scenarioId, body, [['취소', false], ['검토 요청', true]])) return;
    try {
      const r = await Api.post('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/review-request', { lockVersion, comment: memo.value || null });
      lockVersion = r.lockVersion;
      reload();
    } catch (e) {
      await Tg.showError(e, '검토 요청 실패');
      if (e.status === 409) reload();
    }
  }

  async function reviewSpec() {
    if (!Tg.needUser()) return;
    const s = d.scenario;
    const body = el('div', 'tg-form');
    body.appendChild(el('p', null, '요청자: ' + (s.reviewReqBy || '-') + (s.reviewComment ? ' · 메모: ' + s.reviewComment : '')));
    body.appendChild(el('p', 'muted', '표준 항목(요구사항·사전 조건·검증 범위), TC 구성, 데이터 준비를 확인하세요. 반려는 사유가 필수입니다.'));
    const memo = input('textarea', '', { rows: 3, maxLength: 2000, placeholder: '검토 의견 (반려 시 필수)' });
    body.appendChild(memo);
    const decision = await Tg.dialog('검토 — ' + s.scenarioId, body, [['취소', false], ['반려', 'REJECTED'], ['승인', 'APPROVED']],
      (v) => v !== 'REJECTED' || memo.value.trim().length > 0);
    if (!decision) return;
    try {
      const r = await Api.post('/api/v1/scenarios/' + enc(s.scenarioId) + '/review', { lockVersion, decision, comment: memo.value || null });
      lockVersion = r.lockVersion;
      reload();
    } catch (e) {
      await Tg.showError(e, '검토 처리 실패');
      if (e.status === 409) reload();
    }
  }

  /**
   * Long text field (처리 절차, 업무 설명, 업무 절차) in a large popup. Editable when the field is; [적용] copies the text
   * back to the field and [저장] still stores it.
   */
  async function expandField(id) {
    const src = $(id);
    if (!src) return;
    const label = src.closest('label').querySelector('span').firstChild.textContent.trim();
    const body = el('div');
    const ta = el('textarea', 'tg-expand-text');
    ta.value = src.value;
    ta.readOnly = src.readOnly;
    ta.maxLength = src.maxLength > 0 ? src.maxLength : 4000;
    ta.dataset.testid = 'sc-expand-text';
    const info = el('p', 'muted');
    const count = () => { info.textContent = ta.value.split('\n').length + '줄 · ' + ta.value.length + ' / ' + ta.maxLength + '자' + (ta.readOnly ? ' · 읽기 전용' : ''); };
    ta.addEventListener('input', count);
    count();
    body.append(ta, info);
    const acts = ta.readOnly ? [['복사', 'copy'], ['닫기', false]] : [['복사', 'copy'], ['취소', false], ['적용', true, 'sc-expand-ok']];
    for (;;) {
      const r = await Tg.dialog(label + (d && d.scenario ? ' — ' + d.scenario.scenarioId : ''), body, acts, null, true);
      if (r === 'copy') {
        try { await navigator.clipboard.writeText(ta.value); } catch (e) { ta.select(); document.execCommand('copy'); }
        continue;
      }
      if (r === true && src.value !== ta.value) {
        src.value = ta.value;
        note(label + '을(를) 고쳤습니다. [시나리오 정보 저장]을 눌러야 반영됩니다.', 'warn');
      }
      return;
    }
  }

  // ---------------------------------------------------------------- requirement IDs of the scenario header

  const REQ_SCOPE = { BACKEND: '백엔드', FRONTEND: '화면', CSV: 'CSV' };
  let reqCache = { project: null, list: null };

  async function requirementList() {
    const project = $('f-project').value;
    if (!project) return [];
    if (reqCache.project !== project || !reqCache.list) {
      try {
        reqCache = { project, list: await Api.get('/api/v1/projects/' + enc(project) + '/requirements') };
      } catch (e) {
        return [];
      }
    }
    return reqCache.list;
  }

  function reqIds(text) {
    return (text || '').split(/[,;\s]+/).map((x) => x.trim()).filter(Boolean);
  }

  /** Names of the requirement IDs typed in the header, unknown IDs marked. */
  async function showReqNames() {
    const box = $('hh-reqNames');
    const ids = reqIds($('hh-reqId').value);
    box.textContent = '';
    if (!ids.length) {
      box.textContent = '연결된 요구사항 없음 — [선택]으로 지정하거나, 요구사항 추적성에서 [요구사항 다시 연결]';
      return;
    }
    const list = await requirementList();
    const byId = new Map(list.map((r) => [r.reqId, r]));
    box.textContent = ids.map((id) => {
      const r = byId.get(id);
      return r ? id + ' ' + r.reqName + ' [' + (REQ_SCOPE[r.reqScope] || r.reqScope) + ']' : id + ' (요구사항 목록에 없음)';
    }).join(' · ');
  }

  /** Requirement picker: search the list, tick the requirements of this scenario; [저장] stores them. */
  async function pickRequirements() {
    const list = await requirementList();
    if (!list.length) {
      Tg.info('요구사항 선택', '등록된 요구사항이 없습니다. 시스템 관리 > 요구사항 정의서에서 적재하거나 요구사항 추적성에서 CSV를 등록하세요.');
      return;
    }
    const chosen = new Set(reqIds($('hh-reqId').value));
    const body = el('div', 'tg-form');
    const bar = el('div', 'toolbar');
    const q = input('search', '', { placeholder: 'ID · 이름 · 업무 영역 · 메뉴 ID · URL', size: 40 });
    q.dataset.testid = 'sc-reqpick-q';
    const scope = select([['', '전체'], ['BACKEND', '백엔드'], ['FRONTEND', '화면'], ['CSV', 'CSV']], '');
    const onlySel = input('checkbox');
    const ol = el('label', null);
    ol.append(onlySel, document.createTextNode(' 선택한 것만'));
    bar.append(q, scope, ol);
    const note = el('p', 'muted');
    const wrap = el('div', 'wb-scroll');
    wrap.style.maxHeight = '55vh';
    body.append(bar, note, wrap);
    // the scenario's own menu / URL words first, so the likely requirements are on top
    const hint = [d.scenario.flowKey, (d.scenario.header || {}).menuPath, (d.scenario.header || {}).screenPath, d.scenario.scenarioName]
      .filter(Boolean).join(' ').toLowerCase();
    const near = (r) => (r.matchPattern || '').split('|').some((p) => p.trim().length >= 2 && hint.includes(p.trim().toLowerCase()));
    function draw() {
      wrap.textContent = '';
      const words = q.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
      const rows = list.filter((r) => (!scope.value || r.reqScope === scope.value) && (!onlySel.checked || chosen.has(r.reqId))
        && words.every((w) => [r.reqId, r.reqName, r.bizArea, r.matchPattern].join(' ').toLowerCase().includes(w)))
        .sort((a, b) => (chosen.has(b.reqId) - chosen.has(a.reqId)) || (near(b) - near(a)) || a.reqId.localeCompare(b.reqId));
      note.textContent = '선택 ' + chosen.size + '건 · 표시 ' + Math.min(rows.length, 300) + ' / ' + rows.length + '건 (선택한 것, 이 시나리오와 메뉴·URL이 겹치는 것 순)';
      const t = el('table', 'tg-rtm');
      const hr = el('tr');
      ['', '요구사항 ID', '요구사항명', '구분', '업무 영역', '세부'].forEach((h) => hr.appendChild(el('th', null, h)));
      t.appendChild(hr);
      for (const r of rows.slice(0, 300)) {
        const tr = el('tr');
        const cb = input('checkbox');
        cb.checked = chosen.has(r.reqId);
        cb.dataset.testid = 'sc-reqpick-' + r.reqId;
        cb.addEventListener('change', () => {
          if (cb.checked) chosen.add(r.reqId); else chosen.delete(r.reqId);
          note.textContent = note.textContent.replace(/^선택 \d+건/, '선택 ' + chosen.size + '건');
        });
        const c0 = el('td');
        c0.appendChild(cb);
        const name = el('td', null, r.reqName || '');
        if (near(r)) name.appendChild(el('span', 'badge b-confirmed', '관련'));
        tr.append(c0, el('td', null, r.reqId), name, el('td', null, REQ_SCOPE[r.reqScope] || r.reqScope || ''), el('td', null, r.bizArea || ''),
          el('td', null, r.detailCount == null ? '' : r.detailCount + '건'));
        t.appendChild(tr);
      }
      wrap.appendChild(t);
    }
    let tm = null;
    q.addEventListener('input', () => { clearTimeout(tm); tm = setTimeout(draw, 200); });
    scope.addEventListener('change', draw);
    onlySel.addEventListener('change', draw);
    draw();
    const ok = await Tg.dialog('요구사항 선택 — ' + d.scenario.scenarioId, body, [['취소', false], ['적용', true, 'sc-reqpick-ok']], null, true);
    if (!ok) return;
    $('hh-reqId').value = [...chosen].join(', ');
    showReqNames();
    note('요구사항 ID를 바꿨습니다. [시나리오 정보 저장]을 눌러야 반영됩니다 (TC는 따로 지정하지 않았으면 함께 바뀜).', 'warn');
  }

  async function requirementsDialog() {
    const project = $('f-project').value;
    if (!project) return;
    const run = Number($('f-run').value) || null;
    const body = el('div', 'tg-form');
    body.appendChild(el('p', 'muted', '요구사항 목록 CSV (필수 열: 요구사항ID, 요구사항명 / 선택: 업무영역, 설명, 우선순위, 연결규칙, 출처). '
      + '연결규칙은 URL·메뉴 ID·시나리오명에 들어가는 문자열이며 | 로 여러 개를 적습니다. 다음 TC 생성부터 시나리오 요구사항 ID가 자동 연결됩니다.'));
    const bar = el('div', 'toolbar');
    const file = input('file', null, { accept: '.csv,text/csv' });
    bar.appendChild(file);
    bar.appendChild(button('CSV 등록', 'btn-sm', async () => {
      if (!file.files.length || !Tg.needUser()) return;
      const fd = new FormData();
      fd.append('file', file.files[0]);
      try {
        const r = await Api.upload('/api/v1/projects/' + enc(project) + '/requirements', fd);
        Tg.info('요구사항 등록', r.loaded + '건 · ' + r.note);
        reqCache = { project: null, list: null };
        load();
      } catch (e) {
        Tg.showError(e, '요구사항 등록 실패');
      }
    }));
    bar.appendChild(button('요구사항 다시 연결', 'btn-sm btn-sec', async () => {
      if (!Tg.needUser()) return;
      if (!confirm('기존 시나리오' + (run ? '(RUN #' + run + ')' : '') + '에 현재 요구사항 목록의 연결 규칙(메뉴 ID·URL·컨트롤러·JSP)을 다시 적용할까요?\n사람이 직접 입력한 요구사항 ID는 그대로 둡니다. 재생성은 하지 않습니다.')) return;
      try {
        const r = await Api.post('/api/v1/projects/' + enc(project) + '/requirements/relink' + (run ? '?analysisRunId=' + run : ''), {});
        Tg.info('요구사항 다시 연결', '시나리오 ' + r.scenarios + '건 중 변경 ' + r.changed + '건 · 연결됨 ' + r.linked + '건 · 직접 입력 유지 ' + r.manualKept + '건 · TC ' + r.testCases + '건 갱신');
        reqCache = { project: null, list: null };
        load();
        if (listTable) listTable.setData();
      } catch (e) {
        Tg.showError(e, '요구사항 다시 연결 실패');
      }
    }, 'sc-req-relink'));
    bar.appendChild(button('추적성 매트릭스 Excel', 'btn-sm btn-sec', () =>
      downloadXlsx('/api/v1/projects/' + enc(project) + '/rtm.xlsx' + (run ? '?analysisRunId=' + run : ''))));
    body.appendChild(bar);
    const box = el('div');
    body.appendChild(box);
    async function load() {
      box.textContent = '';
      let rows = [];
      try {
        rows = await Api.get('/api/v1/projects/' + enc(project) + '/rtm' + (run ? '?analysisRunId=' + run : ''));
      } catch (e) {
        box.appendChild(el('p', 'tg-err', '추적성 조회 실패: ' + e.message));
        return;
      }
      const reqCount = new Set(rows.filter((r) => r.reqId).map((r) => r.reqId)).size;
      const none = rows.filter((r) => r.coverage === 'NONE' && r.reqId).length;
      const unlinked = rows.filter((r) => !r.reqId).length;
      box.appendChild(el('p', null, '요구사항 ' + reqCount + '건 · 시나리오 없는 요구사항 ' + none + '건 · 요구사항 미연결 시나리오 ' + unlinked + '건'));
      const t = el('table', 'tg-rtm');
      const hr = el('tr');
      ['요구사항 ID', '요구사항명', '시나리오', 'TC', '실행', '통과', '실패', '차단', '미해결 결함', '충족도'].forEach((h) => hr.appendChild(el('th', null, h)));
      t.appendChild(hr);
      rows.forEach((r) => {
        const tr = el('tr');
        const sc = el('td');
        if (r.scenarioId) {
          const a = el('a', null, r.scenarioId + ' ' + (r.scenarioName || ''));
          a.href = '#project=' + enc(project) + '&scenario=' + enc(r.scenarioId);
          sc.appendChild(a);
        } else sc.textContent = '-';
        tr.append(el('td', null, r.reqId || '(미연결)'), el('td', null, r.reqName || ''), sc, el('td', null, r.tcCount ?? ''),
          el('td', null, r.executed ?? ''), el('td', null, r.pass ?? ''), el('td', null, r.fail ?? ''), el('td', null, r.block ?? ''),
          el('td', null, r.openDefects ? r.openDefects + ' (' + r.defectIds + ')' : r.openDefects ?? ''),
          el('td', 'cov-' + r.coverage, COVERAGE[r.coverage] || r.coverage));
        t.appendChild(tr);
      });
      box.appendChild(t);
    }
    load();
    await Tg.dialog('요구사항 추적성 — ' + project, body, [['닫기', false]], null, true);
  }

  async function regenerate() {
    if (!Tg.needUser()) return;
    const body = el('div', 'tg-form');
    body.appendChild(el('p', null, '최신 확정 흐름' + (d.latestFlow ? ' (v' + d.latestFlow.versionNo + ')' : '') + '으로 다시 생성하고 병합합니다.'));
    body.appendChild(el('p', 'muted', '사람이 수정한 필드·쿼리·추가 단계·직접 추가한 TC는 보존됩니다. 사라진 TC는 확정 이력이 있으면 폐기, 없으면 삭제됩니다. 시나리오는 DRAFT가 됩니다.'));
    const retired = d.scenario.status === 'RETIRED';
    if (retired) body.appendChild(el('p', 'sy-msg warn', '폐기된 시나리오입니다. 같은 ID(' + d.scenario.scenarioId + ')로 복원해 편집 중 상태로 다시 생성합니다.'));
    const ai = select([['', '설정값 사용'], ['ON', 'AI 사용'], ['OFF', '규칙만']], '');
    Tg.describeAi(ai);
    const max = input('number', '', { min: 1, max: 20, placeholder: '기본 8' });
    body.append(field('AI', ai), field('최대 TC 수', max));
    const ok = await Tg.dialog('재생성 — ' + d.scenario.scenarioId, body, [['취소', false], ['재생성', true, 'sc-regen-ok']]);
    if (!ok) return;
    const req = { lockVersion };
    if (d.scenario.status === 'RETIRED') req.reviveRetired = true;
    if (ai.value) req.aiMode = ai.value;
    if (max.value) req.maxCases = Number(max.value);
    try {
      const r = await Api.post('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/regenerate', req);
      await TgRun.progress(r.genRunId, () => reload());
    } catch (e) {
      Tg.showError(e, '재생성 실패');
    }
  }

  async function addCase() {
    if (!Tg.needUser()) return;
    const body = el('div', 'tg-form');
    const name = input('text', '', { maxLength: 255 });
    name.dataset.testid = 'sc-add-name';
    const type = select(TYPES, 'NORMAL');
    const purpose = input('textarea', '', { maxLength: 1000, rows: 2 });
    const expected = select(EXPECTS, 'REFLECTED');
    const copy = select([['', '(절차 없이 시작)'], ...d.cases.filter((c) => c.status !== 'RETIRED').map((c) => [c.tcId, c.tcId + ' · ' + c.tcName])], '');
    body.append(field('TC명', name), field('유형', type), field('목적', purpose), field('기대 결과', expected), field('절차 복사', copy));
    const ok = await Tg.dialog('TC 추가', body, [['취소', false], ['추가', true, 'sc-add-ok']], () => {
      if (!name.value.trim()) {
        name.focus();
        return false;
      }
      return true;
    });
    if (!ok) return;
    const req = { lockVersion, tcName: name.value.trim(), tcType: type.value, purpose: purpose.value || null, expectedKind: expected.value };
    if (copy.value) req.copyStepsFrom = copy.value;
    try {
      const r = await Api.post('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/test-cases', req);
      selectedTc = r.tcId;
      reload();
    } catch (e) {
      await Tg.showError(e, 'TC 추가 실패');
      if (e.status === 409) reload();
    }
  }

  async function versions() {
    const id = d.scenario.scenarioId;
    let list;
    try {
      list = await Api.get('/api/v1/scenarios/' + enc(id) + '/versions');
    } catch (e) {
      return Tg.showError(e, '버전 조회 실패');
    }
    const body = el('div');
    if (!list.length) {
      body.appendChild(el('p', 'muted', '확정 이력 없음'));
      return Tg.dialog('버전 이력 — ' + id, body, [['닫기', true]]);
    }
    const t = el('table', 'uf-table');
    const hr = el('tr');
    ['버전', '흐름', 'TC', '쿼리', '수용률', '확정', '메모', ''].forEach((x) => hr.appendChild(el('th', null, x)));
    t.appendChild(hr);
    for (const v of list) {
      const tr = el('tr');
      const st = v.stats || {};
      [
        'v' + v.specVersion, '#' + v.flowId + ' v' + v.flowVersionNo, st.caseCount, st.queryCount,
        st.acceptRate != null ? Math.round(st.acceptRate * 100) + '%' : '', (v.confirmedBy || '') + ' ' + dt(v.confirmedAt), v.memo || '',
      ].forEach((x) => tr.appendChild(el('td', null, x == null ? '' : String(x))));
      const td = el('td');
      td.appendChild(button('JSON', 'btn-sm btn-sec', async () => {
        try {
          Tg.download(id + '_v' + v.specVersion + '.json', await Api.get('/api/v1/scenarios/' + enc(id) + '/versions/' + v.specVersion));
        } catch (e) {
          Tg.showError(e, '조회 실패');
        }
      }));
      tr.appendChild(td);
      t.appendChild(tr);
    }
    body.appendChild(t);
    if (list.length > 1) {
      const opts = list.map((v) => [String(v.specVersion), 'v' + v.specVersion]);
      const from = select(opts, String(list[1].specVersion));
      const to = select(opts, String(list[0].specVersion));
      const out = el('div');
      const bar = el('div', 'toolbar');
      bar.append(el('span', 'muted', '비교'), from, el('span', null, '→'), to, button('차이 보기', 'btn-sm', async () => {
        out.textContent = '';
        try {
          const r = await Api.get('/api/v1/scenarios/' + enc(id) + '/versions/' + to.value + '/diff?against=' + from.value);
          out.appendChild(diffTable(r));
        } catch (e) {
          Tg.showError(e, '비교 실패');
        }
      }, 'sc-diff'));
      body.append(bar, out);
    }
    Tg.dialog('버전 이력 — ' + id, body, [['닫기', true]], null, true);
  }

  function diffTable(r) {
    const t = el('table', 'uf-table');
    const hr = el('tr');
    ['TC', '변화', '내용'].forEach((x) => hr.appendChild(el('th', null, x)));
    t.appendChild(hr);
    const CLS = { ADDED: 'ch-added', REMOVED: 'ch-removed', CHANGED: 'ch-changed' };
    const LBL = { ADDED: '추가', REMOVED: '삭제', CHANGED: '변경', SAME: '같음' };
    const short = (x) => {
      const s = x == null ? '∅' : typeof x === 'string' ? x : JSON.stringify(x);
      return s.length > 160 ? s.slice(0, 160) + '…' : s;
    };
    for (const c of r.cases.filter((x) => x.status !== 'SAME')) {
      const tr = el('tr');
      tr.appendChild(el('td', null, c.tcId + ' · ' + (c.tcName || '')));
      tr.appendChild(el('td', CLS[c.status], LBL[c.status] || c.status));
      const td = el('td');
      for (const ch of c.changes || []) td.appendChild(el('div', null, ch.field + ': ' + short(ch.before) + ' → ' + short(ch.after)));
      tr.appendChild(td);
      t.appendChild(tr);
    }
    if (t.children.length === 1) {
      const tr = el('tr');
      const td = el('td', 'muted', '차이 없음');
      td.colSpan = 3;
      tr.appendChild(td);
      t.appendChild(tr);
    }
    return t;
  }

  async function editLog() {
    let rows;
    try {
      rows = await Api.get('/api/v1/scenarios/' + enc(d.scenario.scenarioId) + '/edit-log');
    } catch (e) {
      return Tg.showError(e, '편집 기록 조회 실패');
    }
    const body = el('div');
    body.style.maxHeight = '60vh';
    body.style.overflow = 'auto';
    const t = el('table', 'uf-table');
    const hr = el('tr');
    ['일시', '사용자', '대상', '필드', '이전', '이후', '원 출처'].forEach((x) => hr.appendChild(el('th', null, x)));
    t.appendChild(hr);
    const cut = (s) => (s == null ? '' : String(s).length > 120 ? String(s).slice(0, 120) + '…' : String(s));
    for (const r of rows.slice().reverse()) {
      const tr = el('tr');
      const target = (r.tcId || '시나리오') + (r.stepSeq ? ' #' + r.stepSeq : '') + (r.querySeq ? '.' + r.querySeq : '');
      [dt(r.modDt), r.modId, target, r.field, cut(r.before), cut(r.after), r.sourceKind].forEach((x) => tr.appendChild(el('td', null, x || '')));
      t.appendChild(tr);
    }
    if (!rows.length) body.appendChild(el('p', 'muted', '편집 기록 없음'));
    else body.appendChild(t);
    Tg.dialog('편집 기록 — ' + d.scenario.scenarioId, body, [['닫기', true]], null, true);
  }

  async function deleteScenario() {
    if (!Tg.needUser()) return;
    const s = d.scenario;
    const msg = s.specVersion > 0
      ? s.scenarioId + ' 를 폐기할까요? 확정 이력이 있어 RETIRED로 남고 실행 대상에서 빠집니다.'
      : s.scenarioId + ' 를 삭제할까요? 확정한 적이 없어 완전히 지워집니다.';
    if (!confirm(msg)) return;
    try {
      await Api.del('/api/v1/scenarios/' + enc(s.scenarioId));
      location.hash = 'project=' + enc($('f-project').value);
    } catch (e) {
      Tg.showError(e, '삭제 실패');
    }
  }

  // ================================================================== project-level dialogs

  async function runsDialog() {
    const project = $('f-project').value;
    if (!project) return;
    let rows;
    try {
      rows = await Api.get('/api/v1/projects/' + enc(project) + '/test-gen-runs?size=50');
    } catch (e) {
      return Tg.showError(e, '생성 이력 조회 실패');
    }
    const body = el('div');
    const t = el('table', 'uf-table');
    const hr = el('tr');
    ['작업', '범위 / 모드', 'AI', '상태', '처리', '요청', '시작 / 종료', ''].forEach((x) => hr.appendChild(el('th', null, x)));
    t.appendChild(hr);
    for (const r of rows) {
      const tr = el('tr');
      ['#' + r.genRunId, r.scope + ' / ' + r.mode, r.aiMode, r.status, (r.done || 0) + '/' + (r.total || 0) + (r.failed ? ' (실패 ' + r.failed + ')' : ''),
        r.requestedBy, dt(r.startedAt) + ' ~ ' + dt(r.finishedAt)].forEach((x) => tr.appendChild(el('td', null, x || '')));
      const td = el('td');
      td.appendChild(button('상세', 'btn-sm btn-sec', () => {
        $('tg-dlg').close();
        setTimeout(() => TgRun.progress(r.genRunId, () => listTable.setData()), 0);
      }));
      tr.appendChild(td);
      t.appendChild(tr);
    }
    if (!rows.length) body.appendChild(el('p', 'muted', '생성 이력 없음'));
    else body.appendChild(t);
    Tg.dialog('생성 이력 — ' + project, body, [['닫기', true]], null, true);
  }

  async function bizDialog() {
    const project = $('f-project').value;
    if (!project) return;
    let rules;
    try {
      rules = await Api.get('/api/v1/projects/' + enc(project) + '/biz-codes');
    } catch (e) {
      return Tg.showError(e, '업무 코드 조회 실패');
    }
    const MATCH = [['URL_PREFIX', 'URL 접두'], ['PACKAGE_PREFIX', '패키지 접두'], ['MENU_PATH_PREFIX', '메뉴 경로 접두'], ['FLOW_KEY', '흐름 키']];
    const body = el('div');
    body.appendChild(el('p', 'muted', '규칙은 우선순위 순으로 적용됩니다. 업무 코드는 영문 대문자·숫자 2~10자. 이미 만든 시나리오의 ID는 바뀌지 않습니다.'));
    const t = el('table', 'tg-kv');
    const hr = el('tr');
    ['업무 코드', '업무명', '매칭 종류', '매칭 값', '우선순위', '담당자', '사용', ''].forEach((x) => hr.appendChild(el('th', null, x)));
    t.appendChild(hr);
    const tbody = el('tbody');
    t.appendChild(tbody);
    function addRow(r) {
      const tr = el('tr');
      const cells = {
        bizCode: input('text', r.bizCode || '', { maxLength: 10 }),
        bizName: input('text', r.bizName || '', { maxLength: 200 }),
        matchType: select(MATCH, r.matchType || 'URL_PREFIX'),
        matchValue: input('text', r.matchValue || '', { maxLength: 500 }),
        priority: input('number', r.priority != null ? r.priority : (tbody.children.length + 1) * 10),
        ownerId: input('text', r.ownerId || '', { maxLength: 100 }),
        use: input('checkbox'),
      };
      cells.use.checked = r.useYn !== 'N';
      cells.bizCode.addEventListener('input', () => (cells.bizCode.value = cells.bizCode.value.toUpperCase()));
      for (const i of Object.values(cells)) {
        const td = el('td');
        td.appendChild(i);
        tr.appendChild(td);
      }
      const td = el('td');
      td.appendChild(button('×', 'btn-sm btn-sec', () => tr.remove()));
      tr.appendChild(td);
      tr._cells = cells;
      tbody.appendChild(tr);
    }
    rules.forEach(addRow);
    body.appendChild(t);
    const preview = el('div');
    const bar = el('div', 'toolbar');
    bar.appendChild(button('+ 규칙', 'btn-sm btn-sec', () => addRow({})));
    bar.appendChild(button('미리보기 (저장된 규칙)', 'btn-sm btn-sec', async () => {
      preview.textContent = '';
      try {
        const p = await Api.get('/api/v1/projects/' + enc(project) + '/biz-codes/preview');
        const pt = el('table', 'uf-table');
        const h = el('tr');
        ['흐름', '제목', 'URL', '업무 코드', '결정 근거', '기존 시나리오'].forEach((x) => h.appendChild(el('th', null, x)));
        pt.appendChild(h);
        for (const r of p) {
          const tr = el('tr');
          [r.uflowId, r.flowTitle, r.urlPath, r.bizCode, r.source, r.scenarioId].forEach((x) => tr.appendChild(el('td', x == null ? 'muted' : null, x == null ? '-' : String(x))));
          pt.appendChild(tr);
        }
        preview.appendChild(pt);
      } catch (e) {
        Tg.showError(e, '미리보기 실패');
      }
    }, 'sc-biz-preview'));
    body.append(bar, preview);
    const rows = () => [...tbody.children].map((tr) => {
      const c = tr._cells;
      return {
        bizCode: c.bizCode.value.trim(), bizName: c.bizName.value.trim() || null, matchType: c.matchType.value, matchValue: c.matchValue.value.trim(),
        priority: Number(c.priority.value) || null, ownerId: c.ownerId.value.trim() || null, use: c.use.checked,
      };
    });
    const ok = await Tg.dialog('업무 코드 관리 — ' + project, body, [['닫기', false], ['저장', true, 'sc-biz-save']], async () => {
      if (!Tg.needUser()) return false;
      try {
        await Api.put('/api/v1/projects/' + enc(project) + '/biz-codes', rows());
        return true;
      } catch (e) {
        alert('저장 실패: ' + e.message);
        return false;
      }
    }, true);
    if (ok) Tg.info('저장 완료', '업무 코드 규칙을 저장했습니다. 다음 생성부터 적용됩니다.');
  }

  async function metaDialog() {
    const project = $('f-project').value;
    if (!project || !Tg.needUser()) return;
    const body = el('div', 'tg-form');
    body.appendChild(el('p', 'muted', '대상 DB 컬럼 메타 CSV (필수 TABLE_NAME, COLUMN_NAME / 선택 OWNER, COLUMN_ID, DATA_TYPE, DATA_LENGTH, NULLABLE, PK_POSITION, COMMENTS · 10MB 이하). PK를 알면 검증 SQL의 신뢰도가 높아집니다.'));
    const file = input('file', null, { accept: '.csv,text/csv' });
    body.appendChild(file);
    const ok = await Tg.dialog('컬럼 메타 업로드 — ' + project, body, [['취소', false], ['업로드', true]], () => file.files.length > 0);
    if (!ok) return;
    const fd = new FormData();
    fd.append('file', file.files[0]);
    try {
      const r = await Api.upload('/api/v1/projects/' + enc(project) + '/db-column-meta', fd);
      Tg.info('업로드 완료', Object.entries(r).map(([k, v]) => k + ': ' + (typeof v === 'object' ? JSON.stringify(v) : v)).join(' · '));
    } catch (e) {
      Tg.showError(e, '업로드 실패');
    }
  }

  // ================================================================== routing

  function route() {
    const h = hash();
    const id = h.get('scenario');
    $('sc-list').classList.toggle('hidden', !!id);
    $('sc-detail').classList.toggle('hidden', !id);
    if (id) {
      if (!d || d.scenario.scenarioId !== id) selectedTc = h.get('tc') || null;
      loadDetail(id, selectedTc);
    } else {
      d = null;
      if (listTable) listTable.setData();
    }
  }

  async function init() {
    const h = hash();
    $('f-user').textContent = Api.user() ? '사용자: ' + Api.user() : '';
    $('f-q').value = h.get('q') || '';
    $('f-biz').value = h.get('biz') || '';
    $('f-status').value = h.get('status') || '';
    $('f-stale').checked = h.get('stale') === '1';
    $('f-other').checked = h.get('other') === '1';
    await Tg.fillProjects($('f-project'), async () => {
      await Tg.fillModules($('f-module'), $('f-project').value, '');
      await Tg.fillRuns($('f-run'), $('f-project').value, reloadList);
      reloadList();
    });
    await Tg.fillModules($('f-module'), $('f-project').value, h.get('module') || '');
    await Tg.fillRuns($('f-run'), $('f-project').value, reloadList, h.get('run'));
    $('f-other').disabled = !$('f-run').value;
    buildList();
    ['f-status', 'f-stale', 'f-module', 'f-other'].forEach((id) => $(id).addEventListener('change', reloadList));
    ['f-q', 'f-biz'].forEach((id) => $(id).addEventListener('input', reloadList));
    $('sc-gen').addEventListener('click', generate);
    $('sc-runs').addEventListener('click', runsDialog);
    $('sc-bulk-validate').addEventListener('click', bulkValidate);
    $('sc-bulk-confirm').addEventListener('click', bulkConfirm);
    $('sc-biz').addEventListener('click', bizDialog);
    $('sc-meta').addEventListener('click', metaDialog);
    $('sc-req').addEventListener('click', requirementsDialog);
    $('hh-reqPick').addEventListener('click', pickRequirements);
    document.querySelectorAll('.tg-expand').forEach((b) => b.addEventListener('click', (e) => {
      e.preventDefault(); // the button sits in a label: do not focus the small textarea
      expandField(b.dataset.expand);
    }));
    $('hh-reqId').addEventListener('change', showReqNames);
    $('sc-xlsx').addEventListener('click', () => {
      const run = Number($('f-run').value) || null;
      downloadXlsx('/api/v1/projects/' + enc($('f-project').value) + '/spec-export.xlsx' + (run ? '?analysisRunId=' + run : ''));
    });
    $('t-review-req').addEventListener('click', requestReview);
    $('t-review').addEventListener('click', reviewSpec);
    $('t-xlsx').addEventListener('click', () => downloadXlsx('/api/v1/projects/' + enc(d.scenario.projectCode) + '/spec-export.xlsx?scenarioId='
      + enc(d.scenario.scenarioId)));
    $('d-back').addEventListener('click', (e) => {
      e.preventDefault();
      location.hash = 'project=' + enc($('f-project').value);
    });
    $('h-save').addEventListener('click', saveHeader);
    $('x-save').addEventListener('click', saveExecScenario);
    $('t-edit').addEventListener('click', startEdit);
    $('t-validate').addEventListener('click', validate);
    $('t-confirm').addEventListener('click', confirmSpec);
    $('t-regen').addEventListener('click', regenerate);
    $('t-add').addEventListener('click', addCase);
    $('t-versions').addEventListener('click', versions);
    $('t-log').addEventListener('click', editLog);
    $('t-delete').addEventListener('click', deleteScenario);
    $('c-retired').addEventListener('change', () => renderCases(selectedTc));
    $('d-flow').addEventListener('toggle', () => $('d-flow').open && renderCallFlow());
    window.addEventListener('hashchange', route);
    route();
  }

  init();
})();
