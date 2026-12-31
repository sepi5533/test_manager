/**
 * Test Manager home: test environments = the servers a test runs against (step5 5.1). Per project; production and
 * Test Manager's own addresses are refused by the server. Secrets are write-only. Server text is shown as text only.
 */
(() => {
  const $ = (id) => document.getElementById(id);
  if (!$('settings-test-env')) return;

  const enc = encodeURIComponent;
  let envs = [];
  let blocked = [];
  let editing = null; // env being edited, or {} for a new one

  function result(ok, text, steps) {
    const box = $('set-env-result');
    box.textContent = text;
    box.className = 'set-result ' + (ok ? 'ok' : 'fail');
    if (steps && steps.length) {
      const ul = document.createElement('ul');
      ul.className = 'env-steps';
      steps.forEach((s) => {
        const li = document.createElement('li');
        const b = document.createElement('b');
        b.className = s.result;
        b.textContent = s.label + ' ' + s.result;
        li.appendChild(b);
        li.appendChild(document.createTextNode(' — ' + s.message + (s.elapsedMs ? ' (' + s.elapsedMs + 'ms)' : '')));
        ul.appendChild(li);
      });
      box.appendChild(ul);
    }
  }

  async function busy(btn, fn) {
    btn.disabled = true;
    try {
      await fn();
    } finally {
      btn.disabled = false;
    }
  }

  const project = () => $('set-env-project').value;

  async function loadProjects() {
    const sel = $('set-env-project');
    let codes = [];
    try {
      const page = await Api.get('/api/v1/runs?size=200');
      codes = [...new Set((page.content || []).map((r) => r.projectCode).filter(Boolean))].sort();
    } catch (e) {
      /* the list stays empty */
    }
    const saved = localStorage.getItem('TM_PROJECT');
    if (saved && !codes.includes(saved)) codes.unshift(saved);
    sel.textContent = '';
    codes.forEach((c) => sel.appendChild(new Option(c, c)));
    if (saved) sel.value = saved;
    if (!codes.length) {
      result(false, '분석한 프로젝트가 없습니다. 먼저 분석 작업을 실행하세요.');
      $('set-env-new').disabled = true;
      return;
    }
    await loadEnvs();
  }

  async function loadEnvs(selectId) {
    const list = $('set-env-list');
    list.textContent = '';
    if (!project()) return;
    try {
      const r = await Api.get('/api/v1/projects/' + enc(project()) + '/test-envs');
      envs = r.envs || [];
      blocked = r.blockedAddresses || [];
    } catch (e) {
      result(false, '환경 목록 조회 실패: ' + e.message);
      return;
    }
    if (!envs.length) {
      const p = document.createElement('p');
      p.className = 'muted';
      p.textContent = '등록된 테스트 실행 환경이 없습니다. [새 환경]으로 대상 서버를 등록하세요.';
      list.appendChild(p);
    }
    envs.forEach((e) => {
      const b = document.createElement('button');
      b.type = 'button';
      b.className = 'env-item' + (editing && editing.envId === e.envId ? ' on' : '');
      b.dataset.testid = 'env-item-' + e.envId;
      const name = document.createElement('span');
      const kind = document.createElement('span');
      kind.className = 'env-tag';
      kind.textContent = e.envKind;
      name.appendChild(kind);
      name.appendChild(document.createTextNode(e.envName + '  ' + e.baseUrl));
      const st = document.createElement('span');
      st.className = 'env-tag' + (e.lastCheckOk === 'Y' ? ' ok' : e.lastCheckOk === 'N' ? ' fail' : '');
      st.textContent = e.lastCheckOk === 'Y' ? '점검 정상' : e.lastCheckOk === 'N' ? '점검 실패' : '점검 전';
      const sub = document.createElement('span');
      sub.className = 'env-sub-line';
      sub.textContent = '로그인 ' + authLabel(e) + ' · 검증 DB ' + dbLabel(e)
        + (e.defaultSchema ? ' · 스키마 ' + e.defaultSchema : '') + ' · 정리 ' + e.cleanupLevel
        + (e.lastCheckMsg ? ' · ' + e.lastCheckMsg : '');
      b.append(name, st, sub);
      b.addEventListener('click', () => edit(e));
      list.appendChild(b);
    });
    if (selectId) {
      const e = envs.find((x) => x.envId === selectId);
      if (e) edit(e);
    }
  }

  const authLabel = (e) => ({ NONE: '없음', FORM: '화면(' + ((e.auth && e.auth.loginId) || '?') + ')', COOKIE: '쿠키', HEADER: '헤더' })[e.authKind] || e.authKind;
  const dbLabel = (e) => ({ GLOBAL: '홈 설정', OWN: '전용', NONE: '없음' })[e.dbMode] || e.dbMode;

  function secretState(id, set) {
    $(id).textContent = set ? '저장됨 — 바꿀 때만 입력하세요' : '없음';
  }

  function edit(e) {
    editing = e || {};
    const n = !editing.envId;
    const a = editing.auth || {};
    $('set-env-form').hidden = false;
    $('set-env-form-title').textContent = n ? '새 환경 — ' + project() : '환경 수정 — ' + editing.envName + ' (#' + editing.envId + ')';
    $('set-env-name').value = editing.envName || '';
    $('set-env-kind').value = editing.envKind || 'DEV';
    $('set-env-base-url').value = editing.baseUrl || '';
    $('set-env-health').value = editing.healthPath || '';
    $('set-env-hosts').value = editing.allowedHosts || '';
    $('set-env-auth-kind').value = editing.authKind || 'NONE';
    $('set-env-login-url').value = a.loginUrl || '';
    $('set-env-id-field').value = a.idField || '';
    $('set-env-body-type').value = a.bodyType || 'FORM';
    $('set-env-csrf-url').value = a.csrfUrl || '';
    $('set-env-pw-field').value = a.pwField || '';
    $('set-env-pw-transform').value = a.pwTransform || 'NONE';
    $('set-env-login-id').value = a.loginId || '';
    $('set-env-header-name').value = a.headerName || a.cookieName || '';
    $('set-env-success').value = a.successText || '';
    $('set-env-fail').value = a.failText || '';
    $('set-env-db-mode').value = editing.dbMode || 'GLOBAL';
    $('set-env-db-url').value = editing.dbUrl || '';
    $('set-env-db-user').value = editing.dbUsername || '';
    $('set-env-schema').value = editing.defaultSchema || '';
    $('set-env-errors').value = editing.errorPatterns || '';
    $('set-env-vars').value = editing.vars && Object.keys(editing.vars).length ? JSON.stringify(editing.vars) : '';
    $('set-env-parallel').value = editing.maxParallel || 1;
    $('set-env-timeout').value = editing.requestTimeoutSec || 30;
    $('set-env-cleanup').value = editing.cleanupLevel || 'L1';
    $('set-env-desc').value = editing.description || '';
    $('set-env-not-prod').checked = false;
    ['set-env-login-pw', 'set-env-auth-secret', 'set-env-db-pw'].forEach((id) => { $(id).value = ''; });
    ['set-env-login-pw-clear', 'set-env-auth-secret-clear', 'set-env-db-pw-clear'].forEach((id) => { $(id).checked = false; });
    secretState('set-env-login-pw-state', editing.loginPasswordSet);
    secretState('set-env-auth-secret-state', editing.authValueSet);
    secretState('set-env-db-pw-state', editing.dbPasswordSet);
    $('set-env-check').disabled = n;
    $('set-env-delete').hidden = n;
    $('set-env-blocked').textContent = blocked.length ? '등록 불가: ' + blocked.map((b) => b.label).join(', ') : '';
    $('set-env-not-prod').closest('label').title = n ? '' : '기준 주소를 바꿀 때 다시 확인합니다';
    sync();
    document.querySelectorAll('.env-item').forEach((x) => x.classList.toggle('on', !n && x.dataset.testid === 'env-item-' + editing.envId));
    $('set-env-name').focus();
  }

  function sync() {
    const ak = $('set-env-auth-kind').value;
    $('set-env-auth-form').hidden = ak !== 'FORM';
    $('set-env-auth-value').hidden = ak !== 'COOKIE' && ak !== 'HEADER';
    $('set-env-header-name-label').textContent = ak === 'COOKIE' ? '쿠키 이름' : '헤더 이름';
    $('set-env-db-own').hidden = $('set-env-db-mode').value !== 'OWN';
  }

  function body() {
    const ak = $('set-env-auth-kind').value;
    const auth = {
      loginUrl: $('set-env-login-url').value.trim(),
      idField: $('set-env-id-field').value.trim(),
      bodyType: ak === 'FORM' ? $('set-env-body-type').value : '',
      csrfUrl: ak === 'FORM' ? $('set-env-csrf-url').value.trim() : '',
      pwField: $('set-env-pw-field').value.trim(),
      pwTransform: ak === 'FORM' ? $('set-env-pw-transform').value : '',
      loginId: $('set-env-login-id').value.trim(),
      successText: $('set-env-success').value.trim(),
      failText: $('set-env-fail').value.trim(),
      headerName: ak === 'HEADER' ? $('set-env-header-name').value.trim() : '',
      cookieName: ak === 'COOKIE' ? $('set-env-header-name').value.trim() : '',
    };
    const b = {
      envName: $('set-env-name').value.trim(),
      envKind: $('set-env-kind').value,
      baseUrl: $('set-env-base-url').value.trim(),
      healthPath: $('set-env-health').value.trim(),
      allowedHosts: $('set-env-hosts').value.trim(),
      authKind: ak,
      auth,
      dbMode: $('set-env-db-mode').value,
      dbUrl: $('set-env-db-url').value.trim(),
      dbUsername: $('set-env-db-user').value.trim(),
      defaultSchema: $('set-env-schema').value.trim(),
      errorPatterns: $('set-env-errors').value.trim(),
      vars: $('set-env-vars').value.trim(),
      maxParallel: $('set-env-parallel').value,
      requestTimeoutSec: $('set-env-timeout').value,
      cleanupLevel: $('set-env-cleanup').value,
      description: $('set-env-desc').value.trim(),
      notProdConfirmed: $('set-env-not-prod').checked,
    };
    const secret = (field, input, clear) => {
      if ($(clear).checked) b['clear' + field[0].toUpperCase() + field.slice(1)] = true;
      else if ($(input).value) b[field] = $(input).value;
    };
    secret('loginPassword', 'set-env-login-pw', 'set-env-login-pw-clear');
    secret('authValue', 'set-env-auth-secret', 'set-env-auth-secret-clear');
    secret('dbPassword', 'set-env-db-pw', 'set-env-db-pw-clear');
    return b;
  }

  async function check(envId) {
    result(true, '연결 점검 중… (대상 서버 · 로그인 · 검증 DB)');
    try {
      const r = await Api.post('/api/v1/test-envs/' + envId + '/check');
      const failed = (r.steps || []).filter((s) => s.result === 'FAIL').map((s) => s.label || s.key).filter(Boolean);
      result(r.ok, r.ok ? (r.warning ? '연결 점검 완료 (확인 필요 항목 있음)' : '연결 점검 정상')
        : '연결 점검 실패' + (failed.length ? ' — ' + failed.join(', ') + ' 항목을 확인하세요' : ' — 대상 서버가 기동되어 있는지 확인하세요'), r.steps);
      await loadEnvs();
    } catch (e) {
      result(false, '연결 점검 실패: ' + e.message);
    }
  }

  $('set-env-project').addEventListener('change', () => {
    localStorage.setItem('TM_PROJECT', project());
    $('set-env-form').hidden = true;
    editing = null;
    loadEnvs();
  });
  $('set-env-new').addEventListener('click', () => edit(null));
  $('set-env-auth-kind').addEventListener('change', sync);
  $('set-env-db-mode').addEventListener('change', sync);
  $('set-env-cancel').addEventListener('click', () => {
    $('set-env-form').hidden = true;
    editing = null;
    document.querySelectorAll('.env-item.on').forEach((x) => x.classList.remove('on'));
  });

  $('set-env-save').addEventListener('click', (ev) => busy(ev.target, async () => {
    if (!Api.ensureUser()) return;
    const b = body();
    const isNew = !editing.envId;
    if ((isNew || b.baseUrl !== editing.baseUrl) && !b.notProdConfirmed) {
      result(false, "'운영 아님 확인'에 체크해야 " + (isNew ? '등록' : '기준 주소를 변경') + '할 수 있습니다.');
      $('set-env-not-prod').focus();
      return;
    }
    try {
      const saved = isNew
        ? await Api.post('/api/v1/projects/' + enc(project()) + '/test-envs', b)
        : await Api.put('/api/v1/test-envs/' + editing.envId, b);
      result(true, '저장했습니다 — ' + saved.envName + ' (' + saved.baseUrl + '). [연결 점검]으로 대상 서버를 확인하세요.');
      await loadEnvs(saved.envId);
    } catch (e) {
      result(false, '저장 실패: ' + e.message);
    }
  }));

  $('set-env-pw').addEventListener('click', (ev) => busy(ev.target, async () => {
    try {
      const r = await Api.get('/api/v1/exec/playwright-check');
      result(!!r.ok, r.ok
        ? '브라우저 실행기 정상 — ' + (r.browser || 'chromium') + ' · node ' + (r.node || '-') + ' · ' + (r.headless ? '화면 없이(headless)' : '화면 표시')
          + ' · 규칙 자동 판정 ' + (r.uiRuleAutoConfirm ? '켜짐' : '꺼짐') + ' (' + (r.runnerDir || '') + ')'
        : '브라우저 실행기 사용 불가 — ' + (r.message || '') + ' · runner 폴더에서 npm install 과 npx playwright install chromium 을 실행하세요. 미설치 시 화면 단계는 HTTP 요청으로 대체 실행됩니다.');
    } catch (e) {
      result(false, '점검 실패: ' + e.message);
    }
  }));

  $('set-env-check').addEventListener('click', (ev) => busy(ev.target, async () => {
    if (editing && editing.envId) await check(editing.envId);
  }));

  $('set-env-delete').addEventListener('click', (ev) => busy(ev.target, async () => {
    if (!editing || !editing.envId) return;
    if (!confirm("테스트 환경 '" + editing.envName + "' 을(를) 삭제합니다. 이 환경을 선택한 시나리오·TC의 실행 방법에서는 환경 선택이 해제됩니다. 계속할까요?")) return;
    if (!Api.ensureUser()) return;
    try {
      const r = await Api.del('/api/v1/test-envs/' + editing.envId);
      result(true, '삭제했습니다' + (r.releasedPrefs ? ' (실행 방법 ' + r.releasedPrefs + '건의 환경 선택 해제)' : '') + '.');
      $('set-env-form').hidden = true;
      editing = null;
      await loadEnvs();
    } catch (e) {
      result(false, '삭제 실패: ' + e.message);
    }
  }));

  loadProjects();
  // ------------------------------------------------------------------ mock mail server

  async function mail(call) {
    const state = $('set-mail-state');
    try {
      const m = await call();
      $('set-mail-toggle').textContent = m.running ? '끄기' : '켜기';
      $('set-mail-toggle').dataset.on = m.running ? 'Y' : '';
      state.textContent = m.running ? '켜짐 · 포트 ' + m.port + ' · 받은 메일 ' + m.mails.length + '건' : '꺼짐';
      const list = $('set-mail-list');
      list.textContent = '';
      m.mails.forEach((x) => {
        const li = document.createElement('li');
        li.textContent = x.receivedAt.replace('T', ' ') + ' · ' + x.to.join(', ') + ' · ' + x.subject;
        list.appendChild(li);
      });
    } catch (e) {
      state.textContent = e.message;
    }
  }
  const loadMail = () => mail(() => Api.get('/api/v1/mock-mail'));
  $('set-mail').addEventListener('toggle', () => $('set-mail').open && loadMail());
  $('set-mail-load').addEventListener('click', loadMail);
  $('set-mail-toggle').addEventListener('click', (e) => mail(() => Api.post(e.target.dataset.on ? '/api/v1/mock-mail/stop'
    : '/api/v1/mock-mail/start?port=' + encodeURIComponent($('set-mail-port').value))));
})();
