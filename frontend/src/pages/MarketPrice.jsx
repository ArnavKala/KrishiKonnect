import React, { useState, useMemo, useEffect, useRef } from 'react';
import { Link } from 'react-router-dom';
import { 
  ArrowLeft, 
  Search, 
  TrendingUp
} from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';
import { karnatakaCropsData } from '../data/cropPrices';
import { fetchCropsSummary } from '../services/marketApi';
import CropBarChart from '../components/CropBarChart';
import CropWeeklyTrend from '../components/CropWeeklyTrend';
import Header from '../components/Header';

const MarketPrice = () => {
  const { language, t, getCachedText } = useLanguage();
  const [crops, setCrops] = useState(karnatakaCropsData);
  const [selectedCropId, setSelectedCropId] = useState(karnatakaCropsData[0].id);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState('ALL');
  const analysisSectionRef = useRef(null);

  const handleSelectCrop = (crop) => {
    if (crop && crop.id) {
      setSelectedCropId(crop.id);
      // Automatically scroll down to the analysis chart
      setTimeout(() => {
        if (analysisSectionRef.current) {
          analysisSectionRef.current.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }
      }, 50);
    }
  };

  // Fetch live crop data from Spring Boot & MySQL on mount
  useEffect(() => {
    let isMounted = true;
    fetchCropsSummary()
      .then((liveData) => {
        if (isMounted && liveData && liveData.length > 0) {
          setCrops(liveData);
        }
      })
      .catch((err) => {
        console.warn('Backend not reached, using fallback mock data:', err);
      });
    return () => {
      isMounted = false;
    };
  }, []);

  // Filter crops by search query and category
  const filteredCrops = useMemo(() => {
    return crops.filter((crop) => {
      const nameEn = crop.name?.en?.toLowerCase() || '';
      const nameKn = crop.name?.kn?.toLowerCase() || '';
      const marketEn = crop.market?.en?.toLowerCase() || '';
      const marketKn = crop.market?.kn?.toLowerCase() || '';
      const query = searchQuery.toLowerCase().trim();

      const matchesSearch = 
        !query || 
        nameEn.includes(query) || 
        nameKn.includes(query) || 
        marketEn.includes(query) || 
        marketKn.includes(query);

      const matchesCategory = 
        selectedCategory === 'ALL' || 
        crop.category?.en?.toUpperCase() === selectedCategory.toUpperCase();

      return matchesSearch && matchesCategory;
    });
  }, [crops, searchQuery, selectedCategory]);

  const selectedCrop = useMemo(() => {
    return crops.find((c) => c.id === selectedCropId) || filteredCrops[0] || crops[0];
  }, [crops, selectedCropId, filteredCrops]);

  // Categories list
  const categories = [
    { id: 'ALL', label: { en: 'All Crops', kn: 'ಎಲ್ಲಾ ಬೆಳೆಗಳು' } },
    { id: 'CEREAL', label: { en: 'Cereals & Millets', kn: 'ಧಾನ್ಯ ಮತ್ತು ಸಿರಿಧಾನ್ಯ' } },
    { id: 'VEGETABLE', label: { en: 'Vegetables', kn: 'ತರಕಾರಿಗಳು' } },
    { id: 'PULSE', label: { en: 'Pulses', kn: 'ದ್ವಿದಳ ಧಾನ್ಯ' } },
    { id: 'COMMERCIAL', label: { en: 'Commercial', kn: 'ವಾಣಿಜ್ಯ ಬೆಳೆಗಳು' } }
  ];

  // Ensure page opens at the very top
  useEffect(() => {
    window.scrollTo({ top: 0, left: 0, behavior: 'instant' });
  }, []);

  return (
    <div className="market-price-page one-page-flow">
      <Header />

      <main className="market-price-container compact-view">
        {/* Top Header & Breadcrumb */}
        <div className="market-top-bar">
          <Link to="/" className="back-link">
            <ArrowLeft size={16} />
            <span>{t('backToHome')}</span>
          </Link>

          <div className="market-header-center">
            <h1 className="market-main-title">{t('marketPriceTitle')}</h1>
          </div>

          <div className="live-status-indicator">
            <span className="live-dot pulse"></span>
            <span className="live-text">{t('liveBadge')}</span>
            <span className="live-time">• {getCachedText('APMC Real-time')}</span>
          </div>
        </div>

        {/* Search Bar and Categories in a clean single bar */}
        <div className="filters-control-bar compact-bar">
          <div className="search-input-box">
            <Search size={16} className="search-icon" />
            <input
              type="text"
              placeholder={t('searchCropPlaceholder')}
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
            />
            {searchQuery && (
              <button className="clear-search-btn" onClick={() => setSearchQuery('')}>
                ×
              </button>
            )}
          </div>

          <div className="category-tabs-group">
            {categories.map((cat) => (
              <button
                key={cat.id}
                className={`category-tab-btn ${selectedCategory === cat.id ? 'active' : ''}`}
                onClick={() => setSelectedCategory(cat.id)}
              >
                {cat.label[language] || getCachedText(cat.label.en)}
              </button>
            ))}
          </div>
        </div>

        {/* 1. ONE PAGE BAR CHART */}
        <section className="chart-main-section">
          <CropBarChart 
            crops={filteredCrops.length > 0 ? filteredCrops : crops} 
            selectedCrop={selectedCrop}
            onSelectCrop={handleSelectCrop}
          />
        </section>

        {/* 2 & 3. 3 DYNAMIC CHANGING STAT BOXES + VARIATION GRAPH */}
        {selectedCrop && (
          <section 
            id="trend-analysis-section" 
            ref={analysisSectionRef} 
            className="trend-analysis-section"
          >
            <CropWeeklyTrend crop={selectedCrop} />
          </section>
        )}
      </main>
    </div>
  );
};

export default MarketPrice;
