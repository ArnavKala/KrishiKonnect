import React, { useState } from 'react';
import { Link, useNavigate, useLocation } from 'react-router-dom';
import { Mail, Lock, Eye, EyeOff, UserPlus, Check, AlertCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import './Login.css';

const Login = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const { login } = useAuth();
  const { t } = useLanguage();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [rememberMe, setRememberMe] = useState(false);
  const [showPassword, setShowPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [successMessage, setSuccessMessage] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMessage('');

    if (!email || !password) {
      setErrorMessage('Please enter both your email address and password.');
      return;
    }

    setIsLoading(true);
    const result = await login({ email, password, rememberMe });
    setIsLoading(false);

    if (!result.success) {
      setErrorMessage(result.message || 'Login failed. Please check credentials.');
      return;
    }

    setSuccessMessage('Login successful! Entering One Step portal...');
    setTimeout(() => {
      const destination = location.state?.from?.pathname || '/';
      navigate(destination, { replace: true });
    }, 500);
  };

  const handleGoogleLogin = () => {
    setErrorMessage('Google Sign-In is not configured. Please log in or create an account with your email and password.');
  };

  return (
    <div className="login-page-wrapper">
      {/* Top action navigation */}
      <Link to="/signup" className="login-back-nav">
        <UserPlus size={16} />
        <span>{t('newFarmerCreateBtn')}</span>
      </Link>

      <div className="auth-container">
        {/* LEFT BRAND SECTION */}
        <div className="brand-section">
          <div className="logo">
            <div className="logo-circle">O</div>
            <span>{t('appName')}</span>
          </div>

          <div className="brand-middle">
            <h1>{t('authBrandHeadline')}</h1>
            <p>{t('authBrandDesc')}</p>
          </div>

          <div className="features">
            <div className="feature">
              <div className="feature-check">
                <Check size={16} strokeWidth={2.5} />
              </div>
              <span>{t('authFeatureMarket')}</span>
            </div>

            <div className="feature">
              <div className="feature-check">
                <Check size={16} strokeWidth={2.5} />
              </div>
              <span>{t('authFeatureSchemes')}</span>
            </div>

            <div className="feature">
              <div className="feature-check">
                <Check size={16} strokeWidth={2.5} />
              </div>
              <span>{t('authFeatureExpert')}</span>
            </div>
          </div>
        </div>

        {/* RIGHT FORM SECTION */}
        <div className="form-section">
          <form className="login-form" onSubmit={handleSubmit}>
            <div className="form-header">
              <h2>{t('loginWelcomeTitle')}</h2>
              <p>{t('loginWelcomeDesc')}</p>
            </div>

            {errorMessage && (
              <div className="auth-alert error">
                <AlertCircle size={16} />
                <span>{errorMessage}</span>
              </div>
            )}

            {successMessage && (
              <div className="auth-alert success">
                <Check size={16} />
                <span>{successMessage}</span>
              </div>
            )}

            {/* Email Address */}
            <div className="form-group">
              <label htmlFor="email">{t('emailLabel')}</label>
              <div className="input-field-wrapper">
                <Mail size={17} className="input-leading-icon" />
                <input
                  type="email"
                  id="email"
                  placeholder={t('emailPlaceholder')}
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                />
              </div>
            </div>

            {/* Password */}
            <div className="form-group">
              <label htmlFor="password">{t('passwordLabel')}</label>
              <div className="input-field-wrapper">
                <Lock size={17} className="input-leading-icon" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  id="password"
                  placeholder={t('passwordPlaceholder')}
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  required
                />
                <button
                  type="button"
                  className="toggle-password-btn"
                  onClick={() => setShowPassword(!showPassword)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            </div>

            {/* Remember Me & Forgot Password */}
            <div className="password-options">
              <label className="remember">
                <input
                  type="checkbox"
                  checked={rememberMe}
                  onChange={(e) => setRememberMe(e.target.checked)}
                />
                <span>{t('rememberMeLabel')}</span>
              </label>

              <a href="#forgot" className="forgot" onClick={(e) => {
                e.preventDefault();
                setErrorMessage('Password reset functionality will send a verification link to your email.');
              }}>
                {t('forgotPasswordLink')}
              </a>
            </div>

            {/* Submit Button */}
            <button
              type="submit"
              className="login-button"
              disabled={isLoading}
            >
              {isLoading ? t('signingInBtn') : t('login')}
            </button>

            {/* Divider */}
            <div className="divider">{t('orDivider')}</div>

            {/* Google Login Button */}
            <button
              type="button"
              className="google-button"
              onClick={handleGoogleLogin}
            >
              <svg className="google-icon-svg" viewBox="0 0 24 24">
                <path
                  fill="#4285F4"
                  d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.82-2.4 3.68v3.05h3.88c2.27-2.09 3.665-5.17 3.665-9.17z"
                />
                <path
                  fill="#34A853"
                  d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.05c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.1-6.72-4.93H1.25v3.15C3.26 21.36 7.33 24 12 24z"
                />
                <path
                  fill="#FBBC05"
                  d="M5.28 14.27c-.25-.72-.38-1.49-.38-2.27s.13-1.55.38-2.27V6.58H1.25C.45 8.18 0 9.98 0 12s.45 3.82 1.25 5.42l4.03-3.15z"
                />
                <path
                  fill="#EA4335"
                  d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.33 0 3.26 2.64 1.25 6.58l4.03 3.15c.95-2.83 3.6-4.98 6.72-4.98z"
                />
              </svg>
              <span>{t('continueGoogleBtn')}</span>
            </button>

            {/* Switch to Signup */}
            <div className="signup-text">
              {t('noAccountText')}
              <Link to="/signup">{t('createAccountLink')}</Link>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
};

export default Login;
