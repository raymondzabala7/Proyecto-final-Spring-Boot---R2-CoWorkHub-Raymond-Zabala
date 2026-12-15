// Cliente HTTP mínimo. Si el frontend se sirve desde otro origen, cambia API_BASE.
const API_BASE = window.API_BASE || '';

const Auth = {
  get token() { return sessionStorage.getItem('token'); },
  set token(v) { v ? sessionStorage.setItem('token', v) : sessionStorage.removeItem('token'); },
};

async function api(path, { method = 'GET', body } = {}) {
  const headers = { 'Content-Type': 'application/json' };
  if (Auth.token) headers.Authorization = `Bearer ${Auth.token}`;
  const res = await fetch(API_BASE + path, { method, headers, body: body ? JSON.stringify(body) : undefined });
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) {
    const err = new Error(data?.error || `Error ${res.status}`);
    err.status = res.status;
    err.codigo = data?.codigo;
    throw err;
  }
  return data;
}

const qs = (params) => {
  const p = new URLSearchParams();
  Object.entries(params).forEach(([k, v]) => { if (v !== '' && v != null) p.append(k, v); });
  const s = p.toString();
  return s ? `?${s}` : '';
};
