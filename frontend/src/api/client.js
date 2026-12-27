import axios from 'axios';

let accessToken = null;
let refreshPromise = null;

export function setAccessToken(token) {
  accessToken = token || null;
}

export function clearAccessToken() {
  accessToken = null;
}

export function getAccessToken() {
  return accessToken;
}

const client = axios.create({
  baseURL: '/api',
});

async function refreshAccessToken() {
  if (!refreshPromise) {
    refreshPromise = client
      .post('/auth/refresh', null, { skipAuth: true })
      .then((response) => {
        setAccessToken(response.data?.accessToken || null);
        return response.data;
      })
      .catch((error) => {
        clearAccessToken();
        if (typeof window !== 'undefined') {
          window.dispatchEvent(new Event('auth:expired'));
        }
        throw error;
      })
      .finally(() => {
        refreshPromise = null;
      });
  }
  return refreshPromise;
}

export { refreshAccessToken };

client.interceptors.request.use((config) => {
  if (accessToken && !config.skipAuth) {
    config.headers = config.headers || {};
    config.headers.Authorization = `Bearer ${accessToken}`;
  }
  return config;
});

client.interceptors.response.use(
  (response) => response,
  async (error) => {
    const originalRequest = error.config;
    const status = error.response?.status;
    const url = originalRequest?.url || '';
    const isAuthEndpoint = ['/auth/login', '/auth/refresh', '/auth/signup'].some((path) =>
      url.includes(path),
    );

    if (status !== 401 || !originalRequest || originalRequest._retry || isAuthEndpoint) {
      return Promise.reject(error);
    }

    originalRequest._retry = true;
    try {
      await refreshAccessToken();
      return client(originalRequest);
    } catch (refreshError) {
      return Promise.reject(refreshError);
    }
  },
);

export default client;
