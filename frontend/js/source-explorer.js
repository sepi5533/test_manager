/**
 * Source explorer dialog of the work-order screen: browses server directories through
 * GET /api/v1/workbench/source-browser (names only, under analyzer.source.allowed-local-roots) and
 * resolves with the chosen absolute path, or null. SourceExplorer.open(initialPath, { hint }).
 */
const SourceExplorer = (() => {
  const { el, button } = Tg;
  const MARK = { MAVEN: 'Maven', GRADLE: 'Gradle', GIT: 'Git', SVN: 'SVN', JAVA_SRC: 'Java', WEBAPP: 'Web', NODE: 'Node' };

  function badges(markers) {
    const s = el('span');
    for (const m of markers || []) s.appendChild(el('span', 'badge ' + (m === 'JAVA_SRC' || m === 'WEBAPP' ? 'b-confirmed' : 'b-none'), MARK[m] || m));
    return s;
  }

  function open(initial, opts = {}) {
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
          current = await Api.get('/api/v1/workbench/source-browser' + (path ? '?path=' + encodeURIComponent(path) : ''));
        } catch (e) {
          list.textContent = '';
          err.textContent = (e.code ? '[' + e.code + '] ' : '') + e.message;
          if (path && !current) load(null);
          return;
        }
        chosen = current.path;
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
        if (!(current.entries || []).length) list.appendChild(el('p', 'muted', '하위 폴더 없음'));
        if (current.truncated) list.appendChild(el('p', 'muted', '폴더가 많아 일부만 표시합니다. 경로를 직접 입력하세요.'));
      }

      pathInput.addEventListener('keydown', (e) => {
        if (e.key === 'Enter') {
          e.preventDefault();
          load(pathInput.value.trim() || null);
        }
      });
      Tg.dialog('분석 대상 소스 선택', body, [['취소', false], ['이 폴더 선택', true, 'se-choose']], () => {
        const p = pathInput.value.trim() || chosen;
        if (!p) {
          err.textContent = '폴더를 선택하세요';
          return false;
        }
        chosen = p;
        return true;
      }, true).then((ok) => resolve(ok ? chosen : null));
      load(initial || null);
    });
  }

  return { open };
})();
