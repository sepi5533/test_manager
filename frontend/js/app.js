(() => {
  // Highlight the current menu item.
  const current = location.pathname.split('/').pop();
  document.querySelectorAll('.app-nav a').forEach((a) => {
    if (a.getAttribute('href').endsWith(current) && current) a.classList.add('active');
  });

  const apiEl = document.getElementById('status-api');
  const dbEl = document.getElementById('status-db');
  if (!apiEl || !dbEl) return;

  const show = (el, up, text) => {
    el.textContent = text;
    el.className = up ? 'status-up' : 'status-down';
  };

  async function checkStatus() {
    try {
      const ping = await Api.get('/api/system/ping');
      show(apiEl, true, `${ping.status} (${ping.app})`);
    } catch (e) {
      show(apiEl, false, `DOWN - ${e.message}`);
    }
    try {
      const db = await Api.get('/api/system/db');
      show(dbEl, true, `${db.status} · ${db.user}@${db.pdb} · ${db.dbTime}`);
    } catch (e) {
      show(dbEl, false, `DOWN${e.data?.error ? ' - ' + e.data.error : ''}`);
    }
  }

  document.getElementById('btn-refresh').addEventListener('click', checkStatus);
  checkStatus();
})();
