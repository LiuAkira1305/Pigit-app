// Prefer same-origin `/api` (Vite proxy / nginx) so HttpOnly cookies (refresh, SSE) are sent.
const API_BASE = import.meta.env.VITE_API_URL || '/api';

const TOKEN_KEY = 'pigit_jwt';
const USER_KEY = 'currentUser';
const EXPIRES_AT_KEY = 'pigit_jwt_expires_at';

export const getToken = () => sessionStorage.getItem(TOKEN_KEY) || localStorage.getItem(TOKEN_KEY) || '';

export const getCurrentUser = () => {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
};

export const setAuthSession = (token, user, expiresInSeconds) => {
  if (token) {
    sessionStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(TOKEN_KEY, token);
    const ttl = Number(expiresInSeconds);
    if (Number.isFinite(ttl) && ttl > 0) {
      const expiresAt = Date.now() + ttl * 1000;
      sessionStorage.setItem(EXPIRES_AT_KEY, String(expiresAt));
      localStorage.setItem(EXPIRES_AT_KEY, String(expiresAt));
    }
  }
  if (user) {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    window.dispatchEvent(new Event('storage'));
  }
};

export const clearAuthSession = () => {
  sessionStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(TOKEN_KEY);
  sessionStorage.removeItem(EXPIRES_AT_KEY);
  localStorage.removeItem(EXPIRES_AT_KEY);
  localStorage.removeItem(USER_KEY);
  window.dispatchEvent(new Event('storage'));
};

export const ROLE_ROUTES = {
  ADMIN: [
    '/admin', '/admin/menu', '/admin/overview', '/admin/pos', '/admin/drafts',
    '/admin/debt', '/admin/customers', '/admin/inventory', '/admin/farm',
    '/admin/farm-ops', '/admin/delivery', '/admin/hr', '/admin/portal',
    '/admin/users', '/admin/employees', '/admin/settings'
  ],
  SENIOR_STAFF: [
    // Không có '/admin' (Sổ chính) — chỉ Chủ đại lý được xem/duyệt sổ chính
    '/admin/menu', '/admin/overview', '/admin/pos', '/admin/drafts',
    '/admin/debt', '/admin/customers', '/admin/inventory', '/admin/farm',
    '/admin/farm-ops', '/admin/delivery', '/admin/hr', '/admin/settings'
  ],
  COMPANY_STAFF: [
    '/admin/pos', '/admin/drafts', '/admin/customers',
    '/admin/inventory', '/admin/hr', '/admin/settings'
  ],
  FARM_STAFF: [
    '/admin/farm', '/admin/farm-ops', '/admin/inventory', '/admin/hr', '/admin/settings'
  ],
  SHIPPER: [
    '/admin/delivery', '/admin/hr', '/admin/settings'
  ],
  CUSTOMER: [
    '/admin/portal', '/admin/settings'
  ]
};

export const canAccessPath = (roleCode, pathname) => {
  if (!roleCode) return false;
  const cleanPath = pathname.split('?')[0].replace(/\/+$/, '') || '/admin';
  const allowed = ROLE_ROUTES[roleCode] || [];
  return allowed.includes(cleanPath);
};

const camelToSnake = (key) =>
  key.replace(/([a-z0-9])([A-Z])/g, '$1_$2').replace(/([A-Z])([A-Z][a-z])/g, '$1_$2').toLowerCase();

const snakeToCamel = (key) =>
  key.replace(/_([a-z0-9])/g, (_, c) => c.toUpperCase());

/**
 * Backend mixes camelCase (typed DTOs) and snake_case (JdbcRows JSON).
 * Add both forms so pages can read either without empty UI.
 */
export function withKeyAliases(value) {
  if (Array.isArray(value)) return value.map(withKeyAliases);
  if (value !== null && typeof value === 'object' && Object.getPrototypeOf(value) === Object.prototype) {
    const out = {};
    for (const [k, v] of Object.entries(value)) {
      const nested = withKeyAliases(v);
      out[k] = nested;
      if (/[A-Z]/.test(k)) {
        const snake = camelToSnake(k);
        if (!(snake in out)) out[snake] = nested;
      } else if (k.includes('_')) {
        const camel = snakeToCamel(k);
        if (!(camel in out)) out[camel] = nested;
      }
    }
    if ('active' in out && !('is_active' in out)) out.is_active = out.active;
    if ('is_active' in out && !('active' in out)) out.active = out.is_active;
    if ('isActive' in out && !('is_active' in out)) out.is_active = out.isActive;
    if ('pendingOrders' in out && !('orders' in out)) out.orders = out.pendingOrders;
    if ('pending_orders' in out && !('orders' in out)) out.orders = out.pending_orders;
    return out;
  }
  return value;
}

let refreshPromise = null;

async function refreshAccessToken() {
  if (refreshPromise) return refreshPromise;
  refreshPromise = (async () => {
    const res = await fetch(`${API_BASE}/auth/refresh`, {
      method: 'POST',
      credentials: 'include',
      headers: { 'Content-Type': 'application/json' }
    });
    const data = withKeyAliases(await res.json().catch(() => ({})));
    if (!res.ok || !data.token) {
      throw new Error(data.error || 'Phiên đăng nhập đã hết hạn.');
    }
    setAuthSession(data.token, data.user || getCurrentUser(), data.expiresInSeconds);
    return data.token;
  })().finally(() => {
    refreshPromise = null;
  });
  return refreshPromise;
}

async function ensureFreshToken() {
  const token = getToken();
  if (!token) return;
  const raw = sessionStorage.getItem(EXPIRES_AT_KEY) || localStorage.getItem(EXPIRES_AT_KEY);
  const expiresAt = Number(raw || 0);
  if (!expiresAt) return;
  // Refresh ~60s before expiry
  if (Date.now() < expiresAt - 60_000) return;
  try {
    await refreshAccessToken();
  } catch {
    // Let the next request surface 401 if refresh failed
  }
}

export async function apiFetch(path, options = {}) {
  await ensureFreshToken();

  const doFetch = async () => {
    const token = getToken();
    const headers = {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...(options.headers || {})
    };

    const res = await fetch(`${API_BASE}${path}`, {
      ...options,
      headers,
      credentials: 'include'
    });

    const data = withKeyAliases(await res.json().catch(() => ({})));
    return { res, data };
  };

  let { res, data } = await doFetch();

  const skipAuthRedirect =
    path.startsWith('/auth/login') ||
    path.startsWith('/auth/mfa/') ||
    path.startsWith('/auth/refresh');

  if (res.status === 401 && !skipAuthRedirect) {
    try {
      await refreshAccessToken();
      ({ res, data } = await doFetch());
    } catch {
      clearAuthSession();
      window.location.href = '/login';
      throw new Error(data.error || 'Phiên đăng nhập đã hết hạn.');
    }
  }

  if (res.status === 401 && !skipAuthRedirect) {
    clearAuthSession();
    window.location.href = '/login';
    throw new Error(data.error || 'Phiên đăng nhập đã hết hạn.');
  }

  if (!res.ok) {
    throw new Error(data.error || data.message || `Yêu cầu thất bại (HTTP ${res.status})`);
  }

  return data;
}

/**
 * Open notifications SSE without putting JWT in the URL.
 * 1) POST /auth/sse-stream-ticket (Bearer) → Set-Cookie pigit_sse_ticket
 * 2) EventSource same-origin /api/notifications/stream with credentials
 */
export async function openNotificationEventSource() {
  await apiFetch('/auth/sse-stream-ticket', { method: 'POST' });
  const streamUrl = `${API_BASE}/notifications/stream`;
  return new EventSource(streamUrl, { withCredentials: true });
}
