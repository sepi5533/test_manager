/**
 * Version history of a flow key (step3_human_loop_design_plan 9.5): confirmed / superseded / draft
 * snapshots, step-level diff of two versions and both Mermaid diagrams side by side.
 */
(() => {
  const $ = (id) => document.getElementById(id);
  const el = (tag, cls, text) => {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    return e;
  };
  const flowId = Number(new URLSearchParams(location.hash.slice(1)).get('flow'));
  const STATUS = { CONFIRMED: ['확정(최신)', 'b-confirmed'], SUPERSEDED: ['대체됨', 'b-none'], DRAFT: ['임시저장', 'b-draft'] };
  const FIELD = { ORDER: '순서', TERM: '업무 용어', DESC: '설명', VERIFY: '검증', NOTE: '검증 메모', PHASE: '구간', EXCLUDE: '제외' };
  let versions = [];

  $('v-back').href = 'flow-editor.html#flow=' + flowId;
  if (!flowId) {
    $('v-title').textContent = '흐름 ID가 없음';
    return;
  }

  Api.get('/api/v1/flows/' + flowId + '/user-flow/versions').then((list) => {
    versions = list;
    $('v-title').textContent = '버전 이력 · 흐름 #' + flowId + (list[0] ? ' · ' + (list[0].flowTitle || '') : '');
    const t = $('v-list');
    const h = el('tr');
    ['이전', '이후', '버전', '상태', '시작', '기준 RUN', '확정자 · 일시', '포함/제외', '검증', '메모'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    const confirmed = list.filter((v) => v.versionNo != null);
    list.forEach((v) => {
      const tr = el('tr');
      const radio = (name, checked) => {
        const td = el('td');
        const r = el('input');
        r.type = 'radio';
        r.name = name;
        r.value = String(v.uflowId);
        r.checked = checked;
        td.appendChild(r);
        return td;
      };
      tr.appendChild(radio('a', confirmed[1] ? v.uflowId === confirmed[1].uflowId : false));
      tr.appendChild(radio('b', confirmed[0] ? v.uflowId === confirmed[0].uflowId : false));
      tr.appendChild(el('td', null, v.versionNo == null ? '-' : 'v' + v.versionNo));
      const [label, cls] = STATUS[v.status] || [v.status, 'b-none'];
      const st = el('td');
      st.appendChild(el('span', 'badge ' + cls, label));
      tr.appendChild(st);
      tr.appendChild(el('td', null, v.originKind));
      tr.appendChild(el('td', null, String(v.baseRunId)));
      tr.appendChild(el('td', null, v.confirmedBy ? v.confirmedBy + ' · ' + String(v.confirmedAt || '').replace('T', ' ').slice(0, 16) : (v.modId || '') + ' (저장 ' + String(v.modDt || '').replace('T', ' ').slice(0, 16) + ')'));
      const s = v.stats || {};
      tr.appendChild(el('td', null, s.included == null ? '-' : s.included + ' / ' + s.excluded));
      tr.appendChild(el('td', null, s.verifyPoints == null ? '-' : String(s.verifyPoints)));
      tr.appendChild(el('td', null, v.confirmMemo || ''));
      t.appendChild(tr);
    });
    if (!list.length) t.appendChild(el('tr')).appendChild(el('td', 'muted', '확정·임시저장 이력이 없습니다'));
    if (confirmed.length >= 2) compare();
    else if (confirmed.length === 1) showSingle(confirmed[0]);
  }).catch((e) => {
    $('v-title').textContent = '이력 조회 실패: ' + e.message;
  });

  $('v-compare').addEventListener('click', compare);

  async function showSingle(v) {
    $('v-diff-card').classList.remove('hidden');
    $('v-diff-title').textContent = 'v' + v.versionNo + ' 구조도';
    $('v-diff').textContent = '';
    $('v-diff-summary').textContent = '비교할 다른 버전이 없습니다.';
    $('v-a-label').textContent = '';
    $('v-b-label').textContent = 'v' + v.versionNo;
    $('v-a').textContent = '';
    await FlowDiagram.renderText($('v-b'), await Api.text('/api/v1/user-flows/' + v.uflowId + '/mermaid'), 'v-svg-b');
  }

  async function compare() {
    const a = document.querySelector('input[name=a]:checked');
    const b = document.querySelector('input[name=b]:checked');
    if (!a || !b) return alert('이전·이후 버전을 하나씩 고르세요');
    if (a.value === b.value) return alert('서로 다른 버전을 고르세요');
    let d;
    try {
      d = await Api.get('/api/v1/user-flows/' + b.value + '/diff?against=' + a.value);
    } catch (e) {
      return alert('차이 조회 실패: ' + e.message);
    }
    const name = (h) => (h.versionNo == null ? '임시저장' : 'v' + h.versionNo);
    $('v-diff-card').classList.remove('hidden');
    $('v-diff-title').textContent = name(d.from) + ' → ' + name(d.to);
    $('v-diff-summary').textContent = '변경 단계 ' + d.steps.length + ' · 제외 ' + d.excluded.from + ' → ' + d.excluded.to +
      ' · 구간 ' + d.phases.from.length + ' → ' + d.phases.to.length + (d.title.from !== d.title.to ? ' · 제목 "' + (d.title.from || '') + '" → "' + (d.title.to || '') + '"' : '');
    const t = $('v-diff');
    t.textContent = '';
    const h = el('tr');
    ['단계', '구분', '변경 내용'].forEach((x) => h.appendChild(el('th', null, x)));
    t.appendChild(h);
    for (const s of d.steps) {
      const tr = el('tr');
      tr.appendChild(el('td', null, s.stepName || s.originKey));
      tr.appendChild(el('td', 'ch-' + s.status.toLowerCase(), { ADDED: '추가', REMOVED: '삭제', CHANGED: '변경' }[s.status] || s.status));
      const td = el('td');
      for (const c of s.changes) {
        td.appendChild(el('div', null, (FIELD[c.field] || c.field) + ': ' + (c.before == null ? '(없음)' : c.before) + ' → ' + (c.after == null ? '(없음)' : c.after)));
      }
      tr.appendChild(td);
      t.appendChild(tr);
    }
    if (!d.steps.length) t.appendChild(el('tr')).appendChild(el('td', 'muted', '단계 차이 없음'));
    $('v-a-label').textContent = name(d.from);
    $('v-b-label').textContent = name(d.to);
    const [ta, tb] = await Promise.all([Api.text('/api/v1/user-flows/' + a.value + '/mermaid'), Api.text('/api/v1/user-flows/' + b.value + '/mermaid')]);
    await FlowDiagram.renderText($('v-a'), ta, 'v-svg-a-' + Date.now());
    await FlowDiagram.renderText($('v-b'), tb, 'v-svg-b-' + Date.now());
  }
})();
