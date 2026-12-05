import React from 'react';
import { useLanguage } from '../context/LanguageContext';

const Stats = () => {
  const { t } = useLanguage();
  
  const statItems = [
    { value: '2,800+', label: t('statMandi') },
    { value: '100+', label: t('statSchemes') },
    { value: '3', label: t('statLangs') }
  ];

  return (
    <section className="stats-section">
      {statItems.map((stat, index) => (
        <div className="stat-item" key={index}>
          <h3>{stat.value}</h3>
          <p>{stat.label}</p>
        </div>
      ))}
    </section>
  );
};

export default Stats;
