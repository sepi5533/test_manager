/**
 * Shared parts of the ontology pages (docs/ontology 01, 06): Korean names of classes, relations and states, the entity search box,
 * the relation panel with its evidence and the decisions of people. Server text is inserted as text only.
 */
const Ont = (() => {
  const { el, button, field, input, select, badge } = Tg;
  const enc = encodeURIComponent;

  const CLS = {
    Method: '메서드', SqlStatement: 'SQL', DbTable: '테이블', DbColumn: '컬럼', EntryPoint: 'API·진입점', TransactionFlow: '업무 흐름', Screen: '화면', Menu: '메뉴',
    JavaType: '타입', TestScenario: '시나리오', TestCase: 'TC', Defect: '결함', UiElement: '화면 요소', KnowledgeGap: '분석 공백', ChangeItem: '변경', ImpactFinding: '영향',
    ChangeSet: '변경 묶음', TestResult: '실행 결과', BizDomain: '업무', Module: '모듈', System: '시스템', Requirement: '요구사항',
    BusinessRule: '업무 규칙', CodeValue: '코드값', TestTechnique: '설계 기법',
  };
  /** relation: [name, seen from its source, seen from its target] */
  const REL = {
    reachesScreen: ['메뉴 → 화면', '여는 화면', '이 화면을 여는 메뉴'], includesScreen: ['화면 포함', '포함하는 화면', '이 화면을 포함하는 화면'],
    navigatesTo: ['화면 이동', '이동하는 화면', '이 화면으로 오는 화면'], callsApi: ['화면 → API', '호출하는 API', '호출하는 화면'],
    triggersApi: ['화면 요소 → API', '호출하는 API', '호출하는 화면 요소'], invokesHandler: ['API → 메서드', '처리하는 메서드', '연결된 API'],
    callsMethod: ['메서드 호출', '호출하는 메서드', '호출한 메서드'], implementsMethod: ['메서드 구현', '구현하는 상위 메서드', '구현한 메서드'],
    usesType: ['타입 사용', '사용하는 타입', '사용하는 메서드'], executesSql: ['SQL 실행', '실행하는 SQL', '실행하는 메서드'],
    readsTable: ['테이블 읽기', '읽는 테이블', '읽는 SQL'], writesTable: ['테이블 쓰기', '쓰는 테이블', '쓰는 SQL'],
    readsColumn: ['컬럼 읽기', '읽는 컬럼', '읽는 SQL'], writesColumn: ['컬럼 쓰기', '쓰는 컬럼', '쓰는 SQL'],
    hasModule: ['모듈', '모듈', '시스템'], hasSubMenu: ['하위 메뉴', '하위 메뉴', '상위 메뉴'], hasElement: ['화면 요소', '화면 요소', '속한 화면'], hasColumn: ['컬럼', '컬럼', '속한 테이블'],
    startsAt: ['흐름 시작', '시작하는 API', '시작되는 흐름'], includesMethod: ['흐름의 메서드', '지나는 메서드', '지나는 흐름'], includesSql: ['흐름의 SQL', '실행하는 SQL', '지나는 흐름'],
    ownsFlow: ['업무의 흐름', '업무 흐름', '담당 업무'], containsChange: ['변경 포함', '변경', '변경 묶음'], changesEntity: ['변경 대상', '바뀐 대상', '이 대상의 변경'],
    causesImpact: ['영향의 원인', '일으킨 영향', '원인이 된 변경'], affectsEntity: ['영향 대상', '영향받은 대상', '이 대상이 받은 영향'],
    verifiesFlow: ['흐름 검증', '검증하는 흐름', '검증하는 시나리오'], hasTestCase: ['시나리오의 TC', 'TC', '속한 시나리오'], checksTable: ['테이블 확인', '확인하는 테이블', '확인하는 TC'],
    startsFromScreen: ['시작 화면', '시작하는 화면', '여기서 시작하는 TC'], executesCase: ['TC 실행', '실행한 TC', '실행 결과'], revealsDefect: ['결함 발견', '발견한 결함', '발견한 실행'],
    coversRequirement: ['요구사항 검증', '검증하는 요구사항', '검증하는 시나리오'], governsFlow: ['흐름의 규칙', '적용되는 흐름', '업무 규칙'], comparesCode: ['규칙의 코드값', '비교하는 코드값', '비교하는 규칙'],
    allowsCode: ['컬럼의 코드값', '들어가는 코드값', '저장되는 컬럼'], exercisesRule: ['규칙 확인', '확인하는 규칙', '확인하는 TC'],
    requiresTechnique: ['규칙에 필요한 기법', '필요한 기법', '필요한 규칙'], appliesTechnique: ['TC에 적용한 기법', '적용한 기법', '적용한 TC'], assessesRisk: ['흐름의 리스크', '산정한 흐름', '산정한 변경 묶음'],
    retestsDefect: ['결함 재시험', '재시험한 결함', '재시험 결과'], limitsAnalysisOf: ['분석 한계', '알 수 없는 대상', '분석 공백'],
  };
  const STATUS = {
    ASSERTED: ['분석 사실', 'b-none'], DERIVED: ['규칙 추론', 'b-none'], CANDIDATE: ['후보', 'b-draft'], CONFIRMED: ['확정', 'b-confirmed'],
    REJECTED: ['기각', 'b-stale'], REVIEW_REQUIRED: ['재검토', 'b-wait'],
  };
  const DECISION = {
    REQUESTED: ['승인 대기', 'b-wait'], EFFECTIVE: ['적용 중', 'b-confirmed'], SUPERSEDED: ['다른 결정으로 바뀜', 'b-none'], DENIED: ['반려', 'b-stale'],
    WITHDRAWN: ['철회', 'b-none'], EXPIRED: ['만료', 'b-none'],
  };
  const ACTION = {
    CONFIRM: '확정', REJECT: '기각', CANCEL: '결정 취소', APPROVE: '승인', DENY: '반려·철회', PROPOSE: '후보 등록',
    CONFIRM_LIST: '재실행 목록 확정', APPROVE_LIST: '재실행 목록 승인', DENY_LIST: '재실행 목록 반려·철회', FULL_REGRESSION: '전체 회귀로 전환', START_RUN: '테스트 실행',
    CHECK: '영향 확인 완료', REQUEST_NA: '해당 없음 요청', APPROVE_NA: '해당 없음 승인', DENY_NA: '해당 없음 반려·철회', REOPEN: '미검토로 되돌림',
    MARK_STALE: '시나리오 재검토 표시', RETRY_STALE: '재검토 표시 다시 하기',
    ASSESS: '리스크 산정', SET_IMPACT: '흐름 영향도 결정', SET_MEANING: '변경 의미 결정', APPROVE_VALUE: '영향도·의미 승인', DENY_VALUE: '영향도·의미 반려·철회',
  };
  /** What a change means; UNKNOWN: the rules found nothing and nobody has said. */
  const MEANING = {
    THRESHOLD: '임계치', INPUT: '입력 항목', STATE: '상태 전이', EXTERNAL: '외부 호출', CONDITION: '조건 결합', DATA: '데이터 처리', NONE: '동작 변화 없음', UNKNOWN: '분류 불가',
  };
  const RISK = { H: ['H', 'b-fail'], M: ['M', 'b-draft'], L: ['L', 'b-none'] };
  /** State of a list of test cases to run again. */
  const PLAN = {
    REQUESTED: ['승인 대기', 'b-wait'], CONFIRMED: ['확정', 'b-confirmed'], SUPERSEDED: ['다시 확정됨', 'b-none'], DENIED: ['반려', 'b-stale'], WITHDRAWN: ['철회', 'b-none'], EXPIRED: ['만료', 'b-none'],
  };
  const LEVEL = { A: ['A', 'b-fail'], B: ['B', 'b-block'], C: ['C', 'b-draft'], D: ['D', 'b-none'] };
  const CONF = { HIGH: ['높음', 'b-pass'], MEDIUM: ['보통', 'b-draft'], LOW: ['낮음', 'b-block'] };
  const SOURCE = { AST: '소스 분석', MYBATIS: 'MyBatis 매핑', SQL_PARSER: 'SQL 분석', DB_META: 'DB 딕셔너리', TEST_ASSET: '테스트 자산', RULE_INFERENCE: '규칙 추론', HUMAN: '사람' };
  const GAP = {
    CALL_UNRESOLVED: '대상을 알 수 없는 호출', SQL_DYNAMIC: '실행할 때 정해지는 SQL', SQL_PARSE: '소속을 알 수 없는 컬럼', API_UNMATCHED: '연결할 API를 못 찾은 화면 호출',
    FLOW_TRUNCATED: '단계 제한에서 잘린 흐름', DB_META_MISSING: 'DB 딕셔너리에 없는 테이블', SQL_UNMAPPED: '실행하는 메서드를 못 찾은 SQL', NO_CALLER: '부르는 곳을 못 찾은 메서드',
    HUB_STOPPED: '공통 메서드에서 멈춤', NO_ENTRY: 'API까지 이어지지 않음', SQL: 'SQL',
    RULE_LIMIT: '규칙을 끝까지 찾지 못한 흐름', NO_DATA_PREP: '대상 행을 고르지 못한 TC', UNRESOLVED_BIND: '값을 알 수 없는 검증 조건', SQL_MISSING: '없어진 조회 SQL', NO_SCREEN_RUN: '화면 분석 없음',
  };

  const cls = (c) => CLS[c] || c;
  const rel = (r) => (REL[r] ? REL[r][0] : r);
  const relFrom = (r, direction) => (REL[r] ? REL[r][direction === 'OUT' ? 1 : 2] : r);
  const base = (system) => '/api/v1/ontology/' + enc(system);
  /** Entity key without class and scope. */
  const natural = (key) => String(key || '').split(':').slice(2).join(':');
  const place = (file, line) => (file ? file + (line ? ':' + line : '') : '');

  /** One number per attempt: the server does the same request only once (randomUUID needs a secure page). */
  const requestId = () => 'ui-' + Date.now().toString(36) + '-' + Array.from(crypto.getRandomValues(new Uint8Array(8)), (b) => b.toString(16).padStart(2, '0')).join('');

  function box(title, parent, cl) {
    const b = el('div', 'ex-box' + (cl ? ' ' + cl : ''));
    if (title) b.appendChild(el('h3', null, title));
    if (parent) parent.appendChild(b);
    return b;
  }

  /** Table of rows [cell…]; a cell is text or a node. onClick(i) makes the rows clickable, also from the keyboard. */
  function table(headers, rows, { testid, onClick, selected } = {}) {
    const wrap = el('div', 'ex-scroll');
    const t = el('table', 'ex-table');
    if (testid) t.dataset.testid = testid;
    const h = el('tr');
    headers.forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    rows.forEach((cells, i) => {
      const tr = el('tr', onClick ? 'click' + (selected && selected(i) ? ' sel' : '') : null);
      cells.forEach((c) => {
        const td = el('td');
        if (c instanceof Node) td.appendChild(c);
        else td.textContent = c == null ? '' : String(c);
        tr.appendChild(td);
      });
      if (onClick) {
        tr.tabIndex = 0;
        const go = () => {
          t.querySelectorAll('tr.sel').forEach((x) => x.classList.remove('sel'));
          tr.classList.add('sel');
          onClick(i);
        };
        tr.addEventListener('click', go);
        tr.addEventListener('keydown', (e) => {
          if (e.key === 'Enter' && e.target === tr) go();
        });
      }
      t.appendChild(tr);
    });
    wrap.appendChild(t);
    Tg.resizableTable(t, 'on.' + (testid || '') + '.' + headers.join('|')); // one width setting per kind of table
    return wrap;
  }

  /** Name over its key, so two methods of one name can be told apart. */
  function named(name, key) {
    const d = el('div', 'on-named');
    d.appendChild(el('span', null, name || key || '-'));
    if (key && key !== name) d.appendChild(el('small', null, key));
    return d;
  }

  function link(label, onClick, testid) {
    const b = button(label, 'on-link', (e) => {
      e.stopPropagation();
      onClick();
    }, testid);
    return b;
  }

  const loading = (host, text) => {
    host.textContent = '';
    host.appendChild(el('p', 'ex-empty', text || '조회 중…'));
  };
  const failed = (host, e) => {
    host.textContent = '';
    host.appendChild(el('p', 'tg-err', e.message));
  };

  // ------------------------------------------------------------------ entity search

  /** Search box over the classes given; onPick(entity, class). */
  function picker(system, classes, onPick, { value, testid, action } = {}) {
    const host = el('div', 'on-picker');
    const bar = el('div', 'ex-filters');
    const type = select(classes.map((c) => [c, cls(c)]), value || classes[0]);
    const q = input('search', '', { placeholder: '이름 또는 키의 일부 (두 글자 이상)' });
    q.dataset.testid = (testid || 'on-pick') + '-q';
    type.dataset.testid = (testid || 'on-pick') + '-type';
    const list = el('div');
    let turn = 0;
    const go = async () => {
      if (q.value.trim().length < 2) {
        list.textContent = '';
        list.appendChild(el('p', 'ex-hint', '두 글자 이상 입력하세요.'));
        return;
      }
      const my = ++turn;
      const c = type.value;
      loading(list, '검색 중…');
      try {
        const r = await Api.get(base(system) + '/entities?type=' + enc(c) + '&q=' + enc(q.value.trim()));
        if (my !== turn) return;
        list.textContent = '';
        if (!r.entities.length) {
          list.appendChild(el('p', 'ex-empty', '찾은 ' + cls(c) + '이(가) 없습니다.'));
          return;
        }
        if (r.more) list.appendChild(el('p', 'ex-hint', '결과가 많아 앞의 ' + r.entities.length + '건만 보입니다. 검색어를 더 입력하세요.'));
        list.appendChild(table([cls(c), action || ''], r.entities.map((x) => [named(x.name, x.path || x.key), '선택']),
          { testid: (testid || 'on-pick') + '-list', onClick: (i) => onPick(r.entities[i], c) }));
      } catch (e) {
        if (my === turn) failed(list, e);
      }
    };
    q.addEventListener('keydown', (e) => e.key === 'Enter' && go());
    type.addEventListener('change', () => {
      if (q.value.trim()) go();
    });
    const b = button('검색', null, go, (testid || 'on-pick') + '-go');
    bar.append(field('종류', type), field('검색', q), b);
    host.append(bar, list);
    return host;
  }

  // ------------------------------------------------------------------ a relation: evidence and decisions

  /** Draws a relation into host; onChanged() after a decision. */
  async function relation(host, system, relationId, { onChanged } = {}) {
    loading(host);
    let r;
    try {
      r = await Api.get(base(system) + '/relations/' + relationId + '/evidence');
    } catch (e) {
      failed(host, e);
      return;
    }
    host.textContent = '';
    host.dataset.relationId = relationId;
    const head = el('div', 'ex-head');
    head.append(el('h3', null, rel(r.relation)), badge(STATUS, r.status), badge(CONF, r.confidence));
    host.appendChild(head);
    const ends = el('dl', 'tg-dl');
    const dl = (k, v) => ends.append(el('dt', null, k), el('dd', null, v == null || v === '' ? '-' : String(v)));
    dl('시작', natural(r.source));
    dl('끝', natural(r.target));
    if (r.qualifier && r.qualifier !== '-') dl('구분', r.qualifier);
    dl('출처', SOURCE[r.sourceType] || r.sourceType);
    host.appendChild(ends);

    host.appendChild(el('h4', null, '근거'));
    if (r.evidence.length) {
      host.appendChild(table(['스냅샷', '위치', '출처'], r.evidence.map((x) => ['#' + x.snapshotId + (x.runId ? ' (RUN ' + x.runId + ')' : ''), place(x.file, x.line) || '-',
        (SOURCE[x.sourceType] || x.sourceType) + (x.ruleId ? ' · ' + x.ruleId + ' ' + (x.ruleVersion || '') : '')]), { testid: 'on-evidence' }));
    } else {
      host.appendChild(el('p', 'ex-hint', r.sourceType === 'HUMAN' ? '사람이 등록한 관계입니다: ' + r.sourceName : '저장된 근거가 없습니다.'));
    }
    if (r.decisions.length) {
      host.appendChild(el('h4', null, '결정 이력'));
      host.appendChild(table(['결정', '상태', '사유', '결정자', '일시'], r.decisions.map((d) => [ACTION[d.action] || d.action, badge(DECISION, d.status), d.reason,
        d.decidedBy + (d.approvedBy ? ' → ' + d.approvedBy : ''), d.decidedAt])));
    }
    decide(host, system, relationId, r.options, onChanged);
  }

  function decide(host, system, relationId, o, onChanged) {
    if (!o) {
      host.appendChild(el('p', 'ex-hint', '최신 스냅샷에 없는 관계라 결정할 수 없습니다.'));
      return;
    }
    if (!o.decidable) {
      host.appendChild(el('p', 'ex-hint', '사람이 확정·기각하는 관계가 아닙니다.'));
      return;
    }
    host.appendChild(el('h4', null, '사람의 결정'));
    if (!o.enabled) {
      host.appendChild(el('p', 'on-note', '확정·기각 기능이 꺼져 있습니다. 서버 설정 ONTOLOGY_DECISIONS_ENABLED=true로 켠 뒤 다시 시작해야 합니다.'));
    }
    if (o.waiting) {
      waiting(host, system, o.waiting, o.enabled, onChanged);
      return;
    }
    if (!o.actions.length) {
      host.appendChild(el('p', 'ex-hint', '지금 상태에서 할 수 있는 결정이 없습니다.'));
      return;
    }
    if (o.actions.includes('REJECT') && o.rejectNeedsApproval) {
      host.appendChild(el('p', 'ex-hint', '변경이 닿는 관계입니다. 기각하면 다른 사람이 승인해야 적용됩니다.'));
    }
    const why = reason('판단한 이유 (필수)');
    host.appendChild(field('사유', why));
    const acts = el('div', 'ex-actions');
    o.actions.forEach((a) => acts.appendChild(button(ACTION[a], a === 'CONFIRM' ? null : 'btn-sec',
      (e) => send(e.currentTarget.parentNode, why, (text, id) => Api.post(base(system) + '/relations/' + relationId + '/decision', { action: a, reason: text, version: o.version, requestId: id }), onChanged),
      'on-' + a.toLowerCase())));
    if (!o.enabled) acts.querySelectorAll('button').forEach((b) => { b.disabled = true; });
    host.appendChild(acts);
  }

  /** A rejection waiting for a second person. */
  function waiting(host, system, w, enabled, onChanged) {
    approval(host, { requestedBy: w.requestedBy, what: ACTION[w.action] || w.action, reason: w.reason, enabled },
      (approve, reason, requestId) => Api.post(base(system) + '/decisions/' + w.decisionId + '/approval', { approve, reason, requestId }), onChanged);
  }

  /** A request waiting for a second person: approve or deny; its requester can only withdraw it. call(approve, reason, requestId) sends the answer. */
  function approval(host, { requestedBy, what, reason: asked, enabled }, call, onChanged) {
    const own = Api.user().trim().toLowerCase() === String(requestedBy).trim().toLowerCase();
    host.appendChild(el('p', 'on-note', requestedBy + '의 ' + what + ' 요청이 승인을 기다립니다. 사유: ' + asked));
    const why = reason(own ? '철회하는 이유 (필수)' : '승인하거나 반려하는 이유 (필수)');
    host.appendChild(field('사유', why));
    const acts = el('div', 'ex-actions');
    const add = (label, approve, sec) => acts.appendChild(button(label, sec ? 'btn-sec' : null,
      (e) => send(e.currentTarget.parentNode, why, (text, id) => call(approve, text, id), onChanged),
      approve ? 'on-approve' : 'on-deny'));
    if (!own) add('승인', true);
    add(own ? '요청 철회' : '반려', false, true);
    if (own) host.appendChild(el('p', 'ex-hint', '자기가 요청한 것은 스스로 승인할 수 없습니다.'));
    if (!enabled) acts.querySelectorAll('button').forEach((b) => { b.disabled = true; });
    host.appendChild(acts);
  }

  function reason(placeholder) {
    const t = input('textarea', '', { placeholder, maxLength: 1000, rows: 2 });
    t.dataset.testid = 'on-reason';
    return t;
  }

  /** Sends a decision once: the buttons stay off until the answer, whose message is shown. */
  async function send(acts, why, call, onChanged) {
    const text = why.value.trim();
    if (!text) {
      Tg.info('사유 필요', '사유를 입력하세요.');
      return null;
    }
    if (!Tg.needUser()) return null;
    const buttons = [...acts.querySelectorAll('button')];
    buttons.forEach((b) => { b.disabled = true; });
    try {
      const r = await call(text, requestId());
      if (r.message) await Tg.info('처리 결과', r.message);
      if (onChanged) onChanged(r);
      return r;
    } catch (e) {
      Tg.showError(e, '처리하지 못했습니다');
      buttons.forEach((b) => { b.disabled = false; });
      return null;
    }
  }

  /** The relation in a dialog, for pages that list something else. */
  function openRelation(system, relationId, onChanged) {
    const body = el('div', 'on-panel');
    relation(body, system, relationId, { onChanged: () => {
      relation(body, system, relationId, { onChanged });
      if (onChanged) onChanged();
    } });
    return Tg.dialog('관계', body, [['닫기', false]], null, true);
  }

  // ------------------------------------------------------------------ a confirmed list of test cases

  /** The test cases of a list in their order; those left out show why. */
  async function planItems(host, system, planId, { onlyExcluded } = {}) {
    loading(host);
    try {
      const r = await Api.get(base(system) + '/retest-plans/' + planId);
      const rows = onlyExcluded ? r.items.filter((x) => !x.included) : r.items;
      const KIND = { IMPACT: '영향받음', ADDED: '사람이 추가', FULL: '전체 회귀' };
      host.textContent = '';
      host.appendChild(table(['순서', '등급', '리스크', 'TC', '구분', '실행'], rows.map((x) => [x.order, x.level ? badge(LEVEL, x.level) : '-', x.risk || '-', named(x.name, x.tcId), KIND[x.source] || x.source,
        x.included ? '실행' : named('뺌', x.excludeReason || '사유 없음')]), { testid: 'on-plan-items' }));
    } catch (e) {
      failed(host, e);
    }
  }

  // ------------------------------------------------------------------ page parts

  function tabs(host, items, current, onChange) {
    const nav = el('div', 'ex-tabs');
    nav.setAttribute('role', 'tablist');
    items.forEach(([id, label]) => {
      const a = el('a', id === current ? 'on' : null, label);
      a.dataset.testid = 'on-tab-' + id;
      a.setAttribute('role', 'tab');
      a.setAttribute('aria-selected', String(id === current));
      a.tabIndex = 0;
      a.addEventListener('click', () => onChange(id));
      a.addEventListener('keydown', (e) => e.key === 'Enter' && onChange(id));
      nav.appendChild(a);
    });
    host.appendChild(nav);
  }

  function stats(items) {
    const d = el('div', 'ex-stats');
    items.forEach(([label, value]) => {
      const s = el('div', 'ex-stat');
      s.append(el('b', null, String(value)), el('span', null, label));
      d.appendChild(s);
    });
    return d;
  }

  return {
    CLS, STATUS, DECISION, ACTION, MEANING, RISK, PLAN, LEVEL, CONF, SOURCE, GAP, cls, rel, relFrom, base, natural, place, box, table, named, link, loading, failed, picker, relation, openRelation, waiting, approval, planItems, send, reason,
    tabs, stats, enc, requestId,
  };
})();
