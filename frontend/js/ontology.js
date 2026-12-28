/**
 * Ontology view (docs/ontology 01 CQ-01–08): what a change of a method, SQL or column would affect, what to test again, affected flows
 * without a test, what the analysis could not tell, looking around the entities, and the snapshots loaded.
 */
(() => {
  const { $, el, button, field, select, badge } = Tg;
  const { enc, base, table, named, link, box, loading, failed, stats, GAP, CONF, cls } = Ont;
  const TABS = [['impact', '변경 영향'], ['retest', '재실행 대상'], ['untested', '테스트 없는 흐름'], ['gaps', '분석 공백'], ['browse', '개체 탐색'], ['snapshots', '적재 이력']];
  const LEVEL = { A: ['A', 'b-fail'], B: ['B', 'b-block'], C: ['C', 'b-draft'], D: ['D', 'b-none'] };
  let state = {};
  let turn = 0;

  const system = () => $('on-system').value;
  const snapshot = () => $('on-snapshot').value;
  const latest = () => $('on-snapshot').selectedIndex <= 0;
  const query = (path, params) => {
    const p = new URLSearchParams(params || {});
    if (snapshot()) p.set('snapshotId', snapshot());
    return Api.get(base(system()) + path + '?' + p.toString());
  };

  function setHash() {
    const h = new URLSearchParams({ project: system() });
    Object.entries(state).forEach(([k, v]) => v && h.set(k, v));
    history.replaceState(null, '', '#' + h.toString());
  }

  function go(next) {
    state = next;
    setHash();
    render();
  }

  function render() {
    const main = $('on-main');
    main.textContent = '';
    Ont.tabs(main, TABS, state.tab, (id) => go({ tab: id }));
    const host = el('div');
    main.appendChild(host);
    if (!snapshot() && state.tab !== 'snapshots') {
      box(null, host).appendChild(el('p', 'ex-empty', '이 시스템에는 적재된 온톨로지가 없습니다. [적재 이력] 탭에서 분석 결과를 적재하세요.'));
      return;
    }
    ({ impact, retest, untested, gaps, browse, snapshots })[state.tab](host);
  }

  /** Runs a query into host; an answer that comes after the page went on is dropped. */
  async function load(host, promise, draw) {
    const my = ++turn;
    loading(host);
    try {
      const r = await promise;
      if (my !== turn) return;
      host.textContent = '';
      draw(r);
    } catch (e) {
      if (my === turn) failed(host, e);
    }
  }

  const empty = (host, text) => host.appendChild(el('p', 'ex-empty', text));
  const conf = (x) => badge(CONF, x.confidence);

  // ================================================================== CQ-01, 02

  function impact(host) {
    const pick = box('무엇이 바뀐다고 가정할까요?', host);
    pick.appendChild(el('p', 'ex-hint', '실제로 바꾸지 않고, 바뀌면 어디에 영향이 가는지 봅니다. 검색은 최신 스냅샷에서 합니다.'));
    pick.appendChild(Ont.picker(system(), ['Method', 'SqlStatement', 'DbColumn'], (x, c) => go({ tab: 'impact', type: c, key: x.key }), { value: state.type, testid: 'on-target' }));
    const out = el('div');
    host.appendChild(out);
    if (!state.key) return;
    let call;
    if (state.type === 'DbColumn') {
      const dot = state.key.lastIndexOf('.');
      call = query('/column-impact', { table: state.key.slice(0, dot), column: state.key.slice(dot + 1) });
    } else {
      call = query('/impact', { type: state.type === 'SqlStatement' ? 'SQL' : 'METHOD', key: state.key });
    }
    load(out, call, (r) => drawImpact(out, r));
  }

  const ANSWER = {
    '영향 있음': ['yes', '확실한 경로로 이어지는 API가 있습니다.'],
    '판단 불가': ['unknown', '후보 경로만 있거나 분석하지 못한 부분이 있어 영향이 없다고 말할 수 없습니다.'],
    '영향 없음 확인': ['no', '이어지는 API가 없고, 이 대상과 관련된 분석 공백도 없습니다.'],
  };

  function drawImpact(host, r) {
    const b = box((cls(state.type)) + ' ' + (r.target.name || r.target.key), host);
    b.dataset.testid = 'on-impact';
    b.appendChild(el('p', 'ex-hint', r.target.key + ' · 스냅샷 #' + r.snapshotId));
    const [c, text] = ANSWER[r.answer] || ['unknown', ''];
    const a = el('div', 'on-answer ' + c);
    a.dataset.testid = 'on-answer';
    a.append(el('b', null, r.answer), el('span', null, text));
    b.appendChild(a);
    if (r.answer === '영향 있음' && r.incomplete) b.appendChild(el('p', 'on-note', '분석하지 못한 부분이 있어 아래 목록보다 영향이 더 있을 수 있습니다.'));
    if (r.onlyCommonGaps) b.appendChild(el('p', 'ex-hint', '분석 공백은 모든 컬럼에 똑같이 해당하는 것뿐이고, 이 컬럼만의 공백은 없습니다.'));
    if (r.reviewRequired && r.reviewRequired.length) b.appendChild(el('p', 'on-note', '확정한 뒤 근거가 바뀌어 다시 확인할 관계 ' + r.reviewRequired.length + '건이 경로에 있습니다. [관계 확정] 화면에서 확인하세요.'));
    b.appendChild(stats([['API', r.apis.length], ['화면', r.screens.length], ['메뉴', r.menus.length], ['시나리오·TC', r.tests.length], ['분석 공백', r.gaps.length]]));
    const mark = (x) => {
      const d = el('span');
      d.append(conf(x));
      if (x.candidate) d.append(' ', badge(Ont.STATUS, 'CANDIDATE'));
      if (x.reviewRequired) d.append(' ', badge(Ont.STATUS, 'REVIEW_REQUIRED'));
      return d;
    };
    group(b, 'SQL', r.sqls, ['SQL', '사용', '위치'], (x) => [named(x.name, x.key), x.uses.join(', '), Ont.place(x.file, x.line)]);
    group(b, 'API', r.apis, ['등급', 'API', '흐름', '신뢰도', '경로'], (x) => [badge(LEVEL, x.level), named(x.name, Ont.place(x.file, x.line)), (x.flow || '-') + (x.flowTruncated ? ' (단계 제한에서 잘림)' : ''), mark(x),
      named(x.path || '-', x.reason)], true);
    group(b, '화면', r.screens, ['등급', '화면', '호출하는 API', '신뢰도'], (x) => [badge(LEVEL, x.level), named(x.name, x.key), x.api, mark(x)]);
    group(b, '메뉴', r.menus, ['등급', '메뉴', '화면'], (x) => [badge(LEVEL, x.level), named(x.name, x.path), x.screen]);
    group(b, '시나리오·TC', r.tests, ['등급', '종류', '이름'], (x) => [badge(LEVEL, x.level), x.type === 'TC' ? 'TC' : '시나리오', named(x.name, x.key)]);
    group(b, '분석 공백', r.gaps, ['종류', '대상', '이유'], (x) => [GAP[x.type] || x.type, x.on || '-', x.reason + (x.line ? ' (' + x.line + '행)' : '')]);
  }

  function group(host, title, rows, headers, cells, open) {
    if (!rows || !rows.length) return;
    const d = el('details', 'on-group');
    d.open = !!open || rows.length <= 10;
    d.appendChild(el('summary', null, title + ' ' + rows.length + '건'));
    d.appendChild(table(headers, rows.map(cells)));
    host.appendChild(d);
  }

  // ================================================================== CQ-05, 07, 08

  function noChange(host, r, text) {
    empty(host, '스냅샷 #' + r.snapshotId + ' (RUN ' + r.beRunId + (r.feRunId ? '·' + r.feRunId : '') + ')' + text + ' 다른 스냅샷을 고르면 그때의 변경을 볼 수 있습니다.');
  }

  function retest(host) {
    const b = box('영향받은 흐름의 TC를 실행할 순서', host);
    const out = el('div');
    b.appendChild(out);
    load(out, query('/retest'), (r) => {
      if (!r.testCases.length) {
        noChange(out, r, '에는 다시 실행할 TC가 없습니다.');
        return;
      }
      out.appendChild(el('p', 'ex-hint', '순서 기준: ' + r.orderBy + ' (' + r.ruleId + ' ' + (r.ruleVersion || '') + ')'));
      out.appendChild(table(['순서', '등급', 'TC', '흐름', '위험도', '최근 결과', '미종료 결함', '신뢰도', '이유'], r.testCases.map((x) => [x.order, badge(LEVEL, x.level), named(x.name, x.scenario + ' · ' + x.key), x.flow, x.risk || '-',
        x.lastResult || '-', x.openDefects, conf(x), link('보기', () => why(x.flow, x.flowKey))]), { testid: 'on-retest' }));
    });
  }

  function untested(host) {
    const b = box('영향받았지만 TC가 없는 흐름', host);
    const out = el('div');
    b.appendChild(out);
    load(out, query('/untested-flows'), (r) => {
      if (!r.affectedFlows) {
        noChange(out, r, '에는 영향받은 흐름이 없습니다.');
        return;
      }
      out.appendChild(stats([['영향받은 흐름', r.affectedFlows], ['TC 없음', r.untested.length], ['TC 있음', r.affectedFlows - r.untested.length]]));
      if (!r.untested.length) {
        empty(out, '영향받은 흐름에 모두 TC가 있습니다.');
        return;
      }
      out.appendChild(table(['등급', '흐름', '호출하는 화면', '신뢰도', '이유'], r.untested.map((x) => [badge(LEVEL, x.level), named(x.flow, x.key), x.screens.join(', ') || '-', conf(x), link('보기', () => why(x.flow, x.key))]),
        { testid: 'on-untested' }));
    });
  }

  async function why(name, key) {
    const body = el('div', 'on-panel');
    loading(body);
    query('/why', { type: 'ENTRY', key }).then((r) => {
      body.textContent = '';
      if (!r.findings.length) empty(body, r.answer);
      r.findings.forEach((f) => {
        const h = el('div', 'ex-head');
        h.append(badge(LEVEL, f.level), badge(CONF, f.confidence), el('span', null, f.reason || ''));
        body.append(h, el('p', 'ex-hint', '경로: ' + (f.path || '-')));
        if (!f.causesComplete) body.appendChild(el('p', 'on-note', '원인 ' + f.causeCount + '건 중 대표 원인만 저장된 스냅샷입니다.'));
        body.appendChild(table(['원인이 된 변경', '유형', '위치'], f.causes.map((c) => [named((c.main ? '[대표] ' : '') + (c.name || c.key), c.detail), c.objType + ' ' + c.changeType, Ont.place(c.file, c.line)]), { testid: 'on-why' }));
      });
    }).catch((e) => failed(body, e));
    await Tg.dialog('영향받은 이유: ' + name, body, [['닫기', false]], null, true);
  }

  // ================================================================== CQ-06

  function gaps(host) {
    const b = box('분석이 판단하지 못한 부분', host);
    const out = el('div');
    b.appendChild(out);
    load(out, query('/gaps'), (r) => {
      out.appendChild(table(['종류', '전체', '이번 변경의 영향 범위 안'], r.byType.map((x) => [GAP[x.type] || x.type, x.total, x.onImpact]), { testid: 'on-gaps' }));
      out.appendChild(el('h4', null, '이번 변경의 영향 범위 안에 있는 공백'));
      if (!r.gaps.length) {
        empty(out, '없습니다.');
        return;
      }
      out.appendChild(table(['종류', '이름', '대상', '이유', '위치'], r.gaps.map((x) => [GAP[x.type] || x.type, x.name, x.on || '-', x.reason || '-', Ont.place(x.file, x.line)])));
    });
  }

  // ================================================================== entities

  function browse(host) {
    const pick = box('개체 찾기', host);
    pick.appendChild(Ont.picker(system(), ['Method', 'SqlStatement', 'DbTable', 'DbColumn', 'EntryPoint', 'TransactionFlow', 'Screen', 'Menu', 'JavaType', 'TestScenario', 'TestCase', 'Defect'],
      (x, c) => go({ tab: 'browse', type: c, entity: x.entityId }), { value: state.type, testid: 'on-entity' }));
    if (!latest()) pick.appendChild(el('p', 'on-note', '개체 탐색은 고른 스냅샷과 관계없이 최신 스냅샷을 보여줍니다.'));
    if (!state.entity) return;
    const out = el('div');
    host.appendChild(out);
    load(out, Api.get(base(system()) + '/entities/' + enc(state.entity)), (r) => drawEntity(out, r));
  }

  const PROP = {
    filePath: '파일', line: '줄', stereotype: '계층', entry: '진입점', argCount: '인자 수', stmtType: 'SQL 종류', dataType: '자료형', length: '길이', comment: '설명', pkPosition: 'PK 순서', nullable: 'NULL 허용',
    owner: '소유자', inDictionary: 'DB 딕셔너리', url: 'URL', httpMethod: 'HTTP 메서드', route: '경로', path: '메뉴 경로', entryUrl: '연결 URL', stepCount: '단계 수', maxDepth: '최대 깊이', truncated: '단계 제한에서 잘림',
    status: '상태', priority: '우선순위', riskLevel: '위험도', dynamic: '동적 SQL', dollar: '${} 사용', used: '사용', severity: '심각도',
  };

  function drawEntity(host, r) {
    const b = box(null, host);
    b.dataset.testid = 'on-entity-detail';
    const h = el('div', 'ex-head');
    h.append(el('h2', null, r.name || r.key), el('span', 'badge b-none', cls(r.type)));
    if (r.closedAt) h.appendChild(el('span', 'badge b-stale', '스냅샷 #' + r.closedAt + '에서 사라짐'));
    if (['Method', 'SqlStatement', 'DbColumn'].includes(r.type) && !r.closedAt) h.appendChild(button('바뀌면 어디에 영향?', 'btn-sec', () => go({ tab: 'impact', type: r.type, key: r.key }), 'on-to-impact'));
    b.append(h, el('p', 'ex-hint', r.entityKey));
    const m = el('div', 'ex-meta');
    Object.entries(PROP).forEach(([k, label]) => {
      if (r.props[k] == null || r.props[k] === '') return;
      const v = r.props[k];
      const d = el('div');
      d.append(el('span', null, label), v === true ? '예' : v === false ? '아니오' : String(v));
      m.appendChild(d);
    });
    b.appendChild(m);
    if (!r.relations.length) empty(b, '이어진 관계가 없습니다.');
    r.relations.forEach((g) => {
      const d = el('details', 'on-group');
      d.open = g.count <= 20;
      d.appendChild(el('summary', null, Ont.relFrom(g.relation, g.direction) + ' ' + g.count + '건' + (g.count > g.items.length ? ' (앞의 ' + g.items.length + '건만 표시)' : '')));
      d.appendChild(table(['이름', '구분', '상태', '신뢰도', '근거'], g.items.map((x) => {
        const n = el('div', 'on-named');
        n.appendChild(link(x.name || x.key, () => go({ tab: 'browse', type: x.type, entity: x.entityId })));
        if (x.key && x.key !== x.name) n.appendChild(el('small', null, x.key));
        return [n, x.qualifier === '-' ? '' : x.qualifier, badge(Ont.STATUS, x.status), conf(x), link('근거·결정', () => Ont.openRelation(system(), x.relationId))];
      })));
      b.appendChild(d);
    });
  }

  // ================================================================== snapshots

  let list = [];

  function snapshots(host) {
    const b = box('적재 이력', host);
    const acts = el('div', 'ex-actions');
    acts.appendChild(button('분석 결과 적재', null, loadRuns, 'on-load'));
    b.appendChild(acts);
    if (!list.length) {
      empty(b, '적재한 스냅샷이 없습니다.');
      return;
    }
    const out = el('div');
    const rows = [...list].reverse();
    b.appendChild(table(['스냅샷', '분석 RUN', '상태', '검사', '적재자', '일시'], rows.map((s) => {
      const checks = (s.result && s.result.checks) || [];
      const n = (k) => checks.filter((c) => c.result === k).length;
      return ['#' + s.snapshotId, 'RUN ' + s.beRunId + (s.feRunId ? ' · ' + s.feRunId : ''), badge({ LOADED: ['적재됨', 'b-pass'], FAILED: ['실패', 'b-fail'] }, s.status),
        '통과 ' + n('통과') + ' · 경고 ' + n('경고') + ' · 실패 ' + n('실패'), s.loadedBy || '-', s.loadedAt];
    }), { testid: 'on-snapshots', onClick: (i) => detail(out, rows[i]) }));
    b.appendChild(out);
  }

  function detail(host, s) {
    host.textContent = '';
    const r = s.result || {};
    host.appendChild(el('h4', null, '스냅샷 #' + s.snapshotId + ' 검사 결과'));
    if (r.failure) host.appendChild(el('p', 'tg-err', r.failure));
    const RESULT = { 통과: ['통과', 'b-pass'], 경고: ['경고', 'b-draft'], 실패: ['실패', 'b-fail'] };
    host.appendChild(table(['검사', '내용', '건수', '결과'], (r.checks || []).map((c) => [c.id, named(c.name, c.detail), c.count, badge(RESULT, c.result)]), { testid: 'on-checks' }));
    if (r.entities) {
      host.appendChild(el('h4', null, '개체'));
      host.appendChild(stats(Object.entries(r.entities).filter(([, n]) => n > 0).map(([k, n]) => [cls(k), n.toLocaleString()])));
    }
  }

  /** Loads a screen RUN with the backend RUN it was matched against, or a backend RUN alone. */
  async function loadRuns() {
    if (!Tg.needUser()) return;
    let runs;
    try {
      runs = ((await Api.get('/api/v1/runs?status=COMPLETED&size=100')).content || []).filter((r) => r.projectCode === system());
    } catch (e) {
      Tg.showError(e);
      return;
    }
    const at = (r) => String(r.createdAt || '').replace('T', ' ').slice(0, 16);
    const opts = runs.filter((r) => r.sourceKind === 'FRONTEND' && r.linkedRunId).map((r) => [r.linkedRunId + '|' + r.runId, '백엔드 RUN ' + r.linkedRunId + ' + 화면 RUN ' + r.runId + ' · ' + at(r)])
      .concat(runs.filter((r) => r.sourceKind === 'BACKEND').map((r) => [r.runId + '|', '백엔드 RUN ' + r.runId + '만 · ' + at(r)]));
    if (!opts.length) {
      Tg.info('적재할 분석 결과 없음', '완료된 분석 RUN이 없습니다. 작업 지시 화면에서 먼저 분석하세요.');
      return;
    }
    const s = select(opts);
    s.dataset.testid = 'on-load-run';
    const body = el('div', 'tg-form');
    body.append(field('분석 RUN', s), el('p', 'ex-hint', '분석 결과를 검사한 뒤 새 스냅샷으로 저장합니다. 검사에 실패하면 저장하지 않습니다. 이미 적재된 RUN보다 오래된 RUN은 적재할 수 없습니다.'));
    if (!(await Tg.dialog('분석 결과 적재', body, [['적재', true, 'on-load-ok'], ['취소', false]]))) return;
    const [be, fe] = s.value.split('|');
    const b = document.querySelector('[data-testid="on-load"]');
    b.disabled = true;
    b.textContent = '적재 중…';
    try {
      const r = await Api.post(base(system()) + '/snapshots?beRunId=' + be + (fe ? '&feRunId=' + fe : ''));
      await Tg.info(r.status === 'LOADED' ? '적재했습니다' : '적재하지 못했습니다', r.failure || '스냅샷 #' + r.snapshotId + ' · ' + (r.elapsedMs / 1000).toFixed(1) + '초');
    } catch (e) {
      await Tg.showError(e, '적재하지 못했습니다');
    }
    await fillSnapshots();
    render();
  }

  // ================================================================== init

  async function fillSnapshots(want) {
    const sel = $('on-snapshot');
    sel.textContent = '';
    try {
      list = await Api.get(base(system()) + '/snapshots');
    } catch (e) {
      list = [];
      Tg.showError(e);
    }
    const loaded = list.filter((s) => s.status === 'LOADED').reverse();
    loaded.forEach((s, i) => sel.appendChild(Object.assign(el('option', null, '#' + s.snapshotId + ' · RUN ' + s.beRunId + (s.feRunId ? '·' + s.feRunId : '') + (i ? '' : ' · 최신')), { value: s.snapshotId })));
    if (!loaded.length) sel.appendChild(Object.assign(el('option', null, '없음'), { value: '' }));
    if (want && loaded.some((s) => String(s.snapshotId) === want)) sel.value = want;
  }

  async function init() {
    const h = new URLSearchParams(location.hash.slice(1));
    $('on-user').textContent = Api.user() ? '사용자: ' + Api.user() : '사용자 ID 미설정 (변경 시 입력)';
    $('on-snapshot').addEventListener('change', render);
    await Tg.fillProjects($('on-system'), async () => {
      await fillSnapshots();
      go({ tab: state.tab });
    });
    await fillSnapshots();
    state = { tab: TABS.some(([t]) => t === h.get('tab')) ? h.get('tab') : 'impact', type: h.get('type'), key: h.get('key'), entity: h.get('entity') };
    render();
  }

  init();
})();
