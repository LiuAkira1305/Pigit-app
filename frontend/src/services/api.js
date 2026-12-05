const API_BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';

const TOKEN_KEY = 'pigit_jwt';
const USER_KEY = 'currentUser';

export const getToken = () => sessionStorage.getItem(TOKEN_KEY) || localStorage.getItem(TOKEN_KEY) || '';

export const getCurrentUser = () => {
  try {
    const raw = localStorage.getItem(USER_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
};

export const setAuthSession = (token, user) => {
  if (token) {
    sessionStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(TOKEN_KEY, token);
  }
  if (user) {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
    window.dispatchEvent(new Event('storage'));
  }
};

export const clearAuthSession = () => {
  sessionStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(TOKEN_KEY);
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
    '/admin', '/admin/menu', '/admin/overview', '/admin/pos', '/admin/drafts',
    '/admin/debt', '/admin/customers', '/admin/inventory', '/admin/farm',
    '/admin/farm-ops', '/admin/delivery', '/admin/hr', '/admin/settings'
  ],
  COMPANY_STAFF: [
    '/admin', '/admin/pos', '/admin/drafts', '/admin/customers',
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

export async function apiFetch(path, options = {}) {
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

  const data = await res.json().catch(() => ({}));

  if (res.status === 401 && !path.startsWith('/auth/login')) {
    clearAuthSession();
    window.location.href = '/login';
    throw new Error(data.error || 'Phiên đăng nhập đã hết hạn.');
  }

  if (!res.ok) {
    throw new Error(data.error || `Yêu cầu thất bại (HTTP ${res.status})`);
  }

  return data;
}
