/**
 * Test Manager home: settings of the test-generation AI (internal LLM or external Claude) and of the
 * target DB used by the read-only SQL runner. Saved on the server (TB_APP_SETTING) and applied at once.
 * Secrets are write-only: the server says only whether one is stored. Server text is shown as text only.
 */
(() => {
  const $ = (id) => document.getElementById(id);
  if (!$('settings-ai')) return;

  let current = null;

  function result(id, ok, text, extra) {
    const box = $(id);
    box.textContent = text;
    box.className = 'set-result ' + (ok ? 'ok' : 'fail');
    if (extra) {
      const s = document.createElement('div');
      s.className = 'models';
      s.textContent = extra;
      box.appendChild(s);
    }
  }

  const provider = () => (document.querySelector('input[name=ai-provider]:checked') || {}).value || 'LOCAL';

  function syncProvider() {
    const claude = provider() === 'CLAUDE';
    $('set-local').disabled = claude;
    $('set-claude').disabled = !claude;
  }

  function secretState(el, set, source) {
    const label = { SETTING: '화면에서 저장한 키 사용 중', CONFIG: 'application.yml 설정 키 사용 중', ENV: 'ANTHROPIC_API_KEY 환경 변수 사용 중' };
    el.textContent = set || source === 'ENV'
      ? (label[source] || '저장됨') + ' — 바꿀 때만 입력하세요'
      : '없음 — 키를 입력하거나 ANTHROPIC_API_KEY 환경 변수 · ant auth login 을 사용하세요';
  }

  function fill(s) {
    current = s;
    const ai = s.ai;
    document.querySelectorAll('input[name=ai-provider]').forEach((r) => { r.checked = r.value === ai.provider; });
    $('set-engine').value = ai.local.engine === 'ollama' ? 'ollama' : 'openai';
    $('set-base-url').value = ai.local.baseUrl || '';
    $('set-fast-model').value = ai.local.fastModel || '';
    $('set-quality-model').value = ai.local.qualityModel || '';
    $('set-allowed-hosts').value = ai.local.allowedHosts || '';
    $('set-claude-key').value = '';
    $('set-claude-key-clear').checked = false;
    secretState($('set-claude-key-state'), ai.claude.apiKeySet, ai.claude.apiKeySource);
    $('set-claude-model').value = ai.claude.model || '';
    $('set-claude-effort').value = ai.claude.effort || 'medium';
    $('set-claude-consent').checked = ai.provider === 'CLAUDE';
    syncProvider();

    const t = s.targetDb;
    $('set-tdb-enabled').checked = !!t.enabled;
    $('set-tdb-url').value = t.url || '';
    $('set-tdb-user').value = t.username || '';
    $('set-tdb-password').value = '';
    $('set-tdb-password-clear').checked = false;
    $('set-tdb-password-state').textContent = t.passwordSet ? '저장됨 — 바꿀 때만 입력하세요' : '없음';
    $('set-tdb-timeout').value = t.queryTimeoutSeconds;
    $('set-tdb-max-rows').value = t.maxRows;
  }

  function aiBody() {
    const b = {
      provider: provider(),
      engine: $('set-engine').value,
      baseUrl: $('set-base-url').value.trim(),
      fastModel: $('set-fast-model').value.trim(),
      qualityModel: $('set-quality-model').value.trim(),
      allowedHosts: $('set-allowed-hosts').value.trim(),
      claudeModel: $('set-claude-model').value.trim(),
      claudeEffort: $('set-claude-effort').value,
      externalConsent: $('set-claude-consent').checked,
    };
    const key = $('set-claude-key').value.trim();
    if (key) b.apiKey = key;
    if ($('set-claude-key-clear').checked) b.clearApiKey = true;
    return b;
  }

  function tdbBody() {
    const b = {
      enabled: $('set-tdb-enabled').checked,
      url: $('set-tdb-url').value.trim(),
      username: $('set-tdb-user').value.trim(),
      queryTimeoutSeconds: $('set-tdb-timeout').value,
      maxRows: $('set-tdb-max-rows').value,
    };
    const pw = $('set-tdb-password').value;
    if (pw) b.password = pw;
    if ($('set-tdb-password-clear').checked) b.clearPassword = true;
    return b;
  }

  async function load() {
    try {
      fill(await Api.get('/api/v1/settings'));
      probeLocal();
    } catch (e) {
      result('set-ai-result', false, '설정을 불러오지 못했습니다: ' + e.message);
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

  // ---------------------------------------------------------------- AI

  $('set-engine').addEventListener('change', () => {
    const url = $('set-base-url');
    const lm = 'http://localhost:1234';
    const ol = 'http://localhost:11434';
    if ($('set-engine').value === 'ollama' && (!url.value || url.value === lm)) url.value = ol;
    if ($('set-engine').value === 'openai' && (!url.value || url.value === ol)) url.value = lm;
  });
  document.querySelectorAll('input[name=ai-provider]').forEach((r) => r.addEventListener('change', syncProvider));

  /** Quietly lists the models of the internal LLM at the address on screen (on load and on engine / address change). */
  async function probeLocal() {
    if (provider() !== 'LOCAL') return;
    const state = $('set-local-models');
    state.textContent = '서버 모델 확인 중…';
    state.className = 'set-hint';
    try {
      const r = await Api.post('/api/v1/settings/ai/test', { ...aiBody(), provider: 'LOCAL' });
      const list = $('set-model-list');
      list.textContent = '';
      (r.models || []).forEach((m) => { const o = document.createElement('option'); o.value = m; list.appendChild(o); });
      if (!r.up) {
        state.textContent = '이 주소에 내부 LLM 서버가 응답하지 않습니다: ' + (r.error || '') + ' — 엔진과 주소를 확인하세요';
        state.className = 'set-hint set-bad';
        return;
      }
      const missing = r.missingModels || [];
      state.textContent = '서버에 로드된 모델: ' + ((r.models || []).join(', ') || '없음')
        + (missing.length ? '  ⚠ 입력한 모델 중 서버에 없음: ' + missing.join(', ') : '  ✓ 입력한 모델 확인됨');
      state.className = 'set-hint ' + (missing.length ? 'set-bad' : 'set-good');
      const fixes = suggest(r.models || []);
      if (missing.length && fixes.length) {
        const b = document.createElement('button');
        b.type = 'button';
        b.className = 'btn-sec set-fix';
        b.dataset.testid = 'set-model-fix';
        b.textContent = '서버 모델로 바꾸기: ' + fixes.map(([id, m]) => (id === 'set-fast-model' ? '빠른' : '품질') + ' → ' + m).join(', ');
        b.addEventListener('click', () => {
          fixes.forEach(([id, m]) => { $(id).value = m; });
          probeLocal();
        });
        state.appendChild(document.createElement('br'));
        state.appendChild(b);
      }
    } catch (e) {
      state.textContent = '모델 확인 실패: ' + e.message;
      state.className = 'set-hint set-bad';
    }
  }
  /**
   * Closest server model for each model field that the server does not have: same name once ':' / '_'
   * become '-' (Ollama qwen2.5-coder:7b-instruct = LM Studio qwen2.5-coder-7b-instruct), else the
   * chat model sharing the family (qwen / llama …) — a single local GPU usually loads one model for both.
   */
  function suggest(models) {
    const norm = (s) => String(s || '').toLowerCase().replace(/[:_\s]/g, '-');
    const chat = models.filter((m) => !/embed/i.test(m));
    const out = [];
    for (const id of ['set-fast-model', 'set-quality-model']) {
      const v = $(id).value.trim();
      if (!v || models.some((m) => m.toLowerCase() === v.toLowerCase() || m.startsWith(v + ':'))) continue;
      let pick = chat.find((m) => norm(m) === norm(v) || norm(m).includes(norm(v)));
      if (!pick) {
        const family = norm(v).split(/[-.]/)[0];
        pick = family && chat.find((m) => norm(m).startsWith(family));
      }
      if (pick) out.push([id, pick]);
    }
    return out;
  }

  let probeTimer = null;
  const probeSoon = () => { clearTimeout(probeTimer); probeTimer = setTimeout(probeLocal, 500); };
  ['set-engine', 'set-base-url', 'set-fast-model', 'set-quality-model', 'set-allowed-hosts'].forEach((id) => $(id).addEventListener('change', probeSoon));
  document.querySelectorAll('input[name=ai-provider]').forEach((r) => r.addEventListener('change', probeSoon));

  $('set-ai-test').addEventListener('click', (ev) => busy(ev.target, async () => {
    result('set-ai-result', true, '연결 확인 중…');
    try {
      const r = await Api.post('/api/v1/settings/ai/test', aiBody());
      const who = r.provider === 'CLAUDE' ? 'Claude API' : '내부 LLM';
      if (!r.up) {
        result('set-ai-result', false, who + ' 연결 실패: ' + (r.error || '응답 없음'));
        return;
      }
      const models = r.models || [];
      const list = $('set-model-list');
      if (r.provider !== 'CLAUDE') {
        list.textContent = '';
        models.forEach((m) => { const o = document.createElement('option'); o.value = m; list.appendChild(o); });
      }
      const missing = r.missingModels || [];
      result('set-ai-result', missing.length === 0,
        who + ' 연결됨' + (missing.length ? ' — 서버에 없는 모델: ' + missing.join(', ') + ' (LM Studio에서 모델을 로드했는지 확인하세요)' : ' — 모델 확인됨'),
        models.length ? '사용 가능 모델: ' + models.slice(0, 30).join(', ') + (models.length > 30 ? ' …' : '') : null);
    } catch (e) {
      result('set-ai-result', false, '연결 확인 실패: ' + e.message);
    }
  }));

  $('set-ai-save').addEventListener('click', (ev) => busy(ev.target, async () => {
    if (provider() === 'CLAUDE' && !$('set-claude-consent').checked) {
      result('set-ai-result', false, '외부 AI를 쓰려면 "외부 전송에 동의합니다"를 선택하세요.');
      $('set-claude-consent').focus();
      return;
    }
    if (!Api.ensureUser()) return;
    try {
      fill(await Api.put('/api/v1/settings/ai', aiBody()));
      const a = current.ai;
      result('set-ai-result', true, '저장했습니다 — 이제 테스트 케이스 생성의 AI는 '
        + (a.provider === 'CLAUDE' ? '외부 Claude (' + a.claude.model + ')' : '내부 LLM (' + a.local.baseUrl + ' · ' + a.local.qualityModel + ')') + ' 입니다.');
    } catch (e) {
      result('set-ai-result', false, '저장 실패: ' + e.message);
    }
  }));

  $('set-ai-reset').addEventListener('click', (ev) => busy(ev.target, async () => {
    if (!confirm('화면에서 저장한 AI 설정(API 키 포함)을 지웁니다. application.yml · .env 값은 백엔드를 다시 기동하면 적용됩니다. 계속할까요?')) return;
    if (!Api.ensureUser()) return;
    try {
      fill(await Api.del('/api/v1/settings/ai'));
      result('set-ai-result', true, '저장값을 지웠습니다. 백엔드를 다시 기동하면 application.yml · .env 값으로 돌아갑니다.');
    } catch (e) {
      result('set-ai-result', false, '지우기 실패: ' + e.message);
    }
  }));

  // ---------------------------------------------------------------- target DB

  $('set-tdb-test').addEventListener('click', (ev) => busy(ev.target, async () => {
    result('set-tdb-result', true, '연결 확인 중…');
    try {
      const r = await Api.post('/api/v1/settings/target-db/test', tdbBody());
      if (r.ok) result('set-tdb-result', true, '연결됨 — ' + r.product + (r.user ? ' · ' + r.user : '') + ' (' + r.elapsedMs + 'ms)');
      else result('set-tdb-result', false, '연결 실패: ' + (r.error || '알 수 없는 오류'));
    } catch (e) {
      result('set-tdb-result', false, '연결 확인 실패: ' + e.message);
    }
  }));

  $('set-tdb-save').addEventListener('click', (ev) => busy(ev.target, async () => {
    if (!Api.ensureUser()) return;
    try {
      fill(await Api.put('/api/v1/settings/target-db', tdbBody()));
      const t = current.targetDb;
      result('set-tdb-result', true, t.ready
        ? '저장했습니다 — 결과 확인 SQL이 ' + t.url + (t.username ? ' (' + t.username + ')' : '') + ' 에 조회합니다.'
        : '저장했습니다 — 대상 DB 조회는 꺼져 있습니다.');
    } catch (e) {
      result('set-tdb-result', false, '저장 실패: ' + e.message);
    }
  }));

  $('set-tdb-reset').addEventListener('click', (ev) => busy(ev.target, async () => {
    if (!confirm('화면에서 저장한 대상 DB 설정(비밀번호 포함)을 지웁니다. .env 의 TARGET_DB_* 값은 백엔드를 다시 기동하면 적용됩니다. 계속할까요?')) return;
    if (!Api.ensureUser()) return;
    try {
      fill(await Api.del('/api/v1/settings/target-db'));
      result('set-tdb-result', true, '저장값을 지웠습니다. 백엔드를 다시 기동하면 .env 값으로 돌아갑니다.');
    } catch (e) {
      result('set-tdb-result', false, '지우기 실패: ' + e.message);
    }
  }));

  load();
})();
