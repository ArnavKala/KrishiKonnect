import React from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import Home from './pages/Home';
import SchemeAdvisor from './pages/SchemeAdvisor';
import MarketPrice from './pages/MarketPrice';
import SoilAdvisory from './pages/SoilAdvisory';
import Login from './pages/Login';
import Signup from './pages/Signup';
import { LanguageProvider } from './context/LanguageContext';
import { AuthProvider, useAuth } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import AgriChatbot from './components/AgriChatbot';
import './App.css';

const AppRoutes = () => {
  const { isAuthenticated } = useAuth();

  return (
    <>
      <Routes>
      {/* Starting Auth Pages */}
      <Route
        path="/login"
        element={isAuthenticated ? <Navigate to="/" replace /> : <Login />}
      />
      <Route
        path="/signup"
        element={isAuthenticated ? <Navigate to="/" replace /> : <Signup />}
      />

      {/* Protected Pages (Inside the Website) */}
      <Route
        path="/"
        element={
          <ProtectedRoute>
            <Home />
          </ProtectedRoute>
        }
      />
      <Route
        path="/market-price"
        element={
          <ProtectedRoute>
            <MarketPrice />
          </ProtectedRoute>
        }
      />
      <Route
        path="/soil-advisory"
        element={
          <ProtectedRoute>
            <SoilAdvisory />
          </ProtectedRoute>
        }
      />
      <Route
        path="/scheme-advisor"
        element={
          <ProtectedRoute>
            <SchemeAdvisor />
          </ProtectedRoute>
        }
      />

      {/* Catch-all redirect */}
      <Route
        path="*"
        element={<Navigate to={isAuthenticated ? "/" : "/login"} replace />}
      />
    </Routes>

      {isAuthenticated && <AgriChatbot />}
    </>
  );
};

function App() {
  return (
    <LanguageProvider>
      <AuthProvider>
        <BrowserRouter>
          <AppRoutes />
        </BrowserRouter>
      </AuthProvider>
    </LanguageProvider>
  );
}

export default App;
