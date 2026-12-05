import React, { createContext, useContext, useState } from 'react';

const AuthContext = createContext();

const STORAGE_KEY_USER = 'farmer_currentUser';
const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

async function postAuth(path, payload) {
  const response = await fetch(`${API_BASE}${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
  });

  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = null;
  }

  if (!response.ok) {
    throw new Error(data?.message || data?.error || `Request failed (${response.status})`);
  }
  return data;
}

export const AuthProvider = ({ children }) => {
  const [user, setUser] = useState(() => {
    try {
      const savedUser = localStorage.getItem(STORAGE_KEY_USER) || sessionStorage.getItem(STORAGE_KEY_USER);
      return savedUser ? JSON.parse(savedUser) : null;
    } catch (e) {
      console.error('Failed to parse user from storage', e);
      return null;
    }
  });

  const persistSession = (sessionUser, rememberMe = true) => {
    setUser(sessionUser);
    try {
      if (rememberMe) {
        localStorage.setItem(STORAGE_KEY_USER, JSON.stringify(sessionUser));
        sessionStorage.removeItem(STORAGE_KEY_USER);
      } else {
        sessionStorage.setItem(STORAGE_KEY_USER, JSON.stringify(sessionUser));
        localStorage.removeItem(STORAGE_KEY_USER);
      }
    } catch (e) {
      console.error('Failed to save current user', e);
    }
  };

  const signup = async ({ fullName, email, mobileNumber, password }) => {
    try {
      const data = await postAuth('/api/auth/signup', {
        fullName: fullName.trim(),
        email: email.trim().toLowerCase(),
        mobileNumber: mobileNumber.trim(),
        password,
      });

      const sessionUser = {
        id: data.id,
        fullName: data.fullName,
        email: data.email,
        mobileNumber: data.mobileNumber,
      };
      persistSession(sessionUser, true);
      return { success: true, user: sessionUser, message: data.message };
    } catch (err) {
      return { success: false, message: err.message || 'Unable to create account.' };
    }
  };

  const login = async ({ email, password, rememberMe = true }) => {
    try {
      const data = await postAuth('/api/auth/login', {
        email: email.trim().toLowerCase(),
        password,
      });

      const sessionUser = {
        id: data.id,
        fullName: data.fullName,
        email: data.email,
        mobileNumber: data.mobileNumber,
      };
      persistSession(sessionUser, rememberMe);
      return { success: true, user: sessionUser, message: data.message };
    } catch (err) {
      return { success: false, message: err.message || 'Login failed. Please check credentials.' };
    }
  };

  const logout = () => {
    setUser(null);
    try {
      localStorage.removeItem(STORAGE_KEY_USER);
      sessionStorage.removeItem(STORAGE_KEY_USER);
    } catch (e) {
      console.error('Failed to remove current user', e);
    }
  };

  const isAuthenticated = Boolean(user);

  return (
    <AuthContext.Provider
      value={{
        user,
        isAuthenticated,
        signup,
        login,
        logout,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
};

export const useAuth = () => {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
};
