import axios from 'axios';

export const TOKEN_KEY = 'finanz_token';

/**
 * En Docker, nginx sirve el frontend y redirige /api al backend, por eso la URL base por defecto es relativa.
 * En desarrollo local (npm run dev) se usa VITE_API_URL, p. ej. http://localhost:8080.
 */
const baseURL = `${import.meta.env.VITE_API_URL || ''}/api`;

const api = axios.create({ baseURL, timeout: 15000 });

api.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (res) => res,
  (error) => {
    const status = error.response?.status;
    const url = error.config?.url || '';
    // Token vencido o inválido: se cierra la sesión (salvo en el propio login).
    if (status === 401 && !url.includes('/auth/')) {
      localStorage.removeItem(TOKEN_KEY);
      window.dispatchEvent(new Event('finanz:logout'));
    }
    return Promise.reject(error);
  }
);

/** Extrae un mensaje legible de un error de la API. */
export function errorMessage(error, fallback = 'Ocurrió un error. Intenta de nuevo.') {
  if (!error?.response) return 'No fue posible conectar con el servidor.';
  return error.response.data?.mensaje || fallback;
}

/** Errores de validación por campo ({ campo: mensaje }). */
export function fieldErrors(error) {
  return error?.response?.data?.campos || {};
}

export default api;
