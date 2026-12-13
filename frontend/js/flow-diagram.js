/**
 * Live Mermaid diagram of the step-3 editor (step3_human_loop_design_plan 7.3, 7.4):
 * model.toStructure() → MermaidRender.renderWithMap() → mermaid.render(), debounced; a render token
 * drops results of renders that finished late; on a render error the last good SVG stays and an error
 * strip is shown. Clicking a message selects its grid row; the selected row is highlighted (highlightSeq).
 *
 *   const d = FlowDiagram.create({ model, view, error, tabs, onPick, debounceMs, maxSteps });
 *   d.schedule(); d.setOptions({ maxDepth, onlyPhase }); d.highlight(originSeq);
 */
const FlowDiagram = (() => {
  let initialized = false;

  function init() {
    if (initialized || typeof mermaid === 'undefined') return;
    mermaid.initialize({
      startOnLoad: false,
      securityLevel: 'strict',
      theme: 'neutral',
      sequence: { useMaxWidth: false, showSequenceNumbers: true },
      maxTextSize: 200000,
    });
    initialized = true;
  }

  function splitParts(text) {
    const sep = MermaidRender.PART_SEPARATOR;
    if (!text.startsWith(sep)) return [text];
    return text
      .split(new RegExp('^' + sep.replace(/[.*+?^${}()|[\]\\]/g, '\\$&') + '\\d+/\\d+ ----\\n', 'm'))
      .filter((s) => s.trim() !== '')
      .map((s) => s.replace(/\n$/, '\n'));
  }

  function create(cfg) {
    init();
    const model = cfg.model;
    const view = cfg.view;
    const errorEl = cfg.error;
    const tabsEl = cfg.tabs;
    let maxDepth = cfg.maxDepth ?? 4;
    let onlyPhase = null;
    const maxSteps = cfg.maxSteps ?? 150;
    const debounceMs = cfg.debounceMs ?? 300;
    let highlightOrigin = null;
    let part = 0;
    let token = 0;
    let timer = null;
    let lastText = '';
    let lastParts = [];
    let lastMap = [];
    let lastStructure = null;
    let scale = 1;
    let lastGoodSvg = null;

    function seqOfOrigin(originSeq) {
      if (originSeq == null) return null;
      let seq = 0;
      for (const r of model.rows()) {
        if (r.excluded) continue;
        seq++;
        if (r.originSeq === originSeq) return seq;
      }
      return null;
    }

    function originOfSeq(seq) {
      let n = 0;
      for (const r of model.rows()) {
        if (r.excluded) continue;
        n++;
        if (n === seq) return r.originSeq;
      }
      return null;
    }

    function schedule(immediate) {
      clearTimeout(timer);
      timer = setTimeout(render, immediate ? 0 : debounceMs);
    }

    async function render() {
      const my = ++token;
      const t0 = performance.now();
      let text;
      let map;
      try {
        lastStructure = model.toStructure();
        const out = MermaidRender.renderWithMap(lastStructure, { maxDepth, maxSteps, onlyPhase, highlightSeq: seqOfOrigin(highlightOrigin) });
        text = out.text;
        map = out.parts;
      } catch (e) {
        showError('구조 변환 실패: ' + e.message);
        return;
      }
      lastText = text;
      lastParts = splitParts(text);
      lastMap = map;
      if (part >= lastParts.length) part = 0;
      renderTabs();
      if (typeof mermaid === 'undefined') {
        showError('mermaid 라이브러리를 불러오지 못함 (vendor/mermaid/mermaid.min.js)');
        return;
      }
      try {
        const res = await mermaid.render('uf-svg-' + my, lastParts[part]);
        if (my !== token) return; // a newer render started meanwhile
        view.innerHTML = res.svg; // mermaid output (securityLevel strict); labels escaped by MermaidRender.esc
        lastGoodSvg = res.svg;
        hideError();
        applyScale();
        bind();
        if (cfg.onRendered) cfg.onRendered({ ms: Math.round(performance.now() - t0), steps: lastStructure.steps.length });
      } catch (e) {
        if (my !== token) return;
        console.error('Mermaid render failed. Script:\n' + lastParts[part], e);
        if (lastGoodSvg && !view.firstChild) view.innerHTML = lastGoodSvg;
        showError('다이어그램 렌더 실패: ' + String(e.message || e).split('\n')[0] + ' — 스크립트 복사로 확인');
      } finally {
        document.querySelectorAll('#duf-svg-' + my + ', #uf-svg-' + my).forEach((n) => {
          if (!view.contains(n)) n.remove();
        });
      }
    }

    function renderTabs() {
      if (!tabsEl) return;
      tabsEl.textContent = '';
      if (lastParts.length <= 1) return;
      lastParts.forEach((_, i) => {
        const b = document.createElement('button');
        b.type = 'button';
        b.textContent = '파트 ' + (i + 1) + '/' + lastParts.length;
        b.className = i === part ? 'on' : '';
        b.dataset.testid = 'uf-diagram-part-' + (i + 1);
        b.addEventListener('click', () => {
          part = i;
          schedule(true);
        });
        tabsEl.appendChild(b);
      });
    }

    function bind() {
      const seqs = lastMap[part] || [];
      view.querySelectorAll('.messageText').forEach((t, i) => {
        const seq = seqs[i];
        if (seq == null) return;
        t.addEventListener('click', () => {
          const o = originOfSeq(seq);
          if (o != null && cfg.onPick) cfg.onPick(o);
        });
      });
      view.querySelectorAll('.noteText').forEach((t) => {
        const m = /^(\d+)\. /.exec(t.textContent || '');
        if (!m || !lastStructure) return;
        const ph = lastStructure.phases.find((p) => p.no === Number(m[1]));
        if (!ph) return;
        t.style.cursor = 'pointer';
        t.addEventListener('click', () => {
          const o = originOfSeq(ph.fromSeq);
          if (o != null && cfg.onPick) cfg.onPick(o);
        });
      });
    }

    function showError(msg) {
      if (!errorEl) return;
      errorEl.textContent = msg;
      errorEl.classList.remove('hidden');
    }

    function hideError() {
      if (errorEl) errorEl.classList.add('hidden');
    }

    function applyScale() {
      const svg = view.querySelector('svg');
      if (svg) svg.style.transform = 'scale(' + scale + ')';
    }

    function fit() {
      const svg = view.querySelector('svg');
      if (!svg) return;
      const w = svg.getBBox ? svg.getBBox().width : svg.clientWidth;
      scale = w > 0 ? Math.min(1.5, Math.max(0.2, (view.clientWidth - 16) / w)) : 1;
      applyScale();
    }

    return {
      schedule,
      renderNow: () => schedule(true),
      setOptions(o) {
        if (o.maxDepth != null) maxDepth = o.maxDepth;
        if ('onlyPhase' in o) onlyPhase = o.onlyPhase;
        part = 0;
        schedule(true);
      },
      highlight(originSeq) {
        if (highlightOrigin === originSeq) return;
        highlightOrigin = originSeq;
        clearTimeout(timer);
        timer = setTimeout(render, 60); // selection only: no debounce (7.4)
      },
      zoom(f) {
        scale = Math.min(3, Math.max(0.2, scale * f));
        applyScale();
      },
      fit,
      script: () => lastText,
      svg: () => view.querySelector('svg'),
      exportSvg(name) {
        const svg = view.querySelector('svg');
        if (!svg) return;
        const blob = new Blob([new XMLSerializer().serializeToString(svg)], { type: 'image/svg+xml' });
        const a = document.createElement('a');
        a.href = URL.createObjectURL(blob);
        a.download = name || 'flow.svg';
        a.click();
        setTimeout(() => URL.revokeObjectURL(a.href), 1000);
      },
    };
  }

  /** One-off render of a stored Mermaid script into an element (versions page). */
  async function renderText(el, text, id) {
    init();
    const first = splitParts(text)[0] || text;
    try {
      const res = await mermaid.render(id || 'uf-static-' + Math.random().toString(36).slice(2), first);
      el.innerHTML = res.svg;
    } catch (e) {
      el.textContent = '렌더 실패: ' + String(e.message || e).split('\n')[0];
    }
  }

  return { create, renderText, splitParts };
})();
