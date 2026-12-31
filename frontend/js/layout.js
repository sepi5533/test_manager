/*
 * Page shell (newcss design): fills #header (utility bar, logo, GNB with sub menus), #aside-menu (LNB of the
 * current menu group), the all-menu layer and #footer from one menu definition, so every page shares it.
 * Pages keep only the empty containers: <header id="header">, <aside id="aside-menu">, <footer id="footer">.
 */
(() => {
  const MENU = [
    { title: '분석 관리', items: [
      { href: 'system.html', label: '시스템 관리' },
      { href: 'workbench.html', label: '작업 지시' },
    ] },
    { title: '영향·온톨로지', items: [
      { href: 'ontology.html', label: '온톨로지 조회' },
      { href: 'ontology-review.html', label: '관계 확정' },
    ] },
    { title: '업무 프로세스', items: [
      { href: 'flows.html', label: '프로세스 편집', also: ['flow-editor.html', 'flow-versions.html'] },
    ] },
    { title: '테스트 설계', items: [
      { href: 'test-target.html', label: '화면 없는 기능' },
      { href: 'scenario.html', label: '시나리오 관리' },
      { href: 'testdata.html', label: '테스트 데이터 관리' },
    ] },
    { title: '테스트 수행', items: [
      { href: 'result.html', label: '테스트 실행·결과' },
      { href: 'defect.html', label: '결함 관리' },
    ] },
  ];

  const inPages = /\/pages\/[^/]*$/.test(location.pathname);
  const page = (p) => (inPages ? '' : 'pages/') + p;
  const home = inPages ? '../index.html' : 'index.html';
  const current = location.pathname.split('/').pop() || 'index.html';

  const isCurrent = (it) => it.href === current || (it.also || []).includes(current);
  const groupOf = MENU.find((g) => g.items.some(isCurrent));

  const esc = (s) => String(s).replace(/[&<>"]/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' }[c]));
  const itemLink = (it) => `<a href="${page(it.href)}">${esc(it.label)}</a>`;

  // ------------------------------------------------------------------ header + GNB
  const header = document.getElementById('header');
  if (header) {
    header.innerHTML = `
      <div class="utility">
        <div class="util-menu">
          <a class="home" href="${home}">홈</a>
          <span class="env" id="tm-env" title="Backend 상태">Backend 확인 중</span>
          <button type="button" class="all-menu" aria-label="전체 메뉴" data-testid="all-menu">전체메뉴</button>
        </div>
      </div>
      <h1><a href="${home}" class="logo">Test<b>Manager</b></a></h1>
      <nav id="gnb" aria-label="주 메뉴">
        <ul>${MENU.map((g, i) => `
          <li class="menu0${i + 1}${g === groupOf ? ' current' : ''}">
            <a href="${page(g.items[0].href)}">${esc(g.title)}</a>
            <div class="submenu"><ul>${g.items.map((it) =>
              `<li${isCurrent(it) ? ' class="active"' : ''}>${itemLink(it)}</li>`).join('')}</ul></div>
          </li>`).join('')}
        </ul>
      </nav>`;

    const gnb = header.querySelector('#gnb');
    gnb.querySelectorAll(':scope > ul > li').forEach((li) => {
      const open = () => {
        gnb.querySelectorAll(':scope > ul > li.on').forEach((o) => o.classList.remove('on'));
        li.classList.add('on');
        gnb.classList.add('active');
      };
      li.addEventListener('mouseenter', open);
      li.addEventListener('focusin', open);
    });
    const close = () => {
      gnb.querySelectorAll(':scope > ul > li.on').forEach((o) => o.classList.remove('on'));
      gnb.classList.remove('active');
    };
    gnb.addEventListener('mouseleave', close);
    gnb.addEventListener('focusout', (e) => { if (!gnb.contains(e.relatedTarget)) close(); });
  }

  // ------------------------------------------------------------------ all-menu layer
  const allWrap = document.createElement('div');
  allWrap.className = 'all-menu-wrap';
  allWrap.innerHTML = `
    <div class="menu-inner"><div class="menu-cont">
      <button type="button" class="menu-close">닫기</button>
      <div class="menu-block">${MENU.map((g) => `
        <div class="menu"><h2>${esc(g.title)}</h2>
          <ul>${g.items.map((it) => `<li${isCurrent(it) ? ' class="active"' : ''}>${itemLink(it)}</li>`).join('')}</ul>
        </div>`).join('')}
      </div>
    </div></div>`;
  document.body.appendChild(allWrap);
  const toggleAll = (show) => {
    allWrap.style.display = show ? 'block' : 'none';
    document.body.classList.toggle('body-scroll', show);
  };
  header?.querySelector('.all-menu')?.addEventListener('click', () => toggleAll(allWrap.style.display !== 'block'));
  allWrap.querySelector('.menu-close').addEventListener('click', () => toggleAll(false));
  allWrap.addEventListener('click', (e) => { if (e.target === allWrap) toggleAll(false); });
  document.addEventListener('keydown', (e) => { if (e.key === 'Escape' && allWrap.style.display === 'block') toggleAll(false); });

  // ------------------------------------------------------------------ LNB
  const aside = document.getElementById('aside-menu');
  if (aside) {
    if (groupOf) {
      aside.innerHTML = `
        <div class="aside-header"><h2>${esc(groupOf.title)}</h2></div>
        <ul class="lnb">${groupOf.items.map((it) =>
          `<li${isCurrent(it) ? ' class="on"' : ''}>${itemLink(it)}</li>`).join('')}</ul>`;

      // LNB on/off: a rail between the LNB and the contents holds the toggle; the choice is kept per browser.
      const LNB_KEY = 'tm.lnbCollapsed';
      const wrap = document.getElementById('wrap') || document.body;
      const rail = document.createElement('div');
      rail.className = 'lnb-toggle-rail';
      rail.innerHTML = '<button type="button" class="lnb-toggle" data-testid="lnb-toggle"></button>';
      aside.after(rail);
      const btn = rail.querySelector('button');
      const setCollapsed = (on) => {
        wrap.classList.toggle('lnb-collapsed', on);
        const label = on ? '메뉴 펼치기' : '메뉴 접기';
        btn.title = label;
        btn.setAttribute('aria-label', label);
        btn.setAttribute('aria-expanded', String(!on));
      };
      let saved = false;
      try { saved = localStorage.getItem(LNB_KEY) === '1'; } catch { /* storage blocked */ }
      setCollapsed(saved);
      btn.addEventListener('click', () => {
        const on = !wrap.classList.contains('lnb-collapsed');
        setCollapsed(on);
        try { localStorage.setItem(LNB_KEY, on ? '1' : '0'); } catch { /* storage blocked */ }
        // grids and diagrams size themselves on resize
        window.dispatchEvent(new Event('resize'));
      });
    } else {
      aside.remove();
    }
  }

  // ------------------------------------------------------------------ footer
  const footer = document.getElementById('footer');
  if (footer) {
    footer.innerHTML = `<div class="inner"><span class="brand">Test Manager</span>
      <p class="copyright">분석 기반 테스트 자동화 · 정적 분석 → 업무 흐름 → 테스트 설계 → 실행·결함</p></div>`;
  }

  // ------------------------------------------------------------------ backend state in the utility bar
  const envEl = document.getElementById('tm-env');
  if (envEl && typeof Api !== 'undefined') {
    Api.get('/api/system/ping')
      .then((p) => { envEl.textContent = `Backend ${p.status}`; envEl.classList.add('up'); })
      .catch(() => { envEl.textContent = 'Backend 연결 안 됨'; envEl.classList.add('down'); });
  } else if (envEl) {
    envEl.remove();
  }
})();
