import React, { useState, useRef, useEffect, useCallback, useMemo } from 'react';
import { Link } from 'react-router-dom';
import {
  ArrowLeft,
  UploadCloud,
  FileText,
  CheckCircle2,
  Trash2,
  FileCode2,
  ArrowDownCircle,
  FileCheck,
  Sprout,
  FlaskConical,
  Sparkles,
  History,
  AlertCircle,
  Lock,
  Edit3,
  RotateCcw,
} from 'lucide-react';
import Header from '../components/Header';
import { useLanguage } from '../context/LanguageContext';
import {
  analyzeSoilCard,
  analyzeManualSoil,
  uploadStructuredSoilFile,
  getRecentSoilAnalyses,
  getSoilAnalysisById,
  checkBackendHealth,
} from '../services/soilApi';
import './SoilAdvisory.css';

const SOIL_PARAM_META = [
  { key: 'ph', label: 'pH', unit: '', group: 'Core', core: true, trainMin: 5.2, trainMax: 8.1, physMin: 0, physMax: 14, placeholder: 'e.g. 6.5' },
  { key: 'nitrogen', label: 'Nitrogen (N)', unit: 'kg/ha', group: 'Macronutrient', core: true, trainMin: 161.3, trainMax: 295.0, physMin: 0, physMax: 2000, placeholder: 'e.g. 240' },
  { key: 'phosphorus', label: 'Phosphorus (P)', unit: 'kg/ha', group: 'Macronutrient', core: true, trainMin: 14.1, trainMax: 32.0, physMin: 0, physMax: 1000, placeholder: 'e.g. 22' },
  { key: 'potassium', label: 'Potassium (K)', unit: 'kg/ha', group: 'Macronutrient', core: true, trainMin: 100.7, trainMax: 420.0, physMin: 0, physMax: 5000, placeholder: 'e.g. 210' },
  { key: 'organicCarbon', label: 'Organic Carbon (OC)', unit: '%', group: 'Core', core: false, trainMin: 0.38, trainMax: 1.05, physMin: 0, physMax: 20, placeholder: 'e.g. 0.55' },
  { key: 'sulphur', label: 'Sulphur (S)', unit: 'ppm', group: 'Secondary', core: false, trainMin: 11.0, trainMax: 19.0, physMin: 0, physMax: 500, placeholder: 'e.g. 15' },
  { key: 'zinc', label: 'Zinc (Zn)', unit: 'ppm', group: 'Micronutrient', core: false, trainMin: 0.45, trainMax: 0.91, physMin: 0, physMax: 100, placeholder: 'e.g. 0.65' },
  { key: 'iron', label: 'Iron (Fe)', unit: 'ppm', group: 'Micronutrient', core: false, trainMin: 3.1, trainMax: 19.0, physMin: 0, physMax: 500, placeholder: 'e.g. 6.2' },
  { key: 'manganese', label: 'Manganese (Mn)', unit: 'ppm', group: 'Micronutrient', core: false, trainMin: 3.5, trainMax: 11.0, physMin: 0, physMax: 500, placeholder: 'e.g. 5.5' },
  { key: 'copper', label: 'Copper (Cu)', unit: 'ppm', group: 'Micronutrient', core: false, trainMin: 0.70, trainMax: 1.40, physMin: 0, physMax: 100, placeholder: 'e.g. 0.95' },
  { key: 'boron', label: 'Boron (B)', unit: 'ppm', group: 'Micronutrient', core: false, trainMin: 0.44, trainMax: 0.78, physMin: 0, physMax: 50, placeholder: 'e.g. 0.58' },
];

const EMPTY_MANUAL_VALUES = SOIL_PARAM_META.reduce((acc, item) => {
  acc[item.key] = '';
  return acc;
}, {});

function validateManualField(meta, rawValue) {
  const trimmed = (rawValue ?? '').trim();
  if (!trimmed) return null;

  if (!/^-?\d+(\.\d+)?$/.test(trimmed)) {
    return `${meta.label}: "${trimmed}" is not a valid numeric value.`;
  }

  const num = Number(trimmed);
  if (!Number.isFinite(num)) {
    return `${meta.label}: invalid number.`;
  }

  const unitSuffix = meta.unit ? ` ${meta.unit}` : '';
  if (num < meta.physMin || num > meta.physMax) {
    return `${meta.label} = ${num}${unitSuffix} cannot be considered (outside valid physical range ${meta.physMin}–${meta.physMax}${unitSuffix}).`;
  }

  if (num < meta.trainMin || num > meta.trainMax) {
    return `${meta.label} = ${num}${unitSuffix} cannot be considered as it is not in the Karnataka training dataset (${meta.trainMin}–${meta.trainMax}${unitSuffix}).`;
  }

  return null;
}

const SoilAdvisory = () => {
  const { t, getCachedText } = useLanguage();
  const fileInputRef = useRef(null);
  const manualInputRefs = useRef({});

  const [selectedFile, setSelectedFile] = useState(null);
  const [filePreviewUrl, setFilePreviewUrl] = useState(null);
  const [isDragActive, setIsDragActive] = useState(false);
  const [uploadError, setUploadError] = useState('');
  const [isSubmitted, setIsSubmitted] = useState(false);
  const [isProcessing, setIsProcessing] = useState(false);

  // Manual nutrient entry state (ONLY active when NO card is uploaded/read and NO result is shown)
  const [manualValues, setManualValues] = useState(EMPTY_MANUAL_VALUES);
  const [activeManualKey, setActiveManualKey] = useState(null);
  const [manualSubmitError, setManualSubmitError] = useState('');
  const [isManualResult, setIsManualResult] = useState(false);

  // Full KrishiKonnect SoilAnalysisResponse
  const [analysisResult, setAnalysisResult] = useState(null);
  // Legacy CSV/TXT/JSON structured upload fallback
  const [legacyResult, setLegacyResult] = useState(null);
  const [ocrError, setOcrError] = useState('');

  // Recent persisted reports & backend status
  const [recentAnalyses, setRecentAnalyses] = useState([]);
  const [backendUp, setBackendUp] = useState(null);

  // Strict lock: manual editing is ONLY allowed when no card is selected and no card/result info is shown
  const canEditManual = !selectedFile && !analysisResult && !legacyResult;

  const manualFieldErrors = useMemo(() => {
    const errs = {};
    for (const meta of SOIL_PARAM_META) {
      const err = validateManualField(meta, manualValues[meta.key]);
      if (err) errs[meta.key] = err;
    }
    return errs;
  }, [manualValues]);

  const hasAnyManualValue = useMemo(
    () => SOIL_PARAM_META.some((m) => manualValues[m.key].trim() !== ''),
    [manualValues]
  );

  const hasCoreManualValue = useMemo(
    () =>
      ['ph', 'nitrogen', 'phosphorus', 'potassium'].some(
        (key) => manualValues[key].trim() !== '' && !manualFieldErrors[key]
      ),
    [manualValues, manualFieldErrors]
  );

  const loadHistory = useCallback(async () => {
    try {
      const list = await getRecentSoilAnalyses();
      if (Array.isArray(list)) {
        setRecentAnalyses(list);
      }
    } catch {
      // Backend might be offline
    }
  }, []);

  useEffect(() => {
    window.scrollTo({ top: 0, left: 0, behavior: 'instant' });
    checkBackendHealth()
      .then(() => {
        setBackendUp(true);
        loadHistory();
      })
      .catch(() => setBackendUp(false));
  }, [loadHistory]);

  useEffect(() => {
    return () => {
      if (filePreviewUrl && filePreviewUrl.startsWith('blob:')) {
        URL.revokeObjectURL(filePreviewUrl);
      }
    };
  }, [filePreviewUrl]);

  const handleFileChange = (file) => {
    setUploadError('');
    setOcrError('');
    setManualSubmitError('');
    setAnalysisResult(null);
    setLegacyResult(null);
    setIsManualResult(false);
    setIsSubmitted(false);
    if (!file) return;

    const validExtensions = ['.pdf', '.png', '.jpg', '.jpeg', '.csv', '.txt', '.json'];
    const fileName = file.name.toLowerCase();
    const hasValidExt = validExtensions.some((ext) => fileName.endsWith(ext));

    if (!hasValidExt && !file.type.startsWith('image/') && file.type !== 'application/pdf') {
      setUploadError('Please upload a Soil Health Card (PDF, JPG, PNG) or a structured data file (CSV, TXT, JSON).');
      return;
    }

    if (file.size > 15 * 1024 * 1024) {
      setUploadError('File size exceeds 15 MB limit. Please select a smaller file.');
      return;
    }

    setSelectedFile(file);

    if (file.type.startsWith('image/')) {
      const url = URL.createObjectURL(file);
      setFilePreviewUrl(url);
    } else {
      setFilePreviewUrl(null);
    }
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setIsDragActive(false);
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      handleFileChange(e.dataTransfer.files[0]);
    }
  };

  const handleDragOver = (e) => {
    e.preventDefault();
    setIsDragActive(true);
  };

  const handleDragLeave = () => {
    setIsDragActive(false);
  };

  const handleRemoveFile = async () => {
    setSelectedFile(null);
    if (filePreviewUrl && filePreviewUrl.startsWith('blob:')) {
      URL.revokeObjectURL(filePreviewUrl);
    }
    setFilePreviewUrl(null);
    setUploadError('');
    setOcrError('');
    setManualSubmitError('');
    setAnalysisResult(null);
    setLegacyResult(null);
    setIsManualResult(false);
    setIsSubmitted(false);
    if (fileInputRef.current) {
      fileInputRef.current.value = '';
    }
  };

  const handleSubmit = async () => {
    if (!selectedFile) {
      setUploadError('Please select or upload a soil card file first.');
      return;
    }

    setIsProcessing(true);
    setOcrError('');
    setManualSubmitError('');
    setAnalysisResult(null);
    setLegacyResult(null);
    setIsManualResult(false);

    const lowerName = selectedFile.name.toLowerCase();
    const isStructuredDataFile =
      lowerName.endsWith('.csv') || lowerName.endsWith('.txt') || lowerName.endsWith('.json');

    try {
      if (isStructuredDataFile) {
        const data = await uploadStructuredSoilFile(selectedFile);
        setLegacyResult(data);
        setIsSubmitted(true);
      } else {
        const result = await analyzeSoilCard(selectedFile);
        setAnalysisResult(result);
        setIsSubmitted(true);
        setBackendUp(true);
        loadHistory();
      }
    } catch (err) {
      setOcrError(err.message || 'Could not reach backend server.');
    } finally {
      setIsProcessing(false);
    }
  };

  const handleManualInputChange = (key, value) => {
    if (!canEditManual) return;
    setManualSubmitError('');
    setOcrError('');
    setManualValues((prev) => ({ ...prev, [key]: value }));
  };

  const handleClearManual = () => {
    if (!canEditManual) return;
    setManualValues(EMPTY_MANUAL_VALUES);
    setManualSubmitError('');
    setActiveManualKey(null);
  };

  const handleManualSubmit = async () => {
    if (!canEditManual) return;
    setManualSubmitError('');
    setOcrError('');

    const errorList = Object.values(manualFieldErrors);
    if (errorList.length > 0) {
      setManualSubmitError(errorList[0]);
      return;
    }

    if (!hasCoreManualValue) {
      setManualSubmitError(
        'Please enter at least one core nutrient value (pH, Nitrogen, Phosphorus, or Potassium) within the Karnataka training dataset range.'
      );
      return;
    }

    const payload = {};
    for (const meta of SOIL_PARAM_META) {
      const trimmed = manualValues[meta.key].trim();
      payload[meta.key] = trimmed === '' ? null : Number(trimmed);
    }

    setIsProcessing(true);
    try {
      const result = await analyzeManualSoil(payload);
      setAnalysisResult(result);
      setIsManualResult(true);
      setIsSubmitted(true);
      setBackendUp(true);
      loadHistory();
    } catch (err) {
      setManualSubmitError(err.message || 'Manual soil analysis failed.');
    } finally {
      setIsProcessing(false);
    }
  };

  const handleSelectSavedAnalysis = async (id) => {
    setOcrError('');
    setUploadError('');
    setManualSubmitError('');
    setLegacyResult(null);
    setSelectedFile(null);
    if (filePreviewUrl && filePreviewUrl.startsWith('blob:')) {
      URL.revokeObjectURL(filePreviewUrl);
    }
    setFilePreviewUrl(null);
    try {
      const data = await getSoilAnalysisById(id);
      setAnalysisResult(data);
      setIsManualResult((data?.region || '').toLowerCase().includes('manual'));
      setIsSubmitted(true);
    } catch (err) {
      setOcrError(err.message);
    }
  };

  const formatScorePercent = (score) => {
    if (score == null) return 0;
    return Math.round(Number(score) * 100);
  };

  return (
    <div className="soil-advisory-page single-page-view">
      <Header />

      <main className="soil-main-container">
        {/* Navigation & Header */}
        <div className="soil-header-row">
          <div className="soil-topbar-actions">
            <Link to="/" className="soil-back-nav">
              <ArrowLeft size={16} />
              <span>{t('backToHome') || 'Back to Overview'}</span>
            </Link>

            <span className={`soil-status-pill ${backendUp === false ? 'offline' : ''}`}>
              <span className="soil-status-dot" />
              {backendUp === true
                ? getCachedText('KrishiKonnect Soil Engine Ready')
                : backendUp === false
                ? getCachedText('Backend Offline')
                : getCachedText('Checking Engine...')}
            </span>
          </div>

          <div className="soil-header-titles">
            <h1 className="soil-page-title">{t('soilTitle')}</h1>
            <p className="soil-page-subtitle">{t('soilSubtitle')}</p>
          </div>
        </div>

        {/* UPLOAD & ANALYSIS PANEL */}
        <section className="soil-card-panel soil-single-panel">
          {!selectedFile && !analysisResult && !legacyResult && (
            <div
              className={`soil-dropzone ${isDragActive ? 'drag-active' : ''}`}
              onDragOver={handleDragOver}
              onDragLeave={handleDragLeave}
              onDrop={handleDrop}
              onClick={() => fileInputRef.current?.click()}
            >
              <input
                ref={fileInputRef}
                type="file"
                accept=".pdf,image/png,image/jpeg,image/jpg,.csv,.txt,.json"
                style={{ display: 'none' }}
                onChange={(e) => handleFileChange(e.target.files?.[0])}
              />
              <div className="soil-dropzone-inner">
                <div className="dropzone-arrow-indicator">
                  <ArrowDownCircle size={44} strokeWidth={1.75} />
                </div>
                <h3 className="dropzone-title">{t('soilDropTitle')}</h3>
                <p className="dropzone-subtitle">{t('soilDropSubtitle')}</p>
                <div className="dropzone-browse-btn">
                  <UploadCloud size={18} />
                  <span>{t('soilChooseFileBtn')}</span>
                </div>
                <span className="dropzone-hints">{t('soilSupportedHint')}</span>
              </div>
            </div>
          )}

          {selectedFile && (
            <div className="selected-file-container">
              <div className="selected-file-preview-card">
                <div className="file-info-col">
                  <div className={`file-type-icon ${selectedFile.name.toLowerCase().endsWith('.pdf') ? 'pdf' : ''}`}>
                    {selectedFile.name.toLowerCase().endsWith('.pdf') ? <FileText size={24} /> : <FileCode2 size={24} />}
                  </div>
                  <div className="file-details">
                    <h4 className="file-name-text">{selectedFile.name}</h4>
                    <div className="file-meta-row">
                      <span>{(selectedFile.size / 1024).toFixed(1)} KB</span>
                      <span>•</span>
                      <span className="file-tag">
                        {selectedFile.type || selectedFile.name.split('.').pop()?.toUpperCase()}
                      </span>
                      <span>•</span>
                      <span className="status-ready">
                        <CheckCircle2 size={14} /> {t('soilReadyStatus')}
                      </span>
                    </div>
                  </div>
                </div>

                <button
                  type="button"
                  className="remove-file-btn"
                  onClick={handleRemoveFile}
                  title="Remove file / Reset"
                >
                  <Trash2 size={16} />
                  <span>{t('soilRemoveBtn')}</span>
                </button>
              </div>

              {filePreviewUrl && (
                <div className="image-thumbnail-wrapper">
                  <img src={filePreviewUrl} alt="Soil Card Preview" className="soil-img-preview" />
                </div>
              )}

              {!isSubmitted && (
                <div className="soil-submit-row">
                  <button
                    type="button"
                    className="analyze-action-btn"
                    onClick={handleSubmit}
                    disabled={isProcessing}
                  >
                    <FileCheck size={18} />
                    <span>{isProcessing ? t('soilProcessingBtn') : t('soilProcessBtn')}</span>
                  </button>
                </div>
              )}

              {isSubmitted && (
                <div className="terminal-live-banner">
                  <div className="banner-top">
                    <CheckCircle2 size={22} className="banner-icon-success" />
                    <div>
                      <h4 className="banner-heading">{t('soilTerminalSuccessTitle')}</h4>
                      <p className="banner-text">{t('soilTerminalSuccessBody')}</p>
                    </div>
                  </div>
                  <div className="terminal-refresh-action">
                    <button
                      type="button"
                      className="reset-fresh-btn"
                      onClick={handleRemoveFile}
                    >
                      {t('soilUploadAnotherBtn')}
                    </button>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* MANUAL NUTRIENT ENTRY MODE — ONLY ACTIVE WHEN NO CARD / RESULT IS SHOWN */}
          {canEditManual && (
            <div className="manual-entry-section">
              <div className="manual-entry-divider">
                <span>{getCachedText('OR ENTER NUTRIENT VALUES MANUALLY (NO CARD UPLOADED)')}</span>
              </div>

              <div className="manual-entry-header">
                <div className="manual-header-left">
                  <Edit3 size={18} />
                  <div>
                    <h3>{getCachedText('Manual Soil Nutrient Entry')}</h3>
                    <p>
                      {getCachedText(
                        'Click any nutrient value button below to enter your reading. Only values inside the Karnataka training dataset range are accepted.'
                      )}
                    </p>
                  </div>
                </div>
                <span className="farm-badge region-badge">
                  📍 {getCachedText('Assumed Region: Karnataka')}
                </span>
              </div>

              <div className="params-grid manual-params-grid">
                {SOIL_PARAM_META.map((meta) => {
                  const val = manualValues[meta.key];
                  const errMsg = manualFieldErrors[meta.key];
                  const isActive = activeManualKey === meta.key;
                  const hasVal = val.trim() !== '';

                  return (
                    <div
                      key={meta.key}
                      role="button"
                      tabIndex={0}
                      className={`param-stat-card manual-param-btn ${isActive ? 'is-focused' : ''} ${
                        errMsg ? 'has-error' : hasVal ? 'has-value' : ''
                      }`}
                      onClick={() => {
                        setActiveManualKey(meta.key);
                        manualInputRefs.current[meta.key]?.focus();
                      }}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' || e.key === ' ') {
                          setActiveManualKey(meta.key);
                          manualInputRefs.current[meta.key]?.focus();
                        }
                      }}
                    >
                      <div className="manual-card-top">
                        <span className="param-label">
                          {getCachedText(meta.label)}
                          {meta.core && <em className="core-dot" title="Core parameter">*</em>}
                        </span>
                        {meta.unit && <span className="param-unit">{meta.unit}</span>}
                      </div>

                      <input
                        ref={(el) => {
                          manualInputRefs.current[meta.key] = el;
                        }}
                        type="text"
                        inputMode="decimal"
                        className="manual-param-input"
                        placeholder={meta.placeholder}
                        value={val}
                        onFocus={() => setActiveManualKey(meta.key)}
                        onBlur={() => setActiveManualKey((prev) => (prev === meta.key ? null : prev))}
                        onChange={(e) => handleManualInputChange(meta.key, e.target.value)}
                        aria-label={meta.label}
                      />

                      <span className="manual-range-hint">
                        {getCachedText('Dataset:')} {meta.trainMin}–{meta.trainMax}
                        {meta.unit ? ` ${meta.unit}` : ''}
                      </span>

                      {errMsg && <span className="manual-field-error">{errMsg}</span>}
                    </div>
                  );
                })}
              </div>

              <div className="manual-karnataka-disclaimer">
                <AlertCircle size={17} />
                <div>
                  <strong>{getCachedText('Karnataka Region & Advisory Disclaimer:')}</strong>{' '}
                  <span>
                    {getCachedText(
                      'When soil parameters are entered manually, the region is automatically treated as Karnataka and evaluated using the fine-tuned Karnataka Qwen3-1.7B dataset. Suggestions are indicative only — please confirm with a local Karnataka agriculture officer, Krishi Vigyan Kendra (KVK), or soil testing laboratory before applying fertilizers.'
                    )}
                  </span>
                </div>
              </div>

              {manualSubmitError && (
                <div className="soil-error-msg region-error-banner">
                  <AlertCircle size={18} />
                  <div>
                    <strong className="error-title-inline">
                      {getCachedText('Invalid or Out-of-Dataset Value')}
                    </strong>
                    <span>{manualSubmitError.replace(/^\[[A-Z_]+\]\s*/, '')}</span>
                  </div>
                </div>
              )}

              <div className="manual-action-row">
                <button
                  type="button"
                  className="manual-clear-btn"
                  onClick={handleClearManual}
                  disabled={!hasAnyManualValue || isProcessing}
                >
                  <RotateCcw size={15} />
                  <span>{getCachedText('Clear Values')}</span>
                </button>

                <button
                  type="button"
                  className="analyze-action-btn"
                  onClick={handleManualSubmit}
                  disabled={isProcessing || Object.keys(manualFieldErrors).length > 0 || !hasCoreManualValue}
                >
                  <FileCheck size={18} />
                  <span>
                    {isProcessing
                      ? getCachedText('Analyzing Karnataka Soil Values...')
                      : getCachedText('Analyze Manual Soil Values')}
                  </span>
                </button>
              </div>
            </div>
          )}

          {uploadError && (
            <div className="soil-error-msg">
              <AlertCircle size={16} /> <span>{uploadError}</span>
            </div>
          )}

          {ocrError && (
            <div className={`soil-error-msg ${ocrError.includes('UNSUPPORTED_REGION') ? 'region-error-banner' : ''}`}>
              <AlertCircle size={18} />
              <div>
                {ocrError.includes('UNSUPPORTED_REGION') && (
                  <strong className="error-title-inline">
                    {getCachedText('Region Outside Supported Karnataka Training Dataset')}
                  </strong>
                )}
                <span>{ocrError.replace(/^\[UNSUPPORTED_REGION\]\s*/, '')}</span>
              </div>
            </div>
          )}

          {/* FULL KRISHIKONNECT ANALYSIS RESULT (STRICTLY READ-ONLY WHEN SHOWN) */}
          {analysisResult && (
            <div className="krishi-analysis-results">
              {!selectedFile && (
                <div className="terminal-live-banner">
                  <div className="banner-top">
                    <CheckCircle2 size={22} className="banner-icon-success" />
                    <div>
                      <h4 className="banner-heading">
                        {isManualResult
                          ? getCachedText('Manual Karnataka Soil Analysis Complete!')
                          : getCachedText('Saved Soil Health Report Loaded')}
                      </h4>
                      <p className="banner-text">
                        {isManualResult
                          ? getCachedText(
                              'Region assumed as Karnataka. Values below are locked while this report is displayed; reset to enter new values or upload a card.'
                            )
                          : getCachedText('Card values below are read-only and cannot be edited.')}
                      </p>
                    </div>
                  </div>
                  <div className="terminal-refresh-action">
                    <button
                      type="button"
                      className="reset-fresh-btn"
                      onClick={handleRemoveFile}
                    >
                      {getCachedText('Reset / Start New Analysis')}
                    </button>
                  </div>
                </div>
              )}

              {/* 1. Read-Only Soil Parameters Grid */}
              <div className="extracted-params-wrapper">
                <div className="params-header">
                  <h3>
                    <FlaskConical size={18} /> {t('soilExtractedTitle')}
                    <span className="readonly-lock-badge" title="Values from a read card or report cannot be edited">
                      <Lock size={13} /> {getCachedText('Read-Only')}
                    </span>
                  </h3>
                  <div className="analysis-meta-badges">
                    {analysisResult.region && (
                      <span className="farm-badge region-badge">📍 {analysisResult.region}</span>
                    )}
                    {analysisResult.analysisId && (
                      <span className="farm-badge">Report #{analysisResult.analysisId}</span>
                    )}
                    {analysisResult.createdAt && (
                      <span className="farm-badge subtle">
                        {new Date(analysisResult.createdAt).toLocaleString()}
                      </span>
                    )}
                  </div>
                </div>

                <div className="params-grid">
                  {SOIL_PARAM_META.map(({ key, label, unit }) => {
                    const value = analysisResult.soilParameters?.[key];
                    const status = analysisResult.extractionStatus?.[key] || (value != null ? 'PARSED' : 'NOT_FOUND');
                    const isParsed = value != null && status === 'PARSED';

                    return (
                      <div key={key} className={`param-stat-card ${isParsed ? 'parsed' : 'not-found'}`}>
                        <span className="param-label">{getCachedText(label)}</span>
                        <div className="param-value-row">
                          <span className="param-val">{isParsed ? value : '—'}</span>
                          {isParsed && unit && <span className="param-unit">{unit}</span>}
                        </div>
                        <span className={`param-rating ${isParsed ? 'rating-normal' : 'rating-missing'}`}>
                          {isParsed ? getCachedText('Parsed') : getCachedText('Not Found')}
                        </span>
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* 2. Soil Summary */}
              {analysisResult.soilSummary && (
                <div className="soil-summary-box">
                  <div className="section-heading-row">
                    <Sparkles size={18} />
                    <h4>{getCachedText('Soil Health Summary')}</h4>
                  </div>
                  <p>{getCachedText(analysisResult.soilSummary)}</p>
                </div>
              )}

              {/* 3. Crop Suitability Recommendations */}
              {Array.isArray(analysisResult.recommendations) && analysisResult.recommendations.length > 0 && (
                <div className="crop-recs-section">
                  <div className="section-heading-row">
                    <Sprout size={18} />
                    <h4>{getCachedText('Top Suitable Crops')}</h4>
                  </div>
                  <div className="crop-recs-grid">
                    {analysisResult.recommendations.map((rec, idx) => {
                      const pct = formatScorePercent(rec.score);
                      const tier = pct >= 75 ? 'high' : pct >= 50 ? 'mid' : 'low';
                      return (
                        <div key={rec.crop} className="crop-rec-card">
                          <div className="crop-rec-top">
                            <div className="crop-rec-title">
                              <span className="crop-rank">#{idx + 1}</span>
                              <h5>{getCachedText(rec.crop)}</h5>
                            </div>
                            <span className={`crop-score-pill ${tier}`}>{pct}%</span>
                          </div>
                          <div className="crop-score-bar-track">
                            <div className={`crop-score-bar-fill ${tier}`} style={{ width: `${pct}%` }} />
                          </div>
                          <p className="crop-rec-reason">{getCachedText(rec.reason)}</p>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}

              {/* 4. Fertilizer & Management Advice (includes Karnataka & Manual Disclaimers) */}
              {Array.isArray(analysisResult.fertilizerAdvice) && analysisResult.fertilizerAdvice.length > 0 && (
                <div className="recs-box">
                  <h4>{t('soilRecommendationsTitle')}</h4>
                  <ul className="advice-list">
                    {analysisResult.fertilizerAdvice.map((item, idx) => (
                      <li key={idx}>{getCachedText(item)}</li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          )}

          {/* LEGACY CSV / TXT / JSON RESULT VIEW (READ-ONLY) */}
          {legacyResult && legacyResult.soil_test && (
            <div className="extracted-params-wrapper">
              <div className="params-header">
                <h3>
                  {t('soilExtractedTitle')}
                  <span className="readonly-lock-badge">
                    <Lock size={13} /> {getCachedText('Read-Only')}
                  </span>
                </h3>
                {legacyResult.farm && (
                  <span className="farm-badge">
                    {legacyResult.farm.village || 'Field Sample'}, {legacyResult.farm.district || ''}
                  </span>
                )}
              </div>

              <div className="params-grid">
                {Object.entries(legacyResult.soil_test).map(([key, val]) => {
                  if (!val || typeof val !== 'object') return null;
                  return (
                    <div key={key} className="param-stat-card parsed">
                      <span className="param-label">{key}</span>
                      <div className="param-value-row">
                        <span className="param-val">{val.value ?? 'N/A'}</span>
                        {val.unit && <span className="param-unit">{val.unit}</span>}
                      </div>
                      {val.rating && (
                        <span className={`param-rating rating-${val.rating.toLowerCase().replace(/\s+/g, '-')}`}>
                          {val.rating}
                        </span>
                      )}
                    </div>
                  );
                })}
              </div>
            </div>
          )}
        </section>

        {/* RECENT SAVED ANALYSES */}
        {recentAnalyses.length > 0 && (
          <section className="soil-history-panel">
            <div className="section-heading-row">
              <History size={18} />
              <h3>{getCachedText('Saved Soil Health Reports')}</h3>
            </div>
            <div className="soil-history-list">
              {recentAnalyses.map((item) => {
                const topCrop = item.recommendations?.[0];
                const isSelected = analysisResult?.analysisId === item.analysisId;
                return (
                  <button
                    key={item.analysisId}
                    type="button"
                    className={`soil-history-item ${isSelected ? 'active' : ''}`}
                    onClick={() => handleSelectSavedAnalysis(item.analysisId)}
                  >
                    <div className="history-item-main">
                      <strong>
                        Report #{item.analysisId}
                        {item.region ? ` • ${item.region}` : ''}
                      </strong>
                      <span>
                        {topCrop
                          ? `${topCrop.crop} (${formatScorePercent(topCrop.score)}%)`
                          : 'Soil Report'}
                      </span>
                    </div>
                    <span className="history-item-date">
                      {item.createdAt ? new Date(item.createdAt).toLocaleDateString() : ''}
                    </span>
                  </button>
                );
              })}
            </div>
          </section>
        )}
      </main>
    </div>
  );
};

export default SoilAdvisory;
