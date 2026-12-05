import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { User, Mail, Phone, Lock, Eye, EyeOff, LogIn, Check, AlertCircle } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useLanguage } from '../context/LanguageContext';
import './Login.css';

const Signup = () => {
  const navigate = useNavigate();
  const { signup } = useAuth();
  const { t } = useLanguage();

  const [fullName, setFullName] = useState('');
  const [email, setEmail] = useState('');
  const [mobileNumber, setMobileNumber] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const [isLoading, setIsLoading] = useState(false);
  const [errorMessage, setErrorMessage] = useState('');
  const [successMessage, setSuccessMessage] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErrorMessage('');

    if (!fullName || !email || !mobileNumber || !password || !confirmPassword) {
      setErrorMessage('Please fill in all the required fields.');
      return;
    }

    if (password !== confirmPassword) {
      setErrorMessage('Passwords do not match. Please verify and try again.');
      return;
    }

    if (password.length < 6) {
      setErrorMessage('Password must be at least 6 characters long.');
      return;
    }

    setIsLoading(true);
    const res = await signup({ fullName, email, mobileNumber, password });
    setIsLoading(false);

    if (res.success) {
      setSuccessMessage(`Account created! Welcome, ${fullName}. Entering One Step...`);
      setTimeout(() => {
        navigate('/', { replace: true });
      }, 500);
    } else {
      setErrorMessage(res.message || 'Failed to create account.');
    }
  };

  return (
    <div className="login-page-wrapper">
      {/* Top action navigation */}
      <Link to="/login" className="login-back-nav">
        <LogIn size={16} />
        <span>{t('alreadyAccountBtn')}</span>
      </Link>

      <div className="auth-container">
        {/* LEFT BRAND SECTION */}
        <div className="brand-section">
          <div className="logo">
            <div className="logo-circle">O</div>
            <span>{t('appName')}</span>
          </div>

          <div className="brand-middle">
            <h1>{t('signupHeadline')}</h1>
            <p>{t('signupDesc')}</p>
          </div>

          <div className="features">
            <div className="feature">
              <div className="feature-check">
                <Check size={16} strokeWidth={2.5} />
              </div>
              <span>{t('signupFeaturePrices')}</span>
            </div>

            <div className="feature">
              <div className="feature-check">
                <Check size={16} strokeWidth={2.5} />
              </div>
              <span>{t('signupFeatureSchemes')}</span>
            </div>

            <div className="feature">
              <div className="feature-check">
                <Check size={16} strokeWidth={2.5} />
              </div>
              <span>{t('signupFeatureResources')}</span>
            </div>
          </div>
        </div>

        {/* RIGHT FORM SECTION */}
        <div className="form-section">
          <form className="login-form" onSubmit={handleSubmit}>
            <div className="form-header" style={{ marginBottom: '22px' }}>
              <h2>{t('createAccountTitle')}</h2>
              <p>{t('createAccountSub')}</p>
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

            {/* Full Name */}
            <div className="form-group" style={{ marginBottom: '16px' }}>
              <label htmlFor="fullName">{t('fullNameLabel')}</label>
              <div className="input-field-wrapper">
                <User size={17} className="input-leading-icon" />
                <input
                  type="text"
                  id="fullName"
                  placeholder={t('fullNamePlaceholder')}
                  value={fullName}
                  onChange={(e) => setFullName(e.target.value)}
                  required
                />
              </div>
            </div>

            {/* Email Address */}
            <div className="form-group" style={{ marginBottom: '16px' }}>
              <label htmlFor="signup-email">{t('emailLabel')}</label>
              <div className="input-field-wrapper">
                <Mail size={17} className="input-leading-icon" />
                <input
                  type="email"
                  id="signup-email"
                  placeholder={t('emailPlaceholder')}
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  required
                />
              </div>
            </div>

            {/* Mobile Number */}
            <div className="form-group" style={{ marginBottom: '16px' }}>
              <label htmlFor="mobile">{t('mobileLabel')}</label>
              <div className="input-field-wrapper">
                <Phone size={17} className="input-leading-icon" />
                <input
                  type="tel"
                  id="mobile"
                  placeholder={t('mobilePlaceholder')}
                  value={mobileNumber}
                  onChange={(e) => setMobileNumber(e.target.value)}
                  required
                />
              </div>
            </div>

            {/* Password */}
            <div className="form-group" style={{ marginBottom: '16px' }}>
              <label htmlFor="signup-password">{t('passwordLabel')}</label>
              <div className="input-field-wrapper">
                <Lock size={17} className="input-leading-icon" />
                <input
                  type={showPassword ? 'text' : 'password'}
                  id="signup-password"
                  placeholder={t('createPasswordPlaceholder')}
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

            {/* Confirm Password */}
            <div className="form-group" style={{ marginBottom: '22px' }}>
              <label htmlFor="confirmPassword">{t('confirmPasswordLabel')}</label>
              <div className="input-field-wrapper">
                <Lock size={17} className="input-leading-icon" />
                <input
                  type={showConfirmPassword ? 'text' : 'password'}
                  id="confirmPassword"
                  placeholder={t('confirmPasswordPlaceholder')}
                  value={confirmPassword}
                  onChange={(e) => setConfirmPassword(e.target.value)}
                  required
                />
                <button
                  type="button"
                  className="toggle-password-btn"
                  onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                  aria-label={showConfirmPassword ? 'Hide password' : 'Show password'}
                >
                  {showConfirmPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
            </div>

            {/* Submit Button */}
            <button
              type="submit"
              className="login-button"
              disabled={isLoading}
            >
              {isLoading ? t('creatingAccountBtn') : t('createAccountTitle')}
            </button>

            {/* Switch to Login */}
            <div className="signup-text" style={{ marginTop: '20px' }}>
              {t('alreadyAccountText')}
              <Link to="/login">{t('logInLink')}</Link>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
};

export default Signup;
