import React, { useState, useRef, useEffect } from 'react';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Globe, Sprout, ChevronDown, ChevronUp, TrendingUp, LogOut, TestTube, Landmark } from 'lucide-react';
import Button from './Button';
import { useLanguage } from '../context/LanguageContext';
import { useAuth } from '../context/AuthContext';

const Header = () => {
  const { language, toggleLanguage, t } = useLanguage();
  const { user, isAuthenticated, logout } = useAuth();
  const navigate = useNavigate();
  const [isDropdownOpen, setIsDropdownOpen] = useState(false);
  const dropdownRef = useRef(null);
  const location = useLocation();

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const languages = [
    { code: 'en', label: 'English' },
    { code: 'hi', label: 'हिंदी' },
    { code: 'kn', label: 'ಕನ್ನಡ' },
    { code: 'mr', label: 'मराठी' }
  ];

  const currentLangLabel = languages.find(l => l.code === language)?.label;

  useEffect(() => {
    const handleClickOutside = (event) => {
      if (dropdownRef.current && !dropdownRef.current.contains(event.target)) {
        setIsDropdownOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    return () => document.removeEventListener('mousedown', handleClickOutside);
  }, []);

  return (
    <header className="header">
      <Link to="/" className="logo-link">
        <div className="logo-container">
          <div className="logo-icon">
            <Sprout size={24} />
          </div>
          <div className="logo-text">
            <span className="logo-title">{t('appName')}</span>
            <span className="logo-subtitle">{t('appSubtitle')}</span>
          </div>
        </div>
      </Link>

      <nav className="header-nav">
        <Link 
          to="/market-price" 
          className={`nav-link-btn ${location.pathname === '/market-price' ? 'active' : ''}`}
        >
          <TrendingUp size={16} />
          <span>{t('marketPriceNav')}</span>
        </Link>
        <Link 
          to="/soil-advisory" 
          className={`nav-link-btn ${location.pathname === '/soil-advisory' ? 'active' : ''}`}
        >
          <TestTube size={16} />
          <span>{t('soilAdvisoryNav')}</span>
        </Link>
        <Link 
          to="/scheme-advisor" 
          className={`nav-link-btn ${location.pathname === '/scheme-advisor' ? 'active' : ''}`}
        >
          <Landmark size={16} />
          <span>{t('schemeAdvisorNav')}</span>
        </Link>
      </nav>
      
      <div className="header-actions">
        <div className="language-dropdown-container" ref={dropdownRef}>
          <button 
            className="lang-selector" 
            onClick={() => setIsDropdownOpen(!isDropdownOpen)}
          >
            <Globe size={18} />
            {currentLangLabel}
            {isDropdownOpen ? <ChevronUp size={16} /> : <ChevronDown size={16} />}
          </button>
          
          {isDropdownOpen && (
            <div className="language-dropdown-menu">
              {languages.map((lang) => (
                <button
                  key={lang.code}
                  className={`language-dropdown-item ${language === lang.code ? 'active' : ''}`}
                  onClick={() => {
                    toggleLanguage(lang.code);
                    setIsDropdownOpen(false);
                  }}
                >
                  {lang.label}
                </button>
              ))}
            </div>
          )}
        </div>

        {isAuthenticated ? (
          <>
            <div className="user-profile-badge" title={user?.email || ''}>
              <div className="user-profile-avatar">
                {(user?.fullName?.[0] || user?.email?.[0] || 'U').toUpperCase()}
              </div>
              <span className="user-profile-name">
                {user?.fullName || user?.email?.split('@')[0] || 'Farmer'}
              </span>
            </div>
            <Button 
              variant="outline" 
              onClick={handleLogout}
              className="logout-nav-btn"
            >
              <LogOut size={16} />
              <span>{t('logout')}</span>
            </Button>
          </>
        ) : (
          <>
            <Link to="/login" style={{ textDecoration: 'none' }}>
              <Button variant="outline">{t('login')}</Button>
            </Link>
            <Link to="/signup" style={{ textDecoration: 'none' }}>
              <Button variant="primary">{t('signUp')}</Button>
            </Link>
          </>
        )}
      </div>
    </header>
  );
};

export default Header;
