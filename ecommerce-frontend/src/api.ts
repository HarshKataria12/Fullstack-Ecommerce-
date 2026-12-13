import axios, { isAxiosError } from 'axios';

const API_BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:5001';

const api = axios.create({ baseURL: API_BASE_URL });

/** Anonymous visitors are identified to the Redis-backed cart by a UUID kept in localStorage. */
export const getCartId = (): string => {
  let id = localStorage.getItem('cartId');
  if (!id) {
    id = crypto.randomUUID();
    localStorage.setItem('cartId', id);
  }
  return id;
};

api.interceptors.request.use((config) => {
  let token: string | undefined;
  try {
    token = JSON.parse(localStorage.getItem('userInfo') || 'null')?.token;
  } catch {
    localStorage.removeItem('userInfo');
  }
  if (token) config.headers.Authorization = `Bearer ${token}`;
  config.headers['X-Cart-Id'] = getCartId();
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (isAxiosError(error) && error.response?.status === 401 && localStorage.getItem('userInfo')) {
      // The token expired or the account was removed.
      localStorage.removeItem('userInfo');
      if (window.location.pathname !== '/login') {
        window.location.href = `/login?redirect=${encodeURIComponent(window.location.pathname)}`;
      }
    }
    return Promise.reject(error);
  },
);

/** The API always answers errors as {"message": "..."}. */
export const errorMessage = (error: unknown, fallback: string): string => {
  if (isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message || fallback;
  }
  return fallback;
};

export default api;
