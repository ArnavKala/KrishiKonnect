import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { ArrowRight, Sprout, TrendingUp } from 'lucide-react';
import Button from './Button';
import { useLanguage } from '../context/LanguageContext';
import farmerHeroImg from '../assets/farmer-hero.png';

const Hero = () => {
  const { t } = useLanguage();
  const navigate = useNavigate();
  
  return (
    <section className="hero">
      <div className="hero-content">
        <div className="hero-badge">
          <Sprout size={16} />
          {t('heroBadge')}
        </div>
        <h1 className="hero-title">{t('heroTitle')}</h1>
        <p className="hero-desc">{t('heroDesc')}</p>
        <div className="hero-actions">
          <Button 
            variant="primary" 
            size="large"
            onClick={() => navigate('/market-price')}
          >
            {t('getStarted')} <ArrowRight size={18} />
          </Button>
          <Button 
            variant="outline" 
            size="large"
            onClick={() => {
              const el = document.querySelector('.services-section');
              if (el) el.scrollIntoView({ behavior: 'smooth' });
            }}
          >
            {t('learnMore')}
          </Button>
        </div>
      </div>
      <div className="hero-image-wrapper">
        <img 
          src={farmerHeroImg} 
          alt="Happy Indian farmer looking at phone in field" 
          className="hero-image"
        />
        <Link to="/market-price" className="price-overlay price-overlay-interactive">
          <div className="trend-icon">
            <TrendingUp size={20} />
          </div>
          <div className="price-info">
            <p>{t('priceOverlayLabel')}</p>
            <h4>{t('priceOverlayValue')}</h4>
            <span className="overlay-click-hint">Click for 7-day analysis →</span>
          </div>
        </Link>
      </div>
    </section>
  );
};

export default Hero;
