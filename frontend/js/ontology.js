/**
 * Ontology view (docs/ontology 01 CQ-01–12, 16, 17): what a change of a method, SQL, column, table or API would affect, broken screen calls,
 * the risk of the flows and what the changes mean, what to test again, flows and rules without a test, techniques the tests lack, the data of
 * a test case, requirements and defects, what the analysis could not tell, looking around the entities, and the snapshots loaded.
 * Questions in words are in ontology-ask.js.
 */
(() => {
  const { $, el, button, field, input, select, badge } = Tg;
  const { enc, LEVEL, base, table, named, link, box, loading, failed, stats, GAP, CONF, MEANING, RISK, cls } = Ont;
  const TABS = [['ask', '질문하기'], ['impact', '변경 영향'], ['calls', '화면 호출'], ['risk', '리스크'], ['changes', '변경 의미'], ['retest', '재실행 대상'], ['untested', 'TC 없는 흐름'], ['rules', 'TC 없는 규칙'], ['techniques', '빠진 기법'], ['data', 'TC 데이터'], ['quality', '요구사항·결함'], ['gaps', '분석 공백'],
    ['browse', '개체 탐색'], ['snapshots', '적재 이력']];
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
    const q = OntAsk.questionOf(state);
    if (q) {
      const p = el('p', 'on-explain');
      p.appendChild(button('AI로 설명', 'btn-sec', () => OntAsk.start(state, go), 'on-explain'));
      main.insertBefore(p, host);
    }
    ({ ask: (h) => OntAsk.render(h, { system: system(), snapshot: snapshot(), state, go }), impact, calls, risk, changes, retest, untested, rules, techniques, data, quality, gaps, browse, snapshots })[state.tab](host);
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
    pick.appendChild(Ont.picker(system(), ['Method', 'SqlStatement', 'DbColumn', 'DbTable', 'EntryPoint'], (x, c) => go({ tab: 'impact', type: c, key: x.key }), { value: state.type, testid: 'on-target' }));
    const out = el('div');
    host.appendChild(out);
    if (!state.key) return;
    if (state.type === 'DbTable') {
      load(out, query('/table-readers', state.sql ? { table: state.key, sql: state.sql } : { table: state.key }), (r) => drawReaders(out, r));
      return;
    }
    if (state.type === 'EntryPoint') {
      load(out, query('/api-callers', { entry: state.key }), (r) => drawCallers(out, r));
      return;
    }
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
    apiGroups(b, r.apis, (x) => [badge(LEVEL, x.level), named(x.name, Ont.place(x.file, x.line)), (x.flow || '-') + (x.flowTruncated ? ' (단계 제한에서 잘림)' : ''), mark(x), route(x)]);
    group(b, '화면', r.screens, ['등급', '화면', '호출하는 API', '신뢰도'], (x) => [badge(LEVEL, x.level), named(x.name, x.key), x.api, mark(x)]);
    group(b, '메뉴', r.menus, ['등급', '메뉴', '화면'], (x) => [badge(LEVEL, x.level), named(x.name, x.path), x.screen]);
    group(b, '시나리오·TC', r.tests, ['등급', '종류', '이름'], (x) => [badge(LEVEL, x.level), x.type === 'TC' ? 'TC' : '시나리오', named(x.name, x.key)]);
    group(b, '분석 공백', r.gaps, ['종류', '대상', '이유'], (x) => [GAP[x.type] || x.type, x.on || '-', x.reason + (x.line ? ' (' + x.line + '행)' : '')]);
  }

  /** The chain from the change to the API, one call a line; the reason alone when the snapshot does not show every step. */
  function route(x) {
    const d = named(null, x.reason);
    d.firstChild.textContent = '';
    (x.path || '-').split(/ (?=[←⇐] )/).forEach((step) => d.firstChild.appendChild(el('div', null, step)));
    if (!x.pathComplete) d.appendChild(el('small', null, '중간 경로를 모두 확인하지는 못함'));
    if (x.pathCandidate) d.appendChild(el('small', null, '후보 호출이 포함된 경로'));
    return d;
  }

  /** APIs by the method through which the change leaves its class: largest group first. */
  function apiGroups(host, apis, cells) {
    const headers = ['등급', 'API', '흐름', '신뢰도', '경로'];
    const by = new Map();
    apis.forEach((x) => {
      const k = (x.viaKey || '').split('(')[0] + (x.viaDirect ? '!' : ''); // overloads together
      if (!by.has(k)) by.set(k, []);
      by.get(k).push(x);
    });
    if (by.size < 2) {
      group(host, 'API', apis, headers, cells, true);
      return;
    }
    const oneClass = new Set(apis.filter((x) => x.viaKey).map((x) => x.viaKey.split('#')[0])).size < 2;
    const d = el('details', 'on-group');
    d.dataset.testid = 'on-api-groups';
    d.open = true;
    d.appendChild(el('summary', null, 'API ' + apis.length + '건 · 경유지 ' + by.size + '곳'));
    d.appendChild(el('p', 'ex-hint', '바뀐 클래스에서 밖으로 나가는 메서드별로 묶었습니다. 한 API에 경로가 여럿이면 가장 짧은 경로 하나로 셉니다.'));
    [...by.values()].sort((a, c) => c.length - a.length).forEach((l) => {
      const x = l[0];
      const own = oneClass ? (x.via || '').split('.').pop() : x.via;
      const g = el('details', 'on-group');
      const head = el('summary', null, (!x.via ? '경유지를 확인하지 못함' : x.viaDirect ? own + ' 바로 호출' : own + ' 경유') + ' ' + l.length + '건');
      if (x.viaKey) head.title = x.viaKey.split('(')[0];
      g.append(head, table(headers, l.map(cells)));
      d.appendChild(g);
    });
    host.appendChild(d);
  }

  function group(host, title, rows, headers, cells, open) {
    if (!rows || !rows.length) return;
    const d = el('details', 'on-group');
    d.open = !!open || rows.length <= 10;
    d.appendChild(el('summary', null, title + ' ' + rows.length + '건'));
    d.appendChild(table(headers, rows.map(cells)));
    host.appendChild(d);
  }

  // ================================================================== CQ-03, 04: a table or an API as the target

  function drawAnswer(b, r, texts) {
    const [c] = ANSWER[r.answer] || ['unknown'];
    const a = el('div', 'on-answer ' + c);
    a.dataset.testid = 'on-answer';
    a.append(el('b', null, r.answer), el('span', null, texts[r.answer] || ''));
    b.appendChild(a);
  }

  const short = (text) => el('span', 'on-short', text);
  const candidate = (x) => (x.candidate ? badge(Ont.STATUS, 'CANDIDATE') : '');

  function drawReaders(host, r) {
    const b = box('테이블 ' + r.target.name, host);
    b.dataset.testid = 'on-readers';
    b.appendChild(el('p', 'ex-hint', r.target.key + (r.target.sql ? ' · ' + r.target.sql + ' 하나만 바뀔 때' : ' · 이 테이블에 쓰는 SQL이 바뀔 때') + ' · 스냅샷 #' + r.snapshotId));
    drawAnswer(b, r, { '영향 있음': '바뀐 값을 읽는 기능이 있습니다.', '판단 불가': '후보만 있거나 분석하지 못한 부분이 있어 영향이 없다고 말할 수 없습니다.',
      '영향 없음 확인': r.writers.length ? '바뀐 값을 읽는 기능이 없습니다.' : '이 테이블에 쓰는 SQL이 없습니다.' });
    if (r.incomplete) {
      b.appendChild(el('p', r.onlyCommonGaps ? 'ex-hint' : 'on-note', r.onlyCommonGaps ? '분석 공백은 모든 테이블에 똑같이 해당하는 것뿐이고, 이 테이블만의 공백은 없습니다.'
        : '분석하지 못한 부분이 있어 아래 목록보다 영향이 더 있을 수 있습니다.'));
    }
    b.appendChild(stats([['쓰는 SQL', r.writers.length], ['조회 기능', r.flows.filter((x) => x.query).length], ['읽으며 쓰는 기능', r.flows.filter((x) => !x.query).length], ['분석 공백', r.gaps.length]]));
    group(b, '이 테이블에 쓰는 SQL', r.writers, ['SQL', '종류', '쓰는 컬럼', '흐름', '위치', ''], (x) => [named(x.name, x.key), short(x.stmtType), x.columns.join(', ') || '-', x.flows, Ont.place(x.file, x.line),
      x.key === r.target.sql ? link('전체 보기', () => go({ tab: 'impact', type: 'DbTable', key: r.target.key })) : link('이 SQL만', () => go({ tab: 'impact', type: 'DbTable', key: r.target.key, sql: x.key }))]);
    group(b, '영향받는 기능', r.flows, ['기능', '종류', '화면', 'TC', '읽는 SQL과 이유', ''], (x) => {
      const why = el('div');
      x.sqls.forEach((q) => why.appendChild(named(q.name + ': ' + q.reason + (q.columns.length ? ' (' + q.columns.join(', ') + ')' : ''), Ont.place(q.file, q.line))));
      return [named(x.name, x.key), x.query ? '조회' : '조회+변경', x.screens.join(', ') || '-', x.testCases || '없음', why, candidate(x)];
    }, true);
    group(b, '이 테이블을 읽지만 바뀌는 컬럼은 읽지 않는 SQL', r.otherReaders, ['SQL', '읽는 컬럼'], (x) => [named(x.name, x.key), x.columns.join(', ') || '-']);
    group(b, '분석 공백', r.gaps, ['종류', '대상', '이유'], (x) => [GAP[x.type] || x.type, x.on || '-', x.reason]);
  }

  function drawCallers(host, r) {
    const b = box('API ' + r.target.name, host);
    b.dataset.testid = 'on-callers';
    b.appendChild(el('p', 'ex-hint', '이 API를 없애거나 주소·입력을 바꿀 때 · 스냅샷 #' + r.snapshotId));
    drawAnswer(b, r, { '영향 있음': '이 API를 호출하는 화면이 있습니다.', '판단 불가': '확인하지 못한 화면 호출이 있어 영향이 없다고 말할 수 없습니다.', '영향 없음 확인': '이 API를 호출하는 화면이 없습니다. 다른 시스템의 호출은 분석 대상이 아닙니다.' });
    if (r.answer === '영향 있음' && r.incomplete) b.appendChild(el('p', 'on-note', '확인하지 못한 화면 호출이 있어 아래 목록보다 더 있을 수 있습니다.'));
    group(b, '호출하는 화면', r.screens, ['화면', '메뉴', '버튼·이벤트', '신뢰도'], (x) => {
      const ui = el('div');
      x.buttons.forEach((u) => ui.appendChild(named(u.name, [u.type, u.file ? Ont.place(u.file, u.line) : ''].filter(Boolean).join(' · '))));
      const c = el('span');
      c.append(conf(x), ' ', candidate(x));
      return [named(x.name, x.file), x.menus.join(', ') || '-', x.buttons.length ? ui : '화면을 열 때 등', c];
    }, true);
    group(b, '분석 공백', r.gaps, ['종류', '화면', '이유'], (x) => [GAP[x.type] || x.type, x.on || '-', x.reason + (x.file ? ' (' + Ont.place(x.file, x.line) + ')' : '')]);
  }

  // ================================================================== CQ-04: calls the changes broke

  function calls(host) {
    const b = box('이번 변경으로 끊길 수 있는 화면 호출', host);
    const out = el('div');
    b.appendChild(out);
    load(out, query('/broken-calls'), (r) => {
      drawAnswer(out, { answer: { '있음': '영향 있음', '없음 확인': '영향 없음 확인' }[r.answer] || r.answer }, {
        '영향 있음': '바뀌거나 없어진 API를 부르는 화면이 있습니다.', '영향 없음 확인': '끊긴 화면 호출이 없습니다.',
        '판단 불가': r.compared ? '맞는 API를 찾지 못한 화면 호출이 있습니다. 소스를 확인해야 합니다.' : '비교할 이전 화면 분석이 없어 판단할 수 없습니다.' });
      if (!r.calls.length) return;
      const REVIEW = { CHECKED: ['확인함', 'b-confirmed'], NA_WAIT: ['해당 없음 승인 대기', 'b-wait'], NA: ['해당 없음', 'b-none'] };
      out.appendChild(stats([['호출', r.calls.length], ['확실히 끊김', r.calls.filter((x) => x.severity === 'HIGH').length], ['확인 필요', r.calls.filter((x) => x.severity !== 'HIGH').length]]));
      out.appendChild(table(['위험', '화면', '버튼·이벤트', '호출', '이유', '검토'], r.calls.map((x) => [x.severity === 'HIGH' ? el('span', 'badge b-fail', '끊김') : el('span', 'badge b-draft', '확인 필요'), named(x.screen, x.menu),
        x.button || '-', named(x.call, Ont.place(x.file, x.line)), x.message, x.review ? badge(REVIEW, x.review) : short('미검토')]), { testid: 'on-calls' }));
    });
  }

  // ================================================================== CQ-09: rules without a test case

  const KIND = { ALLOWED: '허용값', REJECTED: '거부값', THRESHOLD: '한계값', CODE: '구분값', CONDITIONAL: '조건', DYN_SQL: 'SQL 조건' };

  function rules(host) {
    const b = box('TC가 확인하지 않는 업무 규칙', host);
    b.appendChild(el('p', 'ex-hint', '소스의 조건문과 SQL 조건에서 찾은 입력값 규칙입니다. 어느 TC의 입력도 그 조건을 만족하지 않으면 여기에 나옵니다.'));
    const scope = select([['ALL', '전체 흐름'], ['TESTED', 'TC가 있는 흐름만'], ['AFFECTED', '이번 변경에 영향받은 흐름만']], state.scope || 'ALL');
    scope.dataset.testid = 'on-rule-scope';
    const options = el('input');
    options.type = 'checkbox';
    options.checked = state.options === 'true';
    options.dataset.testid = 'on-rule-options';
    const again = () => go({ tab: 'rules', scope: scope.value, options: options.checked ? 'true' : '' });
    scope.addEventListener('change', again);
    options.addEventListener('change', again);
    const bar = el('div', 'ex-filters');
    bar.append(field('범위', scope), field('정렬·페이지 조건 포함', options));
    const out = el('div');
    b.append(bar, out);
    load(out, query('/untested-rules', { scope: scope.value, options: options.checked }), (r) => {
      if (!r.loaded) {
        empty(out, '스냅샷 #' + r.snapshotId + '에는 업무 규칙이 없어 판단할 수 없습니다. 업무 규칙은 이 기능이 생긴 뒤에 적재한 스냅샷부터 있습니다.');
        return;
      }
      const c = r.counts;
      const s = stats([['규칙', c.rules], ['TC 없음', c.untested], ['그중 TC가 있는 흐름', c.untestedInTestedFlows], ['코드값', c.codeValues], ['TC 없는 코드값', c.untestedCodeValues]]);
      s.dataset.testid = 'on-rule-stats';
      out.appendChild(s);
      if (!options.checked && c.listOptions) out.appendChild(el('p', 'ex-hint', '정렬 순서나 페이지 크기만 정하는 조건 ' + c.listOptions + '건은 뺐습니다.'));
      if (c.limitedFlows) out.appendChild(el('p', 'on-note', '흐름 ' + c.limitedFlows + '개는 너무 커서 규칙을 끝까지 찾지 못했습니다.'));
      if (!r.rules.length) {
        empty(out, c.rules ? '모든 규칙에 TC가 있습니다.' : '이 범위에는 규칙이 없습니다.');
        return;
      }
      if (c.untested > r.rules.length) out.appendChild(el('p', 'ex-hint', 'TC가 있는 흐름, 변경에 영향받은 흐름 순서로 앞의 ' + r.rules.length + '건만 보입니다. 범위를 좁히세요.'));
      out.appendChild(table(['흐름', '규칙', '종류', '소스', '흐름의 TC'], r.rules.map((x) => {
        const f = el('div');
        if (x.level) f.append(badge(LEVEL, x.level), ' ');
        f.append(x.flow);
        return [f, x.name, short(KIND[x.kind] || x.kind), named(x.text || '-', Ont.place(x.file, x.line)), x.flowHasTestCase ? '있음' : '없음'];
      }), { testid: 'on-rules' }));
      group(out, 'TC가 쓰지 않은 코드값', r.codes, ['입력값', 'TC 없는 값', 'TC 있는 값'], (x) => [named(x.group.split('|')[1], x.group.split('|')[0]), x.untested.join(', '), x.tested.join(', ') || '-']);
    });
  }

  // ================================================================== CQ-16: techniques the test cases lack

  const TECHNIQUE = { EP: '동등 분할', BVA: '경계값 분석', DT: '결정 테이블', ST: '상태 전이' };
  const LACK = { NO_TEST: ['TC 없음', 'b-stale'], MISSING: ['기법 없음', 'b-fail'], WEAK: ['경계값 부족', 'b-draft'], UNKNOWN: ['판단 불가', 'b-wait'] };

  function techniques(host) {
    const b = box('규칙에 필요한 설계 기법이 빠진 TC', host);
    b.appendChild(el('p', 'ex-hint', '업무 규칙의 종류로 필요한 기법을 정하고, 그 입력값을 다루는 TC에 기법이 적용됐는지 봅니다.'));
    const scope = select([['TESTED', 'TC가 있는 흐름만'], ['AFFECTED', '이번 변경에 영향받은 흐름만'], ['ALL', '전체 흐름']], state.scope || 'TESTED');
    scope.dataset.testid = 'on-tech-scope';
    const options = el('input');
    options.type = 'checkbox';
    options.checked = state.options === 'true';
    options.dataset.testid = 'on-tech-options';
    const again = () => go({ tab: 'techniques', scope: scope.value, options: options.checked ? 'true' : '' });
    scope.addEventListener('change', again);
    options.addEventListener('change', again);
    const bar = el('div', 'ex-filters');
    bar.append(field('범위', scope), field('정렬·페이지 조건 포함', options));
    const out = el('div');
    b.append(bar, out);
    load(out, query('/missing-techniques', { scope: scope.value, options: options.checked }), (r) => {
      if (!r.loaded) {
        empty(out, '스냅샷 #' + r.snapshotId + '에는 규칙별 기법이 없어 판단할 수 없습니다. 이 기능이 생긴 뒤에 적재한 스냅샷부터 있습니다.');
        return;
      }
      const n = (t, s) => (r.techniques[t] || {})[s] || 0;
      out.appendChild(table(['기법', '적용됨', '기법 없음', '경계값 부족', 'TC 없음', '판단 불가'], Object.keys(TECHNIQUE).map((t) => [TECHNIQUE[t], n(t, 'APPLIED'), n(t, 'MISSING'), n(t, 'WEAK'), n(t, 'NO_TEST'), n(t, 'UNKNOWN')]),
        { testid: 'on-tech-counts' }));
      if (!options.checked && r.listOptions) out.appendChild(el('p', 'ex-hint', '정렬 순서나 페이지 크기만 정하는 조건 ' + r.listOptions + '건은 뺐습니다.'));
      const st = r.strengthPolicy.strength;
      out.appendChild(el('p', 'ex-hint', '경계값은 흐름의 리스크가 H면 ' + st.H + '개, M이면 ' + st.M + '개, L이면 ' + st.L + '개 이상이어야 충분하다고 봅니다 (' + r.strengthPolicy.ruleId + ' ' + (r.strengthPolicy.version || '') + ').'));
      if (!r.rules.length) {
        empty(out, Object.values(r.techniques).some((x) => Object.keys(x).length) ? '이 범위의 규칙에는 필요한 기법이 모두 적용됐습니다.' : '이 범위에는 규칙이 없습니다.');
        return;
      }
      if (r.total > r.rules.length) out.appendChild(el('p', 'ex-hint', 'TC가 있는 흐름, 리스크가 높은 흐름 순서로 앞의 ' + r.rules.length + '건만 보입니다. 범위를 좁히세요.'));
      out.appendChild(table(['상태', '필요한 기법', '규칙', '흐름', '리스크', '이 입력값을 다루는 TC'], r.rules.map((x) => {
        const s = el('div');
        s.append(badge(LACK, x.status));
        if (x.strength != null && x.status === 'WEAK') s.append(' ', short(x.strength + ' / ' + x.needed + '개'));
        return [s, named(x.techniqueName, x.needRuleId), named(x.name, [x.text, Ont.place(x.file, x.line)].filter(Boolean).join(' · ')), x.flow, x.risk ? badge(RISK, x.risk) : '-', x.testCases.join(', ') || '없음'];
      }), { testid: 'on-techniques' }));
    });
  }

  // ================================================================== CQ-17: risk of the flows (ACT-12)

  const meaningText = (m) => MEANING[m] || m;
  const OFF = '확정 기능이 꺼져 있습니다. 서버 설정 ONTOLOGY_DECISIONS_ENABLED=true로 켠 뒤 다시 시작해야 합니다.';

  /** An earlier snapshot has no risks: they are found from its analysis results on request. */
  function assess(host, r) {
    host.appendChild(el('p', 'on-note', '스냅샷 #' + r.snapshotId + '은 리스크를 산정하지 않았습니다. 산정하면 이 스냅샷의 분석 결과로 업무 규칙, 변경 의미, 필요한 기법, 리스크를 만듭니다. 원래 분석 결과는 바뀌지 않습니다.'));
    const why = Ont.reason('산정하는 이유 (필수)');
    const acts = el('div', 'ex-actions');
    acts.appendChild(button('리스크 산정', null, () => Ont.send(acts, why, (reason, requestId) => Api.post(base(system()) + '/risk-assessment?snapshotId=' + r.snapshotId, { reason, requestId }), render), 'on-assess'));
    host.append(field('사유', why), acts);
  }

  function risk(host) {
    const b = box('흐름의 리스크', host);
    b.appendChild(el('p', 'ex-hint', '리스크는 장애가 났을 때의 영향도와 장애가 날 가능성(기능 복잡도, 결함)으로 정합니다. 기준값은 시스템 관리 › 리스크 기준표에서 관리하며, 재실행 순서에도 씁니다.'));
    const doc = el('div');
    b.appendChild(doc);
    sheetState(doc);
    const scope = select([['AFFECTED', '이번 변경에 영향받은 흐름만'], ['ALL', '전체 흐름']], state.scope || 'AFFECTED');
    scope.dataset.testid = 'on-risk-scope';
    const level = select([['', '전체'], ['H', 'H'], ['M', 'M'], ['L', 'L']], state.level || '');
    level.dataset.testid = 'on-risk-level';
    [scope, level].forEach((x) => x.addEventListener('change', () => go({ tab: 'risk', scope: scope.value, level: level.value })));
    const bar = el('div', 'ex-filters');
    bar.append(field('범위', scope), field('리스크', level));
    const out = el('div');
    b.append(bar, out);
    load(out, query('/risk-flows', { scope: scope.value, level: level.value }), (r) => {
      if (!r.assessed) {
        assess(out, r);
        return;
      }
      if (scope.value === 'AFFECTED' && !r.affected) {
        noChange(out, r, '에는 영향받은 흐름이 없습니다. 범위를 전체 흐름으로 바꾸거나');
        return;
      }
      const s = stats([['H', r.counts.H], ['M', r.counts.M], ['L', r.counts.L], ['영향도 재확인', r.reviewRequired]]);
      s.dataset.testid = 'on-risk-stats';
      out.appendChild(s);
      if (!r.flows.length) {
        empty(out, '해당하는 흐름이 없습니다.');
        return;
      }
      if (r.total > r.flows.length) out.appendChild(el('p', 'ex-hint', '리스크가 높은 순서로 앞의 ' + r.flows.length + '건만 보입니다.'));
      out.appendChild(table(['리스크', '흐름', '영향도', '가능성', '변경 의미', 'TC', ''], r.flows.map((x) => {
        const f = el('div');
        if (x.level) f.append(badge(LEVEL, x.level), ' ');
        f.append(x.name);
        if (x.candidate) f.append(' ', candidate(x));
        const i = el('div', 'on-named');
        i.append(badge(RISK, x.impact), ' ', el('span', null, { CONFIRMED: '확정', DOCUMENT: '기준표' }[x.impactBy] || '제안'));
        if (x.reviewRequired) i.append(' ', el('span', 'badge b-wait', '재확인'));
        if (x.waiting) i.append(' ', badge(Ont.DECISION, 'REQUESTED'));
        i.appendChild(el('small', null, x.impactReason || ''));
        const l = el('div', 'on-named');
        l.append(badge(RISK, x.likelihood), el('small', null, x.likelihoodReasons.join(' · ') || '해당하는 신호 없음'));
        return [badge(RISK, x.risk), f, i, l, Object.entries(x.meanings).map(([m, n]) => meaningText(m) + ' ' + n).join(', ') || '-', x.testCases || '없음', link('근거·결정', () => showRisk(x, r.snapshotId), 'on-risk-open')];
      }), { testid: 'on-risk' }));
    });
  }

  /** Which workbook the risks follow and whether its last save is in force. */
  async function sheetState(host) {
    let s;
    try {
      s = await Api.get(base(system()) + '/risk-sheet');
    } catch (e) {
      failed(host, e);
      return;
    }
    const a = s.state === 'APPLIED' ? s : s.applied;
    if (a) {
      const p = el('p', 'ex-hint', '기준표: ' + a.document + ' · ' + a.modifiedAt + ' 저장본 적용 · 영향도 평가 ' + a.ratings + '건');
      p.dataset.testid = 'on-risk-sheet';
      host.appendChild(p);
      if (a.warnings.length) host.appendChild(el('p', 'on-note', '적용하지 못한 거래: ' + a.warnings.join(' / ')));
    }
    if (s.state === 'NONE') host.appendChild(el('p', 'ex-hint', '이 시스템에 적용한 기준표가 없어 공통 기준을 씁니다.'));
    else if (s.state !== 'APPLIED') host.appendChild(el('p', 'on-note', '기준표 문서를 적용하지 못해 마지막으로 적용한 값을 쓰고 있습니다. ' + s.message));
  }

  async function showRisk(x, snapshotId) {
    const body = el('div', 'on-panel');
    let changed = false;
    const draw = async () => {
      loading(body);
      let r;
      try {
        r = await query('/risk-flows/detail', { flow: x.key, snapshotId });
      } catch (e) {
        failed(body, e);
        return;
      }
      body.textContent = '';
      const h = el('div', 'ex-head');
      h.append('리스크 ', badge(RISK, r.risk), ' = 영향도 ', badge(RISK, r.impact), ' × 가능성 ', badge(RISK, r.likelihood));
      h.dataset.testid = 'on-risk-head';
      body.append(h, el('p', 'ex-hint', r.key));
      body.appendChild(table(['항목', '근거'], [['영향도 (분석 제안 ' + r.impactProposed + ')', r.impactReason || '-'], ['가능성', r.likelihoodReasons.join(' · ') || '해당하는 신호 없음']]));
      if (r.reviewRequired) body.appendChild(el('p', 'on-note', '영향도를 확정한 뒤 분석이 제안하는 값이 바뀌었습니다. 확정한 값을 다시 확인하세요.'));
      body.appendChild(el('h4', null, '이 흐름에 닿는 변경'));
      if (r.changes.length) {
        body.appendChild(table(['변경', '유형', '의미'], r.changes.map((c) => [named(c.name, [c.detail, Ont.place(c.file, c.line)].filter(Boolean).join(' · ')), c.objType + ' ' + c.changeType, c.meanings.map(meaningText).join(', ')])));
      } else {
        body.appendChild(el('p', 'ex-hint', x.level ? '흐름 쪽 소스는 바뀌지 않았습니다. 화면이 바뀌어 영향받았습니다.' : '없습니다.'));
      }
      if (r.decisions.length) {
        body.appendChild(el('h4', null, '영향도 결정 이력'));
        body.appendChild(table(['정한 값', '상태', '사유', '결정자', '일시'], r.decisions.map((d) => [d.value || '제안값으로 되돌림', badge(Ont.DECISION, d.status), d.reason, d.decidedBy + (d.approvedBy ? ' → ' + d.approvedBy : ''), d.decidedAt])));
      }
      body.appendChild(el('h4', null, '영향도 정하기'));
      if (!r.decisionsEnabled) body.appendChild(el('p', 'on-note', OFF));
      const wait = r.decisions.find((d) => d.status === 'REQUESTED');
      const done = () => {
        changed = true;
        draw();
      };
      if (wait) {
        Ont.approval(body, { requestedBy: wait.decidedBy, what: '영향도 ' + (wait.value || '되돌리기') + ' 결정', reason: wait.reason, enabled: r.decisionsEnabled },
          (approve, reason, requestId) => Api.post(base(system()) + '/value-decisions/approval', { decisionIds: [wait.decisionId], approve, reason, requestId }), done);
        return;
      }
      if (r.impactBy === 'DOCUMENT') {
        body.appendChild(el('p', 'ex-hint', '이 흐름의 영향도는 리스크 기준표 문서에서 정합니다. 시스템 관리 › 리스크 기준표에서 문서를 내보내 고친 뒤 적용하세요.'));
        return;
      }
      body.appendChild(el('p', 'ex-hint', '분석이 제안한 값이나 지금 값보다 낮추면 다른 사람이 승인해야 적용됩니다.'));
      const to = select([['H', 'H'], ['M', 'M'], ['L', 'L'], ...(r.impactBy === 'CONFIRMED' ? [['', '제안값으로 되돌림']] : [])], r.impact);
      to.dataset.testid = 'on-impact-level';
      const why = Ont.reason('그렇게 판단한 이유 (필수)');
      const acts = el('div', 'ex-actions');
      acts.appendChild(button('영향도 확정', null, () => Ont.send(acts, why, (reason, requestId) => Api.post(base(system()) + '/flow-impacts',
        { flow: r.key, level: to.value || null, reason, version: r.version, snapshotId: r.snapshotId, requestId }), done), 'on-impact-set'));
      if (!r.decisionsEnabled) acts.querySelectorAll('button').forEach((q) => { q.disabled = true; });
      body.append(field('영향도', to), field('사유', why), acts);
    };
    draw();
    await Tg.dialog('흐름의 리스크: ' + x.name, body, [['닫기', false]], null, true);
    if (changed) render();
  }

  // ================================================================== what the changes mean (ACT-13)

  const OBJ = { METHOD: '메서드', SQL: 'SQL', MEMBER: '필드·항목', ENTRY: 'API', ELEMENT: '화면 요소', SCREEN: '화면', FE_CALL: '화면 호출', ROUTE: '화면 경로' };

  function changes(host) {
    const b = box('변경이 동작에 주는 의미', host);
    b.appendChild(el('p', 'ex-hint', '바뀌기 전과 뒤의 소스를 비교해 임계치, 입력 항목, 상태 전이, 외부 호출만 자동으로 가려냅니다. 나머지는 분류 불가이며, 시스템 개발 담당자가 정합니다.'));
    const out = el('div');
    b.appendChild(out);
    const q = { limit: 200 };
    if (state.meaning) q.meaning = state.meaning;
    if (state.type) q.objType = state.type;
    load(out, query('/changes', q), (r) => {
      if (!r.total) {
        noChange(out, r, '에는 변경이 없습니다.');
        return;
      }
      if (!r.assessed) {
        assess(out, r);
        return;
      }
      const m = select([['', '전체'], ...Object.keys(MEANING).filter((k) => r.counts[k]).map((k) => [k, MEANING[k] + ' (' + r.counts[k] + ')'])], state.meaning || '');
      m.dataset.testid = 'on-meaning-filter';
      const t = select([['', '전체 (' + r.total + ')'], ...Object.entries(r.types).map(([k, n]) => [k, (OBJ[k] || k) + ' (' + n + ')'])], state.type || '');
      t.dataset.testid = 'on-change-type';
      [m, t].forEach((x) => x.addEventListener('change', () => go({ tab: 'changes', meaning: m.value, type: t.value })));
      const bar = el('div', 'ex-filters');
      bar.append(field('의미', m), field('대상', t));
      out.appendChild(bar);
      if (!r.changes.length) {
        empty(out, '해당하는 변경이 없습니다.');
        return;
      }
      if (r.changes.length === q.limit) out.appendChild(el('p', 'ex-hint', '많은 흐름에 닿는 변경부터 앞의 ' + q.limit + '건만 보입니다. 조건을 좁히세요.'));
      const picks = r.changes.map((x) => {
        const c = el('input');
        c.type = 'checkbox';
        c.disabled = x.waiting;
        c.setAttribute('aria-label', x.name + ' 고르기');
        c.addEventListener('change', count);
        return c;
      });
      const all = button('보이는 변경 모두 고르기', 'btn-sec btn-sm', () => {
        const on = picks.some((c) => !c.disabled && !c.checked);
        picks.forEach((c) => { c.checked = on && !c.disabled; });
        count();
      }, 'on-pick-all');
      out.append(all, table(['', '변경', '대상', '의미', '닿는 흐름', '찾은 근거'], r.changes.map((x, i) => {
        const v = el('div');
        v.append(x.meanings.map(meaningText).join(', '));
        if (x.decidedBy) v.append(' ', el('span', 'badge b-confirmed', '확정'));
        if (x.reviewRequired) v.append(' ', el('span', 'badge b-wait', '재확인'));
        if (x.waiting) v.append(' ', badge(Ont.DECISION, 'REQUESTED'));
        return [picks[i], named(x.name, [x.detail, Ont.place(x.file, x.line)].filter(Boolean).join(' · ')), (OBJ[x.objType] || x.objType) + ' ' + x.changeType, v, x.flows, x.why || '-'];
      }), { testid: 'on-changes' }));
      const d = box('고른 변경의 의미 정하기', out);
      if (!r.decisionsEnabled) d.appendChild(el('p', 'on-note', OFF));
      const sum = el('p', null, '');
      sum.dataset.testid = 'on-meaning-sum';
      const kinds = Object.keys(MEANING).filter((k) => k !== 'UNKNOWN').map((k) => {
        const l = el('label', 'on-kind');
        const c = el('input');
        c.type = 'checkbox';
        c.value = k;
        c.addEventListener('change', () => {
          // nothing goes together with "no change of behaviour"
          if (c.checked) kinds.forEach(([, o]) => { if (o !== c && (k === 'NONE' || o.value === 'NONE')) o.checked = false; });
        });
        l.append(c, ' ' + MEANING[k]);
        return [l, c];
      });
      const row = el('div', 'on-kinds');
      kinds.forEach(([l]) => row.appendChild(l));
      const why = Ont.reason('그렇게 판단한 이유 (필수)');
      const acts = el('div', 'ex-actions');
      const send = (meanings) => {
        const keys = r.changes.filter((x, i) => picks[i].checked).map((x) => x.key);
        if (!keys.length) {
          Tg.info('변경 선택', '위 목록에서 변경을 고르세요.');
          return;
        }
        Ont.send(acts, why, (reason, requestId) => Api.post(base(system()) + '/change-meanings', { changes: keys, meanings, reason, snapshotId: r.snapshotId, requestId }), render);
      };
      acts.append(button('의미 확정', null, () => {
        const meanings = kinds.filter(([, c]) => c.checked).map(([, c]) => c.value);
        if (!meanings.length) {
          Tg.info('의미 선택', '의미를 하나 이상 고르세요.');
          return;
        }
        send(meanings);
      }, 'on-meaning-set'), button('자동 분류로 되돌리기', 'btn-sec', () => send([]), 'on-meaning-reset'));
      if (!r.decisionsEnabled) acts.querySelectorAll('button').forEach((x) => { x.disabled = true; });
      d.append(sum, row, el('p', 'ex-hint', '동작 변화 없음은 다른 사람이 승인해야 적용됩니다. 적용되면 그 변경은 가능성 계산에서 빠집니다.'), field('사유', why), acts);
      function count() {
        sum.textContent = '고른 변경 ' + picks.filter((c) => c.checked).length + '건';
      }
      count();
    });
  }

  // ================================================================== CQ-11: the data a test case needs

  function data(host) {
    const pick = box('어느 TC의 데이터를 볼까요?', host);
    pick.appendChild(Ont.picker(system(), ['TestCase'], (x) => go({ tab: 'data', key: x.key }), { testid: 'on-data-tc' }));
    if (!state.key) return;
    const out = el('div');
    host.appendChild(out);
    load(out, query('/test-data', { testCase: state.key }), (r) => {
      const b = box(r.target.name || r.target.key, out);
      b.dataset.testid = 'on-data';
      const h = el('p', 'ex-hint', r.target.key + ' · ');
      h.appendChild(badge(Tg.STATUS, r.target.status));
      b.appendChild(h);
      b.appendChild(el('p', r.answer === '없음 확인' ? null : r.incomplete ? 'on-note' : null, r.answer === '있음' ? '실행 전에 준비할 데이터가 있습니다.' + (r.incomplete ? ' 다만 아래 분석 공백 때문에 더 필요할 수 있습니다.' : '')
        : r.answer === '없음 확인' ? '미리 준비할 데이터가 없습니다.' : '필요한 데이터를 다 알 수 없습니다. 아래 분석 공백을 사람이 확인해야 합니다.'));
      if (r.prep) {
        const SRC = { LOGIN: '로그인 사용자', INPUT: 'TC 입력값', CONST: '고정값', PICKED: '조회한 행', UNKNOWN: '알 수 없음' };
        b.appendChild(el('h4', null, '데이터를 고르는 방법'));
        if (r.prep.note) b.appendChild(el('p', null, r.prep.note));
        if (r.prep.sqlKey) b.appendChild(el('p', 'ex-hint', '조회 SQL: ' + r.prep.sqlKey));
        if (r.prep.sql) b.appendChild(el('pre', 'on-sql', r.prep.sql));
        if (r.prep.values.length) b.appendChild(table(['조건', '값의 출처', '값'], r.prep.values.map((x) => [x.name, SRC[x.source] || x.source, x.value == null ? '-' : typeof x.value === 'object' ? JSON.stringify(x.value) : x.value])));
      }
      if (r.tables.length) {
        b.appendChild(el('h4', null, '테이블'));
        b.appendChild(table(['테이블', '쓰임', '키', '조회 조건', '꼭 있어야 하는 값', '코드값'], r.tables.map((x) => {
          const codes = el('div');
          x.codes.forEach((c) => codes.appendChild(el('div', null, c.column + ': ' + c.values.join(', ') + (c.confirmed ? '' : ' (추정)'))));
          return [named(x.name, x.key), [x.needed && '미리 있어야 함', x.checked && '결과 확인'].filter(Boolean).join(', '), x.keys.join(', ') || '-', x.conditions.join(', ') || '-', x.required.join(', ') || '-', x.codes.length ? codes : '-'];
        }), { testid: 'on-data-tables' }));
      }
      group(b, '분석 공백', r.gaps, ['종류', '대상', '이유'], (x) => [GAP[x.type] || x.type, x.on || '-', x.reason], true);
    });
  }

  // ================================================================== CQ-10, 12: requirements and defects

  const drawRuns = (host, d) => host.appendChild(stats([['판정된 공식 실행', d.officialRuns], ['차단되어 판정 못 함', d.blockedRuns], ['결함 등록 안 한 실패', d.failuresWithoutDefect]]));

  function quality(host) {
    const out = el('div');
    host.appendChild(out);
    const target = state.type && state.key ? { type: state.type === 'DbTable' ? 'TABLE' : 'FLOW', key: state.key } : {};
    load(out, Promise.all([query('/requirement-coverage'), query('/defect-history', target)]), ([q, d]) => {
      const b = box('요구사항별 검증 결과', out);
      b.dataset.testid = 'on-requirements';
      if (!q.registered) {
        empty(b, '이 시스템에 등록된 요구사항이 없어 판단할 수 없습니다. 요구사항을 등록하고 시나리오에 연결하면 여기에 나옵니다.');
      } else {
        const ST = { PASSED: ['모두 성공', 'b-pass'], FAILED: ['실패 있음', 'b-fail'], NOT_RUN: ['실행 안 한 TC 있음', 'b-draft'], NO_CASE: ['TC 없음', 'b-stale'], UNSURE: ['연결 확인 필요', 'b-wait'] };
        b.appendChild(stats(Object.entries(q.counts).map(([k, n]) => [ST[k][0], n])));
        if (q.registered > q.requirements.length) b.appendChild(el('p', 'ex-hint', '앞의 ' + q.requirements.length + '건만 보입니다.'));
        b.appendChild(table(['요구사항', '업무', '상태', 'TC', '실행함'], q.requirements.map((x) => [named(x.name, x.key), x.bizArea || '-', badge(ST, x.state), x.testCases.length, x.executed])));
      }
      const f = box('결함 이력' + (d.target ? ': ' + d.target.name : ''), out);
      f.dataset.testid = 'on-defects';
      if (d.target) f.appendChild(link('시스템 전체 보기', () => go({ tab: 'quality' })));
      if (!d.defects.length) {
        empty(f, d.answer === '없음 확인' ? '성공·실패로 판정된 공식 실행 ' + d.officialRuns + '건에 결함이 없습니다.' : d.failuresWithoutDefect ? '등록된 결함은 없지만 결함으로 등록하지 않은 실패가 있어 결함이 없다고 말할 수 없습니다.' : '성공·실패로 판정된 공식 실행이 없어 결함이 없다고 말할 수 없습니다.');
        drawRuns(f, d);
        return;
      }
      f.appendChild(stats([['결함', d.defects.length], ['두 번 이상 발생', d.repeated]]));
      drawRuns(f, d);
      f.appendChild(table(['결함', '심각도', '상태', '발생', '처음', '마지막', '흐름', '확인한 테이블'], d.defects.map((x) => [named(x.name, x.key), x.severity || '-', x.status || '-', x.occurrences + '회', x.firstAt || '-', x.lastAt || '-',
        x.flows.join(', ') || '-', x.tables.join(', ') || '-'])));
    });
  }

  // ================================================================== CQ-05, 07, 08

  function noChange(host, r, text) {
    empty(host, '스냅샷 #' + r.snapshotId + ' (RUN ' + r.beRunId + (r.feRunId ? '·' + r.feRunId : '') + ')' + text + ' 다른 스냅샷을 고르면 그때의 변경을 볼 수 있습니다.');
  }

  // ================================================================== CQ-07 and what a person makes of it (ACT-01, 07, 08)

  function retest(host) {
    const out = el('div');
    host.appendChild(out);
    const draw = () => load(out, query('/retest-plan'), (r) => {
      if (r.expiredBy) box(null, out).appendChild(el('p', 'on-note', '뒤에 적재한 스냅샷 #' + r.expiredBy + '에 새 소스 변경이 있어 이 스냅샷의 재실행 목록은 만료되었습니다. 새 목록은 최신 변경으로 만드세요.'));
      if (r.plans.length) drawPlans(box('확정한 재실행 목록', out), r, draw);
      drawProposal(out, r, draw);
    });
    draw();
  }

  function drawPlans(b, r, redraw) {
    b.dataset.testid = 'on-plans';
    const RUN = { QUEUED: '대기', PRECHECK: '사전 점검', RUNNING: '실행 중', WAITING_USER: '사람 확인 대기', DONE: '완료', FAILED: '실패', CANCELLED: '취소' };
    b.appendChild(table(['번호', '범위', '상태', 'TC', '요청자', '승인자', '실행', ''], r.plans.map((p) => {
      const runs = el('div');
      p.runs.forEach((x) => {
        const d = el('div');
        d.append(link('#' + x.execRunId, () => { location.href = 'result.html#project=' + enc(system()) + '&tab=runs&run=' + x.execRunId; }),
          ' ' + (RUN[x.status] || x.status || '삭제됨') + ' · 성공 ' + x.pass + ' / 실패 ' + x.fail + ' / 차단 ' + x.block + ' / 전체 ' + x.testCases + (x.skipped ? ' (실행 불가 ' + x.skipped + ')' : ''));
        runs.appendChild(d);
      });
      if (!p.runs.length) runs.textContent = '-';
      const acts = el('div', 'on-row-acts');
      acts.appendChild(button('TC 보기', 'btn-sec btn-sm', () => {
        const body = el('div', 'on-panel');
        body.appendChild(el('p', 'ex-hint', '확정 사유: ' + p.reason + ' · 확인한 분석 공백 ' + p.gaps + '건'));
        const list = el('div');
        body.appendChild(list);
        Ont.planItems(list, system(), p.planId);
        Tg.dialog('재실행 목록 #' + p.planId, body, [['닫기', false]], null, true);
      }, 'on-plan-view'));
      const expired = p.status === 'CONFIRMED' && p.expiredBy;
      if (p.status === 'CONFIRMED' && !expired) acts.appendChild(button('테스트 실행', 'btn-sm', () => startRun(p, redraw), 'on-plan-run'));
      return [p.planId, p.scope === 'FULL' ? '전체 회귀' : '영향받은 TC', badge(Ont.PLAN, expired ? 'EXPIRED' : p.status), p.included + '건' + (p.excluded ? ' (뺌 ' + p.excluded + ')' : ''), named(p.requestedBy, p.requestedAt),
        p.approvedBy ? named(p.approvedBy, p.approvedAt) : '-', runs, acts];
    })));
    if (r.plans.some((p) => p.status === 'REQUESTED')) b.appendChild(el('p', 'ex-hint', '승인 대기 중인 목록은 [관계 확정] 화면의 승인 대기에서 다른 사람이 승인하면 실행할 수 있습니다.'));
  }

  function drawProposal(host, r, redraw) {
    const b = box('영향받은 흐름의 TC를 실행할 순서', host);
    const seen = new Set();
    const tcs = r.testCases.filter((x) => !seen.has(x.key) && seen.add(x.key));
    const usable = (x) => x.status && x.status !== 'RETIRED';
    const picks = tcs.map((x) => {
      const use = el('input');
      use.type = 'checkbox';
      use.checked = usable(x);
      use.disabled = !usable(x);
      use.setAttribute('aria-label', x.name + ' 실행');
      const why = input('text', '', { placeholder: x.mustExplain ? '빼는 사유 (필수)' : '빼는 사유 (선택)', maxLength: 500 });
      why.hidden = true;
      use.addEventListener('change', () => {
        why.hidden = use.checked;
        count();
      });
      return { x, use, why };
    });
    const added = new Map();
    if (!tcs.length) {
      noChange(b, r, '에는 다시 실행할 TC가 없습니다.');
    } else {
      b.appendChild(el('p', 'ex-hint', '순서 기준: ' + r.orderBy + ' (' + r.ruleId + ' ' + (r.ruleVersion || '') + ').'));
      b.appendChild(table(['실행', '순서', '등급', 'TC', '상태', '흐름', '리스크', '시나리오 위험도', '최근 결과', '미종료 결함', '신뢰도', '이유'], picks.map(({ x, use, why }) => {
        const first = el('div', 'on-pick-cell');
        first.append(use, why);
        return [first, x.order, badge(LEVEL, x.level), named(x.name, x.scenario + ' · ' + x.key), x.status ? badge(Tg.STATUS, x.status) : '없음', x.flow, x.risk ? badge(RISK, x.risk) : '-', x.scenarioRisk || '-', x.lastResult || '-', x.openDefects, conf(x),
          link('보기', () => showWhy(x.flow, x.flowKey))];
      }), { testid: 'on-retest' }));
    }
    if (r.expiredBy) return;
    const more = el('details', 'on-group');
    more.appendChild(el('summary', null, '목록에 없는 TC 추가'));
    const chosen = el('div');
    const drawAdded = () => {
      chosen.textContent = '';
      added.forEach((name, key) => {
        const d = el('p', null, name + ' — ' + key + ' ');
        d.appendChild(link('빼기', () => {
          added.delete(key);
          drawAdded();
          count();
        }));
        chosen.appendChild(d);
      });
    };
    more.append(chosen, Ont.picker(system(), ['TestCase'], (x) => {
      if (tcs.some((t) => t.key === x.key)) {
        Tg.info('이미 있는 TC', '위 목록에 있는 TC입니다.');
        return;
      }
      added.set(x.key, x.name || x.key);
      drawAdded();
      count();
    }, { testid: 'on-add-tc' }));
    if (tcs.length) b.appendChild(more);

    // ---- a full regression instead
    const g = r.regression;
    const full = box('전체 회귀 테스트', host);
    full.dataset.testid = 'on-regression';
    full.appendChild(el('p', g.recommended ? 'on-note' : 'ex-hint', g.recommended ? '아래 조건에 해당해 전체 회귀 테스트를 권고합니다. 전환할지는 사람이 정합니다.' : '전체 회귀를 권고할 조건에 해당하지 않습니다. 필요하면 사유를 적고 전환할 수 있습니다.'));
    full.appendChild(table(['조건', '해당', '내용'], g.conditions.map((c) => [c.name, c.met ? el('span', 'badge b-block', '해당') : '아님', c.detail])));
    full.appendChild(el('p', 'ex-hint', '전체 회귀 대상: 폐기되지 않은 TC ' + r.allTestCases + '건 · 기준 ' + g.ruleId + ' ' + (g.ruleVersion || '')));

    // ---- decide
    const d = box('목록 확정', host);
    if (!r.decisionsEnabled) d.appendChild(el('p', 'on-note', '확정 기능이 꺼져 있습니다. 서버 설정 ONTOLOGY_DECISIONS_ENABLED=true로 켠 뒤 다시 시작해야 합니다.'));
    const sum = el('p', null, '');
    sum.dataset.testid = 'on-plan-sum';
    d.appendChild(sum);
    const left = () => picks.filter((p) => !p.use.checked && !p.use.disabled);
    function count() {
      const n = picks.filter((p) => p.use.checked).length + added.size;
      sum.textContent = '실행할 TC ' + n + '건' + (added.size ? ' (추가 ' + added.size + ')' : '') + (left().length ? ' · 뺀 TC ' + left().length + '건: 다른 사람이 승인해야 실행할 수 있습니다.' : '');
    }
    count();
    const ack = el('input');
    ack.type = 'checkbox';
    ack.dataset.testid = 'on-ack';
    if (g.gaps) {
      const l = el('label', 'ex-check');
      const t = el('span', null, '영향 범위 안에 분석하지 못한 부분이 ' + g.gaps + '건 있음을 확인했습니다.');
      t.appendChild(el('small', null, '이 목록에 없는 TC도 영향받을 수 있습니다. 내용은 [분석 공백] 탭에 있습니다.'));
      l.append(ack, t);
      d.appendChild(l);
    }
    const why = Ont.reason('확정하거나 전환하는 이유 (필수)');
    d.appendChild(field('사유', why));
    const acts = el('div', 'ex-actions');
    const confirm = (scope) => {
      if (g.gaps && !ack.checked) {
        Tg.info('확인 필요', '분석하지 못한 부분을 확인했는지 표시하세요.');
        return;
      }
      const out = scope === 'FULL' ? [] : left();
      const miss = out.find((p) => p.x.mustExplain && !p.why.value.trim());
      if (miss) {
        Tg.info('빼는 사유 필요', '리스크 H이고 영향 등급이 ' + miss.x.level + '인 TC를 빼려면 사유가 필요합니다: ' + miss.x.name);
        return;
      }
      Ont.send(acts, why, (reason, requestId) => Api.post(base(system()) + '/retest-plans', {
        snapshotId: r.snapshotId, scope, version: r.version, acknowledgeGaps: ack.checked, reason, requestId,
        exclude: out.map((p) => ({ tcId: p.x.key, reason: p.why.value.trim() || null })), add: scope === 'FULL' ? [] : [...added.keys()],
      }), redraw);
    };
    if (tcs.length) acts.appendChild(button('이 목록으로 확정', null, () => confirm('SELECTED'), 'on-plan-confirm'));
    acts.appendChild(button('전체 회귀로 전환', 'btn-sec', () => confirm('FULL'), 'on-plan-full'));
    if (!r.decisionsEnabled) acts.querySelectorAll('button').forEach((x) => { x.disabled = true; });
    d.appendChild(acts);
  }

  /** Asks for the environment and starts the test run of a confirmed list; the other options are those of the test execution page. */
  async function startRun(plan, redraw) {
    if (!Tg.needUser()) return;
    const saved = JSON.parse(localStorage.getItem('TM_EX_OPTS') || '{}');
    let envs;
    let items;
    try {
      [envs, items] = await Promise.all([Api.get('/api/v1/projects/' + enc(system()) + '/test-envs'), Api.get(base(system()) + '/retest-plans/' + plan.planId)]);
    } catch (e) {
      Tg.showError(e, '실행을 준비하지 못했습니다');
      return;
    }
    const list = envs.envs.filter((x) => x.useYn !== 'N');
    const env = select([['', list.length ? '선택' : '등록된 환경 없음'], ...list.map((e) => [String(e.envId), e.envName + ' (' + e.envKind + ') · ' + e.baseUrl])], '');
    if (list.some((e) => String(e.envId) === String(saved.envId))) env.value = String(saved.envId);
    env.dataset.testid = 'on-run-env';
    const mode = select([['AUTO', '자동'], ['ASSIST', '보조 (사람이 화면 조작)'], ['MANUAL', '수동']], saved.mode || 'AUTO');
    const kind = select([['OFFICIAL', '정식 실행 (확정 TC만)'], ['TRIAL', '시험 실행 (통계 제외)']], 'OFFICIAL');
    kind.dataset.testid = 'on-run-kind';
    const body = el('div', 'on-panel');
    const f = el('div', 'ex-form');
    f.append(field('테스트 환경', env), field('실행 방법', mode), field('실행 구분', kind));
    const note = el('p', 'ex-hint', '');
    note.dataset.testid = 'on-run-note';
    const run = items.items.filter((x) => x.included);
    const showKind = () => {
      const draft = run.filter((x) => x.status !== 'READY').length;
      const none = kind.value === 'OFFICIAL' && draft;
      note.className = none ? 'on-note' : 'ex-hint';
      note.textContent = 'TC ' + run.length + '건을 확정한 순서대로 실행합니다.' + (none ? ' 이 중 확정되지 않은 ' + draft + '건은 정식 실행에서 빠집니다. 먼저 TC를 확정하거나 시험 실행을 고르세요.' : '');
    };
    kind.addEventListener('change', showKind);
    showKind();
    const check = (label, small, on, testid) => {
      const l = el('label', 'ex-check');
      const c = el('input');
      c.type = 'checkbox';
      c.checked = on;
      c.dataset.testid = testid;
      const t = el('span', null, label);
      t.appendChild(el('small', null, small));
      l.append(c, t);
      return [l, c];
    };
    const [fitRow, fit] = check('조회 조건을 실제 데이터에 맞춤', '조회되지 않는 검색 조건을 데이터가 있는 값으로 바꿉니다.', saved.dataFit ?? true, 'on-run-fit');
    const [genRow, gen] = check('데이터가 없으면 테스트 데이터 생성', '대상 DB에 행을 넣습니다. 넣은 행과 삭제 SQL은 실행 결과에 남습니다.', saved.dataGen ?? true, 'on-run-gen');
    const [sureRow, sure] = check('대상 환경과 바뀔 데이터를 확인했습니다.', '등록·수정·삭제 TC는 대상 시스템의 실제 데이터를 바꾸며 자동으로 되돌리지 않습니다.', false, 'on-run-sure');
    const why = Ont.reason('실행하는 이유 (필수)');
    const acts = el('div', 'ex-actions');
    let started = null;
    acts.appendChild(button('실행 시작', null, async () => {
      if (mode.value !== 'MANUAL' && !env.value) {
        Tg.info('테스트 환경 필요', '자동·보조 실행에는 테스트 환경이 필요합니다.');
        return;
      }
      if (!sure.checked) {
        Tg.info('확인 필요', '대상 환경과 바뀔 데이터를 확인했는지 표시하세요.');
        return;
      }
      const r = await Ont.send(acts, why, (reason, requestId) => Api.post(base(system()) + '/retest-plans/' + plan.planId + '/runs', {
        envId: env.value ? Number(env.value) : null, mode: mode.value, kind: kind.value, dataConfirmed: true, reason, requestId,
        options: { ai: saved.ai || 'AUTO', aiRequest: saved.aiRequest ?? true, aiAnalyze: saved.aiAnalyze ?? true, aiAutoConfirm: saved.aiAutoConfirm ?? false, baseline: saved.baseline || 'AUTO',
          dataFit: fit.checked, dataGen: fit.checked && gen.checked },
      }));
      if (!r) return;
      started = r;
      if (r.skipped && r.skipped.length) await Tg.info('실행에서 빠진 TC', el('div', null, r.skipped.map((s) => s.tcId + ': ' + s.reason).join('\n')));
      const d = acts.closest('dialog');
      if (d) d.close();
    }, 'on-run-start'));
    body.append(f, note, fitRow, genRow, sureRow, field('사유', why), acts);
    await Tg.dialog('재실행 목록 #' + plan.planId + ' 테스트 실행', body, [['닫기', false]], null, true);
    if (started) redraw();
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
      out.appendChild(table(['등급', '흐름', '호출하는 화면', '신뢰도', '이유'], r.untested.map((x) => [badge(LEVEL, x.level), named(x.flow, x.key), x.screens.join(', ') || '-', conf(x), link('보기', () => showWhy(x.flow, x.key))]),
        { testid: 'on-untested' }));
    });
  }

  async function showWhy(name, key) {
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
      out.appendChild(el('p', 'ex-hint', '종류를 누르면 전체 목록이 나옵니다.'));
      const all = el('div');
      out.appendChild(table(['종류', '전체', '이번 변경의 영향 범위 안'], r.byType.map((x) => [GAP[x.type] || x.type, x.total, x.onImpact]),
        { testid: 'on-gaps', onClick: (i) => gapList(all, r.byType[i].type) }));
      out.appendChild(all);
      out.appendChild(el('h4', null, '이번 변경의 영향 범위 안에 있는 공백'));
      if (!r.gaps.length) {
        empty(out, '없습니다.');
        return;
      }
      out.appendChild(table(['종류', '이름', '대상', '이유', '위치'], r.gaps.map((x) => [GAP[x.type] || x.type, x.name, x.on || '-', GAP_REASON[x.reason] || x.reason || '-', Ont.place(x.file, x.line)])));
    });
  }

  // UNRESOLVED and NO_HANDLER: snapshots loaded before the reason was split
  const GAP_REASON = { URL_UNREAD: '주소를 읽지 못함', URL_PARTIAL: '주소를 읽지 못함 (일부만 읽음)', URL_MISSING: '백엔드에 없는 주소',
    UNRESOLVED: '맞는 API를 찾지 못함', NO_HANDLER: '주소는 있으나 처리하는 메서드가 없음' };

  /** Every gap of one type, with a text filter. */
  function gapList(host, type) {
    load(host, query('/gaps/' + enc(type)), (r) => {
      const title = GAP[type] || type;
      const h = el('h4', null, title + ' 전체 ' + r.total + '건');
      const q = input('search', '', { placeholder: '이름, 대상, 이유, 파일로 찾기' });
      q.dataset.testid = 'on-gap-q';
      const rows = el('div');
      const reason = (x) => (GAP_REASON[x.reason] || x.reason || '-') + (x.columns ? ': ' + x.columns : '') + (x.count > 1 ? ' (' + x.count + '곳)' : '');
      const target = (x) => {
        if (!x.on) return '-';
        // entity pages show the latest snapshot only
        const name = latest() ? link(x.on, () => go({ tab: 'browse', type: x.onType, entity: x.onId })) : x.on;
        if (!x.onKey || x.onKey === x.on) return name;
        const n = el('div', 'on-named');
        n.append(name, el('small', null, x.onKey));
        return n;
      };
      const where = (x) => {
        if (!x.places) return Ont.place(x.file, x.line);
        const n = el('div');
        x.places.split(' ').forEach((p) => n.appendChild(el('div', null, p)));
        return n;
      };
      const draw = () => {
        const w = q.value.trim().toLowerCase();
        const hit = r.gaps.filter((x) => !w || [x.name, x.on, x.onKey, reason(x), x.file, x.places].some((v) => String(v || '').toLowerCase().includes(w)));
        h.textContent = title + ' 전체 ' + r.total + '건' + (w ? ' 중 ' + hit.length + '건' : '');
        rows.textContent = '';
        if (!hit.length) return empty(rows, '없습니다.');
        rows.appendChild(table(['이름', '대상', '이유', '위치', '이번 변경의 영향 범위'], hit.map((x) => [x.name, target(x), reason(x), where(x), x.onImpact ? '안' : '']), { testid: 'on-gap-list' }));
      };
      q.addEventListener('input', draw);
      host.append(h, q, rows);
      draw();
    });
  }

  // ================================================================== entities

  function browse(host) {
    const pick = box('개체 찾기', host);
    pick.appendChild(Ont.picker(system(), ['Method', 'SqlStatement', 'DbTable', 'DbColumn', 'EntryPoint', 'TransactionFlow', 'Screen', 'Menu', 'JavaType', 'BusinessRule', 'TestTechnique', 'Requirement', 'TestScenario', 'TestCase', 'Defect'],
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
    status: '상태', priority: '우선순위', riskLevel: '위험도', dynamic: '동적 SQL', dollar: '${} 사용', used: '사용', severity: '심각도', op: '비교', value: '값',
  };

  function drawEntity(host, r) {
    const b = box(null, host);
    b.dataset.testid = 'on-entity-detail';
    const h = el('div', 'ex-head');
    h.append(el('h2', null, r.name || r.key), el('span', 'badge b-none', cls(r.type)));
    if (r.closedAt) h.appendChild(el('span', 'badge b-stale', '스냅샷 #' + r.closedAt + '에서 사라짐'));
    if (r.type === 'TestCase' && !r.closedAt) h.appendChild(button('필요한 데이터', 'btn-sec', () => go({ tab: 'data', key: r.key }), 'on-to-data'));
    if (['TransactionFlow', 'DbTable'].includes(r.type) && !r.closedAt) h.appendChild(button('결함 이력', 'btn-sec', () => go({ tab: 'quality', type: r.type, key: r.key }), 'on-to-defects'));
    if (['Method', 'SqlStatement', 'DbColumn', 'DbTable', 'EntryPoint'].includes(r.type) && !r.closedAt) h.appendChild(button('바뀌면 어디에 영향?', 'btn-sec', () => go({ tab: 'impact', type: r.type, key: r.key }), 'on-to-impact'));
    b.append(h, el('p', 'ex-hint', r.entityKey));
    const m = el('div', 'ex-meta');
    Object.entries(PROP).forEach(([k, label]) => {
      if (r.props[k] == null || r.props[k] === '') return;
      const v = r.props[k];
      const d = el('div');
      d.append(el('span', null, r.type === 'BusinessRule' && k === 'path' ? '입력값' : label), v === true ? '예' : v === false ? '아니오' : String(v));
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
    state = { tab: TABS.some(([t]) => t === h.get('tab')) ? h.get('tab') : 'ask', q: h.get('q'), asked: h.get('asked'), type: h.get('type'), key: h.get('key'), entity: h.get('entity'), sql: h.get('sql'), scope: h.get('scope'),
      options: h.get('options'), level: h.get('level'), meaning: h.get('meaning') };
    render();
  }

  init();
})();
