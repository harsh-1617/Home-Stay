import { createContext, useContext, useEffect, useState } from 'react';
import * as authService from '../services/authService.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [accessToken, setAccessTokenState] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;

    async function restoreSession() {
      try {
        const data = await authService.refresh();
        if (!active) return;
        setAccessTokenState(data.accessToken);
        const currentUser = await authService.me();
        if (active) setUser(currentUser);
      } catch {
        if (active) {
          setUser(null);
          setAccessTokenState(null);
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    restoreSession();
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    function handleExpired() {
      setUser(null);
      setAccessTokenState(null);
    }

    window.addEventListener('auth:expired', handleExpired);
    return () => window.removeEventListener('auth:expired', handleExpired);
  }, []);

  async function login(credentials) {
    const data = await authService.login(credentials);
    setAccessTokenState(data.accessToken);
    try {
      const currentUser = await authService.me();
      setUser(currentUser);
      return currentUser;
    } catch (error) {
      await authService.logout().catch(() => {});
      setAccessTokenState(null);
      setUser(null);
      throw error;
    }
  }

  async function signup(payload) {
    await authService.signup(payload);
    return login({ email: payload.email, password: payload.password });
  }

  async function logout() {
    try {
      await authService.logout();
    } catch {
      // Clear the local session even if the server request fails.
    } finally {
      setUser(null);
      setAccessTokenState(null);
    }
  }

  async function updateProfile(payload) {
    const updated = await authService.updateProfile(payload);
    setUser(updated);
    return updated;
  }

  const value = { user, accessToken, loading, login, signup, logout, updateProfile };

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

// eslint-disable-next-line react-refresh/only-export-components
export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
