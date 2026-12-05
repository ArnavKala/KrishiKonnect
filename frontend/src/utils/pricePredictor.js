/**
 * 7-Day Crop Price Predictor (Next 2 Days Horizon)
 *
 * Uses the same transparent statistical formula as the Spring Boot backend:
 * 1) Ordinary Least Squares (OLS) linear regression trend over past 7 days
 * 2) Linearly weighted moving average (WMA) momentum (recent days weighted higher)
 * 3) Mandi arrival volume supply-pressure adjustment
 */

function round2(n) {
  return Math.round(n * 100) / 100;
}

function clamp(value, min, max) {
  return Math.max(min, Math.min(max, value));
}

function formatFutureDate(daysAhead) {
  const date = new Date();
  date.setDate(date.getDate() + daysAhead);
  return date.toLocaleDateString('en-US', { month: 'short', day: '2-digit' });
}

const DEFAULT_ALGORITHM =
  'Hybrid Statistical Time-Series (OLS Linear Trend + Linearly Weighted Moving Average + Arrival Supply Adjustment)';

export function getCropPrediction(crop) {
  if (!crop) return null;

  // Use backend-computed prediction if available (including nextTwoDays)
  if (crop.prediction && crop.prediction.predictedPrice !== undefined && crop.prediction.predictedPrice !== null) {
    const backendDays = Array.isArray(crop.prediction.nextTwoDays)
      ? crop.prediction.nextTwoDays.map((d) => ({
          dayOffset: Number(d.dayOffset),
          dateLabel: d.dateLabel,
          predictedPrice: Number(d.predictedPrice),
          predictedMin: Number(d.predictedMin),
          predictedMax: Number(d.predictedMax),
          expectedChangePercent: Number(d.expectedChangePercent || 0),
          confidencePercent: Number(d.confidencePercent || 85),
        }))
      : null;

    const fallbackNextTwo = backendDays && backendDays.length >= 2
      ? backendDays
      : buildTwoDaysFromWeekly(crop);

    return {
      predictedPrice: Number(crop.prediction.predictedPrice),
      predictedMin: Number(crop.prediction.predictedMin),
      predictedMax: Number(crop.prediction.predictedMax),
      expectedChangePercent: Number(crop.prediction.expectedChangePercent || 0),
      confidencePercent: Number(crop.prediction.confidencePercent || 85),
      trendSignal: crop.prediction.trendSignal || 'STABLE',
      advisoryKey: crop.prediction.advisoryKey || 'STEADY_MARKET',
      basisSummary: crop.prediction.basisSummary || '',
      algorithmName: crop.prediction.algorithmName || DEFAULT_ALGORITHM,
      daysAnalyzed: Number(crop.prediction.daysAnalyzed || 7),
      nextTwoDays: fallbackNextTwo,
    };
  }

  return computeLocalTwoDayPrediction(crop);
}

function buildTwoDaysFromWeekly(crop) {
  const local = computeLocalTwoDayPrediction(crop);
  return local ? local.nextTwoDays : [];
}

function computeLocalTwoDayPrediction(crop) {
  const weekly = Array.isArray(crop.weeklyPrices) ? crop.weeklyPrices : [];
  if (weekly.length === 0) {
    const base = Number(crop.todayPrice || 0);
    return {
      predictedPrice: base,
      predictedMin: base,
      predictedMax: base,
      expectedChangePercent: 0,
      confidencePercent: 75,
      trendSignal: 'STABLE',
      advisoryKey: 'STEADY_MARKET',
      algorithmName: DEFAULT_ALGORITHM,
      daysAnalyzed: 0,
      nextTwoDays: [
        { dayOffset: 1, dateLabel: formatFutureDate(1), predictedPrice: base, predictedMin: base, predictedMax: base, expectedChangePercent: 0, confidencePercent: 75 },
        { dayOffset: 2, dateLabel: formatFutureDate(2), predictedPrice: base, predictedMin: base, predictedMax: base, expectedChangePercent: 0, confidencePercent: 72 },
      ],
    };
  }

  const history = weekly.slice(-7);
  const n = history.length;
  if (n === 1) {
    const p = Number(history[0].price);
    return {
      predictedPrice: p,
      predictedMin: p,
      predictedMax: p,
      expectedChangePercent: 0,
      confidencePercent: 75,
      trendSignal: 'STABLE',
      advisoryKey: 'STEADY_MARKET',
      algorithmName: DEFAULT_ALGORITHM,
      daysAnalyzed: 1,
      nextTwoDays: [
        { dayOffset: 1, dateLabel: formatFutureDate(1), predictedPrice: p, predictedMin: p, predictedMax: p, expectedChangePercent: 0, confidencePercent: 75 },
        { dayOffset: 2, dateLabel: formatFutureDate(2), predictedPrice: p, predictedMin: p, predictedMax: p, expectedChangePercent: 0, confidencePercent: 72 },
      ],
    };
  }

  let sumX = 0;
  let sumY = 0;
  let sumXY = 0;
  let sumX2 = 0;
  let weightedSum = 0;
  let weightTotal = 0;
  let arrivalSum = 0;

  for (let i = 0; i < n; i++) {
    const price = Number(history[i].price);
    const arrival = Number(history[i].arrivalTons || 100);
    const weight = i + 1;

    sumX += i;
    sumY += price;
    sumXY += i * price;
    sumX2 += i * i;

    weightedSum += weight * price;
    weightTotal += weight;
    arrivalSum += arrival;
  }

  const meanPrice = sumY / n;
  const denom = n * sumX2 - sumX * sumX;
  const slope = denom !== 0 ? (n * sumXY - sumX * sumY) / denom : 0;
  const intercept = (sumY - slope * sumX) / n;
  const lastHistoricalPrice = Number(history[n - 1].price);

  const avgArrival = arrivalSum / n;
  const latestArrival = Number(history[n - 1].arrivalTons || avgArrival);
  let supplyAdj = avgArrival > 0 ? ((avgArrival - latestArrival) / avgArrival) * 0.025 : 0;
  supplyAdj = clamp(supplyAdj, -0.01, 0.01);

  const sqDiffSum = history.reduce((acc, item) => {
    const diff = Number(item.price) - meanPrice;
    return acc + diff * diff;
  }, 0);
  const stdDev = Math.sqrt(sqDiffSum / n);
  const cv = meanPrice > 0 ? stdDev / meanPrice : 0;
  const day1Confidence = clamp(96 - cv * 250, 72, 96);

  // Day +1
  const trend1 = intercept + slope * n;
  const wma1 = weightedSum / weightTotal;
  const momentum1 = 0.75 * lastHistoricalPrice + 0.25 * wma1 + 0.65 * slope;
  const day1Price = clamp((0.5 * trend1 + 0.5 * momentum1) * (1 + supplyAdj), meanPrice * 0.9, meanPrice * 1.1);

  // Day +2
  const trend2 = intercept + slope * (n + 1);
  const wma2 = (weightedSum + (n + 1) * day1Price) / (weightTotal + (n + 1));
  const momentum2 = 0.75 * day1Price + 0.25 * wma2 + 0.65 * slope;
  const day2Price = clamp((0.5 * trend2 + 0.5 * momentum2) * (1 + supplyAdj * 0.6), meanPrice * 0.88, meanPrice * 1.12);
  const day2Confidence = Math.max(68, day1Confidence - 3.5);

  const day1Change = lastHistoricalPrice > 0 ? ((day1Price - lastHistoricalPrice) / lastHistoricalPrice) * 100 : 0;
  const day2Change = lastHistoricalPrice > 0 ? ((day2Price - lastHistoricalPrice) / lastHistoricalPrice) * 100 : 0;

  const trendSignal = day1Change > 0.4 ? 'UP' : day1Change < -0.4 ? 'DOWN' : 'STABLE';
  const advisoryKey =
    trendSignal === 'UP'
      ? 'SELL_FAVORABLE'
      : trendSignal === 'DOWN'
      ? 'HOLD_IF_POSSIBLE'
      : 'STEADY_MARKET';

  const day1 = {
    dayOffset: 1,
    dateLabel: formatFutureDate(1),
    predictedPrice: round2(day1Price),
    predictedMin: round2(Math.max(0, day1Price - 0.5 * stdDev)),
    predictedMax: round2(day1Price + 0.5 * stdDev),
    expectedChangePercent: round2(day1Change),
    confidencePercent: Math.round(day1Confidence * 10) / 10,
  };
  const day2 = {
    dayOffset: 2,
    dateLabel: formatFutureDate(2),
    predictedPrice: round2(day2Price),
    predictedMin: round2(Math.max(0, day2Price - 0.707 * stdDev)),
    predictedMax: round2(day2Price + 0.707 * stdDev),
    expectedChangePercent: round2(day2Change),
    confidencePercent: Math.round(day2Confidence * 10) / 10,
  };

  return {
    predictedPrice: day1.predictedPrice,
    predictedMin: day1.predictedMin,
    predictedMax: day1.predictedMax,
    expectedChangePercent: day1.expectedChangePercent,
    confidencePercent: day1.confidencePercent,
    trendSignal,
    advisoryKey,
    algorithmName: DEFAULT_ALGORITHM,
    daysAnalyzed: n,
    nextTwoDays: [day1, day2],
  };
}
