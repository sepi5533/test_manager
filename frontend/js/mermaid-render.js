/**
 * Deterministic Mermaid sequence diagram from a flow structure
 * (step2_code_analysis_agent_design_plan 10.3). A port of the backend MermaidRenderer, kept
 * rule-for-rule identical so that the step-3 editor redraws a diagram after the user edits a
 * phase or a label without a server round trip. The backend test MermaidParityTest compares
 * both outputs.
 *
 * structure = {
 *   entryType, httpMethod, url,
 *   ui:     [{ menuPath, role, event }],
 *   steps:  [{ seq, parent, depth, className, name, kind, sqlType, tables: [], label, suggest }],
 *   phases: [{ no, name, fromSeq, toSeq }]
 * }
 *
 * MermaidRender.render(structure, { maxDepth = 4, maxSteps = 150, onlyPhase = null, highlightSeq = null }) → string
 * MermaidRender.renderWithMap(structure, opts) → { text, parts: [[seq of each message in order], …] }
 *
 * highlightSeq (step3 7.4) wraps the message of that step in a yellow rect. With the default null the
 * output is byte-identical to the backend MermaidRenderer (MermaidParityTest).
 */
const MermaidRender = (() => {
  const PART_SEPARATOR = '%% ---- part ';
  const COLORS = ['rgb(238,243,251)', 'rgb(255,244,229)'];

  const isDb = (n) => n.kind === 'MAPPER' || n.kind === 'JPA_REPO' || n.kind === 'JDBC';
  const isExt = (n) => ['HTTP', 'MQ_SEND', 'MAIL', 'EXT_IF'].includes(n.kind);
  const isWrite = (n) => isExt(n) || (n.sqlType != null && n.sqlType.toUpperCase() !== 'SELECT');
  const contains = (p, seq) => seq >= p.fromSeq && seq <= p.toSeq;
  const blank = (s) => s == null || s.trim() === '';

  /** No statement separators, entities or line breaks in a label or alias. */
  function esc(s) {
    if (s == null) return '';
    return String(s)
      .replace(/[\r\n]/g, ' ')
      .replace(/;/g, ',')
      .replace(/#/g, '.')
      .replace(/</g, '‹')
      .replace(/>/g, '›')
      .replace(/"/g, "'")
      .replace(/%%/g, '%')
      .replace(/\s+/g, ' ')
      .trim();
  }

  function participants(f) {
    const idByKey = new Map();
    const labelById = new Map();
    let p = 0;
    let x = 0;
    const dbLabel = () => {
      const tables = [];
      for (const n of f.steps) {
        if (isDb(n) && n.tables) for (const t of n.tables) if (!tables.includes(t)) tables.push(t);
      }
      if (!tables.length) return 'DB';
      return 'DB(' + tables.slice(0, 3).join(', ') + (tables.length > 3 ? ' 외 ' + (tables.length - 3) : '') + ')';
    };
    return {
      of(n) {
        const cls = n.className == null ? n.name : n.className;
        let key;
        let label;
        if (isDb(n)) {
          key = 'DB';
          label = dbLabel();
        } else if (isExt(n)) {
          key = 'X:' + cls;
          label = '외부: ' + cls;
        } else {
          key = 'C:' + cls;
          label = cls;
        }
        let id = idByKey.get(key);
        if (id == null) {
          id = key === 'DB' ? 'DB' : key.startsWith('X:') ? 'X' + ++x : 'P' + ++p;
          idByKey.set(key, id);
          labelById.set(id, label);
        }
        return id;
      },
      declared: () => labelById,
      actorLabel() {
        const ui = f.ui || [];
        if (ui.length) {
          const first = '화면: ' + ui[0].menuPath;
          return ui.length > 1 ? first + ' 외 ' + (ui.length - 1) + '개' : first;
        }
        return '호출자 (' + (f.entryType == null ? 'ENTRY' : f.entryType) + ')';
      },
    };
  }

  function render(f, opts = {}) {
    return renderWithMap(f, opts).text;
  }

  function renderWithMap(f, opts = {}) {
    const maxDepth = opts.maxDepth ?? 4;
    const highlightSeq = opts.highlightSeq ?? null;
    const maxSteps = opts.maxSteps ?? 150;
    const onlyPhase = opts.onlyPhase ?? null;
    let visible = f.steps.filter((n) => n.depth <= maxDepth);
    let phases = f.phases || [];
    if (onlyPhase != null) {
      phases = phases.filter((p) => p.no === onlyPhase);
      visible = visible.filter((n) => phases.some((p) => contains(p, n.seq)));
    }
    const parts = [];
    if (visible.length > maxSteps && phases.length > 1) {
      let cur = [];
      let count = 0;
      for (const p of phases) {
        const n = visible.filter((s) => contains(p, s.seq)).length;
        if (cur.length && count + n > maxSteps) {
          parts.push(cur);
          cur = [];
          count = 0;
        }
        cur.push(p);
        count += n;
      }
      parts.push(cur);
    } else {
      parts.push(phases);
    }
    let out = '';
    const maps = [];
    parts.forEach((ps, i) => {
      if (parts.length > 1) out += PART_SEPARATOR + (i + 1) + '/' + parts.length + ' ----\n';
      const emitted = [];
      out += diagram(f, maxDepth, ps, parts.length > 1 || onlyPhase != null, highlightSeq, emitted);
      maps.push(emitted);
      if (i + 1 < parts.length) out += '\n';
    });
    return { text: out, parts: maps };
  }

  function diagram(f, maxDepth, phases, restrict, highlightSeq = null, emitted = []) {
    const bySeq = new Map(f.steps.map((n) => [n.seq, n]));
    const parentOf = (n) => (n.parent == null ? null : bySeq.get(n.parent) ?? null);
    const parts = participants(f);
    const steps = f.steps.filter((n) => !restrict || phases.some((p) => contains(p, n.seq)));
    for (const n of steps) {
      if (n.depth <= maxDepth) {
        parts.of(n);
        const parent = parentOf(n);
        if (parent) parts.of(parent);
      }
    }
    let sb = 'sequenceDiagram\n  autonumber\n';
    sb += '  actor U as ' + esc(parts.actorLabel()) + '\n';
    for (const [id, label] of parts.declared()) sb += '  participant ' + id + ' as ' + esc(label) + '\n';

    const phaseOf = (seq) => phases.find((p) => contains(p, seq)) ?? null;
    const visibleAncestor = (n) => {
      let cur = n;
      while (cur && cur.depth > maxDepth) cur = parentOf(cur);
      return cur;
    };
    const span = (ph) => {
      const used = new Set();
      for (const n of steps) {
        if (!contains(ph, n.seq) || n.depth > maxDepth) continue;
        const parent = parentOf(n);
        used.add(parent ? parts.of(parent) : 'U');
        used.add(parts.of(n));
      }
      const hit = ['U', ...parts.declared().keys()].filter((id) => used.has(id));
      if (!hit.length) return ['U', null];
      return [hit[0], hit.length > 1 ? hit[hit.length - 1] : null];
    };

    let colour = 0;
    let open = null;
    let hidden = 0;
    let hiddenAnchor = null;
    const flushHidden = () => {
      if (hidden > 0) {
        sb += '  Note over ' + hiddenAnchor + ': …(' + hidden + '단계 생략)\n';
        hidden = 0;
      }
    };
    for (const n of steps) {
      const ph = phaseOf(n.seq);
      if (ph !== open) {
        flushHidden();
        if (open) sb += '  end\n';
        if (ph) {
          sb += '  rect ' + COLORS[colour++ % COLORS.length] + '\n';
          const [a, b] = span(ph);
          const verify = steps.some((s) => contains(ph, s.seq) && s.suggest === 'Y');
          sb += '  Note over ' + a + (b == null ? '' : ',' + b) + ': ' + ph.no + '. ' + esc(ph.name) + (verify ? ' [검증]' : '') + '\n';
        }
        open = ph;
      }
      if (n.depth > maxDepth) {
        const anchor = visibleAncestor(n);
        const a = anchor ? parts.of(anchor) : 'U';
        if (hidden > 0 && a !== hiddenAnchor) flushHidden();
        hiddenAnchor = a;
        hidden++;
        continue;
      }
      flushHidden();
      const parent = parentOf(n);
      const from = parent ? parts.of(parent) : 'U';
      const to = parts.of(n);
      let label = blank(n.label) ? n.name : n.label;
      if (!parent && f.url != null) {
        const ev = (f.ui || []).map((u) => u.event).find((e) => !blank(e)) ?? null;
        label = (ev == null ? '' : ev + ' → ') + label + ' (' + (f.httpMethod == null ? '' : f.httpMethod + ' ') + f.url + ')';
      }
      const hl = highlightSeq != null && n.seq === highlightSeq;
      if (hl) sb += '  rect rgba(255,214,0,0.35)\n';
      sb += '  ' + from + (isWrite(n) ? '-)' : '->>') + to + ': ' + esc(label) + (n.suggest === 'Y' ? ' [검증]' : '') + '\n';
      emitted.push(n.seq);
      if (n.suggest === 'REVIEW') sb += '  Note right of ' + to + ': 검토 필요\n';
      if (hl) sb += '  end\n';
    }
    flushHidden();
    if (open) sb += '  end\n';
    return sb;
  }

  return { render, renderWithMap, esc, PART_SEPARATOR };
})();

if (typeof module !== 'undefined' && module.exports) {
  module.exports = MermaidRender;
}
