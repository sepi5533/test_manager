/**
 * Step-5 defect management (step5_autotest_design_plan 5-A D1–D7, 11장): list with filters, detail with edit
 * (optimistic lock), state transitions 등록 → 조치중 → 조치완료 → 확인완료 / 결함아님, comments, history,
 * linked results and retest. Defects are registered from a FAIL / BLOCK result (테스트 실행·결과 화면).
 * Server text is inserted as text only.
 */
(() => {
  const { $, el, button, field, input, select, dt, badge } = Tg;
  const enc = encodeURIComponent;
  const ST = {
    OPEN: ['등록', 'b-stale'], IN_PROGRESS: ['조치중', 'b-draft'], RESOLVED: ['조치완료', 'b-new'], CLOSED: ['확인완료', 'b-confirmed'],
    REJECTED: ['결함아님', 'b-none'],
  };
  const SEV = { CRITICAL: ['치명', 'b-fail'], MAJOR: ['중대', 'b-block'], MINOR: ['경미', 'b-draft'], TRIVIAL: ['사소', 'b-none'] };
  const CAT = { APP: '애플리케이션', SPEC: '테스트 명세', ENV: '환경', DATA: '데이터' };
  const RES = { PASS: ['PASS', 'b-pass'], FAIL: ['FAIL', 'b-fail'], BLOCK: ['BLOCK', 'b-block'], WAITING: ['확인 대기', 'b-wait'],
    RUNNING: ['실행 중', 'b-run'], QUEUED: ['대기', 'b-none'] };
  const ACTION_LABEL = {
    IN_PROGRESS: '조치 시작', RESOLVED: '조치 완료', CLOSED: '확인 완료 (종료)', REJECTED: '결함 아님', OPEN: '다시 열기',
  };
  let sel = null;
  let filter = { status: 'OPEN,IN_PROGRESS,RESOLVED', q: '', severity: '' };

  const project = () => $('df-project').value;

  function setHash() {
    const h = new URLSearchParams();
    if (project()) h.set('project', project());
    if (sel) h.set('defect', sel);
    history.replaceState(null, '', '#' + h.toString());
  }

  function box(title, parent) {
    const b = el('div', 'ex-box');
    if (title) b.appendChild(el('h3', null, title));
    parent.appendChild(b);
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

  // ================================================================== layout

  let left;
  let right;

  function render() {
    const main = $('df-main');
    main.textContent = '';
    if (!project()) {
      box(null, main).appendChild(el('p', 'ex-empty', '프로젝트가 없습니다.'));
      return;
    }
    const grid = el('div', 'ex-grid');
    main.appendChild(grid);
    left = box('결함 목록', grid);
    right = box(null, grid);
    drawList();
    drawDetail();
  }

  async function drawList() {
    left.textContent = '';
    left.appendChild(el('h3', null, '결함 목록'));
    const f = el('div', 'ex-filters');
    const st = select([['OPEN,IN_PROGRESS,RESOLVED', '진행 중 (등록·조치중·조치완료)'], ['OPEN', '등록'], ['IN_PROGRESS', '조치중'], ['RESOLVED', '조치완료'],
      ['CLOSED', '확인완료'], ['REJECTED', '결함아님'], ['', '전체']], filter.status);
    st.dataset.testid = 'df-status';
    const sev = select([['', '전체'], ['CRITICAL', '치명'], ['MAJOR', '중대'], ['MINOR', '경미'], ['TRIVIAL', '사소']], filter.severity);
    const q = input('search', filter.q, { placeholder: '제목·결함 ID·TC' });
    f.append(field('상태', st), field('심각도', sev), field('검색', q));
    const go = () => {
      filter = { status: st.value, severity: sev.value, q: q.value.trim() };
      drawList();
    };
    [st, sev].forEach((x) => x.addEventListener('change', go));
    q.addEventListener('keydown', (e) => e.key === 'Enter' && go());
    left.appendChild(f);
    const wrap = el('div', 'ex-scroll');
    left.appendChild(wrap);
    const p = new URLSearchParams();
    Object.entries(filter).forEach(([k, v]) => v && p.set(k, v));
    if ($('df-run').value) p.set('analysisRunId', $('df-run').value);
    try {
      const d = await Api.get('/api/v1/projects/' + enc(project()) + '/defects?' + p.toString());
      const t = table(['결함 ID', '상태', '심각도', '제목', 'TC', '담당자', '수정일']);
      t.dataset.testid = 'df-list';
      for (const x of d.defects) {
        const tr = row(t, [x.defectId, badge(ST, x.status), badge(SEV, x.severity), x.defectTitle, x.tcName, x.assigneeId || '-', dt(x.modDt)],
          'click' + (x.defectId === sel ? ' sel' : ''));
        tr.addEventListener('click', () => {
          sel = x.defectId;
          setHash();
          drawList();
          drawDetail();
        });
      }
      if (!d.defects.length) wrap.appendChild(el('p', 'ex-empty', '결함이 없습니다. 테스트 실행·결과 화면의 FAIL·BLOCK 결과에서 [결함 등록]으로 만듭니다.'));
      else wrap.appendChild(t);
    } catch (e) {
      wrap.appendChild(el('p', 'tg-err', e.message));
    }
  }

  // ================================================================== detail

  async function drawDetail() {
    right.textContent = '';
    if (!sel) {
      right.appendChild(el('p', 'ex-empty', '결함을 선택하세요.'));
      return;
    }
    let d;
    try {
      d = await Api.get('/api/v1/defects/' + enc(sel));
    } catch (e) {
      right.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    const x = d.defect;
    const head = el('div', 'ex-head');
    head.append(el('h2', null, x.defectId), badge(ST, x.status), badge(SEV, x.severity));
    right.appendChild(head);
    right.appendChild(el('p', null, x.defectTitle));
    const meta = el('div', 'ex-meta');
    const m = (k, v) => {
      const s = el('div');
      s.append(el('span', null, k), v instanceof Node ? v : document.createTextNode(v == null || v === '' ? '-' : String(v)));
      meta.appendChild(s);
    };
    const tcLink = el('a', null, x.tcName);
    tcLink.href = 'result.html#project=' + enc(project()) + '&tab=results&q=' + enc(x.tcId);
    m('TC', tcLink);
    m('시나리오', x.scenarioName);
    m('분류', CAT[x.defectCategory] || x.defectCategory);
    m('우선순위', { H: '높음', M: '보통', L: '낮음' }[x.priority]);
    m('담당자', x.assigneeId);
    m('등록', x.defectManagerId + ' · ' + dt(x.regDt));
    m('조치완료', dt(x.resolvedAt));
    m('확인자', x.fixVerifierId);
    m('종료', dt(x.closedAt));
    if (x.duplicateOf) m('중복 대상', x.duplicateOf);
    right.appendChild(meta);

    // transitions
    const acts = el('div', 'ex-actions');
    for (const to of d.next) {
      const b = button(ACTION_LABEL[to] || to, to === 'REJECTED' || to === 'OPEN' ? 'btn-sec' : null, () => transition(x, to), 'df-to-' + to);
      acts.appendChild(b);
    }
    if (['IN_PROGRESS', 'RESOLVED'].includes(x.status)) acts.appendChild(button('재테스트 실행', 'btn-sec', () => retest(x), 'df-retest'));
    acts.appendChild(button('수정', 'btn-sec', () => edit(x), 'df-edit'));
    acts.appendChild(button('의견', 'btn-sec', () => comment(x), 'df-comment'));
    acts.appendChild(button('증빙 첨부', 'btn-sec', () => upload(x), 'df-upload'));
    right.appendChild(acts);
    if (x.status === 'RESOLVED') {
      right.appendChild(el('p', 'ex-hint', x.retestResultId
        ? '재테스트 PASS 결과 ' + x.retestResultId + ' 가 있습니다. 담당자가 아닌 사람이 [확인 완료]로 종료합니다.'
        : '[재테스트 실행]으로 TC를 다시 실행해 PASS가 나오면 [확인 완료]로 종료할 수 있습니다.'));
    }

    const sec = (title, text) => {
      if (!text) return;
      right.appendChild(el('h4', null, title));
      right.appendChild(el('pre', 'ex-pre', text));
    };
    sec('내용', x.defectDesc);
    sec('원인', x.causeDesc);
    sec('조치 내용', x.fixDesc);

    right.appendChild(el('h4', null, '연결된 테스트 결과'));
    const t = table(['관계', '결과', '판정', '수행자', '실행일', '요약']);
    t.classList.add('nw');
    for (const r of d.results) {
      const a = el('a', null, r.resultId);
      a.href = 'result.html#project=' + enc(project()) + '&tab=detail&result=' + enc(r.resultId);
      row(t, [{ ORIGIN: '최초', REPEAT: '재발', RETEST: '재테스트' }[r.relation] || r.relation, a, badge(RES, r.execStatus), r.executorId, dt(r.execDate),
        r.resultSummary || ''], r.validYn === 'N' ? 'invalid' : null);
    }
    right.appendChild(t);

    if (d.evidence.length) {
      right.appendChild(el('h4', null, '증빙'));
      for (const e of d.evidence) {
        const a = el('a', null, e.fileName);
        a.href = Api.base + '/api/v1/evidence/' + e.evidenceId;
        a.target = '_blank';
        const p = el('p');
        p.append(a, el('span', 'muted', ' ' + e.regId + ' · ' + dt(e.regDt)));
        right.appendChild(p);
      }
    }

    right.appendChild(el('h4', null, '이력'));
    const ul = el('ul', 'ex-hist');
    ul.dataset.testid = 'df-history';
    for (const h of d.history) {
      const li = el('li');
      li.appendChild(el('b', null, dt(h.actedAt) + ' ' + h.actorId));
      const label = h.action === 'TRANSITION' ? (ST[h.fromStatus] || [h.fromStatus])[0] + ' → ' + (ST[h.toStatus] || [h.toStatus])[0]
        : { CREATE: '등록', COMMENT: '의견', EDIT: '수정' }[h.action] || h.action;
      li.appendChild(document.createTextNode(label + (h.commentText ? ' — ' + h.commentText : '')));
      if (h.changedFieldsJson) {
        try {
          const ch = JSON.parse(h.changedFieldsJson);
          li.appendChild(el('div', 'muted', Object.entries(ch).map(([k, v]) => k + ': ' + String(v.from).slice(0, 40) + ' → ' + String(v.to).slice(0, 40)).join(' · ')));
        } catch (e) {
          // ignore
        }
      }
      ul.appendChild(li);
    }
    right.appendChild(ul);
  }

  // ================================================================== actions

  async function transition(x, to) {
    if (!Tg.needUser()) return;
    const body = el('div', 'ex-form');
    const cmt = input('textarea', '', { placeholder: { REJECTED: '결함이 아닌 사유 (필수)', IN_PROGRESS: x.status === 'RESOLVED' ? '재조치 사유 (필수)' : '의견' }[to] || '의견' });
    let fix;
    let asg;
    let dup;
    let retest;
    const full = (lbl, i) => {
      const f = field(lbl, i);
      f.classList.add('full');
      return f;
    };
    if (to === 'RESOLVED') {
      fix = input('textarea', x.fixDesc || '', { placeholder: '조치 내용 (필수)' });
      body.appendChild(full('조치 내용', fix));
    }
    if (to === 'IN_PROGRESS') {
      asg = input('text', x.assigneeId || Api.user(), { placeholder: '조치 담당자' });
      body.appendChild(field('담당자', asg));
    }
    if (to === 'REJECTED') {
      dup = input('text', '', { placeholder: '중복이면 원 결함 ID' });
      body.appendChild(field('중복 대상 (선택)', dup));
    }
    if (to === 'CLOSED') {
      retest = input('text', x.retestResultId || '', { placeholder: 'R…' });
      body.appendChild(field('재테스트 PASS 결과 ID', retest));
    }
    body.appendChild(full('의견', cmt));
    const ok = await Tg.dialog(ACTION_LABEL[to] || to, body, [['확인', true, 'df-to-ok'], ['취소', false]], () => {
      if (to === 'REJECTED' && !cmt.value.trim()) return (cmt.focus(), false);
      if (to === 'RESOLVED' && !fix.value.trim()) return (fix.focus(), false);
      return true;
    }, true);
    if (!ok) return;
    try {
      await Api.post('/api/v1/defects/' + enc(x.defectId) + '/transition', {
        to, comment: cmt.value.trim() || null, lockVersion: x.lockVersion, fix: fix ? fix.value.trim() : undefined,
        assignee: asg ? asg.value.trim() : undefined, duplicateOf: dup && dup.value.trim() ? dup.value.trim() : undefined,
        retestResultId: retest && retest.value.trim() ? retest.value.trim() : undefined,
      });
      drawList();
      drawDetail();
    } catch (e) {
      Tg.showError(e, '상태 변경 실패');
    }
  }

  async function edit(x) {
    if (!Tg.needUser()) return;
    const body = el('div', 'ex-form');
    const title = input('text', x.defectTitle, { maxLength: 300 });
    const sev = select([['CRITICAL', '치명'], ['MAJOR', '중대'], ['MINOR', '경미'], ['TRIVIAL', '사소']], x.severity);
    const pri = select([['H', '높음'], ['M', '보통'], ['L', '낮음']], x.priority);
    const cat = select([['', '미분류'], ['APP', '애플리케이션'], ['SPEC', '테스트 명세'], ['ENV', '환경'], ['DATA', '데이터']], x.defectCategory || '');
    const asg = input('text', x.assigneeId || '');
    const desc = input('textarea', x.defectDesc || '');
    const cause = input('textarea', x.causeDesc || '');
    const fix = input('textarea', x.fixDesc || '');
    const full = (lbl, i) => {
      const f = field(lbl, i);
      f.classList.add('full');
      return f;
    };
    body.append(full('제목', title), field('심각도', sev), field('우선순위', pri), field('분류', cat), field('담당자', asg), full('내용', desc),
      full('원인', cause), full('조치 내용', fix));
    const ok = await Tg.dialog('결함 수정 — ' + x.defectId, body, [['저장', true, 'df-edit-ok'], ['취소', false]],
      () => !!title.value.trim() && !!desc.value.trim(), true);
    if (!ok) return;
    try {
      await Api.put('/api/v1/defects/' + enc(x.defectId), {
        lockVersion: x.lockVersion, title: title.value.trim(), severity: sev.value, priority: pri.value, category: cat.value || null,
        assignee: asg.value.trim() || null, desc: desc.value.trim(), cause: cause.value.trim() || null, fix: fix.value.trim() || null,
      });
      drawList();
      drawDetail();
    } catch (e) {
      Tg.showError(e, '저장 실패');
    }
  }

  async function comment(x) {
    if (!Tg.needUser()) return;
    const t = input('textarea', '', { placeholder: '의견' });
    if (!(await Tg.dialog('의견 남기기', t, [['등록', true], ['취소', false]], () => !!t.value.trim()))) return;
    try {
      await Api.post('/api/v1/defects/' + enc(x.defectId) + '/comments', { comment: t.value.trim() });
      drawDetail();
    } catch (e) {
      Tg.showError(e);
    }
  }

  async function retest(x) {
    if (!Tg.needUser()) return;
    const body = el('div', 'ex-form');
    const envSel = select([['', '최초 결과와 같은 환경']], '');
    const mode = select([['', '최초 결과와 같은 방법'], ['AUTO', '자동'], ['ASSIST', '보조'], ['MANUAL', '수동']], '');
    try {
      const envs = await Api.get('/api/v1/projects/' + enc(project()) + '/test-envs');
      envs.envs.forEach((e) => envSel.appendChild(Object.assign(el('option', null, e.envName + ' · ' + e.baseUrl), { value: e.envId })));
    } catch (e) {
      // default only
    }
    body.append(el('p', 'full muted', 'TC ' + x.tcId + ' 를 다시 실행하고 결과를 이 결함의 재테스트로 연결합니다.'), field('환경', envSel), field('방법', mode));
    if (!(await Tg.dialog('재테스트 실행', body, [['실행', true, 'df-retest-ok'], ['취소', false]]))) return;
    try {
      const run = await Api.post('/api/v1/defects/' + enc(x.defectId) + '/retest', {
        envId: envSel.value || undefined, mode: mode.value || undefined,
      });
      location.href = 'result.html#project=' + enc(project()) + '&tab=runs&run=' + run.execRunId;
    } catch (e) {
      Tg.showError(e, '재테스트 실패');
    }
  }

  function upload(x) {
    if (!Tg.needUser()) return;
    const f = el('input');
    f.type = 'file';
    f.addEventListener('change', async () => {
      if (!f.files.length) return;
      const fd = new FormData();
      fd.append('file', f.files[0]);
      try {
        await Api.upload('/api/v1/defects/' + enc(x.defectId) + '/evidence', fd);
        drawDetail();
      } catch (e) {
        Tg.showError(e, '첨부 실패');
      }
    });
    f.click();
  }

  // ================================================================== init

  async function init() {
    const h = new URLSearchParams(location.hash.slice(1));
    sel = h.get('defect');
    if (sel) filter.status = '';
    $('df-user').textContent = Api.user() ? '사용자: ' + Api.user() : '사용자 ID 미설정 (변경 시 입력)';
    const refresh = () => {
      sel = null;
      setHash();
      render();
    };
    await Tg.fillProjects($('df-project'), async () => {
      await Tg.fillRuns($('df-run'), project(), refresh);
      refresh();
    });
    // a linked defect (#defect=) opens even when it belongs to another RUN: show every RUN then
    await Tg.fillRuns($('df-run'), project(), refresh, sel ? '' : null);
    render();
  }

  init();
})();
