/**
 * Test-generation dialog and progress (step4_gen_agent_design_plan 15.3): scope (selected flows /
 * project / confirmed since a date), mode, AI use, max cases; 2-second polling with per-flow states,
 * cancel, and the end summary. TgRun.open({ projectCode, uflowIds?, scenarios?, onDone? }).
 * scenarios: rows checked in the scenario list ({ scenarioId, scenarioName, status, uflowId }); only these are regenerated.
 */
const TgRun = (() => {
  const { el, field, input, select } = Tg;
  const ITEM = { DONE: ['완료', 'b-confirmed'], SKIPPED: ['건너뜀', 'b-none'], FAILED: ['실패', 'b-stale'], WARN: ['경고', 'b-draft'] };
  const RUN = { QUEUED: '대기', RUNNING: '실행 중', COMPLETED: '완료', FAILED: '실패', CANCELLED: '취소', PARTIAL: '일부 완료' };

  async function open(opts) {
    const projectCode = opts.projectCode;
    if (!projectCode) return Tg.info('프로젝트 필요', '프로젝트를 먼저 선택하세요.');
    if (!Tg.needUser()) return;
    const picks = opts.scenarios || [];
    const ids = picks.length ? [...new Set(picks.map((s) => s.uflowId))] : opts.uflowIds || [];
    const body = el('div', 'tg-form');
    // business modules: generate one module at a time so the AI load of a job stays small
    let modRows = [];
    try {
      if ((await Tg.modules(projectCode)).length) {
        modRows = (await Api.get('/api/v1/systems/' + encodeURIComponent(projectCode) + '/modules/confirmed-flows')) || [];
      }
    } catch (e) {
      modRows = [];
    }
    // analysis RUNs of the project (backend / full): the menu and backend scopes list the confirmed flows of one RUN,
    // as the flow list does; default the RUN the caller shows, else the system's baseline backend RUN
    let runs = [];
    try {
      const page = await Api.get('/api/v1/runs?status=COMPLETED&size=100');
      runs = (page.content || []).filter((r) => r.projectCode === projectCode && r.sourceKind !== 'FRONTEND');
    } catch (e) {
      runs = [];
    }
    let runId = opts.runId && runs.some((r) => r.runId === opts.runId) ? opts.runId : null;
    if (!runId) {
      const sys = await Tg.systemInfo(projectCode);
      runId = sys && runs.some((r) => r.runId === sys.baseBeRunId) ? sys.baseBeRunId : runs.length ? runs[0].runId : null;
    }
    const runSel = select(runs.map((r) => ['' + r.runId, '#' + r.runId + ' · ' + (r.sourceKind || '') + ' · ' + String(r.createdAt || '').replace('T', ' ').slice(0, 16)
      + (r.sourcePath ? ' · ' + r.sourcePath.split(/[\\/]/).slice(-2).join('/') : '')]), runId ? '' + runId : '');
    runSel.dataset.testid = 'tg-run-run';
    const runRow = field('분석 RUN', runSel);
    const scope = select(
      [...(ids.length ? [['FLOWS', picks.length ? '선택한 시나리오 ' + picks.length + '건' : '선택 흐름 ' + ids.length + '건']] : []),
        ...(runs.length ? [['MENU', '메뉴 화면 단위 — 화면 연결 흐름 (권장)'], ['BACKEND', '화면 미적용 흐름 — 모듈별']] : []),
        ...(modRows.length ? [['MODULE', '업무 모듈 단위']] : []),
        ['PROJECT', '프로젝트 전체 확정 흐름'], ['CHANGED_SINCE', '날짜 이후 확정된 흐름']],
      ids.length ? 'FLOWS' : runs.length ? 'MENU' : modRows.length ? 'MODULE' : 'PROJECT');
    scope.dataset.testid = 'tg-run-scope';
    const since = input('datetime-local', '', { step: 1 });
    since.dataset.testid = 'tg-run-since';
    const sinceRow = field('확정 시각 이후', since);
    const mode = select([['NEW', '신규만 (기존 시나리오 유지)'], ['REGENERATE', '재생성 포함 (병합)']], opts.mode || (picks.length ? 'REGENERATE' : 'NEW'));
    mode.dataset.testid = 'tg-run-mode';
    const ai = select([['', '설정값 사용'], ['ON', 'AI 사용'], ['OFF', '규칙만']], '');
    ai.dataset.testid = 'tg-run-ai';
    Tg.describeAi(ai);
    const max = input('number', '', { min: 1, max: 20, placeholder: '기본 8' });
    max.dataset.testid = 'tg-run-max';
    const modList = modRows.length ? Tg.moduleChecklist(modRows, [
      ['확정 흐름', (r) => r.flows],
      ['시나리오 있음', (r) => r.withScenario],
      ['신규 대상', (r) => Math.max(0, r.flows - r.withScenario)],
    ]) : null;
    // 확정 흐름 = confirmed and current (as the flow list's 확정 filter); RAW·AI 갱신 = confirmed on an older analysis
    const groupCols = [
      ['확정 흐름', (r) => r.flows],
      ['RAW·AI 갱신 (재검토)', (r) => r.stale],
      ['시나리오 있음', (r) => r.withScenario],
      ['신규 대상', (r) => Math.max(0, r.flows - r.withScenario)],
    ];
    const staleBox = Object.assign(el('input'), { type: 'checkbox' });
    staleBox.dataset.testid = 'tg-run-stale';
    const staleRow = el('label', 'tg-check');
    staleRow.append(staleBox, ' RAW·AI 갱신된 확정 흐름도 포함 (예전 분석 기준으로 확정된 흐름 — 업무 흐름 목록에서 다시 확정하는 것을 권장)');
    const pickIds = (r) => r.uflowIds.concat(staleBox.checked ? r.staleIds : []);
    const menuRow = el('div');
    const backRow = el('div');
    let menuList = null;
    let backList = null;
    let anyStale = false;
    const checklist = (rows, title, emptyText) => {
      if (!rows.length) return { box: el('p', 'muted', emptyText), rows: () => [] };
      return Tg.moduleChecklist(rows, groupCols, null, { title, name: (r) => r.moduleName, enabled: (r) => r.flows + r.stale > 0 });
    };
    /** Lists the confirmed flows of the chosen RUN by kind (again when the RUN changes). */
    const loadKinds = async () => {
      menuRow.textContent = '';
      backRow.textContent = '';
      menuRow.appendChild(el('p', 'muted', 'RUN ' + runSel.value + '의 확정 흐름을 읽는 중…'));
      const kinds = await confirmedByKind(projectCode, Number(runSel.value) || null);
      anyStale = kinds.screen.concat(kinds.backend).some((r) => r.stale);
      staleBox.checked = false;
      menuList = checklist(kinds.screen, '메뉴(화면)', kinds.noScreens ? '화면이 없는 시스템 유형입니다 — [화면 미적용 흐름]을 고르세요.'
        : '이 RUN에는 화면 연결 흐름 중 확정한 흐름이 없습니다. 업무 흐름 목록의 [화면 연결 흐름]에서 확정하세요.');
      backList = checklist(kinds.backend, '모듈(URL 경로)', '이 RUN에는 화면 미적용 흐름 중 확정한 흐름이 없습니다.');
      menuRow.textContent = '';
      menuRow.append(el('p', 'muted', '업무 흐름 목록의 [화면 연결 흐름]에서 확정한 흐름을 메뉴 화면 단위로 고릅니다. '
        + '고른 메뉴의 확정 흐름만 생성합니다 (화면 시나리오).'), menuList.box);
      backRow.append(el('p', 'muted', '화면에서 호출하지 않는 진입점(상속만 받은 공통 처리, 호출되지 않는 JS 함수 안의 URL, 배치·MQ)의 확정 흐름입니다. '
        + '백엔드 API 테스트(권한·응답·DB 반영)로 생성합니다.'), backList.box);
      sync();
    };
    // the checked scenarios by name, so that what will be regenerated is visible before the start
    const pickRow = el('div');
    if (picks.length) {
      pickRow.dataset.testid = 'tg-run-picks';
      pickRow.appendChild(el('p', 'muted', '목록에서 선택한 시나리오만 다시 생성합니다.'));
      const ul = el('ul', 'list');
      ul.style.cssText = 'max-height:9rem;overflow:auto';
      for (const s of picks) {
        ul.appendChild(el('li', null, s.scenarioId + ' · ' + (s.scenarioName || '') + (s.status === 'READY' ? ' (확정 → 편집 중으로 바뀜)'
          : s.status === 'RETIRED' ? ' (폐기됨 — 아래 복원을 체크해야 재생성)' : '')));
      }
      pickRow.appendChild(ul);
    }
    const modRow = el('div');
    if (modList) {
      modRow.append(el('p', 'muted', '생성할 업무 모듈을 고르세요. 한 번에 한두 모듈씩 생성하면 AI 부하와 대기 시간이 작아집니다. '
        + '모듈은 흐름 진입점의 패키지(없으면 URL 접두어)로 정합니다.'), modList.box);
    }
    const revive = input('checkbox');
    revive.dataset.testid = 'tg-run-revive';
    const reviveRow = el('label', 'muted');
    reviveRow.append(revive, document.createTextNode(' 폐기된 시나리오도 복원해서 재생성 (같은 ID, 편집 중 상태로)'));
    const syncRevive = () => { reviveRow.hidden = mode.value !== 'REGENERATE'; if (reviveRow.hidden) revive.checked = false; };
    mode.addEventListener('change', syncRevive);
    syncRevive();
    body.append(field('범위', scope), pickRow, runRow, menuRow, backRow, modRow, sinceRow, field('모드', mode), reviveRow, field('AI', ai), field('시나리오당 최대 TC 수', max));
    body.appendChild(el('p', 'muted', '재생성은 담당자가 수정한 값을 보존하며 병합합니다. 확정(READY) 시나리오는 DRAFT로 바뀝니다.'));
    const sync = () => {
      const byRun = scope.value === 'MENU' || scope.value === 'BACKEND';
      runRow.classList.toggle('hidden', !byRun);
      pickRow.classList.toggle('hidden', scope.value !== 'FLOWS');
      sinceRow.classList.toggle('hidden', scope.value !== 'CHANGED_SINCE');
      modRow.classList.toggle('hidden', scope.value !== 'MODULE');
      menuRow.classList.toggle('hidden', scope.value !== 'MENU');
      backRow.classList.toggle('hidden', scope.value !== 'BACKEND');
      staleRow.remove();
      if (anyStale && byRun) (scope.value === 'BACKEND' ? backRow : menuRow).appendChild(staleRow);
    };
    scope.addEventListener('change', sync);
    runSel.addEventListener('change', loadKinds);
    sync();
    if (runs.length) loadKinds();
    const ok = await Tg.dialog('테스트 케이스 생성 — ' + projectCode, body, [['취소', false], ['생성', true, 'tg-run-start']], () => {
      if (scope.value === 'CHANGED_SINCE' && !since.value) {
        since.focus();
        return false;
      }
      if (scope.value === 'MODULE' && !modList.values().length) {
        Tg.info('업무 모듈 선택', '생성할 업무 모듈을 하나 이상 고르세요.');
        return false;
      }
      const picked = scope.value === 'MENU' ? menuList : scope.value === 'BACKEND' ? backList : null;
      if (picked) {
        const rows = picked.rows();
        const n = rows.reduce((a, r) => a + pickIds(r).length, 0);
        if (!rows.length) {
          Tg.info(scope.value === 'MENU' ? '메뉴 선택' : '모듈 선택', '생성할 ' + (scope.value === 'MENU' ? '메뉴 화면' : '모듈') + '을 하나 이상 고르세요.');
          return false;
        }
        if (!n) {
          Tg.info('최신 확정 흐름 없음', '고른 항목의 확정 흐름이 모두 RAW·AI 갱신 상태입니다. 업무 흐름 목록에서 다시 확정하거나 "RAW·AI 갱신된 확정 흐름도 포함"을 체크하세요.');
          return false;
        }
        if (n > 1000) {
          Tg.info('선택이 많음', '한 번에 1,000개 흐름까지 생성할 수 있습니다 (지금 ' + n + '개). 나누어 생성하세요.');
          return false;
        }
      }
      return true;
    });
    if (!ok) return;
    const req = { scope: scope.value, mode: mode.value };
    if (scope.value === 'FLOWS') req.uflowIds = ids;
    if (scope.value === 'MENU' || scope.value === 'BACKEND') {
      // menu / module picks are sent as the confirmed flows they hold
      req.uflowIds = [...new Set((scope.value === 'MENU' ? menuList : backList).rows().flatMap(pickIds))];
      req.scope = 'FLOWS';
    }
    if (scope.value === 'MODULE') req.moduleCodes = modList.values();
    if (scope.value === 'CHANGED_SINCE') req.changedSince = since.value.length === 16 ? since.value + ':00' : since.value;
    if (ai.value) req.aiMode = ai.value;
    if (max.value) req.maxCases = Number(max.value);
    if (revive.checked) req.reviveRetired = true;
    try {
      const r = await Api.post('/api/v1/projects/' + encodeURIComponent(projectCode) + '/test-gen-runs', req);
      await progress(r.genRunId, opts.onDone);
    } catch (e) {
      Tg.showError(e, '생성 시작 실패');
    }
  }

  /**
   * Confirmed flows of the project's baseline backend RUN (or runId) by process flow kind: screen flows grouped by menu
   * screen, backend-only flows grouped by module (URL path); each group with its confirmed UFLOW_IDs and how many
   * already have a scenario. A system without screens only has backend groups; without a screen-link judgment every
   * confirmed flow is listed by menu.
   */
  async function confirmedByKind(projectCode, runId) {
    const out = { runId: null, screen: [], backend: [] };
    try {
      let run = runId;
      if (!run) {
        const sys = await Tg.systemInfo(projectCode);
        run = sys && sys.baseBeRunId;
      }
      if (!run) return out;
      out.runId = run;
      const withScenario = new Set();
      try {
        const sc = await Api.get('/api/v1/projects/' + encodeURIComponent(projectCode) + '/scenarios?size=500');
        for (const x of sc.items || []) if (x.flowKey) withScenario.add(x.flowKey);
      } catch (e) {
        /* step 4 tables missing: no counts */
      }
      const fetchAll = async (view) => {
        const items = [];
        let first = null;
        for (let page = 0; page < 20; page++) {
          const r = await Api.get('/api/v1/runs/' + run + '/flows?confirm=ANY_CONFIRMED&size=500&page=' + page + '&view=' + view
            + '&sort=' + (view === 'BACKEND' ? 'URL' : 'MENU'));
          first = first || r;
          items.push(...(r.items || []));
          if ((page + 1) * 500 >= r.total) break;
        }
        return { page: first, items };
      };
      const probe = await fetchAll('SCREEN');
      const p = probe.page || {};
      const shown = Tg.flowViewShown(p, 'SCREEN');
      const group = (items, backend) => {
        const groups = new Map();
        for (const f of items) {
          const id = (f.confirm || {}).confirmedUflowId;
          if (!id) continue;
          const m = f.menus || {};
          const key = backend ? Tg.flowModule(f) : m.menuId || m.first || '(메뉴 없음)';
          if (!groups.has(key)) {
            groups.set(key, { moduleCode: key, moduleName: backend ? key + (m.first ? '  (' + m.first + ')' : '') : m.first || '(메뉴 없음)',
              flows: 0, stale: 0, withScenario: 0, uflowIds: [], staleIds: [] });
          }
          const g = groups.get(key);
          // CONFIRMED (and DRAFT over a confirmed version) count as current; STALE / AI_UPDATED need a review first
          const st = (f.confirm || {}).state;
          if (st === 'STALE' || st === 'AI_UPDATED') {
            g.stale++;
            g.staleIds.push(id);
          } else {
            g.flows++;
            g.uflowIds.push(id);
            if (withScenario.has(f.flowKey)) g.withScenario++;
          }
        }
        return [...groups.values()];
      };
      if (shown === 'BACKEND') {
        out.noScreens = true;
        out.backend = group(probe.items, true); // a system without screens: everything is backend-only
      } else {
        out.screen = group(probe.items, false);
        if (shown === 'SCREEN') out.backend = group((await fetchAll('BACKEND')).items, true);
      }
    } catch (e) {
      /* no flow list: the other scopes still work */
    }
    return out;
  }

  /** Progress dialog of a generation job; polls every 2 s until it ends. */
  async function progress(genRunId, onDone) {
    const body = el('div', 'tg-progress');
    const head = el('p');
    const bar = el('progress');
    bar.max = 1;
    bar.value = 0;
    const list = el('ul', 'list');
    list.dataset.testid = 'tg-run-items';
    const summary = el('div');
    body.append(head, bar, list, summary);
    let timer = null;
    let finished = false;
    let last = null;

    async function poll() {
      try {
        last = await Api.get('/api/v1/test-gen-runs/' + genRunId);
      } catch (e) {
        head.textContent = '조회 실패: ' + e.message;
        timer = setTimeout(poll, 4000);
        return;
      }
      const r = last;
      head.textContent = '#' + genRunId + ' · ' + (RUN[r.status] || r.status) + ' · ' + (r.done || 0) + '/' + (r.total || 0)
        + (r.failed ? ' · 실패 ' + r.failed : '') + (r.current ? ' · 처리 중 흐름 ' + r.current : '');
      bar.max = Math.max(1, r.total || 1);
      bar.value = (r.done || 0) + (r.failed || 0);
      list.textContent = '';
      for (const it of r.items || []) {
        const li = el('li');
        const warn = it.status === 'DONE' && (it.warnings || []).length > 0;
        const [label, cls] = ITEM[warn ? 'WARN' : it.status] || [it.status, 'b-none'];
        li.appendChild(el('span', 'badge ' + cls, label));
        li.appendChild(document.createTextNode(' 흐름 ' + it.uflowId + ' '));
        if (it.scenarioId) {
          const a = el('a', null, it.scenarioId);
          a.href = 'scenario.html#scenario=' + encodeURIComponent(it.scenarioId);
          li.appendChild(a);
        }
        const s = it.summary || {};
        const parts = [];
        if (s.cases != null) parts.push('TC ' + s.cases);
        if (s.merge) parts.push('병합: 추가 ' + (s.merge.added || 0) + ' · 폐기 ' + (s.merge.retired || 0) + ' · 보존 ' + (s.merge.keptEdited || 0));
        if (it.status === 'SKIPPED' && (it.warnings || []).length) parts.push(it.warnings[0]);
        if (it.errorMessage) parts.push(it.errorMessage);
        if (warn) parts.push('경고 ' + it.warnings.length);
        if (parts.length) li.appendChild(el('span', 'muted', ' ' + parts.join(' · ')));
        if (warn) li.title = it.warnings.join('\n');
        list.appendChild(li);
      }
      if (['QUEUED', 'RUNNING'].includes(r.status)) {
        timer = setTimeout(poll, 2000);
        return;
      }
      finished = true;
      showSummary(r);
      cancelBtn.disabled = true;
    }

    function showSummary(r) {
      summary.textContent = '';
      const s = r.stats || {};
      const dl = el('dl', 'tg-dl');
      const add = (k, v) => {
        dl.appendChild(el('dt', null, k));
        dl.appendChild(el('dd', null, v == null ? '-' : String(v)));
      };
      add('시나리오', (s.created || 0) + ' 생성 · ' + (s.regenerated || 0) + ' 재생성 · ' + (s.skipped || 0) + ' 건너뜀');
      add('TC / 검증 쿼리', (s.cases || 0) + ' / ' + ((s.sqlRule || 0) + (s.sqlAi || 0)));
      add('SQL 규칙 / AI / 수동 필요', (s.sqlRule || 0) + ' / ' + (s.sqlAi || 0) + ' / ' + (s.sqlMissing || 0));
      if (s.ai) {
        const passes = ['T1', 'T2', 'T3'].filter((p) => s.ai[p]);
        const calls = passes.reduce((n, p) => n + (s.ai[p].calls || 0), 0);
        const fb = passes.reduce((n, p) => n + (s.ai[p].fallback || 0), 0);
        add('AI 호출 / 규칙 대체', calls ? calls + ' / ' + fb + ' (' + Math.round((100 * fb) / calls) + '%)' + (s.ai.degraded ? ' · 규칙 모드 전환' : '') : '사용 안 함');
      }
      if (s.aiUnavailable) add('AI 사용 불가', s.aiUnavailable);
      add('예약 값 교체', s.piiReplaced || 0);
      add('업무 코드 확인 필요', s.bizCodeFallback || 0);
      if (r.errorMessage) add('오류', r.errorMessage);
      summary.appendChild(el('h4', null, '요약'));
      summary.appendChild(dl);
    }

    const cancelBtn = Tg.button('작업 취소', 'btn-danger', async () => {
      if (!confirm('생성 작업을 취소할까요? 처리 중인 흐름까지 마치고 멈춥니다.')) return;
      try {
        await Api.post('/api/v1/test-gen-runs/' + genRunId + '/cancel');
      } catch (e) {
        Tg.showError(e, '취소 실패');
      }
    }, 'tg-run-cancel');
    body.appendChild(el('div', 'toolbar')).appendChild(cancelBtn);
    poll();
    await Tg.dialog('생성 진행', body, [['닫기', true, 'tg-run-close']], null, true);
    clearTimeout(timer);
    if (onDone) onDone(finished ? last : null);
  }

  return { open, progress };
})();
