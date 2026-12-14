/**
 * Source explorer dialog of the work-order screen: browses server directories through
 * GET /api/v1/workbench/source-browser (names only, under analyzer.source.allowed-local-roots) and
 * resolves with the chosen absolute path, or null. SourceExplorer.open(initialPath, { hint, title }).
 * File picker mode: SourceExplorer.open(initialFile, { files: ['pdf', 'md'] }) also lists the files of those
 * extensions (names and sizes only) and resolves with the chosen file path.
 */
const SourceExplorer = (() => {
  const { el, button } = Tg;
  const MARK = { MAVEN: 'Maven', GRADLE: 'Gradle', GIT: 'Git', SVN: 'SVN', JAVA_SRC: 'Java', WEBAPP: 'Web', NODE: 'Node' };

  function badges(markers) {
    const s = el('span');
    for (const m of markers || []) s.appendChild(el('span', 'badge ' + (m === 'JAVA_SRC' || m === 'WEBAPP' ? 'b-confirmed' : 'b-none'), MARK[m] || m));
    return s;
  }

  function size(n) {
    if (n == null || n < 0) return '';
    return n < 1024 ? n + ' B' : n < 1048576 ? (n / 1024).toFixed(1) + ' KB' : (n / 1048576).toFixed(1) + ' MB';
  }

  function open(initial, opts = {}) {
    const fileMode = Array.isArray(opts.files) && opts.files.length > 0;
    let start = initial || null;
    if (fileMode && start && /\.[A-Za-z0-9]{1,6}$/.test(start)) start = start.replace(/[\\/][^\\/]*$/, '') || null;
    return new Promise((resolve) => {
      const body = el('div', 'se');
      const bar = el('div', 'toolbar');
      const pathInput = Tg.input('text', initial || '', { placeholder: '경로 직접 입력 후 Enter', size: 60 });
      pathInput.dataset.testid = 'se-path';
      const up = button('↑ 상위', 'btn-sm btn-sec', () => current && current.parent && load(current.parent), 'se-up');
      const home = button('루트', 'btn-sm btn-sec', () => load(null), 'se-roots');
      bar.append(home, up, pathInput, button('이동', 'btn-sm btn-sec', () => load(pathInput.value.trim() || null)));
      const info = el('div', 'tg-meta');
      const list = el('div', 'se-list');
      list.dataset.testid = 'se-list';
      const err = el('div', 'tg-err');
      body.append(bar, info, err, list);
      if (opts.hint) body.appendChild(el('p', 'muted', opts.hint));
      let current = null;
      let chosen = null;

      async function load(path) {
        err.textContent = '';
        list.textContent = '';
        list.appendChild(el('p', 'muted', '불러오는 중…'));
        try {
          const q = [];
          if (path) q.push('path=' + encodeURIComponent(path));
          if (fileMode) q.push('files=' + encodeURIComponent(opts.files.join(',')));
          current = await Api.get('/api/v1/workbench/source-browser' + (q.length ? '?' + q.join('&') : ''));
        } catch (e) {
          list.textContent = '';
          err.textContent = (e.code ? '[' + e.code + '] ' : '') + e.message;
          if (path && !current) load(null);
          return;
        }
        chosen = fileMode ? null : current.path;
        pathInput.value = current.path || '';
        up.disabled = !current.parent;
        info.textContent = '';
        if (current.path) {
          info.appendChild(el('b', null, current.path));
          info.appendChild(badges(current.markers));
          const f = current.files || {};
          const fs = Object.entries(f).map(([k, v]) => k + ' ' + v).join(' · ');
          if (fs) info.appendChild(el('span', null, '파일: ' + fs));
        } else info.appendChild(el('span', null, '분석 소스 루트를 고르세요'));
        list.textContent = '';
        for (const e of current.entries || []) {
          const row = el('div', 'se-row');
          row.dataset.testid = 'se-entry-' + e.name;
          row.appendChild(el('span', 'se-icon', '📁'));
          row.appendChild(el('span', 'se-name', e.name));
          row.appendChild(badges(e.markers));
          row.title = e.path;
          row.addEventListener('click', () => {
            list.querySelectorAll('.se-row.on').forEach((r) => r.classList.remove('on'));
            row.classList.add('on');
            chosen = e.path;
            pathInput.value = e.path;
          });
          row.addEventListener('dblclick', () => load(e.path));
          list.appendChild(row);
        }
        for (const fe of fileMode ? current.fileEntries || [] : []) {
          const row = el('div', 'se-row se-file');
          row.dataset.testid = 'se-file-' + fe.name;
          row.appendChild(el('span', 'se-icon', '📄'));
          row.appendChild(el('span', 'se-name', fe.name));
          row.appendChild(el('span', 'muted', size(fe.size)));
          row.title = fe.path;
          row.addEventListener('click', () => {
            list.querySelectorAll('.se-row.on').forEach((r) => r.classList.remove('on'));
            row.classList.add('on');
            chosen = fe.path;
            pathInput.value = fe.path;
          });
          row.addEventListener('dblclick', () => {
            chosen = fe.path;
            pathInput.value = fe.path;
            dlgOk && dlgOk.click();
          });
          list.appendChild(row);
        }
        if (!(current.entries || []).length && !(fileMode && (current.fileEntries || []).length)) {
          list.appendChild(el('p', 'muted', fileMode ? '하위 폴더·파일 없음 (' + opts.files.join(', ') + ')' : '하위 폴더 없음'));
        }
        if (current.truncated) list.appendChild(el('p', 'muted', '폴더가 많아 일부만 표시합니다. 경로를 직접 입력하세요.'));
      }

      pathInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
          e.preventDefault();
          load(pathInput.value.trim() || null);
        }
      });
      let dlgOk = null;
      if (fileMode) body.appendChild(el('p', 'muted', '파일: ' + opts.files.map((x) => '*.' + x).join(', ') + ' · 폴더는 더블클릭으로 이동, 파일은 클릭 후 [이 파일 선택] 또는 더블클릭'));
      Tg.dialog(opts.title || (fileMode ? '파일 선택' : '분석 대상 소스 선택'), body,
        [['취소', false], [fileMode ? '이 파일 선택' : '이 폴더 선택', true, 'se-choose']], () => {
        const typed = pathInput.value.trim();
        const typedFile = fileMode && opts.files.some((x) => typed.toLowerCase().endsWith('.' + x.toLowerCase()));
        const p = fileMode ? (typedFile ? typed : chosen) : typed || chosen;
        if (!p) {
          err.textContent = fileMode ? '파일을 선택하세요' : '폴더를 선택하세요';
          return false;
        }
        chosen = p;
        return true;
      }, true).then((ok) => resolve(ok ? chosen : null));
      setTimeout(() => { dlgOk = document.querySelector('[data-testid="se-choose"]'); }, 0);
      load(start);
    });
  }

  return { open };
})();
