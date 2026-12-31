/**
 * Step-3 editor state model (step3_human_loop_design_plan 7.1, 7.2, 8.4). Pure JS, no DOM, UMD so the
 * backend tests can run it under node.
 *
 *   const m = FlowModel.create(editorModelFromApi);
 *   m.on('change', fn); m.exclude([3], 'LOG'); m.undo(); m.toStructure(); m.validate();
 *
 * Rows keep their array order as the user order; excluded rows stay at their position (hidden in the
 * grid unless "제외 행 보기" is on). Every command records the previous values of what it touches, so
 * undo/redo restores exactly (100 steps). The rule tables (toStructure, label, validate) are the JS twins
 * of UserFlowStructureMapper, StructureBuilder.label and UserFlowValidator; MermaidParityTest and
 * flow-model.test.js keep them in step.
 */
(function (root, factory) {
  if (typeof module !== 'undefined' && module.exports) module.exports = factory();
  else root.FlowModel = factory();
})(typeof self !== 'undefined' ? self : this, function () {
  const REASONS = ['LOG', 'UTIL', 'DUP', 'TECH', 'OTHER'];
  const REASON_LABEL = { LOG: '로깅', UTIL: '유틸리티', DUP: '중복', TECH: '기술 처리', OTHER: '기타' };
  const MAX_HISTORY = 100;
  const CONTROL = /[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F-\u009F]/;

  const blank = (s) => s == null || String(s).trim() === '';
  const norm = (s) => (blank(s) ? null : String(s).trim());
  const same = (a, b) => norm(a) === norm(b);

  function method(stepName) {
    if (stepName == null) return '';
    const i = stepName.indexOf('#');
    return i < 0 ? stepName : stepName.substring(i + 1);
  }

  /** StructureBuilder.label: biz term → short description (40) → method name. */
  function label(bizTerm, desc, stepName) {
    if (!blank(bizTerm)) return String(bizTerm).trim();
    if (!blank(desc)) {
      const d = String(desc).trim();
      return d.length > 40 ? d.substring(0, 39) + '…' : d;
    }
    return method(stepName);
  }

  function needsReview(r) {
    const flags = r.flags || [];
    return r.suggest === 'REVIEW' || r.conflict === 'Y' || flags.includes('NEW') || flags.includes('MOD');
  }

  /** Calls that leave the system. */
  const EXT_KINDS = ['HTTP', 'MQ_SEND', 'MAIL', 'EXT_IF'];

  /** A step worth a verification point: a data change SQL, an external call, or one the rules marked. */
  const verifiable = (r) => (r.sqlKey != null && /^(INSERT|UPDATE|DELETE|MERGE)$/i.test(String(r.sqlType || '')))
    || EXT_KINDS.includes(r.callKind) || EXT_KINDS.includes(r.stepType) || r.ruleVerify === 'Y';
  const isDbOrExt = (r) => ['MAPPER', 'JPA_REPO', 'JDBC', ...EXT_KINDS].includes(r.callKind);

  function suggestOf(r) {
    if (r.verify === 'Y') return 'Y';
    return needsReview(r) && r.reviewed !== 'Y' ? 'REVIEW' : 'N';
  }

  function cloneRow(r) {
    const c = Object.assign({}, r);
    c.flags = (r.flags || []).slice();
    c.tables = (r.tables || []).slice();
    c.origin = Object.assign({}, r.origin || {});
    return c;
  }
  const clonePhases = (ps) => ps.map((p) => Object.assign({}, p));

  // ------------------------------------------------------------------------------------- toStructure (7.2)

  function toStructure(flow, rows, phases) {
    const included = rows.filter((r) => !r.excluded);
    const newSeq = new Map(included.map((r, i) => [r.originSeq, i + 1]));
    const byOrigin = new Map(rows.map((r) => [r.originSeq, r]));
    const rootDepth = rows.length ? Math.min(...rows.map((r) => r.originDepth)) : 0;
    const parents = included.map((r) => {
      let p = r.originParentSeq;
      while (p != null && !newSeq.has(p)) {
        const up = byOrigin.get(p);
        p = up ? up.originParentSeq : null;
      }
      return p == null ? null : newSeq.get(p);
    });
    const depth = new Array(included.length);
    const done = new Array(included.length).fill(false);
    const depthOf = (i) => {
      if (done[i]) return depth[i];
      done[i] = true;
      depth[i] = parents[i] == null ? rootDepth : depthOf(parents[i] - 1) + 1;
      return depth[i];
    };
    const steps = included.map((r, i) => ({
      seq: i + 1,
      parent: parents[i],
      depth: depthOf(i),
      className: r.className == null ? null : r.className,
      name: r.stepName == null ? null : r.stepName,
      kind: r.callKind == null ? null : r.callKind,
      sqlType: r.sqlType == null ? null : r.sqlType,
      tables: r.tables || [],
      label: label(r.bizTerm, r.desc, r.stepName),
      suggest: suggestOf(r),
    }));
    const outPhases = [];
    for (const ph of phases) {
      let from = Infinity;
      let to = -Infinity;
      included.forEach((r, i) => {
        if (r.phaseNo != null && r.phaseNo === ph.no) {
          from = Math.min(from, i + 1);
          to = Math.max(to, i + 1);
        }
      });
      if (from !== Infinity) outPhases.push({ no: ph.no, name: ph.name, fromSeq: from, toSeq: to });
    }
    return {
      entryType: flow.entryType == null ? null : flow.entryType,
      httpMethod: flow.httpMethod == null ? null : flow.httpMethod,
      url: flow.url == null ? null : flow.url,
      ui: flow.ui || [],
      steps,
      phases: outPhases,
    };
  }

  // ------------------------------------------------------------------------------------- phases

  /** UserFlowStructure DraftAssembler.normalizePhases: drop unused, renumber by first appearance. */
  function normalizePhases(rows, phases, touch) {
    const byNo = new Map();
    for (const p of phases) if (!byNo.has(p.no)) byNo.set(p.no, p);
    const remap = new Map();
    const out = [];
    for (const r of rows) {
      if (r.excluded || r.phaseNo == null || remap.has(r.phaseNo)) continue;
      const p = byNo.get(r.phaseNo);
      if (!p) continue;
      remap.set(r.phaseNo, out.length + 1);
      out.push({ no: out.length + 1, name: p.name, desc: p.desc == null ? null : p.desc, source: p.source || 'USER' });
    }
    for (const r of rows) {
      if (r.phaseNo == null) continue;
      let next = r.phaseNo;
      if (remap.has(r.phaseNo)) next = remap.get(r.phaseNo);
      else if (r.excluded) next = null;
      if (next !== r.phaseNo) {
        if (touch) touch(r);
        r.phaseNo = next;
      }
    }
    return out;
  }

  // ------------------------------------------------------------------------------------- validation (8.4)

  function validate(rows, phases, title, opts = {}) {
    const o = Object.assign({ conflictMustResolve: true, requireReasonOnRuleOverride: true, maxPhases: 30, mode: 'CONFIRM' }, opts);
    const errors = [];
    const warnings = [];
    const business = [];
    const issue = (code, originSeq, field, message) => ({ code, originSeq: originSeq == null ? null : originSeq, field: field || null, message });
    const seen = new Set();
    for (const r of rows) {
      if (seen.has(r.originSeq)) errors.push(issue('E2', r.originSeq, null, '원본 순서가 중복됨'));
      seen.add(r.originSeq);
    }
    const len = (r, field, v, max) => {
      if (v == null) return;
      if (String(v).length > max) errors.push(issue('E3', r.originSeq, field, field + ' 은(는) ' + max + '자 이하'));
      if (CONTROL.test(String(v))) errors.push(issue('E3', r.originSeq, field, field + ' 에 제어 문자가 있음'));
    };
    const included = [];
    for (const r of rows) {
      if (!r.excluded) included.push(r);
      len(r, 'bizTerm', r.bizTerm, 100);
      len(r, 'desc', r.desc, 1000);
      len(r, 'verifyNote', r.verifyNote, 400);
      len(r, 'excludeText', r.excludeText, 400);
      if (!r.excluded && blank(r.desc)) (o.mode === 'DRAFT' ? business : errors).push(issue('E3', r.originSeq, 'desc', '설명은 필수'));
      if (r.excluded && !REASONS.includes(r.excludeReason)) errors.push(issue('E3', r.originSeq, 'excludeReason', '제외 사유 코드가 필요함 (LOG·UTIL·DUP·TECH·OTHER)'));
    }
    if (title != null) {
      const t = String(title).trim();
      if (t.length > 200) errors.push(issue('E3', null, 'title', '흐름 제목은 200자 이하'));
      if (CONTROL.test(t)) errors.push(issue('E3', null, 'title', '흐름 제목에 제어 문자가 있음'));
    }
    for (const p of phases) {
      const n = norm(p.name);
      if (n == null || n.length > 60 || CONTROL.test(n)) errors.push(issue('E3', null, 'phase', '구간 ' + p.no + ' 이름은 필수·60자 이하'));
      if (p.desc != null && (String(p.desc).length > 400 || CONTROL.test(p.desc))) errors.push(issue('E3', null, 'phase', '구간 ' + p.no + ' 설명은 400자 이하'));
    }
    if (!included.length) business.push(issue('E1', null, null, '포함 단계가 하나 이상 필요함'));
    const entry = rows.length ? Math.min(...rows.map((r) => r.originSeq)) : 1;
    for (const r of rows) if (r.originSeq === entry && r.excluded) business.push(issue('E1', r.originSeq, 'excluded', '진입 단계는 제외할 수 없음'));

    // E4
    (function () {
      const withPhase = included.filter((r) => r.phaseNo != null).length;
      if (withPhase !== 0 && withPhase !== included.length) {
        for (const r of included) if (r.phaseNo == null) business.push(issue('E4', r.originSeq, 'phaseNo', '구간이 지정되지 않은 단계'));
        return;
      }
      if (withPhase === 0) return;
      const known = new Set(phases.map((p) => p.no));
      const order = [];
      const closed = new Set();
      let prev = null;
      for (const r of included) {
        const no = r.phaseNo;
        if (!known.has(no)) return business.push(issue('E4', r.originSeq, 'phaseNo', '없는 구간 번호 ' + no));
        if (no !== prev) {
          if (closed.has(no)) return business.push(issue('E4', r.originSeq, 'phaseNo', '구간 ' + no + ' 이(가) 연속 범위가 아님'));
          if (prev != null) closed.add(prev);
          order.push(no);
          prev = no;
        }
      }
      if (order.length > o.maxPhases) business.push(issue('E4', null, 'phase', '구간 수는 ' + o.maxPhases + '개 이하'));
      for (let i = 0; i < order.length; i++) {
        if (order[i] !== i + 1) return business.push(issue('E4', null, 'phase', '구간 번호는 순서대로 1..' + order.length + ' 이어야 함'));
      }
    })();

    for (const r of rows) {
      if (o.conflictMustResolve && !r.excluded && needsReview(r) && r.reviewed !== 'Y') {
        business.push(issue('E5', r.originSeq, 'reviewed', '검토 필요 단계의 판단이 없음' + reviewWhy(r)));
      }
      if (o.requireReasonOnRuleOverride && r.ruleVerify === 'Y') {
        const why = r.verifyReason == null ? '' : '(' + r.verifyReason + ')';
        if (!r.excluded && r.verify === 'N' && blank(r.verifyNote)) business.push(issue('E6', r.originSeq, 'verifyNote', '규칙 검증 대상' + why + '을 해제하려면 사유가 필요함'));
        if (r.excluded && (r.excludeReason == null || blank(r.excludeText))) business.push(issue('E6', r.originSeq, 'excludeText', '규칙 검증 대상' + why + '을 제외하려면 사유 문구가 필요함'));
      }
    }

    const pos = new Map(included.map((r, i) => [r.originSeq, i]));
    const byOrigin = new Map(rows.map((r) => [r.originSeq, r]));
    included.forEach((r, i) => {
      let p = r.originParentSeq;
      while (p != null && !pos.has(p)) {
        const up = byOrigin.get(p);
        p = up ? up.originParentSeq : null;
      }
      if (p != null && pos.get(p) > i) warnings.push(issue('W1', r.originSeq, null, '하위 단계가 상위 단계보다 앞에 있음'));
    });
    // W2 only when there is something to verify (same rule as UserFlowValidator.verifiable)
    const candidates = included.filter(verifiable);
    if (candidates.length && !included.some((r) => r.verify === 'Y')) {
      const seqs = candidates.slice(0, 5).map((r) => r.originSeq).join(', ') + (candidates.length > 5 ? ' 외' : '');
      warnings.push(issue('W2', null, null, 'DB 변경·대외 연계 단계 ' + candidates.length + '개(원 ' + seqs + ')에 검증 포인트가 없음 — 4단계는 이 단계들을 검증 대상으로 자동 사용'));
    }
    for (const r of included) {
      if (String(r.confidence || '').toUpperCase() === 'LOW' && same(r.desc, r.aiDesc)) warnings.push(issue('W3', r.originSeq, 'desc', 'AI 신뢰도 낮은 단계의 설명을 검토하지 않음'));
    }
    const excluded = rows.length - included.length;
    if (rows.length && excluded * 2 > rows.length) warnings.push(issue('W4', null, null, '제외 비율이 50%를 넘음 (' + excluded + '/' + rows.length + ')'));
    for (const r of rows) if (r.excluded && isDbOrExt(r)) warnings.push(issue('W4', r.originSeq, 'excluded', 'DB·외부 연계 단계를 제외함'));

    if (o.mode === 'DRAFT') return { errors, warnings: business.concat(warnings) };
    return { errors: errors.concat(business), warnings };
  }

  function reviewWhy(r) {
    const flags = r.flags || [];
    if (flags.includes('NEW')) return ' (재기준화 신규 단계)';
    if (flags.includes('MOD')) return ' (재기준화 변경 단계)';
    if (r.conflict === 'Y') return ' (규칙 ' + r.ruleVerify + ' · AI 충돌)';
    return ' (AI 제안 REVIEW)';
  }

  // ------------------------------------------------------------------------------------- model

  function create(model) {
    const listeners = {};
    const state = {
      flow: Object.assign({}, model.flow),
      source: model.source,
      readOnly: !!model.readOnly,
      rows: (model.rows || []).map(cloneRow),
      phases: clonePhases(model.phases || []),
      lockVersion: model.lockVersion == null ? null : model.lockVersion,
      uflowId: model.uflowId == null ? null : model.uflowId,
      dirty: false,
      revision: 0,
      history: { undo: [], redo: [] },
    };
    let bySeq = new Map(state.rows.map((r) => [r.originSeq, r]));

    function emit(type, detail) {
      (listeners[type] || []).forEach((fn) => fn(detail));
    }

    function row(originSeq) {
      return bySeq.get(originSeq);
    }

    function capture(tx) {
      const snap = { rows: new Map(), order: null, phases: null, header: null };
      for (const seq of tx.rows.keys()) snap.rows.set(seq, cloneRow(bySeq.get(seq)));
      if (tx.order) snap.order = state.rows.map((r) => r.originSeq);
      if (tx.phases) snap.phases = clonePhases(state.phases);
      if (tx.header) snap.header = { title: state.flow.title, summary: state.flow.summary };
      return snap;
    }

    function restore(snap) {
      for (const [seq, c] of snap.rows) Object.assign(bySeq.get(seq), cloneRow(c));
      if (snap.order) state.rows = snap.order.map((s) => bySeq.get(s));
      if (snap.phases) state.phases = clonePhases(snap.phases);
      if (snap.header) {
        state.flow.title = snap.header.title;
        state.flow.summary = snap.header.summary;
      }
    }

    /** Runs a command: fn(tx) mutates state through tx.touch/order/phases/header; returns false to cancel. */
    function run(name, fn, opts = {}) {
      if (state.readOnly) return false;
      const tx = { rows: new Map(), order: null, phases: null, header: null };
      const api = {
        touch(r) {
          if (!tx.rows.has(r.originSeq)) tx.rows.set(r.originSeq, cloneRow(r));
          return r;
        },
        order() {
          if (!tx.order) tx.order = state.rows.map((r) => r.originSeq);
        },
        phases() {
          if (!tx.phases) tx.phases = clonePhases(state.phases);
        },
        header() {
          if (!tx.header) tx.header = { title: state.flow.title, summary: state.flow.summary };
        },
      };
      const result = fn(api);
      if (opts.normalize !== false && (tx.order || tx.phases || tx.rows.size)) {
        api.phases();
        state.phases = normalizePhases(state.rows, state.phases, api.touch);
      }
      if (result === false || (!tx.rows.size && !tx.order && !tx.phases && !tx.header)) {
        restore(tx);
        return false;
      }
      const after = capture(tx);
      state.history.undo.push({ name, before: tx, after });
      if (state.history.undo.length > MAX_HISTORY) state.history.undo.shift();
      state.history.redo = [];
      changed(name);
      return true;
    }

    function changed(name) {
      state.dirty = true;
      state.revision++;
      emit('change', { name, revision: state.revision });
    }

    function undo() {
      const c = state.history.undo.pop();
      if (!c) return false;
      restore(c.before);
      state.history.redo.push(c);
      changed('undo:' + c.name);
      return true;
    }

    function redo() {
      const c = state.history.redo.pop();
      if (!c) return false;
      restore(c.after);
      state.history.undo.push(c);
      changed('redo:' + c.name);
      return true;
    }

    function descendants(originSeq) {
      const kids = new Map();
      for (const r of state.rows) {
        if (r.originParentSeq == null) continue;
        if (!kids.has(r.originParentSeq)) kids.set(r.originParentSeq, []);
        kids.get(r.originParentSeq).push(r.originSeq);
      }
      const out = [];
      const stack = [...(kids.get(originSeq) || [])];
      while (stack.length) {
        const s = stack.pop();
        out.push(s);
        stack.push(...(kids.get(s) || []));
      }
      return out;
    }

    function phaseAbove(index) {
      for (let i = index - 1; i >= 0; i--) if (!state.rows[i].excluded && state.rows[i].phaseNo != null) return state.rows[i].phaseNo;
      for (let i = index + 1; i < state.rows.length; i++) if (!state.rows[i].excluded && state.rows[i].phaseNo != null) return state.rows[i].phaseNo;
      return state.phases.length ? state.phases[0].no : null;
    }

    // ---------------------------------------------------------------------------------- commands

    function exclude(originSeqs, reason, text, withDescendants) {
      const code = REASONS.includes(reason) ? reason : 'OTHER';
      const set = new Set(originSeqs);
      if (withDescendants) for (const s of originSeqs) descendants(s).forEach((d) => set.add(d));
      return run(withDescendants ? 'excludeTree' : 'exclude', (tx) => {
        for (const s of set) {
          const r = row(s);
          if (!r || r.excluded) continue;
          tx.touch(r);
          r.excluded = true;
          r.excludeReason = code;
          r.excludeText = norm(text);
        }
      });
    }

    function restoreRow(originSeq) {
      return run('restore', (tx) => {
        const r = row(originSeq);
        if (!r || !r.excluded) return false;
        tx.touch(r);
        r.excluded = false;
        r.excludeReason = null;
        r.excludeText = null;
        const idx = state.rows.indexOf(r);
        if (r.phaseNo == null || !state.phases.some((p) => p.no === r.phaseNo)) r.phaseNo = phaseAbove(idx);
        else {
          // keep its phase only when it stays contiguous; otherwise follow the row above
          const above = phaseAbove(idx);
          if (above !== r.phaseNo) {
            const inPhase = state.rows.filter((x) => !x.excluded && x.phaseNo === r.phaseNo && x !== r);
            const touchesNeighbour = inPhase.some((x) => Math.abs(state.rows.indexOf(x) - idx) === 1);
            if (inPhase.length && !touchesNeighbour) r.phaseNo = above;
          }
        }
      });
    }

    /** Moves the rows (kept in their current relative order) so that the first lands at toIndex. */
    function move(originSeqs, toIndex) {
      return run('move', (tx) => {
        const set = new Set(originSeqs);
        const moving = state.rows.filter((r) => set.has(r.originSeq));
        if (!moving.length) return false;
        tx.order();
        const rest = state.rows.filter((r) => !set.has(r.originSeq));
        const before = state.rows.slice(0, Math.max(0, toIndex)).filter((r) => !set.has(r.originSeq)).length;
        const at = Math.max(0, Math.min(rest.length, before));
        rest.splice(at, 0, ...moving);
        if (rest.every((r, i) => r === state.rows[i])) return false;
        state.rows = rest;
        const first = state.rows.indexOf(moving[0]);
        const ph = phaseAbove(first);
        for (const r of moving) {
          if (r.excluded || r.phaseNo === ph) continue;
          tx.touch(r);
          r.phaseNo = ph;
        }
      });
    }

    /** Alt+↑/↓: one row (or the row with its contiguous descendants) past the previous/next visible row. */
    function shift(originSeq, delta, withDescendants, includeExcluded) {
      const r = row(originSeq);
      if (!r) return false;
      let block = [originSeq];
      if (withDescendants) {
        const d = new Set(descendants(originSeq));
        let i = state.rows.indexOf(r) + 1;
        while (i < state.rows.length && d.has(state.rows[i].originSeq)) block.push(state.rows[i++].originSeq);
      }
      const set = new Set(block);
      const visible = (x) => includeExcluded || !x.excluded;
      const start = state.rows.indexOf(r);
      const end = start + block.length - 1;
      if (delta < 0) {
        let j = start - 1;
        while (j >= 0 && (!visible(state.rows[j]) || set.has(state.rows[j].originSeq))) j--;
        if (j < 0) return false;
        return move(block, j);
      }
      let j = end + 1;
      while (j < state.rows.length && (!visible(state.rows[j]) || set.has(state.rows[j].originSeq))) j++;
      if (j >= state.rows.length) return false;
      return move(block, j + 1);
    }

    const EDITABLE = { bizTerm: 100, desc: 1000, verifyNote: 400, excludeText: 400 };

    function edit(originSeq, field, value) {
      if (!(field in EDITABLE)) throw new Error('not editable: ' + field);
      return run('edit:' + field, (tx) => {
        const r = row(originSeq);
        const v = field === 'desc' ? (value == null ? null : String(value)) : norm(value);
        if (!r || (r[field] == null ? null : r[field]) === v) return false;
        tx.touch(r);
        r[field] = v;
      }, { normalize: false });
    }

    function setVerify(originSeqs, yn) {
      const v = yn === 'Y' || yn === true ? 'Y' : 'N';
      return run('verify', (tx) => {
        for (const s of originSeqs) {
          const r = row(s);
          if (!r || r.excluded) continue;
          if (r.verify === v && (!needsReview(r) || r.reviewed === 'Y')) continue;
          tx.touch(r);
          r.verify = v;
          if (needsReview(r)) r.reviewed = 'Y';
        }
      }, { normalize: false });
    }

    function markReviewed(originSeq, yn = 'Y') {
      return run('review', (tx) => {
        const r = row(originSeq);
        if (!r || r.reviewed === yn) return false;
        tx.touch(r);
        r.reviewed = yn;
      }, { normalize: false });
    }

    /** phase: an existing phase number, or { name, desc } for a new phase. */
    function assignPhase(originSeqs, phase) {
      return run('assignPhase', (tx) => {
        tx.phases();
        let no = phase;
        if (phase != null && typeof phase === 'object') {
          no = state.phases.reduce((m, p) => Math.max(m, p.no), 0) + 1;
          state.phases.push({ no, name: norm(phase.name) || '구간 ' + no, desc: norm(phase.desc), source: 'USER' });
        }
        for (const s of originSeqs) {
          const r = row(s);
          if (!r || r.phaseNo === no) continue;
          tx.touch(r);
          r.phaseNo = no;
        }
      });
    }

    function renamePhase(no, name, desc) {
      return run('renamePhase', (tx) => {
        const p = state.phases.find((x) => x.no === no);
        if (!p) return false;
        tx.phases();
        if (name !== undefined) p.name = norm(name);
        if (desc !== undefined) p.desc = norm(desc);
        p.source = 'USER';
      }, { normalize: false });
    }

    /** New phase from this included row to the end of its current phase. */
    function splitPhase(originSeq, name) {
      return run('splitPhase', (tx) => {
        const r = row(originSeq);
        if (!r || r.excluded || r.phaseNo == null) return false;
        const old = r.phaseNo;
        const idx = state.rows.indexOf(r);
        const firstOfPhase = state.rows.findIndex((x) => !x.excluded && x.phaseNo === old);
        if (firstOfPhase === idx) return false;
        tx.phases();
        const no = state.phases.reduce((m, p) => Math.max(m, p.no), 0) + 1;
        state.phases.push({ no, name: norm(name) || '구간 ' + no, desc: null, source: 'USER' });
        for (let i = idx; i < state.rows.length; i++) {
          const x = state.rows[i];
          if (x.excluded) continue;
          if (x.phaseNo !== old) break;
          tx.touch(x);
          x.phaseNo = no;
        }
      });
    }

    /** Merges phase `no` into the phase before it. */
    function mergePhase(no) {
      return run('mergePhase', (tx) => {
        const idx = state.phases.findIndex((p) => p.no === no);
        if (idx <= 0) return false;
        const into = state.phases[idx - 1].no;
        tx.phases();
        for (const r of state.rows) {
          if (r.phaseNo !== no) continue;
          tx.touch(r);
          r.phaseNo = into;
        }
      });
    }

    /** verify = Y only for rows whose suggestion is Y; REVIEW rows stay as they are (5.3). */
    function acceptSuggestions(originSeqs) {
      return run('acceptSuggestions', (tx) => {
        for (const s of originSeqs) {
          const r = row(s);
          if (!r || r.excluded || r.suggest !== 'Y' || r.verify === 'Y') continue;
          tx.touch(r);
          r.verify = 'Y';
        }
      }, { normalize: false });
    }

    /** Applies the current AI term/description to a row whose AI value changed (◆). */
    function applyAi(originSeq) {
      return run('applyAi', (tx) => {
        const r = row(originSeq);
        if (!r) return false;
        tx.touch(r);
        if (!blank(r.aiBizTerm)) r.bizTerm = String(r.aiBizTerm).trim().substring(0, 100);
        if (!blank(r.aiDesc)) r.desc = String(r.aiDesc).trim().substring(0, 1000);
        r.flags = r.flags.filter((f) => f !== 'AI_CHANGED');
        if (!r.flags.includes('AI')) r.flags.push('AI');
      }, { normalize: false });
    }

    function editHeader(title, summary) {
      return run('header', (tx) => {
        const t = title === undefined ? state.flow.title : norm(title);
        const s = summary === undefined ? state.flow.summary : summary == null ? null : String(summary);
        if (t === state.flow.title && s === state.flow.summary) return false;
        tx.header();
        state.flow.title = t;
        state.flow.summary = s;
      }, { normalize: false });
    }

    // ---------------------------------------------------------------------------------- queries

    function isModified(r, field) {
      const o = r.origin || {};
      switch (field) {
        case 'bizTerm':
          return !same(r.bizTerm, o.bizTerm);
        case 'desc':
          return !same(r.desc, o.desc);
        case 'verify':
          return (r.verify || 'N') !== (o.verify || 'N');
        case 'phaseNo':
          return (r.phaseNo == null ? null : r.phaseNo) !== (o.phaseNo == null ? null : o.phaseNo);
        case 'order':
          return o.pos != null && state.rows.indexOf(r) !== o.pos;
        default:
          return false;
      }
    }

    function counts() {
      const v = validate(state.rows, state.phases, state.flow.title, opts());
      return {
        review: state.rows.filter((r) => !r.excluded && needsReview(r) && r.reviewed !== 'Y').length,
        errors: v.errors.length,
        warnings: v.warnings.length,
        included: state.rows.filter((r) => !r.excluded).length,
        excluded: state.rows.filter((r) => r.excluded).length,
        verify: state.rows.filter((r) => !r.excluded && r.verify === 'Y').length,
        edited: state.rows.filter((r) => ['bizTerm', 'desc', 'verify', 'phaseNo'].some((f) => isModified(r, f)) || r.excluded).length,
        validation: v,
      };
    }

    let config = Object.assign({}, model.config || {});
    function opts(extra) {
      return Object.assign({
        conflictMustResolve: config.conflictMustResolve !== false,
        requireReasonOnRuleOverride: config.requireReasonOnRuleOverride !== false,
        maxPhases: config.maxPhases || 30,
      }, extra || {});
    }

    function payload(extra) {
      return Object.assign({
        lockVersion: state.lockVersion,
        title: state.flow.title,
        summary: state.flow.summary,
        rows: state.rows.map((r) => ({
          originSeq: r.originSeq,
          bizTerm: norm(r.bizTerm),
          desc: r.desc == null ? null : r.desc,
          verify: r.verify,
          verifyNote: norm(r.verifyNote),
          reviewed: r.reviewed,
          phaseNo: r.phaseNo == null ? null : r.phaseNo,
          excluded: !!r.excluded,
          excludeReason: r.excluded ? r.excludeReason : null,
          excludeText: r.excluded ? norm(r.excludeText) : null,
          flags: (r.flags || []).slice(),
        })),
        phases: clonePhases(state.phases),
      }, extra || {});
    }

    /** Server accepted a save: new lockVersion, nothing dirty (history is kept). */
    function saved(lockVersion, uflowId) {
      state.lockVersion = lockVersion;
      if (uflowId != null) state.uflowId = uflowId;
      state.dirty = false;
      emit('saved', { lockVersion });
    }

    /** Local backup restore (8.6): replaces rows/phases/header by a payload taken from this model. */
    function load(p) {
      run('restoreBackup', (tx) => {
        tx.order();
        tx.phases();
        tx.header();
        const map = new Map(p.rows.map((x) => [x.originSeq, x]));
        for (const r of state.rows) {
          const x = map.get(r.originSeq);
          if (!x) continue;
          tx.touch(r);
          Object.assign(r, {
            bizTerm: x.bizTerm, desc: x.desc, verify: x.verify, verifyNote: x.verifyNote, reviewed: x.reviewed,
            phaseNo: x.phaseNo, excluded: x.excluded, excludeReason: x.excludeReason, excludeText: x.excludeText,
            flags: (x.flags || []).slice(),
          });
        }
        const order = p.rows.map((x) => bySeq.get(x.originSeq)).filter(Boolean);
        for (const r of state.rows) if (!order.includes(r)) order.push(r);
        state.rows = order;
        state.phases = clonePhases(p.phases || []);
        state.flow.title = p.title;
        state.flow.summary = p.summary;
      }, { normalize: false });
    }

    return {
      state,
      on(type, fn) {
        (listeners[type] = listeners[type] || []).push(fn);
      },
      row,
      rows: () => state.rows,
      phases: () => state.phases,
      setReadOnly(v) {
        state.readOnly = !!v;
        emit('mode', { readOnly: state.readOnly });
      },
      setConfig(c) {
        config = Object.assign({}, c || {});
      },
      descendants,
      // commands
      exclude,
      restore: restoreRow,
      move,
      shift,
      edit,
      setVerify,
      markReviewed,
      assignPhase,
      renamePhase,
      splitPhase,
      mergePhase,
      acceptSuggestions,
      applyAi,
      editHeader,
      load,
      undo,
      redo,
      canUndo: () => state.history.undo.length > 0,
      canRedo: () => state.history.redo.length > 0,
      // queries
      toStructure: () => toStructure(state.flow, state.rows, state.phases),
      validate: (extra) => validate(state.rows, state.phases, state.flow.title, opts(extra)),
      counts,
      isModified,
      needsReview,
      payload,
      saved,
    };
  }

  return { create, toStructure, label, validate, needsReview, suggestOf, verifiable, normalizePhases, REASONS, REASON_LABEL, method };
});
