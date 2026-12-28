/**
 * Questions in words (docs/ontology 09): the AI picks one of the fixed queries, the server finds the target and runs it, and the AI puts the
 * result into words. The conclusion, the facts and what could not be told are always those of the query; the sentences of the AI stand apart,
 * each with the fact it was checked against. Works without the AI: the question is picked by hand.
 */
const OntAsk = (() => {
  const { el, button, field, input, select, badge } = Tg;
  const { base, table, link, box, loading, failed, GAP, CONF, LEVEL, cls } = Ont;
  /** Actions the server suggests: what to do and the tab where it is done; only people do them. */
  const ACTS = {
    'ACT-01': ['재실행할 TC 목록 확인', 'retest'], 'ACT-03': ['빠진 TC 보완 대상 확인', 'untested'], 'ACT-04': ['확정이 필요한 관계 확인', 'review'],
    'ACT-05': ['변경 원인 확인', 'changes'], 'ACT-07': ['TC 데이터 준비', 'data'], 'ACT-09': ['결함 이력 확인', 'quality'], 'ACT-12': ['흐름 영향도 검토', 'risk'],
  };
  const EXAMPLES = ['이번 변경으로 다시 실행할 TC는?', '리스크가 높은 흐름과 이유는?', '테스트 케이스가 없는 영향받은 거래는?', '분석하지 못해 판단할 수 없는 부분은?'];
  const STATUS = {
    NO_TARGET: '무엇에 대한 질문인지 이름이 없습니다. 메서드·SQL·테이블·컬럼·API·TC 이름을 넣어 다시 질문하거나 [질문을 직접 고르기]에서 고르세요.',
    NOT_FOUND: '질문에 적은 이름을 최신 스냅샷에서 찾지 못했습니다. 이름을 확인하거나 [질문을 직접 고르기]에서 고르세요.',
    UNSUPPORTED: '이 화면에서 답할 수 없는 질문입니다. 정해진 조회로 답할 수 있는 것만 다루며, 등록·실행·승인 같은 일은 하지 않습니다.',
    FAILED: 'AI가 질문을 해석하지 못했습니다. [질문을 직접 고르기]를 쓰면 같은 결과를 볼 수 있습니다.',
  };
  let known = null;
  let fresh = false;

  /** ctx: { system, snapshot, state, go(state) }; state.q: the question, type and key: its target, asked: the words. */
  function render(host, ctx) {
    const root = base(ctx.system);
    const body = (o) => Object.assign(ctx.snapshot ? { snapshotId: Number(ctx.snapshot) } : {}, o);
    const b = box('무엇이 궁금한가요?', host);
    const q = input('text', ctx.state.asked || '', { placeholder: '예: ApprovalReturnMapper.lock SQL을 바꾸면 어디에 영향이 있어?', maxLength: 500 });
    q.dataset.testid = 'on-ask-q';
    q.setAttribute('aria-label', '질문');
    const bar = el('div', 'on-ask-bar');
    const out = el('div');
    const run = async () => {
      if (q.value.trim().length < 2) return void Tg.info('질문 필요', '질문을 두 글자 이상 입력하세요.');
      if (!Tg.needUser()) return;
      go.disabled = true;
      loading(out, '질문을 해석하는 중입니다…');
      try {
        const r = await Api.post(root + '/ask', body({ question: q.value.trim() }));
        if (!out.isConnected) return;
        if (r.status === 'FOUND') open(r.question.id, r.target, r.asked, r.note);
        else routed(r);
      } catch (e) {
        failed(out, e);
      } finally {
        go.disabled = false;
      }
    };
    const go = button('질문하기', null, run, 'on-ask-go');
    q.addEventListener('keydown', (e) => { if (e.key === 'Enter' && !e.isComposing) run(); });
    bar.append(q, go);
    b.appendChild(bar);
    const ex = el('p', 'ex-hint on-ask-ex', '예: ');
    EXAMPLES.forEach((t) => ex.append(link(t, () => { q.value = t; run(); }), ' '));
    b.appendChild(ex);
    b.appendChild(el('p', 'ex-hint', 'AI는 질문에 맞는 조회를 고르고 결과를 문장으로 옮기기만 합니다. 결론과 근거는 온톨로지 조회 결과이며, 질문으로 데이터가 바뀌지 않습니다. 질문과 답변은 기록에 남습니다.'));
    const byHand = el('details', 'on-group');
    byHand.appendChild(el('summary', null, '질문을 직접 고르기'));
    const hand = el('div');
    byHand.appendChild(hand);
    b.appendChild(byHand);
    host.appendChild(out);
    questions().then((l) => { if (hand.isConnected) manual(hand, l); }, (e) => failed(hand, e));
    if (ctx.state.q) answer(out);

    async function questions() {
      if (!known || known.system !== ctx.system) known = { system: ctx.system, data: await Api.get(root + '/ask/questions') };
      return known.data;
    }

    function open(id, target, asked, note) {
      fresh = true;
      ctx.go({ tab: 'ask', q: id, type: target && target.type, key: target && target.key, asked: asked || '', note: note || '' });
    }

    function manual(h, l) {
      if (!l.ai.available) h.appendChild(el('p', 'on-note', 'AI를 쓸 수 없습니다: ' + l.ai.error + '. 질문을 직접 고르면 AI 설명 없이 조회 결과를 볼 수 있습니다.'));
      const s = select(l.questions.map((x) => [x.id, x.cq + ' ' + x.title]), ctx.state.q || l.questions[0].id);
      s.dataset.testid = 'on-ask-pick';
      const pick = el('div');
      const draw = () => {
        const x = l.questions.find((y) => y.id === s.value);
        pick.textContent = '';
        pick.appendChild(x.needsTarget ? Ont.picker(ctx.system, x.types, (e, c) => open(x.id, { type: c, key: e.key }), { testid: 'on-ask-target' })
          : button('결과 보기', 'btn-sec', () => open(x.id), 'on-ask-show'));
      };
      s.addEventListener('change', draw);
      h.append(field('질문', s), pick);
      draw();
    }

    /** The question was not settled: several targets, none, or nothing that answers it. */
    function routed(r) {
      out.textContent = '';
      const c = box(null, out);
      c.dataset.testid = 'on-ask-routed';
      if (r.question && r.status !== 'CHOOSE') c.appendChild(el('p', 'ex-hint', '해석한 질문: ' + r.question.cq + ' ' + r.question.title + (r.word ? ' · 대상: ' + r.word : '')));
      if (r.status === 'CHOOSE') {
        c.appendChild(el('p', null, '"' + r.word + '"에 해당하는 대상이 여럿입니다. 하나를 고르세요.'));
        c.appendChild(table(['종류', '이름', ''], r.choices.map((x) => [cls(x.type), Ont.named(x.name, x.key), button('선택', 'btn-sec', () => open(x.question, x, r.asked), 'on-ask-choose')]), { testid: 'on-ask-choices' }));
        return;
      }
      c.appendChild(el('p', 'on-note', STATUS[r.status] || r.status));
      if (r.status === 'FAILED' && r.ai.error) c.appendChild(el('p', 'ex-hint', 'AI 오류: ' + r.ai.error));
      byHand.open = true;
    }

    // ---------------------------------------------------------------- the answer

    async function answer(o) {
      const ask = { question: ctx.state.q, type: ctx.state.type, key: ctx.state.key, asked: ctx.state.asked || null };
      const auto = fresh;
      fresh = false;
      loading(o);
      let r;
      try {
        r = await Api.post(root + '/explain', body({ ...ask, ai: false }));
      } catch (e) {
        if (o.isConnected) failed(o, e);
        return;
      }
      if (!o.isConnected) return;
      o.textContent = '';
      const c = box(r.cq + ' ' + r.title, o);
      c.dataset.testid = 'on-ask-answer';
      c.appendChild(el('p', 'ex-hint', (r.key ? cls(r.type) + ' ' + r.key + ' · ' : '') + '스냅샷 #' + r.snapshotId));
      if (ctx.state.note) c.appendChild(el('p', 'on-note', ctx.state.note));
      const a = el('div', 'on-answer ' + (/없음/.test(r.conclusion) ? 'no' : /판단 불가/.test(r.conclusion) ? 'unknown' : 'yes'));
      a.dataset.testid = 'on-ask-conclusion';
      a.append(el('b', null, r.conclusion), el('span', null, '온톨로지 조회로 정한 결론입니다.'));
      c.appendChild(a);
      const ai = el('div', 'on-ai');
      ai.dataset.testid = 'on-ai';
      c.appendChild(ai);
      const facts = el('details', 'on-group');
      facts.open = true;
      facts.appendChild(el('summary', null, '근거 ' + r.facts.length + '건'));
      facts.appendChild(table(['번호', '내용', '위치'], r.facts.map((f) => [f.id, f.text, f.place || '-']), { testid: 'on-ask-facts' }));
      c.appendChild(facts);
      if (r.unknownTotal) {
        c.appendChild(el('h4', null, '판단하지 못한 것 ' + r.unknownTotal + '건' + (r.unknownTotal > r.unknowns.length ? ' 중 ' + r.unknowns.length + '건' : '')));
        c.appendChild(table(['종류', '대상', '이유'], r.unknowns.map((x) => [GAP[x.type] || x.type, x.on || '-', x.reason]), { testid: 'on-ask-unknowns' }));
      }
      r.notes.forEach((n) => c.appendChild(el('p', 'on-note', n)));
      const next = el('p', 'on-ask-ex', '다음 할 일: ');
      next.appendChild(link('전체 목록 보기', () => ctx.go(detail(r)), 'on-ask-full'));
      r.suggestedActions.filter((x) => ACTS[x]).forEach((x) => next.append(' · ', link(ACTS[x][0], () => {
        if (ACTS[x][1] === 'review') location.href = 'ontology-review.html#project=' + Ont.enc(ctx.system);
        else ctx.go(ACTS[x][1] === 'data' ? detail(r) : { tab: ACTS[x][1] });
      })));
      c.appendChild(next);
      const start = () => explain(ai, ask);
      if (!r.ai.available) ai.appendChild(el('p', 'ex-hint', 'AI 설명 없이 조회 결과만 보여줍니다. ' + r.ai.error));
      else if (auto) start();
      else ai.appendChild(button('AI로 설명', 'btn-sec', start, 'on-ai-start'));
    }

    async function explain(h, ask) {
      if (!Tg.needUser()) return;
      loading(h, 'AI가 설명을 쓰는 중입니다. 아래 근거를 먼저 볼 수 있습니다…');
      let r;
      try {
        r = await Api.post(root + '/explain', body({ ...ask, ai: true }));
      } catch (e) {
        if (h.isConnected) failed(h, e);
        return;
      }
      if (!h.isConnected) return;
      h.textContent = '';
      const head = el('div', 'ex-head');
      head.append(el('span', 'badge b-ai', 'AI가 작성'), el('span', 'ex-hint', r.ai.model + ' · ' + (r.ai.latencyMs / 1000).toFixed(1) + '초'));
      h.appendChild(head);
      if (r.status !== 'EXPLAINED') {
        h.appendChild(el('p', 'on-note', r.status === 'FAILED' ? 'AI 설명을 만들지 못했습니다: ' + r.ai.error + ' 아래 조회 결과를 보세요.' : 'AI가 쓴 문장이 모두 근거 검증을 통과하지 못해 표시하지 않습니다. 아래 조회 결과를 보세요.'));
      } else {
        const l = el('ul', 'on-claims');
        r.claims.forEach((x) => {
          const li = el('li', null, x.text + ' ');
          const ref = link('[' + x.ref + ']', () => mark(x.ref));
          ref.title = '근거 보기';
          li.appendChild(ref);
          // grades come from the fact, not from the sentence
          if (x.level && LEVEL[x.level]) li.append(' ', badge(LEVEL, x.level));
          if (x.confidence) li.append(' ', badge(CONF, x.confidence));
          if (x.candidate) li.append(' ', badge(Ont.STATUS, 'CANDIDATE'));
          l.appendChild(li);
        });
        h.appendChild(l);
      }
      if (r.dropped.length) {
        const d = el('details');
        d.dataset.testid = 'on-ai-dropped';
        d.append(el('summary', 'ex-hint', '근거와 맞지 않아 뺀 문장 ' + r.dropped.length + '건'), table(['뺀 이유', 'AI가 쓴 문장'], r.dropped.map((x) => [x.rule + ' ' + x.why, x.text])));
        h.appendChild(d);
      }
      if (r.status === 'EXPLAINED') rate(h, r.answerId);
    }

    function mark(id) {
      out.querySelectorAll('[data-testid="on-ask-facts"] tr').forEach((tr) => {
        const on = tr.cells[0] && tr.cells[0].textContent === id;
        tr.classList.toggle('sel', on);
        if (on) {
          tr.closest('details').open = true;
          tr.scrollIntoView({ block: 'nearest' });
        }
      });
    }

    /** Whether the sentences say what the facts say, by the person who read both. */
    function rate(h, id) {
      const p = el('div', 'on-rate');
      const note = input('text', '', { placeholder: '다른 점 (다르면 필수)', maxLength: 1000 });
      note.dataset.testid = 'on-rate-note';
      note.setAttribute('aria-label', '평가 의견');
      const send = async (rating) => {
        if (rating === 'MISMATCH' && !note.value.trim()) return void Tg.info('의견 필요', '어느 문장이 근거와 어떻게 다른지 적어 주세요.');
        if (!Tg.needUser()) return;
        try {
          await Api.post(root + '/ai-answers/' + id + '/feedback', { rating, note: note.value.trim() });
          p.textContent = '';
          p.appendChild(el('span', 'ex-hint', '평가를 저장했습니다: ' + (rating === 'MATCH' ? '근거와 맞음' : '근거와 다름')));
        } catch (e) {
          Tg.showError(e, '평가를 저장하지 못했습니다');
        }
      };
      p.append(el('span', 'ex-hint', '설명이 근거와 맞나요?'), button('맞음', 'btn-sec', () => send('MATCH'), 'on-rate-ok'), note, button('다름', 'btn-sec', () => send('MISMATCH'), 'on-rate-no'));
      h.appendChild(p);
    }
  }

  /** The tab with the whole list behind an answer. */
  const detail = (r) => ({ tab: r.question === 'CQ_05' ? 'untested' : r.tab, ...(r.key && r.question !== 'CQ_05' ? { type: r.type, key: r.key } : {}) });

  /** The question a tab answers as it is shown now; none when it is narrowed to something a question cannot name. */
  function questionOf(state) {
    const plain = !['scope', 'options', 'level', 'meaning', 'sql'].some((k) => state[k]);
    if (!plain) return null;
    if (state.tab === 'impact' && state.key) return { Method: 'CQ_01', SqlStatement: 'CQ_01', DbColumn: 'CQ_02', DbTable: 'CQ_03', EntryPoint: 'CQ_04A' }[state.type];
    if (state.tab === 'data') return state.key ? 'CQ_11' : null;
    return { calls: 'CQ_04B', risk: 'CQ_17', retest: 'CQ_07', untested: 'CQ_08', rules: 'CQ_09', techniques: 'CQ_16', gaps: 'CQ_06' }[state.tab] || null;
  }

  /** From another tab: explain what it shows. */
  function start(state, go) {
    const q = questionOf(state);
    fresh = true;
    go({ tab: 'ask', q, type: state.tab === 'data' ? 'TestCase' : state.type, key: state.key });
  }

  return { render, questionOf, start };
})();
