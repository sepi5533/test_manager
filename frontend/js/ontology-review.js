/**
 * Confirming and rejecting relations (docs/ontology 01 ACT-04, 06): what waits for a person in the order of 06 8장, rejections waiting for
 * a second person, relations the analyzer missed, and the records of decisions and actions.
 */
(() => {
  const { $, el, button, field, input, select, badge } = Tg;
  const { base, enc, table, named, box, loading, failed } = Ont;
  const TABS = [['review', '검토 대상'], ['waiting', '승인 대기'], ['propose', '후보 등록'], ['scenarios', '시나리오 재검토'], ['decisions', '결정 이력'], ['actions', '작업 이력']];
  let tab = 'review';
  let relation = '';
  let word = '';
  let busy = false; // relations are being decided one after another
  let last = null; // what the last decision on several relations did: { system, action, ids, failed }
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
    const draw = () => load(list, '/relations/review?limit=500' + (relation ? '&relation=' + enc(relation) : ''), (r) => {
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
      const q = input('search', word, { placeholder: '시작, 끝, 파일로 찾기' });
      q.dataset.testid = 'on-review-q';
      const bar = el('div', 'ex-filters');
      bar.append(field('관계', f), field('찾기', q));
      list.appendChild(bar);
      const refresh = () => { // unless another tab was opened meanwhile
        if (!list.isConnected) return;
        draw();
        if (sel) show(sel);
      };
      if (last && last.system === system()) list.appendChild(outcome(refresh));
      const rows = r.relations;
      if (!rows.length) {
        list.appendChild(el('p', 'ex-empty', '확인할 관계가 없습니다.'));
        return;
      }
      const n = relation ? total.get(relation) || 0 : all;
      list.appendChild(el('p', 'ex-hint', '먼저 볼 순서: 변경이 닿는 관계 → 위험도 H 시나리오가 있는 흐름 → 지나는 흐름이 많은 관계' + (n > rows.length ? ' · 앞의 ' + rows.length + '건만 표시' : '')));
      const picked = new Set();
      const tools = el('div', 'on-bulk');
      const body = el('div');
      list.append(tools, body);
      const free = (x) => !x.waiting && (x.status === 'CANDIDATE' || x.status === 'REVIEW_REQUIRED');
      let shown = [];
      const all1 = input('checkbox');
      all1.dataset.testid = 'on-pick-all';
      const allLabel = el('label');
      const count = el('span', 'muted');
      count.setAttribute('aria-live', 'polite');
      const act = (action, cl) => {
        return button('일괄 ' + Ont.ACTION[action], cl, () => many(rows.filter((x) => picked.has(x.relationId)), action, count, tools, refresh), 'on-bulk-' + action.toLowerCase());
      };
      const acts = [act('CONFIRM', null), act('REJECT', 'btn-sec')];
      const marks = () => {
        const can = shown.filter(free);
        const on = can.filter((x) => picked.has(x.relationId)).length;
        all1.checked = !!on && on === can.length;
        all1.indeterminate = on > 0 && on < can.length;
        all1.disabled = !can.length || !r.decisionsEnabled;
        count.textContent = picked.size + '건 선택';
        acts.forEach((b) => { b.disabled = !picked.size || busy; });
      };
      all1.addEventListener('change', () => {
        shown.filter(free).forEach((x) => (all1.checked ? picked.add(x.relationId) : picked.delete(x.relationId)));
        body.querySelectorAll('input[data-id]').forEach((c) => { c.checked = picked.has(Number(c.dataset.id)); });
        marks();
      });
      allLabel.append(all1, ' 보이는 관계 모두 선택');
      tools.append(allLabel, count, ...acts);
      const pick = (x) => {
        const c = input('checkbox', null, { checked: picked.has(x.relationId), disabled: !free(x) || !r.decisionsEnabled });
        c.dataset.id = x.relationId;
        c.setAttribute('aria-label', x.sourceName + ' → ' + x.targetName + ' 선택');
        c.addEventListener('click', (e) => e.stopPropagation()); // the row opens the relation
        c.addEventListener('change', () => {
          if (c.checked) picked.add(x.relationId);
          else picked.delete(x.relationId);
          marks();
        });
        return c;
      };
      const fill = () => {
        const w = word.trim().toLowerCase();
        shown = rows.filter((x) => !w || [x.sourceName, x.source, x.targetName, x.target, x.file].some((v) => String(v || '').toLowerCase().includes(w)));
        picked.clear(); // only what is in view is decided
        body.textContent = '';
        marks();
        if (!shown.length) {
          body.appendChild(el('p', 'ex-empty', '찾는 관계가 없습니다.'));
          return;
        }
        body.appendChild(table(['선택', '관계', '시작', '끝', '상태', '흐름'], shown.map((x) => {
          const st = el('span');
          st.append(badge(Ont.STATUS, x.status));
          if (x.waiting) st.append(' ', badge(Ont.DECISION, 'REQUESTED'));
          if (x.conflict) st.append(' ', el('span', 'badge b-block', '분석과 다름'));
          if (x.onChangePath) st.append(' ', el('span', 'badge b-new', '변경 경로'));
          return [pick(x), Ont.rel(x.relation), named(x.sourceName, Ont.natural(x.source)), named(x.targetName, Ont.natural(x.target)), st, x.flows + (x.highRiskFlows ? ' (위험 H ' + x.highRiskFlows + ')' : '')];
        }), { testid: 'on-review', onClick: (i) => show(shown[i].relationId), selected: (i) => shown[i].relationId === sel }));
      };
      q.addEventListener('input', () => {
        word = q.value;
        fill();
      });
      fill();
    });
    if (sel) show(sel);
    else right.appendChild(el('p', 'ex-empty', '왼쪽에서 관계를 고르면 근거를 보고 확정하거나 기각할 수 있습니다.'));
    draw();
  }

  /** One decision with the same reason on each relation, as if each were decided by itself: its checks, approval and records stay. */
  async function many(rows, action, count, tools, draw) {
    if (busy || !rows.length || !Tg.needUser()) return;
    const sys = system();
    const name = Ont.ACTION[action];
    const body = el('div', 'on-panel');
    const kinds = new Map();
    rows.forEach((x) => kinds.set(x.relation, (kinds.get(x.relation) || 0) + 1));
    body.appendChild(el('p', null, '고른 관계 ' + rows.length + '건을 모두 ' + name + '합니다. (' + [...kinds].map(([k, n]) => Ont.rel(k) + ' ' + n).join(', ') + ')'));
    // the candidates of one call: as a rule one of them is right
    const calls = new Map();
    rows.filter((x) => x.relation === 'callsMethod').forEach((x) => {
      const k = [x.source, x.line, x.target.split('(')[0]].join('|');
      calls.set(k, (calls.get(k) || 0) + 1);
    });
    const doubled = [...calls.values()].filter((n) => n > 1).length;
    if (action === 'CONFIRM' && doubled) {
      body.appendChild(el('p', 'on-note', '같은 줄에서 이름이 같은 메서드를 부르는 후보를 둘 이상 함께 고른 곳이 ' + doubled + '곳 있습니다. 보통 하나만 맞으니 근거를 확인하세요.'));
    }
    const reached = rows.filter((x) => x.onChangePath).length;
    if (action === 'REJECT' && reached) body.appendChild(el('p', 'on-note', '변경이 닿는 관계 ' + reached + '건은 다른 사람이 승인해야 기각됩니다.'));
    const why = input('textarea', '', { placeholder: '판단한 이유 (필수). 고른 관계 모두에 같은 이유로 남습니다', maxLength: 1000, rows: 3 });
    why.dataset.testid = 'on-bulk-reason';
    body.appendChild(field('사유', why));
    const ok = await Tg.dialog('일괄 ' + name, body, [['취소', false], [rows.length + '건 ' + name, true, 'on-bulk-ok']], () => {
      if (why.value.trim()) return true;
      why.focus();
      why.placeholder = '사유를 입력하세요';
      return false;
    }, true);
    if (!ok) return;
    const reason = why.value.trim();
    await each(sys, rows.map((x) => ({ id: x.relationId, name: x.sourceName + ' → ' + x.targetName, version: x.version })), action, reason, count, tools);
    draw();
  }

  async function each(sys, items, action, reason, count, tools) {
    busy = true;
    tools.querySelectorAll('button, input').forEach((b) => { b.disabled = true; });
    const done = { system: sys, action, ids: [], waiting: 0, failed: [], left: 0 };
    try {
      for (let i = 0; i < items.length; i++) {
        const x = items[i];
        count.textContent = '처리하는 중… ' + (i + 1) + ' / ' + items.length;
        try {
          const version = x.version || (await Api.get(base(sys) + '/relations/' + x.id + '/evidence')).options.version;
          const r = await Api.post(base(sys) + '/relations/' + x.id + '/decision', { action, reason, version, requestId: Ont.requestId() });
          if (r.decisionStatus === 'REQUESTED') done.waiting++;
          else done.ids.push(x.id);
        } catch (e) {
          done.failed.push(x.name + ': ' + e.message);
          if (!(e.status >= 400 && e.status < 500)) { // the server is gone or broken: the others would fail too
            done.left = items.length - i - 1;
            break;
          }
        }
      }
    } finally {
      busy = false;
      last = done;
    }
  }

  /** What the last decision on several relations did, and undoing it. */
  function outcome(draw) {
    const done = last;
    const b = el('div', done.failed.length ? 'on-note' : 'on-done');
    b.dataset.testid = 'on-bulk-result';
    b.setAttribute('role', 'status');
    const p = el('p', null, '일괄 ' + Ont.ACTION[done.action] + ': ' + done.ids.length + '건 처리' + (done.waiting ? ', ' + done.waiting + '건은 승인 대기' : '')
      + (done.failed.length ? ', ' + done.failed.length + '건 실패' : '') + (done.left ? ', ' + done.left + '건은 처리하지 않음' : ''));
    b.appendChild(p);
    if (done.failed.length) {
      const d = el('details');
      const ul = el('ul');
      done.failed.forEach((t) => ul.appendChild(el('li', null, t)));
      d.append(el('summary', null, '실패한 관계 보기'), ul);
      b.appendChild(d);
    }
    if (done.ids.length && done.action !== 'CANCEL') {
      b.appendChild(button('방금 처리한 ' + done.ids.length + '건 되돌리기', 'btn-sec', async () => {
        if (busy || !Tg.needUser()) return;
        if (!await Tg.dialog('되돌리기', el('p', null, '방금 ' + Ont.ACTION[done.action] + '한 ' + done.ids.length + '건의 결정을 취소하고 분석기가 준 상태로 되돌립니다. 결정 이력은 남습니다.'), [['닫기', false], ['되돌리기', true, 'on-bulk-undo-ok']])) return;
        await each(done.system, done.ids.map((id) => ({ id, name: '관계 ' + id })), 'CANCEL', '일괄 ' + Ont.ACTION[done.action] + ' 되돌리기', p, b);
        draw();
      }, 'on-bulk-undo'));
    }
    return b;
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
