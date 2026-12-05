import React, { useMemo } from 'react';
import { 
  ResponsiveContainer, 
  BarChart, 
  Bar, 
  XAxis, 
  YAxis, 
  Tooltip, 
  Cell, 
  CartesianGrid 
} from 'recharts';
import { CheckCircle2 } from 'lucide-react';
import { useLanguage } from '../context/LanguageContext';

// Desired crop order for vertical bar chart
const CROP_ORDER = ['Arecanut', 'Cotton', 'Maize', 'Onion', 'Ragi', 'Paddy', 'Tomato', 'Tur Dal'];

const CustomTooltip = ({ active, payload, language, onSelectCrop, getCachedText }) => {
  if (active && payload && payload.length) {
    const data = payload[0].payload;
    const cropName = data.name[language] || getCachedText(data.name.en);
    const marketName = data.market[language] || getCachedText(data.market.en);
    const isUp = data.change >= 0;

    return (
      <div 
        className="custom-chart-tooltip"
        style={{ cursor: 'pointer' }}
        onClick={() => onSelectCrop && onSelectCrop(data)}
        onTouchEnd={() => onSelectCrop && onSelectCrop(data)}
      >
        <div className="tooltip-header">
          <span className="tooltip-title">{cropName}</span>
          <span className="tooltip-market">{marketName}</span>
        </div>
        <div className="tooltip-body">
          <div className="tooltip-row">
            <span className="tooltip-label">{getCachedText("Today's Price:")}</span>
            <span className="tooltip-value">₹{data.todayPrice.toLocaleString()}</span>
          </div>
          <div className="tooltip-row">
            <span className="tooltip-label">{getCachedText('Unit:')}</span>
            <span className="tooltip-unit">{language === 'kn' ? data.unitKn : getCachedText(data.unit)}</span>
          </div>
          <div className="tooltip-row">
            <span className="tooltip-label">{getCachedText('24h Change:')}</span>
            <span className={`tooltip-change ${isUp ? 'positive' : 'negative'}`}>
              {isUp ? `+${data.change}%` : `${data.change}%`}
            </span>
          </div>
        </div>
        <div className="tooltip-footer">
          <span>{getCachedText('Click to view trend analysis ↓')}</span>
        </div>
      </div>
    );
  }
  return null;
};

// Helper for clean short labels on the Y-axis
const getShortName = (crop, language) => {
  if (language === 'kn') {
    return crop.name.kn?.split('/')[0]?.split('(')[0]?.trim() || crop.name.kn;
  }
  const en = crop.name.en || '';
  if (en.toLowerCase().includes('paddy') || en.toLowerCase().includes('rice')) return 'Paddy';
  if (en.toLowerCase().includes('ragi')) return 'Ragi';
  if (en.toLowerCase().includes('jowar')) return 'Jowar';
  if (en.toLowerCase().includes('red gram') || en.toLowerCase().includes('tur')) return 'Tur Dal';
  if (en.toLowerCase().includes('bengal gram') || en.toLowerCase().includes('chickpea')) return 'Chickpea';
  if (en.toLowerCase().includes('onion')) return 'Onion';
  if (en.toLowerCase().includes('tomato')) return 'Tomato';
  if (en.toLowerCase().includes('cotton')) return 'Cotton';
  if (en.toLowerCase().includes('arecanut')) return 'Arecanut';
  if (en.toLowerCase().includes('coconut')) return 'Coconut';
  return en.split('/')[0].split('(')[0].trim();
};

// Clickable Y-Axis Tick component
const CustomYAxisTick = ({ x, y, payload, chartData, selectedCrop, onSelectCrop }) => {
  const item = chartData.find(d => d.shortName === payload.value || d.displayName === payload.value);
  const isSelected = item && selectedCrop && item.id === selectedCrop.id;

  const handleTrigger = (e) => {
    e?.stopPropagation?.();
    if (item) onSelectCrop(item);
  };

  return (
    <g 
      transform={`translate(${x},${y})`}
      style={{ cursor: 'pointer' }}
      onClick={handleTrigger}
      onTouchEnd={handleTrigger}
    >
      <text
        x={-10}
        y={4}
        textAnchor="end"
        fill={isSelected ? '#1b4332' : '#3d4740'}
        fontWeight={isSelected ? 700 : 500}
        fontSize={13}
      >
        {payload.value}
      </text>
    </g>
  );
};

const CropBarChart = ({ crops, selectedCrop, onSelectCrop }) => {
  const { language, getCachedText } = useLanguage();

  // Order crops using CROP_ORDER preference while preserving filtered crops
  const chartData = useMemo(() => {
    const sorted = [...crops].sort((a, b) => {
      const nameA = a.name?.en || '';
      const nameB = b.name?.en || '';
      const idxA = CROP_ORDER.findIndex(o => nameA.toLowerCase().includes(o.toLowerCase()));
      const idxB = CROP_ORDER.findIndex(o => nameB.toLowerCase().includes(o.toLowerCase()));
      if (idxA !== -1 && idxB !== -1) return idxA - idxB;
      if (idxA !== -1) return -1;
      if (idxB !== -1) return 1;
      return 0;
    });

    return sorted.map((crop) => ({
      ...crop,
      displayName: crop.name[language] || getCachedText(crop.name.en),
      shortName: language === 'kn' ? getShortName(crop, language) : getCachedText(getShortName(crop, 'en')),
      shortMarket: crop.market[language] || getCachedText(crop.market.en)
    }));
  }, [crops, language, getCachedText]);

  const handleBarClick = (data) => {
    if (!data) return;
    const cropData = data.payload || data;
    onSelectCrop(cropData);
  };

  const handleChartInteraction = (state) => {
    if (!state) return;
    if (state.activePayload && state.activePayload[0]) {
      handleBarClick(state.activePayload[0].payload);
    } else if (state.activeTooltipIndex !== undefined && chartData[state.activeTooltipIndex]) {
      handleBarClick(chartData[state.activeTooltipIndex]);
    }
  };

  const chartHeight = Math.max(380, chartData.length * 46 + 40);

  return (
    <div className="crop-barchart-card compact-one-page">
      <div className="chart-header-row">
        <div>
          <h3 className="chart-title">{getCachedText('Karnataka APMC Wholesale Rates (Bar Chart)')}</h3>
          <p className="chart-subtitle">{getCachedText('Click any crop bar to view its changing values and 7-day variation trend')}</p>
        </div>
        {selectedCrop && (
          <div className="selected-crop-pill">
            <CheckCircle2 size={15} />
            <span>{getCachedText('Selected:')} <strong>{selectedCrop.name[language] || getCachedText(selectedCrop.name.en)}</strong></span>
          </div>
        )}
      </div>

      <div className="barchart-scroll-container">
        <div className="barchart-wrapper" style={{ width: '100%', height: chartHeight }}>
          <ResponsiveContainer width="100%" height="100%">
            <BarChart
              layout="vertical"
              data={chartData}
              margin={{ top: 12, right: 24, left: 10, bottom: 12 }}
              onClick={handleChartInteraction}
            >
              <CartesianGrid strokeDasharray="3 3" horizontal={false} vertical={true} stroke="#eae7df" />
              <XAxis 
                type="number"
                stroke="#737771" 
                fontSize={12}
                tickFormatter={(val) => `₹${val >= 1000 ? `${(val / 1000).toFixed(0)}k` : val}`}
                tickLine={false}
                axisLine={false}
              />
              <YAxis 
                type="category" 
                dataKey="shortName" 
                stroke="#433e38" 
                fontSize={13}
                tickLine={false}
                axisLine={false}
                width={115}
                tick={
                  <CustomYAxisTick 
                    chartData={chartData} 
                    selectedCrop={selectedCrop} 
                    onSelectCrop={handleBarClick} 
                  />
                }
              />
              <Tooltip 
                content={<CustomTooltip language={language} onSelectCrop={handleBarClick} getCachedText={getCachedText} />} 
                cursor={{ fill: 'rgba(46, 125, 50, 0.08)', radius: 6 }}
              />
              <Bar 
                dataKey="todayPrice" 
                radius={[0, 6, 6, 0]} 
                cursor="pointer"
                animationDuration={500}
                onClick={handleBarClick}
              >
                {chartData.map((entry) => {
                  const isSelected = selectedCrop?.id === entry.id;
                  return (
                    <Cell
                      key={`bar-${entry.id}`}
                      fill={isSelected ? '#1b4332' : '#52b788'}
                      className={`bar-cell ${isSelected ? 'bar-cell-active' : ''}`}
                      stroke={isSelected ? '#081c15' : 'transparent'}
                      strokeWidth={isSelected ? 2 : 0}
                      style={{ cursor: 'pointer' }}
                      onClick={() => handleBarClick(entry)}
                      onTouchEnd={() => handleBarClick(entry)}
                    />
                  );
                })}
              </Bar>
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
};

export default CropBarChart;
