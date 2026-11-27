import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { TOKEN_KEY } from '../api/client.js';
import { authApi, userApi } from '../api/services.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(() => !!localStorage.getItem(TOKEN_KEY));

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_KEY);
    setUser(null);
  }, []);

  // Restaurar sesión al recargar la página
  useEffect(() => {
    if (!localStorage.getItem(TOKEN_KEY)) return;
    userApi.me()
      .then(setUser)
      .catch(logout)
      .finally(() => setLoading(false));
  }, [logout]);

  // El interceptor de axios emite este evento cuando el token expira
  useEffect(() => {
    window.addEventListener('finanz:logout', logout);
    return () => window.removeEventListener('finanz:logout', logout);
  }, [logout]);

  // Preferencia de visualización (tema)
  useEffect(() => {
    document.documentElement.dataset.theme = user?.tema === 'oscuro' ? 'oscuro' : 'claro';
  }, [user?.tema]);

  const handleAuth = (res) => {
    localStorage.setItem(TOKEN_KEY, res.token);
    setUser(res.user);
    return res.user;
  };

  const value = useMemo(() => ({
    user,
    loading,
    login: (email, password) => authApi.login({ email, password }).then(handleAuth),
    register: (nombre, email, password) => authApi.register({ nombre, email, password }).then(handleAuth),
    logout: () => { authApi.logout().catch(() => {}); logout(); },
    setUser,
  }), [user, loading, logout]);

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
