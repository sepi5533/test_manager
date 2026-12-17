/**
 * Step-3 process editor screen (step3_human_loop_design_plan 6장, 8장): loads the editor model, takes
 * the edit lock (heartbeat, release on close), wires grid ↔ model ↔ diagram, toolbar commands, detail
 * panel, draft save (manual, Ctrl+S, autosave), validation, confirm dialog, edit / rebase / discard,
 * and the local backup (8.6). Hash URL: #flow={flowId}&depth=4&phase=&sel=
 */
(() => {
  const $ = (id) => document.getElementById(id);
  const el = (tag, cls, text) => {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    return e;
  };
  const clientId = (sessionStorage.getItem('uf-client') || (() => {
    const id = 'c' + Math.random().toString(36).slice(2, 12);
    sessionStorage.setItem('uf-client', id);
    return id;
  })());
  const params = new URLSearchParams(location.hash.slice(1));
  const flowId = Number(params.get('flow'));

  let data = null; // editor model API response
  let model = null;
  let grid = null;
  let diagram = null;
  let editable = false;
  let lockTimer = null;
  let autosaveTimer = null;
  let lastSaved = null;
  let saving = false;
  let detailTab = 'basic';
  let lastValidation = null;

  // ================================================================== bootstrap

  if (!flowId) {
    document.querySelector('main').textContent = '흐름 ID가 없음 (#flow={flowId})';
    return;
  }
  Api.ensureUser();
  $('uf-versions-link').href = 'flow-versions.html#flow=' + flowId;
  initSplitters();
  load();

  async function load(keepSelection) {
    try {
      data = await Api.get('/api/v1/flows/' + flowId + '/user-flow');
    } catch (e) {
      document.querySelector('main').textContent = '흐름을 불러오지 못함: ' + e.message;
      return;
    }
    stopTimers();
    model = FlowModel.create(data);
    model.setConfig(data.config);
    editable = false;
    renderHeader();
    buildGrid();
    buildDiagram();
    wireModel();
    if (!data.readOnly && !data.tooLarge && (data.source === 'INITIAL' || data.source === 'DRAFT')) await takeLock();
    else setEditable(false);
    if (editable) offerBackup();
    const sel = keepSelection != null ? keepSelection : Number(params.get('sel')) || null;
    if (sel && model.row(sel)) grid.select(sel);
    updateStatus();
    renderBanners();
  }

  function stopTimers() {
    clearInterval(lockTimer);
    clearInterval(autosaveTimer);
    lockTimer = null;
    autosaveTimer = null;
  }

  // ================================================================== header, banners, status

  function renderHeader() {
    const f = data.flow;
    $('uf-flow-id').textContent = '#' + f.flowId;
    $('uf-entry').textContent = [f.entryType, f.httpMethod, f.url].filter(Boolean).join(' ');
    $('uf-entry').title = f.flowKey || '';
    $('uf-title').textContent = model.state.flow.title || '';
    $('uf-summary').textContent = model.state.flow.summary || '';
    const b = $('uf-badges');
    b.textContent = '';
    const add = (t, c, title) => {
      const s = el('span', 'badge ' + c, t);
      if (title) s.title = title;
      b.appendChild(s);
      b.appendChild(document.createTextNode(' '));
    };
    if (data.latestConfirmed) add('확정 v' + data.latestConfirmed.versionNo, 'b-confirmed', (data.latestConfirmed.confirmedBy || '') + ' · ' + (data.latestConfirmed.confirmedAt || ''));
    if (data.source === 'DRAFT') add('편집 중', 'b-draft', data.draft ? data.draft.originKind + ' · ' + (data.draft.modId || '') : '');
    if (data.source === 'INITIAL') add('미확정 (초안)', 'b-none');
    if (data.stale) add('RAW 갱신됨', 'b-stale', '확정본 이후 분석 결과(RAW)의 구조가 바뀜');
    if (data.aiUpdated) add('AI 갱신', 'b-ai', '확정본 이후 AI 결과만 바뀜');
    if (data.rebaseRecommended) add('기준 RAW 변경', 'b-stale', '임시저장본의 기준 RAW가 현재와 다름');
    document.title = '#' + f.flowId + ' ' + (model.state.flow.title || '') + ' - 프로세스 편집기';
  }

  function banner(cls, text, actions) {
    const d = el('div', 'uf-banner ' + cls);
    d.appendChild(el('span', null, text));
    for (const [label, fn, testid] of actions || []) {
      const btn = el('button', 'btn-sec btn-sm', label);
      btn.type = 'button';
      if (testid) btn.dataset.testid = testid;
      btn.addEventListener('click', fn);
      d.appendChild(btn);
    }
    $('uf-banners').appendChild(d);
  }

  function renderBanners() {
    $('uf-banners').textContent = '';
    if (data.tooLarge) banner('warn', '단계 수가 편집 상한(' + data.config.maxSteps + ')을 넘어 읽기 전용입니다. 구간 필터로 확인하세요.');
    if (data.stale) {
      const d = data.rawDiff || {};
      banner('err', 'RAW 갱신됨 — 확정본 이후 분석 결과가 바뀜 (추가 ' + (d.added || 0) + ' · 삭제 ' + (d.removed || 0) + ' · 변경 ' + (d.modified || 0) + '). 재기준화로 보정을 이어받으세요.',
        [['차이 보기', showRawDiff, 'uf-banner-diff'], ['재기준화', () => rebase(false), 'uf-banner-rebase']]);
    } else if (data.aiUpdated) {
      banner('info', 'AI 갱신 — 구조는 같고 AI 결과만 바뀜(◆ 표시 단계). 수정으로 임시저장본을 만들어 단계별로 AI 값을 적용할 수 있습니다.', [['수정', edit, 'uf-banner-edit']]);
    }
    if (data.rebaseRecommended) {
      banner('warn', '임시저장본의 기준 RAW가 현재 RAW와 다름 — 확정하려면 재기준화가 필요합니다(HITL-004).', [['재기준화(교체)', () => rebase(true), 'uf-banner-rebase-replace']]);
    }
    const rep = data.draft && data.draft.rebaseReport;
    if (rep && data.source === 'DRAFT') {
      banner('info', '재기준화 결과 — 추가 ' + rep.added.length + ' · 삭제 ' + rep.removed.length + ' · 변경 ' + rep.modified.length +
        ' · AI 반영 ' + rep.aiApplied.length + (rep.verifyLost ? ' · 검증 포인트 소멸 ' + rep.verifyLost : '') + '. NEW·변경 단계를 판단한 뒤 확정하세요.',
        [['보고서', () => showReport(rep), 'uf-banner-report']]);
    }
    if (!editable && data.lockError) {
      const e = data.lockError;
      const noUser = !Api.user();
      banner('err', '편집 잠금을 얻지 못해 읽기 전용으로 엽니다 — ' + (noUser ? '사용자 ID가 없습니다(X-User).' : (e.message || '알 수 없는 오류'))
        + (e.status ? ' [HTTP ' + e.status + (e.code ? ' ' + e.code : '') + ']' : ''),
        [[noUser ? '사용자 ID 입력' : '다시 시도', () => { if (noUser && !Api.ensureUser()) return; load(); }, 'uf-banner-lock-retry']]);
    }
    const lock = data.lock;
    if (!editable && lock && !lock.mine && (data.source === 'INITIAL' || data.source === 'DRAFT')) {
      banner('warn', lock.lockedBy + ' 님이 편집 중입니다 (만료 ' + String(lock.expiresAt).replace('T', ' ') + '). 읽기 전용으로 엽니다.', [['다시 시도', () => load(), 'uf-banner-retry']]);
    }
  }

  function updateStatus() {
    if (!model) return;
    const c = model.counts();
    lastValidation = c.validation;
    const s = $('uf-status');
    s.textContent = '';
    if (lastSaved) s.appendChild(document.createTextNode('저장 ' + lastSaved + ' · '));
    if (model.state.dirty && editable) s.appendChild(document.createTextNode('미저장 변경 · '));
    s.appendChild(document.createTextNode('포함 ' + c.included + ' · 제외 ' + c.excluded + ' · 검증 ' + c.verify + ' · 검토 필요 ' + c.review + ' · '));
    const e = el('b', c.errors ? 'err' : null, '오류 ' + c.errors);
    e.style.cursor = 'pointer';
    e.addEventListener('click', () => showValidation(c.validation, '클라이언트 검증'));
    s.appendChild(e);
    s.appendChild(document.createTextNode(' · '));
    const w = el('b', c.warnings ? 'warn' : null, '경고 ' + c.warnings);
    w.style.cursor = 'pointer';
    w.addEventListener('click', () => showValidation(c.validation, '클라이언트 검증'));
    s.appendChild(w);
    $('t-undo').disabled = !model.canUndo();
    $('t-redo').disabled = !model.canRedo();
  }

  // ================================================================== lock (8.5)

  async function takeLock() {
    try {
      data.lock = await Api.post('/api/v1/flows/' + flowId + '/user-flow/lock', { clientId });
      setEditable(true);
      lockTimer = setInterval(async () => {
        try {
          data.lock = await Api.put('/api/v1/flows/' + flowId + '/user-flow/lock', { clientId });
          renderLock();
        } catch (e) {
          if (e.code === 'HITL-002') {
            setEditable(false);
            data.lock = { lockedBy: e.data.lockedBy, expiresAt: e.data.expiresAt, mine: false };
            renderBanners();
            alert('편집 잠금을 잃었습니다 (' + (e.data.lockedBy || '-') + '). 읽기 전용으로 전환합니다. 변경은 로컬 백업에 남아 있습니다.');
          }
        }
      }, 60000);
      const sec = (data.config && data.config.autosaveSeconds) || 60;
      autosaveTimer = setInterval(() => {
        if (model.state.dirty && editable && !saving) save(true);
      }, sec * 1000);
    } catch (e) {
      if (e.code === 'HITL-002') data.lock = { lockedBy: e.data.lockedBy, expiresAt: e.data.expiresAt, mine: false };
      else data.lockError = e; // any other failure must not leave the page silently read-only
      setEditable(false);
    }
    renderLock();
  }

  function renderLock() {
    const l = data.lock;
    $('uf-lock').textContent = l ? '편집: ' + l.lockedBy + (l.mine ? ' (나)' : '') : '';
  }

  window.addEventListener('pagehide', () => {
    if (editable) Api.del('/api/v1/flows/' + flowId + '/user-flow/lock', { keepalive: true }).catch(() => {});
  });
  window.addEventListener('beforeunload', (e) => {
    if (editable && model && model.state.dirty) {
      backup();
      e.preventDefault();
      e.returnValue = '';
    }
  });

  function setEditable(v) {
    editable = v;
    model.setReadOnly(!v);
    grid.setReadOnly(!v);
    document.querySelectorAll('.edit-only').forEach((n) => n.classList.toggle('hidden', !v));
    const canView = !v && data.source === 'CONFIRMED';
    document.querySelectorAll('.view-only').forEach((n) => n.classList.toggle('hidden', !canView));
    $('t-edit').classList.toggle('hidden', !canView || data.stale);
    $('t-rebase').classList.toggle('hidden', !canView || !data.stale);
    $('t-diff').classList.toggle('hidden', !canView || !data.stale);
    $('t-discard').classList.toggle('hidden', !v || data.source !== 'DRAFT');
    renderLock();
  }

  // ================================================================== grid + diagram

  function buildGrid() {
    if (grid) grid.destroy();
    const old = $('uf-grid');
    const fresh = el('div');
    fresh.id = 'uf-grid';
    fresh.dataset.testid = 'uf-grid';
    old.replaceWith(fresh);
    grid = FlowGrid.create('#uf-grid', model, {
      onSelect(originSeq) {
        renderDetail(originSeq);
        if (diagram) diagram.highlight(originSeq);
        params.set('sel', originSeq);
        writeHash();
      },
      onExcludeRequest: (seqs, tree) => excludeDialog(seqs, tree),
    });
    grid.setShowExcluded($('t-show-excluded').checked);
  }

  function buildDiagram() {
    const cfg = data.config || {};
    const depth = params.get('depth') || String(cfg.mermaidMaxDepth || 4);
    $('d-depth').value = [...$('d-depth').options].some((o) => o.value === depth) ? depth : '4';
    fillPhaseFilter();
    diagram = FlowDiagram.create({
      model,
      view: $('uf-diagram'),
      error: $('uf-diagram-error'),
      tabs: $('uf-parts'),
      maxDepth: Number($('d-depth').value),
      maxSteps: cfg.mermaidMaxSteps || 150,
      debounceMs: cfg.renderDebounceMs || 300,
      onPick: (originSeq) => grid.select(originSeq),
    });
    const ph = params.get('phase');
    if (ph && [...$('d-phase').options].some((o) => o.value === ph)) {
      $('d-phase').value = ph;
      diagram.setOptions({ onlyPhase: Number(ph) });
    } else if (model.rows().length > 2000 && model.phases().length) {
      $('d-phase').value = String(model.phases()[0].no);
      diagram.setOptions({ onlyPhase: model.phases()[0].no });
    } else diagram.renderNow();
  }

  function fillPhaseFilter() {
    const sel = $('d-phase');
    const cur = sel.value;
    sel.textContent = '';
    sel.appendChild(Object.assign(el('option', null, '전체'), { value: '' }));
    for (const p of model.phases()) sel.appendChild(Object.assign(el('option', null, p.no + '. ' + p.name), { value: String(p.no) }));
    if ([...sel.options].some((o) => o.value === cur)) sel.value = cur;
  }

  function wireModel() {
    model.on('change', () => {
      diagram.schedule();
      fillPhaseFilter();
      updateStatus();
      renderHeader();
      if (grid.selected() != null) renderDetail(grid.selected());
      backup();
    });
  }

  $('d-depth').addEventListener('change', () => {
    diagram.setOptions({ maxDepth: Number($('d-depth').value) });
    params.set('depth', $('d-depth').value);
    writeHash();
  });
  $('d-phase').addEventListener('change', () => {
    const v = $('d-phase').value;
    diagram.setOptions({ onlyPhase: v ? Number(v) : null });
    if (v) params.set('phase', v);
    else params.delete('phase');
    writeHash();
  });
  $('d-zoom-in').addEventListener('click', () => diagram.zoom(1.2));
  $('d-zoom-out').addEventListener('click', () => diagram.zoom(1 / 1.2));
  $('d-fit').addEventListener('click', () => diagram.fit());
  $('d-svg').addEventListener('click', () => diagram.exportSvg('flow-' + flowId + '.svg'));
  $('d-copy').addEventListener('click', () => {
    navigator.clipboard.writeText(diagram.script()).then(() => toast('Mermaid 스크립트를 복사했습니다'), () => prompt('스크립트', diagram.script()));
  });

  function writeHash() {
    history.replaceState(null, '', '#' + params.toString());
  }

  // ================================================================== toolbar

  $('t-undo').addEventListener('click', () => model.undo());
  $('t-redo').addEventListener('click', () => model.redo());
  $('t-exclude').addEventListener('click', () => excludeDialog(grid.selectedSeqs(), false));
  $('t-exclude-tree').addEventListener('click', () => excludeDialog(grid.selectedSeqs(), true));
  $('t-show-excluded').addEventListener('change', () => grid.setShowExcluded($('t-show-excluded').checked));
  $('t-phase').addEventListener('click', phaseDialog);
  $('t-phases').addEventListener('click', phasesDialog);
  $('t-accept').addEventListener('click', () => {
    const seqs = grid.selectedSeqs();
    const target = seqs.length ? seqs : model.rows().map((r) => r.originSeq);
    if (!model.acceptSuggestions(target)) toast('수락할 제안(AI 제안 Y)이 없습니다');
  });
  $('t-header').addEventListener('click', headerDialog);
  $('t-save').addEventListener('click', () => save(false));
  $('t-validate').addEventListener('click', validateServer);
  $('t-confirm').addEventListener('click', confirmFlow);
  $('t-discard').addEventListener('click', discard);
  $('t-edit').addEventListener('click', edit);
  $('t-rebase').addEventListener('click', () => rebase(false));
  $('t-diff').addEventListener('click', showRawDiff);
  $('t-columns').addEventListener('change', () => {
    if ($('t-columns').value) grid.toggleColumn($('t-columns').value);
    $('t-columns').value = '';
  });
  $('uf-help').addEventListener('click', helpDialog);
  $('uf-reannotate').addEventListener('click', reannotate);

  /**
   * Re-annotates this flow only (POST /flows/{id}/ai/annotate) and polls the RUN's AI job. The new AI
   * result reaches the editor as RAW (badge "AI 갱신"); a dirty draft is never reloaded over.
   */
  async function reannotate() {
    const btn = $('uf-reannotate');
    if (!confirm('이 흐름을 AI로 다시 해석합니다. 화면 분석 결과(메뉴·화면·이벤트)가 있으면 함께 반영합니다. 계속할까요?')) return;
    btn.disabled = true;
    try {
      const res = await Api.post('/api/v1/flows/' + flowId + '/ai/annotate', {});
      const runId = res.runId;
      for (;;) {
        await new Promise((r) => setTimeout(r, 3000));
        const s = await Api.get('/api/v1/runs/' + runId + '/ai/status');
        const j = s.job || {};
        btn.textContent = 'AI 재해석 (' + (j.state || '-') + ')';
        if (j.state === 'DONE' || j.state === 'FAILED') {
          toast(j.state === 'DONE' ? 'AI 재해석을 마쳤습니다' : 'AI 재해석 실패: ' + (j.message || ''));
          break;
        }
      }
      if (!(editable && model && model.state.dirty)) await load(true);
      else toast('미저장 변경이 있어 다시 불러오지 않았습니다. 저장 후 새로고침하면 AI 결과가 보입니다');
    } catch (e) {
      toast('AI 재해석 요청 실패: ' + e.message);
    } finally {
      btn.disabled = false;
      btn.textContent = 'AI 재해석';
    }
  }

  document.addEventListener('keydown', (e) => {
    const inField = e.target.closest && e.target.closest('input, textarea, select, .tabulator-editing');
    if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 's') {
      e.preventDefault();
      if (editable) save(false);
    } else if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'z' && !inField) {
      e.preventDefault();
      if (editable) model.undo();
    } else if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === 'y' && !inField) {
      e.preventDefault();
      if (editable) model.redo();
    }
  });

  // ================================================================== save / validate / confirm (8.2~8.4)

  async function save(auto) {
    if (!editable || saving) return true;
    const local = model.validate({ mode: 'DRAFT' });
    if (local.errors.length && !auto) {
      showValidation(local, '임시저장 형식 오류');
      return false;
    }
    saving = true;
    try {
      const res = await Api.put('/api/v1/flows/' + flowId + '/user-flow/draft', model.payload({ clientId }));
      model.saved(res.lockVersion, res.uflowId);
      data.source = 'DRAFT';
      data.uflowId = res.uflowId;
      lastSaved = new Date().toTimeString().slice(0, 5) + (auto ? ' (자동)' : '');
      backup();
      setEditable(true);
      updateStatus();
      return true;
    } catch (e) {
      handleWriteError(e, auto ? '자동저장 실패 — 다음 주기에 재시도합니다' : '임시저장 실패');
      return false;
    } finally {
      saving = false;
    }
  }

  async function validateServer() {
    if (model.state.dirty && !(await save(false))) return null;
    try {
      const v = await Api.post('/api/v1/flows/' + flowId + '/user-flow/validate');
      showValidation(v, '서버 검증 결과');
      return v;
    } catch (e) {
      handleWriteError(e, '검증 실패');
      return null;
    }
  }

  async function confirmFlow() {
    if (model.state.dirty && !(await save(false))) return;
    let v;
    try {
      v = await Api.post('/api/v1/flows/' + flowId + '/user-flow/validate');
    } catch (e) {
      handleWriteError(e, '검증 실패');
      return;
    }
    if (v.errors.length) {
      showValidation(v, '확정할 수 없습니다 — 오류를 먼저 해결하세요');
      return;
    }
    const c = model.counts();
    const body = el('div');
    const dl = el('dl', 'status-list');
    const kv = (k, val) => {
      dl.appendChild(el('dt', null, k));
      dl.appendChild(el('dd', null, String(val)));
    };
    kv('포함 / 제외', c.included + ' / ' + c.excluded);
    const readOnly = !c.verify && !model.rows().some((r) => !r.excluded && FlowModel.verifiable(r));
    kv('검증 포인트', readOnly ? '없음 — 조회·화면 열기 흐름 (DB 변경·대외 연계 단계가 없어 DB 검증 대상 없음)' : c.verify);
    kv('수정한 단계', c.edited);
    if (data.latestConfirmed) kv('대체될 확정본', 'v' + data.latestConfirmed.versionNo);
    const rep = data.draft && data.draft.rebaseReport;
    if (rep && rep.verifyLost) kv('검증 포인트 소멸', rep.verifyLost + '개 (재기준화 보고서 확인)');
    body.appendChild(dl);
    let ack = null;
    if (v.warnings.length) {
      body.appendChild(el('p', null, '경고 ' + v.warnings.length + '건'));
      body.appendChild(issueList(v.warnings));
      const lab = el('label');
      ack = el('input');
      ack.type = 'checkbox';
      ack.dataset.testid = 'uf-confirm-ack';
      lab.appendChild(ack);
      lab.appendChild(document.createTextNode(' 경고 내용을 확인했습니다'));
      body.appendChild(lab);
    }
    body.appendChild(el('p', 'muted', '확정 메모 (선택, 1000자 이하)'));
    const memo = el('textarea');
    memo.maxLength = 1000;
    memo.rows = 3;
    memo.dataset.testid = 'uf-confirm-memo';
    body.appendChild(memo);
    const ok = await dialog('확정', body, [['취소', false], ['확정', true, 'uf-confirm-ok']], () => !ack || ack.checked || (alert('경고 확인에 체크하세요'), false));
    if (!ok) return;
    try {
      const res = await Api.post('/api/v1/flows/' + flowId + '/user-flow/confirm', {
        lockVersion: model.state.lockVersion,
        memo: memo.value || null,
        acknowledgeWarnings: !!(ack && ack.checked),
      });
      clearBackup();
      model.state.dirty = false;
      editable = false;
      toast('확정했습니다: v' + res.versionNo + (res.supersededUflowId ? ' (이전 확정본 대체)' : ''));
      await load();
    } catch (e) {
      handleWriteError(e, '확정 실패');
    }
  }

  async function discard() {
    if (!confirm('임시저장본을 폐기합니다. 확정본(있으면)으로 돌아갑니다. 계속할까요?')) return;
    try {
      await Api.del('/api/v1/flows/' + flowId + '/user-flow/draft');
      clearBackup();
      model.state.dirty = false;
      await Api.del('/api/v1/flows/' + flowId + '/user-flow/lock').catch(() => {});
      await load();
    } catch (e) {
      handleWriteError(e, '폐기 실패');
    }
  }

  async function edit() {
    try {
      await Api.post('/api/v1/flows/' + flowId + '/user-flow/edit', { clientId });
      await load();
    } catch (e) {
      handleWriteError(e, '수정 시작 실패');
    }
  }

  async function rebase(replace) {
    if (replace && !confirm('현재 임시저장본을 새 RAW 기준으로 다시 만듭니다. 계속할까요?')) return;
    try {
      const res = await Api.post('/api/v1/flows/' + flowId + '/user-flow/rebase' + (replace ? '?replaceDraft=true' : ''), { clientId });
      clearBackup();
      await load();
      showReport(res.report);
    } catch (e) {
      if (e.code === 'HITL-006' && !replace) {
        if (confirm('이미 임시저장본이 있습니다. 교체하여 재기준화할까요?')) return rebase(true);
        return;
      }
      handleWriteError(e, '재기준화 실패');
    }
  }

  function handleWriteError(e, title) {
    const code = e.code;
    if (code === 'HITL-001') return showValidation({ errors: e.data.errors || [], warnings: e.data.warnings || [] }, title + ' — 검증 오류');
    if (code === 'HITL-005') return showValidation({ errors: [], warnings: e.data.warnings || [] }, '경고 확인 필요');
    if (code === 'HITL-002') {
      setEditable(false);
      data.lock = { lockedBy: e.data && e.data.lockedBy, expiresAt: e.data && e.data.expiresAt, mine: false };
      renderBanners();
      return alert(title + ': 편집 잠금이 없습니다' + (e.data && e.data.lockedBy ? ' (' + e.data.lockedBy + ' 님이 편집 중)' : '') + '. 변경은 로컬 백업에 남아 있습니다.');
    }
    if (code === 'HITL-003') {
      const body = el('div');
      body.appendChild(el('p', null, '다른 사용자의 변경이 있습니다 (LOCK_VERSION 불일치). 서버 상태를 다시 불러오거나, 내 변경을 파일로 내보낼 수 있습니다.'));
      return dialog(title, body, [['내 변경 내보내기', 'export'], ['다시 불러오기', 'reload']]).then((r) => {
        if (r === 'export') exportLocal();
        if (r === 'reload') load();
      });
    }
    if (code === 'HITL-004') {
      return dialog(title, el('p', null, '기준 RAW가 바뀌었습니다. 재기준화 후 다시 확정하세요.'), [['닫기', false], ['재기준화', true]]).then((r) => r && rebase(true));
    }
    toast(title + ': ' + e.message, true);
    updateStatus();
  }

  function exportLocal() {
    const blob = new Blob([JSON.stringify(model.payload({ flowId, exportedAt: new Date().toISOString() }), null, 2)], { type: 'application/json' });
    const a = el('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'user-flow-' + flowId + '.json';
    a.click();
  }

  // ================================================================== local backup (8.6)

  const backupKey = () => 'uf-backup:' + data.flow.flowKeyHash;

  function backup() {
    if (!editable || !model) return;
    try {
      const idx = JSON.parse(localStorage.getItem('uf-backup-index') || '[]').filter((k) => k !== backupKey());
      idx.unshift(backupKey());
      while (idx.length > 3) localStorage.removeItem(idx.pop());
      localStorage.setItem('uf-backup-index', JSON.stringify(idx));
      localStorage.setItem(backupKey(), JSON.stringify({ lockVersion: model.state.lockVersion, dirty: model.state.dirty, at: Date.now(), payload: model.payload() }));
    } catch (e) {
      /* quota: ignore */
    }
  }

  function clearBackup() {
    if (data) localStorage.removeItem(backupKey());
  }

  function offerBackup() {
    let b;
    try {
      b = JSON.parse(localStorage.getItem(backupKey()) || 'null');
    } catch (e) {
      b = null;
    }
    if (!b || !b.dirty || b.lockVersion !== model.state.lockVersion) return;
    if (confirm('저장하지 않은 로컬 백업이 있습니다 (' + new Date(b.at).toLocaleString() + '). 복원할까요?')) model.load(b.payload);
    else clearBackup();
  }

  // ================================================================== dialogs

  function dialog(title, bodyNode, actions, validator) {
    return new Promise((resolve) => {
      const d = $('dlg');
      $('dlg-title').textContent = title;
      $('dlg-body').textContent = '';
      $('dlg-body').appendChild(bodyNode);
      const acts = $('dlg-actions');
      acts.textContent = '';
      for (const [label, value, testid] of actions) {
        const b = el('button', value === false ? 'btn-sec' : null, label);
        b.type = 'button';
        if (testid) b.dataset.testid = testid;
        b.addEventListener('click', () => {
          if (value !== false && validator && !validator()) return;
          d.close();
          resolve(value);
        });
        acts.appendChild(b);
      }
      d.onclose = () => resolve(false);
      d.showModal();
    });
  }

  function issueList(items) {
    const ul = el('ul', 'list uf-validation');
    for (const i of items) {
      const li = el('li');
      li.appendChild(el('b', null, i.code + ' '));
      if (i.originSeq != null) {
        const a = el('a', null, '원 ' + i.originSeq);
        a.addEventListener('click', () => {
          $('dlg').close();
          const r = model.row(i.originSeq);
          if (r && r.excluded && !$('t-show-excluded').checked) {
            $('t-show-excluded').checked = true;
            grid.setShowExcluded(true);
          }
          setTimeout(() => grid.select(i.originSeq), 50);
        });
        li.appendChild(a);
        li.appendChild(document.createTextNode(' '));
      }
      li.appendChild(document.createTextNode(i.message));
      ul.appendChild(li);
    }
    if (!items.length) ul.appendChild(el('li', 'muted', '없음'));
    return ul;
  }

  function showValidation(v, title) {
    const body = el('div');
    body.appendChild(el('p', null, '오류 ' + v.errors.length + '건'));
    body.appendChild(issueList(v.errors));
    body.appendChild(el('p', null, '경고 ' + v.warnings.length + '건'));
    body.appendChild(issueList(v.warnings));
    return dialog(title, body, [['닫기', true]]);
  }

  async function excludeDialog(seqs, tree) {
    if (!editable || !seqs.length) return;
    const body = el('div');
    body.appendChild(el('p', null, (tree ? '선택 단계와 모든 하위 단계' : '선택 단계 ' + seqs.length + '개') + '를 제외합니다. 하위 단계는 가장 가까운 포함 상위 아래로 이어집니다.'));
    const sel = el('select');
    sel.dataset.testid = 'uf-exclude-reason';
    for (const r of FlowModel.REASONS) sel.appendChild(Object.assign(el('option', null, r + ' · ' + FlowModel.REASON_LABEL[r]), { value: r }));
    body.appendChild(sel);
    const rule = seqs.map((s) => model.row(s)).some((r) => r && r.ruleVerify === 'Y');
    body.appendChild(el('p', 'muted', '사유 문구' + (rule ? ' (규칙 검증 대상 포함 — 필수)' : ' (선택)')));
    const txt = el('input');
    txt.type = 'text';
    txt.maxLength = 400;
    txt.dataset.testid = 'uf-exclude-text';
    body.appendChild(txt);
    const ok = await dialog('단계 제외', body, [['취소', false], ['제외', true, 'uf-exclude-ok']]);
    if (ok) model.exclude(seqs, sel.value, txt.value, tree);
  }

  async function phaseDialog() {
    const seqs = grid.selectedSeqs();
    if (!seqs.length) return toast('구간을 지정할 행을 선택하세요');
    const body = el('div');
    const sel = el('select');
    for (const p of model.phases()) sel.appendChild(Object.assign(el('option', null, p.no + '. ' + p.name), { value: String(p.no) }));
    sel.appendChild(Object.assign(el('option', null, '+ 새 구간'), { value: 'new' }));
    body.appendChild(sel);
    const name = el('input');
    name.type = 'text';
    name.maxLength = 60;
    name.placeholder = '새 구간 이름';
    body.appendChild(name);
    const ok = await dialog('구간 지정 (' + seqs.length + '개 행)', body, [['취소', false], ['지정', true]]);
    if (!ok) return;
    model.assignPhase(seqs, sel.value === 'new' ? { name: name.value } : Number(sel.value));
  }

  async function phasesDialog() {
    const body = el('div');
    const table = el('table', 'uf-table');
    const head = el('tr');
    ['#', '이름 (60자)', '설명 (400자)', ''].forEach((h) => head.appendChild(el('th', null, h)));
    table.appendChild(head);
    const inputs = [];
    for (const p of model.phases()) {
      const tr = el('tr');
      tr.appendChild(el('td', null, String(p.no)));
      const n = el('input');
      n.type = 'text';
      n.maxLength = 60;
      n.value = p.name || '';
      const d = el('input');
      d.type = 'text';
      d.maxLength = 400;
      d.value = p.desc || '';
      const tdn = el('td');
      tdn.appendChild(n);
      const tdd = el('td');
      tdd.appendChild(d);
      tr.appendChild(tdn);
      tr.appendChild(tdd);
      const tdm = el('td');
      if (p.no > 1) {
        const m = el('button', 'btn-sec btn-sm', '앞 구간과 병합');
        m.type = 'button';
        m.addEventListener('click', () => {
          $('dlg').close();
          model.mergePhase(p.no);
        });
        tdm.appendChild(m);
      }
      tr.appendChild(tdm);
      table.appendChild(tr);
      inputs.push([p.no, n, d, p]);
    }
    body.appendChild(table);
    const sel = grid.selected();
    if (sel != null) {
      const s = el('button', 'btn-sec btn-sm', '선택 행부터 새 구간으로 분할');
      s.type = 'button';
      s.style.marginTop = '0.5rem';
      s.addEventListener('click', () => {
        $('dlg').close();
        if (!model.splitPhase(sel)) toast('구간 첫 행이거나 구간이 없는 행은 분할할 수 없습니다');
      });
      body.appendChild(s);
    }
    const ok = await dialog('구간 관리', body, [['취소', false], ['적용', true]]);
    if (!ok) return;
    for (const [no, n, d, p] of inputs) {
      if ((n.value || '') !== (p.name || '') || (d.value || '') !== (p.desc || '')) model.renamePhase(no, n.value, d.value);
    }
  }

  async function headerDialog() {
    const body = el('div');
    body.appendChild(el('p', 'muted', '흐름 제목 (200자)'));
    const t = el('input');
    t.type = 'text';
    t.maxLength = 200;
    t.value = model.state.flow.title || '';
    body.appendChild(t);
    body.appendChild(el('p', 'muted', '흐름 요약'));
    const s = el('textarea');
    s.rows = 5;
    s.value = model.state.flow.summary || '';
    body.appendChild(s);
    if (data.flow.aiTitle && data.flow.aiTitle !== model.state.flow.title) body.appendChild(el('p', 'muted', 'AI 제목: ' + data.flow.aiTitle));
    const ok = await dialog('제목/요약 편집', body, [['취소', false], ['적용', true]]);
    if (ok) model.editHeader(t.value, s.value);
  }

  async function showRawDiff() {
    let d;
    try {
      d = await Api.get('/api/v1/flows/' + flowId + '/user-flow/raw-diff');
    } catch (e) {
      return toast('차이 조회 실패: ' + e.message, true);
    }
    const body = el('div');
    body.appendChild(el('p', null, '상태 ' + d.state + ' · 기준 v' + (d.baseVersionNo || '-') + ' (RUN ' + (d.baseRunId || '-') + ') → 현재 RUN ' + (d.runId || '-')));
    const sec = (title, items, cls, fmt) => {
      body.appendChild(el('p', cls, title + ' ' + (items || []).length));
      const ul = el('ul', 'list');
      for (const i of items || []) ul.appendChild(el('li', null, fmt(i)));
      body.appendChild(ul);
    };
    sec('추가', d.added, 'ch-added', (i) => '원 ' + i.originSeq + ' ' + i.stepName + (i.ruleVerify === 'Y' ? ' [규칙 검증]' : ''));
    sec('삭제', d.removed, 'ch-removed', (i) => '원 ' + i.originSeq + ' ' + i.stepName + (i.wasVerifyPoint ? ' — 검증 포인트 소멸' : ''));
    sec('변경', d.modified, 'ch-changed', (i) => '원 ' + i.originSeq + ' ' + i.stepName + ' — ' + i.changes.map((c) => c.field + ': ' + c.before + ' → ' + c.after).join(', '));
    sec('AI 변경', d.aiChanged, null, (i) => '원 ' + i.originSeq + ' ' + i.stepName + ' — ' + i.before.aiBizTerm + ' → ' + i.after.aiBizTerm);
    if (d.verifyDelta) body.appendChild(el('p', 'muted', '규칙 검증 대상 ' + d.verifyDelta.ruleBefore + ' → ' + d.verifyDelta.ruleAfter));
    const r = await dialog('RAW 차이', body, data.stale ? [['닫기', false], ['재기준화', true]] : [['닫기', false]]);
    if (r) rebase(false);
  }

  function showReport(rep) {
    if (!rep) return;
    const body = el('div');
    const sec = (title, items, cls, fmt) => {
      body.appendChild(el('p', cls, title + ' ' + (items || []).length));
      const ul = el('ul', 'list');
      for (const i of items || []) ul.appendChild(el('li', null, fmt(i)));
      body.appendChild(ul);
    };
    sec('추가 (NEW, 판단 필요)', rep.added, 'ch-added', (i) => '원 ' + i.originSeq + ' ' + i.stepName);
    sec('삭제', rep.removed, 'ch-removed', (i) => i.stepName + (i.verifyLost ? ' — 검증 포인트 소멸' : ''));
    sec('변경 (판단 필요)', rep.modified, 'ch-changed', (i) => '원 ' + i.originSeq + ' ' + i.stepName + ' — ' + (i.changes || []).join(', '));
    sec('AI 갱신 반영', rep.aiApplied, null, (i) => '원 ' + i.originSeq + ' ' + i.stepName + ' (' + i.fields.join(', ') + ')');
    sec('AI 변경 있음 (사용자 값 유지)', rep.aiChanged, null, (i) => '원 ' + i.originSeq + ' ' + i.stepName + ' (' + i.fields.join(', ') + ')');
    dialog('재기준화 보고서', body, [['닫기', true]]);
  }

  function helpDialog() {
    const body = el('div');
    const t = el('table', 'uf-table');
    const h = el('tr');
    h.appendChild(el('th', null, '체크한다'));
    h.appendChild(el('th', null, '체크하지 않는다'));
    t.appendChild(h);
    [
      ['원장·업무 테이블의 INSERT·UPDATE·DELETE·MERGE (상태 변경)', '단순 조회(SELECT) — 결과가 화면 판정 근거면 메모로 남김'],
      ['대외 기관·내부 타 시스템 호출(REST·MQ 송신·전문)', '로깅·감사 로그·캐시 갱신·공통 유틸'],
      ['채번·잔액·한도처럼 업무 규칙으로 값이 정해지는 저장', '같은 변경을 하위 Mapper 단계가 이미 대표하는 Service 단계'],
      ['이력 테이블 적재(감사 요건이 있는 경우)', '프레임워크 내부 호출, 미해석·순환 차단 단계'],
    ].forEach(([a, b]) => {
      const tr = el('tr');
      tr.appendChild(el('td', null, a));
      tr.appendChild(el('td', null, b));
      t.appendChild(tr);
    });
    body.appendChild(t);
    body.appendChild(el('p', 'muted', '키보드: ↑↓ 행 이동 · 더블클릭/Enter 편집 · Space 검증 체크 · Delete 제외 · Alt+↑↓ 이동(Shift: 하위와 함께) · Ctrl+S 임시저장 · Ctrl+Z/Y 실행 취소/다시 실행'));
    dialog('검증 포인트 판단 가이드', body, [['닫기', true]]);
  }

  // ================================================================== detail panel (6.5)

  document.querySelectorAll('#uf-detail .tabs button[data-tab]').forEach((b) => {
    b.addEventListener('click', () => {
      detailTab = b.dataset.tab;
      document.querySelectorAll('#uf-detail .tabs button[data-tab]').forEach((x) => x.classList.toggle('on', x === b));
      if (grid && grid.selected() != null) renderDetail(grid.selected());
    });
  });

  function renderDetail(originSeq) {
    const r = model.row(originSeq);
    const body = $('uf-detail-body');
    body.textContent = '';
    if (!r) return;
    $('uf-detail-title').textContent = '단계 상세 · 원 ' + r.originSeq;
    const det = (data.details || {})[r.originSeq] || {};
    const dl = el('dl');
    const kv = (k, v, node) => {
      dl.appendChild(el('dt', null, k));
      const dd = el('dd', null, node ? null : v == null || v === '' ? '-' : String(v));
      if (node) dd.appendChild(node);
      dl.appendChild(dd);
    };
    if (detailTab === 'basic') {
      const cur = model.rows().filter((x) => !x.excluded).indexOf(r);
      kv('클래스.메서드', (r.className || '') + '#' + (r.methodName || ''));
      kv('단계 키', r.stepKey);
      kv('원본 / 현재 순서', r.originSeq + ' / ' + (cur < 0 ? '(제외)' : cur + 1));
      kv('깊이 · 유형', r.originDepth + ' · ' + (r.stepType || '-') + ' / ' + (r.callKind || '-'));
      if (r.sqlKey) kv('SQL', (r.sqlType || '') + ' ' + r.sqlKey);
      const note = el('textarea');
      note.maxLength = 400;
      note.value = r.verifyNote || '';
      note.disabled = !editable;
      note.placeholder = r.ruleVerify === 'Y' && r.verify === 'N' ? '규칙 검증 대상 해제 사유 (필수)' : '검증 관점 메모 (4단계 VERIFY_METHOD 근거)';
      note.dataset.testid = 'uf-detail-note';
      note.addEventListener('change', () => model.edit(r.originSeq, 'verifyNote', note.value));
      kv('검증 메모', null, note);
      const desc = el('textarea');
      desc.maxLength = 1000;
      desc.value = r.desc || '';
      desc.disabled = !editable || r.excluded;
      desc.rows = 3;
      desc.dataset.testid = 'uf-detail-desc';
      desc.addEventListener('change', () => model.edit(r.originSeq, 'desc', desc.value));
      kv('설명', null, desc);
      if (r.excluded) {
        kv('제외 사유', r.excludeReason + ' · ' + FlowModel.REASON_LABEL[r.excludeReason]);
        const t = el('input');
        t.type = 'text';
        t.maxLength = 400;
        t.value = r.excludeText || '';
        t.disabled = !editable;
        t.dataset.testid = 'uf-detail-exclude-text';
        t.addEventListener('change', () => model.edit(r.originSeq, 'excludeText', t.value));
        kv('사유 문구', null, t);
      }
    } else if (detailTab === 'source') {
      if (!r.methodId) {
        body.appendChild(el('span', 'muted', '소스가 없는 단계 (경계·미해석 단계)'));
        return;
      }
      body.appendChild(el('span', 'muted', '불러오는 중…'));
      Api.get('/api/v1/methods/' + r.methodId + '/source').then((s) => {
        if (grid.selected() !== originSeq || detailTab !== 'source') return;
        body.textContent = '';
        body.appendChild(el('div', 'muted', (s.filePath || '') + ':' + (s.beginLine || '') + '-' + (s.endLine || '') + (s.maskedCount ? ' (비밀값 ' + s.maskedCount + '개 마스킹)' : '')));
        const pre = el('pre', 'uf-code');
        String(s.snippet || '').split('\n').forEach((line, i) => {
          pre.appendChild(el('span', 'ln', String((s.beginLine || 1) + i)));
          pre.appendChild(document.createTextNode(line + '\n'));
        });
        body.appendChild(pre);
      }).catch((e) => {
        body.textContent = '소스 조회 실패: ' + e.message;
      });
      return;
    } else if (detailTab === 'sql') {
      kv('유형', r.sqlType);
      kv('SQL_KEY', r.sqlKey);
      kv('테이블', (r.tables || []).join(', '));
      const pre = el('pre', 'uf-code', det.sqlText || '(SQL 없음)');
      kv('정규화 SQL', null, pre);
    } else if (detailTab === 'ai') {
      kv('AI 업무 용어', r.aiBizTerm);
      kv('AI 설명', r.aiDesc);
      kv('신뢰도 · 출처', (r.confidence || '-') + ' · ' + (r.aiSource || '-') + (det.aiModel ? ' · ' + det.aiModel : ''));
      kv('AI 검증 판단', (det.aiVerifyYn || '-') + (det.aiVerifyReason ? ' · ' + det.aiVerifyReason : '') + (det.aiVerifyNote ? ' · ' + det.aiVerifyNote : ''));
      kv('근거 ID', det.aiEvidence == null ? '-' : JSON.stringify(det.aiEvidence));
    } else if (detailTab === 'rule') {
      kv('규칙 검증', r.ruleVerify + (r.verifyReason ? ' (' + r.verifyReason + ')' : ''));
      kv('병합 제안', r.suggest || '(AI 미실행 — 규칙 값 사용)');
      kv('충돌', r.conflict === 'Y' ? '규칙·AI 판단이 다름' : '없음');
      kv('해석 상태', (det.resolveStatus || '-') + (det.cutReason ? ' · ' + det.cutReason : ''));
    } else if (detailTab === 'changes') {
      const o = r.origin || {};
      const src = { AI: 'AI 초안', RULE: '규칙·결정론', PREV_CONFIRMED: '이전 확정본' }[o.source] || o.source || '-';
      kv('초안 출처', src);
      kv('업무 용어', model.isModified(r, 'bizTerm') ? (o.bizTerm || '(없음)') + ' → ' + (r.bizTerm || '(없음)') : '변경 없음');
      kv('설명', model.isModified(r, 'desc') ? '변경됨 (원값: ' + (o.desc || '') + ')' : '변경 없음');
      kv('검증', model.isModified(r, 'verify') ? o.verify + ' → ' + r.verify : '변경 없음');
      kv('구간', model.isModified(r, 'phaseNo') ? o.phaseNo + ' → ' + r.phaseNo : '변경 없음');
      kv('순서', model.isModified(r, 'order') ? '이동됨 (시작 위치 ' + (o.pos + 1) + ')' : '변경 없음');
      if (r.flags.includes('AI_CHANGED')) {
        const box = el('span');
        box.appendChild(el('span', null, '현재 AI 값: ' + (r.aiBizTerm || '-') + ' / ' + (r.aiDesc || '-') + ' '));
        if (editable) {
          const b = el('button', 'btn-sec btn-sm', 'AI 값 적용');
          b.type = 'button';
          b.dataset.testid = 'uf-detail-apply-ai';
          b.addEventListener('click', () => model.applyAi(r.originSeq));
          box.appendChild(b);
        }
        kv('AI 변경', null, box);
      }
    }
    body.appendChild(dl);
  }

  // ================================================================== layout helpers

  function initSplitters() {
    const pane = $('uf-pane-grid');
    const split = $('uf-split');
    const saved = Number(localStorage.getItem('uf-split') || 55);
    pane.style.flexBasis = saved + '%';
    $('uf-gutter').addEventListener('mousedown', (e) => {
      e.preventDefault();
      const rect = split.getBoundingClientRect();
      const move = (ev) => {
        const pct = Math.min(80, Math.max(20, ((ev.clientX - rect.left) / rect.width) * 100));
        pane.style.flexBasis = pct + '%';
        localStorage.setItem('uf-split', String(Math.round(pct)));
      };
      const up = () => {
        document.removeEventListener('mousemove', move);
        document.removeEventListener('mouseup', up);
        if (grid) grid.table.redraw();
      };
      document.addEventListener('mousemove', move);
      document.addEventListener('mouseup', up);
    });
    const detail = $('uf-detail');
    detail.style.height = (Number(localStorage.getItem('uf-detail-h')) || 190) + 'px';
    $('uf-gutter-h').addEventListener('mousedown', (e) => {
      e.preventDefault();
      const startY = e.clientY;
      const startH = detail.offsetHeight;
      const startSplit = split.offsetHeight;
      const move = (ev) => {
        const dh = startY - ev.clientY;
        const h = Math.min(500, Math.max(90, startH + dh));
        detail.style.height = h + 'px';
        split.style.height = Math.max(260, startSplit - (h - startH)) + 'px';
        localStorage.setItem('uf-detail-h', String(h));
      };
      const up = () => {
        document.removeEventListener('mousemove', move);
        document.removeEventListener('mouseup', up);
        if (grid) grid.table.redraw();
      };
      document.addEventListener('mousemove', move);
      document.addEventListener('mouseup', up);
    });
  }

  let toastTimer = null;
  function toast(msg, err) {
    let t = $('uf-toast');
    if (!t) {
      t = el('div');
      t.id = 'uf-toast';
      t.setAttribute('role', 'status');
      t.style.cssText = 'position:fixed;right:1rem;bottom:1rem;padding:0.6rem 1rem;border-radius:6px;color:#fff;z-index:1000;max-width:480px;font-size:0.9rem';
      document.body.appendChild(t);
    }
    t.textContent = msg;
    t.style.background = err ? '#b91c1c' : '#1f2933';
    t.style.display = 'block';
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => (t.style.display = 'none'), 4000);
  }
})();
