/**
 * Confirming and rejecting relations (docs/ontology 01 ACT-04, 06): what waits for a person in the order of 06 8장, rejections waiting for
 * a second person, relations the analyzer missed, and the records of decisions and actions.
 */
(() => {
  const { $, el, button, field, select, badge } = Tg;
  const { base, enc, table, named, box, loading, failed } = Ont;
  const TABS = [['review', '검토 대상'], ['waiting', '승인 대기'], ['propose', '후보 등록'], ['scenarios', '시나리오 재검토'], ['decisions', '결정 이력'], ['actions', '작업 이력']];
  let tab = 'review';
  let relation = '';
  let sel = null;
  let turn = 0;

  const system = () => $('on-system').value;

  function setHash() {
    const h = new URLSearchParams({ project: system(), tab });
    if (sel) h.set('relation', sel);
    history.replaceState(null, '', '#' + h.toString());
  }

  function render() {
    setHash();
    const main = $('on-main');
    main.textContent = '';
    Ont.tabs(main, TABS, tab, (id) => {
      tab = id;
      sel = null;
      render();
    });
    const host = el('div');
    main.appendChild(host);
    ({ review, waiting, propose, scenarios, decisions, actions })[tab](host);
  }

  /** path: one, or a list whose answers are all needed. */
  async function load(host, path, draw) {
    const my = ++turn;
    loading(host);
    try {
      const r = Array.isArray(path) ? await Promise.all(path.map((p) => Api.get(base(system()) + p))) : await Api.get(base(system()) + path);
      if (my !== turn) return;
      host.textContent = '';
      draw(r);
    } catch (e) {
      if (my === turn) failed(host, e);
    }
  }

  // ================================================================== review list

  function review(host) {
    const grid = el('div', 'ex-grid');
    host.appendChild(grid);
    const left = box('사람이 확인할 관계', grid);
    const right = box(null, grid, 'on-panel');
    right.dataset.testid = 'on-relation';
    const list = el('div');
    left.appendChild(list);
    const show = (id) => {
      sel = id;
      setHash();
      Ont.relation(right, system(), id, { onChanged: () => {
        draw();
        show(id);
      } });
    };
    const draw = () => load(list, '/relations/review?limit=200' + (relation ? '&relation=' + enc(relation) : ''), (r) => {
      if (!r.decisionsEnabled) list.appendChild(el('p', 'on-note', '확정·기각 기능이 꺼져 있어 보기만 할 수 있습니다. 서버 설정 ONTOLOGY_DECISIONS_ENABLED=true로 켠 뒤 다시 시작해야 합니다.'));
      const total = new Map();
      r.counts.forEach((c) => total.set(c.relation, (total.get(c.relation) || 0) + c.count));
      const all = [...total.values()].reduce((a, b) => a + b, 0);
      const f = select([['', '전체 (' + all + ')'], ...[...total].map(([k, n]) => [k, Ont.rel(k) + ' (' + n + ')'])], relation);
      f.dataset.testid = 'on-filter';
      f.addEventListener('change', () => {
        relation = f.value;
        draw();
      });
      const bar = el('div', 'ex-filters');
      bar.appendChild(field('관계', f));
      list.appendChild(bar);
      const rows = r.relations;
      if (!rows.length) {
        list.appendChild(el('p', 'ex-empty', '확인할 관계가 없습니다.'));
        return;
      }
      const n = relation ? total.get(relation) || 0 : all;
      list.appendChild(el('p', 'ex-hint', '먼저 볼 순서: 변경이 닿는 관계 → 위험도 H 시나리오가 있는 흐름 → 지나는 흐름이 많은 관계' + (n > rows.length ? ' · 앞의 ' + rows.length + '건만 표시' : '')));
      list.appendChild(table(['관계', '시작', '끝', '상태', '흐름'], rows.map((x) => {
        const st = el('span');
        st.append(badge(Ont.STATUS, x.status));
        if (x.waiting) st.append(' ', badge(Ont.DECISION, 'REQUESTED'));
        if (x.conflict) st.append(' ', el('span', 'badge b-block', '분석과 다름'));
        if (x.onChangePath) st.append(' ', el('span', 'badge b-new', '변경 경로'));
        return [Ont.rel(x.relation), named(x.sourceName, Ont.natural(x.source)), named(x.targetName, Ont.natural(x.target)), st, x.flows + (x.highRiskFlows ? ' (위험 H ' + x.highRiskFlows + ')' : '')];
      }), { testid: 'on-review', onClick: (i) => show(rows[i].relationId), selected: (i) => rows[i].relationId === sel }));
    });
    if (sel) show(sel);
    else right.appendChild(el('p', 'ex-empty', '왼쪽에서 관계를 고르면 근거를 보고 확정하거나 기각할 수 있습니다.'));
    draw();
  }

  // ================================================================== waiting for approval

  function waiting(host) {
    const out = el('div');
    host.appendChild(out);
    load(out, ['/decisions?status=REQUESTED&limit=200', '/retest-plans?status=REQUESTED&limit=200', '/impact-reviews', '/value-decisions?status=REQUESTED&limit=500'], ([rejected, plans, reviews, values]) => {
      const part = (title, rows, testid, draw) => {
        const b = box(title + ' (' + rows.length + ')', out, 'on-panel');
        b.dataset.testid = testid;
        if (!rows.length) b.appendChild(el('p', 'ex-empty', '승인을 기다리는 요청이 없습니다.'));
        rows.forEach((x) => draw(box(null, b), x));
      };
      part('관계 기각', rejected, 'on-wait-relations', (one, d) => {
        one.appendChild(el('p', null, d.relation));
        Ont.waiting(one, system(), { decisionId: d.decisionId, action: d.action, reason: d.reason, requestedBy: d.decidedBy }, true, render);
      });
      part('TC를 뺀 재실행 목록', plans, 'on-wait-plans', (one, p) => {
        one.appendChild(el('p', null, '재실행 목록 #' + p.planId + ' · 스냅샷 #' + p.snapshotId + ' · 실행 ' + p.included + '건, 뺀 TC ' + p.excluded + '건'));
        const list = el('div');
        one.appendChild(list);
        Ont.planItems(list, system(), p.planId, { onlyExcluded: true });
        Ont.approval(one, { requestedBy: p.requestedBy, what: '재실행 목록 확정', reason: p.reason, enabled: true },
          (approve, reason, requestId) => Api.post(base(system()) + '/retest-plans/' + p.planId + '/approval', { approve, reason, requestId }), render);
      });
      part('영향 항목의 해당 없음 처리', reviews, 'on-wait-reviews', (one, g) => {
        one.appendChild(el('p', null, 'RUN ' + g.runId + ' · ' + (g.kind === 'RISK' ? '연결 위험 ' : '영향 항목 ') + g.items.length + '건'));
        one.appendChild(table(['등급', '종류', '대상', '영향으로 본 이유'], g.items.map((x) => [g.kind === 'ITEM' ? badge(Ont.LEVEL, x.level) : x.level, x.type, x.name, x.why || '-'])));
        Ont.approval(one, { requestedBy: g.requestedBy, what: '해당 없음 처리', reason: g.reason, enabled: true },
          (approve, reason, requestId) => Api.put('/api/v1/runs/' + g.runId + '/impact/review/approval', { kind: g.kind, ids: g.items.map((x) => x.id), approve, reason, requestId }), render);
      });
      // what one person asked at once with one reason is answered at once
      const asked = new Map();
      values.forEach((d) => {
        const k = [d.kind, d.decidedBy, d.snapshotId, d.value, d.reason].join('|');
        if (!asked.has(k)) asked.set(k, []);
        asked.get(k).push(d);
      });
      part('흐름의 영향도를 낮추거나 변경을 동작 변화 없음으로 보는 결정', [...asked.values()], 'on-wait-values', (one, l) => {
        const d = l[0];
        one.appendChild(el('p', null, (d.kind === 'FLOW_IMPACT' ? '흐름의 영향도' : '변경의 의미 ' + l.length + '건') + ' · 스냅샷 #' + d.snapshotId));
        one.appendChild(table(['대상', '분석 제안', '요청한 값'], l.map((x) => [Ont.natural(x.target), valueText(x.kind, x.proposed), x.value ? valueText(x.kind, x.value) : '제안값으로 되돌림'])));
        Ont.approval(one, { requestedBy: d.decidedBy, what: d.kind === 'FLOW_IMPACT' ? '영향도 결정' : '동작 변화 없음', reason: d.reason, enabled: true },
          (approve, reason, requestId) => Api.post(base(system()) + '/value-decisions/approval', { decisionIds: l.map((x) => x.decisionId), approve, reason, requestId }), render);
      });
    });
  }

  const valueText = (kind, v) => (kind === 'FLOW_IMPACT' ? v : String(v).split(',').map((x) => Ont.MEANING[x] || x).join(', '));

  // ================================================================== scenarios of an earlier flow version (ACT-02)

  function scenarios(host) {
    const b = box('기준 흐름이 새로 확정된 시나리오', host);
    b.appendChild(el('p', 'ex-hint', '흐름을 새 버전으로 확정하면 그 흐름의 시나리오가 자동으로 재검토 대상이 됩니다.'));
    const out = el('div');
    b.appendChild(out);
    load(out, '/stale-scenarios', (rows) => {
      if (!rows.length) {
        out.appendChild(el('p', 'ex-empty', '재검토할 시나리오가 없습니다.'));
        return;
      }
      out.appendChild(table(['시나리오', '상태', '작성 기준', '확정된 흐름', '확정자', 'TC', '재검토 표시'], rows.map((x) => [named(x.name, x.scenarioId), badge(Tg.STATUS, x.status), 'v' + x.flowVersion,
        x.confirmedVersion ? 'v' + x.confirmedVersion : '-', x.confirmedBy ? named(x.confirmedBy, x.confirmedAt) : '-', x.testCases, x.missed ? el('span', 'badge b-fail', '빠짐') : el('span', 'badge b-stale', '재검토')]),
      { testid: 'on-stale' }));
      const missed = rows.filter((x) => x.missed).length;
      if (!missed) return;
      out.appendChild(el('p', 'on-note', '자동 표시가 실패한 시나리오가 ' + missed + '건 있습니다.'));
      const why = Ont.reason('다시 표시하는 이유 (필수)');
      const acts = el('div', 'ex-actions');
      acts.appendChild(button('재검토 표시 다시 하기', null, () => Ont.send(acts, why, (reason, requestId) => Api.post(base(system()) + '/stale-scenarios/retry', { reason, requestId }), render), 'on-stale-retry'));
      out.append(field('사유', why), acts);
    });
  }

  // ================================================================== a relation the analyzer missed

  const ENDS = {
    callsMethod: ['Method', 'Method'], executesSql: ['Method', 'SqlStatement'], callsApi: ['Screen', 'EntryPoint'], readsTable: ['SqlStatement', 'DbTable'], writesTable: ['SqlStatement', 'DbTable'],
    appliesTechnique: ['TestCase', 'TestTechnique'],
  };

  function propose(host) {
    const b = box('분석이 찾지 못한 관계를 후보로 등록', host);
    b.appendChild(el('p', 'ex-hint', '등록하면 후보로 저장됩니다. 영향 분석의 확실한 경로로 쓰려면 [검토 대상]에서 확정하세요.'));
    const kind = select(Object.keys(ENDS).map((r) => [r, Ont.rel(r)]), 'callsMethod');
    kind.dataset.testid = 'on-propose-rel';
    const bar = el('div', 'ex-filters');
    bar.appendChild(field('관계', kind));
    b.appendChild(bar);
    const form = el('div');
    b.appendChild(form);
    const draw = () => {
      form.textContent = '';
      const ends = [null, null];
      const grid = el('div', 'ex-grid');
      form.appendChild(grid);
      ENDS[kind.value].forEach((c, i) => {
        const part = box(i ? '끝' : '시작', grid);
        const chosen = el('p', 'muted', '아직 고르지 않았습니다.');
        part.append(chosen, Ont.picker(system(), [c], (x) => {
          ends[i] = x;
          chosen.className = '';
          chosen.textContent = '선택: ' + (x.name || x.key) + ' — ' + x.key;
        }, { testid: 'on-end' + i }));
      });
      const why = Ont.reason('그렇게 판단한 근거 (필수). 예: 스케줄러 설정에서 이름으로 호출');
      const acts = el('div', 'ex-actions');
      acts.appendChild(button('후보로 등록', null, async () => {
        if (!ends[0] || !ends[1]) {
          Tg.info('대상 선택', '시작과 끝을 모두 고르세요.');
          return;
        }
        const r = await Ont.send(acts, why, (reason, requestId) => Api.post(base(system()) + '/relations', { relation: kind.value, source: ends[0].entityKey, target: ends[1].entityKey, reason, requestId }));
        if (r) {
          tab = 'review';
          sel = r.relationId;
          render();
        }
      }, 'on-propose'));
      form.append(field('사유', why), acts);
    };
    kind.addEventListener('change', draw);
    draw();
  }

  // ================================================================== records

  function decisions(host) {
    const b = box('확정·기각한 기록', host);
    const out = el('div');
    b.appendChild(out);
    load(out, '/decisions?limit=200', (rows) => {
      if (!rows.length) {
        out.appendChild(el('p', 'ex-empty', '아직 결정한 관계가 없습니다.'));
        return;
      }
      out.appendChild(table(['번호', '관계', '결정', '상태', '사유', '결정자', '승인자'], rows.map((d) => [d.decisionId, d.relation, Ont.ACTION[d.action] || d.action, badge(Ont.DECISION, d.status), d.reason,
        named(d.decidedBy, d.decidedAt), d.approvedBy ? named(d.approvedBy, d.approvedAt + (d.approvalReason ? ' · ' + d.approvalReason : '')) : '-']), { testid: 'on-decisions' }));
    });
    valueDecisions(host);
  }

  /** Its own request: load() keeps only the last one of the page. */
  async function valueDecisions(host) {
    const out = el('div');
    box('흐름의 영향도와 변경의 의미를 정한 기록', host).appendChild(out);
    loading(out);
    try {
      const rows = await Api.get(base(system()) + '/value-decisions?limit=200');
      out.textContent = '';
      if (!rows.length) {
        out.appendChild(el('p', 'ex-empty', '아직 정한 값이 없습니다.'));
        return;
      }
      out.appendChild(table(['번호', '구분', '대상', '분석 제안', '정한 값', '상태', '사유', '결정자', '승인자'], rows.map((d) => [d.decisionId, d.kind === 'FLOW_IMPACT' ? '영향도' : '변경 의미', Ont.natural(d.target),
        valueText(d.kind, d.proposed), d.value ? valueText(d.kind, d.value) : '제안값으로 되돌림', badge(Ont.DECISION, d.status), d.reason, named(d.decidedBy, d.decidedAt),
        d.approvedBy ? named(d.approvedBy, d.approvedAt + (d.approvalReason ? ' · ' + d.approvalReason : '')) : '-']), { testid: 'on-value-decisions' }));
    } catch (e) {
      failed(out, e);
    }
  }

  function actions(host) {
    const b = box('요청한 작업의 기록 (거부된 요청 포함)', host);
    const out = el('div');
    b.appendChild(out);
    const RESULT = { SUCCESS: ['처리됨', 'b-pass'], DENIED: ['거부', 'b-block'], FAILED: ['오류', 'b-fail'] };
    load(out, '/actions?limit=200', (rows) => {
      if (!rows.length) {
        out.appendChild(el('p', 'ex-empty', '기록이 없습니다.'));
        return;
      }
      out.appendChild(table(['일시', '작업', '결과', '요청자', '사유', '내용'], rows.map((a) => [a.requestedAt, Ont.ACTION[a.operation] || a.operation, badge(RESULT, a.status), a.requestedBy, a.reason,
        (a.result && (a.result.message || a.result.relation)) || (a.targets || []).join(', ')]), { testid: 'on-actions' }));
    });
  }

  // ================================================================== init

  async function init() {
    const h = new URLSearchParams(location.hash.slice(1));
    if (TABS.some(([t]) => t === h.get('tab'))) tab = h.get('tab');
    sel = Number(h.get('relation')) || null;
    $('on-user').textContent = Api.user() ? '사용자: ' + Api.user() : '사용자 ID 미설정 (변경 시 입력)';
    await Tg.fillProjects($('on-system'), () => {
      sel = null;
      relation = '';
      render();
    });
    render();
  }

  init();
})();
