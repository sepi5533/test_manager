/**
 * Flow list of a RUN (step3_human_loop_design_plan 6.1): RUN selection, filters, confirm state badges and
 * a link to the editor. Read-only Tabulator with remote pages. Values are inserted as text only.
 */
(() => {
  const STATE_BADGE = {
    NONE: ['미확정', 'b-none'],
    DRAFT: ['편집 중', 'b-draft'],
    CONFIRMED: ['확정', 'b-confirmed'],
    AI_UPDATED: ['AI 갱신', 'b-ai'],
    STALE: ['RAW 갱신', 'b-stale'],
  };
  const $ = (id) => document.getElementById(id);
  const el = (tag, cls, text) => {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    return e;
  };

  const hash = new URLSearchParams(location.hash.slice(1));
  $('f-user').textContent = Api.user() ? '사용자: ' + Api.user() : '';
  $('f-q').value = hash.get('q') || '';
  $('f-entry').value = hash.get('entry') || '';
  $('f-ai').value = hash.get('ai') || '';
  $('f-confirm').value = hash.get('confirm') || '';
  $('f-menu').checked = hash.get('menu') === '1';
  $('f-verify').checked = hash.get('verify') === '1';
  let view = ['SCREEN', 'BACKEND', 'ALL'].includes(hash.get('view')) ? hash.get('view') : 'SCREEN'; // process flow kind
  let shown = view; // kind actually listed (a system without screens: BACKEND)

  let table = null;
  let projectCode = null;
  let menuRunId = null; // FRONTEND RUN whose menu tree names the flows (from the flow list)
  let envs = null; // test environments of the project: where the real screen is opened
  let menuParam; // system rule frontend.menu-open-param (undefined: not loaded yet)
  let scenarioByKey = {}; // step 4: flowKey → scenario row of the project
  let scenarioProject = null;

  async function loadScenarios(project) {
    if (!project || project === scenarioProject) return;
    scenarioProject = project;
    scenarioByKey = {};
    try {
      const r = await Api.get('/api/v1/projects/' + encodeURIComponent(project) + '/scenarios?size=500');
      for (const s of r.items || []) if (s.flowKey) scenarioByKey[s.flowKey] = s;
    } catch (e) {
      /* step 4 off or not migrated: no badges */
    }
  }

  function generate(uflowIds) {
    TgRun.open({ projectCode, uflowIds, runId: Number($('f-run').value) || null, onDone: () => {
      scenarioProject = null;
      table && table.setData();
    } });
  }

  function writeHash() {
    const h = new URLSearchParams();
    if ($('f-run').value) h.set('run', $('f-run').value);
    if ($('f-q').value) h.set('q', $('f-q').value);
    if ($('f-entry').value) h.set('entry', $('f-entry').value);
    if ($('f-ai').value) h.set('ai', $('f-ai').value);
    if ($('f-confirm').value) h.set('confirm', $('f-confirm').value);
    if ($('f-module').value) h.set('module', $('f-module').value);
    if ($('f-menu').checked) h.set('menu', '1');
    if ($('f-verify').checked) h.set('verify', '1');
    if (view !== 'SCREEN') h.set('view', view);
    history.replaceState(null, '', '#' + h.toString());
  }

  async function loadRuns() {
    const page = await Api.get('/api/v1/runs?status=COMPLETED&size=100');
    const runs = (page.content || []).filter((r) => r.sourceKind !== 'FRONTEND');
    const sel = $('f-run');
    sel.textContent = '';
    for (const r of runs) {
      const o = el('option', null, '#' + r.runId + ' · ' + r.projectCode + ' · ' + (r.sourceKind || '') + ' · ' + String(r.createdAt || '').replace('T', ' ').slice(0, 16));
      o.value = r.runId;
      sel.appendChild(o);
    }
    if (!runs.length) sel.appendChild(el('option', null, '완료된 RUN 없음'));
    const want = hash.get('run');
    const stored = Tg.project() ? localStorage.getItem('tm.analysisRun.' + Tg.project()) : null;
    if (want && runs.some((r) => String(r.runId) === want)) sel.value = want;
    else if (stored && runs.some((r) => String(r.runId) === stored)) sel.value = stored; // the RUN last chosen in a test menu
    else {
      // no RUN in the link: the baseline backend RUN of the current system (system management › 기준 RUN)
      const sys = await Tg.systemInfo(Tg.project());
      if (sys && runs.some((r) => r.runId === sys.baseBeRunId)) sel.value = String(sys.baseBeRunId);
    }
    runProject = Object.fromEntries(runs.map((r) => [String(r.runId), r.projectCode]));
    rememberRun();
  }

  let runProject = {};
  /** The chosen RUN becomes the RUN of the test menus (scenario, execution, defects, test data) too. */
  function rememberRun() {
    const v = $('f-run').value;
    if (runProject[v]) Tg.rememberRun(runProject[v], v);
  }

  function query(page, size) {
    const p = new URLSearchParams();
    p.set('page', String(page - 1));
    p.set('size', String(size));
    if ($('f-q').value.trim()) p.set('q', $('f-q').value.trim());
    if ($('f-module').value) p.set('module', $('f-module').value);
    if ($('f-entry').value) p.set('entryType', $('f-entry').value);
    if ($('f-ai').value) p.set('aiStatus', $('f-ai').value);
    if ($('f-confirm').value) p.set('confirm', $('f-confirm').value);
    if ($('f-menu').checked) p.set('menuOnly', 'true');
    if ($('f-verify').checked) p.set('verifyOnly', 'true');
    p.set('view', view);
    p.set('sort', view === 'BACKEND' ? 'URL' : 'MENU');
    return p.toString();
  }

  /**
   * Rows arrive sorted by menu (sort=MENU): number the menus of the page (n) and the functions inside
   * each menu (n-k); _first marks the first row of a menu, where the menu name is shown.
   */
  function numberByMenu(items) {
    let no = 0;
    let key = null;
    let k = 0;
    for (const f of items) {
      const m = f.menus || {};
      const mk = shown === 'BACKEND' ? Tg.flowModule(f) : m.menuId || m.first || '';
      if (mk !== key || no === 0) {
        no++;
        k = 0;
        key = mk;
        f._first = true;
      }
      k++;
      f._no = no;
      f._k = k;
    }
  }

  async function testEnvs() {
    if (envs) return envs;
    try {
      const r = await Api.get('/api/v1/projects/' + encodeURIComponent(projectCode) + '/test-envs');
      envs = (Array.isArray(r) ? r : r.envs || []).filter((e) => e.useYn !== 'N' && e.baseUrl);
    } catch (e) {
      envs = [];
    }
    return envs;
  }

  /** Opens url in the named window with a POST form (values as hidden inputs). */
  function postOpen(url, target, values) {
    const f = document.createElement('form');
    f.method = 'POST';
    f.action = url;
    f.target = target;
    f.style.display = 'none';
    for (const [k, v] of Object.entries(values)) {
      const i = document.createElement('input');
      i.type = 'hidden';
      i.name = k;
      i.value = v;
      f.appendChild(i);
    }
    document.body.appendChild(f);
    f.submit();
    f.remove();
  }

  /** Request parameter that carries the menu ID when a screen is opened (systems that grant buttons per entered menu). */
  async function menuOpenParam() {
    if (menuParam !== undefined) return menuParam;
    menuParam = null;
    try {
      const r = await Api.get('/api/v1/systems/' + encodeURIComponent(projectCode) + '/rules');
      const rule = (r.rules || []).find((x) => x.key === 'frontend.menu-open-param');
      const v = rule && rule.effectiveValue;
      if (typeof v === 'string' && v.trim()) menuParam = v.trim();
    } catch (e) {
      /* no system rules: open the bare URL */
    }
    return menuParam;
  }

  /** Menu (screen) popup: path, entry URL, the programs behind it, and the real screen on a test environment. */
  /** A route the browser can open as is: optional params (:id?) dropped; null with a required :param or a wildcard. */
  function concreteRoute(r) {
    const out = String(r).replace(/\/:[^/]+\?/g, '');
    return /[:*]/.test(out) ? null : out || '/';
  }

  async function showMenu(m) {
    const body = el('div', 'uf-menu-dlg');
    const dl = el('dl', 'tg-dl');
    const put = (k, v) => {
      dl.append(el('dt', null, k), el('dd', null, v == null || v === '' ? '-' : v));
    };
    put('메뉴', m.source === 'COMMON' ? '공통 API (' + m.uiMenus + '개 메뉴에서 사용)' : m.first || '(메뉴 없음)');
    put('메뉴 ID', m.menuId);
    let menu = null;
    let programs = [];
    let route = null;
    if (menuRunId && m.menuId) {
      try {
        const rows = await Api.get('/api/v1/runs/' + menuRunId + '/fe/menus?q=' + encodeURIComponent(m.menuId));
        menu = (rows || []).find((x) => x.menuId === m.menuId) || null;
        programs = await Api.get('/api/v1/runs/' + menuRunId + '/fe/menus/' + encodeURIComponent(m.menuId) + '/programs');
        // React: the menu URL may be a legacy .do address the app only maps from its own menu (legacyPaths);
        // open the route of the menu's entry screen instead (a route without :params)
        // the route the app itself maps the menu URL to (legacyPaths), else a concrete route of the entry screen:
        // /approvals/:id? opens as /approvals; a route with a required :param cannot be opened from the menu
        route = menu && menu.openRoute ? menu.openRoute : null;
        if (!route) {
          const screens = await Api.get('/api/v1/runs/' + menuRunId + '/fe/menus/' + encodeURIComponent(m.menuId) + '/screens');
          for (const x of screens || []) {
            if (x.reachType !== 'ENTRY' || !x.screen || x.screen.techType !== 'REACT') continue;
            let all = [x.screen.routePath];
            try { all = all.concat(JSON.parse(x.screen.routePathsJson || '[]')); } catch (e) { /* one route */ }
            route = all.filter(Boolean).map(concreteRoute).find(Boolean) || null;
            if (route) break;
          }
        }
      } catch (e) {
        /* menu details are optional */
      }
    }
    // entry route (React) or entry URL of the menu, else the page-like URLs of its flows on this page (list / view / regist ...)
    const urls = [];
    if (route) urls.push([route, '메뉴 진입 화면']);
    else if (menu && menu.entryUrl) urls.push([menu.entryUrl, '메뉴 진입 화면']);
    else if (table) {
      const key = m.menuId || m.first || '';
      for (const r of table.getData()) {
        const rm = r.menus || {};
        if ((rm.menuId || rm.first || '') !== key) continue;
        const u = ((r.entry || {}).url || '').split(',')[0];
        const last = u.split('/').pop() || '';
        if (u && !/^ajax|excel|delete|insert|update|save/i.test(last)) urls.push([u, r.title || last]);
      }
    }
    put('진입 URL', route && menu && menu.entryUrl && menu.entryUrl !== route ? menu.entryUrl + '  →  ' + route + ' (화면 경로)'
      : urls.length ? urls[0][0] : null);
    body.appendChild(dl);

    const list = await testEnvs();
    const param = await menuOpenParam();
    const open = el('div', 'uf-menu-open');
    if (!urls.length) open.appendChild(el('p', 'muted', '열 수 있는 화면 URL이 없습니다 (메뉴 진입 URL 미등록).'));
    else if (!list.length) open.appendChild(el('p', 'muted', '테스트 환경이 없습니다. 홈 › 테스트 실행 환경에서 대상 서버를 등록하면 여기서 실제 화면을 열 수 있습니다.'));
    else {
      for (const env of list) {
        const base = env.baseUrl.replace(/\/+$/, '');
        // login and screen open in the same named tab: log in there once, then every [화면 열기] reuses the session
        const tab = 'tm-screen-' + env.envId;
        if (env.authKind === 'FORM') {
          const auth = env.auth || {};
          const loginPage = auth.loginPage || (/login/i.test(env.healthPath || '') ? env.healthPath : '/');
          const lg = el('a', 'btn btn-sm btn-sec', '① 로그인 · ' + env.envName);
          lg.href = base + (loginPage.startsWith('/') ? loginPage : '/' + loginPage);
          lg.target = tab;
          lg.title = lg.href + ' — 대상 서버에 아직 로그인하지 않았으면 먼저 누르세요';
          open.appendChild(lg);
        }
        for (const [u, label] of urls.slice(0, 6)) {
          const a = el('a', 'btn btn-sm', (env.authKind === 'FORM' ? '② ' : '') + '화면 열기 · ' + env.envName + (urls.length > 1 ? ' · ' + label : ''));
          a.href = base + u;
          a.target = tab;
          a.title = a.href + (param && m.menuId ? ' (POST ' + param + '=' + m.menuId + ')' : '');
          if (param && m.menuId) {
            // the menu ID goes in a POST body, as the system's own menu navigation sends it: a query string would
            // change the URL that URL-pattern security (e.g. eGov regex resources) authorizes and be refused
            a.addEventListener('click', (e) => {
              e.preventDefault();
              postOpen(a.href, tab, { [param]: m.menuId });
            });
          }
          open.appendChild(a);
        }
      }
      if (!param) open.appendChild(el('p', 'muted', '버튼이 보이지 않으면: 메뉴로 들어와야 버튼 권한이 정해지는 시스템입니다. 시스템 관리 › 분석 규칙 › "메뉴 화면 열기 파라미터"에 메뉴 ID 파라미터 이름(cpms: selectedMenuId)을 지정하세요.'));
      open.appendChild(el('p', 'muted', list.some((e) => e.authKind === 'FORM')
        ? '대상 서버에 로그인하지 않았으면 ① 로그인을 먼저 누르고 열린 탭에서 로그인한 뒤 ② 화면 열기를 누르세요. 두 버튼은 같은 탭을 씁니다. '
          + '로그인 전에 화면부터 열면 시스템에 따라 "접근 권한이 없습니다"가 나올 수 있습니다 (대상 서버가 기동되어 있어야 합니다).'
        : '새 탭에서 대상 서버 화면이 열립니다 (대상 서버가 기동되어 있어야 합니다).'));
    }
    body.appendChild(open);

    if (programs && programs.length) {
      body.appendChild(el('h4', null, '연결 프로그램'));
      const ul = el('ul', 'uf-menu-prog');
      for (const p of programs) {
        ul.appendChild(el('li', null, [p.controllerName, p.serviceImplName || p.serviceName, p.mapperText].filter(Boolean).join(' → ')
          + (p.roleType ? ' (' + p.roleType + ')' : '')));
      }
      body.appendChild(ul);
    }
    Tg.dialog('메뉴(화면)', body, [['닫기', true]]);
  }

  function editLink(d, text) {
    const a = el('a', null, text);
    a.href = 'flow-editor.html#flow=' + d.flowId;
    a.style.color = 'inherit';
    a.dataset.testid = 'uf-flows-open-' + d.flowId;
    return a;
  }

  function build() {
    table = new Tabulator('#uf-flows-grid', {
      layout: 'fitColumns',
      persistence: { columns: ['width'] },
      persistenceID: 'uf-flows-menu',
      columnDefaults: { headerSort: false, resizable: true },
      rowFormatter: (row) => row.getElement().classList.toggle('uf-menu-first', !!row.getData()._first),
      height: 'calc(100vh - 380px)',
      placeholder: '흐름 없음',
      pagination: true,
      paginationMode: 'remote',
      paginationSize: 50,
      paginationSizeSelector: [25, 50, 100, 200],
      ajaxURL: 'flows',
      ajaxRequestFunc: async (url, config, params) => {
        const runId = $('f-run').value;
        if (!runId || isNaN(Number(runId))) return { last_page: 1, data: [] };
        const res = await Api.get('/api/v1/runs/' + runId + '/flows?' + query(params.page || 1, params.size || 50));
        menuRunId = res.menuRunId;
        if (projectCode !== res.projectCode) {
          envs = null;
          menuParam = undefined;
          // business modules of the RUN's system; a module no longer there is dropped from the filter
          projectCode = res.projectCode;
          const had = $('f-module').value;
          await Tg.fillModules($('f-module'), projectCode, had || hash.get('module') || '');
          if (had && $('f-module').value !== had) {
            setTimeout(reload, 0);
          }
        }
        await loadScenarios(projectCode);
        shown = Tg.flowViewShown(res, view);
        Tg.flowViewTabs($('f-views'), res, shown, (v) => {
          view = v;
          reload();
        });
        $('f-view-note').textContent = Tg.flowViewNote(res, shown);
        numberByMenu(res.items || [], ((params.page || 1) - 1) * (params.size || 50));
        return { last_page: Math.max(1, Math.ceil(res.total / res.size)), last_row: res.total, data: res.items };
      },
      columns: [
        { title: '메뉴(화면) · 모듈', field: 'menus', minWidth: 200, widthGrow: 2, formatter: (c) => {
          const d = c.getRow().getData();
          if (!d._first) return '';
          const m = c.getValue() || {};
          const s = el('a', 'uf-menu-cell');
          s.href = '#';
          const menuText = m.source === 'COMMON' ? '공통 API (' + m.uiMenus + '개 메뉴에서 사용)'
            : m.first ? m.first + (m.count > 1 ? ' 외 ' + (m.count - 1) : '') : '(메뉴 없음)';
          s.append(el('b', 'uf-fno', d._no + '.'), ' ' + (shown === 'BACKEND' ? Tg.flowModule(d) + (m.first ? '  (' + menuText + ')' : '') : menuText));
          s.title = '클릭: 메뉴 정보 · 실제 화면 열기\n' + (m.menuId ? m.menuId + ' · ' : '')
            + (m.source === 'URL' ? '메뉴 진입 URL과 같은 모듈 경로로 찾은 메뉴' : m.source === 'UI' ? '화면 분석으로 연결된 메뉴'
              : m.source === 'COMMON' ? '여러 메뉴의 화면이 함께 호출하는 공통 API (특정 메뉴에 속하지 않음)' : '');
          s.dataset.testid = 'uf-flows-menu-' + (m.menuId || d._no);
          s.addEventListener('click', (e) => {
            e.preventDefault();
            e.stopPropagation();
            showMenu(m);
          });
          return s;
        } },
        { title: '기능', field: 'title', minWidth: 200, widthGrow: 2, formatter: (c) => {
          const d = c.getRow().getData();
          const e = d.entry || {};
          const url = e.url || '';
          const title = d.title || '';
          const cut = title.lastIndexOf(' · ');
          const box = el('span');
          box.appendChild(el('b', 'uf-fno', d._no + '-' + d._k));
          box.appendChild(editLink(d, ' ' + (cut >= 0 ? title.slice(cut + 3) : title || '(제목 없음)')));
          const tail = url.split(',')[0].split('/').pop();
          if (tail) box.appendChild(el('span', 'muted uf-furl', ' ' + tail + (url.includes(',') ? ' 외' : '')));
          const badge = Tg.SCREEN_LINK_BADGE[d.screenLink];
          if (badge && (shown !== 'SCREEN' || d.screenLink !== 'LINKED')) box.appendChild(el('span', 'badge ' + badge[1], badge[0]));
          box.title = '흐름 #' + d.flowId + ' · ' + [e.type, e.httpMethod, url].filter(Boolean).join(' ') + (title ? '\n제목: ' + title : '')
            + (d.titleSource === 'MENU' && d.rawTitle ? '\n원래 제목: ' + d.rawTitle : '')
            + (d.screenTrigger ? '\n화면 근거: ' + d.screenTrigger : '') + '\n' + (d.flowKey || '');
          return box;
        } },
        { title: '단계 / 검증', field: 'stepCount', width: 100, hozAlign: 'right', formatter: (c) => el('span', null, c.getValue() + ' / ' + c.getRow().getData().verifyCount) },
        { title: 'AI', field: 'aiStatus', width: 90, formatter: (c) => el('span', 'badge ' + (c.getValue() === 'DONE' ? 'b-confirmed' : c.getValue() === 'FAILED' ? 'b-stale' : 'b-none'), c.getValue()) },
        { title: '확정', field: 'confirm', minWidth: 210, formatter: (c) => {
          const v = c.getValue() || {};
          const box = el('span');
          const [label, cls] = STATE_BADGE[v.state] || [v.state, 'b-none'];
          box.appendChild(el('span', 'badge ' + cls, label));
          if (v.versionNo) box.appendChild(el('span', 'muted', ' v' + v.versionNo + ' · ' + (v.by || '') + ' · ' + String(v.at || '').replace('T', ' ').slice(0, 16)));
          if (v.state === 'DRAFT' && v.draftBy) box.appendChild(el('span', 'muted', ' (' + v.draftBy + ')'));
          return box;
        } },
        { title: '편집 중', field: 'lockedBy', width: 100, formatter: (c) => (c.getValue() ? el('span', 'badge b-lock', c.getValue()) : el('span', 'muted', '')) },
        { title: '시나리오 (4단계)', field: 'flowKey', minWidth: 170, headerSort: false, formatter: (c) => {
          const r = c.getRow().getData();
          const s = scenarioByKey[r.flowKey];
          const box = el('span');
          if (s) {
            const a = el('a', null, s.scenarioId);
            a.href = 'scenario.html#project=' + encodeURIComponent(projectCode) + '&scenario=' + encodeURIComponent(s.scenarioId);
            a.style.color = 'var(--primary)';
            box.appendChild(a);
            box.appendChild(document.createTextNode(' '));
            box.appendChild(Tg.badge(Tg.STATUS, s.status));
            if (s.stale) box.appendChild(el('span', 'badge b-stale', 'STALE'));
            return box;
          }
          const uflowId = r.confirm && r.confirm.confirmedUflowId;
          if (!uflowId) return el('span', 'muted', '확정 후 생성');
          const b = el('button', 'btn-sm btn-sec', 'TC 생성');
          b.type = 'button';
          b.dataset.testid = 'uf-flows-gen-' + r.flowId;
          b.addEventListener('click', (e) => {
            e.stopPropagation();
            generate([Number(uflowId)]);
          });
          box.appendChild(b);
          return box;
        } },
      ],
    });
    table.on('rowDblClick', (e, row) => {
      location.href = 'flow-editor.html#flow=' + row.getData().flowId;
    });
  }

  let timer = null;
  function reload() {
    writeHash();
    clearTimeout(timer);
    timer = setTimeout(() => table && table.setData(), 250);
  }

  ['f-run', 'f-module', 'f-entry', 'f-ai', 'f-confirm', 'f-menu', 'f-verify'].forEach((id) => $(id).addEventListener('change', reload));
  $('f-run').addEventListener('change', rememberRun);
  $('f-q').addEventListener('input', reload);
  $('f-gen').addEventListener('click', () => (projectCode ? generate([]) : alert('RUN을 먼저 선택하세요.')));

  // the module filter of the RUN's system: filled before the first load so a #module= link applies
  const moduleReady = (async () => {
    const want = hash.get('module') || '';
    const run = hash.get('run');
    let code = Tg.project();
    if (run) {
      try {
        code = (await Api.get('/api/v1/runs/' + encodeURIComponent(run))).projectCode || code;
      } catch (e) {
        /* keep the current project */
      }
    }
    await Tg.fillModules($('f-module'), code, want);
  })();

  Promise.all([loadRuns(), moduleReady])
    .catch((e) => {
      $('f-run').appendChild(el('option', null, 'RUN 조회 실패: ' + e.message));
    })
    .finally(() => {
      build();
      writeHash();
    });
})();
