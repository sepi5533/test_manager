/**
 * System management (system_info_manager 4.5): the systems under analysis with their basic information, source
 * units, business modules, test environments, baseline RUNs (with the settings each RUN used) and, since phase 2, the
 * menu source, analysis rules and repository credentials, and since phase 3 the dashboard with the readiness check and
 * analysis sets, the settings probe and the documents / gold list. Values from the server are inserted as text only.
 */
(() => {
  const { $, el, button, field, input, select, dt } = Tg;
  const enc = encodeURIComponent;

  const TABS = [
    { id: 'dashboard', title: '대시보드', render: renderDashboard },
    { id: 'basic', title: '기본 정보', render: renderBasic },
    { id: 'sources', title: '소스 구성', render: renderSources },
    { id: 'modules', title: '업무 모듈', render: renderModules },
    { id: 'envs', title: '실행 환경', render: renderEnvs },
    { id: 'baseline', title: '기준 RUN', render: renderBaseline },
    { id: 'menu', title: '메뉴 출처', render: renderMenuSource },
    { id: 'rules', title: '분석 규칙', render: renderRules },
    { id: 'risk', title: '리스크 기준표', render: renderRiskSheet },
    { id: 'probe', title: '자동 탐지', render: renderProbe },
    { id: 'docs', title: '문서·정답', render: renderDocs },
    { id: 'reqdocs', title: '요구사항 정의서', render: renderReqDocs },
  ];
  const LABEL = {
    systemType: { WEB_SSR: '서버 렌더링 웹 (JSP 등)', WEB_SPA: '화면·API 분리 (SPA)', API: 'API 전용', BATCH: '배치', MIXED: '혼합', EAI: 'EAI 연계 (화면 없음)', FEP: 'FEP 대외 전문 (화면 없음)', INTERFACE: '기타 대외 인터페이스 (화면 없음)' },
    status: { ACTIVE: '분석 중', HOLD: '보류', CLOSED: '종료' },
    framework: { SPRING_MVC: 'Spring MVC', EGOV: '전자정부(eGov)', SPRING_BOOT: 'Spring Boot', OTHER: '기타' },
    uiTech: { JSP_TILES: 'JSP + Tiles', JSP: 'JSP', REACT: 'React', VUE: 'Vue', OTHER: '기타', NONE: '화면 없음' },
    persistence: { MYBATIS: 'MyBatis', JPA: 'JPA', JDBC: 'JDBC', OTHER: '기타' },
    dbKind: { ORACLE: 'Oracle', MYSQL: 'MySQL', POSTGRESQL: 'PostgreSQL', MSSQL: 'SQL Server', OTHER: '기타' },
    languageLevel: { JAVA_8: 'Java 8', JAVA_11: 'Java 11', JAVA_17: 'Java 17', JAVA_21: 'Java 21' },
    sourceRole: { BACKEND: 'BACKEND (Java)', FRONTEND: 'FRONTEND (화면)', FULL: 'FULL (Java+화면)', COMMON: 'COMMON (공통 모듈)', SQL: 'SQL (스크립트)', DOC: 'DOC (문서)' },
  };
  const RUN_STATUS = { ACCEPTED: '대기', RUNNING: '실행 중', COMPLETED: '완료', FAILED: '실패', PARTIAL: '일부' };
  const CHARSETS = ['UTF-8', 'MS949', 'EUC-KR'];

  let codes = null;
  let systems = [];
  let current = null; // system detail, or {} while registering a new one
  let tab = 'dashboard';

  // ================================================================== list

  async function loadList(selectCode) {
    try {
      const r = await Api.get('/api/v1/systems?includeUnused=' + $('sy-unused').checked);
      systems = r.systems || [];
      codes = r.codes;
    } catch (e) {
      $('sy-list').textContent = '';
      $('sy-list').appendChild(el('li', 'tg-err', e.message));
      return;
    }
    drawList();
    const want = selectCode || (current && current.systemCode) || hash().get('code') || localStorage.getItem('TM_PROJECT');
    const pick = systems.find((s) => s.systemCode === want) || systems[0];
    if (pick) await open(pick.systemCode);
    else if (!current) renderEmpty();
  }

  function drawList() {
    const q = $('sy-search').value.trim().toLowerCase();
    const ul = $('sy-list');
    ul.textContent = '';
    for (const s of systems) {
      if (q && !(s.systemCode + ' ' + (s.systemName || '')).toLowerCase().includes(q)) continue;
      const li = el('li', (current && current.systemCode === s.systemCode ? 'on' : '') + (s.useYn === 'N' ? ' off' : ''));
      li.dataset.testid = 'sy-item-' + s.systemCode;
      li.appendChild(el('b', null, s.systemCode));
      li.appendChild(el('span', null, (s.systemName && s.systemName !== s.systemCode ? s.systemName + ' · ' : '') + (s.systemType || '')
        + (s.useYn === 'N' ? ' · 사용 안 함' : s.status && s.status !== 'ACTIVE' ? ' · ' + (LABEL.status[s.status] || s.status) : '')));
      li.appendChild(el('div', 'muted', '소스 ' + (s.sourceCount || 0) + ' · 모듈 ' + (s.moduleCount || 0) + ' · 환경 ' + (s.envCount || 0)
        + ' · RUN ' + (s.runCount || 0)));
      li.addEventListener('click', () => open(s.systemCode));
      ul.appendChild(li);
    }
    if (!ul.children.length) ul.appendChild(el('li', 'muted', systems.length ? '검색 결과 없음' : '등록된 시스템이 없습니다'));
  }

  async function open(code, keepTab) {
    try {
      current = await Api.get('/api/v1/systems/' + enc(code));
    } catch (e) {
      if (e.status === 404 && systems.some((x) => x.systemCode === code)) { // deleted meanwhile (another tab / user)
        return forgetSystem(code, '시스템 ' + code + '이(가) 삭제되어 목록에서 뺐습니다.');
      }
      Tg.showError(e, '시스템 조회 실패');
      return;
    }
    localStorage.setItem('TM_PROJECT', current.systemCode);
    if (!keepTab) tab = TABS.some((t) => t.id === hash().get('tab') && !t.disabled) ? hash().get('tab') : tab;
    setHash();
    drawList();
    render();
  }

  function hash() {
    return new URLSearchParams(location.hash.slice(1));
  }

  function setHash() {
    const h = new URLSearchParams();
    if (current && current.systemCode) h.set('code', current.systemCode);
    h.set('tab', tab);
    history.replaceState(null, '', '#' + h.toString());
  }

  function renderEmpty() {
    const m = $('sy-main');
    m.textContent = '';
    const c = el('div', 'sy-card sy-empty');
    c.appendChild(el('p', null, '등록된 시스템이 없습니다. 왼쪽 [+ 등록]으로 분석 대상 시스템을 등록하세요.'));
    m.appendChild(c);
  }

  // ================================================================== frame

  function render() {
    const m = $('sy-main');
    m.textContent = '';
    const c = el('div', 'sy-card');
    const isNew = !current.systemCode;
    const h = el('h2', null, isNew ? '시스템 등록' : (current.systemName || current.systemCode));
    if (!isNew) {
      if (current.systemName && current.systemName !== current.systemCode) h.appendChild(el('span', 'muted', '(' + current.systemCode + ')'));
      if (current.useYn === 'N') h.appendChild(el('span', 'badge b-stale', '사용 안 함'));
    }
    c.appendChild(h);
    if (!isNew) {
      const be = current.baseBeRun;
      const fe = current.baseFeRun;
      const env = (current.envs || []).find((e) => e.isDefault);
      c.appendChild(el('p', 'muted', '기준: BE ' + (be ? '#' + be.runId : '없음') + ' · FE ' + (fe ? '#' + fe.runId : '없음')
        + ' · 환경 ' + (env ? env.envName : '없음')));
    }
    const tabs = el('div', 'sy-tabs');
    for (const t of TABS) {
      const b = button(t.title, tab === t.id ? 'on' : null, () => {
        tab = t.id;
        setHash();
        render();
      }, 'sy-tab-' + t.id);
      b.disabled = !!t.disabled || (isNew && t.id !== 'basic');
      if (t.disabled) b.title = '2차 개발 범위입니다 (system_info_manager 5장)';
      tabs.appendChild(b);
    }
    c.appendChild(tabs);
    const body = el('div');
    c.appendChild(body);
    m.appendChild(c);
    (TABS.find((t) => t.id === tab) || TABS[0]).render(body);
  }

  function options(map, list, withBlank) {
    const out = withBlank ? [['', withBlank]] : [];
    for (const v of list || Object.keys(map)) out.push([v, map[v] || v]);
    return out;
  }

  function msg(box, cls, text) {
    box.className = 'sy-msg ' + (cls || '');
    box.textContent = text || '';
  }

  // ================================================================== 1 basic information

  function renderBasic(body) {
    const s = current;
    const isNew = !s.systemCode;
    const f = el('div', 'sy-form');
    const code = input('text', s.systemCode || '', { maxLength: 50, placeholder: '예: cpms_webcontent (영문·숫자·_ . -)' });
    code.readOnly = !isNew;
    code.dataset.testid = 'sy-code';
    const name = input('text', s.systemName || '', { maxLength: 200, placeholder: '예: CPMS 준법지원시스템' });
    name.dataset.testid = 'sy-name';
    const type = select(options(LABEL.systemType, codes && codes.systemTypes), s.systemType || 'WEB_SSR');
    type.dataset.testid = 'sy-type';
    const status = select(options(LABEL.status, codes && codes.statuses), s.status || 'ACTIVE');
    const fw = select(options(LABEL.framework, codes && codes.frameworks, '(미지정)'), s.framework || '');
    const ui = select(options(LABEL.uiTech, codes && codes.uiTechs, '(미지정)'), s.uiTech || '');
    const per = select(options(LABEL.persistence, codes && codes.persistences, '(미지정)'), s.persistence || '');
    const db = select(options(LABEL.dbKind, codes && codes.dbKinds, '(미지정)'), s.dbKind || '');
    const lang = select(options(LABEL.languageLevel, codes && codes.languageLevels, '(전역 기본값)'), s.languageLevel || '');
    const cs = select([['', '(전역 기본값)']].concat(CHARSETS.map((x) => [x, x])), s.sourceCharset || '');
    if (s.sourceCharset && !CHARSETS.includes(s.sourceCharset)) cs.appendChild(Object.assign(el('option', null, s.sourceCharset), { value: s.sourceCharset }));
    cs.value = s.sourceCharset || '';
    const owner = input('text', s.ownerId || '', { maxLength: 100, placeholder: 'Test Manager 쪽 담당자' });
    const biz = input('text', s.bizOwner || '', { maxLength: 200, placeholder: '업무 부서·담당자' });
    const desc = input('textarea', s.description || '', { maxLength: 2000, placeholder: '시스템 설명 (업무 범위·주요 기능)' });

    const codeField = field('① 시스템 코드', code);
    if (!isNew) codeField.appendChild(el('span', 'muted', '등록 후 변경 불가 (기존 프로젝트 코드와 같은 값)'));
    f.append(codeField, field('시스템명', name), field('② 시스템 유형', type), field('상태', status));
    const pair = (a, b) => {
      const d = el('div', 'sy-pair');
      d.append(a, b);
      return d;
    };
    f.append(field('프레임워크 / 화면', pair(fw, ui)), field('영속성 / DB', pair(per, db)), field('Java / 문자셋', pair(lang, cs)),
      field('담당자 / 업무 부서', pair(owner, biz)));
    const df = field('설명', desc);
    df.classList.add('full');
    f.appendChild(df);
    const guide = el('p', 'muted full');
    const syncGuide = () => {
      guide.textContent = '소스 구성 안내: ' + ((codes && codes.roleGuide && codes.roleGuide[type.value]) || '')
        + (['WEB_SSR', 'WEB_SPA', 'MIXED'].includes(type.value) ? ' · 프로세스 흐름도: 화면 연결 흐름 + 화면 미적용 흐름' : ' · 프로세스 흐름도: 화면 미적용 흐름만 (백엔드·인터페이스 테스트)');
    };
    type.addEventListener('change', syncGuide);
    syncGuide();
    f.appendChild(guide);
    if (!isNew) {
      const scope = el('div');
      const mods = s.scope && s.scope.modules;
      if (mods && mods.length) mods.forEach((m) => scope.appendChild(el('span', 'sy-chip', m)));
      else scope.appendChild(el('span', 'muted', '전체 (업무 모듈 탭에서 범위를 좁힐 수 있습니다)'));
      const sf = field('③ 분석 범위 (업무 모듈)', scope);
      sf.classList.add('full');
      f.appendChild(sf);
    }
    body.appendChild(f);
    const out = el('p', 'sy-msg');
    const acts = el('div', 'wb-actions');
    const value = () => ({
      systemCode: code.value.trim(), systemName: name.value.trim(), systemType: type.value, status: status.value,
      framework: fw.value || null, uiTech: ui.value || null, persistence: per.value || null, dbKind: db.value || null,
      languageLevel: lang.value || null, sourceCharset: cs.value || null, ownerId: owner.value.trim() || null,
      bizOwner: biz.value.trim() || null, description: desc.value.trim() || null,
    });
    if (!isNew) {
      if (s.useYn === 'N') {
        acts.appendChild(button('다시 사용', 'btn-sec', () => save({ useYn: 'Y' }, '사용으로 바꿨습니다'), 'sy-enable'));
      } else {
        acts.appendChild(button('사용 중지', 'btn-sec', async () => {
          if (!Tg.needUser()) return;
          const ok = await Tg.dialog('사용 중지', el('p', null, s.systemCode + ' 시스템을 사용 중지합니다. 분석 결과와 테스트 데이터는 지우지 않으며 '
            + '[사용 안 함 포함]에서 다시 사용으로 바꿀 수 있습니다.'), [['사용 중지', true, 'sy-disable-ok'], ['취소', false]]);
          if (!ok) return;
          try {
            await Api.del('/api/v1/systems/' + enc(s.systemCode));
            await open(s.systemCode, true);
            loadList(s.systemCode);
          } catch (e) {
            Tg.showError(e, '사용 중지 실패');
          }
        }, 'sy-disable'));
      }
      acts.appendChild(button('영구 삭제', 'btn-danger', () => purgeSystem(s), 'sy-purge'));
    } else {
      acts.appendChild(button('취소', 'btn-sec', () => {
        current = null;
        loadList();
      }));
    }
    acts.appendChild(button(isNew ? '등록' : '저장', null, () => {
      const v = value();
      if (isNew && !/^[A-Za-z0-9_.-]{1,50}$/.test(v.systemCode)) return msg(out, 'err', '시스템 코드는 영문·숫자·_ . - 50자 이내로 입력하세요');
      if (!v.systemName) return msg(out, 'err', '시스템명을 입력하세요');
      return isNew ? create(v) : save(v, '저장했습니다');
    }, 'sy-save'));
    body.append(out, acts);

    async function create(v) {
      if (!Tg.needUser()) return;
      try {
        const r = await Api.post('/api/v1/systems', v);
        current = r;
        tab = 'sources';
        await loadList(r.systemCode);
      } catch (e) {
        msg(out, 'err', e.message);
      }
    }

    async function save(v, done) {
      if (!Tg.needUser()) return;
      try {
        current = await Api.put('/api/v1/systems/' + enc(s.systemCode), v);
        render();
        loadList(s.systemCode);
        Tg.info('시스템', done);
      } catch (e) {
        msg(out, 'err', e.message);
      }
    }
  }

  // ================================================================== 2 source units

  async function renderSources(body) {
    const code = current.systemCode;
    let list;
    try {
      list = await Api.get('/api/v1/systems/' + enc(code) + '/sources?includeUnused=true');
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    const t = el('table', 'sy-grid');
    t.dataset.testid = 'sy-sources';
    const hr = el('tr');
    ['순서', '이름', '역할', 'VCS', '경로 / 저장소', '추가 제외 폴더', '연결', '최근 RUN', ''].forEach((x) => hr.appendChild(el('th', null, x)));
    t.appendChild(hr);
    for (const s of list) {
      const tr = el('tr', s.useYn === 'N' ? 'off' : null);
      const last = s.lastRun;
      const acts = el('td', 'acts');
      acts.appendChild(button('수정', 'btn-sm btn-sec', () => editSource(s, list), 'sy-src-edit-' + s.sourceId));
      acts.append(document.createTextNode(' '), button('삭제', 'btn-sm btn-link', () => removeSource(s), 'sy-src-del-' + s.sourceId));
      const cells = [String(s.sortNo == null ? '' : s.sortNo), s.sourceName + (s.useYn === 'N' ? ' (사용 안 함)' : ''), s.sourceRole, s.vcsType,
        s.vcsType === 'LOCAL' ? s.localPath : (s.repoUrl || '') + (s.branch ? ' @' + s.branch : ''),
        s.excludeDirs || '—', s.linkSourceName ? '→ ' + s.linkSourceName : '—',
        last ? '#' + last.runId + ' ' + (RUN_STATUS[last.status] || last.status) : '분석 안 함'];
      cells.forEach((v, i) => tr.appendChild(el('td', i === 4 ? 'path' : i === 7 || i === 2 || i === 3 ? 'nw' : null, v)));
      tr.appendChild(acts);
      t.appendChild(tr);
    }
    if (!list.length) {
      const tr = el('tr');
      const td = el('td', 'muted', '소스 단위가 없습니다. [+ 소스 단위 추가]로 백엔드·화면 소스를 등록하세요.');
      td.colSpan = 9;
      tr.appendChild(td);
      t.appendChild(tr);
    }
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    body.appendChild(wrap);
    const acts = el('div', 'wb-actions');
    acts.appendChild(button('+ 소스 단위 추가', 'btn-sec', () => editSource(null, list), 'sy-src-add'));
    const check = el('span', 'sy-msg');
    const roles = new Set(list.filter((s) => s.useYn !== 'N').map((s) => s.sourceRole));
    const type = current.systemType;
    const need = { WEB_SSR: roles.has('FULL') || (roles.has('BACKEND') && roles.has('FRONTEND')), WEB_SPA: roles.has('BACKEND') && roles.has('FRONTEND'),
      API: roles.has('BACKEND') || roles.has('FULL'), BATCH: roles.has('BACKEND') || roles.has('FULL'), MIXED: roles.has('BACKEND') || roles.has('FULL'),
      EAI: roles.has('BACKEND') || roles.has('FULL'), FEP: roles.has('BACKEND') || roles.has('FULL'), INTERFACE: roles.has('BACKEND') || roles.has('FULL') }[type];
    msg(check, need ? 'ok' : 'warn', (need ? '✔ ' : '⚠ ') + '유형 ' + type + ': ' + (current.roleGuide || '') + ' — ' + (need ? '충족' : '부족'));
    acts.appendChild(check);
    body.appendChild(acts);
    body.appendChild(el('p', 'muted', '분석 실행은 작업 지시 화면에서 합니다 (소스 단위를 골라 실행).'));
    const sec = el('div');
    body.appendChild(sec);
    renderSecrets(sec);
  }

  /** Permanent delete of a wrongly registered system: shows what goes, asks for the code again, optionally the RUNs too. */
  async function purgeSystem(s) {
    if (!Tg.needUser()) return;
    let chk;
    try {
      chk = await Api.get('/api/v1/systems/' + enc(s.systemCode) + '/purge-check');
    } catch (e) {
      if (e.status === 404) return forgetSystem(s.systemCode, '이미 삭제된 시스템입니다. 목록을 새로 고칩니다.');
      Tg.showError(e, '삭제 확인 실패');
      return;
    }
    const box = el('div');
    const c = chk.counts || {};
    box.appendChild(el('p', null, s.systemCode + ' 시스템과 그 설정(소스 단위 ' + c.sources + ', 업무 모듈 ' + c.modules + ', 분석 규칙 ' + c.rules
      + ', 문서 ' + c.docs + ', 메뉴 출처·자동 탐지·분석 세트)을 영구 삭제합니다. 되돌릴 수 없습니다.'));
    if (!chk.deletable) {
      box.appendChild(el('p', 'sy-msg err', '삭제할 수 없습니다: ' + chk.blockers.join(', ') + ' — 먼저 정리하거나 [사용 중지]를 쓰세요.'));
      await Tg.dialog('시스템 영구 삭제', box, [['닫기', false]]);
      return;
    }
    const runs = input('checkbox');
    runs.dataset.testid = 'sy-purge-runs';
    if (c.runs) {
      const l = el('label', 'sy-check');
      l.append(runs, document.createTextNode(' 분석 RUN ' + c.runs + '건과 그 분석 결과도 함께 삭제 (선택하지 않으면 RUN은 시스템 없이 남습니다)'));
      box.appendChild(l);
    }
    const confirmCode = input('text', '', { placeholder: s.systemCode, maxLength: 50 });
    confirmCode.dataset.testid = 'sy-purge-code';
    box.appendChild(field('확인을 위해 시스템 코드를 입력하세요', confirmCode));
    const err = el('p', 'sy-msg err');
    box.appendChild(err);
    const ok = await Tg.dialog('시스템 영구 삭제', box, [['영구 삭제', true, 'sy-purge-ok'], ['취소', false]], () => {
      if (confirmCode.value.trim() !== s.systemCode) {
        err.textContent = '시스템 코드가 일치하지 않습니다';
        return false;
      }
      return true;
    });
    if (!ok) return;
    try {
      const r = await Api.post('/api/v1/systems/' + enc(s.systemCode) + '/purge', { confirmCode: confirmCode.value.trim(), deleteRuns: runs.checked });
      await forgetSystem(s.systemCode, r.message);
    } catch (e) {
      if (e.status === 404) return forgetSystem(s.systemCode, '이미 삭제된 시스템입니다. 목록을 새로 고칩니다.');
      Tg.showError(e, '영구 삭제 실패');
    }
  }

  /** Drops a deleted system from the screen state, reloads the list (another system is opened) and tells the person. */
  async function forgetSystem(code, message) {
    if (localStorage.getItem('TM_PROJECT') === code) localStorage.removeItem('TM_PROJECT');
    current = null;
    history.replaceState(null, '', location.pathname + location.search);
    systems = systems.filter((x) => x.systemCode !== code);
    await loadList();
    if (!current) renderEmpty();
    Tg.info('시스템 영구 삭제', message);
  }

  async function editSource(src, all) {
    const s = src || { vcsType: 'LOCAL', sourceRole: 'BACKEND', useYn: 'Y' };
    const code = current.systemCode;
    const box = el('div', 'sy-dlg');
    const name = input('text', s.sourceName || '', { maxLength: 100, placeholder: '예: 백엔드 Java, 화면 WebContent' });
    name.dataset.testid = 'sy-src-name';
    const role = select(options(LABEL.sourceRole, codes && codes.sourceRoles), s.sourceRole);
    role.dataset.testid = 'sy-src-role';
    const vcs = select([['LOCAL', 'LOCAL (로컬 폴더)'], ['GIT', 'Git'], ['SVN', 'SVN']], s.vcsType || 'LOCAL');
    const path = input('text', s.localPath || '', { placeholder: '서버 기준 소스 폴더' });
    path.dataset.testid = 'sy-src-path';
    const browse = button('찾아보기', 'btn-sm btn-sec', async () => {
      const p = await SourceExplorer.open(path.value.trim() || null, { hint: '소스 단위의 루트 폴더를 고르세요 (BACKEND: src 또는 프로젝트 폴더, FRONTEND: WebContent 등)' });
      if (p) path.value = p;
    });
    const pathBox = el('div', 'wb-path');
    pathBox.append(path, browse);
    const repo = input('text', s.repoUrl || '', { placeholder: 'https://… 또는 svn://…' });
    const branch = input('text', s.branch || '', { placeholder: 'main / trunk (실행 때 바꿀 수 있음)' });
    const ex = input('text', s.excludeDirs || '', { placeholder: '예: localenv, DATABASE' });
    ex.dataset.testid = 'sy-src-exclude';
    const others = all.filter((x) => x.sourceId !== s.sourceId && ['BACKEND', 'FULL', 'COMMON'].includes(x.sourceRole));
    const link = select([['', '(연결 없음)']].concat(others.map((x) => [x.sourceId, x.sourceName + ' · ' + x.sourceRole])), s.linkSourceId || '');
    const cs = select([['', '(시스템 값: ' + (current.sourceCharset || '전역 기본값') + ')']].concat(CHARSETS.map((x) => [x, x])), s.charset || '');
    const libs = input('text', s.libDirs || '', { placeholder: '(없음) SymbolSolver용 JAR 폴더, 쉼표 구분' });
    const test = input('checkbox');
    test.checked = s.includeTestYn === 'Y';
    const testL = el('label', 'tg-field inline');
    testL.append(test, el('span', null, '테스트 소스 포함'));
    const sort = input('number', s.sortNo == null ? '' : s.sortNo, { min: 0, max: 9999, placeholder: '자동' });
    const use = input('checkbox');
    use.checked = s.useYn !== 'N';
    const useL = el('label', 'tg-field inline');
    useL.append(use, el('span', null, '사용'));
    const inspect = el('div', 'sy-inspect full');
    const err = el('p', 'tg-err full');

    const fName = field('이름', name);
    const fRole = field('역할', role);
    const fVcs = field('VCS', vcs);
    const fPath = field('경로', pathBox);
    fPath.classList.add('full');
    const fRepo = field('저장소 URL', repo);
    const fBranch = field('기본 브랜치', branch);
    const fEx = field('추가 제외 폴더 (전역 기본 목록 .git, target, build, bin, node_modules … 에 더해짐)', ex);
    fEx.classList.add('full');
    const fLink = field('연결할 백엔드 소스 (FRONTEND)', link);
    const fLib = field('JAR 폴더', libs);
    fLib.classList.add('full');
    box.append(fName, fRole, fVcs, field('표시 순서', sort), fPath, fRepo, fBranch, fEx, fLink, field('문자셋', cs), fLib, testL, useL, inspect, err);
    const check = button('경로 확인', 'btn-sm btn-sec', async () => {
      inspect.textContent = '확인 중…';
      try {
        const r = await Api.get('/api/v1/systems/' + enc(code) + '/sources/inspect?path=' + enc(path.value.trim()) + '&excludeDirs=' + enc(ex.value));
        inspect.textContent = 'Java ' + r.javaFiles + ' · JSP ' + r.jspFiles + ' · JS/TS ' + r.jsFiles + ' · XML ' + r.xmlFiles + ' (전체 ' + r.files
          + (r.truncated ? '+, 일부만 셈' : '') + ')' + (r.webInf.length ? ' · WEB-INF: ' + r.webInf.join(', ') : ' · WEB-INF 없음')
          + (r.excludedFolders.length ? ' · 제외됨: ' + r.excludedFolders.join(', ') : '')
          + (r.suggestedRole ? ' · 추천 역할 ' + r.suggestedRole : '');
      } catch (e) {
        inspect.textContent = '';
        err.textContent = e.message;
      }
    }, 'sy-src-inspect');
    fPath.appendChild(check);
    const sync = () => {
      const local = vcs.value === 'LOCAL';
      fPath.classList.toggle('hidden', !local);
      fRepo.classList.toggle('hidden', local);
      fBranch.classList.toggle('hidden', local);
      fLink.classList.toggle('hidden', role.value !== 'FRONTEND');
    };
    vcs.addEventListener('change', sync);
    role.addEventListener('change', sync);
    sync();

    const value = () => ({
      sourceName: name.value.trim(), sourceRole: role.value, vcsType: vcs.value, localPath: path.value.trim() || null,
      repoUrl: repo.value.trim() || null, branch: branch.value.trim() || null, excludeDirs: ex.value.trim() || null,
      linkSourceId: role.value === 'FRONTEND' && link.value ? Number(link.value) : null, charset: cs.value || null,
      libDirs: libs.value.trim() || null, includeTestYn: test.checked ? 'Y' : 'N', sortNo: sort.value === '' ? null : Number(sort.value),
      useYn: use.checked ? 'Y' : 'N',
    });
    const ok = await Tg.dialog(src ? '소스 단위 수정' : '소스 단위 추가', box, [['저장', true, 'sy-src-save'], ['취소', false]], async () => {
      err.textContent = '';
      if (!Tg.needUser()) return false;
      try {
        if (src) await Api.put('/api/v1/systems/' + enc(code) + '/sources/' + src.sourceId, value());
        else await Api.post('/api/v1/systems/' + enc(code) + '/sources', value());
        return true;
      } catch (e) {
        err.textContent = e.message;
        return false;
      }
    }, true);
    if (ok) refresh();
  }

  async function removeSource(s) {
    if (!Tg.needUser()) return;
    const ok = await Tg.dialog('소스 단위 삭제', el('p', null, s.sourceName + ' 소스 단위를 삭제합니다. 이 소스 단위로 실행한 RUN이 있으면 삭제하지 않고 사용 중지로 바꿉니다.'),
      [['삭제', true, 'sy-src-del-ok'], ['취소', false]]);
    if (!ok) return;
    try {
      const r = await Api.del('/api/v1/systems/' + enc(current.systemCode) + '/sources/' + s.sourceId);
      if (r.message) Tg.info('소스 단위', r.message);
      refresh();
    } catch (e) {
      Tg.showError(e, '삭제 실패');
    }
  }

  async function refresh() {
    await open(current.systemCode, true);
    loadList(current.systemCode);
  }

  // ================================================================== 3 business modules

  async function renderModules(body) {
    const code = current.systemCode;
    let rows;
    try {
      rows = await Api.get('/api/v1/systems/' + enc(code) + '/modules');
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    body.appendChild(el('p', 'wb-desc', '업무 모듈은 URL 접두어·Java 패키지·화면 폴더로 묶은 업무 단위입니다. 범위에 체크한 모듈이 결과 조회·시나리오 생성의 기본 범위가 되고, '
      + '모두 체크하면(또는 모듈이 없으면) 시스템 전체가 범위입니다. 모듈은 필수가 아니며, 등록하면 AI를 쓰는 단계(AI 재해석·시나리오 생성)를 모듈 단위로 나눠 실행하고 흐름·시나리오 목록을 모듈로 거를 수 있습니다. 정적 분석은 항상 시스템 전체입니다. '
      + '[폴더에서 가져오기]로 상위 패키지 폴더를 고르면 하위 폴더를 모듈로 한 번에 채울 수 있습니다.'));
    const t = el('table', 'sy-grid');
    t.dataset.testid = 'sy-modules';
    const head = el('tr');
    ['코드', '모듈명', 'URL 접두어', '패키지', '화면 폴더', '업무코드', '범위', ''].forEach((x) => head.appendChild(el('th', null, x)));
    t.appendChild(head);
    const draw = () => {
      while (t.rows.length > 1) t.deleteRow(1);
      rows.forEach((m, i) => {
        const tr = el('tr');
        const cell = (key, ph, size) => {
          const td = el('td');
          const inp = input('text', m[key] || '', { placeholder: ph || '', maxLength: size || 300 });
          inp.addEventListener('input', () => { m[key] = inp.value; });
          inp.dataset.testid = 'sy-mod-' + key + '-' + i;
          td.appendChild(inp);
          tr.appendChild(td);
        };
        cell('moduleCode', 'cobz', 30);
        cell('moduleName', '공통업무', 200);
        cell('urlPrefix', '/cobz/', 200);
        cell('packagePrefix', 'com.x.cobz', 300);
        cell('viewFolder', 'cobz/', 300);
        cell('bizCode', 'CB', 10);
        const sc = input('checkbox');
        sc.checked = m.inScopeYn !== 'N';
        sc.addEventListener('change', () => { m.inScopeYn = sc.checked ? 'Y' : 'N'; });
        const td = el('td');
        td.appendChild(sc);
        tr.appendChild(td);
        const del = el('td');
        del.appendChild(button('×', 'btn-sm btn-link', () => {
          rows.splice(i, 1);
          draw();
        }));
        tr.appendChild(del);
        t.appendChild(tr);
      });
    };
    draw();
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    body.appendChild(wrap);
    const out = el('p', 'sy-msg');
    const acts = el('div', 'wb-actions');
    acts.appendChild(button('폴더에서 가져오기', 'btn-sec', () => scanFolder(rows, draw, out), 'sy-mod-scan'));
    acts.appendChild(button('기준 RUN에서 제안 받기', 'btn-sec', () => suggest(rows, draw, out), 'sy-mod-suggest'));
    acts.appendChild(button('+ 추가', 'btn-sec', () => {
      rows.push({ inScopeYn: 'Y' });
      draw();
    }, 'sy-mod-add'));
    acts.appendChild(button('저장', null, async () => {
      if (!Tg.needUser()) return;
      try {
        const r = await Api.put('/api/v1/systems/' + enc(code) + '/modules', { modules: rows.map((m, i) => ({ ...m, sortNo: i + 1 })) });
        rows.length = 0;
        r.modules.forEach((m) => rows.push(m));
        draw();
        msg(out, 'ok', '저장했습니다. 범위: ' + (r.scope ? r.scope.modules.join(', ') : '전체'));
        current = await Api.get('/api/v1/systems/' + enc(code));
        loadList(code);
      } catch (e) {
        msg(out, 'err', e.message);
      }
    }, 'sy-mod-save'));
    body.append(acts, out);
  }

  // module candidates from the sub folders of a chosen package folder (e.g. …/src/main/java/com/x/cpms)
  async function scanFolder(rows, draw, out) {
    let start = null;
    try {
      const srcs = (await Api.get('/api/v1/systems/' + enc(current.systemCode) + '/sources')) || [];
      const be = srcs.find((s) => s.sourceRole === 'BACKEND' && s.localPath) || srcs.find((s) => s.sourceRole === 'FULL' && s.localPath);
      if (be) start = be.localPath;
    } catch (e) { /* start without a default */ }
    const path = await SourceExplorer.open(start, { hint: '업무 폴더들을 담고 있는 상위 패키지 폴더를 고르세요 (예: src/main/java/com/tyli/cpms). 그 아래 폴더 하나가 모듈 하나가 됩니다.' });
    if (!path) return;
    let r;
    msg(out, 'warn', '폴더를 분석하는 중입니다…');
    try {
      r = await Api.get('/api/v1/systems/' + enc(current.systemCode) + '/modules/scan?path=' + enc(path));
    } catch (e) {
      return msg(out, 'err', e.message);
    }
    msg(out, null, '');
    if (!r.modules.length) return msg(out, 'warn', r.path + ' 아래에 하위 폴더가 없습니다.');
    const box = el('div');
    box.appendChild(el('p', 'muted', r.path + ' 아래 폴더 ' + r.modules.length + '개를 찾았습니다 (패키지 ' + (r.packageRoot || '(알 수 없음)') + '). '
      + '추가할 모듈을 고르세요. URL 접두어는 각 폴더 Controller의 매핑에서 다른 모듈과 구분될 때만 채우고(/api/처럼 공통이면 비움), 화면 폴더는 FRONTEND 소스 단위에서 같은 이름의 폴더를 찾아 채웠습니다.'));
    const t = el('table', 'sy-grid');
    const h = el('tr');
    const all = input('checkbox');
    const th = el('th');
    th.appendChild(all);
    h.appendChild(th);
    ['코드', 'URL 접두어', '패키지', '화면 폴더', '업무코드', 'Java 파일', '매핑', '시작점 파일'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    const have = new Set(rows.map((m) => (m.moduleCode || '').toLowerCase()));
    const checks = [];
    const outside = r.outside || [];
    for (const m of r.modules.concat(outside)) {
      if (m === outside[0]) {
        const note = el('td', null, '추천 공통 모듈 ' + outside.length + '개 — 고른 폴더 밖에 있지만 Controller·배치·리스너가 있어 흐름이 시작되는 폴더입니다. '
          + '등록하지 않으면 그 흐름은 "어느 모듈에도 속하지 않음"이 됩니다.');
        note.colSpan = 9;
        note.dataset.testid = 'sy-mod-scan-outside';
        const nr = el('tr');
        nr.appendChild(note);
        t.appendChild(nr);
      }
      const tr = el('tr');
      const c = input('checkbox');
      const exists = m.exists || have.has(m.moduleCode.toLowerCase());
      c.disabled = exists || !m.validCode;
      c.checked = !c.disabled && m.javaFiles > 0;
      checks.push([c, m]);
      const td = el('td');
      td.appendChild(c);
      tr.appendChild(td);
      [m.moduleCode + (exists ? ' (등록됨)' : !m.validCode ? ' (코드 불가)' : ''), m.urlPrefix || '', m.packagePrefix || '', m.viewFolder || '',
        m.bizCode || '', String(m.javaFiles), String(m.mappings), String(m.entryFiles)].forEach((v) => tr.appendChild(el('td', null, v)));
      t.appendChild(tr);
    }
    all.checked = checks.every(([c]) => c.disabled || c.checked);
    all.addEventListener('change', () => checks.forEach(([c]) => { if (!c.disabled) c.checked = all.checked; }));
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    box.appendChild(wrap);
    const ok = await Tg.dialog('폴더에서 업무 모듈 가져오기', box, [['추가', true, 'sy-mod-scan-ok'], ['취소', false]], null, true);
    if (!ok) return;
    let n = 0;
    for (const [c, m] of checks) {
      if (!c.checked || c.disabled) continue;
      rows.push({ moduleCode: m.moduleCode, moduleName: m.moduleName, urlPrefix: m.urlPrefix, packagePrefix: m.packagePrefix,
        viewFolder: m.viewFolder, bizCode: m.bizCode, inScopeYn: 'Y' });
      n++;
    }
    draw();
    msg(out, 'warn', n + '개 모듈을 추가했습니다. 모듈명(지금은 폴더 이름)을 업무 이름으로 고친 뒤 [저장]하세요.');
  }

  async function suggest(rows, draw, out) {
    const runId = current.baseBeRunId;
    if (!runId) return msg(out, 'warn', '기준 백엔드 RUN이 없습니다. [기준 RUN] 탭에서 먼저 지정하세요.');
    let r;
    try {
      r = await Api.get('/api/v1/systems/' + enc(current.systemCode) + '/modules/suggest?runId=' + runId);
    } catch (e) {
      return msg(out, 'err', e.message);
    }
    const box = el('div');
    box.appendChild(el('p', 'muted', 'RUN #' + r.runId + ' 진입점 ' + r.entryPoints + '개에서 패키지 ' + (r.packageRoot || '(없음)') + ' 아래 단계를 모듈로 제안합니다. '
      + '추가할 모듈을 고르세요 (모듈명은 추가 후 업무 이름으로 고치세요).'));
    const t = el('table', 'sy-grid');
    const h = el('tr');
    ['', '코드', 'URL 접두어', '패키지', '화면 폴더', '업무코드', '진입점'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    const have = new Set(rows.map((m) => (m.moduleCode || '').toLowerCase()));
    const checks = [];
    for (const m of r.modules) {
      const tr = el('tr');
      const c = input('checkbox');
      const exists = m.exists || have.has(m.moduleCode.toLowerCase());
      c.checked = !exists;
      c.disabled = exists;
      checks.push([c, m]);
      const td = el('td');
      td.appendChild(c);
      tr.appendChild(td);
      [m.moduleCode + (exists ? ' (등록됨)' : ''), m.urlPrefix || '', m.packagePrefix || '', m.viewFolder || '', m.bizCode || '', String(m.entryPoints)]
        .forEach((v) => tr.appendChild(el('td', null, v)));
      t.appendChild(tr);
    }
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    box.appendChild(wrap);
    const ok = await Tg.dialog('업무 모듈 제안', box, [['추가', true, 'sy-mod-suggest-ok'], ['취소', false]], null, true);
    if (!ok) return;
    let n = 0;
    for (const [c, m] of checks) {
      if (!c.checked || c.disabled) continue;
      rows.push({ moduleCode: m.moduleCode, moduleName: m.moduleName, urlPrefix: m.urlPrefix, packagePrefix: m.packagePrefix,
        viewFolder: m.viewFolder, bizCode: m.bizCode, inScopeYn: 'Y' });
      n++;
    }
    draw();
    msg(out, 'warn', n + '개 모듈을 추가했습니다. 모듈명을 고친 뒤 [저장]하세요.');
  }

  // ================================================================== 4 test environments

  function renderEnvs(body) {
    const envs = current.envs || [];
    body.appendChild(el('p', 'wb-desc', '실행 환경(테스트 대상 서버)은 홈의 테스트 환경 관리에서 등록·수정합니다. 여기서는 기본 환경을 지정하고 연결을 확인합니다. '
      + '기본 환경은 화면 열기 주소와 테스트 실행의 기본값이 됩니다.'));
    const t = el('table', 'sy-grid');
    t.dataset.testid = 'sy-envs';
    const h = el('tr');
    ['기본', '환경', '구분', 'Base URL', '인증', '연결', ''].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    let chosen = current.defaultEnvId || '';
    for (const e of envs) {
      const tr = el('tr');
      const r = input('radio');
      r.name = 'sy-env-default';
      r.checked = e.envId === current.defaultEnvId;
      r.dataset.testid = 'sy-env-default-' + e.envId;
      r.addEventListener('change', () => { chosen = e.envId; });
      const td = el('td');
      td.appendChild(r);
      tr.appendChild(td);
      const st = el('td', e.lastCheckOk === 'Y' ? 'sy-msg ok' : e.lastCheckOk === 'N' ? 'sy-msg err' : 'muted',
        e.lastCheckOk === 'Y' ? '정상' : e.lastCheckOk === 'N' ? '실패' : '미확인');
      if (e.lastCheckAt) st.title = '마지막 확인 ' + dt(e.lastCheckAt);
      [e.envName, e.envKind, e.baseUrl, e.authKind].forEach((v) => tr.appendChild(el('td', null, v || '')));
      tr.appendChild(st);
      const acts = el('td', 'acts');
      acts.appendChild(button('연결 확인', 'btn-sm btn-sec', async () => {
        st.textContent = '확인 중…';
        try {
          const res = await Api.post('/api/v1/test-envs/' + e.envId + '/check');
          st.className = res.ok ? 'sy-msg ok' : 'sy-msg err';
          st.textContent = res.ok ? '정상' : '실패';
          st.title = res.message || '';
        } catch (err) {
          st.className = 'sy-msg err';
          st.textContent = '실패';
          st.title = err.message;
        }
      }, 'sy-env-check-' + e.envId));
      tr.appendChild(acts);
      t.appendChild(tr);
    }
    if (!envs.length) {
      const tr = el('tr');
      const td = el('td', 'muted', '이 시스템(' + current.systemCode + ')에 등록된 실행 환경이 없습니다.');
      td.colSpan = 7;
      tr.appendChild(td);
      t.appendChild(tr);
    }
    body.appendChild(t);
    const out = el('p', 'sy-msg');
    const acts = el('div', 'wb-actions');
    const openEnv = el('a', 'btn btn-sec', '테스트 환경 관리 열기');
    openEnv.href = '../index.html#settings-test-env';
    openEnv.addEventListener('click', () => localStorage.setItem('TM_PROJECT', current.systemCode));
    acts.appendChild(openEnv);
    if (envs.length) {
      acts.appendChild(button('기본 환경 해제', 'btn-sec', () => saveDefault(null), 'sy-env-clear'));
      acts.appendChild(button('기본 환경 저장', null, () => saveDefault(chosen || null), 'sy-env-save'));
    }
    body.append(acts, out);

    async function saveDefault(envId) {
      if (!Tg.needUser()) return;
      try {
        current = await Api.put('/api/v1/systems/' + enc(current.systemCode), { defaultEnvId: envId });
        render();
      } catch (e) {
        msg(out, 'err', e.message);
      }
    }
  }

  // ================================================================== 5 baseline RUNs

  async function renderBaseline(body) {
    const code = current.systemCode;
    let runs;
    try {
      runs = await Api.get('/api/v1/systems/' + enc(code) + '/runs?size=200');
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    body.appendChild(el('p', 'wb-desc', '기준 RUN은 이 시스템의 "현재 분석 결과"입니다. 결과 조회·화면 열기는 기준 화면 RUN을, 프로세스 흐름·시나리오 생성은 '
      + '기준 백엔드 RUN을 기본으로 씁니다. 완료된 RUN만 지정할 수 있습니다.'));
    const done = runs.filter((r) => r.status === 'COMPLETED');
    const label = (r) => '#' + r.runId + ' · ' + r.sourceKind + (r.linkedRunId ? '(→#' + r.linkedRunId + ')' : '') + ' · '
      + (r.sourceName || r.sourcePath || r.repoUrl || '') + ' · 완료 ' + dt(r.finishedAt).slice(5);
    const be = select([['', '(지정 안 함)']].concat(done.filter((r) => r.sourceKind !== 'FRONTEND').map((r) => [r.runId, label(r)])), current.baseBeRunId || '');
    be.dataset.testid = 'sy-base-be';
    const fe = select([['', '(지정 안 함)']].concat(done.filter((r) => r.sourceKind !== 'BACKEND').map((r) => [r.runId, label(r)])), current.baseFeRunId || '');
    fe.dataset.testid = 'sy-base-fe';
    const f = el('div', 'sy-form');
    f.append(field('백엔드 기준 RUN', be), field('화면 기준 RUN', fe));
    body.appendChild(f);
    const state = el('p', 'sy-msg');
    state.dataset.testid = 'sy-base-state';
    const check = () => {
      const b = done.find((r) => String(r.runId) === be.value);
      const x = done.find((r) => String(r.runId) === fe.value);
      if (!x) return msg(state, b ? 'muted' : 'warn', b ? '화면 기준 RUN이 없습니다' : '기준 RUN이 지정되지 않았습니다');
      if (x.sourceKind === 'FULL') {
        return msg(state, !b || b.runId === x.runId ? 'ok' : 'warn', !b || b.runId === x.runId ? '✔ FULL RUN 하나가 백엔드·화면을 함께 가집니다'
          : '⚠ 화면 기준(FULL #' + x.runId + ')이 백엔드 기준 #' + b.runId + '과 다릅니다');
      }
      if (!x.linkedRunId) return msg(state, 'warn', '⚠ 화면 RUN #' + x.runId + '은 백엔드 RUN과 연결되지 않아 메뉴-화면 매핑이 없습니다');
      if (b && x.linkedRunId !== b.runId) return msg(state, 'warn', '⚠ 화면 RUN #' + x.runId + '은 백엔드 RUN #' + x.linkedRunId + '과 연결되어 있습니다 (기준 #' + b.runId + '과 다름)');
      return msg(state, 'ok', '✔ 화면 RUN이 기준 백엔드 RUN과 연결됨');
    };
    be.addEventListener('change', check);
    fe.addEventListener('change', check);
    check();
    const acts = el('div', 'wb-actions');
    const out = el('p', 'sy-msg');
    acts.append(state, button('저장', null, async () => {
      if (!Tg.needUser()) return;
      try {
        current = await Api.put('/api/v1/systems/' + enc(code) + '/baseline', { beRunId: be.value ? Number(be.value) : null, feRunId: fe.value ? Number(fe.value) : null });
        render();
        loadList(code);
      } catch (e) {
        msg(out, 'err', e.message);
      }
    }, 'sy-base-save'));
    body.append(acts, out);

    body.appendChild(el('h3', null, 'RUN 목록'));
    const t = el('table', 'sy-grid');
    const h = el('tr');
    ['RUN', '종류', '소스 단위', '경로 / 저장소', '상태', '연결', '종료', '분석 설정'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const r of runs) {
      const tr = el('tr');
      const id = el('td');
      id.appendChild(document.createTextNode('#' + r.runId));
      if (r.runId === current.baseBeRunId || r.runId === current.baseFeRunId) id.appendChild(el('span', 'sy-star', ' ★기준'));
      tr.appendChild(id);
      [r.sourceKind, r.sourceName || '(직접 입력)', r.sourcePath || r.repoUrl || '', RUN_STATUS[r.status] || r.status,
        r.linkedRunId ? '→ #' + r.linkedRunId : '', dt(r.finishedAt)].forEach((v, i) => tr.appendChild(el('td', i === 2 ? 'path' : null, v)));
      const st = el('td', 'acts');
      st.appendChild(button('보기', 'btn-sm btn-sec', () => showRunSettings(r.runId), 'sy-run-settings-' + r.runId));
      if (r.settingsHash) st.appendChild(el('span', 'muted', ' ' + r.settingsHash.slice(0, 8)));
      tr.appendChild(st);
      t.appendChild(tr);
    }
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    body.appendChild(wrap);
    if (runs.length > 1) {
      body.appendChild(el('h3', null, 'RUN 분석 설정 비교'));
      body.appendChild(el('p', 'muted', '두 RUN이 어떤 설정(규칙·메뉴 출처·소스 단위·RUN 지정)으로 분석됐는지 항목별로 비교합니다. 2차 이전 RUN은 현재 전역값으로 추정한 값입니다.'));
      body.appendChild(runCompare(runs));
    }
  }

  // ================================================================== 0 dashboard (system_info_manager 6.11.1)

  const LEVEL = { ERROR: ['sy-msg err', '오류'], WARN: ['sy-msg warn', '경고'], INFO: ['muted', '정보'], OK: ['sy-msg ok', '정상'] };
  const SET_STATUS = { QUEUED: '대기', RUNNING: '실행 중', COMPLETED: '완료', FAILED: '실패', CANCELLED: '취소', HELD: '보류 (기준 지정 대기)' };
  const UNIT_KIND = { MENU: '메뉴 화면', COMMON: '공통 화면', API: 'API', JOB: '배치 작업' };

  async function renderDashboard(body) {
    const code = current.systemCode;
    let d;
    try {
      d = await Api.get('/api/v1/systems/' + enc(code) + '/dashboard');
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    const p = d.profile || {};
    body.appendChild(el('p', 'wb-desc', (LABEL.systemType[p.systemType] || p.systemType || '유형 미지정') + ' · 필요한 소스: ' + (p.needs || '-')
      + ' · 기능 단위: ' + (p.unitKinds || []).map((k) => UNIT_KIND[k] || k).join(', ') + ' · 테스트 기본: ' + (p.testDefault || '-')));
    const c = d.counts || {};
    const chips = el('div');
    [['소스 단위', c.sources], ['업무 모듈', c.modules], ['RUN', c.runs], ['문서', c.docs], ['확정 흐름', c.confirmedFlows]]
      .forEach(([k, v]) => chips.appendChild(el('span', 'sy-chip', k + ' ' + (v == null ? 0 : v))));
    body.appendChild(chips);

    // readiness
    const r = d.readiness || { items: [] };
    body.appendChild(el('h3', null, '준비 상태 점검'));
    const head = el('p', LEVEL[r.level] ? LEVEL[r.level][0] : 'muted', r.level === 'OK' ? '✔ 분석·테스트 준비가 되어 있습니다'
      : '오류 ' + (r.counts.ERROR || 0) + ' · 경고 ' + (r.counts.WARN || 0) + ' · 정보 ' + (r.counts.INFO || 0));
    head.dataset.testid = 'sy-ready-level';
    body.appendChild(head);
    if (r.items.length) {
      const t = el('table', 'sy-grid');
      t.dataset.testid = 'sy-ready-items';
      const h = el('tr');
      ['수준', '항목', '내용', ''].forEach((x) => h.appendChild(el('th', null, x)));
      t.appendChild(h);
      for (const it of r.items) {
        const tr = el('tr');
        tr.dataset.code = it.code;
        tr.appendChild(el('td', (LEVEL[it.level] || ['muted'])[0] + ' nw', (LEVEL[it.level] || [0, it.level])[1]));
        tr.appendChild(el('td', 'nw', it.title));
        tr.appendChild(el('td', null, it.message || ''));
        const a = el('td', 'acts');
        const target = TABS.find((x) => x.id === it.tab);
        if (target && target.id !== 'dashboard') {
          a.appendChild(button(target.title, 'btn-sm btn-sec', () => {
            tab = target.id;
            setHash();
            render();
          }));
        }
        tr.appendChild(a);
        t.appendChild(tr);
      }
      body.appendChild(t);
    }

    // analysis sets
    body.appendChild(el('h3', null, '분석 세트'));
    const acts = el('div', 'wb-actions');
    acts.append(button('분석 실행…', null, () => runSetWizard(code), 'sy-runset-open'));
    body.appendChild(acts);
    body.appendChild(runSetTable(d.runSets || []));

    // function units of the baseline RUNs
    body.appendChild(el('h3', null, '기능 단위 (기준 RUN)'));
    const fu = d.functionUnits || {};
    if (!Object.keys(fu).length) body.appendChild(el('p', 'muted', '기준 RUN이 없거나 기능 단위가 아직 만들어지지 않았습니다.'));
    for (const [run, kinds] of Object.entries(fu)) {
      const line = el('div');
      line.appendChild(el('b', null, 'RUN ' + run + ' '));
      const entries = Object.entries(kinds || {});
      if (!entries.length) line.appendChild(el('span', 'muted', '(없음 - 결과 조회의 [기능 단위 다시 만들기])'));
      entries.forEach(([k, n]) => line.appendChild(el('span', 'sy-chip', (UNIT_KIND[k] || k) + ' ' + n)));
      body.appendChild(line);
    }

    // latest probe, recent runs
    body.appendChild(el('h3', null, '최근 자동 탐지'));
    const lp = d.latestProbe;
    body.appendChild(el('p', 'muted', lp ? '#' + lp.probeId + ' · ' + dt(lp.probedAt) + ' · ' + Object.entries(lp.counts || {}).map(([k, v]) => k + ' ' + v).join(' · ')
      : '아직 실행하지 않았습니다 (자동 탐지 탭).'));
    body.appendChild(el('h3', null, '최근 RUN'));
    const rt = el('table', 'sy-grid');
    const rh = el('tr');
    ['RUN', '종류', '소스 단위', '상태', '연결', '종료'].forEach((x) => rh.appendChild(el('th', null, x)));
    rt.appendChild(rh);
    for (const x of d.recentRuns || []) {
      const tr = el('tr');
      ['#' + x.runId + (x.runId === current.baseBeRunId || x.runId === current.baseFeRunId ? ' ★' : ''), x.sourceKind, x.sourceName || '',
        RUN_STATUS[x.status] || x.status, x.linkedRunId ? '→ #' + x.linkedRunId : '', dt(x.finishedAt)].forEach((v) => tr.appendChild(el('td', null, v)));
      rt.appendChild(tr);
    }
    body.appendChild(rt);
  }

  function runSetTable(sets) {
    const box = el('div');
    if (!sets.length) {
      box.appendChild(el('p', 'muted', '실행한 분석 세트가 없습니다. [분석 실행…]으로 소스 단위들을 순서대로(백엔드 → 화면 연결) 분석하고 기준 RUN을 지정합니다.'));
      return box;
    }
    const t = el('table', 'sy-grid');
    t.dataset.testid = 'sy-runsets';
    const h = el('tr');
    ['세트', '상태', '단계', '기준 지정', '요청', '메시지', ''].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const s of sets) {
      const tr = el('tr');
      tr.appendChild(el('td', 'nw', '#' + s.setId));
      tr.appendChild(el('td', 'nw', SET_STATUS[s.status] || s.status));
      tr.appendChild(el('td', null, (s.steps || []).map((x) => (x.index + 1) + '.' + x.kind + ' ' + x.sourceName + (x.runId ? ' #' + x.runId : '')
        + (x.runStatus ? ' (' + (RUN_STATUS[x.runStatus] || x.runStatus) + (x.runStatus === 'RUNNING' && x.runStage ? ' ' + x.runStage : '') + ')' : '')).join(' → ')));
      tr.appendChild(el('td', null, s.promote ? '예' : '아니오'));
      tr.appendChild(el('td', 'nw', (s.requestedBy || '') + ' ' + dt(s.createdAt)));
      tr.appendChild(el('td', null, s.message || ''));
      const a = el('td', 'acts');
      if (s.status === 'RUNNING' || s.status === 'QUEUED') {
        a.appendChild(button('취소', 'btn-sm btn-sec', async () => {
          if (!Tg.needUser() || !confirm('분석 세트 #' + s.setId + '을(를) 취소할까요? (실행 중인 RUN은 끝까지 돕니다)')) return;
          try {
            await Api.post('/api/v1/run-sets/' + s.setId + '/cancel');
            render();
          } catch (e) {
            Tg.showError(e, '취소 실패');
          }
        }));
      }
      if (s.status === 'HELD') {
        a.appendChild(button('기준 지정', 'btn-sm', async () => {
          if (!Tg.needUser() || !confirm('보류 사유를 확인했습니까? 세트 #' + s.setId + '의 RUN을 기준 RUN으로 지정합니다.')) return;
          try {
            await Api.post('/api/v1/run-sets/' + s.setId + '/promote');
            await open(current.systemCode, true);
          } catch (e) {
            Tg.showError(e, '기준 지정 실패');
          }
        }, 'sy-runset-promote-' + s.setId));
      }
      tr.appendChild(a);
      t.appendChild(tr);
    }
    box.appendChild(t);
    return box;
  }

  /** Analysis wizard (screen 6-2): source units → plan preview → options → start, then progress until the set ends. */
  async function runSetWizard(code) {
    if (!Tg.needUser()) return;
    let units;
    try {
      units = (await Api.get('/api/v1/systems/' + enc(code) + '/sources')) || [];
    } catch (e) {
      Tg.showError(e, '소스 단위 조회 실패');
      return;
    }
    const runnable = units.filter((u) => ['BACKEND', 'COMMON', 'FRONTEND', 'FULL'].includes(u.sourceRole) && u.useYn !== 'N');
    const box = el('div');
    box.appendChild(el('p', 'muted', '고른 소스 단위를 시스템 유형에 맞는 순서로 분석합니다. 화면 RUN은 앞 단계의 백엔드 RUN에 자동으로 연결됩니다.'));
    const checks = [];
    for (const u of runnable) {
      const l = el('label', 'sy-check');
      const cb = input('checkbox', null, { checked: true });
      cb.value = u.sourceId;
      checks.push(cb);
      l.append(cb, document.createTextNode(' ' + u.sourceName + ' · ' + u.sourceRole + (u.linkSourceName ? ' (→ ' + u.linkSourceName + ')' : '')));
      box.appendChild(l);
    }
    const planBox = el('div');
    planBox.dataset.testid = 'sy-runset-plan';
    const promote = input('checkbox', null, { checked: true });
    promote.dataset.testid = 'sy-runset-promote';
    const ai = select([['', 'AI 주석: 설정 따름'], ['OFF', 'AI 주석 끄기 (빠름)'], ['ON', 'AI 주석 켜기']], 'OFF');
    const opt = el('div');
    const pl = el('label', 'sy-check');
    pl.append(promote, document.createTextNode(' 완료되면 기준 RUN으로 지정 (흐름·화면 수가 10% 넘게 줄면 보류)'));
    opt.append(pl, field('AI', ai));
    box.append(el('h4', null, '실행 순서'), planBox, opt);
    let plan = null;
    const refresh = async () => {
      const ids = checks.filter((c) => c.checked).map((c) => c.value);
      planBox.textContent = '';
      try {
        plan = await Api.get('/api/v1/systems/' + enc(code) + '/run-sets/plan' + (ids.length ? '?sourceIds=' + ids.join(',') : '?sourceIds=0'));
      } catch (e) {
        planBox.appendChild(el('p', 'tg-err', e.message));
        return;
      }
      if (!plan.steps.length) {
        planBox.appendChild(el('p', 'sy-msg warn', plan.message || '실행할 단계가 없습니다'));
        return;
      }
      const ol = el('ol');
      plan.steps.forEach((s) => ol.appendChild(el('li', null, s.kind + ' · ' + s.sourceName + (s.linkTo != null ? ' (단계 ' + (s.linkTo + 1) + ' RUN에 연결)' : '')
        + (s.baseBe ? ' ★백엔드 기준' : '') + (s.baseFe ? ' ★화면 기준' : ''))));
      planBox.appendChild(ol);
    };
    checks.forEach((c) => c.addEventListener('change', refresh));
    await refresh();
    const ok = await Tg.dialog('분석 실행 (분석 세트)', box, [['실행', true, 'sy-runset-start'], ['닫기', false]],
      () => !!(plan && plan.steps.length), true);
    if (!ok) return;
    try {
      const s = await Api.post('/api/v1/systems/' + enc(code) + '/run-sets', {
        sourceIds: checks.filter((c) => c.checked).map((c) => Number(c.value)), promote: promote.checked, ai: ai.value || null,
      });
      Tg.info('분석 세트', '세트 #' + s.setId + '을(를) 시작했습니다. 대시보드에서 진행 상황을 확인하세요.');
      if (tab === 'dashboard') render();
      watchSet(s.setId);
    } catch (e) {
      Tg.showError(e, '분석 세트 시작 실패');
    }
  }

  let watching = null;

  function watchSet(setId) {
    clearInterval(watching);
    watching = setInterval(async () => {
      try {
        const s = await Api.get('/api/v1/run-sets/' + setId);
        if (tab === 'dashboard' && $('sy-main').querySelector('[data-testid=sy-runsets]')) render();
        if (!['QUEUED', 'RUNNING'].includes(s.status)) {
          clearInterval(watching);
          await open(current.systemCode, true);
        }
      } catch (e) {
        clearInterval(watching);
      }
    }, 10000);
  }

  // ================================================================== probe (system_info_manager 6.6, screen 6-3)

  const PROBE_STATUS = { NEW: '제안', APPLIED: '적용됨', DISMISSED: '무시', COVERED: '이미 설정됨', INFO: '참고' };
  const PROBE_TARGET = { EXCLUDE_DIRS: '제외 폴더', RULE: '분석 규칙', SYSTEM: '기본 정보', MODULES: '업무 모듈', INFO: '참고' };

  async function renderProbe(body) {
    const code = current.systemCode;
    body.appendChild(el('p', 'wb-desc', '소스를 읽어 제외할 폴더(복사본·빌드 산출물), 웹 루트·뷰 규칙·URL 확장자, 문자셋·Java 버전·프레임워크, 공통 컨트롤러, '
      + '업무 모듈, 메뉴 출처 후보를 찾아 제안합니다. 승인한 항목만 해당 탭 설정에 반영됩니다.'));
    const path = input('text', '', { maxLength: 1000, placeholder: '비우면 LOCAL 소스 단위 전체 · 예: F:/src/cpms (저장소 루트)' });
    path.dataset.testid = 'sy-probe-path';
    const f = el('div', 'sy-form');
    const pf = field('점검 경로', path);
    pf.classList.add('full');
    f.appendChild(pf);
    body.appendChild(f);
    const out = el('p', 'sy-msg');
    const result = el('div');
    const acts = el('div', 'wb-actions');
    acts.appendChild(button('자동 탐지 실행', null, async () => {
      if (!Tg.needUser()) return;
      msg(out, 'muted', '소스를 읽는 중… (큰 저장소는 1분 이상 걸릴 수 있습니다)');
      try {
        const p = await Api.post('/api/v1/systems/' + enc(code) + '/probe', path.value.trim() ? { path: path.value.trim() } : {});
        msg(out, 'ok', '탐지 #' + p.probeId + ' 완료');
        drawProbe(result, code, p);
      } catch (e) {
        msg(out, 'err', e.message);
      }
    }, 'sy-probe-run'));
    body.append(acts, out, result);
    try {
      const list = await Api.get('/api/v1/systems/' + enc(code) + '/probe?size=1');
      if (list.length) drawProbe(result, code, await Api.get('/api/v1/systems/' + enc(code) + '/probe/' + list[0].probeId));
    } catch (e) {
      msg(out, 'err', e.message);
    }
  }

  function drawProbe(box, code, p) {
    box.textContent = '';
    box.appendChild(el('p', 'muted', '탐지 #' + p.probeId + ' · ' + dt(p.probedAt) + ' · ' + (p.probedBy || '')
      + (p.appliedAt ? ' · 마지막 처리 ' + dt(p.appliedAt) + ' ' + (p.appliedBy || '') : '')));
    for (const s of p.scans || []) {
      const ext = Object.entries(s.byExt || {}).slice(0, 8).map(([k, v]) => k + ' ' + v).join(', ');
      box.appendChild(el('p', 'muted', (s.name || '') + ' · ' + s.root + ' · 파일 ' + s.files + (s.truncated ? ' (상한 도달)' : '') + ' · ' + ext));
    }
    const t = el('table', 'sy-grid');
    t.dataset.testid = 'sy-probe-items';
    const h = el('tr');
    const all = input('checkbox');
    const th = el('th');
    th.appendChild(all);
    h.appendChild(th);
    ['대상', '제안', '근거', '상태'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    const checks = [];
    for (const s of p.suggestions || []) {
      const tr = el('tr', s.status === 'NEW' ? null : 'off');
      tr.dataset.testid = 'sy-probe-' + s.id;
      const c = el('td');
      if (s.status === 'NEW' || s.status === 'INFO') {
        const cb = input('checkbox');
        cb.value = s.id;
        cb.dataset.status = s.status;
        checks.push(cb);
        c.appendChild(cb);
      }
      tr.appendChild(c);
      tr.appendChild(el('td', 'nw', (PROBE_TARGET[s.target] || s.target) + (s.scope ? ' · ' + s.scope : '')));
      const title = el('td');
      title.appendChild(el('div', null, s.title));
      if (s.target !== 'MODULES' && s.value != null && typeof s.value === 'object') title.appendChild(el('div', 'path', JSON.stringify(s.value)));
      if (s.note) title.appendChild(el('div', 'muted', s.note));
      tr.appendChild(title);
      tr.appendChild(el('td', null, (s.evidence || []).join(' / ')));
      tr.appendChild(el('td', 'nw', PROBE_STATUS[s.status] || s.status));
      t.appendChild(tr);
    }
    all.addEventListener('change', () => checks.forEach((c) => { c.checked = all.checked && c.dataset.status === 'NEW'; }));
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    box.appendChild(wrap);
    const out = el('p', 'sy-msg');
    const act = (action) => async () => {
      const ids = checks.filter((c) => c.checked).map((c) => c.value);
      if (!ids.length || !Tg.needUser()) return;
      if (action === 'APPLY' && !confirm('제안 ' + ids.length + '건을 설정에 반영할까요? (다음 RUN부터 적용)')) return;
      try {
        const r = await Api.post('/api/v1/systems/' + enc(code) + '/probe/' + p.probeId + '/apply', { ids, action });
        msg(out, 'ok', r.results.map((x) => x.id + ' ' + x.result + (x.message ? ' (' + x.message + ')' : '')).join(' · '));
        drawProbe(box, code, r.probe);
        box.appendChild(out);
      } catch (e) {
        msg(out, 'err', e.message);
      }
    };
    const acts = el('div', 'wb-actions');
    acts.append(button('선택 적용', null, act('APPLY'), 'sy-probe-apply'), button('선택 무시', 'btn-sec', act('DISMISS'), 'sy-probe-dismiss'));
    box.append(acts, out);
  }

  // ================================================================== documents and gold list (system_info_manager 6.8)

  const DOC_KINDS = { BIZ_DESC: '시스템 설명 (AI 문맥)', GLOSSARY: '용어집 (AI 문맥)', REFERENCE: '참고 문서', GOLD_SET: '정답 목록' };

  async function renderDocs(body) {
    const code = current.systemCode;
    let docs;
    try {
      docs = await Api.get('/api/v1/systems/' + enc(code) + '/docs');
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    body.appendChild(el('p', 'wb-desc', '시스템 설명·용어집은 AI 흐름 요약·시나리오 생성 프롬프트에 시스템 문맥으로 들어갑니다(AI 사용=Y, 합계 3,000자까지). '
      + '참고 문서(PDF·DOCX·TXT)는 텍스트를 추출해 보관하고, 화면 분석서 형식이면 정답 목록(메뉴·화면·URL)을 뽑아 기준 RUN과 대조합니다.'));
    const t = el('table', 'sy-grid');
    t.dataset.testid = 'sy-docs';
    const h = el('tr');
    ['#', '종류', '제목', '파일', 'AI 사용', '텍스트/항목', '등록', ''].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const d of docs) {
      const tr = el('tr');
      [d.docId, DOC_KINDS[d.docKind] || d.docKind, d.title, d.fileName || '', d.docKind === 'GOLD_SET' ? '-' : d.aiUseYn,
        d.docKind === 'GOLD_SET' ? (d.items || 0) + '항목' : (d.textLength || 0) + '자', (d.regId || '') + ' ' + dt(d.regDt)]
        .forEach((v) => tr.appendChild(el('td', null, v == null ? '' : String(v))));
      const a = el('td', 'acts');
      a.appendChild(button('보기', 'btn-sm btn-sec', () => showDoc(code, d.docId)));
      if (d.docKind === 'REFERENCE') {
        a.appendChild(button('정답 추출', 'btn-sm btn-sec', async () => {
          if (!Tg.needUser()) return;
          try {
            const g = await Api.post('/api/v1/systems/' + enc(code) + '/gold-set', { fromDocId: d.docId });
            Tg.info('정답 목록', '정답 목록 #' + g.docId + ': ' + Object.entries(g.itemCounts || {}).map(([k, v]) => k + ' ' + v).join(' · ')
              + (g.problems && g.problems.length ? ' / ' + g.problems.join(' / ') : ''));
            render();
          } catch (e) {
            Tg.showError(e, '정답 추출 실패');
          }
        }, 'sy-doc-gold-' + d.docId));
      }
      if (d.docKind === 'BIZ_DESC' || d.docKind === 'GLOSSARY' || d.docKind === 'REFERENCE') {
        a.appendChild(button(d.aiUseYn === 'Y' ? 'AI 제외' : 'AI 사용', 'btn-sm btn-sec', async () => {
          if (!Tg.needUser()) return;
          try {
            await Api.put('/api/v1/systems/' + enc(code) + '/docs/' + d.docId, { aiUseYn: d.aiUseYn === 'Y' ? 'N' : 'Y' });
            render();
          } catch (e) {
            Tg.showError(e, '변경 실패');
          }
        }));
      }
      a.appendChild(button('삭제', 'btn-sm btn-sec', async () => {
        if (!Tg.needUser() || !confirm('문서 #' + d.docId + ' "' + d.title + '"을(를) 삭제할까요?')) return;
        try {
          await Api.del('/api/v1/systems/' + enc(code) + '/docs/' + d.docId);
          render();
        } catch (e) {
          Tg.showError(e, '삭제 실패');
        }
      }));
      tr.appendChild(a);
      t.appendChild(tr);
    }
    if (!docs.length) {
      const tr = el('tr');
      const td = el('td', 'muted', '등록된 문서가 없습니다');
      td.colSpan = 8;
      tr.appendChild(td);
      t.appendChild(tr);
    }
    body.appendChild(t);

    // register
    body.appendChild(el('h3', null, '문서 등록'));
    const f = el('div', 'sy-form');
    const kind = select(options({ BIZ_DESC: DOC_KINDS.BIZ_DESC, GLOSSARY: DOC_KINDS.GLOSSARY, REFERENCE: DOC_KINDS.REFERENCE }), 'REFERENCE');
    kind.dataset.testid = 'sy-doc-kind';
    const title = input('text', '', { maxLength: 300, placeholder: '비우면 파일 이름' });
    const file = input('file', null, { accept: '.pdf,.docx,.txt,.md,.csv' });
    file.dataset.testid = 'sy-doc-file';
    const text = input('textarea', '', { rows: 5, placeholder: '파일 대신 직접 입력 (시스템 설명·용어집)', maxLength: 200000 });
    const tf = field('본문', text);
    tf.classList.add('full');
    f.append(field('종류', kind), field('제목', title), field('파일 (PDF·DOCX·TXT·MD·CSV)', file), tf);
    body.appendChild(f);
    const out = el('p', 'sy-msg');
    const acts = el('div', 'wb-actions');
    acts.appendChild(button('등록', null, async () => {
      if (!Tg.needUser()) return;
      const fd = new FormData();
      fd.append('docKind', kind.value);
      if (title.value.trim()) fd.append('title', title.value.trim());
      if (file.files[0]) fd.append('file', file.files[0]);
      else if (text.value.trim()) fd.append('text', text.value);
      else return msg(out, 'warn', '파일을 고르거나 본문을 입력하세요');
      msg(out, 'muted', '등록 중… (PDF 텍스트 추출)');
      try {
        const d = await Api.upload('/api/v1/systems/' + enc(code) + '/docs', fd);
        msg(out, 'ok', '문서 #' + d.docId + ' 등록 (' + (d.textLength || 0) + '자)');
        render();
      } catch (e) {
        msg(out, 'err', e.message);
      }
    }, 'sy-doc-add'));
    body.append(acts, out);

    // gold list CSV + comparison
    body.appendChild(el('h3', null, '정답 목록 대조'));
    const gacts = el('div', 'wb-actions');
    const gfile = input('file', null, { accept: '.csv' });
    gacts.append(field('정답 목록 CSV (ITEM_KIND, ITEM_KEY, ITEM_NAME, PARENT_KEY)', gfile), button('CSV 등록', 'btn-sec', async () => {
      if (!gfile.files[0] || !Tg.needUser()) return;
      const fd = new FormData();
      fd.append('file', gfile.files[0]);
      try {
        await Api.upload('/api/v1/systems/' + enc(code) + '/gold-set', fd);
        render();
      } catch (e) {
        Tg.showError(e, '정답 목록 등록 실패');
      }
    }));
    body.appendChild(gacts);
    const cmp = el('div');
    cmp.dataset.testid = 'sy-gold-compare';
    body.appendChild(cmp);
    if (!docs.some((d) => d.docKind === 'GOLD_SET')) {
      cmp.appendChild(el('p', 'muted', '정답 목록이 없습니다. 참고 문서의 [정답 추출] 또는 CSV로 등록하세요.'));
      return;
    }
    try {
      drawGold(cmp, await Api.get('/api/v1/systems/' + enc(code) + '/gold-compare'));
    } catch (e) {
      cmp.appendChild(el('p', 'tg-err', e.message));
    }
  }

  const GOLD_KIND = { MENU: '메뉴 (URL 있는 화면메뉴)', SCREEN: '화면 (JSP)', URL: 'URL', API: 'API' };
  const STATED = { ALL_MENU: '전체 메뉴', MENU: '화면메뉴', SCREEN: '화면(JSP)', RESOURCE_URL: '기능 자원 URL' };

  function drawGold(box, g) {
    box.appendChild(el('p', 'muted', '정답 목록 #' + g.docId + ' ' + g.title + ' · 화면 RUN ' + (g.feRunId ? '#' + g.feRunId : '없음') + ' · 백엔드 RUN '
      + (g.beRunId ? '#' + g.beRunId : '없음') + (g.screenGroups ? ' · 화면 구분 ' + Object.entries(g.screenGroups).map(([k, v]) => k + ' ' + v).join(', ') : '')));
    if (g.stated && Object.keys(g.stated).length) {
      box.appendChild(el('p', 'muted', '문서 기재 수치: ' + Object.entries(g.stated).map(([k, v]) => (STATED[k] || k) + ' ' + v).join(' · ')));
    }
    const t = el('table', 'sy-grid');
    const h = el('tr');
    ['대상', '비교 RUN', '정답', '결과', '일치', '누락', '초과', '재현율', '정밀도', '누락 예', '초과 예'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const [k, v] of Object.entries(g.kinds || {})) {
      const tr = el('tr');
      tr.dataset.kind = k;
      [GOLD_KIND[k] || k, v.source + (v.inBackend != null ? ' (백엔드 진입점에 있음 ' + v.inBackend + ')' : ''), v.gold, v.actual, v.matched, v.missing, v.extra, v.recall == null ? '' : v.recall + '%',
        v.precision == null ? '' : v.precision + '%', (v.missingSamples || []).slice(0, 8).join(', '), (v.extraSamples || []).slice(0, 8).join(', ')]
        .forEach((x, i) => tr.appendChild(el('td', i >= 9 ? 'path' : null, x == null ? (v.message || '') : String(x))));
      t.appendChild(tr);
    }
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    box.appendChild(wrap);
  }

  async function showDoc(code, docId) {
    let d;
    try {
      d = await Api.get('/api/v1/systems/' + enc(code) + '/docs/' + docId);
    } catch (e) {
      Tg.showError(e, '문서 조회 실패');
      return;
    }
    const b = el('div');
    b.appendChild(el('p', 'muted', (DOC_KINDS[d.docKind] || d.docKind) + ' · ' + (d.fileName || '직접 입력') + ' · ' + (d.textLength || 0) + '자'));
    if (d.itemCounts) b.appendChild(el('p', null, Object.entries(d.itemCounts).map(([k, v]) => k + ' ' + v).join(' · ')));
    if (d.meta && d.meta.stated) b.appendChild(el('p', 'muted', '문서 기재 수치: ' + JSON.stringify(d.meta.stated)));
    if (d.text != null) {
      const pre = el('pre', 'sy-pre', d.text);
      pre.style.maxHeight = '60vh';
      pre.style.overflow = 'auto';
      pre.style.whiteSpace = 'pre-wrap';
      b.appendChild(pre);
    }
    Tg.dialog(d.title, b, [['닫기', true]], null, true);
  }

  // ================================================================== requirement definition documents (backend / frontend)

  const REQ_SCOPE = { BACKEND: '백엔드 (프로그램 정의서)', FRONTEND: '프론트엔드 (화면 정의서)' };

  async function renderReqDocs(body) {
    const code = current.systemCode;
    let d;
    try {
      d = await Api.get('/api/v1/systems/' + enc(code) + '/req-docs');
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    body.appendChild(el('p', 'wb-desc', '요구사항 정의서를 백엔드(프로그램 단위)와 프론트엔드(화면 단위)로 나눠 지정합니다. 폴더는 하위 폴더까지 읽고, '
      + '파일 패턴(* ? 와일드카드, | 로 여러 개)에 맞는 Markdown 문서 하나를 요구사항 하나(BE-프로그램 / FE-메뉴ID)로 요구사항 목록에 적재합니다. '
      + '문서의 메뉴 ID·URL(백엔드는 컨트롤러 이름도)이 연결 규칙이 되어, 다음 TC 생성부터 시나리오에 요구사항 ID가 자동으로 붙습니다. '
      + '적재는 해당 구분의 요구사항만 교체하며 CSV로 등록한 요구사항(' + (d.csvRequirements || 0) + '건)은 그대로 둡니다.'));
    for (const s of d.scopes) body.appendChild(reqScopeCard(code, s));
  }

  function reqScopeCard(code, s) {
    const box = el('div', 'sy-req-scope');
    box.dataset.testid = 'sy-req-' + s.scope;
    const head = el('h3', null, REQ_SCOPE[s.scope] || s.scope);
    head.appendChild(el('span', 'badge', '적재 ' + (s.loadedRequirements || 0) + '건'));
    if (s.useYn === 'N') head.appendChild(el('span', 'badge b-stale', '사용 안 함'));
    box.appendChild(head);
    if (s.lastLoadedAt) {
      box.appendChild(el('p', 'muted', '마지막 적재: ' + dt(s.lastLoadedAt) + ' · 문서 ' + (s.lastLoadedDocs || 0) + '개 · 세부 요구사항 '
        + (s.lastLoadedItems || 0) + '건 · ' + (s.lastLoadedBy || '')));
    } else if (!s.saved) {
      box.appendChild(el('p', 'sy-msg warn', '⚠ 아직 위치가 저장되지 않았습니다.'));
    }
    const f = el('div', 'sy-form');
    const list = input('text', s.listFilePath || '', { maxLength: 1000,
      placeholder: s.scope === 'BACKEND' ? '예: F:\\...\\docs\\program_request_list.pdf' : '예: F:\\...\\docs\\screen_requst_list.pdf' });
    list.dataset.testid = 'sy-req-list-' + s.scope;
    const folder = input('text', s.folderPath || '', { maxLength: 1000,
      placeholder: s.scope === 'BACKEND' ? '예: F:\\...\\docs\\backend_request' : '예: F:\\...\\docs\\screen_request' });
    folder.dataset.testid = 'sy-req-folder-' + s.scope;
    const pattern = input('text', s.filePattern || '', { maxLength: 500 });
    pattern.dataset.testid = 'sy-req-pattern-' + s.scope;
    const use = select([['Y', '사용'], ['N', '사용 안 함']], s.useYn || 'Y');
    const listBox = el('div', 'wb-path');
    listBox.append(list, button('찾아보기', 'btn-sm btn-sec', async () => {
      const p = await SourceExplorer.open(list.value.trim() || folder.value.trim() || null, {
        title: '정의서 목록 파일 선택', files: ['pdf', 'md', 'txt', 'docx', 'xlsx', 'csv'] });
      if (p) list.value = p;
    }, 'sy-req-list-browse-' + s.scope));
    const folderBox = el('div', 'wb-path');
    folderBox.append(folder, button('찾아보기', 'btn-sm btn-sec', async () => {
      const p = await SourceExplorer.open(folder.value.trim() || parentDir(list.value.trim()) || null, {
        title: '정의서 폴더 선택', hint: s.scope === 'BACKEND' ? '백엔드(프로그램) 정의서가 들어 있는 최상위 폴더를 고르세요 (예: backend_request). 하위 폴더까지 읽습니다.'
          : '화면 정의서가 들어 있는 최상위 폴더를 고르세요 (예: screen_request). 하위 폴더까지 읽습니다.' });
      if (p) folder.value = p;
    }, 'sy-req-folder-browse-' + s.scope));
    const ff = field('정의서 폴더 (하위 폴더 포함)', folderBox);
    ff.classList.add('full');
    f.append(field('정의서 목록 파일 (PDF·MD·TXT·DOCX, 보기용)', listBox), field('사용 여부', use), ff, field('파일 패턴', pattern));
    box.appendChild(f);
    const out = el('p', 'sy-msg');
    const result = el('div');
    const acts = el('div', 'wb-actions');
    const api = '/api/v1/systems/' + enc(code) + '/req-docs/' + s.scope;
    acts.append(
      button('저장', null, async () => {
        if (!Tg.needUser()) return;
        try {
          await Api.put(api, { listFilePath: list.value.trim(), folderPath: folder.value.trim(), filePattern: pattern.value.trim(), useYn: use.value });
          render();
        } catch (e) {
          msg(out, 'err', e.message);
        }
      }, 'sy-req-save-' + s.scope),
      button('미리보기', 'btn-sec', async () => {
        msg(out, 'muted', '정의서 폴더를 읽는 중…');
        result.textContent = '';
        try {
          const r = await Api.get(api + '/scan');
          msg(out, 'ok', '문서 ' + r.docCount + '개 · 세부 요구사항 ' + r.detailCount + '건 · 패턴 ' + r.filePattern);
          drawReqScan(result, code, s.scope, r);
        } catch (e) {
          msg(out, 'err', e.message);
        }
      }, 'sy-req-scan-' + s.scope),
      button('요구사항 적재', 'btn-sec', async () => {
        if (!Tg.needUser() || !confirm(REQ_SCOPE[s.scope] + ' 요구사항(현재 ' + (s.loadedRequirements || 0) + '건)을 정의서 폴더 내용으로 교체할까요?')) return;
        msg(out, 'muted', '적재 중…');
        try {
          const r = await Api.post(api + '/load', {});
          Tg.info('요구사항 적재', r.loaded + '건 적재 (이전 ' + r.removed + '건 교체, 세부 요구사항 ' + r.detailCount + '건) · ' + r.note
            + (r.conflicts.length ? ' / ID 충돌로 건너뜀: ' + r.conflicts.join(', ') : ''));
          render();
        } catch (e) {
          msg(out, 'err', e.message);
        }
      }, 'sy-req-load-' + s.scope));
    if (s.listFilePath) {
      acts.appendChild(button('목록 보기', 'btn-sec', () => showReqText(code, s.scope, null, '정의서 목록')));
    }
    if (s.loadedRequirements) {
      acts.appendChild(button('적재 삭제', 'btn-sec', async () => {
        if (!Tg.needUser() || !confirm(REQ_SCOPE[s.scope] + ' 요구사항 ' + s.loadedRequirements + '건을 삭제할까요? (정의서 파일은 그대로)')) return;
        try {
          await Api.del(api + '/load');
          render();
        } catch (e) {
          msg(out, 'err', e.message);
        }
      }));
    }
    box.append(acts, out, result);
    return box;
  }

  function parentDir(p) {
    return p ? p.replace(/[\\/][^\\/]*$/, '') : '';
  }

  function drawReqScan(box, code, scope, r) {
    const ch = Object.entries(r.chapters || {});
    if (ch.length) box.appendChild(el('p', 'muted', '폴더별: ' + ch.map(([k, v]) => k + ' ' + v).join(' · ')));
    if (r.problems && r.problems.length) {
      const ul = el('ul', 'sy-msg warn');
      r.problems.slice(0, 20).forEach((p) => ul.appendChild(el('li', null, p)));
      if (r.problems.length > 20) ul.appendChild(el('li', null, '… 외 ' + (r.problems.length - 20) + '건'));
      box.appendChild(ul);
    }
    if (r.skipped && r.skipped.length) {
      box.appendChild(el('p', 'muted', '패턴에 맞지 않아 제외: ' + r.skipped.slice(0, 10).join(', ') + (r.skipped.length > 10 ? ' …' : '')));
    }
    const t = el('table', 'sy-grid');
    const h = el('tr');
    ['요구사항 ID', '이름', '업무 영역', '메뉴 ID', 'URL', '세부 요구사항', '우선순위', ''].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const doc of r.docs) {
      const tr = el('tr');
      const types = Object.entries(doc.detailByType || {}).map(([k, v]) => k + ' ' + v).join(' · ');
      [doc.reqId, doc.name, doc.bizArea || '', (doc.menuIds || []).join(', '), (doc.urls || []).slice(0, 4).join(', ') + ((doc.urls || []).length > 4 ? ' …' : ''),
        doc.detailCount + (types ? ' (' + types + ')' : ''), doc.priority || '']
        .forEach((v, i) => tr.appendChild(el('td', i === 4 ? 'path' : null, String(v))));
      const a = el('td', 'acts');
      a.appendChild(button('보기', 'btn-sm btn-sec', () => showReqText(code, scope, doc.relPath, doc.reqId + ' ' + doc.name)));
      tr.appendChild(a);
      t.appendChild(tr);
    }
    const wrap = el('div', 'wb-scroll');
    wrap.style.maxHeight = '50vh';
    wrap.appendChild(t);
    box.appendChild(wrap);
  }

  async function showReqText(code, scope, path, title) {
    let d;
    try {
      d = await Api.get('/api/v1/systems/' + enc(code) + '/req-docs/' + scope + '/text' + (path ? '?path=' + enc(path) : ''));
    } catch (e) {
      Tg.showError(e, '문서 조회 실패');
      return;
    }
    const b = el('div');
    b.appendChild(el('p', 'muted', d.path + ' · ' + d.textLength + '자'));
    const pre = el('pre', 'sy-pre', d.text);
    pre.style.maxHeight = '60vh';
    pre.style.overflow = 'auto';
    pre.style.whiteSpace = 'pre-wrap';
    b.appendChild(pre);
    Tg.dialog(title, b, [['닫기', true]], null, true);
  }

  // ================================================================== 6 menu source (system_info_manager 5.2)

  const MENU_TYPES = { DB_QUERY: 'DB 조회 (SELECT)', FILE_CSV: 'CSV 파일', FILE_SQL: 'SQL 스크립트 (INSERT문)',
    SCREEN_EXTRACT: '화면 소스에서 추출 (JSP 링크·메뉴 JSON·React 라우트)', NONE: '메뉴 없음' };
  const EXTRACT_KINDS = { JSP_LINKS: 'JSP 좌측/상단 메뉴 링크', MENU_JSON: '메뉴 JSON 파일', REACT_ROUTES: 'React 라우트' };
  const ORDER_RULES = { TYPE_TREE: '메뉴 유형 → 트리 순서', TREE: '트리 순서 (정렬순번)', SOURCE: '원본 행 순서', MENU_ID: '메뉴 ID 순서' };

  async function renderMenuSource(body) {
    const code = current.systemCode;
    let d;
    try {
      d = await Api.get('/api/v1/systems/' + enc(code) + '/menu-source');
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    const s = d.settings || { sourceType: 'NONE', orderRule: 'TYPE_TREE', leafOnlyYn: 'Y', menuTypeLabels: [] };
    body.appendChild(el('p', 'wb-desc', '화면 분석 RUN이 읽을 메뉴 목록의 출처입니다. [미리보기]로 확인하고 [저장] 후 [불러오기]를 하면 메뉴가 '
      + d.stored.path + '에 저장되어 다음 화면 분석 RUN부터 쓰입니다. 메뉴 유형·정렬 규칙은 화면 구분 번호(SCR_###) 순서를 정합니다.'));
    if (!d.registered) body.appendChild(el('p', 'sy-msg warn', '⚠ 아직 메뉴 출처가 등록되지 않았습니다.'));
    else if (s.lastLoadedAt) {
      body.appendChild(el('p', 'muted', '마지막 불러오기: ' + dt(s.lastLoadedAt) + ' · ' + (s.lastLoadedRows == null ? '' : s.lastLoadedRows + '건') + ' · '
        + (s.lastLoadedBy || '') + (d.stored.exists ? '' : ' (⚠ 저장 파일 없음)')));
    }
    const f = el('div', 'sy-form');
    const type = select(options(MENU_TYPES), s.sourceType);
    type.dataset.testid = 'sy-menu-type';
    const env = select([['', '(시스템 기본 환경 / 전역 DB)']].concat((d.envs || []).map((e) => [e.envId, e.envName + ' (' + e.dbMode + ')'])), s.envId || '');
    const conn = select([['ENV', '실행 환경 / 전역 대상 DB'], ['DIRECT', '직접 입력 (JDBC URL·사용자·비밀번호)']], s.dbUrl ? 'DIRECT' : 'ENV');
    conn.dataset.testid = 'sy-menu-conn';
    const dbUrl = input('text', s.dbUrl || '', { maxLength: 1000, placeholder: 'jdbc:oracle:thin:@//host:1521/SERVICE' });
    dbUrl.dataset.testid = 'sy-menu-dburl';
    const dbUser = input('text', s.dbUsername || '', { maxLength: 100, placeholder: '조회 계정', autocomplete: 'off' });
    dbUser.dataset.testid = 'sy-menu-dbuser';
    const dbPw = input('password', '', { maxLength: 1000, autocomplete: 'new-password',
      placeholder: d.dbPasswordStored ? '저장됨 (바꿀 때만 입력)' : '비밀번호' });
    dbPw.dataset.testid = 'sy-menu-dbpw';
    const connOut = el('span', 'sy-msg');
    connOut.dataset.testid = 'sy-menu-conn-result';
    const connBtn = button('접속 확인', 'btn-sm btn-sec', async () => {
      if (!Tg.needUser()) return;
      msg(connOut, 'muted', '접속 확인 중…');
      try {
        const direct = conn.value === 'DIRECT';
        const r = await Api.post('/api/v1/systems/' + enc(code) + '/menu-source/test-connection', {
          envId: env.value ? Number(env.value) : null, dbUrl: direct ? dbUrl.value.trim() || null : null,
          dbUsername: direct ? dbUser.value.trim() || null : null, dbPassword: direct && dbPw.value ? dbPw.value : null,
        });
        msg(connOut, r.ok ? 'ok' : 'err', (r.ok ? '✔ ' : '✖ ') + r.message + (r.product ? ' · ' + r.product : '') + ' · ' + r.elapsedMs + 'ms');
      } catch (e) {
        msg(connOut, 'err', e.message);
      }
    }, 'sy-menu-conn-test');
    const query = input('textarea', s.queryText || '', { rows: 6, placeholder: 'SELECT MENU_ID, UPPER_MENU_ID, MENU_NM, ... FROM ...', maxLength: 20000 });
    query.dataset.testid = 'sy-menu-query';
    const file = input('file', null, { accept: '.csv,.txt' });
    const sqlSrc = select([['', '(소스 단위 선택)']].concat((d.sqlSources || []).map((x) => [x.sourceId, x.sourceName + ' · ' + x.role + ' · ' + (x.localPath || '')])),
      s.fileSourceId || '');
    sqlSrc.dataset.testid = 'sy-menu-sqlsrc';
    const pattern = input('text', s.filePattern || '', { maxLength: 500, placeholder: '**/INSERT_*MENU*.sql (기본값)' });
    const colMap = input('textarea', s.columnMap ? JSON.stringify(s.columnMap, null, 2) : '', { rows: 6,
      placeholder: '{"MENU_TYPE": "MENU_TY_CD_ID", "_table": "TB_MENU", "_urlJoin": {...}}  (비우면 열 이름 자동 인식)' });
    colMap.dataset.testid = 'sy-menu-colmap';
    const labels = input('textarea', (s.menuTypeLabels || []).map((l) => l.code + '=' + l.name).join('\n'), { rows: 4,
      placeholder: '유형코드=이름 (한 줄에 하나, 적은 순서가 정렬 순서)\nCOM_005_001=시스템관리' });
    labels.dataset.testid = 'sy-menu-labels';
    const xr = s.extractRule || {};
    const xKind = select(options(EXTRACT_KINDS), xr.kind || 'JSP_LINKS');
    xKind.dataset.testid = 'sy-menu-xkind';
    const xFiles = input('text', (xr.files || []).join(', '), { maxLength: 1000, placeholder: '**/left*.jsp, **/lnb.jsp  (메뉴를 그리는 파일, 쉼표로 구분)' });
    xFiles.dataset.testid = 'sy-menu-xfiles';
    const xAttr = input('text', xr.urlAttr || '', { maxLength: 50, placeholder: 'href (기본값)' });
    const edited = input('textarea', '', { rows: 8, placeholder: '[미리보기] 후 추출된 메뉴 CSV가 여기에 표시됩니다. 고친 뒤 [불러오기]하면 고친 내용으로 확정됩니다.' });
    edited.dataset.testid = 'sy-menu-edited';
    const order = select(options(ORDER_RULES), s.orderRule || 'TYPE_TREE');
    order.dataset.testid = 'sy-menu-order';
    const leaf = select([['Y', '말단 메뉴만 (권장)'], ['N', '모든 메뉴']], s.leafOnlyYn || 'Y');
    const fields = {
      conn: field('DB 접속 방식', conn), env: field('대상 DB (실행 환경)', env), dbUrl: field('JDBC URL', dbUrl),
      dbUser: field('DB 사용자 / 비밀번호', (() => {
        const p = el('div', 'sy-pair');
        p.append(dbUser, dbPw);
        return p;
      })()),
      connTest: (() => {
        const w = el('div', 'full wb-actions');
        w.append(connBtn, connOut);
        return w;
      })(),
      query: field('조회 SQL', query), file: field('CSV 파일', file),
      sqlSrc: field('스크립트 소스 단위', sqlSrc), pattern: field('파일 패턴', pattern),
      xKind: field('추출 방식', xKind), xFiles: field('메뉴 파일 (glob)', xFiles), xAttr: field('URL 속성', xAttr),
      edited: field('추출 결과 (고쳐서 확정)', edited),
    };
    fields.query.classList.add('full');
    fields.edited.classList.add('full');
    const fileNote = el('span', 'muted', s.fileName ? '현재: ' + s.fileName : (d.stored.exists ? '저장된 메뉴 파일 사용' : ''));
    fields.file.appendChild(fileNote);
    const cm = field('열 매핑 (JSON)', colMap);
    cm.classList.add('full');
    f.append(field('메뉴 출처', type), fields.conn, fields.env, fields.dbUrl, fields.dbUser, fields.connTest, fields.query, fields.file, fields.sqlSrc, fields.pattern, fields.xKind, fields.xFiles, fields.xAttr, fields.edited, cm,
      field('메뉴 유형 이름', labels), field('정렬 규칙 / 범위', (() => {
        const p = el('div', 'sy-pair');
        p.append(order, leaf);
        return p;
      })()));
    const target = el('p', 'muted full', 'DB 조회 대상: ' + (d.dbTarget || ''));
    f.appendChild(target);
    const sync = () => {
      const t = type.value;
      const direct = conn.value === 'DIRECT';
      fields.conn.hidden = t !== 'DB_QUERY';
      fields.env.hidden = t !== 'DB_QUERY' || direct;
      fields.dbUrl.hidden = t !== 'DB_QUERY' || !direct;
      fields.dbUser.hidden = t !== 'DB_QUERY' || !direct;
      fields.connTest.hidden = t !== 'DB_QUERY';
      fields.query.hidden = t !== 'DB_QUERY';
      target.hidden = t !== 'DB_QUERY' || direct;
      fields.file.hidden = t !== 'FILE_CSV';
      fields.sqlSrc.hidden = t !== 'FILE_SQL' && t !== 'SCREEN_EXTRACT';
      fields.sqlSrc.firstChild.textContent = t === 'SCREEN_EXTRACT' ? '화면 소스 단위' : '스크립트 소스 단위';
      fields.pattern.hidden = t !== 'FILE_SQL';
      fields.xKind.hidden = t !== 'SCREEN_EXTRACT';
      fields.xFiles.hidden = t !== 'SCREEN_EXTRACT' || xKind.value === 'REACT_ROUTES';
      fields.xAttr.hidden = t !== 'SCREEN_EXTRACT' || xKind.value !== 'JSP_LINKS';
      fields.edited.hidden = t !== 'SCREEN_EXTRACT';
      cm.hidden = t === 'NONE' || t === 'SCREEN_EXTRACT';
    };
    type.addEventListener('change', sync);
    conn.addEventListener('change', sync);
    xKind.addEventListener('change', sync);
    sync();
    body.appendChild(f);

    const out = el('p', 'sy-msg');
    const result = el('div');
    result.dataset.testid = 'sy-menu-result';
    const value = () => {
      let columnMap = null;
      if (colMap.value.trim()) {
        try {
          columnMap = JSON.parse(colMap.value);
        } catch (e) {
          throw new Error('열 매핑이 올바른 JSON이 아닙니다: ' + e.message);
        }
      }
      const menuTypeLabels = labels.value.split('\n').map((x) => x.trim()).filter(Boolean).map((x) => {
        const i = x.indexOf('=');
        return i < 0 ? { code: x, name: x } : { code: x.slice(0, i).trim(), name: x.slice(i + 1).trim() };
      });
      return {
        sourceType: type.value, envId: env.value && conn.value !== 'DIRECT' ? Number(env.value) : null, queryText: query.value.trim() || null,
        dbUrl: conn.value === 'DIRECT' ? dbUrl.value.trim() || null : null,
        dbUsername: conn.value === 'DIRECT' ? dbUser.value.trim() || null : null,
        dbPassword: conn.value === 'DIRECT' && dbPw.value ? dbPw.value : null,
        fileSourceId: sqlSrc.value ? Number(sqlSrc.value) : null, filePattern: pattern.value.trim() || null,
        columnMap, menuTypeLabels, orderRule: order.value, leafOnlyYn: leaf.value,
        extractRule: type.value === 'SCREEN_EXTRACT' ? {
          kind: xKind.value, files: xFiles.value.split(',').map((x) => x.trim()).filter(Boolean), urlAttr: xAttr.value.trim() || null,
        } : null,
      };
    };
    const run = async (label, fn) => {
      if (!Tg.needUser()) return;
      msg(out, 'muted', label + ' 중…');
      try {
        const r = await fn();
        msg(out, 'ok', r.message || label + ' 완료');
        return r;
      } catch (e) {
        msg(out, 'err', e.message);
        return null;
      }
    };
    const acts = el('div', 'wb-actions');
    acts.append(
      button('미리보기', 'btn-sec', async () => {
        const r = await run('미리보기', () => {
          const fd = new FormData();
          fd.append('settings', JSON.stringify(value()));
          if (file.files[0]) fd.append('file', file.files[0]);
          return Api.upload('/api/v1/systems/' + enc(code) + '/menu-source/preview', fd);
        });
        if (r) drawMenuResult(result, r, true);
        if (r && r.csv != null) edited.value = r.csv;
      }, 'sy-menu-preview'),
      button('저장', null, async () => {
        const r = await run('저장', () => Api.put('/api/v1/systems/' + enc(code) + '/menu-source', value()));
        if (r) {
          dbPw.value = '';
          dbPw.placeholder = r.dbPasswordStored ? '저장됨 (바꿀 때만 입력)' : '비밀번호';
          target.textContent = 'DB 조회 대상: ' + (r.dbTarget || '');
          Tg.info('메뉴 출처', r.message);
        }
      }, 'sy-menu-save'),
      button('불러오기', 'btn-sec', async () => {
        const r = await run('불러오기', () => {
          const fd = new FormData();
          fd.append('mode', 'load'); // never an empty multipart body
          if (type.value === 'SCREEN_EXTRACT' && edited.value.trim()) {
            fd.append('file', new Blob([edited.value], { type: 'text/csv' }), 'edited.csv'); // the corrected extraction is confirmed
          } else if (file.files[0]) fd.append('file', file.files[0]);
          return Api.upload('/api/v1/systems/' + enc(code) + '/menu-source/load', fd);
        });
        if (r) drawMenuResult(result, r, false);
      }, 'sy-menu-load'),
      button('CSV 내보내기', 'btn-sec', async () => {
        try {
          const res = await fetch(Api.base + '/api/v1/systems/' + enc(code) + '/menu-source/csv');
          if (!res.ok) throw new Error((await res.json().catch(() => ({}))).detail || 'HTTP ' + res.status);
          const saved = await saveBlob(await res.blob(), 'menu_' + code + '.csv');
          if (!saved) return msg(out, 'muted', 'CSV 내보내기를 취소했습니다.');
          msg(out, 'ok', saved + ' "URL_확인" 열에 표시된 메뉴의 ENTRY_URL을 채워 CSV UTF-8로 저장한 뒤, 메뉴 출처를 CSV 파일로 바꿔 [저장]하고 [불러오기]하세요.');
        } catch (e) {
          msg(out, 'err', 'CSV 내보내기 실패: ' + e.message);
        }
      }, 'sy-menu-export'));
    body.append(acts, out, result);
    body.appendChild(el('p', 'muted', '[불러오기]는 저장된 설정으로 읽습니다 (먼저 [저장]). CSV는 고른 파일, 없으면 저장된 메뉴 파일을 씁니다. [CSV 내보내기]는 마지막으로 불러온 메뉴를 받습니다. DB 조회로 다시 불러오면 CSV로 채운 URL은 DB 값으로 바뀝니다.'));
  }

  /** Saves where the person chooses (Chrome, Edge), else into the browser's download folder. Returns what happened, null when cancelled. */
  async function saveBlob(blob, name) {
    const xlsx = name.endsWith('.xlsx');
    if (window.showSaveFilePicker) {
      let handle;
      try {
        handle = await window.showSaveFilePicker({ id: xlsx ? 'tm-xlsx' : 'tm-csv', startIn: 'downloads', suggestedName: name,
          types: [xlsx ? { description: 'Excel 통합 문서', accept: { 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet': ['.xlsx'] } }
            : { description: 'CSV 파일', accept: { 'text/csv': ['.csv'] } }] });
      } catch (e) {
        if (e.name === 'AbortError') return null;
        if (e.name !== 'SecurityError' && e.name !== 'NotAllowedError') throw e;
      }
      if (handle) {
        try {
          const w = await handle.createWritable();
          await w.write(blob);
          await w.close();
        } catch (e) {
          throw new Error('"' + handle.name + '" 파일에 쓰지 못했습니다. 엑셀에서 열려 있으면 닫고 다시 하세요. (' + e.message + ')');
        }
        return '선택한 폴더에 "' + handle.name + '" 파일로 저장했습니다.';
      }
    }
    const a = el('a');
    a.href = URL.createObjectURL(blob);
    a.download = name;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(a.href), 10000);
    return '브라우저의 다운로드 폴더에 "' + name + '" 파일로 내보냈습니다 (Ctrl+J로 확인).';
  }

  function drawMenuResult(box, r, preview) {
    box.textContent = '';
    const facts = [['원본 행', r.rawRows], ['메뉴', r.total], ['진입 URL 있음', r.withEntryUrl], ['사용 안 함', r.unused], ['최상위', r.roots],
      ['상위 없음', r.orphans], ['순환', r.cycles]].filter(([, v]) => v != null).map(([k, v]) => k + ' ' + v);
    box.appendChild(el('p', (r.orphans || r.cycles) ? 'sy-msg warn' : 'sy-msg ok', (preview ? '미리보기: ' : '불러오기: ') + facts.join(' · ')));
    if (r.leavesWithoutUrl) {
      const all = r.leavesWithoutUrl === r.leaves;
      const w = el('p', 'sy-msg warn', '⚠ 말단 메뉴 ' + r.leaves + '개 중 ' + r.leavesWithoutUrl + '개에 진입 URL이 없습니다. 이 메뉴는 화면·업무 흐름과 연결되지 않습니다. '
        + (all ? 'URL 열을 알아보지 못했을 수 있습니다. 열 매핑에 {"ENTRY_URL": "URL이 있는 열 이름"}을 넣고 다시 확인하세요.'
          : '예: ' + (r.leavesWithoutUrlExamples || []).slice(0, 5).join(', ')));
      w.dataset.testid = 'sy-menu-nourl';
      box.appendChild(w);
    }
    const extra = [];
    if (r.dbTarget) extra.push('DB ' + r.dbTarget);
    if (r.menuTable) extra.push('메뉴 테이블 ' + r.menuTable);
    if (r.urlJoin) extra.push('URL ' + r.urlJoin);
    if (r.files) extra.push('파일 ' + (Array.isArray(r.files) ? r.files.length : '') + '개');
    if (r.columns) extra.push('열: ' + r.columns.join(', '));
    if (extra.length) box.appendChild(el('p', 'muted', extra.join(' · ')));
    if (r.problems && r.problems.length) r.problems.slice(0, 10).forEach((p) => box.appendChild(el('p', 'sy-msg warn', '⚠ ' + p)));
    if (r.diff) {
      const d = r.diff;
      box.appendChild(el('p', d.added || d.removed || d.changed ? 'sy-msg warn' : 'muted', '저장된 메뉴 대비: 추가 ' + (d.added || 0) + ' · 삭제 '
        + (d.removed || 0) + ' · 변경 ' + (d.changed || 0) + (d.addedExamples && d.addedExamples.length ? ' · 추가 예: ' + d.addedExamples.slice(0, 5).join(', ') : '')
        + (d.removedExamples && d.removedExamples.length ? ' · 삭제 예: ' + d.removedExamples.slice(0, 5).join(', ') : '')));
    }
    if (r.byType && r.byType.length) {
      const chips = el('div');
      r.byType.forEach((t) => chips.appendChild(el('span', 'sy-chip', (t.type || '(유형 없음)') + ' ' + t.count + ' / URL ' + t.withEntryUrl)));
      box.appendChild(chips);
    }
    if (!r.sample || !r.sample.length) return;
    const t = el('table', 'sy-grid');
    const h = el('tr');
    ['행', '메뉴 ID', '상위', '수준', '메뉴명', '진입 URL', '순번', '유형', '사용'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    // Rows come in tree order (parent before its children), so visibility is decided in one pass.
    const parents = new Set(r.sample.map((m) => m.parentMenuId).filter(Boolean));
    const collapsed = new Set();
    const rows = [];
    for (const m of r.sample) {
      const lv = Math.max(1, Number(m.menuLevel) || 1);
      const hasKids = m.menuId != null && parents.has(m.menuId);
      const tr = el('tr', [m.use ? '' : 'off', lv === 1 ? 'sy-menu-top' : '', hasKids ? 'sy-menu-fold' : ''].join(' ').trim() || null);
      const toggle = el('span', 'sy-fold-icon', hasKids ? '▾' : '');
      [m.sourceRowNo, m.menuId, m.parentMenuId, m.menuLevel, m.menuName, m.entryUrl, m.sortOrder, m.menuType, m.use ? 'Y' : 'N']
        .forEach((v, i) => {
          const td = el('td', i === 5 ? 'path' : null, v == null ? '' : String(v));
          if (i === 4) {
            td.textContent = '';
            td.className = 'sy-menu-name';
            td.style.paddingLeft = (0.5 + (lv - 1) * 1.5) + 'rem';
            td.append(toggle, (lv > 1 && !hasKids ? '└ ' : '') + (v == null ? '' : String(v)));
          }
          tr.appendChild(td);
        });
      if (hasKids) {
        tr.title = '클릭하면 하위 메뉴를 접거나 펼칩니다';
        tr.addEventListener('click', () => {
          if (collapsed.has(m.menuId)) collapsed.delete(m.menuId); else collapsed.add(m.menuId);
          refresh();
        });
      }
      rows.push({ m, lv, tr, toggle, hasKids });
      t.appendChild(tr);
    }
    function refresh() {
      const hidden = new Set();
      for (const row of rows) {
        const p = row.m.parentMenuId;
        const hide = p != null && (hidden.has(p) || collapsed.has(p));
        row.tr.style.display = hide ? 'none' : '';
        if (hide && row.m.menuId != null) hidden.add(row.m.menuId);
        if (row.hasKids) row.toggle.textContent = collapsed.has(row.m.menuId) ? '▸' : '▾';
      }
    }
    /** Shows menus down to the given level: everything deeper is folded under its parent. */
    function showTo(level) {
      collapsed.clear();
      rows.forEach((row) => { if (row.hasKids && row.lv >= level) collapsed.add(row.m.menuId); });
      refresh();
    }
    const bar = el('div', 'sy-fold-bar');
    bar.append(el('span', 'muted', '보기:'),
      button('수준 1만', 'btn-sec', () => showTo(1), 'sy-menu-fold-1'),
      button('수준 2까지', 'btn-sec', () => showTo(2), 'sy-menu-fold-2'),
      button('모두 펼치기', 'btn-sec', () => showTo(99), 'sy-menu-fold-all'));
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    box.append(el('p', 'muted', '메뉴 ' + r.sample.length + '건 · 하위 메뉴가 있는 행(▾)을 누르면 접고 펼칩니다'), bar, wrap);
  }

  // ================================================================== 7 analysis rules (system_info_manager 5.3)

  const RULE_GROUP = { SOURCE: '소스', PARSE: '파싱', ENTRY: '진입점·외부 호출', TARGET: '화면 없는 기능 (테스트 대상)', FLOW: '흐름', SQL: 'SQL', FRONTEND: '화면', JSP: 'JSP', REACT: 'React',
    SCREEN_GROUP: '화면 구분', MENU: '메뉴 (메뉴 출처 탭)' };
  const ORIGIN = { DEFAULT: '기본값', SYSTEM: '시스템 규칙', SOURCE: '소스 단위', MENU_SOURCE: '메뉴 출처', SYSTEM_INFO: '기본 정보', RUN: 'RUN 지정', LEGACY: '추정' };

  function short(v) {
    if (v == null) return '—';
    const s = typeof v === 'string' ? v : JSON.stringify(v);
    return s.length > 140 ? s.slice(0, 140) + '…' : s;
  }

  async function renderRules(body) {
    const code = current.systemCode;
    let d;
    try {
      d = await Api.get('/api/v1/systems/' + enc(code) + '/rules');
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    body.appendChild(el('p', 'wb-desc', '이 시스템에만 적용할 분석 규칙입니다. 전역 기본값(application.yml) 위에 시스템 규칙 → 소스 단위 → RUN 지정 순으로 겹쳐 '
      + '"적용값"이 되고, RUN을 만들 때 그 값이 RUN에 기록됩니다. 바꾼 규칙은 다음 RUN부터 적용됩니다 (이미 끝난 RUN은 그대로).'));
    const head = el('p', 'muted', '현재 설정 해시 ' + (d.settingsHash || '').slice(0, 12) + ' · 시스템 규칙 ' + d.rules.filter((r) => r.rule).length + '건');
    head.dataset.testid = 'sy-rules-hash';
    const guideBar = el('div', 'wb-actions');
    guideBar.appendChild(button('작성 가이드', 'btn-sec', () => rulesGuide(d.rules), 'sy-rules-guide'));
    guideBar.appendChild(el('span', 'muted', '규칙 이름에 마우스를 올리면 설명이 보입니다.'));
    body.append(head, guideBar);
    const groups = [];
    for (const r of d.rules) if (!groups.includes(r.group)) groups.push(r.group);
    for (const g of groups) {
      body.appendChild(el('h3', null, RULE_GROUP[g] || g));
      const t = el('table', 'sy-grid');
      t.dataset.testid = 'sy-rules-' + g;
      const h = el('tr');
      ['항목', '전역 기본값', '시스템 규칙', '적용값', '출처', ''].forEach((x) => h.appendChild(el('th', null, x)));
      t.appendChild(h);
      for (const r of d.rules.filter((x) => x.group === g)) {
        const tr = el('tr', r.rule && r.rule.useYn === 'N' ? 'off' : null);
        const name = el('td');
        name.append(el('b', null, r.label), el('div', 'muted path', r.key));
        if (r.help) name.title = r.help;
        tr.appendChild(name);
        tr.appendChild(el('td', 'path', short(r.defaultValue)));
        const sys = el('td', 'path');
        if (r.rule) {
          sys.appendChild(document.createTextNode(short(r.rule.value)));
          sys.appendChild(el('div', 'muted', (r.rule.mergeMode === 'APPEND' ? '추가' : '대체') + (r.rule.useYn === 'N' ? ' · 사용 안 함' : '')
            + (r.rule.memo ? ' · ' + r.rule.memo : '')));
        } else sys.appendChild(el('span', 'muted', '—'));
        tr.appendChild(sys);
        const eff = el('td', 'path', short(r.effectiveValue));
        if (r.notes && r.notes.length) eff.title = r.notes.join('\n');
        tr.appendChild(eff);
        tr.appendChild(el('td', 'nw', ORIGIN[r.origin] || r.origin || ''));
        const acts = el('td', 'acts');
        if (r.editable) {
          acts.appendChild(button(r.rule ? '수정' : '지정', 'btn-sm btn-sec', () => editRule(r), 'sy-rule-edit-' + r.key));
          if (r.rule) acts.append(document.createTextNode(' '), button('초기화', 'btn-sm btn-link', () => resetRule(r), 'sy-rule-reset-' + r.key));
        } else acts.appendChild(el('span', 'muted', '메뉴 출처 탭'));
        tr.appendChild(acts);
        t.appendChild(tr);
      }
      const wrap = el('div', 'wb-scroll');
      wrap.appendChild(t);
      body.appendChild(wrap);
    }
    if (d.unknown && d.unknown.length) {
      body.appendChild(el('h3', null, '카탈로그에 없는 규칙 (적용 안 됨)'));
      for (const u of d.unknown) {
        const p = el('p', 'sy-msg warn', u.key + ' = ' + short(u.value) + ' ');
        p.appendChild(button('삭제', 'btn-sm btn-link', () => resetRule({ key: u.key, label: u.key })));
        body.appendChild(p);
      }
    }
    const hist = el('div');
    const acts = el('div', 'wb-actions');
    acts.append(button('변경 이력', 'btn-sec', () => showRuleHistory(hist), 'sy-rules-history'),
      button('적용값 보기 (소스 단위별)', 'btn-sec', () => showEffective(hist), 'sy-rules-effective'));
    body.append(acts, hist);
  }

  /** Rule writing guide (분석 규칙 › 작성 가이드): how rules combine, value formats, symptoms → rules, and every rule's help. */
  function rulesGuide(rules) {
    const box = el('div', 'sy-guide');
    const sec = (title, paras) => {
      box.appendChild(el('h3', null, title));
      for (const p of paras) box.appendChild(Array.isArray(p) ? list(p) : el('p', null, p));
    };
    const list = (items) => {
      const ul = el('ul');
      items.forEach((x) => ul.appendChild(el('li', null, x)));
      return ul;
    };
    sec('1. 분석 규칙이란', [
      '분석기가 이 시스템의 소스를 읽는 방식을 시스템에 맞게 조정하는 설정입니다. 지정하지 않은 항목은 전역 기본값(application.yml)으로 분석합니다.',
      '처음부터 모두 채울 필요는 없습니다. 기본값으로 한 번 분석한 뒤, 결과에서 빠지거나 잘못 잡힌 것이 있을 때 그 원인에 해당하는 규칙만 지정하는 것이 원칙입니다.',
    ]);
    sec('2. 적용 순서와 표 읽는 법', [
      '값은 전역 기본값 → 시스템 규칙(이 탭) → 소스 단위(소스 구성 탭의 제외 폴더·JAR·문자셋) → RUN 지정 순으로 겹쳐지고, 뒤의 것이 우선합니다.',
      ['전역 기본값: 아무것도 지정하지 않았을 때의 값', '시스템 규칙: 이 탭에서 지정한 값과 병합 방식', '적용값: 실제로 다음 RUN에 쓰일 최종 값',
        '출처: 적용값이 어디서 왔는지 (기본값·시스템 규칙·소스 단위·기본 정보·메뉴 출처 …)'],
      '언어 수준·소스 문자셋은 기본 정보 탭 값이, 메뉴 항목은 메뉴 출처 탭 값이 우선합니다. 메뉴 그룹은 여기서 고치지 않습니다.',
    ]);
    sec('3. 병합 방식 (목록형 값만 선택)', [
      ['추가: 전역 기본값 목록에 내 값을 더합니다. 대부분 이것을 쓰세요 (예: 제외 폴더에 localenv 추가).',
        '대체: 전역 기본값을 버리고 내 값만 씁니다. 기본값 중 일부를 빼고 싶을 때만 쓰세요. 기본값에서 필요한 항목도 다시 적어야 합니다.',
        '하나의 값(문자·숫자·예/아니오)은 항상 대체입니다.'],
    ]);
    sec('4. 값 형식', [
      ['TEXT: 문자 하나 (선택지가 있으면 목록에서 고름)', 'NUMBER: 0 이상의 정수', 'BOOL: 예 / 아니오',
        'LIST: 한 줄에 하나씩 (glob 패턴은 ** = 모든 하위 폴더, * = 이름 일부)',
        'MAP: JSON 객체  {"키": "값"}', 'MAP_LIST: JSON 객체, 값이 목록  {"L": ["List", "AllList"]}',
        'JSON_LIST: JSON 객체의 배열  [{"name": "fn_ajax", "url-arg": 0}]'],
    ]);
    sec('5. 언제 반영되나', [
      '저장한 규칙은 다음 RUN부터 적용됩니다. 이미 끝난 RUN은 그대로이며, RUN마다 그때 쓴 설정이 기록됩니다 ([기준 RUN] 탭의 [보기]·설정 비교).',
      '바꾸기 전에 [자동 탐지] 탭의 제안을 먼저 보세요. 소스를 훑어 제외 폴더·문자셋·URL 확장자 등을 제안합니다.',
      '메모에 왜 이 값을 넣었는지 적어 두면 [변경 이력]에 남습니다. 잠시 끄려면 "사용 안 함 (보관만)", 지우려면 [초기화]를 쓰세요.',
    ]);
    sec('6. 증상별로 볼 규칙', []);
    const sym = el('table', 'sy-grid');
    const hr = el('tr');
    ['분석 결과에서 보이는 증상', '확인할 규칙'].forEach((x) => hr.appendChild(el('th', null, x)));
    sym.appendChild(hr);
    [
      ['같은 클래스·화면이 두 번씩 나옴', '제외 폴더 (source.exclude-dirs)'],
      ['한글 주석·메뉴명이 깨짐', '소스 문자셋 (기본 정보 탭 우선) / charset-fallback'],
      ['파싱 실패 파일이 많음', 'Java 언어 수준 (language-level)'],
      ['진입점(Controller 메서드) 수가 예상보다 적음', '사내 진입점 어노테이션 (entry.custom-annotations)'],
      ['흐름에 로그·유틸 호출이 너무 많음', '흐름 제외 패턴 (flow.exclude-patterns)'],
      ['흐름이 중간에 끊김', '흐름 최대 깊이·최대 단계 (flow.*)'],
      ['흐름에 SQL 단계가 없음', 'MyBatis Mapper XML 패턴 (sql.mapper-patterns)'],
      ['화면 → 서버 호출(Ajax)이 적게 잡힘', 'Ajax·팝업 공통 래퍼, URL 확장자, 컨텍스트 경로 표현식'],
      ['컨트롤러 → JSP 연결이 비어 있음', '뷰 prefix·suffix, 공통 컨트롤러 뷰 이름 규칙 (view-conventions)'],
      ['공통 화면이 메뉴 화면(SCR)으로 분류됨', '공통 화면 경로 (frontend.common-paths)'],
      ['헤더·좌측메뉴 조각이 업무 화면으로 잡힘', '레이아웃 파일 패턴 (frontend.jsp.layout-patterns)'],
      ['샘플·개발용 화면이 섞임', '개발용 화면 폴더 (screen-group.dev-paths)'],
    ].forEach((r) => {
      const tr = el('tr');
      r.forEach((x) => tr.appendChild(el('td', null, x)));
      sym.appendChild(tr);
    });
    box.appendChild(sym);
    sec('7. 규칙별 설명', []);
    const groups = [];
    for (const r of rules) if (!groups.includes(r.group)) groups.push(r.group);
    for (const g of groups) {
      box.appendChild(el('h4', null, RULE_GROUP[g] || g));
      const t = el('table', 'sy-grid');
      const h = el('tr');
      ['항목', '설명', '형식 · 병합', '전역 기본값'].forEach((x) => h.appendChild(el('th', null, x)));
      t.appendChild(h);
      for (const r of rules.filter((x) => x.group === g)) {
        const tr = el('tr');
        const n = el('td');
        n.append(el('b', null, r.label), el('div', 'muted path', r.key));
        tr.appendChild(n);
        const help = el('td');
        help.appendChild(document.createTextNode(r.help || ''));
        if (r.example) help.appendChild(el('div', 'muted path', '예: ' + r.example));
        tr.appendChild(help);
        tr.appendChild(el('td', 'nw', r.type + (r.mergeSelectable ? ' · 기본 ' + (r.merge === 'APPEND' ? '추가' : '대체') : '')));
        tr.appendChild(el('td', 'path', short(r.defaultValue)));
        t.appendChild(tr);
      }
      box.appendChild(t);
    }
    Tg.dialog('분석 규칙 작성 가이드', box, [['닫기', true]], null, true);
  }

  function ruleEditor(r, value) {
    const t = r.type;
    if (t === 'BOOL') return select([['true', '예 (true)'], ['false', '아니오 (false)']], String(value === true));
    if (t === 'TEXT' && r.choices) return select(r.choices.map((c) => [c, c]), value == null ? r.choices[0] : value);
    if (t === 'TEXT' || t === 'NUMBER') return input(t === 'NUMBER' ? 'number' : 'text', value == null ? '' : value, { maxLength: 500 });
    if (t === 'LIST') return input('textarea', (value || []).join('\n'), { rows: 6, placeholder: '한 줄에 하나' });
    return input('textarea', value == null ? '' : JSON.stringify(value, null, 2), { rows: 10 });
  }

  function editorValue(r, ed) {
    const t = r.type;
    if (t === 'BOOL') return ed.value === 'true';
    if (t === 'NUMBER') {
      if (!/^\d+$/.test(ed.value.trim())) throw new Error('0 이상의 정수를 입력하세요');
      return Number(ed.value.trim());
    }
    if (t === 'TEXT') return ed.value.trim();
    if (t === 'LIST') return ed.value.split('\n').map((x) => x.trim()).filter(Boolean);
    try {
      return JSON.parse(ed.value);
    } catch (e) {
      throw new Error('JSON 형식이 아닙니다: ' + e.message);
    }
  }

  let ruleSaved = null;

  const PREVIEW_RULES = ['entry.interfaces', 'entry.annotation-types', 'external.calls', 'target.common-min-callers'];

  /** What the value being edited would match in the latest backend RUN; nothing is saved. */
  async function previewRule(r, ed, out) {
    out.textContent = '';
    try {
      const d = await Api.post('/api/v1/systems/' + enc(current.systemCode) + '/test-targets/rule-preview', { key: r.key, value: editorValue(r, ed) });
      out.appendChild(el('p', 'muted', '백엔드 RUN #' + d.runId + ' 기준, 이 값만 적용했을 때 (저장하지 않음)'));
      const ul = el('ul');
      ul.dataset.testid = 'sy-rule-preview-list';
      for (const m of d.matches) {
        const li = el('li', null, m.label + ' : ' + m.count + '건');
        if (m.count) li.appendChild(el('div', 'muted path', m.examples.join(', ') + (m.count > m.examples.length ? ' …' : '')));
        ul.appendChild(li);
      }
      out.appendChild(ul);
    } catch (e) {
      out.appendChild(el('p', 'sy-msg err', e.message));
    }
  }

  async function editRule(r) {
    ruleSaved = null;
    if (!Tg.needUser()) return;
    const cur = r.rule;
    const box = el('div', 'sy-dlg');
    const ed = ruleEditor(r, cur ? cur.value : (r.type === 'LIST' || r.type === 'MAP' ? null : r.defaultValue));
    ed.dataset.testid = 'sy-rule-value';
    const mode = select([['APPEND', '추가 (전역 기본값에 더함)'], ['REPLACE', '대체 (전역 기본값 대신)']], cur ? cur.mergeMode : r.merge);
    mode.disabled = !r.mergeSelectable;
    const memo = input('text', cur ? cur.memo || '' : '', { maxLength: 500, placeholder: '왜 이 값인지 (이력에 남음)' });
    const use = select([['Y', '사용'], ['N', '사용 안 함 (보관만)']], cur ? cur.useYn : 'Y');
    const vf = field('값 (' + r.type + ')', ed);
    vf.classList.add('full');
    const def = el('p', 'muted full', '전역 기본값: ' + short(r.defaultValue) + (r.example ? ' · 예: ' + r.example : ''));
    const err = el('p', 'sy-msg err full');
    box.append(el('p', 'full', r.label + ' (' + r.key + ')'));
    if (r.help) box.appendChild(el('p', 'muted full sy-help', r.help));
    const seen = el('div', 'full');
    if (PREVIEW_RULES.includes(r.key)) vf.appendChild(button('해당 건수 미리 보기', 'btn-sm btn-sec', () => previewRule(r, ed, seen), 'sy-rule-preview'));
    box.append(vf, seen, def, field('병합 방식', mode), field('사용', use), field('메모', memo), err);
    const ok = await Tg.dialog('분석 규칙', box, [['저장', true, 'sy-rule-save'], ['취소', false]], async () => {
      try {
        const res = await Api.put('/api/v1/systems/' + enc(current.systemCode) + '/rules/' + enc(r.key),
          { value: editorValue(r, ed), mergeMode: mode.value, memo: memo.value.trim() || null, useYn: use.value });
        ruleSaved = res.message;
        return true;
      } catch (e) {
        err.textContent = e.message;
        return false;
      }
    }, true);
    if (ok) {
      render();
      if (ruleSaved) Tg.info("분석 규칙", ruleSaved);
    }
  }

  async function resetRule(r) {
    if (!Tg.needUser()) return;
    const ok = await Tg.dialog('규칙 초기화', el('p', null, (r.label || r.key) + ' 시스템 규칙을 지우고 전역 기본값으로 돌립니다 (다음 RUN부터).'),
      [['초기화', true, 'sy-rule-reset-ok'], ['취소', false]]);
    if (!ok) return;
    try {
      await Api.del('/api/v1/systems/' + enc(current.systemCode) + '/rules/' + enc(r.key));
      render();
    } catch (e) {
      Tg.showError(e, '초기화 실패');
    }
  }

  async function showRuleHistory(box) {
    box.textContent = '';
    try {
      const rows = await Api.get('/api/v1/systems/' + enc(current.systemCode) + '/rules/history?size=100');
      const t = el('table', 'sy-grid');
      t.dataset.testid = 'sy-rules-hist';
      const h = el('tr');
      ['시각', '변경자', '항목', '이전', '이후', '메모'].forEach((x) => h.appendChild(el('th', null, x)));
      t.appendChild(h);
      for (const r of rows) {
        const tr = el('tr');
        [dt(r.changedAt), r.changedBy, (r.label || '') + ' ' + r.key, short(r.old), short(r.new), r.note || '']
          .forEach((v, i) => tr.appendChild(el('td', i === 3 || i === 4 ? 'path' : null, v || '')));
        t.appendChild(tr);
      }
      if (!rows.length) box.appendChild(el('p', 'muted', '변경 이력이 없습니다.'));
      else {
        const wrap = el('div', 'wb-scroll');
        wrap.appendChild(t);
        box.appendChild(wrap);
      }
    } catch (e) {
      box.appendChild(el('p', 'tg-err', e.message));
    }
  }

  async function showEffective(box) {
    box.textContent = '';
    let srcs = [];
    try {
      srcs = await Api.get('/api/v1/systems/' + enc(current.systemCode) + '/sources');
    } catch (e) {
      // the source list is optional here
    }
    const pick = select([['', '(소스 단위 없이)']].concat(srcs.map((s) => [s.sourceId, s.sourceName + ' · ' + s.sourceRole])), '');
    pick.dataset.testid = 'sy-eff-source';
    const out = el('div');
    const load = async () => {
      out.textContent = '';
      try {
        const r = await Api.get('/api/v1/systems/' + enc(current.systemCode) + '/effective-settings' + (pick.value ? '?sourceId=' + pick.value : ''));
        out.appendChild(settingsTable(r.values, 'sy-eff'));
        out.prepend(el('p', 'muted', '해시 ' + (r.hash || '').slice(0, 12)));
      } catch (e) {
        out.appendChild(el('p', 'tg-err', e.message));
      }
    };
    pick.addEventListener('change', load);
    box.append(field('소스 단위', pick), out);
    load();
  }

  function settingsTable(values, testid) {
    const t = el('table', 'sy-grid');
    t.dataset.testid = testid;
    const h = el('tr');
    ['항목', '값', '출처', '비고'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const v of values || []) {
      const tr = el('tr');
      const name = el('td');
      name.append(el('b', null, v.label || v.key), el('div', 'muted path', v.key));
      tr.append(name, el('td', 'path', short(v.value)), el('td', 'nw', ORIGIN[v.origin] || v.origin || ''),
        el('td', 'muted', (v.notes || []).join(' / ')));
      t.appendChild(tr);
    }
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    return wrap;
  }

  // ================================================================== repository credentials (system_info_manager 5.6)

  async function renderSecrets(box) {
    const code = current.systemCode;
    box.appendChild(el('h3', null, '저장소 인증 정보'));
    box.appendChild(el('p', 'muted', 'Git·SVN 소스 단위가 이 시스템 전용 계정으로 받도록 합니다 (없으면 전역 설정 사용). 값은 암호화되어 저장되며 다시 표시되지 않습니다. '
      + 'Git은 토큰이 있으면 비밀번호보다 우선합니다.'));
    let list;
    try {
      list = await Api.get('/api/v1/systems/' + enc(code) + '/secrets');
    } catch (e) {
      box.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    const t = el('table', 'sy-grid');
    t.dataset.testid = 'sy-secrets';
    const h = el('tr');
    ['항목', '상태', '새 값', ''].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const s of list.filter((x) => !x.kind.startsWith('MENU_'))) { // the menu DB password is set on the menu source tab
      const tr = el('tr');
      const val = input(s.kind.endsWith('USERNAME') ? 'text' : 'password', '', { maxLength: 1000, autocomplete: 'off', placeholder: s.stored ? '(바꿀 때만 입력)' : '' });
      val.dataset.testid = 'sy-secret-' + s.kind;
      const st = el('td', s.stored ? 'sy-msg ok' : 'muted', s.stored ? '저장됨' + (s.updatedAt ? ' · ' + dt(s.updatedAt) : '') + (s.updatedBy ? ' · ' + s.updatedBy : '') : '없음');
      const vtd = el('td');
      vtd.appendChild(val);
      const acts = el('td', 'acts');
      const put = async (value) => {
        if (!Tg.needUser()) return;
        try {
          await Api.put('/api/v1/systems/' + enc(code) + '/secrets/' + s.kind, { value });
          box.textContent = '';
          renderSecrets(box);
        } catch (e) {
          st.className = 'sy-msg err';
          st.textContent = e.message;
        }
      };
      acts.appendChild(button('저장', 'btn-sm', () => (val.value ? put(val.value) : null), 'sy-secret-save-' + s.kind));
      if (s.stored) acts.append(document.createTextNode(' '), button('삭제', 'btn-sm btn-link', () => put(''), 'sy-secret-del-' + s.kind));
      tr.append(el('td', null, s.label), st, vtd, acts);
      t.appendChild(tr);
    }
    box.appendChild(t);
  }

  // ================================================================== RUN settings (system_info_manager 5.4, 화면 5-3)

  async function showRunSettings(runId) {
    const box = el('div');
    try {
      const r = await Api.get('/api/v1/runs/' + runId + '/settings');
      box.appendChild(el('p', r.snapshot ? 'muted' : 'sy-msg warn', (r.message ? '⚠ ' + r.message + ' ' : '') + '해시 ' + (r.hash || '').slice(0, 12)
        + (r.resolvedAt ? ' · 계산 ' + dt(r.resolvedAt) : '')));
      box.appendChild(settingsTable(r.values, 'sy-run-settings'));
    } catch (e) {
      box.appendChild(el('p', 'tg-err', e.message));
    }
    await Tg.dialog('RUN #' + runId + ' 분석 설정', box, [['닫기', true]], null, true);
  }

  function runCompare(runs) {
    const box = el('div');
    const label = (r) => '#' + r.runId + ' · ' + r.sourceKind + ' · ' + RUN_STATUS[r.status];
    const a = select(runs.map((r) => [r.runId, label(r)]), runs[1] ? runs[1].runId : '');
    const b = select(runs.map((r) => [r.runId, label(r)]), runs[0] ? runs[0].runId : '');
    a.dataset.testid = 'sy-diff-a';
    b.dataset.testid = 'sy-diff-b';
    const only = input('checkbox');
    only.checked = true;
    const out = el('div');
    const f = el('div', 'sy-form');
    const onlyL = el('label', 'sy-unused');
    onlyL.append(only, document.createTextNode(' 바뀐 항목만'));
    f.append(field('RUN A', a), field('RUN B', b));
    const go = async () => {
      out.textContent = '';
      if (!a.value || !b.value) return;
      try {
        const d = await Api.get('/api/v1/runs/settings-diff?a=' + a.value + '&b=' + b.value);
        out.appendChild(el('p', d.changed ? 'sy-msg warn' : 'sy-msg ok', '설정 ' + d.total + '항목 중 ' + d.changed + '항목이 다릅니다'
          + (d.a && d.b ? ' (A 해시 ' + String(d.a.hash || '').slice(0, 8) + ' / B ' + String(d.b.hash || '').slice(0, 8) + ')' : '')));
        const t = el('table', 'sy-grid');
        t.dataset.testid = 'sy-diff';
        const h = el('tr');
        ['항목', 'RUN A', 'RUN B', '출처 A / B'].forEach((x) => h.appendChild(el('th', null, x)));
        t.appendChild(h);
        for (const r of d.rows.filter((x) => x.changed || !only.checked)) {
          const tr = el('tr', r.changed ? null : 'off');
          const name = el('td');
          name.append(el('b', null, (r.changed ? '● ' : '') + (r.label || r.key)), el('div', 'muted path', r.key));
          tr.append(name, el('td', 'path', short(r.a)), el('td', 'path', short(r.b)),
            el('td', 'nw', (ORIGIN[r.originA] || r.originA || '') + ' / ' + (ORIGIN[r.originB] || r.originB || '')));
          t.appendChild(tr);
        }
        const wrap = el('div', 'wb-scroll');
        wrap.appendChild(t);
        out.appendChild(wrap);
      } catch (e) {
        out.appendChild(el('p', 'tg-err', e.message));
      }
    };
    const acts = el('div', 'wb-actions');
    acts.append(button('설정 비교', 'btn-sec', go, 'sy-diff-go'), onlyL);
    only.addEventListener('change', go);
    box.append(f, acts, out);
    return box;
  }

  // ================================================================== init

  // ================================================================== risk table workbook

  const RISK = { H: '높음', M: '보통', L: '낮음' };
  let riskSaid = null; // what the drawing after an application tells

  /** A table with a heading row; cells are texts or elements. */
  function grid(heads, rows, testid) {
    const t = el('table', 'sy-grid');
    if (testid) t.dataset.testid = testid;
    const h = el('tr');
    heads.forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const r of rows) {
      const tr = el('tr');
      for (const c of r) {
        const td = el('td', null, c instanceof Node ? null : String(c === null || c === undefined || c === '' ? '-' : c));
        if (c instanceof Node) td.appendChild(c);
        tr.appendChild(td);
      }
      t.appendChild(tr);
    }
    const wrap = el('div', 'wb-scroll');
    wrap.appendChild(t);
    return wrap;
  }

  /** Saves what the address gives (see saveBlob); an error is shown instead of being saved. */
  async function saveFile(path, name) {
    const res = await fetch(Api.base + path, { credentials: 'include' });
    if (!res.ok) {
      const p = await res.json().catch(() => null);
      throw new Error((p && (p.detail || p.title)) || 'HTTP ' + res.status);
    }
    return saveBlob(await res.blob(), name);
  }

  const countText = (c) => ['H', 'M', 'L'].map((l) => l + ' ' + (c && c[l] || 0)).join(' · ');

  async function renderRiskSheet(body) {
    const code = current.systemCode;
    const url = '/api/v1/systems/' + enc(code) + '/risk-sheet';
    body.appendChild(el('p', 'wb-desc', '이 시스템의 리스크 계산에 쓰는 가중치, 등급 기준, 거래별 영향도를 엑셀 문서로 관리합니다. 값은 엑셀에서 고치고, 적용하면 리스크를 다시 계산합니다. '
      + '적용한 문서가 없으면 공통 기준과 분석이 제안한 영향도를 씁니다.'));
    let d;
    try {
      d = await Api.get(url);
    } catch (e) {
      body.appendChild(el('p', 'tg-err', e.message));
      return;
    }
    if (current.systemCode !== code || tab !== 'risk') return;

    const s = d.status;
    const a = s.state === 'APPLIED' ? s : s.applied;
    const state = el('p', 'sy-msg ' + (s.state === 'APPLIED' ? 'ok' : d.exists || s.message ? 'warn' : 'muted'),
      s.state === 'APPLIED' ? '적용 중: ' + s.document + ' (' + s.modifiedAt + ' 저장) · 영향도 평가 ' + s.ratings + '건'
        : s.message ? '문서를 적용하지 못해 마지막으로 적용한 값을 쓰고 있습니다' + (a ? ' (' + a.modifiedAt + ' 저장본)' : '') + '. ' + s.message
          : d.exists ? '문서를 아직 읽지 않았습니다. 30초 안에 읽습니다.' : '적용한 문서가 없어 공통 기준을 쓰고 있습니다. [기초 문서 생성]으로 시작하세요.');
    state.dataset.testid = 'sy-risk-state';
    body.appendChild(state);
    if (d.exists) body.appendChild(el('p', 'muted path', '서버의 문서: ' + d.path));
    if (s.warnings && s.warnings.length) body.appendChild(el('p', 'sy-msg warn', '적용하지 못한 거래: ' + s.warnings.join(' / ')));

    const out = el('p', 'sy-msg');
    out.setAttribute('aria-live', 'polite');
    if (riskSaid === code) msg(out, 'ok', '새 기준표를 저장했습니다. 적용 결과는 위 상태와 아래 적용 이력에 나옵니다.');
    riskSaid = null;
    const attempt = async (text, fn) => {
      msg(out, 'muted', text);
      try {
        msg(out, 'ok', await fn() || '');
      } catch (e) {
        msg(out, 'err', e.message);
      }
    };

    body.appendChild(el('h3', null, '기초 문서 생성'));
    body.appendChild(el('p', 'muted', d.beRunId ? '최근 분석(RUN ' + d.beRunId + ')의 거래를 평가할 수 있게 엑셀로 내려받습니다. 전부 채우지 않아도 되며, 비워 둔 거래에는 분석이 제안한 영향도를 씁니다. 지금까지 적은 평가와 가중치는 그대로 담기고, 적용 중인 문서는 바뀌지 않습니다.'
      : '리스크를 산정한 분석이 없습니다. 분석 결과를 온톨로지에 적재하면 만들 수 있습니다 (온톨로지 조회 › 적재 이력).'));
    const scope = select([['ALL', '전체 거래'], ['SOME', '일부만 고르기']], 'ALL');
    scope.dataset.testid = 'sy-risk-scope';
    const size = input('number', 30, { min: 5, max: 200 });
    size.dataset.testid = 'sy-risk-size';
    const sizeField = field('거래 수 (이미 평가한 거래 포함)', size);
    const sized = () => { sizeField.style.display = scope.value === 'ALL' ? 'none' : ''; };
    scope.addEventListener('change', sized);
    sized();
    const make = button('기초 문서 생성', null, () => attempt('만드는 중…', async () => {
      const saved = await saveFile(url + '/draft.xlsx' + (scope.value === 'ALL' ? '' : '?size=' + enc(size.value)), '리스크기준표_' + code + '_기초문서.xlsx');
      return saved ? saved + ' 노란 칸을 채운 뒤 [엑셀 적용]으로 올리세요.' : '저장을 취소했습니다.';
    }), 'sy-risk-draft');
    make.disabled = !d.beRunId;
    const bar = el('div', 'wb-actions');
    bar.append(field('담을 거래', scope), sizeField, make);
    body.appendChild(bar);

    body.appendChild(el('h3', null, '엑셀 적용 · 내보내기'));
    if (!d.decisionsEnabled) body.appendChild(el('p', 'sy-msg warn', '이 서버는 확정·승인 기능이 꺼져 있어 적용할 수 없습니다 (ONTOLOGY_DECISIONS_ENABLED).'));
    const file = input('file', null, { accept: '.xlsx' });
    file.dataset.testid = 'sy-risk-file';
    const put = button('엑셀 적용', null, () => attempt('바뀔 내용을 확인하는 중…', async () => {
      const f = file.files[0];
      if (!f) throw new Error('엑셀 문서를 고르세요');
      if (!Tg.needUser()) return '';
      const form = () => {
        const fd = new FormData();
        fd.append('file', f);
        return fd;
      };
      const p = await Api.upload(url + '/preview', form());
      if (!await Tg.dialog('기준표 적용', riskPreview(p, d.exists), [['취소', false], ['적용', true, 'sy-risk-apply']], null, true)) return '적용하지 않았습니다.';
      msg(out, 'muted', '적용하고 리스크를 다시 계산하는 중…');
      const r = await Api.upload(url, form());
      if (current.systemCode === code && tab === 'risk') {
        riskSaid = code;
        render();
      }
      if (r.status.state !== 'APPLIED') Tg.info('문서는 바꿨지만 아직 적용되지 않았습니다', r.status.message || '잠시 뒤 다시 확인하세요');
      return '적용했습니다.';
    }), 'sy-risk-put');
    put.disabled = !d.decisionsEnabled;
    const get = button('엑셀 내보내기', 'btn-sec', () => attempt('내려받는 중…', async () => {
      return await saveFile(url + '/document.xlsx', d.path.split(/[\\/]/).pop()) || '저장을 취소했습니다.';
    }), 'sy-risk-export');
    get.disabled = !d.exists;
    const bar2 = el('div', 'wb-actions');
    bar2.append(field('기준표 엑셀 (.xlsx)', file), put, get);
    body.append(bar2, out);

    body.appendChild(el('h3', null, '지금 쓰는 기준' + (d.own ? ' (이 시스템 전용)' : d.exists ? ' (공통 기준과 같음)' : ' (공통 기준)')));
    const p = d.policy;
    body.appendChild(grid(['기능 복잡도 항목', '1점 (이상)', '2점 (이상)', '3점 (이상)', '가중치'], p.items.map((i) => [i.label, ...i.from, i.weight]), 'sy-risk-items'));
    body.appendChild(el('p', 'muted', '복잡도 점수 ' + p.high + '점 이상은 높음, ' + p.medium + '점 이상은 보통, 그 아래는 낮음입니다.'));
    body.appendChild(grid(['영향도 \\ 발생 가능성', '높음', '보통', '낮음'], ['H', 'M', 'L'].map((l) => [RISK[l], ...p.table[l]]), 'sy-risk-table'));
    if (d.beRunId) body.appendChild(el('p', 'muted', '최근 분석(RUN ' + d.beRunId + ')의 최종 리스크: ' + countText(d.counts)));

    body.appendChild(el('h3', null, '거래별 영향도 평가 ' + d.ratings.length + '건'));
    if (d.ratings.length) {
      body.appendChild(grid(['번호', '거래', '영향도', '시스템 제안', '판단 이유', '발생 가능성', '최종 리스크'], d.ratings.map((r) => {
        const n = el('div');
        const c = el('div', 'muted path', r.call);
        c.style.cssText = 'white-space:normal;overflow-wrap:anywhere';
        n.append(el('b', null, r.name || '-'), c);
        const why = el('div', null, r.reason || '-');
        c.style.minWidth = '12em';
        why.style.minWidth = '9em';
        return [r.no, n, RISK[r.level], r.proposed ? RISK[r.proposed] : '흐름 없음', why, r.likelihood ? RISK[r.likelihood] : '-', r.risk];
      }), 'sy-risk-ratings'));
    } else body.appendChild(el('p', 'muted', '평가한 거래가 없습니다.'));

    body.appendChild(el('h3', null, '적용 이력'));
    if (d.history.length) {
      body.appendChild(grid(['일시', '적용한 사람', '바뀐 내용', '최종 리스크 (이전 → 이후)'], d.history.map((h) => {
        const c = h.changes || [];
        const x = el('details');
        x.append(el('summary', null, c.length + '건'), ...c.map((t) => el('div', null, t)));
        return [h.at, h.by, x, countText(h.before) + ' → ' + countText(h.after)];
      }), 'sy-risk-history'));
    } else body.appendChild(el('p', 'muted', '아직 없습니다.'));
  }

  /** What the chosen workbook would change, before it is put in force. */
  function riskPreview(p, replaces) {
    const b = el('div');
    b.dataset.testid = 'sy-risk-preview';
    if (!p.policyChanges.length && !p.reasonsChanged) b.appendChild(el('p', null, '지금 적용 중인 값과 같습니다. 문서만 바뀌고 리스크는 그대로입니다.'));
    b.appendChild(el('p', null, '영향도 평가 ' + p.ratings + '건' + (p.beRunId ? ' · 최종 리스크 ' + countText(p.before) + ' → ' + countText(p.after) : ' · 리스크를 산정한 분석이 없어 적재한 뒤에 적용됩니다')));
    b.appendChild(el('h4', null, '기준 변경'));
    b.appendChild(el('p', null, p.policyChanges.join(', ') || '없음'));
    if (p.warnings.length) {
      b.appendChild(el('h4', null, '적용하지 못하는 거래'));
      p.warnings.forEach((w) => b.appendChild(el('p', 'sy-msg warn', w)));
    }
    b.appendChild(el('h4', null, '영향도나 리스크가 바뀌는 흐름 ' + p.changedFlows + '개'));
    if (p.flows.length) {
      const to = (x, y) => (x === y ? x : x + ' → ' + y);
      b.appendChild(grid(['흐름', '영향도', '최종 리스크'], p.flows.map((f) => [f.name, to(f.impactFrom, f.impactTo), to(f.riskFrom, f.riskTo)])));
      if (p.changedFlows > p.flows.length) b.appendChild(el('p', 'muted', '앞의 ' + p.flows.length + '개만 보입니다.'));
    }
    if (replaces) b.appendChild(el('p', 'muted', '지금 문서는 서버에 백업한 뒤 바꿉니다.'));
    return b;
  }

  function init() {
    $('sy-user').textContent = Api.user() ? '사용자: ' + Api.user() : '사용자 ID 미설정 (변경 작업 시 입력)';
    $('sy-search').addEventListener('input', drawList);
    $('sy-unused').addEventListener('change', () => loadList());
    $('sy-new').addEventListener('click', () => {
      current = {};
      tab = 'basic';
      drawList();
      render();
    });
    loadList();
  }

  init();
})();
