/**
 * API client wrapper communicating with the Java HTTP backend.
 */
const ApiClient = (() => {
  const TOKEN_KEY = 'lnct_lf_token';

  function getToken() {
    return localStorage.getItem(TOKEN_KEY) || '';
  }

  function setToken(token) {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    else localStorage.removeItem(TOKEN_KEY);
  }

  async function request(path, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    const token = getToken();
    if (token) headers['Authorization'] = `Bearer ${token}`;

    const res = await fetch(path, {
      ...options,
      headers,
      credentials: 'same-origin'
    });

    const data = await res.json().catch(() => ({}));
    if (!res.ok || data.success === false) {
      throw new Error(data.error || `Request failed (${res.status})`);
    }
    return data;
  }

  return {
    getToken,
    setToken,
    auth: {
      me: () => request('/api/auth/me'),
      login: (payload) => request('/api/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
      register: (payload) => request('/api/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
      logout: () => request('/api/auth/logout', { method: 'POST' })
    },
    items: {
      list: (params = {}) => {
        const qs = new URLSearchParams();
        Object.entries(params).forEach(([k, v]) => {
          if (v !== undefined && v !== null && String(v).trim() !== '') qs.set(k, v);
        });
        const suffix = qs.toString() ? `?${qs.toString()}` : '';
        return request(`/api/items${suffix}`);
      },
      detail: (id) => request(`/api/items/${encodeURIComponent(id)}`),
      create: (payload) => request('/api/items', { method: 'POST', body: JSON.stringify(payload) }),
      submitClaim: (itemId, payload) =>
        request(`/api/items/${encodeURIComponent(itemId)}/claims`, { method: 'POST', body: JSON.stringify(payload) })
    },
    uploads: {
      uploadBase64: (payload) => request('/api/uploads', { method: 'POST', body: JSON.stringify(payload) })
    },
    claims: {
      my: () => request('/api/claims/my'),
      verify: (claimId, payload) =>
        request(`/api/claims/${encodeURIComponent(claimId)}/verify`, { method: 'POST', body: JSON.stringify(payload) })
    },
    admin: {
      dashboard: () => request('/api/admin/dashboard'),
      updateItemStatus: (itemId, payload) =>
        request(`/api/admin/items/${encodeURIComponent(itemId)}/status`, { method: 'PATCH', body: JSON.stringify(payload) }),
      deleteItem: (itemId) =>
        request(`/api/admin/items/${encodeURIComponent(itemId)}`, { method: 'DELETE' })
    }
  };
})();
