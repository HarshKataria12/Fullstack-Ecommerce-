import { createContext, useCallback, useContext, useMemo, useState, type ReactNode } from 'react';
import api from '../api';
import type { AuthUser } from '../types';

interface AuthContextValue {
  user: AuthUser | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<AuthUser>;
  register: (name: string, email: string, password: string) => Promise<AuthUser>;
  logout: () => void;
  updateProfile: (data: { name?: string; email?: string; password?: string }) => Promise<AuthUser>;
}

export const AuthContext = createContext<AuthContextValue | undefined>(undefined);

const readStoredUser = (): AuthUser | null => {
  try {
    return JSON.parse(localStorage.getItem('userInfo') || 'null');
  } catch {
    return null;
  }
};

export const AuthProvider = ({ children }: { children: ReactNode }) => {
  const [user, setUser] = useState<AuthUser | null>(readStoredUser);

  const store = useCallback((data: AuthUser) => {
    setUser(data);
    localStorage.setItem('userInfo', JSON.stringify(data));
    return data;
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      loading: false,
      login: async (email, password) => store((await api.post<AuthUser>('/api/users/login', { email, password })).data),
      register: async (name, email, password) =>
        store((await api.post<AuthUser>('/api/users/register', { name, email, password })).data),
      logout: () => {
        setUser(null);
        localStorage.removeItem('userInfo');
      },
      updateProfile: async (data) => store((await api.put<AuthUser>('/api/users/profile', data)).data),
    }),
    [user, store],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};

export const useAuth = (): AuthContextValue => {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside <AuthProvider>');
  return ctx;
};
