/**
 * Thin fetch wrapper for the Spring Boot REST API.
 * When the page is served by Spring Boot (:8080) the API is same-origin.
 * When opened from another dev server (scripts/frontend-server.js :5510, Live Server, ...), the API
 * defaults to the same host on :8080. Override with localStorage.API_BASE.
 *
 * The user id (localStorage.TM_USER) is sent as X-User; write APIs of the step-3 editor require it
 * (step3_human_loop_design_plan 13.1). Errors carry the RFC 9457 ProblemDetail in err.data.
 */
const Api = (() => {
  const DEFAULT_API_BASE = location.port && location.port !== '8080'
    ? `${location.protocol}//${location.hostname}:8080` : '';
  const base = localStorage.getItem('API_BASE') ?? DEFAULT_API_BASE;

  const user = () => localStorage.getItem('TM_USER') || '';

  async function request(method, path, body, opts = {}) {
    const headers = {};
    if (body !== undefined) headers['Content-Type'] = 'application/json';
    if (user()) headers['X-User'] = user();
    const res = await fetch(base + path, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
      credentials: 'include',
      keepalive: !!opts.keepalive,
    });
    const data = opts.text ? await res.text().catch(() => null) : await res.json().catch(() => null);
    if (!res.ok) {
      let problem = data;
      if (opts.text && typeof data === 'string') {
        try { problem = JSON.parse(data); } catch (e) { problem = { detail: data }; }
      }
      const err = new Error((problem && (problem.detail || problem.title)) || `HTTP ${res.status} ${path}`);
      err.status = res.status;
      err.data = problem;
      err.code = problem && problem.code;
      throw err;
    }
    return data;
  }

  return {
    get: (path) => request('GET', path),
    text: (path) => request('GET', path, undefined, { text: true }),
    post: (path, body) => request('POST', path, body),
    put: (path, body) => request('PUT', path, body),
    del: (path, opts) => request('DELETE', path, undefined, opts),
    /** multipart/form-data POST (file upload); errors as in request(). */
    async upload(path, formData) {
      const headers = {};
      if (user()) headers['X-User'] = user();
      const res = await fetch(base + path, { method: 'POST', headers, body: formData, credentials: 'include' });
      const data = await res.json().catch(() => null);
      if (!res.ok) {
        const err = new Error((data && (data.detail || data.title)) || `HTTP ${res.status} ${path}`);
        err.status = res.status;
        err.data = data;
        err.code = data && data.code;
        throw err;
      }
      return data;
    },
    user,
    /** API origin prefix ('' when same-origin), for plain links such as report downloads. */
    base,
    setUser: (u) => localStorage.setItem('TM_USER', u),
    /** Asks once for a user id and keeps it (13.1). */
    ensureUser() {
      let u = user();
      while (!u) {
        u = (prompt('사용자 ID를 입력하세요 (수정자 기록용)') || '').trim();
        if (!u) return '';
      }
      localStorage.setItem('TM_USER', u);
      return u;
    },
  };
})();
