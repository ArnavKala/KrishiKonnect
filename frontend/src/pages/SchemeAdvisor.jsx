import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowLeft, Landmark } from 'lucide-react';
import Header from '../components/Header';
import FarmerProfileForm from '../components/FarmerProfileForm';
import SchemeResults from '../components/SchemeResults';
import { useLanguage } from '../context/LanguageContext';
import { GOVERNMENT_SCHEMES } from '../data/schemesData';
import './SchemeAdvisor.css';

function splitList(str) {
  if (!str) return [];
  return str
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);
}

function evaluateSchemesLocally(profile) {
  const farmerState = (profile.state || '').trim().toLowerCase();
  const farmerCrops = (profile.cropsCultivated || []).map((c) => c.toLowerCase());
  const farmerDocs = (profile.requiredDocuments || []).map((d) => d.toLowerCase());
  const farmerOwnership = (profile.landOwnership || '').toLowerCase();
  const farmerIrrigation = (profile.irrigationType || '').toLowerCase();
  const farmerCategory = (profile.socialCategory || '').toLowerCase();

  return GOVERNMENT_SCHEMES.map((scheme) => {
    let score = 40;
    let eligible = true;
    const reasons = [];
    const missingDocs = [];
    const blockers = [];

    const states = splitList(scheme.allowedStates).map((s) => s.toLowerCase());
    if (states.length > 0 && !states.includes('all') && !states.includes('nationwide')) {
      if (!states.includes(farmerState)) {
        eligible = false;
        blockers.push(`State restricted to ${scheme.allowedStates}`);
      } else {
        score += 25;
        reasons.push(`Available in ${profile.state}`);
      }
    } else {
      score += 15;
      reasons.push('Pan-India Central scheme');
    }

    if (scheme.minLandAcres != null && scheme.minLandAcres > 0) {
      if ((profile.landAreaAcres || 0) < scheme.minLandAcres) {
        eligible = false;
        blockers.push(`Requires at least ${scheme.minLandAcres} acres`);
      } else {
        score += 10;
        reasons.push('Meets landholding criteria');
      }
    }

    const reqOwnership = (scheme.landOwnership || '').toLowerCase();
    if (reqOwnership && reqOwnership !== 'all' && farmerOwnership && reqOwnership !== farmerOwnership) {
      eligible = false;
      blockers.push(`Requires ${scheme.landOwnership} land`);
    }

    const allowedCrops = splitList(scheme.cropCategories).map((c) => c.toLowerCase());
    if (allowedCrops.length > 0 && !allowedCrops.includes('all')) {
      const hasCrop = farmerCrops.some((c) => allowedCrops.includes(c));
      if (!hasCrop) {
        eligible = false;
        blockers.push(`For ${scheme.cropCategories} growers`);
      } else {
        score += 15;
        reasons.push('Matches your crop');
      }
    }

    const allowedIrr = splitList(scheme.irrigationTypes).map((i) => i.toLowerCase());
    if (allowedIrr.length > 0 && !allowedIrr.includes('all') && farmerIrrigation) {
      if (allowedIrr.includes(farmerIrrigation)) {
        score += 5;
      }
    }

    if (scheme.maxIncome != null && profile.annualIncome > scheme.maxIncome) {
      eligible = false;
      blockers.push(`Income must be <= ₹${scheme.maxIncome}`);
    }

    if (scheme.womenPriority) {
      if (profile.isWomenHeaded) {
        score += 10;
        reasons.push('Priority for Women farmers/SHG');
      } else {
        eligible = false;
        blockers.push('Women SHG / Women farmer priority scheme');
      }
    }

    const allowedSocial = splitList(scheme.socialCategories).map((s) => s.toLowerCase());
    if (allowedSocial.length > 0 && !allowedSocial.includes('all') && farmerCategory) {
      if (allowedSocial.includes(farmerCategory) || (profile.isWomenHeaded && allowedSocial.includes('women'))) {
        score += 5;
      }
    }

    const reqDocs = splitList(scheme.requiredDocuments);
    for (const doc of reqDocs) {
      if (!farmerDocs.includes(doc.toLowerCase())) {
        missingDocs.push(doc);
      }
    }

    let matchStatus = 'ELIGIBLE';
    if (!eligible) {
      matchStatus = 'NOT_ELIGIBLE';
      score = Math.min(score, 35);
    } else if (missingDocs.length > 0) {
      matchStatus = 'PARTIALLY_ELIGIBLE';
      score = Math.max(55, Math.min(90, score - missingDocs.length * 5));
    } else {
      score = Math.min(100, score + 10);
    }

    return {
      schemeCode: scheme.schemeCode,
      title: scheme.title,
      level: scheme.level,
      category: scheme.category,
      shortSummary: scheme.shortSummary,
      benefitAmount: scheme.benefitAmount,
      applicationSteps: scheme.applicationSteps,
      matchStatus,
      matchScore: score,
      qualifyReasons: eligible ? reasons.join(' • ') : blockers.join(' • '),
      missingDocs,
      applyUrl: scheme.applyUrl,
      deadlineText: scheme.deadlineText
    };
  }).sort((a, b) => b.matchScore - a.matchScore);
}

export default function SchemeAdvisor() {
  const { t } = useLanguage();
  const [results, setResults] = useState(() =>
    evaluateSchemesLocally({
      state: 'Karnataka',
      landAreaAcres: 2.5,
      landOwnership: 'Owned',
      cropsCultivated: ['Paddy', 'Wheat'],
      irrigationType: 'Rainfed',
      annualIncome: 120000,
      socialCategory: 'General',
      isWomenHeaded: false,
      requiredDocuments: ['Aadhaar', 'BankPassbook', 'LandRecord']
    })
  );
  const [isLoading, setIsLoading] = useState(false);
  const [dataSource, setDataSource] = useState('local');

  useEffect(() => {
    window.scrollTo({ top: 0, left: 0, behavior: 'instant' });
  }, []);

  const submitProfile = async (submittedProfile) => {
    setIsLoading(true);
    try {
      const resp = await fetch(`${import.meta.env.VITE_API_BASE_URL || ''}/api/schemes/recommend`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(submittedProfile)
      });
      if (!resp.ok) throw new Error('Backend error');
      const data = await resp.json();
      if (Array.isArray(data) && data.length > 0) {
        setResults(data);
        setDataSource('backend');
      } else {
        setResults(evaluateSchemesLocally(submittedProfile));
        setDataSource('local');
      }
    } catch {
      setResults(evaluateSchemesLocally(submittedProfile));
      setDataSource('local');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="sa-page">
      <Header />

      <main className="sa-container">
        {/* Top Navigation Row */}
        <div className="sa-topbar-row">
          <Link to="/" className="sa-back-link">
            <ArrowLeft size={16} />
            <span>{t('backToHome')}</span>
          </Link>

          <div className="sa-topbar-right">
            <span className="sa-sync-pill">
              <span className="sa-sync-dot" />
              {dataSource === 'backend' ? t('schemeLiveApiBadge') : t('schemeReadyBadge')}
            </span>
          </div>
        </div>

        {/* Hero Header */}
        <header className="sa-hero-banner">
          <div className="sa-hero-icon-box">
            <Landmark size={26} />
          </div>
          <div className="sa-hero-text">
            <h1>{t('service2Title')}</h1>
            <p>{t('schemeAdvisorSubtitle')}</p>
          </div>
        </header>

        {/* Horizontal Filter & Expandable Profile Bar */}
        <FarmerProfileForm onSubmit={submitProfile} isLoading={isLoading} />

        {/* 4-Cards-Per-Row Scheme Grid */}
        <SchemeResults results={results} />
      </main>
    </div>
  );
}
