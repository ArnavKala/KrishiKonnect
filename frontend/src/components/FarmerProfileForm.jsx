import React, { useState } from 'react';
import {
  User,
  Pencil,
  Check,
  Filter,
  Search,
  MapPin,
  X,
  Plus,
  FileCheck2
} from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';
import { useAuth } from '../context/AuthContext';

const STATE_OPTIONS = [
  'Karnataka',
  'Maharashtra',
  'Tamil Nadu',
  'Andhra Pradesh',
  'Telangana',
  'Uttar Pradesh',
  'Madhya Pradesh',
  'Gujarat',
  'Rajasthan',
  'Punjab',
  'Haryana',
  'Kerala',
  'Odisha',
  'West Bengal',
  'Bihar',
  'Assam',
  'Puducherry',
  'Uttarakhand',
  'Chhattisgarh'
];

const CROP_OPTIONS = [
  'Paddy',
  'Wheat',
  'Cotton',
  'Soybean',
  'Maize',
  'Pulses',
  'Millets',
  'Groundnut',
  'Sugarcane',
  'Vegetables',
  'Horticulture'
];

const DOCUMENT_OPTIONS = [
  { id: 'Aadhaar', label: 'Aadhaar Card' },
  { id: 'BankPassbook', label: 'Bank Passbook' },
  { id: 'LandRecord', label: 'Land Record (RTC / Patta)' },
  { id: 'FRUITS_ID', label: 'Karnataka FRUITS ID' },
  { id: 'RationCard', label: 'Ration Card' },
  { id: 'SowingCertificate', label: 'Sowing Certificate' },
  { id: 'SHGCertificate', label: 'Women SHG Certificate' }
];

export default function FarmerProfileForm({ onSubmit, isLoading }) {
  const { language, t, getCachedText } = useLanguage();
  const { user } = useAuth();

  const [isEditingProfile, setIsEditingProfile] = useState(false);
  const [showAddCrop, setShowAddCrop] = useState(false);

  const [form, setForm] = useState({
    fullName: user?.fullName || 'Kisan Portal',
    state: 'Karnataka',
    district: '',
    pincode: '',
    landAreaAcres: '2.5',
    landOwnership: 'Owned',
    cropsCultivated: ['Paddy', 'Wheat'],
    irrigationType: 'Rainfed',
    annualIncome: '120000',
    socialCategory: 'General',
    isWomenHeaded: false,
    isFirstTimeFarmer: false,
    hasBankAccount: true,
    hasAadhar: true,
    requiredDocuments: ['Aadhaar', 'BankPassbook', 'LandRecord'],
    preferredLanguage: language
  });

  const handleChange = (e) => {
    const { name, value, type, checked } = e.target;
    setForm((prev) => ({
      ...prev,
      [name]: type === 'checkbox' ? checked : value
    }));
  };

  const toggleArrayValue = (field, value) => {
    setForm((prev) => {
      const current = prev[field] || [];
      const exists = current.includes(value);
      const updated = exists ? current.filter((item) => item !== value) : [...current, value];
      return { ...prev, [field]: updated };
    });
  };

  const buildPayload = () => {
    const docs = new Set(form.requiredDocuments);
    if (form.hasAadhar) docs.add('Aadhaar');
    if (form.hasBankAccount) docs.add('BankPassbook');

    return {
      ...form,
      landAreaAcres: form.landAreaAcres === '' ? 0 : parseFloat(form.landAreaAcres),
      annualIncome: form.annualIncome === '' ? 0 : parseFloat(form.annualIncome),
      requiredDocuments: Array.from(docs),
      preferredLanguage: language
    };
  };

  const handleSubmit = (e) => {
    e.preventDefault();
    setIsEditingProfile(false);
    onSubmit(buildPayload());
  };

  const ownershipEnglish =
    form.landOwnership === 'Owned'
      ? 'Land Owned'
      : form.landOwnership === 'Tenant'
      ? 'Tenant / Sharecropper'
      : 'Landless / Labourer';

  const availableCropsToAdd = CROP_OPTIONS.filter((c) => !form.cropsCultivated.includes(c));

  return (
    <form id="scheme-profile-section" className="sa-card sa-horizontal-bar" onSubmit={handleSubmit}>
      {/* Top Compact Summary Strip */}
      <div className="sa-hbar-top">
        <div className="sa-hbar-summary">
          <span className="sa-summary-badge">
            <User size={14} />
            <strong>{form.fullName || 'Farmer'}</strong>
          </span>
          <span className="sa-summary-badge">
            <MapPin size={14} />
            {getCachedText(form.state)}
            {form.district ? ` (${form.district})` : ''}
          </span>
          <span className="sa-summary-badge">
            {form.landAreaAcres || 0} {getCachedText('Acres')} • {getCachedText(ownershipEnglish)}
          </span>
          <span className="sa-summary-badge">
            {getCachedText(form.irrigationType)} • {form.requiredDocuments.length}{' '}
            {getCachedText('Docs')}
          </span>
        </div>

        <button
          type="button"
          className={`sa-edit-btn ${isEditingProfile ? 'is-active' : ''}`}
          onClick={() => setIsEditingProfile((prev) => !prev)}
        >
          {isEditingProfile ? <Check size={14} /> : <Pencil size={14} />}
          <span>{isEditingProfile ? t('doneBtn') : t('editProfileBtn')}</span>
        </button>
      </div>

      {/* Expandable Horizontal Profile Details Drawer */}
      {isEditingProfile && (
        <div className="sa-hbar-drawer">
          <div className="sa-drawer-fields-row">
            <div className="sa-field">
              <label htmlFor="fullName">{t('farmerNameLabel')}</label>
              <input
                id="fullName"
                name="fullName"
                type="text"
                value={form.fullName}
                onChange={handleChange}
                placeholder="e.g. Ramesh Kumar"
              />
            </div>

            <div className="sa-field">
              <label htmlFor="landAreaAcres">{t('cultivableLandLabel')}</label>
              <input
                id="landAreaAcres"
                name="landAreaAcres"
                type="number"
                min="0"
                step="0.1"
                value={form.landAreaAcres}
                onChange={handleChange}
              />
            </div>

            <div className="sa-field">
              <label htmlFor="irrigationType">{t('irrigationTypeLabel')}</label>
              <select
                id="irrigationType"
                name="irrigationType"
                value={form.irrigationType}
                onChange={handleChange}
              >
                <option value="Rainfed">{getCachedText('Rainfed (Dryland)')}</option>
                <option value="Drip">{getCachedText('Drip Irrigation')}</option>
                <option value="Sprinkler">{getCachedText('Sprinkler')}</option>
                <option value="Borewell">{getCachedText('Borewell / Open Well')}</option>
                <option value="Canal">{getCachedText('Canal / River')}</option>
              </select>
            </div>

            <div className="sa-field">
              <label htmlFor="socialCategory">{t('socialCategoryLabel')}</label>
              <select
                id="socialCategory"
                name="socialCategory"
                value={form.socialCategory}
                onChange={handleChange}
              >
                <option value="General">{getCachedText('General')}</option>
                <option value="OBC">OBC</option>
                <option value="SC">SC</option>
                <option value="ST">ST</option>
                <option value="Minority">{getCachedText('Minority')}</option>
              </select>
            </div>
          </div>

          <div className="sa-drawer-bottom-row">
            <div className="sa-docs-inline">
              <span className="sa-docs-heading">
                <FileCheck2 size={14} /> {t('documentsAvailableLabel')}:
              </span>
              <div className="sa-doc-chips">
                {DOCUMENT_OPTIONS.map((doc) => {
                  const active = form.requiredDocuments.includes(doc.id);
                  return (
                    <button
                      type="button"
                      key={doc.id}
                      className={`sa-doc-chip ${active ? 'active' : ''}`}
                      onClick={() => toggleArrayValue('requiredDocuments', doc.id)}
                    >
                      {getCachedText(doc.label)}
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="sa-checkbox-row">
              <label className="sa-checkbox-label">
                <input
                  type="checkbox"
                  name="isWomenHeaded"
                  checked={form.isWomenHeaded}
                  onChange={handleChange}
                />
                <span>{t('womenFarmerCheck')}</span>
              </label>
              <label className="sa-checkbox-label">
                <input
                  type="checkbox"
                  name="isFirstTimeFarmer"
                  checked={form.isFirstTimeFarmer}
                  onChange={handleChange}
                />
                <span>{t('firstTimeCheck')}</span>
              </label>
            </div>
          </div>
        </div>
      )}

      {/* Horizontal Filters Row */}
      <div className="sa-hbar-filters-row">
        <div className="sa-filter-title-pill">
          <Filter size={15} />
          <span>{t('filtersTitle')}</span>
        </div>

        <div className="sa-field sa-hf-item">
          <label htmlFor="state">{t('stateLabel')}</label>
          <select id="state" name="state" value={form.state} onChange={handleChange} required>
            {STATE_OPTIONS.map((st) => (
              <option key={st} value={st}>
                {getCachedText(st)}
              </option>
            ))}
          </select>
        </div>

        <div className="sa-field sa-hf-item">
          <label htmlFor="district">{t('districtOptionalLabel')}</label>
          <input
            id="district"
            name="district"
            type="text"
            placeholder={t('selectDistrictPlaceholder')}
            value={form.district}
            onChange={handleChange}
          />
        </div>

        <div className="sa-field sa-hf-item">
          <label htmlFor="landOwnership">{t('landOwnershipLabel')}</label>
          <select
            id="landOwnership"
            name="landOwnership"
            value={form.landOwnership}
            onChange={handleChange}
          >
            <option value="Owned">{getCachedText('Land Owned')}</option>
            <option value="Tenant">{getCachedText('Tenant / Sharecropper')}</option>
            <option value="Landless">{getCachedText('Landless / Labourer')}</option>
          </select>
        </div>

        <div className="sa-field sa-hf-income">
          <label htmlFor="annualIncome">{t('annualIncomeLabel')}</label>
          <input
            id="annualIncome"
            name="annualIncome"
            type="number"
            min="0"
            step="5000"
            placeholder="120000"
            value={form.annualIncome}
            onChange={handleChange}
          />
        </div>

        <div className="sa-field sa-hf-crops">
          <label>{t('cropsCultivatedLabel')}</label>
          <div className="sa-crops-pill-row">
            {form.cropsCultivated.map((crop) => (
              <span key={crop} className="sa-crop-tag">
                <span>{getCachedText(crop)}</span>
                <button
                  type="button"
                  aria-label={`Remove ${crop}`}
                  onClick={() => toggleArrayValue('cropsCultivated', crop)}
                >
                  <X size={12} />
                </button>
              </span>
            ))}

            {availableCropsToAdd.length > 0 && (
              <div className="sa-add-crop-wrap">
                <button
                  type="button"
                  className="sa-add-crop-btn"
                  title="Add crop"
                  onClick={() => setShowAddCrop((prev) => !prev)}
                >
                  <Plus size={14} />
                </button>
                {showAddCrop && (
                  <div className="sa-crop-popover">
                    {availableCropsToAdd.map((c) => (
                      <button
                        type="button"
                        key={c}
                        onClick={() => {
                          toggleArrayValue('cropsCultivated', c);
                          setShowAddCrop(false);
                        }}
                      >
                        {getCachedText(c)}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        </div>

        <button type="submit" className="sa-btn-primary sa-hf-submit" disabled={isLoading}>
          <Search size={15} />
          <span>{isLoading ? t('matchingSchemesBtn') : t('findSchemesBtn')}</span>
        </button>
      </div>
    </form>
  );
}
