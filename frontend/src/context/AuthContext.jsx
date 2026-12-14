import { createContext, useContext, useEffect, useState } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const raw = localStorage.getItem('novacart_user');
    return raw ? JSON.parse(raw) : null;
  });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    const token = localStorage.getItem('novacart_token');
    if (token && !user) {
      setLoading(true);
      api
        .get('/auth/me')
        .then((res) => {
          setUser(res.data);
          localStorage.setItem('novacart_user', JSON.stringify(res.data));
        })
        .catch(() => {
          localStorage.removeItem('novacart_token');
          localStorage.removeItem('novacart_user');
        })
        .finally(() => setLoading(false));
    }
  }, [user]);

  const saveSession = (data) => {
    localStorage.setItem('novacart_token', data.token);
    localStorage.setItem('novacart_user', JSON.stringify(data.user));
    setUser(data.user);
    return data.user;
  };

  const login = async (email, password) => {
    const res = await api.post('/auth/login', { email, password });
    return saveSession(res.data);
  };

  const register = async (payload) => {
    const res = await api.post('/auth/register', payload);
    return saveSession(res.data);
  };

  const logout = () => {
    localStorage.removeItem('novacart_token');
    localStorage.removeItem('novacart_user');
    setUser(null);
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        loading,
        isAdmin: user?.role === 'ADMIN',
        login,
        register,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
