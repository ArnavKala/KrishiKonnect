import React from 'react';
import { useLanguage } from '../context/LanguageContext';

const Problem = () => {
  const { t } = useLanguage();
  
  return (
    <section className="problem-section">
      <div className="section-label">{t('problemLabel')}</div>
      <h2>{t('problemTitle')}</h2>
      <p>{t('problemDesc')}</p>
    </section>
  );
};

export default Problem;
