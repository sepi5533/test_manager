/**
 * Tabulator grid of the step-3 editor (step3_human_loop_design_plan 6.3, 6.4, 6.6). The grid is a view:
 * every edit becomes a FlowModel command and the grid is redrawn from the model on 'change'. Values are
 * inserted as text (formatters build DOM nodes), never as HTML.
 *
 *   const grid = FlowGrid.create('#uf-grid', model, { onSelect(originSeq), onExcludeRequest(seqs) });
 */
const FlowGrid = (() => {
  const el = (tag, cls, text) => {
    const e = document.createElement(tag);
    if (cls) e.className = cls;
    if (text != null) e.textContent = text;
    return e;
  };

  function create(selector, model, handlers = {}) {
    let showExcluded = false;
    let selectedSeq = null;
    let readOnly = model.state.readOnly;
    const container = document.querySelector(selector);
    container.tabIndex = 0;

    function phaseName(no) {
      const p = model.phases().find((x) => x.no === no);
      return p ? p.name : no == null ? '' : '#' + no;
    }

    function view() {
      const rows = model.rows();
      const rootDepth = rows.length ? Math.min(...rows.map((r) => r.originDepth)) : 0;
      const out = [];
      let seq = 0;
      let prevPhase;
      let band = 0;
      rows.forEach((r, idx) => {
        if (!r.excluded) seq++;
        if (r.excluded && !showExcluded) return;
        let phaseStart = false;
        if (!r.excluded && r.phaseNo !== prevPhase) {
          phaseStart = true;
          band++;
          prevPhase = r.phaseNo;
        }
        out.push({
          id: r.originSeq,
          originSeq: r.originSeq,
          seq: r.excluded ? null : seq,
          idx,
          indent: Math.max(0, r.originDepth - rootDepth),
          phaseNo: r.phaseNo,
          phaseStart,
          band,
          bizTerm: r.bizTerm,
          desc: r.desc,
          verify: r.verify,
          stepType: r.stepType,
          callKind: r.callKind,
          sqlType: r.sqlType,
          tables: r.tables,
          className: r.className,
          methodName: r.methodName,
          ruleVerify: r.ruleVerify,
          verifyReason: r.verifyReason,
          excluded: !!r.excluded,
          excludeReason: r.excludeReason,
        });
      });
      return out;
    }

    const editable = (cell) => !readOnly && !cell.getRow().getData().excluded;

    function termFormatter(cell) {
      const d = cell.getRow().getData();
      const r = model.row(d.originSeq);
      const s = el('span', 'uf-cell-term');
      s.style.setProperty('--d', d.indent);
      if (d.indent > 0) s.appendChild(document.createTextNode('└ '));
      if (r.bizTerm) s.appendChild(document.createTextNode(r.bizTerm));
      else s.appendChild(el('span', 'ph', r.methodName || r.stepName || ''));
      if (model.isModified(r, 'bizTerm')) s.classList.add('uf-mod');
      s.title = (r.bizTerm || '') + (model.isModified(r, 'bizTerm') ? '\nAI 원값: ' + (r.origin.bizTerm || '(없음)') : '');
      return s;
    }

    function descFormatter(cell) {
      const r = model.row(cell.getRow().getData().originSeq);
      const s = el('span', 'uf-cell-desc', r.desc || '');
      if (!r.desc && !r.excluded) {
        s.textContent = '(설명 필수)';
        s.style.color = 'var(--fail)';
      }
      if (model.isModified(r, 'desc')) s.classList.add('uf-mod');
      s.title = (r.desc || '') + (model.isModified(r, 'desc') ? '\n\n원값: ' + (r.origin.desc || '') : '');
      return s;
    }

    function verifyFormatter(cell) {
      const r = model.row(cell.getRow().getData().originSeq);
      const wrap = el('span');
      const box = document.createElement('input');
      box.type = 'checkbox';
      box.checked = r.verify === 'Y';
      box.disabled = readOnly || r.excluded;
      box.setAttribute('aria-label', '검증 포인트');
      box.dataset.testid = 'uf-grid-verify-' + r.originSeq;
      box.addEventListener('click', (e) => {
        e.stopPropagation();
        model.setVerify([r.originSeq], box.checked ? 'Y' : 'N');
      });
      wrap.appendChild(box);
      if (r.ruleVerify === 'Y' && r.verify === 'N' && !r.excluded && !r.verifyNote) {
        wrap.classList.add('uf-verify-bad');
        wrap.title = '규칙 검증 대상(' + (r.verifyReason || '') + ') 해제 — 상세 패널에 사유 필요';
      }
      if (model.isModified(r, 'verify')) wrap.classList.add('uf-mod');
      return wrap;
    }

    function warnFormatter(cell) {
      const r = model.row(cell.getRow().getData().originSeq);
      const box = el('span');
      if (model.needsReview(r)) {
        const done = r.reviewed === 'Y';
        const i = el('span', 'uf-icon ' + (done ? 'done' : 'review'), done ? '√' : '△');
        const why = [];
        if (r.flags.includes('NEW')) why.push('재기준화 신규 단계');
        if (r.flags.includes('MOD')) why.push('재기준화로 규칙·SQL이 바뀐 단계');
        if (r.conflict === 'Y') why.push('규칙 ' + r.ruleVerify + ' · AI 판단 충돌');
        if (r.suggest === 'REVIEW') why.push('AI 제안: 검토 필요');
        i.title = why.join('\n') + (done ? '\n(판단 완료)' : '\n클릭: 현재 판단 유지로 판단 완료');
        i.dataset.testid = 'uf-grid-review-' + r.originSeq;
        if (!done && !readOnly) {
          i.addEventListener('click', (e) => {
            e.stopPropagation();
            model.markReviewed(r.originSeq);
          });
        }
        box.appendChild(i);
      }
      if (r.flags.includes('AI_CHANGED')) {
        const a = el('span', 'uf-icon ai', ' ◆');
        a.title = 'AI 결과가 바뀜 (상세 패널 [변경 내역]에서 AI 값 적용)';
        box.appendChild(a);
      }
      if (String(r.confidence || '').toUpperCase() === 'LOW') {
        const l = el('span', 'uf-icon review', ' L');
        l.title = 'AI 신뢰도 낮음 — 설명 검토';
        box.appendChild(l);
      }
      return box;
    }

    function statusFormatter(cell) {
      const r = model.row(cell.getRow().getData().originSeq);
      const box = el('span', 'uf-flag');
      if (r.flags.includes('NEW')) box.appendChild(el('span', 'badge b-new', 'NEW'));
      if (r.flags.includes('MOD')) box.appendChild(el('span', 'badge b-warn', '변경'));
      if (r.flags.includes('AI')) box.appendChild(el('span', 'badge b-ai', 'AI 반영'));
      const edited = ['bizTerm', 'desc', 'verify', 'phaseNo', 'order'].filter((f) => model.isModified(r, f));
      if (edited.length) {
        const m = el('span', null, ' ●');
        m.style.color = '#2563eb';
        m.title = '수정됨: ' + edited.join(', ');
        box.appendChild(m);
      }
      return box;
    }

    const columns = [
      { rowHandle: true, formatter: 'handle', headerSort: false, frozen: true, width: 28, minWidth: 28, resizable: false },
      { title: '#', field: 'seq', width: 62, headerSort: false, formatter: (c) => {
        const d = c.getRow().getData();
        const s = el('span', null, d.seq == null ? '-' : String(d.seq));
        if (d.seq !== d.originSeq) s.appendChild(el('span', 'uf-seq-orig', '원 ' + d.originSeq));
        return s;
      } },
      { title: '구간', field: 'phaseNo', width: 110, headerSort: false, formatter: (c) => {
        const d = c.getRow().getData();
        if (d.excluded) return el('span', 'muted', '');
        const s = el('span', null, d.phaseStart ? (d.phaseNo == null ? '(없음)' : d.phaseNo + '. ' + phaseName(d.phaseNo)) : '');
        s.title = d.phaseNo == null ? '' : d.phaseNo + '. ' + phaseName(d.phaseNo);
        if (model.isModified(model.row(d.originSeq), 'phaseNo')) s.classList.add('uf-mod');
        return s;
      } },
      { title: '단계명(업무 용어)', field: 'bizTerm', minWidth: 170, widthGrow: 2, headerSort: false, formatter: termFormatter,
        editor: 'input', editable, editorParams: { elementAttributes: { maxlength: '100' } } },
      { title: '설명', field: 'desc', minWidth: 200, widthGrow: 3, headerSort: false, formatter: descFormatter, variableHeight: true,
        editor: 'textarea', editable, editorParams: { elementAttributes: { maxlength: '1000' } } },
      { title: '검증', field: 'verify', width: 58, hozAlign: 'center', headerSort: false, formatter: verifyFormatter },
      { title: '!', field: 'warn', width: 50, hozAlign: 'center', headerSort: false, formatter: warnFormatter },
      { title: '유형', field: 'stepType', width: 100, headerSort: false, formatter: (c) => {
        const d = c.getRow().getData();
        const s = el('span', null, d.stepType || '');
        s.title = (d.stepType || '') + ' / ' + (d.callKind || '');
        return s;
      } },
      { title: 'SQL·테이블', field: 'sqlType', width: 150, headerSort: false, formatter: (c) => {
        const d = c.getRow().getData();
        const txt = d.sqlType ? d.sqlType + ' ' + (d.tables || []).join(', ') : '';
        const s = el('span', null, txt);
        s.title = txt;
        return s;
      } },
      { title: '클래스.메서드', field: 'className', width: 220, visible: false, headerSort: false, formatter: (c) => {
        const d = c.getRow().getData();
        return el('span', null, (d.className || '') + '.' + (d.methodName || ''));
      } },
      { title: '규칙', field: 'ruleVerify', width: 110, visible: false, headerSort: false, formatter: (c) => {
        const d = c.getRow().getData();
        return el('span', null, d.ruleVerify + (d.verifyReason ? ' ' + d.verifyReason : ''));
      } },
      { title: '상태', field: 'flags', width: 100, headerSort: false, formatter: statusFormatter },
      { title: '제외 사유', field: 'excludeReason', width: 100, visible: false, headerSort: false, formatter: (c) => {
        const d = c.getRow().getData();
        if (!d.excluded) return el('span', null, '');
        const r = model.row(d.originSeq);
        const b = el('span', 'badge b-none', (FlowModel.REASON_LABEL[d.excludeReason] || d.excludeReason));
        b.title = r.excludeText || '';
        const box = el('span');
        box.appendChild(b);
        if (!readOnly) {
          const btn = el('button', 'btn-sec btn-sm', '복원');
          btn.dataset.testid = 'uf-grid-restore-' + d.originSeq;
          btn.addEventListener('click', (e) => {
            e.stopPropagation();
            model.restore(d.originSeq);
          });
          box.appendChild(btn);
        }
        return box;
      } },
    ];

    const table = new Tabulator(selector, {
      data: view(),
      index: 'id',
      layout: 'fitColumns',
      height: '100%',
      movableRows: !readOnly,
      selectableRows: true,
      selectableRowsRangeMode: 'click',
      editTriggerEvent: 'dblclick',
      keybindings: false,
      columns,
      placeholder: '단계 없음',
      rowFormatter(row) {
        const d = row.getData();
        const r = model.row(d.originSeq);
        const e = row.getElement();
        e.dataset.originSeq = String(d.originSeq);
        e.classList.toggle('uf-excluded', d.excluded);
        e.classList.toggle('uf-review', !d.excluded && model.needsReview(r) && r.reviewed !== 'Y');
        e.classList.toggle('uf-selected', d.originSeq === selectedSeq);
        e.classList.toggle('uf-phase-a', !d.excluded && d.band % 2 === 1);
        e.classList.toggle('uf-phase-b', !d.excluded && d.band % 2 === 0);
      },
    });

    let built = false;
    table.on('tableBuilt', () => {
      built = true;
      if (readOnly) container.classList.add('uf-readonly');
    });

    table.on('cellEdited', (cell) => {
      const d = cell.getRow().getData();
      const field = cell.getField();
      model.edit(d.originSeq, field, cell.getValue());
    });

    table.on('rowMoved', (row) => {
      const d = row.getData();
      const prev = row.getPrevRow();
      const rows = model.rows();
      let toIndex;
      if (prev) toIndex = rows.findIndex((r) => r.originSeq === prev.getData().originSeq) + 1;
      else {
        const next = row.getNextRow();
        toIndex = next ? rows.findIndex((r) => r.originSeq === next.getData().originSeq) : rows.length;
      }
      const moved = (table.getSelectedData() || []).map((x) => x.originSeq);
      const seqs = moved.includes(d.originSeq) && moved.length > 1 ? moved : [d.originSeq];
      if (!model.move(seqs, toIndex)) refresh();
    });

    table.on('rowClick', (e, row) => {
      select(row.getData().originSeq, false);
    });

    function refresh() {
      if (!built) return;
      table.replaceData(view()).then(() => {
        if (selectedSeq != null) {
          const r = table.getRow(selectedSeq);
          if (r) r.getElement().classList.add('uf-selected');
        }
      });
    }

    function select(originSeq, scroll = true) {
      selectedSeq = originSeq;
      table.getRows().forEach((r) => r.getElement().classList.toggle('uf-selected', r.getData().originSeq === originSeq));
      const r = table.getRow(originSeq);
      if (r && scroll) table.scrollToRow(r, 'center', false).catch(() => {});
      if (handlers.onSelect) handlers.onSelect(originSeq);
    }

    function visibleOrder() {
      return table.getRows('active').map((r) => r.getData().originSeq);
    }

    function selectedSeqs() {
      const sel = (table.getSelectedData() || []).map((x) => x.originSeq);
      if (!sel.length && selectedSeq != null) return [selectedSeq];
      if (selectedSeq != null && !sel.includes(selectedSeq)) sel.push(selectedSeq);
      return sel;
    }

    // keyboard (6.6): ↑↓ select, Space verify, Delete exclude, Alt+↑↓ move (Shift: with descendants)
    container.addEventListener('keydown', (e) => {
      if (e.target.closest('input, textarea, select')) return;
      const order = visibleOrder();
      const i = order.indexOf(selectedSeq);
      if ((e.key === 'ArrowDown' || e.key === 'ArrowUp') && !e.altKey) {
        const j = e.key === 'ArrowDown' ? Math.min(order.length - 1, i + 1) : Math.max(0, i - 1);
        if (order[j] != null) select(order[j]);
        e.preventDefault();
      } else if ((e.key === 'ArrowDown' || e.key === 'ArrowUp') && e.altKey && selectedSeq != null && !readOnly) {
        model.shift(selectedSeq, e.key === 'ArrowDown' ? 1 : -1, e.shiftKey, showExcluded);
        e.preventDefault();
      } else if (e.key === ' ' && selectedSeq != null && !readOnly) {
        const r = model.row(selectedSeq);
        model.setVerify(selectedSeqs(), r.verify === 'Y' ? 'N' : 'Y');
        e.preventDefault();
      } else if (e.key === 'Delete' && selectedSeq != null && !readOnly) {
        if (handlers.onExcludeRequest) handlers.onExcludeRequest(selectedSeqs(), false);
        e.preventDefault();
      } else if (e.key === 'Enter' && selectedSeq != null && !readOnly) {
        const r = table.getRow(selectedSeq);
        if (r) r.getCell('bizTerm').edit();
        e.preventDefault();
      }
    });

    model.on('change', refresh);

    return {
      table,
      refresh,
      select,
      selected: () => selectedSeq,
      selectedSeqs,
      clearSelection: () => table.deselectRow(),
      setShowExcluded(v) {
        showExcluded = !!v;
        if (built) {
          if (showExcluded) table.showColumn('excludeReason');
          else table.hideColumn('excludeReason');
        }
        refresh();
      },
      setReadOnly(v) {
        readOnly = !!v;
        container.classList.toggle('uf-readonly', readOnly);
        refresh();
      },
      toggleColumn(field) {
        table.toggleColumn(field);
      },
      focus: () => container.focus(),
      destroy() {
        try {
          table.destroy();
        } catch (e) {
          /* already gone */
        }
      },
    };
  }

  return { create };
})();
