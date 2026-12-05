import React from 'react';
import { UserPlus, ListChecks, Sparkles } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';

const HowItWorks = () => {
  const { t } = useLanguage();
  
  const steps = [
    {
      number: 1,
      icon: UserPlus,
      title: t('step1Title'),
      description: t('step1Desc')
    },
    {
      number: 2,
      icon: ListChecks,
      title: t('step2Title'),
      description: t('step2Desc')
    },
    {
      number: 3,
      icon: Sparkles,
      title: t('step3Title'),
      description: t('step3Desc')
    }
  ];

  return (
    <section className="how-it-works-section">
      <div className="section-label">{t('howItWorksLabel')}</div>
      <h2>{t('howItWorksTitle')}</h2>
      <div className="steps-grid">
        {steps.map((step, index) => {
          const Icon = step.icon;
          return (
            <div className="step-card" key={index}>
              <div className="step-header">
                <div className="step-number">{step.number}</div>
                <Icon size={24} className="step-icon" />
              </div>
              <h3>{step.title}</h3>
              <p>{step.description}</p>
            </div>
          );
        })}
      </div>
    </section>
  );
};

export default HowItWorks;
