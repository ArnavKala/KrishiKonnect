/**
 * Market Price API Service
 * 
 * Connects the React frontend to our Spring Boot backend (running on port 8080)
 * which talks to MySQL for daily 24-hour crop prices and 7-day trend history.
 */

const API_BASE_URL = `${import.meta.env.VITE_API_BASE_URL || ''}/api/prices`;

/**
 * Fetch all crops with today's price, yesterday's price, % change, and 7-day history.
 * GET /api/prices/crops
 */
export async function fetchCropsSummary() {
  try {
    const response = await fetch(`${API_BASE_URL}/crops`);
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }
    const data = await response.json();
    
    // Map the backend DTO structure to match the frontend component expectations
    return data.map((crop) => ({
      id: crop.id,
      name: {
        en: crop.nameEn,
        kn: crop.nameKn
      },
      category: {
        en: crop.category,
        kn: crop.category
      },
      market: {
        en: crop.marketEn,
        kn: crop.marketEn
      },
      district: {
        en: crop.districtEn,
        kn: crop.districtEn
      },
      todayPrice: Number(crop.todayPrice),
      yesterdayPrice: Number(crop.yesterdayPrice),
      change: Number(crop.change || 0),
      minPrice: Number(crop.minPrice),
      maxPrice: Number(crop.maxPrice),
      unit: crop.unit || '₹ / Quintal',
      unitKn: crop.unit || '₹ / ಕ್ವಿಂಟಾಲ್',
      weeklyPrices: crop.weeklyPrices || [],
      prediction: crop.prediction || null,
      insights: {
        en: `Wholesale rate from ${crop.marketEn} APMC.`,
        kn: `${crop.marketEn} ಮಂಡಿಯ ಅಧಿಕೃತ ಸಗಟು ದರ.`
      }
    }));
  } catch (error) {
    console.error('Failed to fetch crops from Spring Boot backend:', error);
    throw error;
  }
}

/**
 * Fetch the last 7 days of price points for a single crop (for Recharts graphs).
 * GET /api/prices/trend/{cropId}
 */
export async function fetchWeeklyTrend(cropId) {
  try {
    const response = await fetch(`${API_BASE_URL}/trend/${cropId}`);
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }
    return await response.json();
  } catch (error) {
    console.error(`Failed to fetch 7-day trend for ${cropId}:`, error);
    throw error;
  }
}

/**
 * Fetch today's predicted price for a single crop from the backend 7-day predictor.
 * GET /api/prices/predict/{cropId}
 */
export async function fetchPricePrediction(cropId) {
  try {
    const response = await fetch(`${API_BASE_URL}/predict/${cropId}`);
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }
    return await response.json();
  } catch (error) {
    console.error(`Failed to fetch price prediction for ${cropId}:`, error);
    throw error;
  }
}

/**
 * Trigger the 24-hour sync on-demand (useful for demos and testing).
 * POST /api/prices/sync-now
 */
export async function triggerSyncNow() {
  try {
    const response = await fetch(`${API_BASE_URL}/sync-now`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json'
      }
    });
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`);
    }
    return await response.json();
  } catch (error) {
    console.error('Failed to trigger 24-hour sync:', error);
    throw error;
  }
}
