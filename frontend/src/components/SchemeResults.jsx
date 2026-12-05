import React, { useMemo, useState, useEffect } from 'react';
import {
  CheckCircle2,
  Star,
  LayoutGrid,
  ArrowRight,
  ExternalLink,
  Sprout,
  Droplets,
  ShieldCheck,
  Tractor,
  Sun,
  Landmark,
  FileWarning,
  Lightbulb,
  X,
  ClipboardList,
  Search
} from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';

function pickCategoryIcon(scheme) {
  const text = `${scheme.category || ''} ${scheme.title || ''}`.toLowerCase();
  if (text.includes('solar') || text.includes('kusum')) return Sun;
  if (text.includes('irrigation') || text.includes('drip') || text.includes('water') || text.includes('bhagya'))
    return Droplets;
  if (text.includes('insurance') || text.includes('bima') || text.includes('health')) return ShieldCheck;
  if (text.includes('loan') || text.includes('credit') || text.includes('kcc') || text.includes('pension') || text.includes('kisan'))
    return Landmark;
  if (text.includes('mechaniz') || text.includes('tractor') || text.includes('drone')) return Tractor;
  return Sprout;
}

export default function SchemeResults({ results }) {
  const { language, t, translateTexts, getCachedText } = useLanguage();
  const [statusFilter, setStatusFilter] = useState('ELIGIBLE');
  const [searchTerm, setSearchTerm] = useState('');
  const [selectedScheme, setSelectedScheme] = useState(null);
  const [isTranslating, setIsTranslating] = useState(false);

  const counts = useMemo(() => {
    const list = results || [];
    return {
      all: list.length,
      eligible: list.filter((s) => s.matchStatus === 'ELIGIBLE').length,
      recommended: list.filter((s) => s.matchStatus === 'PARTIALLY_ELIGIBLE').length
    };
  }, [results]);

  const filteredResults = useMemo(() => {
    const list = results || [];
    const q = searchTerm.trim().toLowerCase();

    return list.filter((s) => {
      const statusOk =
        statusFilter === 'ALL'
          ? true
          : statusFilter === 'ELIGIBLE'
          ? s.matchStatus === 'ELIGIBLE'
          : s.matchStatus === 'PARTIALLY_ELIGIBLE' || s.matchStatus === 'ELIGIBLE';

      const searchOk =
        !q ||
        (s.title || '').toLowerCase().includes(q) ||
        getCachedText(s.title || '').toLowerCase().includes(q) ||
        (s.category || '').toLowerCase().includes(q) ||
        (s.shortSummary || '').toLowerCase().includes(q) ||
        (s.level || '').toLowerCase().includes(q);

      return statusOk && searchOk;
    });
  }, [results, statusFilter, searchTerm, getCachedText]);

  useEffect(() => {
    let active = true;
    if (language === 'en' || filteredResults.length === 0) {
      return;
    }

    const visibleSlice = filteredResults.slice(0, 20);
    const stringsToTranslate = [];
    for (const s of visibleSlice) {
      if (s.title) stringsToTranslate.push(s.title);
      if (s.benefitAmount) stringsToTranslate.push(s.benefitAmount);
      if (s.shortSummary) stringsToTranslate.push(s.shortSummary);
      if (s.qualifyReasons) stringsToTranslate.push(s.qualifyReasons);
      if (s.level) stringsToTranslate.push(s.level);
    }

    if (stringsToTranslate.length === 0) return;

    const startId = setTimeout(() => {
      if (active) setIsTranslating(true);
    }, 0);
    translateTexts(stringsToTranslate, language).finally(() => {
      clearTimeout(startId);
      if (active) setIsTranslating(false);
    });

    return () => {
      active = false;
      clearTimeout(startId);
    };
  }, [language, filteredResults, translateTexts]);

  useEffect(() => {
    if (!selectedScheme || language === 'en') return;
    const modalTexts = [
      selectedScheme.level,
      selectedScheme.title,
      selectedScheme.benefitAmount,
      selectedScheme.shortSummary,
      selectedScheme.applicationSteps,
      ...(selectedScheme.missingDocs || [])
    ].filter(Boolean);
    if (modalTexts.length > 0) {
      translateTexts(modalTexts, language);
    }
  }, [selectedScheme, language, translateTexts]);

  if (!results || results.length === 0) {
    return (
      <div className="sa-card sa-empty-card">
        <p>{t('noSchemesMatched')}</p>
      </div>
    );
  }

  return (
    <div className="sa-results-section">
      {/* Summary & Tabs Bar */}
      <div className="sa-results-topbar">
        <div className="sa-elig-left">
          <div className="sa-elig-check">
            <CheckCircle2 size={18} />
          </div>
          <div>
            <h3>{t('eligibleBannerTitle', { count: counts.eligible })}</h3>
            <p>
              {t('eligibleBannerSub')}
              {isTranslating ? ` • ${t('translatingNotice')}` : ''}
            </p>
          </div>
        </div>

        <div className="sa-tabs-toolbar">
          <div className="sa-tabs-group">
            <button
              type="button"
              className={`sa-tab-pill ${statusFilter === 'ELIGIBLE' ? 'active' : ''}`}
              onClick={() => setStatusFilter('ELIGIBLE')}
            >
              <CheckCircle2 size={14} />
              <span>{t('eligibleTab', { count: counts.eligible })}</span>
            </button>
            <button
              type="button"
              className={`sa-tab-pill ${statusFilter === 'RECOMMENDED' ? 'active' : ''}`}
              onClick={() => setStatusFilter('RECOMMENDED')}
            >
              <Star size={14} />
              <span>{t('docsNeededTab', { count: counts.recommended })}</span>
            </button>
            <button
              type="button"
              className={`sa-tab-pill ${statusFilter === 'ALL' ? 'active' : ''}`}
              onClick={() => setStatusFilter('ALL')}
            >
              <LayoutGrid size={14} />
              <span>{t('allSchemesTab', { count: counts.all })}</span>
            </button>
          </div>

          <div className="sa-inline-search">
            <Search size={14} />
            <input
              type="text"
              placeholder={t('searchListPlaceholder')}
              value={searchTerm}
              onChange={(e) => setSearchTerm(e.target.value)}
            />
          </div>
        </div>
      </div>

      {/* 4-Cards-Per-Row Grid */}
      {filteredResults.length === 0 ? (
        <div className="sa-card sa-empty-card">
          <p>{t('noSchemesMatched')}</p>
        </div>
      ) : (
        <div className="sa-scheme-grid-4">
          {filteredResults.map((scheme) => {
            const IconComp = pickCategoryIcon(scheme);
            const isPartial = scheme.matchStatus === 'PARTIALLY_ELIGIBLE';
            const isIneligible = scheme.matchStatus === 'NOT_ELIGIBLE';

            return (
              <article
                key={scheme.schemeCode}
                className={`sa-scheme-card-tile ${isIneligible ? 'is-muted' : ''}`}
              >
                <div className="sa-tile-head">
                  <div className="sa-scheme-icon-circle">
                    <IconComp size={20} />
                  </div>
                  <div className="sa-tile-badges">
                    <span className="sa-match-pill">
                      {t('matchBadge', { score: scheme.matchScore })}
                    </span>
                    {scheme.level && (
                      <span className="sa-level-pill">{getCachedText(scheme.level)}</span>
                    )}
                  </div>
                </div>

                <h4 className="sa-tile-title">{getCachedText(scheme.title)}</h4>

                {scheme.benefitAmount && (
                  <div className="sa-tile-benefit">
                    <span className="sa-benefit-label">{t('benefitLabel')}</span>{' '}
                    <strong>{getCachedText(scheme.benefitAmount)}</strong>
                  </div>
                )}

                {scheme.shortSummary && (
                  <p className="sa-tile-desc">{getCachedText(scheme.shortSummary)}</p>
                )}

                {isPartial && scheme.missingDocs && scheme.missingDocs.length > 0 && (
                  <div className="sa-missing-note">
                    <FileWarning size={13} />
                    <span>
                      {t('neededDocsLabel')}{' '}
                      {scheme.missingDocs.map((d) => getCachedText(d)).join(', ')}
                    </span>
                  </div>
                )}

                {isIneligible && scheme.qualifyReasons && (
                  <p className="sa-blocker-note">{getCachedText(scheme.qualifyReasons)}</p>
                )}

                <div className="sa-tile-footer">
                  {scheme.applyUrl && (
                    <a
                      href={scheme.applyUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="sa-apply-btn"
                    >
                      <span>{t('applyOnlineBtn')}</span>
                      <ExternalLink size={13} />
                    </a>
                  )}
                  <button
                    type="button"
                    className="sa-know-more-btn"
                    onClick={() => setSelectedScheme(scheme)}
                  >
                    <span>{t('knowMoreBtn')}</span>
                    <ArrowRight size={13} />
                  </button>
                </div>
              </article>
            );
          })}
        </div>
      )}

      {/* Helpful Tips Footer Strip */}
      <aside className="sa-tips-card">
        <div className="sa-tips-icon">
          <Lightbulb size={18} />
        </div>
        <div>
          <h4>{t('helpfulTipsTitle')}</h4>
          <p>{t('helpfulTipsBody')}</p>
        </div>
      </aside>

      {/* Details / Step-by-Step Modal */}
      {selectedScheme && (
        <div className="sa-modal-backdrop" onClick={() => setSelectedScheme(null)}>
          <div className="sa-modal" onClick={(e) => e.stopPropagation()}>
            <div className="sa-modal-header">
              <div>
                <span className="sa-modal-badge">
                  {getCachedText(selectedScheme.level || 'Government Scheme')}
                </span>
                <h3>{getCachedText(selectedScheme.title)}</h3>
              </div>
              <button
                type="button"
                className="sa-modal-close"
                onClick={() => setSelectedScheme(null)}
                aria-label="Close modal"
              >
                <X size={18} />
              </button>
            </div>

            <div className="sa-modal-body">
              {selectedScheme.benefitAmount && (
                <div className="sa-modal-benefit">
                  <strong>{t('benefitLabel')}</strong>{' '}
                  {getCachedText(selectedScheme.benefitAmount)}
                </div>
              )}

              {selectedScheme.shortSummary && <p>{getCachedText(selectedScheme.shortSummary)}</p>}

              {selectedScheme.applicationSteps && (
                <div className="sa-modal-steps">
                  <h4>
                    <ClipboardList size={15} /> {t('stepGuideTitle')}
                  </h4>
                  <p>{getCachedText(selectedScheme.applicationSteps)}</p>
                </div>
              )}

              {selectedScheme.missingDocs && selectedScheme.missingDocs.length > 0 && (
                <div className="sa-missing-note">
                  <FileWarning size={14} />
                  <span>
                    {t('docsToArrangeLabel')}{' '}
                    {selectedScheme.missingDocs.map((d) => getCachedText(d)).join(', ')}
                  </span>
                </div>
              )}
            </div>

            <div className="sa-modal-footer">
              <button
                type="button"
                className="sa-edit-btn"
                onClick={() => setSelectedScheme(null)}
              >
                {t('closeBtn')}
              </button>
              {selectedScheme.applyUrl && (
                <a
                  href={selectedScheme.applyUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="sa-apply-btn"
                >
                  <span>{t('goToPortalBtn')}</span>
                  <ExternalLink size={14} />
                </a>
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
