import axios from 'axios';

const baseURL = (import.meta.env.VITE_API_BASE_URL || '/api').replace(/\/$/, '');
export const api = axios.create({
  baseURL,
  withCredentials: true,
  timeout: 15000,
});
const csrfClient = axios.create({
  baseURL,
  withCredentials: true,
  timeout: 15000,
});

api.interceptors.request.use(async (config) => {
  if (!['get', 'head', 'options'].includes(config.method)) {
    const { data } = await csrfClient.get('/auth/csrf');
    config.headers['X-CSRF-TOKEN'] = data.token;
  }
  return config;
});
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !error.config?.url?.startsWith('/auth/')) {
      window.dispatchEvent(new Event('clinic:session-expired'));
    }
    return Promise.reject(error);
  },
);
export function errorMessage(error) {
  return (
    error.response?.data?.message ||
    (typeof error.response?.data === 'string' && error.response.data.length < 300
      ? error.response.data
      : '') ||
    (error.response
      ? `Request failed (${error.response.status}). Please try again.`
      : error.code === 'ECONNABORTED'
        ? 'The request timed out. Please try again.'
        : 'Cannot reach the clinic server. Check that the backend is running.')
  );
}
export function localDate() {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
}
