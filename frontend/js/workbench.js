/**
 * Work-order screen: one place to run the whole pipeline for a project.
 *   1 screen analyzer run (source explorer)     2 JavaParser run (source explorer)
 *   3 process flows (review / confirm links)     4 test scenario generation
 *   5 test case generation / regeneration         6 test data (inputs, verify SQL, READY export)
 *   7 read-only SQL on the target DB with before / after snapshots and a row diff
 *   9 test execution summary (runs, results, defects) with links to the execution screen
 * Values from the server are inserted as text only.
 */
(() => {
  const { $, el, button, field, input, select, dt, badge } = Tg;
  const enc = encodeURIComponent;
  const RUNNING = ['ACCEPTED', 'RUNNING'];
  const STAGES_BE = ['ACCEPTED', 'SOURCE_READY', 'PARSED', 'SQL_ANALYZED', 'META_LOADED', 'FLOW_BUILT', 'DIFFED', 'AI_DONE', 'COMPLETED'];
  const STAGES_FE = ['ACCEPTED', 'SOURCE_READY', 'FE_SCANNED', 'FE_PARSED', 'FE_LINKED', 'DIFFED', 'COMPLETED'];
  const RUN_BADGE = { ACCEPTED: ['대기', 'b-none'], RUNNING: ['실행 중', 'b-draft'], COMPLETED: ['완료', 'b-confirmed'], FAILED: ['실패', 'b-stale'], PARTIAL: ['일부', 'b-warn'] };
  const timers = new Set();
  /** AI option of a RUN with Java stages (BACKEND / FULL): the AI_DONE stage of the RUN itself. */
  const AI_RUN_OPTIONS = [['AUTO', '설정값 사용'], ['ON', 'AI 해석 포함'], ['OFF', 'AI 끄기']];
  /** A FRONTEND RUN has no flows (no AI_DONE); ON re-annotates the linked BACKEND RUN after it completes. */
  const AI_FE_OPTIONS = [['OFF', '하지 않음'], ['ON', '완료 후 연결한 백엔드 RUN AI 재해석']];

  const STEPS = [
    { id: 'fe', title: '화면 분석기 실행', render: renderFe },
    { id: 'java', title: 'JavaParser 실행', render: renderJava },
    { id: 'tables', title: '분석 결과 조회', render: renderTables },
    { id: 'flow', title: '프로세스 흐름도', render: renderFlow },
    { id: 'scenario', title: '테스트 시나리오 생성', render: renderScenario },
    { id: 'case', title: '테스트 케이스 생성', render: renderCase },
    { id: 'data', title: '테스트 데이터 생성', render: renderData },
    { id: 'sql', title: '결과 확인 SQL', render: renderSql },
    { id: 'exec', title: '테스트 실행', render: renderExec },
  ];

  let step = 'fe';
  /** System master of the selected project (baseline RUNs, default environment); null when not registered. */
  let sys = null;
  const project = () => $('wb-project').value.trim();
  const isBase = (runId) => !!sys && (runId === sys.baseBeRunId || runId === sys.baseFeRunId);
  const runLabel = (r) => '#' + r.runId + (isBase(r.runId) ? ' ★기준' : '');
  const validProject = () => /^[A-Za-z0-9_.-]{1,50}$/.test(project());

  /** Small "?" icon whose description shows as a hover/focus balloon. */
  function helpTip(text) {
    const t = el('span', 'wb-help', '?');
    t.tabIndex = 0;
    t.setAttribute('role', 'note');
    t.setAttribute('aria-label', text);
    t.dataset.tip = text;
    // inside a <label> a click would otherwise move focus to the field
    t.addEventListener('click', (e) => e.preventDefault());
    return t;
  }

  /**
   * "?" in a grid header: the column description floats over the page on hover or focus (fixed position, so the
   * grid's scroll box does not clip it); a click on it does not sort the column.
   */
  let floatTip = null;
  function headTip(text) {
    const t = el('span', 'wb-help wb-head-help', '?');
    t.tabIndex = 0;
    t.setAttribute('role', 'note');
    t.setAttribute('aria-label', text);
    const show = () => {
      if (!floatTip) {
        floatTip = el('div', 'wb-float-tip');
        document.body.appendChild(floatTip);
      }
      floatTip.textContent = text;
      floatTip.style.display = 'block';
      const r = t.getBoundingClientRect();
      const w = floatTip.offsetWidth;
      floatTip.style.left = Math.max(8, Math.min(r.left - 8, window.innerWidth - w - 8)) + 'px';
      floatTip.style.top = (r.bottom + 6) + 'px';
    };
    const hide = () => {
      if (floatTip) floatTip.style.display = 'none';
    };
    t.addEventListener('mouseenter', show);
    t.addEventListener('focus', show);
    t.addEventListener('mouseleave', hide);
    t.addEventListener('blur', hide);
    t.addEventListener('click', (e) => {
      e.stopPropagation();
      show();
    });
    return t;
  }

  function card(title, desc) {
    const c = el('div', 'wb-card');
    if (title) {
      const h = el('h2', null, title);
      if (desc) h.appendChild(helpTip(desc));
      c.appendChild(h);
    } else if (desc) c.appendChild(el('p', 'wb-desc', desc));
    $('wb-main').appendChild(c);
    return c;
  }

  function stat(box, label, value, cls) {
    const s = el('div', 'wb-stat');
    s.appendChild(el('b', cls || null, value == null ? '-' : String(value)));
    s.appendChild(el('span', null, label));
    box.appendChild(s);
    return s;
  }

  function needProject(c) {
    if (validProject()) return true;
    c.appendChild(el('p', 'tg-err', '왼쪽에서 시스템을 고르세요. 목록에 없으면 [시스템 관리]에서 먼저 등록합니다.'));
    return false;
  }

  function table(headers) {
    const t = el('table', 'wb-table');
    const tr = el('tr');
    headers.forEach((h) => tr.appendChild(el('th', null, h)));
    t.appendChild(tr);
    return t;
  }

  function row(t, cells) {
    const tr = el('tr');
    for (const c of cells) {
      const td = el('td');
      if (c instanceof Node) td.appendChild(c);
      else td.textContent = c == null ? '' : String(c);
      tr.appendChild(td);
    }
    t.appendChild(tr);
    return tr;
  }

  function link(text, href, testid) {
    const a = el('a', null, text);
    a.href = href;
    if (testid) a.dataset.testid = testid;
    return a;
  }

  // ================================================================== navigation

  function renderNav() {
    const ol = $('wb-steps');
    ol.textContent = '';
    for (const s of STEPS) {
      const li = el('li');
      const a = el('a', s.id === step ? 'on' : null, s.title);
      a.dataset.testid = 'wb-step-' + s.id;
      a.addEventListener('click', () => go(s.id));
      li.appendChild(a);
      ol.appendChild(li);
    }
  }

  function go(id) {
    step = id;
    const h = new URLSearchParams(location.hash.slice(1));
    h.set('step', id);
    if (project()) h.set('project', project());
    history.replaceState(null, '', '#' + h.toString());
    render();
  }

  function render() {
    timers.forEach((t) => clearTimeout(t));
    timers.clear();
    renderNav();
    $('wb-main').textContent = '';
    const s = STEPS.find((x) => x.id === step) || STEPS[1];
    s.render();
  }

  // ================================================================== runs (steps 1, 2)

  async function listRuns(kinds) {
    if (!validProject()) return [];
    const page = await Api.get('/api/v1/runs?projectCode=' + enc(project()) + '&size=50');
    return (page.content || []).filter((r) => kinds.includes(r.sourceKind || 'BACKEND'));
  }

  function runForm(c, kind) {
    const key = 'TM_WB_' + kind;
    const saved = JSON.parse(localStorage.getItem(key) || '{}');
    const form = el('div', 'wb-form');
    const vcs = select([['LOCAL', '로컬 폴더'], ['GIT', 'Git'], ['SVN', 'SVN']], saved.vcsType || 'LOCAL');
    vcs.dataset.testid = 'wb-' + kind + '-vcs';
    const path = input('text', saved.sourcePath || '', { placeholder: '분석할 소스 폴더 (서버 기준 경로)' });
    path.dataset.testid = 'wb-' + kind + '-path';
    const browse = button('탐색…', 'btn-sm btn-sec', async () => {
      const p = await SourceExplorer.open(path.value.trim() || null, {
        hint: kind === 'fe' ? 'JSP·HTML·JS 화면 소스가 있는 폴더 (예: src/main/webapp 의 상위 프로젝트 폴더)' : 'Java 소스 프로젝트 폴더 (pom.xml 또는 src/main/java 가 있는 폴더)',
      });
      if (p) path.value = p;
    }, 'wb-' + kind + '-browse');
    const pathBox = el('div', 'wb-path');
    pathBox.append(path, browse);
    const pathField = field('소스 경로', pathBox);
    pathField.classList.add('full');
    const repo = input('text', saved.repoUrl || '', { placeholder: 'https://… 또는 svn://…' });
    const repoField = field('저장소 URL', repo);
    repoField.classList.add('full');
    const branch = input('text', saved.branch || '', { placeholder: 'main / trunk (비우면 기본)' });
    const branchField = field('브랜치', branch);
    const ai = select(AI_RUN_OPTIONS, saved.ai || 'AUTO');
    ai.dataset.testid = 'wb-' + kind + '-ai';
    const aiField = field('AI', ai);
    // source unit of the system master (design 4.5.3): the unit supplies VCS, path, excludes, charset and JARs
    const roles = kind === 'fe' ? ['FRONTEND', 'FULL'] : ['BACKEND', 'COMMON', 'FULL'];
    const unitSel = select([['', '(불러오는 중)']], '');
    unitSel.dataset.testid = 'wb-' + kind + '-source';
    const unitField = field('소스 단위', unitSel);
    const applied = el('p', 'muted full wb-applied');
    applied.dataset.testid = 'wb-' + kind + '-applied';
    const vcsField = field('소스 종류', vcs);
    form.append(unitField, aiField, vcsField, pathField, repoField, branchField, applied);
    let units = [];
    const unit = () => units.find((u) => String(u.sourceId) === unitSel.value) || null;
    const listeners = [];
    const sync = () => {
      const u = unit();
      const local = vcs.value === 'LOCAL';
      vcsField.classList.toggle('hidden', !!u);
      pathField.classList.toggle('hidden', !!u || !local);
      repoField.classList.toggle('hidden', !!u || local);
      branchField.classList.toggle('hidden', !!u || local);
      applied.classList.toggle('hidden', !u);
      if (u) {
        const parts = [u.vcsType === 'LOCAL' ? '경로 ' + u.localPath : u.vcsType + ' ' + (u.repoUrl || '') + (u.branch ? ' @' + u.branch : '')];
        if (u.excludeDirs) parts.push('제외 +' + u.excludeDirs);
        parts.push('문자셋 ' + (u.charset || (sys && sys.sourceCharset) || '전역 기본값'));
        if (u.libDirs) parts.push('JAR ' + u.libDirs);
        if (u.includeTestYn === 'Y') parts.push('테스트 소스 포함');
        applied.textContent = '적용 설정: ' + parts.join(' · ');
      }
      listeners.forEach((fn) => fn(u));
    };
    vcs.addEventListener('change', sync);
    unitSel.addEventListener('change', () => {
      localStorage.setItem(key + '_SRC_' + project(), unitSel.value);
      sync();
    });
    (async () => {
      try {
        // in role order (1단계: FRONTEND before FULL, 2단계: BACKEND, COMMON, FULL), then the unit order of the system
        if (sys) {
          units = (await Api.get('/api/v1/systems/' + enc(project()) + '/sources')).filter((u) => roles.includes(u.sourceRole))
            .sort((a, b) => roles.indexOf(a.sourceRole) - roles.indexOf(b.sourceRole));
        }
      } catch (e) {
        units = [];
      }
      unitSel.textContent = '';
      for (const u of units) unitSel.appendChild(Object.assign(el('option', null, u.sourceName + ' · ' + u.sourceRole), { value: u.sourceId }));
      unitSel.appendChild(Object.assign(el('option', null, '(경로 직접 입력)'), { value: '' }));
      const h = new URLSearchParams(location.hash.slice(1));
      const want = h.get('source') || localStorage.getItem(key + '_SRC_' + project());
      if (h.has('source')) {
        // a link from system management picks the unit once; later choices are remembered per project
        h.delete('source');
        history.replaceState(null, '', '#' + h.toString());
        if (units.some((u) => String(u.sourceId) === want)) localStorage.setItem(key + '_SRC_' + project(), want);
      }
      unitSel.value = units.some((u) => String(u.sourceId) === want) ? want : want === '' ? '' : units.length ? String(units[0].sourceId) : '';
      sync();
    })();
    sync();
    c.appendChild(form);
    return {
      form,
      ai,
      aiField,
      unit,
      /** Source units of the system for this step (role-filtered). */
      units: () => units,
      /** fn(unit or null) runs whenever the chosen source unit changes. */
      onUnit(fn) {
        listeners.push(fn);
      },
      value() {
        const u = unit();
        if (u) return { sourceId: u.sourceId, ai: ai.value };
        const v = { vcsType: vcs.value, ai: ai.value };
        if (vcs.value === 'LOCAL') v.sourcePath = path.value.trim();
        else {
          v.repoUrl = repo.value.trim();
          v.branch = branch.value.trim() || null;
        }
        localStorage.setItem(key, JSON.stringify({ ...v, sourcePath: path.value.trim(), repoUrl: repo.value.trim(), branch: branch.value.trim() }));
        return v;
      },
      check() {
        if (unit()) return null;
        if (vcs.value === 'LOCAL' && !path.value.trim()) return '소스 경로를 입력하거나 [탐색…]으로 고르세요';
        if (vcs.value !== 'LOCAL' && !repo.value.trim()) return '저장소 URL을 입력하세요';
        return null;
      },
    };
  }

  const normPath = (p) => String(p || '').replace(/\\/g, '/').replace(/\/+$/, '').toLowerCase();

  /**
   * Confirmation before a RUN starts: system, kind, source and AI as they will be used, with warnings for an
   * unregistered system code and a path typed by hand that is narrower than (inside) a registered source unit.
   * Resolves true to run.
   */
  async function confirmRun(f, body, kindLabel, extra) {
    const box = el('div', 'wb-confirm');
    box.dataset.testid = 'wb-confirm';
    const warns = [];
    const u = f.unit();
    const typed = body.sourcePath || null;
    if (!sys) {
      warns.push('시스템 관리에 등록되지 않은 시스템 코드입니다: ' + project() + ' — 시스템 설정(메뉴 원천·환경·AI)이 적용되지 않습니다.');
    }
    if (!u && sys && f.units().length) {
      const units = f.units();
      const inside = typed && units.find((x) => x.localPath && normPath(typed) !== normPath(x.localPath)
        && normPath(typed).startsWith(normPath(x.localPath) + '/'));
      if (inside) {
        warns.push('입력한 경로가 등록된 소스 단위 "' + inside.sourceName + '"(' + inside.localPath + ')의 하위 폴더입니다 — 분석 범위가 좁아집니다.');
      } else {
        warns.push('등록된 소스 단위(' + units.map((x) => x.sourceName).join(', ') + ')를 쓰지 않고 경로를 직접 입력했습니다.');
      }
    }
    if (typed && /[\\/]src[\\/]main[\\/]java[\\/]./i.test(typed)) {
      warns.push('경로가 Java 패키지 폴더(src/main/java 아래)를 가리킵니다 — 그 패키지만 분석됩니다.');
    }
    const rows = [
      ['시스템', sys ? project() + (sys.systemName ? ' · ' + sys.systemName : '') : project() + ' (미등록)'],
      ['분석 종류', kindLabel],
      ['소스', u ? u.sourceName + ' · ' + u.sourceRole : '직접 입력 (' + (body.vcsType || 'LOCAL') + ')'],
      ['소스 경로', u ? (u.vcsType === 'LOCAL' ? u.localPath : (u.repoUrl || '') + (u.branch ? ' @' + u.branch : ''))
        : typed || ((body.repoUrl || '') + (body.branch ? ' @' + body.branch : ''))],
      ...(extra || []),
      ['AI', (AI_RUN_OPTIONS.concat(AI_FE_OPTIONS).find(([v]) => v === (body.ai || 'AUTO')) || [null, body.ai || '설정값 사용'])[1]],
    ];
    const t = el('table', 'wb-confirm-table');
    for (const [k, v] of rows) {
      const tr = el('tr');
      tr.append(el('th', null, k), el('td', k === '소스 경로' ? 'wb-confirm-path' : null, v || '-'));
      t.appendChild(tr);
    }
    box.appendChild(t);
    if (warns.length) {
      const w = el('div', 'wb-confirm-warn');
      w.dataset.testid = 'wb-confirm-warn';
      w.appendChild(el('b', null, '확인 필요'));
      const ul = el('ul');
      warns.forEach((x) => ul.appendChild(el('li', null, x)));
      w.appendChild(ul);
      box.appendChild(w);
    }
    box.appendChild(el('p', 'muted', '소스 경로와 시스템이 맞는지 확인한 뒤 실행하세요.'));
    return (await Tg.dialog('분석 실행 확인', box, [['취소', false], [warns.length ? '그래도 실행' : '실행', true, 'wb-confirm-ok']], null, true)) === true;
  }

  async function submitRun(body, monitorBox, onDone) {
    try {
      const r = await Api.post('/api/v1/runs', { projectCode: project(), triggerType: 'MANUAL', ...body });
      localStorage.setItem('TM_PROJECT', project());
      monitor(r.runId, monitorBox, onDone);
    } catch (e) {
      Tg.showError(e, '분석 요청 실패');
    }
  }

  function monitor(runId, box, onDone) {
    box.classList.remove('hidden');
    box.textContent = '';
    const head = el('div');
    const stages = el('div', 'wb-stages');
    const detail = el('div', 'muted');
    const links = el('div', 'wb-actions');
    box.append(head, stages, detail, links);
    const tick = async () => {
      let r;
      try {
        r = await Api.get('/api/v1/runs/' + runId);
      } catch (e) {
        detail.textContent = '조회 실패: ' + e.message;
        timers.add(setTimeout(tick, 5000));
        return;
      }
      head.textContent = '';
      head.appendChild(el('b', null, 'RUN #' + r.runId + ' '));
      head.appendChild(badge(RUN_BADGE, r.status));
      head.appendChild(el('span', 'muted', ' ' + (r.sourceKind || 'BACKEND') + ' · ' + (r.sourcePath || r.repoUrl || '') + ' · 시작 ' + dt(r.startedAt || r.createdAt)));
      const list = (r.sourceKind === 'FRONTEND' ? STAGES_FE : r.sourceKind === 'FULL' ? [...STAGES_BE.slice(0, 6), 'FE_SCANNED', 'FE_PARSED', 'FE_LINKED', ...STAGES_BE.slice(6)] : STAGES_BE);
      const cur = r.status === 'COMPLETED' ? list.length : list.indexOf(r.currentStage);
      stages.textContent = '';
      list.forEach((s, i) => {
        const failed = r.status === 'FAILED' && (s === r.failedStage || (!r.failedStage && i === cur + 1));
        stages.appendChild(el('span', failed ? 'fail' : i <= cur ? 'done' : i === cur + 1 && RUNNING.includes(r.status) ? 'cur' : null, s));
      });
      const st = r.stats || {};
      const keys = Object.entries(st).filter(([, v]) => typeof v !== 'object').slice(0, 12);
      detail.textContent = keys.map(([k, v]) => k + ' ' + v).join(' · ') + (r.errorMessage ? '  ⚠ ' + (r.errorCode || '') + ' ' + r.errorMessage : '');
      links.textContent = '';
      links.appendChild(link('보고서(md)', Api.base + '/api/v1/runs/' + r.runId + '/report.md'));
      if (r.status === 'COMPLETED' && r.sourceKind !== 'FRONTEND') links.appendChild(link('흐름 목록 →', 'flows.html#run=' + r.runId));
      const ai = st.ai;
      if (r.status === 'COMPLETED' && r.sourceKind === 'FRONTEND' && ai && typeof ai === 'object' && ai.mode === 'LINKED_REANNOTATE') {
        if (ai.state === 'QUEUED') {
          const aiBox = el('div', 'wb-monitor');
          box.appendChild(aiBox);
          aiMonitor(ai.linkedRunId, aiBox);
        } else {
          detail.textContent += '  ⚠ 연결 백엔드 RUN #' + ai.linkedRunId + ' AI 재해석을 시작하지 못함: ' + (ai.error || ai.state);
        }
      }
      if (RUNNING.includes(r.status)) timers.add(setTimeout(tick, 3000));
      else if (onDone) onDone(r);
    };
    tick();
  }

  // ================================================================== AI re-annotation of a BACKEND RUN

  /** Flow count by AI status of a RUN: {total, done, statuses}. */
  async function aiFlowCounts(runId) {
    const s = await Api.get('/api/v1/runs/' + runId + '/ai/status');
    const fs = s.flowStatus || {};
    const total = Object.values(fs).reduce((a, n) => a + Number(n || 0), 0);
    return { total, done: Number(fs.DONE || 0), statuses: fs, job: s.job };
  }

  /**
   * Asks before re-annotating RUN runId. withScope adds "only flows not DONE". Resolves to false
   * (cancelled) or {onlyUnfinished}.
   */
  async function confirmReannotate(runId, prefix, withScope) {
    let counts = null;
    try {
      counts = await aiFlowCounts(runId);
    } catch (e) {
      // count unknown: still ask
    }
    const body = el('div');
    body.appendChild(el('p', null, (prefix || '') + '백엔드 RUN #' + runId + '의 흐름을 Test Manager 설정의 AI로 다시 해석합니다. '
      + '화면 분석 결과(메뉴·화면·이벤트)가 있으면 함께 반영합니다.'));
    if (counts) {
      body.appendChild(el('p', null, '흐름 ' + counts.total + '개 (AI 완료 ' + counts.done + '개) · 상태 '
        + Object.entries(counts.statuses).map(([k, v]) => k + ' ' + v).join(', ')));
    }
    body.appendChild(el('p', 'muted', '로컬 LLM은 흐름이 많으면 수 시간이 걸립니다. 분석 작업과 같은 작업 대기열을 쓰므로 그동안 다른 RUN은 대기합니다.'));
    let only = null;
    let modList = null;
    if (withScope) {
      // business modules: the static analysis covers the whole system, the AI runs one module at a time
      let rows = [];
      if ((await Tg.modules(project())).length) {
        try {
          rows = (await Api.get('/api/v1/systems/' + enc(project()) + '/modules/run-flows?runId=' + runId)) || [];
        } catch (e) {
          rows = [];
        }
      }
      if (rows.length) {
        body.appendChild(el('p', null, '업무 모듈을 고르면 그 모듈의 흐름만 AI로 해석합니다 (권장: 한두 모듈씩). 아무 모듈도 고르지 않으면 RUN 전체입니다.'));
        modList = Tg.moduleChecklist(rows, [
          ['흐름', (r) => r.flows],
          ['AI 완료', (r) => r.aiDone],
          ['미완료', (r) => Math.max(0, r.flows - r.aiDone)],
        ]);
        body.appendChild(modList.box);
      }
      only = input('checkbox');
      only.dataset.testid = 'wb-reannotate-only-unfinished';
      const l = el('label');
      l.append(only, document.createTextNode(' AI 완료(DONE)가 아닌 흐름만'));
      body.appendChild(l);
    }
    const ok = await Tg.dialog('AI 재해석 — RUN #' + runId, body, [['실행', true], ['취소', false]], null, !!modList);
    if (!ok) return false;
    const moduleCodes = modList ? modList.values() : [];
    return { onlyUnfinished: !!(only && only.checked), moduleCodes };
  }

  /** Polls /ai/status of RUN runId into box until the job ends. */
  function aiMonitor(runId, box) {
    box.classList.remove('hidden');
    box.textContent = '';
    const head = el('div');
    const detail = el('div', 'muted');
    box.append(head, detail);
    const tick = async () => {
      let s;
      try {
        s = await Api.get('/api/v1/runs/' + runId + '/ai/status');
      } catch (e) {
        detail.textContent = '조회 실패: ' + e.message;
        timers.add(setTimeout(tick, 5000));
        return;
      }
      const j = s.job || {};
      const fl = j.flows || {};
      const me = j.methods || {};
      head.textContent = '';
      head.appendChild(el('b', null, 'AI 재해석 · 백엔드 RUN #' + runId + ' '));
      head.appendChild(el('span', 'badge ' + (j.state === 'DONE' ? 'b-confirmed' : j.state === 'FAILED' ? 'b-stale' : 'b-draft'), j.state || '작업 없음'));
      detail.textContent = '메서드 ' + (me.done || 0) + '/' + (me.total || 0) + ' (캐시 ' + (me.cacheHits || 0) + ', 실패 ' + (me.failed || 0) + ')'
        + ' · 흐름 ' + (fl.done || 0) + '/' + (fl.total || 0) + (fl.failed ? ' (실패 ' + fl.failed + ')' : '')
        + ' · LLM 호출 ' + (j.calls || 0) + ' · 경과 ' + Math.round((j.elapsedMs || 0) / 1000) + '초'
        + (j.message ? '  ⚠ ' + j.message : '')
        + ' · 흐름 상태 ' + Object.entries(s.flowStatus || {}).map(([k, v]) => k + ' ' + v).join(', ');
      if (j.state && !['DONE', 'FAILED'].includes(j.state)) timers.add(setTimeout(tick, 5000));
    };
    tick();
  }

  async function reannotate(runId, box) {
    const r = await confirmReannotate(runId, '', true);
    if (!r) return;
    try {
      const req = {};
      if (r.onlyUnfinished) req.onlyUnfinished = true;
      if (r.moduleCodes && r.moduleCodes.length) req.moduleCodes = r.moduleCodes;
      await Api.post('/api/v1/runs/' + runId + '/ai/annotate', req);
      aiMonitor(runId, box);
    } catch (e) {
      Tg.showError(e, 'AI 재해석 요청 실패');
    }
  }

  // one RUN delete at a time: while one runs, every delete button is disabled (the server also queues them)
  let deleting = false;
  function lockDeleteButtons(on) {
    deleting = on;
    document.querySelectorAll('[data-testid^="wb-run-delete-"]').forEach((b) => {
      if (b.dataset.testid === 'wb-run-delete-ok' || b.dataset.testid === 'wb-run-delete-dlg') return;
      b.disabled = on;
      b.title = on ? '다른 RUN을 삭제하는 중입니다' : '';
    });
  }

  /** Asks with what the delete removes and keeps, then deletes the RUN (and, if any, its linked screen RUNs). */
  async function deleteRun(runId, reload) {
    if (!Tg.needUser()) return;
    if (deleting) {
      Tg.info('RUN 삭제', '다른 RUN을 삭제하는 중입니다. 끝난 뒤 다시 시도하세요.');
      return;
    }
    let chk;
    try {
      chk = await Api.get('/api/v1/runs/' + runId + '/delete-check');
    } catch (e) {
      return Tg.showError(e, 'RUN 확인 실패');
    }
    const box = el('div', 'wb-confirm');
    box.dataset.testid = 'wb-run-delete-dlg';
    const rm = chk.removes || {};
    const keep = chk.keeps || {};
    const t = el('table', 'wb-confirm-table');
    const rows = [
      ['RUN', '#' + chk.runId + ' · ' + (chk.sourceKind || '') + ' · ' + (chk.status || '')],
      ['시스템', chk.projectCode || '-'],
      ['소스 경로', chk.sourcePath || '-'],
      ['삭제되는 분석 결과', '흐름 ' + (rm.flows || 0) + ' · 메서드 ' + (rm.methods || 0) + ' · 화면 ' + (rm.screens || 0)],
    ];
    if ((chk.linkedRuns || []).length) {
      rows.push(['함께 삭제되는 화면 RUN', chk.linkedRuns.map((l) => '#' + l.runId + ' ' + l.sourceKind).join(', ')]);
    }
    if ((chk.baselineOf || []).length) rows.push(['기준 RUN 해제', chk.baselineOf.join(', ') + ' 시스템의 기준 RUN 지정이 비워집니다']);
    rows.push(['남는 데이터', '확정 흐름 ' + (keep.confirmedFlows || 0) + ' · 시나리오 ' + (keep.scenarios || 0) + ' · 실행 결과 ' + (keep.execResults || 0)
      + ' (RUN 번호만 남고 삭제되지 않음)']);
    for (const [k, v] of rows) {
      const tr = el('tr');
      tr.append(el('th', null, k), el('td', k === '소스 경로' ? 'wb-confirm-path' : null, v));
      t.appendChild(tr);
    }
    box.appendChild(t);
    if ((chk.blockers || []).length) {
      const w = el('div', 'wb-confirm-warn');
      w.appendChild(el('b', null, '삭제할 수 없습니다'));
      const ul = el('ul');
      chk.blockers.forEach((x) => ul.appendChild(el('li', null, x)));
      w.appendChild(ul);
      box.appendChild(w);
      return Tg.dialog('RUN 삭제', box, [['닫기', false]], null, true);
    }
    box.appendChild(el('p', 'tg-err', '삭제한 RUN과 분석 결과는 되돌릴 수 없습니다.'));
    const ok = await Tg.dialog('RUN #' + runId + ' 삭제', box, [['취소', false], ['삭제', true, 'wb-run-delete-ok']], null, true);
    if (ok !== true || deleting) return;
    lockDeleteButtons(true);
    let r = null;
    try {
      r = await Api.del('/api/v1/runs/' + runId + ((chk.linkedRuns || []).length ? '?withLinked=true' : ''));
      if (resultRun && (r.deletedRuns || []).includes(resultRun)) resultRun = null;
    } catch (e) {
      lockDeleteButtons(false);
      Tg.showError(e, 'RUN 삭제 실패');
      return;
    }
    lockDeleteButtons(false);
    Tg.info('RUN 삭제', r.message || '삭제했습니다');
    reload && reload();
  }

  function runsTable(c, kinds, monitorBox) {
    const box = el('div');
    c.appendChild(el('h3', null, '최근 분석 RUN'));
    c.appendChild(box);
    const load = async () => {
      box.textContent = '';
      let runs;
      try {
        runs = await listRuns(kinds);
      } catch (e) {
        box.appendChild(el('p', 'tg-err', e.message));
        return;
      }
      if (!runs.length) {
        box.appendChild(el('p', 'muted', '아직 실행한 RUN이 없습니다.'));
        return;
      }
      const t = table(['RUN', '종류', '소스', '상태', '단계', '요청', '종료', '']);
      for (const r of runs.slice(0, 15)) {
        const acts = el('span');
        acts.appendChild(button('진행', 'btn-sm btn-sec', () => monitor(r.runId, monitorBox, load)));
        acts.appendChild(document.createTextNode(' '));
        acts.appendChild(link('보고서', Api.base + '/api/v1/runs/' + r.runId + '/report.md'));
        acts.appendChild(document.createTextNode(' '));
        const res = link('결과 테이블', '#', 'wb-run-tables-' + r.runId);
        res.addEventListener('click', (e) => {
          e.preventDefault();
          resultRun = r.runId;
          go('tables');
        });
        acts.appendChild(res);
        if (r.status === 'COMPLETED' && r.sourceKind !== 'FRONTEND') {
          acts.appendChild(document.createTextNode(' '));
          acts.appendChild(link('흐름', 'flows.html#run=' + r.runId));
          acts.appendChild(document.createTextNode(' '));
          acts.appendChild(button('AI 재해석', 'btn-sm btn-sec', () => reannotate(r.runId, monitorBox), 'wb-run-reannotate-' + r.runId));
        }
        if (r.status !== 'ACCEPTED' && r.status !== 'RUNNING') {
          acts.appendChild(document.createTextNode(' '));
          acts.appendChild(button('삭제', 'btn-sm btn-danger', () => deleteRun(r.runId, load), 'wb-run-delete-' + r.runId));
        }
        if (r.sourceKind === 'FRONTEND' && r.linkedRunId) {
          const st = r.stats || {};
          if (st.ai && typeof st.ai === 'object' && st.ai.mode === 'LINKED_REANNOTATE') {
            acts.appendChild(document.createTextNode(' '));
            acts.appendChild(button('AI 진행(#' + r.linkedRunId + ')', 'btn-sm btn-sec', () => aiMonitor(r.linkedRunId, monitorBox)));
          }
        }
        row(t, [runLabel(r), r.sourceKind || 'BACKEND', r.sourcePath || r.repoUrl || '', badge(RUN_BADGE, r.status), r.failedStage || r.currentStage || '',
          dt(r.createdAt), dt(r.finishedAt), acts]);
      }
      const wrap = el('div', 'wb-scroll');
      wrap.appendChild(t);
      box.appendChild(wrap);
    };
    load();
    return load;
  }

  function renderFe() {
    const c = card('1. 화면 분석기 실행', '메뉴·화면(JSP/HTML/JS)·이벤트·호출 API를 분석해 메뉴 → 화면 → 백엔드 진입점을 연결합니다. '
      + '백엔드와 같은 소스면 "백엔드와 함께(FULL)", 화면 소스가 따로 있으면 "화면만(FRONTEND)"으로 실행하고 연결할 백엔드 RUN을 고릅니다.');
    if (!needProject(c)) return;
    const f = runForm(c, 'fe');
    const mode = select([['FRONTEND', '화면만 (별도 저장소, 백엔드 RUN 연결)'], ['FULL', '백엔드와 함께 (같은 소스, Java + 화면)']], 'FRONTEND');
    mode.dataset.testid = 'wb-fe-mode';
    const linked = select([['', '(불러오는 중)']], '');
    linked.dataset.testid = 'wb-fe-linked';
    const linkedField = field('연결할 백엔드 RUN', linked);
    f.form.prepend(field('실행 방식', mode), linkedField);
    // the field is a column flexbox: keep the icon inside the label text so it sits beside it
    const aiLabel = f.aiField.querySelector('span');
    const aiHint = helpTip('');
    aiHint.dataset.testid = 'wb-fe-ai-hint';
    aiLabel.appendChild(aiHint);
    // A FRONTEND RUN has no AI stage of its own: its AI option re-annotates the linked BACKEND RUN instead.
    const syncMode = (first) => {
      const feOnly = mode.value === 'FRONTEND';
      linkedField.classList.toggle('hidden', !feOnly);
      const opts = feOnly ? AI_FE_OPTIONS : AI_RUN_OPTIONS;
      // re-annotating a whole BACKEND RUN can take hours: never carry an old "ON" into it on first render
      const prev = first && feOnly ? 'OFF' : f.ai.value;
      f.ai.textContent = '';
      for (const [v, label] of opts) f.ai.appendChild(Object.assign(el('option', null, label), { value: v }));
      f.ai.value = opts.some(([v]) => v === prev) ? prev : opts[0][0];
      aiLabel.firstChild.nodeValue = feOnly ? 'AI (화면 분석 후)' : 'AI';
      const tip = feOnly
        ? '화면만 분석하는 RUN에는 AI 단계가 없습니다(AI는 백엔드 흐름을 해석). "AI 재해석"을 고르면 화면 분석이 끝난 뒤 '
          + '연결한 백엔드 RUN의 모든 흐름을 화면·메뉴 정보와 함께 다시 해석합니다. 흐름이 많으면 오래 걸립니다.'
        : '백엔드와 함께(FULL) 실행하면 같은 RUN의 AI 단계에서 화면·메뉴 정보까지 함께 해석합니다.';
      aiHint.dataset.tip = tip;
      aiHint.setAttribute('aria-label', tip);
    };
    mode.addEventListener('change', () => syncMode(false));
    syncMode(true);
    // a source unit fixes the RUN kind by its role (FRONTEND → 화면만, FULL → 함께)
    f.onUnit((u) => {
      mode.disabled = !!u;
      if (u && mode.value !== u.runKind && (u.runKind === 'FRONTEND' || u.runKind === 'FULL')) {
        mode.value = u.runKind;
        syncMode(false);
      }
    });
    listRuns(['BACKEND', 'FULL']).then((runs) => {
      linked.textContent = '';
      const done = runs.filter((r) => r.status === 'COMPLETED');
      for (const r of done) {
        linked.appendChild(Object.assign(el('option', null, runLabel(r) + ' · ' + (r.sourceName || r.sourcePath || r.repoUrl || '') + ' · ' + dt(r.finishedAt)),
          { value: r.runId }));
      }
      if (!done.length) linked.appendChild(Object.assign(el('option', null, '완료된 백엔드 RUN 없음 — 먼저 2단계 실행'), { value: '' }));
      else if (sys && sys.baseBeRunId && done.some((r) => r.runId === sys.baseBeRunId)) linked.value = String(sys.baseBeRunId);
    }).catch(() => {});
    const mon = el('div', 'wb-monitor hidden');
    const acts = el('div', 'wb-actions');
    let reload = null;
    acts.appendChild(button('화면 분석 실행', null, async () => {
      const err = f.check() || (mode.value === 'FRONTEND' && !linked.value ? '연결할 백엔드 RUN이 필요합니다 (2단계 JavaParser 먼저)' : null);
      if (err) return Tg.info('입력 확인', err);
      const body = { ...f.value(), sourceKind: mode.value };
      if (body.ai === 'AUTO') delete body.ai;
      if (mode.value === 'FRONTEND') body.linkedRunId = Number(linked.value);
      const linkedText = mode.value === 'FRONTEND' ? linked.options[linked.selectedIndex]?.textContent : null;
      if (!(await confirmRun(f, body, mode.value === 'FRONTEND' ? '화면만 (FRONTEND)' : '화면 + 백엔드 (FULL)',
        linkedText ? [['연결 백엔드 RUN', linkedText]] : []))) return;
      if (mode.value === 'FRONTEND' && body.ai === 'ON'
        && !(await confirmReannotate(body.linkedRunId, '화면 분석이 끝나면 '))) return;
      submitRun(body, mon, () => reload && reload());
    }, 'wb-fe-run'));
    c.append(acts, mon);
    menuSourceCard();
    const c2 = card(null);
    reload = runsTable(c2, ['FRONTEND', 'FULL'], mon);
  }

  /** Example menu SELECT: the column aliases the analyzer reads (MENU_ID, PARENT_MENU_ID, MENU_NAME, ...). */
  const MENU_QUERY_EXAMPLE = [
    '-- 대상 시스템의 메뉴 테이블에 맞게 고치세요. 열 이름(별칭)은 아래처럼 맞춥니다.',
    '-- 예) 메뉴 URL이 리소스 테이블에 따로 있는 구조 (TB_COSY_MENU / TB_COSY_MENU_RSC / TB_COSY_RSC)',
    'SELECT M.MENU_ID,',
    '       M.UPPER_MENU_ID  AS PARENT_MENU_ID,',
    '       M.MENU_NM        AS MENU_NAME,',
    '       M.MENU_LEVEL,',
    '       MAX(R.RSC_PTTRN) AS ENTRY_URL,',
    '       M.SORT_SN        AS SORT_ORDER,',
    '       M.USE_AT         AS USE_YN',
    '  FROM TB_COSY_MENU M',
    '  LEFT JOIN TB_COSY_MENU_RSC MR ON MR.MENU_ID = M.MENU_ID AND MR.MAIN_AT = \'Y\'',
    '  LEFT JOIN TB_COSY_RSC R       ON R.RSC_ID = MR.RSC_ID AND R.USE_AT = \'Y\'',
    ' WHERE M.USE_AT = \'Y\'',
    ' GROUP BY M.MENU_ID, M.UPPER_MENU_ID, M.MENU_NM, M.MENU_LEVEL, M.SORT_SN, M.USE_AT',
    ' ORDER BY M.MENU_LEVEL, M.SORT_SN',
  ].join('\n');

  /**
   * Per-project menu source: the CSV stored for the project wins over the server-wide menu setting.
   * It is filled by uploading a CSV or by running a menu SELECT on the target DB (read-only).
   */
  function menuSourceCard() {
    const p = project();
    const c = card('메뉴 원천 (프로젝트 ' + p + ')', '화면 분석은 메뉴 → 화면 연결에 메뉴 목록을 씁니다. 메뉴가 DB 테이블에 있는 시스템은 '
      + '대상 DB에서 메뉴 SELECT를 실행해 저장하고, 따로 정리한 표가 있으면 CSV로 올립니다. 저장한 메뉴는 이 프로젝트의 다음 화면 분석부터 쓰입니다.');
    c.dataset.testid = 'wb-menu-card';
    const status = el('div');
    const tabs = el('div', 'wb-actions');
    const body = el('div');
    c.append(status, tabs, body);

    let current = null;
    const load = () => Api.get('/api/v1/projects/' + enc(p) + '/fe/menus/source').then((s) => {
      current = s;
      drawStatus(s);
    }).catch((e) => {
      status.textContent = '';
      status.appendChild(el('p', 'tg-err', e.message));
    });

    function drawStatus(s) {
      status.textContent = '';
      const b = el('div', 'uf-banner ' + (s.uploaded ? 'info' : 'warn'));
      b.appendChild(el('span', null, s.uploaded
        ? '저장된 메뉴: ' + s.menus + '건 (URL 있는 메뉴 ' + s.withEntryUrl + '건) · 저장 ' + dt(s.updatedAt)
        : '저장된 메뉴 없음 — 서버 기본 설정(' + s.serverSource + (s.serverSource === 'FILE' ? ', 소스 경로의 ' + s.serverFile : '') + ')을 씁니다. '
          + '메뉴가 DB에 있으면 아래 [DB 쿼리로 가져오기]를 쓰세요.'));
      status.appendChild(b);
      if (s.uploaded) {
        const a = el('div', 'wb-actions');
        a.appendChild(button('메뉴 미리보기', 'btn-sec btn-sm', () => preview(s), 'wb-menu-preview'));
        a.appendChild(button('저장된 메뉴 삭제', 'btn-danger btn-sm', async () => {
          if (!Tg.needUser()) return;
          if (!confirm('프로젝트 ' + p + '의 저장된 메뉴를 삭제할까요? 다음 분석부터 서버 기본 설정을 씁니다.')) return;
          try {
            await Api.del('/api/v1/projects/' + enc(p) + '/fe/menus');
            load();
          } catch (e) {
            Tg.showError(e);
          }
        }, 'wb-menu-delete'));
        status.appendChild(a);
      }
    }

    function preview(s) {
      const box = el('div');
      const t = table(['메뉴 ID', '상위', '레벨', '메뉴명', '진입 URL', '순서']);
      for (const m of s.preview || []) row(t, [m.menuId, m.parentMenuId, m.menuLevel, m.menuName, m.entryUrl, m.sortOrder]);
      const sc = el('div', 'wb-scroll');
      sc.appendChild(t);
      box.appendChild(sc);
      if ((s.preview || []).length < s.menus) box.appendChild(el('p', 'muted', '처음 ' + s.preview.length + '건만 표시'));
      Tg.dialog('저장된 메뉴 (' + s.menus + '건)', box, [], null, true);
    }

    function drawQuery() {
      body.textContent = '';
      const st = el('div');
      body.appendChild(st);
      Api.get('/api/v1/workbench/target-db').then((d) => {
        if (!d.enabled) {
          const w = el('div', 'uf-banner warn');
          w.appendChild(el('span', null, '대상 DB가 설정되지 않았습니다. (메뉴 테이블을 읽을 수 있는 읽기 전용 계정) '));
          w.appendChild(targetDbSettingsLink());
          st.appendChild(w);
        } else {
          st.appendChild(el('p', 'muted', '대상 DB: ' + d.url + (d.username ? ' (' + d.username + ')' : '') + ' · 읽기 전용으로 실행합니다.'));
        }
      }).catch(() => {});
      const area = el('textarea', 'tg-code');
      area.spellcheck = false;
      area.rows = 14;
      area.dataset.testid = 'wb-menu-sql';
      area.value = (current && current.query) || localStorage.getItem('TM_WB_MENU_SQL_' + p) || MENU_QUERY_EXAMPLE;
      area.addEventListener('input', () => localStorage.setItem('TM_WB_MENU_SQL_' + p, area.value));
      body.appendChild(field('메뉴 SELECT (열: MENU_ID, PARENT_MENU_ID, MENU_NAME, MENU_LEVEL, ENTRY_URL, SORT_ORDER, USE_YN — UPPER_MENU_ID, MENU_NM, USE_AT 등도 인식)', area));
      const out = el('div');
      const a = el('div', 'wb-actions');
      a.appendChild(button('미리 실행 (저장 안 함)', 'btn-sec', async () => {
        if (!Tg.needUser()) return;
        out.textContent = '';
        try {
          const r = await Api.post('/api/v1/workbench/sql/execute', { sql: stripComments(area.value), binds: {}, projectCode: project() || undefined });
          const t = table(r.columns.map((x) => x.name));
          r.rows.forEach((x) => row(t, x));
          const sc = el('div', 'wb-scroll');
          sc.appendChild(t);
          out.append(el('p', 'muted', r.rowCount + '행' + (r.truncated ? ' (화면 표시 제한까지만)' : '') + ' · ' + r.elapsedMs + 'ms'), sc);
        } catch (e) {
          Tg.showError(e, '실행 실패');
        }
      }, 'wb-menu-try'));
      a.appendChild(button('실행해서 메뉴로 저장', null, async () => {
        if (!Tg.needUser()) return;
        try {
          const r = await Api.post('/api/v1/projects/' + enc(p) + '/fe/menus/import-query', { sql: stripComments(area.value) });
          Tg.info('메뉴 저장', '메뉴 ' + r.menus + '건 저장 (URL 있는 메뉴 ' + r.withEntryUrl + '건, 조회 ' + r.rows + '행). 다음 화면 분석부터 적용됩니다.');
          load();
        } catch (e) {
          Tg.showError(e, '메뉴 저장 실패');
        }
      }, 'wb-menu-import-query'));
      a.appendChild(button('예시로 되돌리기', 'btn-sec btn-sm', () => {
        area.value = MENU_QUERY_EXAMPLE;
        localStorage.removeItem('TM_WB_MENU_SQL_' + p);
      }));
      body.append(a, out);
    }

    function drawCsv() {
      body.textContent = '';
      body.appendChild(el('p', 'muted', 'CSV(UTF-8 또는 MS949, 첫 행은 열 이름). 열 이름: MENU_ID, PARENT_MENU_ID, MENU_NAME, MENU_LEVEL, ENTRY_URL, '
        + 'SORT_ORDER, USE_YN 또는 메뉴ID·상위메뉴ID·메뉴명·메뉴URL·사용여부 같은 한글 열 이름. 엑셀은 CSV로 저장해 올리세요.'));
      const file = el('input');
      file.type = 'file';
      file.accept = '.csv,.txt,text/csv';
      file.dataset.testid = 'wb-menu-file';
      const a = el('div', 'wb-actions');
      a.appendChild(file);
      a.appendChild(button('CSV 올리기', null, async () => {
        if (!file.files.length) return Tg.info('입력 확인', 'CSV 파일을 고르세요.');
        if (!Tg.needUser()) return;
        const fd = new FormData();
        fd.append('file', file.files[0]);
        try {
          const r = await Api.upload('/api/v1/projects/' + enc(p) + '/fe/menus/import', fd);
          Tg.info('메뉴 저장', '메뉴 ' + r.menus + '건 저장 (URL 있는 메뉴 ' + r.withEntryUrl + '건). 다음 화면 분석부터 적용됩니다.');
          load();
        } catch (e) {
          Tg.showError(e, 'CSV 업로드 실패');
        }
      }, 'wb-menu-upload'));
      body.appendChild(a);
    }

    const tabBtn = (label, fn, testid) => {
      const b = button(label, 'btn-sec btn-sm', () => {
        tabs.querySelectorAll('button').forEach((x) => x.classList.toggle('active', x === b));
        fn();
      }, testid);
      tabs.appendChild(b);
      return b;
    };
    tabBtn('DB 쿼리로 가져오기', drawQuery, 'wb-menu-tab-query');
    tabBtn('CSV 올리기', drawCsv, 'wb-menu-tab-csv');
    load();
  }

  /** Drops -- line comments and blank lines so a commented example still runs as one SELECT. */
  function stripComments(sql) {
    return sql.split('\n').filter((l) => !/^\s*--/.test(l)).join('\n').trim();
  }

  function renderJava() {
    const c = card('2. JavaParser 실행', 'Java 소스(Controller·Service·Mapper)와 MyBatis SQL을 분석해 진입점별 호출 흐름(업무 흐름)을 만듭니다. '
      + '완료되면 3단계에서 분석 결과를, 4단계에서 흐름을 검토·확정합니다.');
    if (!needProject(c)) return;
    const f = runForm(c, 'java');
    // with business modules the AI runs per module afterwards ([AI 재해석]); the static analysis stays whole-system
    Tg.modules(project()).then((mods) => {
      if (!mods.length) return;
      const saved = JSON.parse(localStorage.getItem('TM_WB_java') || '{}');
      if (!saved.ai) f.ai.value = 'OFF';
      const hint = helpTip('업무 모듈 ' + mods.length + '개가 등록된 시스템입니다. 정적 분석은 "AI 끄기"로 시스템 전체를 실행하고, '
        + 'AI 해석은 완료 후 아래 RUN 목록의 [AI 재해석]에서 업무 모듈 단위로 나눠 실행하세요.');
      hint.dataset.testid = 'wb-java-module-hint';
      f.aiField.querySelector('span').appendChild(hint);
    });
    const fe = input('checkbox');
    fe.dataset.testid = 'wb-java-full';
    const l = el('label', 'tg-field inline');
    l.append(fe, el('span', null, '같은 소스의 화면(JSP/JS)도 함께 분석 (FULL)'));
    l.classList.add('full');
    f.form.appendChild(l);
    // a source unit fixes the kind by its role (FULL unit → FULL, BACKEND / COMMON unit → BACKEND)
    f.onUnit((u) => {
      fe.disabled = !!u;
      if (u) fe.checked = u.runKind === 'FULL';
    });
    const mon = el('div', 'wb-monitor hidden');
    const acts = el('div', 'wb-actions');
    let reload = null;
    acts.appendChild(button('JavaParser 실행', null, async () => {
      const err = f.check();
      if (err) return Tg.info('입력 확인', err);
      const body = { ...f.value(), sourceKind: fe.checked ? 'FULL' : 'BACKEND' };
      if (body.ai === 'AUTO') delete body.ai;
      if (!(await confirmRun(f, body, fe.checked ? '백엔드 + 화면 (FULL)' : '백엔드 (BACKEND)'))) return;
      submitRun(body, mon, () => reload && reload());
    }, 'wb-java-run'));
    c.append(acts, mon);
    const c2 = card(null);
    reload = runsTable(c2, ['BACKEND', 'FULL'], mon);
  }

  // ================================================================== 3 analysis result tables

  const TABLE_GROUPS = [['RUN', 'RUN · 이슈'], ['BACKEND', '백엔드 (JavaParser)'], ['FRONTEND', '화면 분석'], ['AI', 'AI 주석']];
  let resultRun = null;

  /** Read-only browser of the analysis result tables (TESTMGR) of one RUN: table list with counts, paged rows. */
  async function renderTables() {
    const c = card('3. 분석 결과 조회', '화면 분석·JavaParser 결과가 저장된 테이블을 RUN별로 조회·수정합니다. '
      + '열 머리에 마우스를 올리면 열 설명이 보이고, 열 머리를 누르면 정렬합니다. 행을 누르면 전체 값을 보고 고쳐 저장할 수 있습니다.');
    if (!needProject(c)) return;
    const runSel = select([['', '(불러오는 중)']], '');
    runSel.dataset.testid = 'wb-tables-run';
    // the selector lists categories only; the screens / units of the chosen category go to the grid below it
    const catSel = select([['', '전체 화면']], '');
    catSel.dataset.testid = 'wb-tables-group';
    const groupList = el('div', 'wb-group-list hidden');
    groupList.dataset.testid = 'wb-group-list';
    const groupInfo = el('div', 'wb-group-info');
    const head = el('div', 'wb-form');
    head.appendChild(field('RUN', runSel));
    head.appendChild(field(' ', catSel));
    c.appendChild(head);
    c.append(groupList, groupInfo);
    const grid = el('div', 'wb-tables');
    const side = el('div', 'wb-tables-side');
    const main = el('div', 'wb-tables-main');
    grid.append(side, main);
    c.appendChild(grid);

    let runs;
    try {
      runs = await listRuns(['BACKEND', 'FULL', 'FRONTEND']);
    } catch (e) {
      side.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    runSel.textContent = '';
    if (!runs.length) {
      runSel.appendChild(Object.assign(el('option', null, 'RUN 없음 — 1·2단계에서 먼저 분석을 실행하세요'), { value: '' }));
      return;
    }
    for (const r of runs) {
      runSel.appendChild(Object.assign(el('option', null, runLabel(r) + ' · ' + (r.sourceKind || 'BACKEND') + ' · ' + (RUN_BADGE[r.status] || [r.status])[0]
        + ' · ' + (r.sourcePath || r.repoUrl || '') + ' · ' + dt(r.createdAt)), { value: r.runId }));
    }
    // explicit RUN (link, hash) > the system's baseline screen RUN > baseline backend RUN > latest
    const want = resultRun || Number(new URLSearchParams(location.hash.slice(1)).get('run')) || (sys && (sys.baseFeRunId || sys.baseBeRunId));
    runSel.value = runs.some((r) => r.runId === want) ? String(want) : String(runs[0].runId);

    const state = { table: null, col: '', q: '', sort: '', desc: false, page: 0, size: 100, group: '', cat: '' };
    let groups = [];
    let units = []; // API / JOB function units (TB_FUNC_UNIT)

    const GROUP_CAT = { COMMON: '공통', LAYOUT: '레이아웃', ERROR: '오류', INCLUDE: '부분화면', POPUP: '팝업', ETC: '메뉴 없는 업무 화면', DEV: '개발용' };

    const jspPath = (s) => String(s || '').replace(/^WEB-INF\/jsp\//, '');

    /** Category key of a screen group or function unit: MENU, COM:<category>, API or JOB. */
    function catOf(id) {
      const g = groups.find((x) => x.groupId === id);
      if (g) return g.kind === 'MENU' ? 'MENU' : 'COM:' + g.category;
      const u = units.find((x) => x.unitId === id);
      return u ? u.kind : '';
    }

    /** Headers and rows ({id, cells}) of one category, for the grid under the selector. */
    function catItems(cat) {
      if (cat === 'MENU') {
        return {
          headers: ['구분 ID', '화면명', '메뉴 ID', '진입 URL', 'JSP'],
          rows: groups.filter((g) => g.kind === 'MENU').map((g) => ({ id: g.groupId,
            cells: [g.groupId, g.name || '', g.menuId || '', g.entryUrl || '', g.own + (g.shared ? ' + 공유 ' + g.shared : '')] })),
        };
      }
      if (cat === 'API' || cat === 'JOB') {
        return {
          headers: ['단위 ID', '이름', '모듈', '진입', '메서드'],
          rows: units.filter((u) => u.kind === cat).map((u) => ({ id: u.unitId,
            cells: [u.unitId, u.name || '', u.moduleCode || '', u.entryKey || '', u.methodCount] })),
        };
      }
      const key = cat.slice(4);
      return {
        headers: ['구분 ID', '화면 (JSP)'],
        rows: groups.filter((g) => g.kind === 'COMMON' && g.category === key).map((g) => ({ id: g.groupId, cells: [g.groupId, jspPath(g.name)] })),
      };
    }

    /** Grid of the screens / units in the selected category; a row click filters the tables by it. */
    function drawGroupList() {
      groupList.textContent = '';
      groupList.classList.toggle('hidden', !state.cat);
      if (!state.cat) return;
      const { headers, rows } = catItems(state.cat);
      const t = table(headers);
      t.classList.add('wb-group-table');
      for (const r of rows) {
        const tr = row(t, r.cells);
        tr.dataset.testid = 'wb-group-' + r.id;
        tr.classList.toggle('on', r.id === state.group);
        tr.addEventListener('click', () => pickGroup(r.id === state.group ? '' : r.id));
      }
      groupList.appendChild(t);
      const on = t.querySelector('tr.on');
      if (on) on.scrollIntoView({ block: 'nearest' });
    }

    /** Categories of the RUN's screen groups (SCR_ menu screens, COM_ others by category) and function units into the selector. */
    async function loadGroups() {
      catSel.textContent = '';
      catSel.appendChild(Object.assign(el('option', null, '전체 화면'), { value: '' }));
      try {
        groups = await Api.get('/api/v1/runs/' + resultRun + '/screen-groups');
      } catch (e) {
        groups = [];
      }
      // function units that are not screens (API bundles, batch jobs): backend tables are filtered by their methods
      try {
        units = (await Api.get('/api/v1/runs/' + resultRun + '/func-units')).filter((u) => u.kind === 'API' || u.kind === 'JOB');
      } catch (e) {
        units = [];
      }
      if (!groups.length) {
        catSel.appendChild(Object.assign(el('option', null, '(화면 구분 없음 — 아래에서 만들기)'), { value: '', disabled: true }));
      }
      const opt = (value, label, n) => {
        if (n) catSel.appendChild(Object.assign(el('option', null, label + ' (' + n + ')'), { value }));
      };
      opt('MENU', '메뉴 화면', groups.filter((g) => g.kind === 'MENU').length);
      for (const cat of Object.keys(GROUP_CAT)) {
        opt('COM:' + cat, '메뉴 외 화면 · ' + GROUP_CAT[cat], groups.filter((g) => g.kind === 'COMMON' && g.category === cat).length);
      }
      opt('API', 'API 기능 단위', units.filter((u) => u.kind === 'API').length);
      opt('JOB', '배치 작업', units.filter((u) => u.kind === 'JOB').length);
      if (state.group && !catOf(state.group)) state.group = '';
      if (state.group) state.cat = catOf(state.group);
      if (![...catSel.options].some((o) => o.value === state.cat)) state.cat = '';
      catSel.value = state.cat;
      drawGroupList();
    }

    function showGroupInfo() {
      groupInfo.textContent = '';
      const g = groups.find((x) => x.groupId === state.group);
      const u = units.find((x) => x.unitId === state.group);
      if (u) {
        groupInfo.appendChild(el('b', null, [u.unitId, u.name, u.moduleCode, u.entryKey].filter(Boolean).join(' · ')));
        groupInfo.appendChild(el('span', 'muted', ' — 이 단위의 진입 메서드와 호출 메서드에 딸린 백엔드 행만 보입니다.'));
        return;
      }
      if (!groups.length && !units.length) {
        groupInfo.appendChild(el('span', 'muted', '이 RUN에는 화면 구분이 없습니다. '));
        groupInfo.appendChild(button('화면 구분 만들기', 'btn-sm btn-sec', async () => {
          try {
            await Api.post('/api/v1/runs/' + resultRun + '/screen-groups/rebuild');
            await loadGroups();
            loadTables();
          } catch (e) {
            groupInfo.appendChild(el('span', 'tg-err', ' ' + e.message));
          }
        }, 'wb-group-rebuild'));
        groupInfo.appendChild(el('span', 'muted', ' 메뉴 화면은 백엔드 RUN과 연결해 분석한 화면 RUN(FRONTEND 연결 또는 FULL)에서 나옵니다.'));
        return;
      }
      if (!g) return;
      const parts = g.kind === 'MENU'
        ? [g.groupId, g.name, g.menuId, g.entryUrl || '', '소속 JSP ' + g.own + '개' + (g.shared ? ', 함께 쓰는 JSP ' + g.shared + '개' : '')]
        : [g.groupId, GROUP_CAT[g.category] || g.category, g.name];
      groupInfo.appendChild(el('b', null, parts.filter(Boolean).join(' · ')));
      groupInfo.appendChild(el('span', 'muted', ' — 화면(JSP)에 딸린 행만 보입니다. 백엔드·AI 테이블은 화면 구분과 무관해 회색으로 표시됩니다.'));
      if (g.mainScreenId) {
        groupInfo.appendChild(document.createTextNode(' '));
        groupInfo.appendChild(button('화면 열기', 'btn-sm btn-sec', () => openScreenDialog(g.mainScreenId), 'wb-group-open'));
      }
    }

    /** Selects a screen group (from the selector or a SCR_/COM_ cell link). */
    function pickGroup(id) {
      state.group = id || '';
      if (state.group) state.cat = catOf(state.group) || state.cat;
      catSel.value = state.cat;
      Object.assign(state, { page: 0 });
      drawGroupList();
      loadTables();
    }

    let tableList = [];
    async function loadTables() {
      resultRun = Number(runSel.value);
      const h = new URLSearchParams(location.hash.slice(1));
      h.set('run', resultRun);
      if (state.group) h.set('group', state.group);
      else h.delete('group');
      if (state.cat && !state.group) h.set('cat', state.cat);
      else h.delete('cat');
      history.replaceState(null, '', '#' + h.toString());
      side.textContent = '';
      main.textContent = '';
      showGroupInfo();
      let list;
      try {
        list = await Api.get('/api/v1/runs/' + resultRun + '/tables' + (state.group ? '?screenGroup=' + enc(state.group) : ''));
      } catch (e) {
        side.appendChild(el('p', 'tg-err', e.message));
        return;
      }
      tableList = list;
      for (const [g, label] of TABLE_GROUPS) {
        const items = list.filter((t) => t.group === g);
        if (!items.length) continue;
        side.appendChild(el('h4', null, label));
        const ul = el('ul');
        let section = null;
        for (const t of items) {
          // sub-heading of the change detection entries: ▸ 변경 영향도 (기준 #95 대비)
          if (t.section && t.section !== section) {
            const h = el('li', 'wb-section');
            h.dataset.testid = 'wb-section-' + g;
            h.append(el('span', null, '▸ ' + t.section), el('em', null, t.sectionNote ? ' (' + t.sectionNote + ')' : ''));
            ul.appendChild(h);
          }
          section = t.section || null;
          const li = el('li', (t.rows ? '' : 'empty') + (state.table === t.name ? ' on' : '') + (t.filtered === false ? ' na' : ''));
          li.dataset.testid = 'wb-table-' + t.name;
          if (t.section) li.classList.add('sec-item');
          li.title = t.name + (t.error ? ' — ' + t.error : '') + (t.filtered === false ? ' — 화면 구분과 무관 (RUN 전체 행)' : '');
          li.append(el('span', null, t.label), el('b', null, t.rows == null ? '-' : Number(t.rows).toLocaleString()));
          li.addEventListener('click', () => {
            side.querySelectorAll('li').forEach((x) => x.classList.toggle('on', x === li));
            Object.assign(state, { table: t.name, col: '', q: '', sort: '', desc: false, page: 0 });
            loadRows();
          });
          ul.appendChild(li);
          // per-value sub-items (screen link: 화면 연결 / 미호출 함수 / 서버 호출 / 화면 없음); a click lists those rows
          for (const b of t.breakdown || []) {
            const sub = el('li', 'sub' + (b.rows ? '' : ' empty'));
            sub.dataset.testid = 'wb-table-' + t.name + '-' + b.value;
            sub.title = b.col + ' = ' + b.value;
            sub.append(el('span', null, '└ ' + b.label), el('b', null, Number(b.rows).toLocaleString()));
            sub.addEventListener('click', () => {
              side.querySelectorAll('li').forEach((x) => x.classList.toggle('on', x === sub));
              Object.assign(state, { table: t.name, col: b.col, q: b.q, sort: '', desc: false, page: 0 });
              loadRows();
            });
            ul.appendChild(sub);
          }
        }
        side.appendChild(ul);
      }
      const first = state.table && list.some((t) => t.name === state.table && (t.rows || state.group)) ? state.table
        : (list.find((t) => t.group !== 'RUN' && t.rows && t.filtered !== false) || list[0]).name;
      state.table = first;
      side.querySelectorAll('li').forEach((x) => x.classList.toggle('on', x.dataset.testid === 'wb-table-' + first));
      loadRows();
    }

    function query(extra) {
      const p = new URLSearchParams();
      if (state.q) p.set('q', state.q);
      if (state.q && state.col) p.set('col', state.col);
      if (state.group) p.set('screenGroup', state.group);
      if (state.sort) {
        p.set('sort', state.sort);
        if (state.desc) p.set('desc', 'true');
      }
      Object.entries(extra || {}).forEach(([k, v]) => p.set(k, v));
      return p.toString();
    }

    async function loadRows() {
      main.textContent = '';
      if (floatTip) floatTip.style.display = 'none';
      const base = '/api/v1/runs/' + resultRun + '/tables/' + enc(state.table);
      let r;
      try {
        // the menu tree is read whole (up to 500 rows) so folding does not stop at a page edge
        const treeSize = state.table === 'TB_FE_MENU' && !state.sort ? 500 : state.size;
        r = await Api.get(base + '?' + query({ page: state.page, size: treeSize }));
      } catch (e) {
        main.appendChild(el('p', 'tg-err', e.message));
        return;
      }
      main.appendChild(el('h3', null, r.label + ' '));
      main.lastChild.appendChild(el('span', 'muted', r.table + ' · ' + Number(r.total).toLocaleString() + '행'
        + (r.groupApplied ? ' · ' + r.screenGroup : '')));
      if (r.screenGroup && !r.groupApplied) {
        main.appendChild(el('p', 'muted', '이 테이블은 화면 구분과 무관해 RUN 전체 행을 보여줍니다.'));
      }
      const entry = tableList.find((x) => x.name === state.table);
      if (entry && entry.section) main.appendChild(impactSummaryBox(entry));

      const bar = el('div', 'wb-actions');
      const colSel = select([['', '전체 문자 열']].concat(r.columns.map((x) => [x.name, x.name + (x.comment ? ' (' + x.comment + ')' : '')])), state.col);
      colSel.dataset.testid = 'wb-tables-col';
      const q = input('search', state.q);
      q.placeholder = '포함 검색 (대소문자 무시)';
      q.dataset.testid = 'wb-tables-q';
      const search = () => {
        Object.assign(state, { col: colSel.value, q: q.value.trim(), page: 0 });
        loadRows();
      };
      q.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') search();
      });
      const sizeSel = select([['50', '50행'], ['100', '100행'], ['200', '200행'], ['500', '500행']], String(state.size));
      sizeSel.addEventListener('change', () => {
        Object.assign(state, { size: Number(sizeSel.value), page: 0 });
        loadRows();
      });
      const pages = Math.max(1, Math.ceil(r.total / r.size));
      const prev = button('◀', 'btn-sec btn-sm', () => {
        state.page -= 1;
        loadRows();
      });
      prev.disabled = state.page <= 0;
      const next = button('▶', 'btn-sec btn-sm', () => {
        state.page += 1;
        loadRows();
      });
      next.disabled = state.page + 1 >= pages;
      const csvLink = link('CSV 내려받기', Api.base + base + '/csv?' + query(), 'wb-tables-csv');
      bar.append(colSel, q, button('검색', 'btn-sm', search, 'wb-tables-search'), sizeSel, prev,
        el('span', 'muted', (state.page + 1) + ' / ' + pages + ' 쪽'), next, csvLink);
      main.appendChild(bar);

      if (!r.rows.length) {
        main.appendChild(el('p', 'muted', state.q ? '검색 결과가 없습니다.' : r.groupApplied ? '이 화면 구분에는 행이 없습니다.' : '이 RUN에는 행이 없습니다.'));
        return;
      }
      const t = el('table', 'wb-table wb-result');
      const hr = el('tr');
      const noTh = el('th', 'wb-rowno', 'No');
      noTh.title = '전체 결과에서 몇 번째 행인지 (정렬·검색·화면 구분 기준)';
      hr.appendChild(noTh);
      r.columns.forEach((col) => {
        const th = el('th');
        th.title = col.name + ' · ' + col.type + (col.comment ? '\n' + col.comment : '');
        th.appendChild(el('span', null, col.name + (state.sort === col.name ? (state.desc ? ' ▼' : ' ▲') : '')));
        if (col.comment) th.appendChild(headTip(col.comment));
        if (!/LOB/.test(col.type)) {
          th.classList.add('sortable');
          th.addEventListener('click', () => {
            if (state.sort === col.name) state.desc = !state.desc;
            else Object.assign(state, { sort: col.name, desc: false });
            state.page = 0;
            loadRows();
          });
        }
        hr.appendChild(th);
      });
      t.appendChild(hr);
      const tree = r.tree ? menuTree(r) : null;
      const unusedCol = r.columns.findIndex((c) => c.name === 'UNUSED_HINT');
      for (const [ri, rowVals] of r.rows.entries()) {
        const tr = el('tr');
        // an UNLINKED endpoint no screen source even names: shown in red (TB_FE_ENDPOINT_LINK.UNUSED_HINT)
        const unused = unusedCol >= 0 && rowVals[unusedCol] != null ? String(rowVals[unusedCol]) : null;
        if (unused) tr.classList.add('wb-row-unused');
        tr.appendChild(el('td', 'wb-rowno', String(r.page * r.size + ri + 1)));
        rowVals.forEach((v, i) => {
          const s = v == null ? '' : String(v);
          const td = el('td', v == null ? 'null' : null, s.length > 120 ? s.slice(0, 120) + '…' : s);
          if (s.length > 24) td.title = s.slice(0, 2000);
          if (unused && i === unusedCol) td.classList.add('wb-unused-text');
          // impact level: A red, B orange, C blue, D grey (TB_IMPACT_ITEM.IMPACT_LEVEL)
          if (r.columns[i].name === 'IMPACT_LEVEL' && /^[ABCD]$/.test(s)) {
            td.textContent = '';
            td.appendChild(el('span', 'wb-level wb-level-' + s, { A: 'A 직접', B: 'B 영향', C: 'C 간접', D: 'D 참고' }[s]));
          }
          // link risk severity (TB_IMPACT_RISK.SEVERITY): same colours as levels A / B / C
          if (r.columns[i].name === 'SEVERITY' && /^(HIGH|MEDIUM|LOW)$/.test(s)) {
            td.textContent = '';
            td.appendChild(el('span', 'wb-level wb-level-' + { HIGH: 'A', MEDIUM: 'B', LOW: 'C' }[s], { HIGH: '높음', MEDIUM: '보통', LOW: '낮음' }[s]));
          }
          if (unused && r.columns[i].name === 'LINK_STATUS') {
            const badge = el('span', 'wb-unused-badge', '미사용 추정');
            badge.title = unused;
            td.append(' ', badge);
          }
          if (v != null && /(^|_)SCREEN_ID$/.test(r.columns[i].name)) {
            td.textContent = '';
            const a = el('a', 'wb-screen-link', s);
            a.title = '대상 시스템에서 이 화면 열기';
            a.dataset.testid = 'wb-screen-open-' + s;
            a.addEventListener('click', (e) => {
              e.stopPropagation();
              openScreenDialog(Number(v));
            });
            td.appendChild(a);
          } else if (v != null && /(^|_)GROUP_ID$/.test(r.columns[i].name) && /^(SCR|COM)_\d+$/.test(s)) {
            td.textContent = '';
            const a = el('a', 'wb-screen-link', s);
            a.title = '이 화면 구분으로 결과 보기';
            a.addEventListener('click', (e) => {
              e.stopPropagation();
              pickGroup(s);
            });
            td.appendChild(a);
          }
          tr.appendChild(td);
        });
        const rid = (r.rids || [])[r.rows.indexOf(rowVals)];
        tr.addEventListener('click', () => rowDialog(r, rowVals, rid));
        if (tree) tree.decorate(tr, rowVals);
        t.appendChild(tr);
      }
      if (tree) main.appendChild(tree.bar);
      const sc = el('div', 'wb-scroll wb-result-scroll');
      sc.appendChild(t);
      main.appendChild(sc);
    }

    /**
     * Menu table in tree order: MENU_NAME indented by level, a row with children folds or unfolds when its name
     * is clicked, and a bar shows the tree down to a level. Rows must come parent first (backend tree order).
     */
    function menuTree(r) {
      const ix = (n) => r.columns.findIndex((c) => c.name === n);
      const iId = ix('MENU_ID');
      const iParent = ix('PARENT_MENU_ID');
      const iLevel = ix('MENU_LEVEL');
      const iName = ix('MENU_NAME');
      if (iId < 0 || iParent < 0 || iName < 0) return null;
      const parents = new Set(r.rows.map((v) => v[iParent]).filter((v) => v != null));
      const collapsed = new Set();
      const rows = [];
      const refresh = () => {
        const hidden = new Set();
        for (const row of rows) {
          const hide = row.parent != null && (hidden.has(row.parent) || collapsed.has(row.parent));
          row.tr.style.display = hide ? 'none' : '';
          if (hide && row.id != null) hidden.add(row.id);
          if (row.icon) row.icon.textContent = collapsed.has(row.id) ? '▸' : '▾';
        }
      };
      const showTo = (level) => {
        collapsed.clear();
        rows.forEach((row) => { if (row.icon && row.lv >= level) collapsed.add(row.id); });
        refresh();
      };
      const decorate = (tr, v) => {
        const id = v[iId];
        const lv = Math.max(1, Number(iLevel < 0 ? 1 : v[iLevel]) || 1);
        const hasKids = id != null && parents.has(id);
        const td = tr.children[iName + 1];
        const name = v[iName] == null ? '' : String(v[iName]);
        td.textContent = '';
        td.classList.add('wb-menu-name');
        td.style.paddingLeft = (0.5 + (lv - 1) * 1.5) + 'rem';
        const icon = hasKids ? el('span', 'wb-fold-icon', '▾') : null;
        if (icon) td.appendChild(icon);
        td.append((lv > 1 && !hasKids ? '└ ' : '') + name);
        if (lv === 1) tr.classList.add('wb-menu-top');
        if (hasKids) {
          td.classList.add('wb-menu-fold');
          td.title = '클릭하면 하위 메뉴를 접거나 펼칩니다';
          td.addEventListener('click', (e) => {
            e.stopPropagation();
            if (collapsed.has(id)) collapsed.delete(id); else collapsed.add(id);
            refresh();
          });
        }
        rows.push({ id, parent: v[iParent], lv, tr, icon });
      };
      const bar = el('div', 'wb-actions wb-fold-bar');
      bar.append(el('span', 'muted', '메뉴 구조 보기:'),
        button('수준 1만', 'btn-sec btn-sm', () => showTo(1), 'wb-menu-fold-1'),
        button('수준 2까지', 'btn-sec btn-sm', () => showTo(2), 'wb-menu-fold-2'),
        button('모두 펼치기', 'btn-sec btn-sm', () => showTo(99), 'wb-menu-fold-all'),
        el('span', 'muted', '▾ 메뉴명을 누르면 접고 펼칩니다 · 열 제목을 눌러 정렬하면 트리 보기가 풀립니다'));
      return { decorate, bar };
    }

    /**
     * Opens a screen of the RUN in the target system: base URL (a test environment of the RUN's project or
     * typed, remembered per project) + one of the candidate paths the backend found (or a typed path).
     */
    async function openScreenDialog(screenId) {
      const run = runs.find((x) => x.runId === resultRun) || {};
      const proj = run.projectCode || project();
      let info;
      let envs = [];
      try {
        [info, envs] = await Promise.all([
          Api.get('/api/v1/runs/' + resultRun + '/screens/' + screenId + '/urls'),
          Api.get('/api/v1/projects/' + enc(proj) + '/test-envs').then((x) => x.envs || []).catch(() => []),
        ]);
      } catch (e) {
        Tg.dialog('화면 열기', el('p', 'tg-err', e.message), [['닫기', true]]);
        return;
      }
      const s = info.screen;
      const box = el('div', 'wb-screen-open');
      box.appendChild(el('p', null, (s.screenName ? s.screenName + ' · ' : '') + (s.filePath || s.screenKey)));
      const desc = info.description;
      if (desc && desc.summary) {
        const d = el('div', 'wb-screen-desc');
        d.dataset.testid = 'wb-screen-desc';
        d.appendChild(el('h4', null, '기능 설명'));
        d.appendChild(el('p', null, desc.summary));
        if ((desc.points || []).length) {
          const ul = el('ul', 'muted');
          // how the screen is chosen (request parameter) is the key to opening it: shown in bold blue
          for (const p of desc.points) ul.appendChild(el('li', p.startsWith('화면 선택 방식:') ? 'wb-desc-key' : null, p));
          d.appendChild(ul);
        }
        box.appendChild(d);
      }

      const baseKey = 'TM_SCREEN_BASE_' + proj;
      // the system's default environment first (system management › 실행 환경), then the last typed address
      const sysInfo = await Tg.systemInfo(proj);
      const defEnv = sysInfo && (sysInfo.envs || []).find((x) => x.isDefault);
      const base = input('text', (defEnv && defEnv.baseUrl) || localStorage.getItem(baseKey) || (envs[0] && envs[0].baseUrl) || '');
      base.placeholder = '예: http://대상서버:8080/cpms';
      base.dataset.testid = 'wb-screen-base';
      const baseRow = el('div', 'wb-actions');
      if (envs.length) {
        const envSel = select([['', '테스트 환경에서 선택']].concat(envs.map((x) => [x.baseUrl, x.envName + ' · ' + x.baseUrl])), '');
        envSel.addEventListener('change', () => {
          if (envSel.value) base.value = envSel.value;
        });
        baseRow.appendChild(envSel);
      }
      baseRow.appendChild(base);

      const inc = info.includedBy || { total: 0, menus: [] };
      const parents = info.parents || [];
      // a fragment with nothing visible is never opened by itself: no screen URL, candidates or 새 탭에서 열기
      const noView = !!(desc && desc.noView);
      if (!noView || inc.total || parents.length) box.appendChild(field('대상 시스템 주소', baseRow));
      const firstInc = (inc.menus || []).find((m) => m.url);
      const path = input('text', info.urls.length ? info.urls[0].url : firstInc ? firstInc.url : '');
      // a screen picked by a request parameter: the example is only a hint, never filled in for the user
      path.placeholder = (desc && desc.urlExample) || '/cosy/auth/list.do';
      path.dataset.testid = 'wb-screen-path';
      if (!noView) box.appendChild(field('화면 URL', path));

      const err = el('p', 'tg-err');
      const open = (p) => {
        const b = base.value.trim().replace(/\/+$/, '');
        const u = (p || '').trim();
        if (!/^https?:\/\//i.test(u) && !/^https?:\/\/[^/]+/i.test(b)) {
          err.textContent = '대상 시스템 주소를 http:// 또는 https:// 로 시작하게 입력하세요.';
          return false;
        }
        if (!u) {
          err.textContent = '화면 URL을 입력하거나 후보에서 고르세요.';
          return false;
        }
        err.textContent = '';
        localStorage.setItem(baseKey, base.value.trim());
        window.open(/^https?:\/\//i.test(u) ? u : b + (u.startsWith('/') ? u : '/' + u), '_blank', 'noopener');
        return true;
      };

      if (noView) {
        // the description already says it is not opened alone; point at the containing screens when there are any
        if (inc.total || parents.length) box.appendChild(el('p', 'muted', '아래 이 조각을 포함하는 화면을 열어 동작을 확인하세요.'));
      } else if (info.urls.length) {
        const SRC = { MENU: '메뉴 매핑', CONTROLLER: '컨트롤러', DIRECT: '직접', ROUTE: '라우트', FOLDER_GUESS: '추정' };
        const t = el('table', 'tg-kv');
        for (const c of info.urls) {
          const tr = el('tr');
          const go = button('열기', 'btn-sm', () => {
            path.value = c.url;
            open(c.url);
          });
          tr.append(el('td', null, SRC[c.source] || c.source), el('td', null, c.url), el('td', 'muted', c.note), el('td'));
          tr.lastChild.appendChild(go);
          tr.addEventListener('click', () => {
            path.value = c.url;
          });
          t.appendChild(tr);
        }
        box.appendChild(el('h4', null, 'URL 후보'));
        box.appendChild(t);
        if (info.urls.some((c) => /\/(view|modify|popupView)[^/]*\.do/i.test(c.url))) {
          box.appendChild(el('p', 'muted', '상세·수정 화면(view.do, modify.do 등)은 어떤 건을 볼지 정하는 키 파라미터가 있어야 열립니다. '
            + '키 값을 모르면 같은 컨트롤러의 list.do로 목록을 열고 목록에서 한 건을 누르세요.'));
        }
        if (info.urls.every((c) => c.source === 'FOLDER_GUESS')) {
          box.appendChild(el('p', 'muted', '분석 결과로 확정된 URL이 없어 같은 폴더의 메뉴 URL을 추정으로 보여줍니다. '
            + '목록이 아닌 상세·등록 화면은 보통 파라미터가 필요하므로 목록에서 들어가세요.'));
        }
      } else if (inc.total) {
        box.appendChild(el('p', 'muted', '이 화면을 직접 여는 URL은 없습니다. 메뉴 화면 안에 끼워 쓰는 조각이라, 아래 메뉴를 열면 그 화면 안에서 함께 동작합니다.'));
      } else if (desc && desc.urlExample) {
        box.appendChild(el('p', 'muted', '이 화면은 고정 URL 없이 요청 파라미터로 지정해 여는 화면입니다. 기능 설명의 "화면 선택 방식"을 보고 '
          + 'URL을 직접 입력하세요 (입력 칸의 회색 글자는 예시입니다).'));
      } else if (s.techType && !/^(JSP|HTML)/i.test(s.techType)) {
        box.appendChild(el('p', 'muted', '이 ' + s.techType + ' 화면의 라우트(URL)를 분석 결과에서 찾지 못했습니다. '
          + 'SPA 화면은 소스 파일 경로(.tsx 등)로는 열리지 않고 라우트 주소(예: /reports)로 열립니다. '
          + '앱의 라우트 정의(routes, paths)에서 주소를 확인해 직접 입력하세요.'));
      } else {
        box.appendChild(el('p', 'muted', '이 화면의 URL을 분석 결과에서 찾지 못했습니다 (WEB-INF 아래 JSP는 컨트롤러를 거쳐야 열립니다). '
          + 'URL을 직접 입력하세요. 같은 프로젝트에 Java 소스를 분석한 백엔드 RUN이 있으면 그 컨트롤러 URL이 후보로 나옵니다.'));
      }
      if (inc.total) {
        box.appendChild(el('h4', null, '이 화면을 포함하는 메뉴 (' + inc.total + ')'));
        box.appendChild(el('p', 'muted', '이 메뉴들의 화면이 이 조각을 include합니다. 메뉴 URL은 이 조각이 아니라 그 메뉴 화면을 엽니다'
          + (inc.total > inc.menus.length ? ' (처음 ' + inc.menus.length + '개만 표시).' : '.')));
        const mt = el('table', 'tg-kv');
        mt.dataset.testid = 'wb-screen-included-by';
        for (const m of inc.menus) {
          const tr = el('tr');
          tr.append(el('td', null, m.menuId || ''), el('td', null, m.menuName || ''), el('td', m.url ? null : 'muted', m.url || 'URL 없음'), el('td'));
          if (m.url) {
            tr.lastChild.appendChild(button('열기', 'btn-sm', () => {
              path.value = m.url;
              open(m.url);
            }));
            tr.addEventListener('click', () => {
              path.value = m.url;
            });
          }
          mt.appendChild(tr);
        }
        const sc = el('div', 'wb-scroll');
        sc.style.maxHeight = '14rem';
        sc.appendChild(mt);
        box.appendChild(sc);
      }
      if (parents.length) {
        box.appendChild(el('h4', null, '이 화면을 포함하는 화면 (' + parents.length + (parents.length >= 30 ? '+' : '') + ')'));
        box.appendChild(el('p', 'muted', '다른 화면 안에 끼워 쓰는 컴포넌트입니다. 단독으로 열면 레이아웃·스타일 없이 보이거나 '
          + '필요한 파라미터가 없어 오류가 날 수 있으니, 포함하는 화면을 열어 실제 모습을 확인하세요.'));
        const pt = el('table', 'tg-kv');
        for (const p of parents) {
          const tr = el('tr');
          tr.append(el('td', null, String(p.screenId)), el('td', null, p.filePath || ''), el('td', p.url ? null : 'muted', p.url || 'URL 없음'), el('td'));
          if (p.url) {
            tr.lastChild.appendChild(button('열기', 'btn-sm', () => {
              path.value = p.url;
              open(p.url);
            }));
            tr.title = p.note || '';
            tr.addEventListener('click', () => {
              path.value = p.url;
            });
          }
          pt.appendChild(tr);
        }
        const sc = el('div', 'wb-scroll');
        sc.style.maxHeight = '14rem';
        sc.appendChild(pt);
        box.appendChild(sc);
      }
      if (!noView || inc.total || parents.length) {
        box.appendChild(el('p', 'muted', '대상 시스템이 실행 중이어야 하며, 로그인이 필요한 화면은 새 탭에서 먼저 로그인하세요.'));
      }
      box.appendChild(err);
      Tg.dialog('화면 열기 · SCREEN_ID ' + screenId, box,
        noView ? [['닫기', false]] : [['닫기', false], ['새 탭에서 열기', true, 'wb-screen-go']],
        () => open(path.value), true);
    }

    // ---------------------------------------------------------------- change impact (영향도 4차)

    /** Opens one catalog entry, optionally filtered (col + q, q "=VALUE" exact). */
    function showTable(name, col, q) {
      Object.assign(state, { table: name, col: col || '', q: q || '', sort: '', desc: false, page: 0 });
      side.querySelectorAll('li').forEach((x) => x.classList.toggle('on', x.dataset.testid === 'wb-table-' + name));
      loadRows();
    }

    const IMPACT_LEVEL_NAMES = { A: 'A 직접', B: 'B 영향', C: 'C 간접', D: 'D 참고' };

    /** Summary of the RUN's change detection and impact above the change / impact lists, with report and re-run. */
    function impactSummaryBox(entry) {
      const box = el('div', 'wb-impact-sum');
      box.dataset.testid = 'wb-impact-summary';
      box.appendChild(el('span', 'muted', '변경 영향도 요약 불러오는 중…'));
      Api.get('/api/v1/runs/' + resultRun + '/impact/summary').then((s) => {
        box.textContent = '';
        if (!s || !s.status) {
          box.appendChild(el('span', 'muted', '이 RUN은 변경 감지를 하지 않았습니다.'));
          return;
        }
        const sum = s.summary || {};
        const imp = s.impact || {};
        const line = el('div', 'wb-impact-line');
        line.appendChild(el('b', null, s.baseRunId ? '기준 #' + s.baseRunId + ' 대비' : '기준 회차 없음'));
        line.appendChild(el('span', null, ' · 변경 ' + (sum.total || 0) + '건'
          + (sum.analyzerOnly ? ' (분석 결과만 다른 변경 ' + sum.analyzerOnly + '건 포함)' : '')));
        line.appendChild(el('span', null, ' · 검증 대상 '));
        for (const l of ['A', 'B', 'C', 'D']) {
          const n = (imp.byLevel || {})[l];
          if (n) line.append(el('span', 'wb-level wb-level-' + l, IMPACT_LEVEL_NAMES[l] + ' ' + n), ' ');
        }
        if (!imp.total) line.appendChild(el('span', 'muted', '0건 '));
        const risks = Object.values(imp.risks || {}).reduce((a, b) => a + b, 0);
        line.appendChild(el('span', risks ? 'wb-impact-risk' : 'muted', ' · 연결 위험 ' + risks + '건'));
        // review progress of this list's domain (items) or of the risks
        const rv = s.review || {};
        const counts = entry.table === 'TB_IMPACT_RISK' ? (rv.risks || {}).FRONTEND : (rv.items || {})[entry.group];
        if (counts && entry.table !== 'TB_CHG_ITEM') {
          const total = Object.values(counts).reduce((a, b) => a + b, 0);
          const done = (counts.CHECKED || 0) + (counts.NA || 0);
          const p = el('span', 'wb-impact-review', ' · 검토 ' + done + ' / ' + total + ' (확인 ' + (counts.CHECKED || 0) + ', 해당 없음 ' + (counts.NA || 0) + (counts.NA_WAIT ? ', 해당 없음 승인 대기 ' + counts.NA_WAIT : '') + ')');
          p.dataset.testid = 'wb-impact-review';
          line.appendChild(p);
        }
        box.appendChild(line);
        for (const m of [s.message, s.impactMessage]) if (m) box.appendChild(el('div', 'muted', m));
        if (s.status !== 'DONE') box.appendChild(el('div', 'muted', '변경 감지 상태: ' + s.status));
        const acts = el('div', 'wb-actions');
        const rep = link('보고서 (인쇄·PDF)', Api.base + '/api/v1/runs/' + resultRun + '/impact/report', 'wb-impact-report');
        rep.target = '_blank';
        acts.append(rep,
          button('기준 회차 바꿔 다시 비교', 'btn-sec btn-sm', () => recompare(s.baseRunId), 'wb-impact-recompare'),
          button('다시 전파', 'btn-sec btn-sm', () => rerun('/propagate', '다시 전파'), 'wb-impact-repropagate'));
        box.appendChild(acts);
      }).catch((e) => {
        box.textContent = '';
        box.appendChild(el('span', 'tg-err', e.message));
      });
      return box;
    }

    async function rerun(path, title) {
      const wait = el('p', 'muted', title + ' 중… (큰 프로젝트는 수십 초 걸릴 수 있습니다)');
      const p = Api.post('/api/v1/runs/' + resultRun + '/impact' + path);
      Tg.dialog(title, wait, []);
      try {
        await p;
        document.querySelectorAll('dialog[open]').forEach((d) => d.close());
        loadTables();
      } catch (e) {
        wait.className = 'tg-err';
        wait.textContent = e.message;
      }
    }

    async function recompare(curBase) {
      const run = runs.find((x) => x.runId === resultRun) || {};
      const cands = runs.filter((x) => x.runId !== resultRun && x.status === 'COMPLETED' && x.projectCode === run.projectCode
        && (x.sourceKind || 'BACKEND') === (run.sourceKind || 'BACKEND'));
      const box = el('div');
      if (!cands.length) {
        box.appendChild(el('p', null, '같은 프로젝트·분석 종류의 완료된 다른 회차가 없습니다.'));
        Tg.dialog('기준 회차 바꿔 다시 비교', box, [['닫기', false]]);
        return;
      }
      const sel = select(cands.map((x) => [String(x.runId), '#' + x.runId + ' · ' + dt(x.startedAt || x.createdAt)
        + ' · ' + (x.sourcePath || x.repoUrl || '')]), String(curBase || cands[0].runId));
      sel.dataset.testid = 'wb-impact-base';
      box.append(el('p', null, 'RUN #' + resultRun + '를 고른 회차와 다시 비교하고 영향을 다시 전파합니다. 변경 목록은 새로 만들어지고, 다시 찾은 대상의 검토 상태는 유지됩니다.'), sel);
      const ok = await Tg.dialog('기준 회차 바꿔 다시 비교', box, [['취소', false], ['비교', true, 'wb-impact-recompare-ok']]);
      if (ok) rerun('/changes?baseRunId=' + enc(sel.value), '다시 비교');
    }

    /** "a ← b ⇐ c … d ⋯ e" → numbered steps with what links each to the previous one. */
    function pathSteps(text) {
      const ol = el('ol', 'wb-impact-path');
      const parts = String(text).split(/ (←|⇐|…|⋯) /);
      const how = { '←': '을(를) 호출', '⇐': '구현한 인터페이스를 통해 호출', '…': '흐름으로 연결', '⋯': '화면·테이블·메뉴로 연결' };
      for (let i = 0; i < parts.length; i += 2) {
        const li = el('li');
        if (i > 0) li.appendChild(el('small', 'muted', '↑ ' + how[parts[i - 1]] + '  '));
        li.appendChild(el('span', null, parts[i]));
        ol.appendChild(li);
      }
      return ol;
    }

    /** Impact row popup: reach path, links (cause, screen, caused items) and review buttons. */
    function impactPanel(r, vals) {
      const v = (name) => {
        const i = r.columns.findIndex((c) => c.name === name);
        return i < 0 ? null : vals[i];
      };
      const panel = el('div', 'wb-impact-panel');
      panel.dataset.testid = 'wb-impact-panel';
      const close = () => panel.closest('dialog') && panel.closest('dialog').close();
      const links = el('div', 'wb-actions');
      if (v('PATH_TEXT')) {
        panel.appendChild(el('h4', null, '도달 경로 (바뀐 곳 → 이 대상)'));
        panel.appendChild(pathSteps(v('PATH_TEXT')));
      }
      if (v('CAUSE_CHG_ID') != null) {
        links.appendChild(button('원인 변경 보기', 'btn-sec btn-sm', async () => {
          try {
            const c = await Api.get('/api/v1/runs/' + resultRun + '/impact/changes/' + v('CAUSE_CHG_ID'));
            close();
            showTable('TB_CHG_ITEM@' + c.DOMAIN, 'CHG_ID', '=' + c.CHG_ID);
          } catch (e) {
            Tg.dialog('원인 변경', el('p', 'tg-err', e.message), [['닫기', true]]);
          }
        }, 'wb-impact-cause'));
      }
      if (r.table.startsWith('TB_CHG_ITEM')) {
        for (const [d, label] of [['BACKEND', '백엔드'], ['FRONTEND', '화면']]) {
          if (tableList.some((t) => t.name === 'TB_IMPACT_ITEM@' + d && t.rows)) {
            links.appendChild(button('이 변경 때문인 ' + label + ' 검증 대상', 'btn-sec btn-sm', () => {
              close();
              showTable('TB_IMPACT_ITEM@' + d, 'CAUSE_CHG_ID', '=' + v('CHG_ID'));
            }, 'wb-impact-caused-' + d));
          }
        }
      }
      // a screen of a screen RUN (for a backend RUN: the screen RUN in DETAIL_JSON)
      let detail = {};
      try {
        detail = v('DETAIL_JSON') ? JSON.parse(v('DETAIL_JSON')) : {};
      } catch (e) {
        detail = {};
      }
      const screenId = v('OBJ_TYPE') === 'SCREEN' ? v('OBJ_ID') : v('SCREEN_ID');
      const feRun = detail.feRunId || v('FE_RUN_ID') || resultRun;
      if (screenId != null && Number(feRun) === resultRun) {
        links.appendChild(button('화면 열기', 'btn-sec btn-sm', () => openScreenDialog(Number(screenId)), 'wb-impact-screen'));
      } else if (screenId != null) {
        links.appendChild(el('span', 'muted', '화면 분석 회차 #' + feRun + '의 화면입니다'));
      }
      if (links.childNodes.length) panel.appendChild(links);
      // review
      const idCol = r.table.startsWith('TB_IMPACT_ITEM') ? 'IMPACT_ID' : r.table === 'TB_IMPACT_RISK' ? 'RISK_ID' : null;
      if (idCol && v(idCol) != null) {
        const rv = el('div', 'wb-impact-reviewbox');
        const st = v('REVIEW_STATUS');
        rv.appendChild(el('h4', null, '검토 · ' + (st === 'CHECKED' ? '확인 완료' : st === 'NA' ? '해당 없음' : st === 'NA_WAIT' ? '해당 없음 (승인 대기)' : '미검토')
          + (v('REVIEWED_BY') ? ' (' + v('REVIEWED_BY') + (v('REVIEWED_AT') ? ', ' + v('REVIEWED_AT') : '') + (v('REVIEW_APPROVED_BY') ? ' · 승인 ' + v('REVIEW_APPROVED_BY') : '') + ')' : '')));
        const note = el('input');
        note.value = v('REVIEW_NOTE') || '';
        note.placeholder = '검토 메모 (해당 없음은 필수)';
        note.maxLength = idCol === 'IMPACT_ID' ? 500 : 1000;
        note.dataset.testid = 'wb-impact-note';
        const msg = el('span', 'tg-err');
        const send = async (status) => {
          if (status === 'NA' && !note.value.trim()) {
            msg.textContent = '해당 없음으로 처리하려면 사유를 입력하세요.';
            return;
          }
          if (!Tg.needUser()) return;
          try {
            const r = await Api.put('/api/v1/runs/' + resultRun + '/impact/review', {
              kind: idCol === 'IMPACT_ID' ? 'ITEM' : 'RISK', ids: [v(idCol)], status, note: note.value.trim(),
            });
            if (r.message) await Tg.info('처리 결과', r.message);
            close();
            loadRows();
          } catch (e) {
            msg.textContent = e.message;
          }
        };
        const acts = el('div', 'wb-actions');
        acts.append(note, button('확인 완료', 'btn-sm', () => send('CHECKED'), 'wb-impact-checked'),
          button('해당 없음 요청', 'btn-sec btn-sm', () => send('NA'), 'wb-impact-na'),
          button('미검토로', 'btn-sec btn-sm', () => send(null), 'wb-impact-open'), msg);
        rv.appendChild(acts);
        panel.appendChild(rv);
      }
      return panel;
    }

    /** Row detail; editable columns become inputs (empty = NULL) and 저장 sends only the changed cells. */
    async function rowDialog(r, vals, rid) {
      const box = el('div');
      const t = el('table', 'tg-kv wb-row-edit');
      // column / value split: drag the line between them; the share of the label column is kept for next time
      const labelCol = el('col');
      const valueCol = el('col');
      const KEY = 'TM_ROW_LABEL_PCT';
      const pct = Math.min(80, Math.max(10, Number(localStorage.getItem(KEY)) || 35));
      labelCol.style.width = pct + '%';
      const cg = el('colgroup');
      cg.append(labelCol, valueCol);
      t.appendChild(cg);
      const splitter = (th) => {
        const h = el('span', 'wb-col-split');
        h.title = '끌어서 항목·값 칸 폭 조절 (두 번 누르면 기본 폭)';
        h.addEventListener('pointerdown', (e) => {
          e.preventDefault();
          e.stopPropagation();
          const total = t.getBoundingClientRect().width;
          const start = th.getBoundingClientRect().width;
          h.setPointerCapture(e.pointerId);
          const move = (m) => {
            const p = Math.min(80, Math.max(10, ((start + m.clientX - e.clientX) / total) * 100));
            labelCol.style.width = p.toFixed(1) + '%';
          };
          const up = () => {
            h.removeEventListener('pointermove', move);
            h.removeEventListener('pointerup', up);
            localStorage.setItem(KEY, parseFloat(labelCol.style.width));
          };
          h.addEventListener('pointermove', move);
          h.addEventListener('pointerup', up);
        });
        h.addEventListener('dblclick', () => {
          labelCol.style.width = '35%';
          localStorage.removeItem(KEY);
        });
        th.appendChild(h);
      };
      const fields = [];
      r.columns.forEach((col, i) => {
        const tr = el('tr');
        const th = el('th', null, col.name);
        if (col.comment) th.appendChild(el('small', null, ' ' + col.comment));
        splitter(th);
        const td = el('td');
        const v = vals[i] == null ? '' : String(vals[i]);
        // CLOB longer than the cell cap arrives cut ("… (N자)"): editing it would lose the rest
        const cut = /LOB/.test(col.type) && /… \(\d+자\)$/.test(v);
        if (rid && col.editable && !cut) {
          const long = /LOB/.test(col.type) || v.length > 80 || v.includes('\n');
          const f = long ? el('textarea') : el('input');
          if (long) f.rows = Math.min(12, Math.max(3, v.split('\n').length + 1));
          f.value = v;
          f.placeholder = '(null)';
          f.dataset.testid = 'wb-row-' + col.name;
          f.title = col.type + ' · 비우면 NULL' + (/DATE|TIMESTAMP/.test(col.type) ? ' · yyyy-MM-dd HH:mm:ss' : '');
          f.addEventListener('input', () => tr.classList.toggle('changed', f.value !== v));
          fields.push({ name: col.name, f, orig: v });
          td.appendChild(f);
        } else {
          td.appendChild(el('pre', 'wb-cell', vals[i] == null ? '(null)' : v));
          if (cut) td.appendChild(el('small', 'muted', '내용이 길어 화면에서는 수정할 수 없습니다.'));
        }
        tr.append(th, td);
        t.appendChild(tr);
      });
      const err = el('p', 'tg-err');
      box.append(t, err);
      if (/^TB_(IMPACT_ITEM|IMPACT_RISK|CHG_ITEM)(@|$)/.test(r.table)) box.insertBefore(impactPanel(r, vals), t);
      const ui = r.columns.findIndex((c) => c.name === 'UNUSED_HINT');
      if (ui >= 0 && vals[ui] != null) {
        const warn = el('div', 'wb-unused-note');
        warn.dataset.testid = 'wb-unused-note';
        warn.append(el('strong', null, '미사용 추정'), el('span', null, ' · ' + vals[ui]
          + '. 분석기가 놓친 호출이 아니라 화면에서 쓰지 않는 API일 가능성이 큽니다. 다른 시스템·배치에서 부르는지 확인한 뒤 정리하세요.'));
        box.insertBefore(warn, t);
      }
      if (!fields.length) {
        Tg.dialog(r.label + ' · ' + r.table, box, [], null, true);
        return;
      }
      box.insertBefore(el('p', 'muted', '값을 고친 뒤 저장하세요. 칸을 비우면 NULL로 저장됩니다. RUN_ID와 JSON·이진 열은 수정할 수 없습니다.'), t);
      const saved = await Tg.dialog(r.label + ' · ' + r.table, box, [['닫기', false], ['저장', true, 'wb-row-save']], async () => {
        const values = {};
        for (const x of fields) if (x.f.value !== x.orig) values[x.name] = x.f.value === '' ? null : x.f.value;
        if (!Object.keys(values).length) {
          err.textContent = '바뀐 값이 없습니다.';
          return false;
        }
        err.textContent = '';
        try {
          await Api.put('/api/v1/runs/' + resultRun + '/tables/' + enc(r.table) + '/row', { rid, values });
          return true;
        } catch (e) {
          err.textContent = e.message;
          return false;
        }
      }, true);
      if (saved) loadRows();
    }

    runSel.addEventListener('change', async () => {
      state.table = null;
      resultRun = Number(runSel.value);
      await loadGroups();
      loadTables();
    });
    // a category only opens its list: the tables stay unfiltered until a row of the list is picked
    catSel.addEventListener('change', () => {
      state.cat = catSel.value;
      pickGroup('');
    });
    resultRun = Number(runSel.value);
    const h0 = new URLSearchParams(location.hash.slice(1));
    state.group = (h0.get('group') || '').toUpperCase();
    state.cat = h0.get('cat') || '';
    await loadGroups();
    loadTables();
  }

  // ================================================================== 4 flows

  async function renderFlow() {
    const c = card('4. 프로세스 흐름도 조회 및 수정', '분석된 흐름을 열어 단계·업무 용어·검증 포인트를 보정하고 확정합니다. 확정한 흐름만 테스트 생성 대상이 됩니다.');
    if (!needProject(c)) return;
    const runSel = select([['', '(불러오는 중)']], '');
    runSel.dataset.testid = 'wb-flow-run';
    const bar = el('div', 'wb-actions');
    const runField = field('분석 RUN', runSel);
    runField.classList.add('inline'); // label on the left of the selector
    bar.append(runField, link('흐름 목록에서 편집 →', 'flows.html', 'wb-flow-open'));
    c.appendChild(bar);
    const stats = el('div', 'wb-stats');
    const tabs = el('div', 'wb-tabs');
    tabs.dataset.testid = 'wb-flow-views';
    const viewNote = el('p', 'muted');
    const listBox = el('div');
    c.append(stats, tabs, viewNote, listBox);
    let view = 'SCREEN';
    let runs = [];
    try {
      runs = (await listRuns(['BACKEND', 'FULL'])).filter((r) => r.status === 'COMPLETED');
    } catch (e) {
      c.appendChild(el('p', 'tg-err', e.message));
    }
    runSel.textContent = '';
    for (const r of runs) runSel.appendChild(Object.assign(el('option', null, runLabel(r) + ' · ' + (r.sourcePath || r.repoUrl || '') + ' · ' + dt(r.finishedAt)), { value: r.runId }));
    if (!runs.length) {
      runSel.appendChild(Object.assign(el('option', null, '완료된 RUN 없음'), { value: '' }));
      listBox.appendChild(el('p', 'muted', '2단계 JavaParser를 먼저 실행하세요.'));
      return;
    }
    if (sys && runs.some((r) => r.runId === sys.baseBeRunId)) runSel.value = String(sys.baseBeRunId);
    const load = async () => {
      const id = runSel.value;
      bar.querySelector('a').href = 'flows.html#run=' + id;
      stats.textContent = '';
      listBox.textContent = '';
      const base = '/api/v1/runs/' + id + '/flows?size=1';
      const count = async (q) => {
        try {
          return (await Api.get(base + q)).total;
        } catch (e) {
          return '?';
        }
      };
      const [all, confirmed, draft, none, stale, ai] = await Promise.all(['', '&confirm=CONFIRMED', '&confirm=DRAFT', '&confirm=NONE', '&confirm=STALE', '&confirm=AI_UPDATED'].map(count));
      stat(stats, '전체 흐름', all);
      stat(stats, '확정', confirmed, 'tg-ok');
      stat(stats, '편집 중', draft);
      stat(stats, '미확정', none);
      stat(stats, 'RAW·AI 갱신(재검토)', (Number(stale) || 0) + (Number(ai) || 0));
      let page;
      try {
        page = await Api.get('/api/v1/runs/' + id + '/flows?size=100&confirm=NONE&view=' + view + '&sort=' + (view === 'BACKEND' ? 'URL' : 'MENU'));
      } catch (e) {
        listBox.appendChild(el('p', 'tg-err', e.message));
        return;
      }
      const shown = Tg.flowViewShown(page, view);
      Tg.flowViewTabs(tabs, page, shown, (v) => {
        view = v;
        load();
      });
      viewNote.textContent = Tg.flowViewNote(page, shown);
      const backend = shown === 'BACKEND';
      listBox.appendChild(el('h3', null, '미확정 흐름 — ' + (backend ? '화면 미적용 (모듈별)' : '메뉴(화면)별') + ' (상위 100' + (page.total > 100 ? ' / 전체 ' + page.total : '') + ')'));
      listBox.appendChild(flowMenuTable(page.items || [], backend));
      if (!(page.items || []).length) listBox.appendChild(el('p', 'tg-ok', '미확정 흐름이 없습니다.'));
    };
    runSel.addEventListener('change', load);
    load();
  }

  /**
   * Flows grouped by menu (screen): the menu once, numbered, spanning its rows; each row is a function
   * of that menu (n-k), the flow ID / entry URL / full title in the tooltip.
   */
  function flowMenuTable(items, backend) {
    const w = el('div', 'wb-scroll');
    const t = table([backend ? '모듈(URL 경로)' : '메뉴(화면)', '기능', '단계/검증', '']);
    w.appendChild(t);
    Tg.resizableTable(t, backend ? 'wb-flow-backend' : 'wb-flow-menu');
    const groups = [];
    for (const f of items) {
      const m = f.menus || {};
      const key = backend ? Tg.flowModule(f) : m.menuId || m.first || '';
      const last = groups[groups.length - 1];
      if (last && last.key === key) last.rows.push(f);
      else groups.push({ key, path: backend ? key + (m.first ? '  (' + m.first + ')' : '') : m.first || '', rows: [f] });
    }
    groups.forEach((g, gi) => {
      const no = gi + 1;
      g.rows.forEach((f, ri) => {
        const e = f.entry || {};
        const url = e.url || '';
        const title = f.title || '';
        const cut = title.lastIndexOf(' · ');
        const fn = el('span');
        fn.append(el('b', 'wb-fno', no + '-' + (ri + 1)), ' ' + (cut >= 0 ? title.slice(cut + 3) : title || '(제목 없음)'));
        const tail = url.split(',')[0].split('/').pop();
        if (tail) fn.appendChild(el('span', 'muted wb-furl', ' ' + tail + (url.includes(',') ? ' 외' : '')));
        const badge = Tg.SCREEN_LINK_BADGE[f.screenLink];
        if (badge && (backend || f.screenLink !== 'LINKED')) fn.appendChild(el('span', 'badge ' + badge[1], badge[0]));
        const tr = row(t, ['', fn, f.stepCount + ' / ' + f.verifyCount, link('편집', 'flow-editor.html#flow=' + f.flowId)]);
        tr.children[1].title = '흐름 #' + f.flowId + ' · ' + [e.type, e.httpMethod, url].filter(Boolean).join(' ') + (title ? '\n제목: ' + title : '')
          + (f.titleSource === 'MENU' && f.rawTitle ? '\n원래 제목: ' + f.rawTitle : '')
          + (f.screenTrigger ? '\n화면 근거: ' + f.screenTrigger : '');
        if (ri === 0) {
          const mc = tr.children[0];
          mc.rowSpan = g.rows.length;
          mc.className = 'wb-menu';
          mc.append(el('b', 'wb-fno', no + '.'), ' ' + (g.path || '(메뉴 없음)'));
          if (g.key && g.key !== g.path) mc.title = g.key;
        } else {
          tr.removeChild(tr.children[0]);
        }
      });
    });
    return w;
  }

  // ================================================================== 4 scenarios

  async function scenarioCounts(stats) {
    const p = enc(project());
    const n = async (url) => {
      try {
        return (await Api.get(url)).total;
      } catch (e) {
        return '?';
      }
    };
    const [flows, all, draft, ready, stale] = await Promise.all([
      n('/api/v1/projects/' + p + '/user-flows?size=1'),
      n('/api/v1/projects/' + p + '/scenarios?size=1'),
      n('/api/v1/projects/' + p + '/scenarios?size=1&status=DRAFT'),
      n('/api/v1/projects/' + p + '/scenarios?size=1&status=READY'),
      n('/api/v1/projects/' + p + '/scenarios?size=1&stale=true'),
    ]);
    stat(stats, '확정 흐름', flows);
    stat(stats, '시나리오', all);
    stat(stats, '편집 중(DRAFT)', draft);
    stat(stats, '확정(READY)', ready, 'tg-ok');
    stat(stats, '흐름 변경(STALE)', stale, Number(stale) ? 'tg-err' : null);
  }

  async function genRuns(box) {
    box.textContent = '';
    let rows;
    try {
      rows = await Api.get('/api/v1/projects/' + enc(project()) + '/test-gen-runs?size=10');
    } catch (e) {
      box.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    if (!rows.length) {
      box.appendChild(el('p', 'muted', '생성 이력 없음'));
      return;
    }
    const t = table(['작업', '범위 / 모드', 'AI', '상태', '처리', '요청', '종료', '']);
    for (const r of rows) {
      row(t, ['#' + r.genRunId, r.scope + ' / ' + r.mode, r.aiMode, r.status, (r.done || 0) + '/' + (r.total || 0) + (r.failed ? ' (실패 ' + r.failed + ')' : ''),
        r.requestedBy, dt(r.finishedAt), button('상세', 'btn-sm btn-sec', () => TgRun.progress(r.genRunId, () => render()))]);
    }
    box.appendChild(t);
  }

  function renderScenario() {
    const c = card('5. 테스트 시나리오 생성', '확정된 업무 흐름마다 시나리오(업무 설명·처리 절차·호출 흐름)를 만듭니다. 시나리오 ID는 {업무코드}_{번호}입니다. '
      + '생성은 TC·테스트 데이터·검증 SQL까지 한 번에 만들며, 이미 시나리오가 있는 흐름은 건너뜁니다(신규만).');
    if (!needProject(c)) return;
    const stats = el('div', 'wb-stats');
    c.appendChild(stats);
    scenarioCounts(stats);
    const acts = el('div', 'wb-actions');
    acts.appendChild(button('시나리오 생성 (신규 흐름)', null, () => TgRun.open({ projectCode: project(), mode: 'NEW', onDone: () => render() }), 'wb-scenario-gen'));
    acts.appendChild(link('시나리오 관리 화면 →', 'scenario.html#project=' + enc(project())));
    c.appendChild(acts);
    const c2 = card(null);
    c2.appendChild(el('h3', null, '생성 이력'));
    const box = el('div');
    c2.appendChild(box);
    genRuns(box);
  }

  // ================================================================== 5, 6 scenario table

  async function scenarioTable(c, actions) {
    const box = el('div');
    c.appendChild(box);
    let page;
    try {
      page = await Api.get('/api/v1/projects/' + enc(project()) + '/scenarios?size=200');
    } catch (e) {
      box.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    const items = page.items || [];
    if (!items.length) {
      box.appendChild(el('p', 'muted', '시나리오가 없습니다. 4단계에서 먼저 생성하세요.'));
      return;
    }
    const t = table(['시나리오', '이름', '상태', 'TC', '쿼리', '오류/경고', '']);
    for (const s of items) {
      const v = el('span');
      v.appendChild(el('span', s.errorCount ? 'badge b-err' : 'muted', String(s.errorCount || 0)));
      v.appendChild(document.createTextNode(' / '));
      v.appendChild(el('span', s.warningCount ? 'badge b-warn' : 'muted', String(s.warningCount || 0)));
      const st = el('span');
      st.appendChild(badge(Tg.STATUS, s.status));
      if (s.stale) st.appendChild(el('span', 'badge b-stale', 'STALE'));
      row(t, [s.scenarioId, s.scenarioName, st, s.caseCount, s.queryCount, v, actions(s)]);
    }
    const w = el('div', 'wb-scroll');
    w.appendChild(t);
    box.appendChild(w);
  }

  async function regenerate(s, aiMode) {
    if (!Tg.needUser()) return;
    const msg = aiMode === 'ON' ? 'AI로 TC·데이터·검증 SQL을 다시 만들고 병합합니다.' : '최신 확정 흐름으로 다시 만들고 병합합니다.';
    if (!confirm(s.scenarioId + ': ' + msg + ' 사람이 수정한 값은 보존되고, 시나리오는 DRAFT가 됩니다. 계속할까요?')) return;
    try {
      const body = { lockVersion: s.lockVersion };
      if (aiMode) body.aiMode = aiMode;
      const r = await Api.post('/api/v1/scenarios/' + enc(s.scenarioId) + '/regenerate', body);
      await TgRun.progress(r.genRunId, () => render());
    } catch (e) {
      Tg.showError(e, '재생성 실패');
    }
  }

  function renderCase() {
    const c = card('6. 테스트 케이스 생성', '시나리오마다 정상·대안(분기)·예외(필수값·한계값·외부 연계 실패)·경계 TC를 만듭니다. '
      + '흐름이 바뀌었거나 TC를 보강하려면 재생성하세요 — 담당자가 수정한 TC명·절차·쿼리는 보존되고 새 TC는 NEW로 표시됩니다.');
    if (!needProject(c)) return;
    const acts = el('div', 'wb-actions');
    acts.appendChild(button('전체 재생성 (TC 보강)', null, () => TgRun.open({ projectCode: project(), mode: 'REGENERATE', onDone: () => render() }), 'wb-case-regen-all'));
    acts.appendChild(button('신규 흐름만 생성', 'btn-sec', () => TgRun.open({ projectCode: project(), mode: 'NEW', onDone: () => render() })));
    c.appendChild(acts);
    const c2 = card(null);
    c2.appendChild(el('h3', null, '시나리오별 TC'));
    scenarioTable(c2, (s) => {
      const box = el('span');
      box.appendChild(link('TC 보기', 'scenario.html#project=' + enc(project()) + '&scenario=' + enc(s.scenarioId)));
      if (s.status !== 'RETIRED') {
        box.appendChild(document.createTextNode(' '));
        box.appendChild(button('재생성', 'btn-sm btn-sec', () => regenerate(s, null), 'wb-case-regen-' + s.scenarioId));
      }
      return box;
    });
  }

  function renderData() {
    const c = card('7. 테스트 데이터 생성', '각 TC의 입력 파라미터(화면 입력값·API 요청값)와 검증 SQL은 TC와 함께 생성됩니다. '
      + '개인정보처럼 보이는 값은 예약 테스트 값으로 바뀝니다. 테스트 데이터 관리 화면에서 값·바인드·기대 결과를 보정하고, 확정(READY)한 TC를 실행 도구용 JSON으로 내보냅니다.');
    if (!needProject(c)) return;
    const stats = el('div', 'wb-stats');
    c.appendChild(stats);
    const acts = el('div', 'wb-actions');
    acts.appendChild(link('테스트 데이터 관리 화면 →', 'testdata.html#project=' + enc(project())));
    acts.appendChild(button('READY TC 내보내기 (JSON)', 'btn-sec', async () => {
      try {
        const rows = await Api.get('/api/v1/projects/' + enc(project()) + '/test-cases?status=READY&size=1000');
        if (!rows.length) return Tg.info('내보내기', '확정(READY)된 TC가 없습니다.');
        Tg.download(project() + '_ready_test_cases.json', rows);
      } catch (e) {
        Tg.showError(e, '내보내기 실패');
      }
    }, 'wb-data-export'));
    c.appendChild(acts);
    Api.get('/api/v1/projects/' + enc(project()) + '/test-cases?status=READY&size=1000')
      .then((rows) => stat(stats, '실행 가능 TC (READY)', rows.length, 'tg-ok'))
      .catch(() => stat(stats, '실행 가능 TC (READY)', '?'));
    const c2 = card(null);
    c2.appendChild(el('h3', null, '시나리오별 데이터·쿼리'));
    scenarioTable(c2, (s) => {
      const box = el('span');
      box.appendChild(link('데이터 편집', 'testdata.html#project=' + enc(project()) + '&scenario=' + enc(s.scenarioId)));
      if (s.status !== 'RETIRED') {
        box.appendChild(document.createTextNode(' '));
        box.appendChild(button('AI로 보강', 'btn-sm btn-sec', () => regenerate(s, 'ON'), 'wb-data-ai-' + s.scenarioId));
      }
      return box;
    });
  }

  // ================================================================== 7 SQL runner

  const SNAP_KEY = 'TM_WB_SQL_SNAP';
  const HIST_KEY = 'TM_WB_SQL_HISTORY';
  const BIND_RE = /(?<![:\w]):([A-Za-z][A-Za-z0-9_]*)/g;

  function bindNames(sql) {
    const bare = sql.replace(/'(?:[^']|'')*'/g, "''").replace(/--[^\n]*/g, '').replace(/\/\*[\s\S]*?\*\//g, '');
    return [...new Set([...bare.matchAll(BIND_RE)].map((m) => m[1]))];
  }

  const loadJson = (k, d) => {
    try {
      return JSON.parse(localStorage.getItem(k) || 'null') || d;
    } catch (e) {
      return d;
    }
  };
  const saveJson = (k, v) => {
    try {
      localStorage.setItem(k, JSON.stringify(v));
    } catch (e) {
      /* quota: snapshot kept in memory only */
    }
  };

  /** Link to the target DB settings of the Test Manager home screen (saved there, applied without restart). */
  function targetDbSettingsLink() {
    const a = el('a', 'wb-settings-link', 'Test Manager 홈 › 대상 DB 설정에서 입력하세요');
    a.href = '../index.html#settings-target-db';
    a.dataset.testid = 'wb-target-db-settings-link';
    return a;
  }

  function renderSql() {
    const c = card('8. 테스트 결과 확인 SQL', '대상 시스템 DB에 조회(SELECT) 1문장만 실행합니다 (읽기 전용 트랜잭션, 행 수·시간 제한). '
      + '테스트 전에 [테스트 전 저장], 테스트 후에 [테스트 후 저장]을 누른 뒤 [전·후 비교]로 추가·삭제·변경된 행을 확인합니다.');
    const status = el('div');
    c.appendChild(status);
    Api.get('/api/v1/workbench/target-db').then((s) => {
      const b = el('div', 'uf-banner ' + (s.enabled ? 'info' : 'warn'));
      b.appendChild(el('span', null, s.enabled
        ? '대상 DB: ' + s.url + (s.username ? ' (' + s.username + ')' : '') + ' · 최대 ' + s.maxRows + '행 · ' + s.queryTimeoutSeconds + '초'
        : '대상 DB가 설정되지 않았습니다 (읽기 전용 계정 권장). '));
      if (!s.enabled) b.appendChild(targetDbSettingsLink());
      status.appendChild(b);
    }).catch((e) => status.appendChild(el('p', 'tg-err', e.message)));

    const grid = el('div', 'wb-sql');
    c.appendChild(grid);
    const left = el('div');
    const right = el('div');
    grid.append(left, right);

    const st = loadJson('TM_WB_SQL_EDITOR', { sql: 'SELECT *\n  FROM \n WHERE ', binds: {} });
    const sqlArea = el('textarea', 'tg-code');
    sqlArea.value = st.sql;
    sqlArea.spellcheck = false;
    sqlArea.dataset.testid = 'wb-sql-text';
    left.appendChild(field('SQL (SELECT 1문장, 바인드는 :이름)', sqlArea));
    const bindBox = el('div');
    left.appendChild(bindBox);
    let binds = st.binds || {};
    const drawBinds = () => {
      bindBox.textContent = '';
      const names = bindNames(sqlArea.value);
      if (!names.length) return;
      const t = el('table', 'tg-kv');
      const hr = el('tr');
      ['바인드', '값 (${today} ${today-1d} ${now} 사용 가능)'].forEach((h) => hr.appendChild(el('th', null, h)));
      t.appendChild(hr);
      for (const n of names) {
        const tr = el('tr');
        tr.appendChild(el('td', null, ':' + n));
        const i = input('text', binds[n] ?? '');
        i.dataset.testid = 'wb-sql-bind-' + n;
        i.addEventListener('input', () => {
          binds[n] = i.value;
          persist();
        });
        const td = el('td');
        td.appendChild(i);
        tr.appendChild(td);
        t.appendChild(tr);
      }
      bindBox.appendChild(t);
    };
    const persist = () => saveJson('TM_WB_SQL_EDITOR', { sql: sqlArea.value, binds });
    sqlArea.addEventListener('input', () => {
      persist();
      clearTimeout(drawBinds.t);
      drawBinds.t = setTimeout(drawBinds, 300);
    });
    drawBinds();

    const maxRows = input('number', '', { min: 1, max: 5000, placeholder: '기본(서버 상한)', style: 'width:9rem' });
    const acts = el('div', 'wb-actions');
    const snapInfo = el('div', 'wb-snap');
    const result = el('div');
    acts.append(
      button('실행', null, () => run(null), 'wb-sql-run'),
      button('테스트 전 저장', 'btn-sec', () => run('before'), 'wb-sql-before'),
      button('테스트 후 저장', 'btn-sec', () => run('after'), 'wb-sql-after'),
      button('전·후 비교', 'btn-sec', () => compare(), 'wb-sql-compare'),
      button('CSV', 'btn-sm btn-sec', () => csv()),
      el('span', 'muted', '최대 행'), maxRows,
    );
    left.append(acts, snapInfo, result);

    let last = null;
    let snaps = loadJson(SNAP_KEY, {});
    const drawSnaps = () => {
      snapInfo.textContent = '';
      for (const k of ['before', 'after']) {
        const s = snaps[k];
        snapInfo.appendChild(el('span', 'badge ' + (s ? 'b-confirmed' : 'b-none'), (k === 'before' ? '테스트 전' : '테스트 후') + (s ? ' · ' + s.rowCount + '행 · ' + dt(s.at) : ' 없음')));
      }
      if (snaps.before || snaps.after) {
        snapInfo.appendChild(button('스냅샷 지우기', 'btn-sm btn-sec', () => {
          snaps = {};
          saveJson(SNAP_KEY, snaps);
          drawSnaps();
        }));
      }
      if (snaps.before && snaps.after && snaps.before.sql !== snaps.after.sql) snapInfo.appendChild(el('span', 'tg-err', '전·후 SQL이 다릅니다'));
    };
    drawSnaps();

    async function run(slot) {
      if (!Tg.needUser()) return;
      const sql = sqlArea.value.trim();
      if (!sql) return;
      const b = {};
      for (const n of bindNames(sql)) b[n] = binds[n] ?? '';
      result.textContent = '';
      result.appendChild(el('p', 'muted', '실행 중…'));
      try {
        const r = await Api.post('/api/v1/workbench/sql/execute', { sql, binds: b, maxRows: maxRows.value ? Number(maxRows.value) : undefined, projectCode: project() || undefined });
        last = { ...r, sql, binds: b, at: new Date().toISOString() };
        const hist = loadJson(HIST_KEY, []).filter((h) => h.sql !== sql);
        hist.unshift({ sql, binds: b });
        saveJson(HIST_KEY, hist.slice(0, 20));
        drawHistory();
        if (slot) {
          snaps[slot] = last;
          saveJson(SNAP_KEY, snaps);
          drawSnaps();
        }
        showResult(last);
      } catch (e) {
        result.textContent = '';
        const box = el('div', 'uf-banner err');
        box.appendChild(el('span', null, (e.code ? '[' + e.code + '] ' : '') + e.message));
        result.appendChild(box);
        for (const v of (e.data && e.data.violations) || []) result.appendChild(el('div', 'tg-err', v.code + ' ' + v.message));
      }
    }

    function cell(v) {
      const td = el('td', v == null ? 'null' : null, v == null ? 'NULL' : typeof v === 'object' ? JSON.stringify(v) : String(v));
      td.title = td.textContent;
      return td;
    }

    function showResult(r) {
      result.textContent = '';
      result.appendChild(el('p', 'muted', r.rowCount + '행' + (r.truncated ? ' (상한에서 잘림)' : '') + ' · ' + r.elapsedMs + 'ms'));
      const t = el('table', 'wb-table wb-result');
      t.dataset.testid = 'wb-sql-result';
      const hr = el('tr');
      r.columns.forEach((col) => {
        const th = el('th', null, col.name);
        th.title = col.type;
        hr.appendChild(th);
      });
      t.appendChild(hr);
      for (const rowv of r.rows) {
        const tr = el('tr');
        rowv.forEach((v) => tr.appendChild(cell(v)));
        t.appendChild(tr);
      }
      const w = el('div', 'wb-scroll');
      w.appendChild(t);
      result.appendChild(w);
    }

    function compare() {
      const a = snaps.before;
      const b = snaps.after;
      if (!a || !b) return Tg.info('비교', '테스트 전·후 결과를 모두 저장하세요.');
      const names = b.columns.map((x) => x.name);
      if (a.columns.map((x) => x.name).join('|') !== names.join('|')) return Tg.info('비교', '전·후 결과의 컬럼이 다릅니다. 같은 SQL로 저장하세요.');
      const body = el('div', 'tg-form');
      body.appendChild(el('p', null, '행을 맞출 키 컬럼을 고르세요 (보통 PK).'));
      const boxes = names.map((n, i) => {
        const l = el('label', 'tg-field inline');
        const cb = input('checkbox');
        cb.checked = i === 0;
        cb.value = n;
        l.append(cb, el('span', null, n));
        body.appendChild(l);
        return cb;
      });
      const same = input('checkbox');
      const sl = el('label', 'tg-field inline');
      sl.append(same, el('span', null, '변경 없는 행도 표시'));
      body.appendChild(sl);
      Tg.dialog('전·후 비교', body, [['취소', false], ['비교', true]]).then((ok) => {
        if (!ok) return;
        const keys = boxes.filter((x) => x.checked).map((x) => names.indexOf(x.value));
        if (!keys.length) return Tg.info('비교', '키 컬럼이 필요합니다.');
        showDiff(a, b, keys, same.checked);
      });
    }

    function showDiff(a, b, keyIdx, showSame) {
      const key = (r) => keyIdx.map((i) => JSON.stringify(r[i])).join('|');
      const before = new Map(a.rows.map((r) => [key(r), r]));
      const after = new Map(b.rows.map((r) => [key(r), r]));
      const out = [];
      let added = 0;
      let removed = 0;
      let changed = 0;
      for (const [k, r] of after) {
        const o = before.get(k);
        if (!o) {
          out.push({ kind: 'added', r });
          added++;
        } else {
          const diff = r.map((v, i) => JSON.stringify(v) !== JSON.stringify(o[i]));
          if (diff.some(Boolean)) {
            out.push({ kind: 'changed', r, o, diff });
            changed++;
          } else if (showSame) out.push({ kind: 'same', r });
        }
      }
      for (const [k, r] of before) if (!after.has(k)) {
        out.push({ kind: 'removed', r });
        removed++;
      }
      result.textContent = '';
      const sum = el('div', 'wb-snap');
      sum.append(el('span', 'badge b-confirmed', '추가 ' + added), el('span', 'badge b-stale', '삭제 ' + removed), el('span', 'badge b-draft', '변경 ' + changed),
        el('span', 'muted', '키: ' + keyIdx.map((i) => b.columns[i].name).join(', ') + ' · 전 ' + a.rowCount + '행 → 후 ' + b.rowCount + '행'));
      result.appendChild(sum);
      if (a.truncated || b.truncated) result.appendChild(el('p', 'tg-err', '결과가 행 상한에서 잘려 비교가 정확하지 않을 수 있습니다. WHERE 조건을 좁히세요.'));
      const t = el('table', 'wb-table wb-result');
      t.dataset.testid = 'wb-sql-diff';
      const hr = el('tr');
      hr.appendChild(el('th', null, '구분'));
      b.columns.forEach((col) => hr.appendChild(el('th', null, col.name)));
      t.appendChild(hr);
      const LBL = { added: '추가', removed: '삭제', changed: '변경', same: '' };
      for (const d of out) {
        const tr = el('tr', d.kind === 'added' || d.kind === 'removed' ? d.kind : null);
        tr.appendChild(el('td', null, LBL[d.kind]));
        d.r.forEach((v, i) => {
          const td = cell(v);
          if (d.kind === 'changed' && d.diff[i]) {
            td.classList.add('changed');
            td.appendChild(el('span', 'old', d.o[i] == null ? 'NULL' : String(d.o[i])));
          }
          tr.appendChild(td);
        });
        t.appendChild(tr);
      }
      if (!out.length) result.appendChild(el('p', 'tg-ok', '차이가 없습니다.'));
      else {
        const w = el('div', 'wb-scroll');
        w.appendChild(t);
        result.appendChild(w);
      }
    }

    function csv() {
      if (!last) return;
      const q = (v) => (v == null ? '' : /[",\n]/.test(String(v)) ? '"' + String(v).replace(/"/g, '""') + '"' : String(v));
      const lines = [last.columns.map((x) => q(x.name)).join(',')].concat(last.rows.map((r) => r.map(q).join(',')));
      const blob = new Blob(['﻿' + lines.join('\r\n')], { type: 'text/csv;charset=utf-8' });
      const a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = 'query_result.csv';
      a.click();
      setTimeout(() => URL.revokeObjectURL(a.href), 1000);
    }

    // right: load from a TC, history
    right.appendChild(el('h3', null, 'TC 검증 SQL 불러오기'));
    const scSel = select([['', '시나리오 선택']], '');
    const tcSel = select([['', 'TC 선택']], '');
    const qList = el('ul', 'wb-history');
    right.append(field('시나리오', scSel), field('TC', tcSel), qList);
    if (validProject()) {
      Api.get('/api/v1/projects/' + enc(project()) + '/scenarios?size=200').then((p) => {
        for (const s of p.items || []) scSel.appendChild(Object.assign(el('option', null, s.scenarioId + ' · ' + s.scenarioName), { value: s.scenarioId }));
      }).catch(() => {});
    }
    scSel.addEventListener('change', async () => {
      tcSel.textContent = '';
      tcSel.appendChild(Object.assign(el('option', null, 'TC 선택'), { value: '' }));
      qList.textContent = '';
      if (!scSel.value) return;
      try {
        const d = await Api.get('/api/v1/scenarios/' + enc(scSel.value));
        tcSel._cases = d.cases;
        for (const tc of d.cases) tcSel.appendChild(Object.assign(el('option', null, tc.tcNo + ' · ' + tc.tcName), { value: tc.tcId }));
      } catch (e) {
        qList.appendChild(el('li', 'tg-err', e.message));
      }
    });
    tcSel.addEventListener('change', () => {
      qList.textContent = '';
      const tc = (tcSel._cases || []).find((x) => x.tcId === tcSel.value);
      if (!tc) return;
      const flat = {};
      const flatten = (o, pre) => {
        for (const [k, v] of Object.entries(o || {})) {
          const p = pre ? (Array.isArray(o) ? pre + '[' + k + ']' : pre + '.' + k) : k;
          if (v && typeof v === 'object') flatten(v, p);
          else flat[p] = v;
        }
      };
      (tc.steps || []).forEach((s) => flatten(s.input, ''));
      let n = 0;
      for (const s of tc.steps || []) {
        for (const q of s.queries || []) {
          if (!q.verifySql) continue;
          n++;
          const li = el('li', null, '#' + s.stepSeq + '.' + q.querySeq + ' ' + (q.targetTable || '') + ' — ' + q.verifySql.replace(/\s+/g, ' '));
          li.title = q.verifySql + (q.expectedResult ? '\n\n기대: ' + q.expectedResult : '');
          li.addEventListener('click', () => {
            sqlArea.value = q.verifySql;
            binds = {};
            for (const [name, src] of Object.entries(q.bind || {})) {
              if (src.literal != null) binds[name] = String(src.literal);
              else if (src.param != null) binds[name] = flat[src.param] != null ? String(flat[src.param]) : '';
              else binds[name] = '';
            }
            persist();
            drawBinds();
          });
          qList.appendChild(li);
        }
      }
      if (!n) qList.appendChild(el('li', 'muted', '검증 SQL 없음'));
    });

    right.appendChild(el('h3', null, '최근 실행'));
    const hist = el('ul', 'wb-history');
    right.appendChild(hist);
    function drawHistory() {
      hist.textContent = '';
      for (const h of loadJson(HIST_KEY, [])) {
        const li = el('li', null, h.sql.replace(/\s+/g, ' '));
        li.title = h.sql;
        li.addEventListener('click', () => {
          sqlArea.value = h.sql;
          binds = { ...(h.binds || {}) };
          persist();
          drawBinds();
        });
        hist.appendChild(li);
      }
      if (!hist.children.length) hist.appendChild(el('li', 'muted', '없음'));
    }
    drawHistory();
  }

  // ================================================================== step 9 test execution

  const EXEC_RUN = { QUEUED: ['대기', 'b-none'], PRECHECK: ['환경 점검', 'b-draft'], RUNNING: ['실행 중', 'b-draft'],
    WAITING_USER: ['확인 대기', 'b-new'], DONE: ['완료', 'b-confirmed'], CANCELLED: ['취소', 'b-none'], FAILED: ['실패', 'b-stale'] };

  async function renderExec() {
    const c = card('9. 테스트 실행', '확정한 테스트 케이스를 테스트 환경(대상 서버)에 실행합니다. 자동: Test Manager가 API 호출·DB 확인·판정, '
      + '보조: 사람이 화면을 조작하고 확인은 자동, 수동: 사람이 수행·판정. LM Studio의 LLM이 요청 구성·판정 제안·실패 원인 분석을 돕고, '
      + 'PASS/FAIL은 규칙이나 사람이 정합니다.');
    if (!needProject(c)) return;
    const stats = el('div', 'wb-stats');
    c.appendChild(stats);
    const env = el('div');
    c.appendChild(env);
    const acts = el('div', 'wb-actions');
    acts.append(
      link('테스트 실행 화면 열기', 'result.html#project=' + enc(project()) + '&tab=run', 'wb-exec-open'),
      link('실행 이력', 'result.html#project=' + enc(project()) + '&tab=runs'),
      link('결과 조회', 'result.html#project=' + enc(project()) + '&tab=results'),
      link('결함 관리', 'defect.html#project=' + enc(project())),
      link('테스트 환경 설정', '../index.html#settings-test-env'));
    c.appendChild(acts);
    const recent = card('최근 실행');
    try {
      const [st, envs, runs] = await Promise.all([
        Api.get('/api/v1/projects/' + enc(project()) + '/test-stats'),
        Api.get('/api/v1/projects/' + enc(project()) + '/test-envs'),
        Api.get('/api/v1/projects/' + enc(project()) + '/exec-runs?limit=10')]);
      stat(stats, '테스트 케이스 (확정)', st.tcTotal + ' (' + st.tcReady + ')');
      stat(stats, '최근 PASS', st.latest.PASS || 0);
      stat(stats, '최근 FAIL', st.latest.FAIL || 0);
      stat(stats, '최근 BLOCK', st.latest.BLOCK || 0);
      stat(stats, '통과율 (정식)', st.passRate == null ? '-' : st.passRate + '%');
      stat(stats, '확인 대기', st.waiting);
      stat(stats, '진행 중 결함', st.openDefects);
      const ai = runs.ai || {};
      const b = el('div', 'uf-banner ' + (envs.envs.length ? 'info' : 'warn'));
      b.appendChild(el('span', null, envs.envs.length
        ? '테스트 환경 ' + envs.envs.length + '개: ' + envs.envs.map((e) => e.envName).join(', ')
        : '등록된 테스트 환경이 없습니다 — 자동·보조 실행 전에 Test Manager 홈에서 테스트 환경(대상 서버 주소·로그인·검증 DB)을 등록하세요. 수동 실행은 가능합니다.'));
      env.appendChild(b);
      env.appendChild(el('p', 'wb-desc', ai.enabled ? 'AI: ' + ai.engine + ' · ' + ai.model : 'AI 꺼짐 (규칙만으로 실행)'));
      if (!st.tcReady) env.appendChild(el('p', 'tg-err', '확정(READY)된 테스트 케이스가 없습니다. 7단계에서 테스트 데이터를 채우고 확정하세요 (초안은 시험 실행만 가능).'));
      const t = table(['#', '상태', '환경', '방법', '진행', '요청']);
      for (const r of runs.runs) {
        row(t, [link(String(r.execRunId), 'result.html#project=' + enc(project()) + '&tab=runs&run=' + r.execRunId), badge(EXEC_RUN, r.status),
          r.envName || '-', { AUTO: '자동', ASSIST: '보조', MANUAL: '수동' }[r.execMode],
          r.doneCnt + '/' + r.totalCnt + ' · P' + r.passCnt + ' F' + r.failCnt + ' B' + r.blockCnt + (r.waitCnt ? ' · 대기 ' + r.waitCnt : ''),
          r.requestedBy + ' ' + dt(r.requestedAt)]);
      }
      if (runs.runs.length) recent.appendChild(t);
      else recent.appendChild(el('p', 'muted', '실행 이력이 없습니다.'));
      if (runs.runs.some((r) => ['QUEUED', 'PRECHECK', 'RUNNING'].includes(r.status))) {
        const tm = setTimeout(() => step === 'exec' && render(), 4000);
        timers.add(tm);
      }
    } catch (e) {
      c.appendChild(el('p', 'tg-err', e.message));
    }
  }

  // ================================================================== init

  async function init() {
    const h = new URLSearchParams(location.hash.slice(1));
    step = STEPS.some((s) => s.id === h.get('step')) ? h.get('step') : 'fe';
    $('wb-user').textContent = Api.user() ? '사용자: ' + Api.user() : '사용자 ID 미설정 (변경 작업 시 입력)';
    // the project code is the system code (system master); Tg.fillProjects keeps it in TM_PROJECT
    await Tg.fillProjects($('wb-project'), async () => {
      await loadSystem();
      go(step);
    });
    await loadSystem();
    render();
  }

  /** Loads the system master of the selected project and shows its baseline / default environment line. */
  async function loadSystem() {
    sys = await Tg.systemInfo(project(), true);
    const line = $('wb-sys-line');
    $('wb-sys-link').href = 'system.html' + (project() ? '#code=' + enc(project()) : '');
    if (!project()) {
      line.textContent = '';
      return;
    }
    if (!sys) {
      line.textContent = '시스템 관리에 등록되지 않은 프로젝트입니다';
      return;
    }
    const env = (sys.envs || []).find((e) => e.isDefault);
    line.textContent = '기준: BE ' + (sys.baseBeRunId ? '#' + sys.baseBeRunId : '없음') + ' · FE ' + (sys.baseFeRunId ? '#' + sys.baseFeRunId : '없음')
      + ' · 환경 ' + (env ? env.envName : '없음');
    if (sys.baselineWarning) line.title = sys.baselineWarning;
  }

  init();
})();
