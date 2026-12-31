import { useEffect, useState } from 'react';
import { api } from '../api';
import { AuthContext } from './AuthContext';

export default function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);
  useEffect(() => {
    let active = true;
    api
      .get('/auth/me')
      .then(({ data }) => {
        if (active) setUser(data);
      })
      .catch(() => {
        if (active) setUser(null);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    const expire = () => setUser(null);
    window.addEventListener('clinic:session-expired', expire);
    return () => {
      active = false;
      window.removeEventListener('clinic:session-expired', expire);
    };
  }, []);
  async function login(values, setup = false) {
    const { data } = await api.post(setup ? '/auth/setup' : '/auth/login', values);
    setUser(data);
  }
  async function logout() {
    await api.post('/auth/logout');
    setUser(null);
  }
  const role = user?.role?.roleName;
  const canManage = role === 'ADMIN' || role === 'RECEPTIONIST';
  const canTreat = role === 'ADMIN' || role === 'DOCTOR';
  return (
    <AuthContext.Provider
      value={{
        user,
        setUser,
        loading,
        login,
        logout,
        role,
        canManage,
        canTreat,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
