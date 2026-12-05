// Market Price Data for Karnataka Mandis (Top 10 Crops)
// Prices in ₹/Quintal (Coconut in ₹/1000 nuts, Arecanut in ₹/Quintal)

export const karnatakaCropsData = [
  {
    id: 'rice-paddy',
    name: {
      en: 'Paddy / Rice (Sona Masuri)',
      kn: 'ಭತ್ತ / ಅಕ್ಕಿ (ಸೋನಾ ಮಸೂರಿ)'
    },
    category: { en: 'Cereal', kn: 'ಧಾನ್ಯ' },
    market: { en: 'Raichur APMC', kn: 'ರಾಯಚೂರು ಎಪಿಎಂಸಿ' },
    district: { en: 'Raichur', kn: 'ರಾಯಚೂರು' },
    todayPrice: 2680,
    yesterdayPrice: 2620,
    change: 2.29,
    minPrice: 2450,
    maxPrice: 2850,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 2540, arrivalTons: 120 },
      { date: 'Sep 26', price: 2580, arrivalTons: 135 },
      { date: 'Sep 27', price: 2610, arrivalTons: 110 },
      { date: 'Sep 28', price: 2590, arrivalTons: 95 },
      { date: 'Sep 29', price: 2620, arrivalTons: 140 },
      { date: 'Sep 30', price: 2640, arrivalTons: 155 },
      { date: 'Oct 01', price: 2680, arrivalTons: 160 }
    ],
    insights: {
      en: 'Steady festive demand across South India with improved arrivals from Tungabhadra basin.',
      kn: 'ದಕ್ಷಿಣ ಭಾರತದಲ್ಲಿ ಹಬ್ಬದ ಬೇಡಿಕೆ ಹೆಚ್ಚಿದ್ದು, ತುಂಗಭದ್ರಾ ಭಾಗದಿಂದ ಹೆಚ್ಚಿನ ಆವಕ ದಾಖಲಾಗಿದೆ.'
    }
  },
  {
    id: 'ragi',
    name: {
      en: 'Ragi (Finger Millet)',
      kn: 'ರಾಗಿ'
    },
    category: { en: 'Millet', kn: 'ಸಿರಿಧಾನ್ಯ' },
    market: { en: 'Mandya APMC', kn: 'ಮಂಡ್ಯ ಎಪಿಎಂಸಿ' },
    district: { en: 'Mandya', kn: 'ಮಂಡ್ಯ' },
    todayPrice: 3450,
    yesterdayPrice: 3400,
    change: 1.47,
    minPrice: 3200,
    maxPrice: 3600,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 3320, arrivalTons: 85 },
      { date: 'Sep 26', price: 3350, arrivalTons: 90 },
      { date: 'Sep 27', price: 3380, arrivalTons: 82 },
      { date: 'Sep 28', price: 3400, arrivalTons: 78 },
      { date: 'Sep 29', price: 3410, arrivalTons: 88 },
      { date: 'Sep 30', price: 3400, arrivalTons: 92 },
      { date: 'Oct 01', price: 3450, arrivalTons: 95 }
    ],
    insights: {
      en: 'Health food procurement and state PDS buffer stocking have kept rates firm.',
      kn: 'ಆರೋಗ್ಯ ಆಹಾರ ಬೇಡಿಕೆ ಮತ್ತು ಸರ್ಕಾರದ ಬೆಂಬಲ ಬೆಲೆ ಆಧಾರದಿಂದ ಸ್ಥಿರ ಧಾರಣೆ ಮುಂದುವರಿದಿದೆ.'
    }
  },
  {
    id: 'jowar',
    name: {
      en: 'Jowar (Sorghum / White)',
      kn: 'ಬಿಳಿ ಜೋಳ'
    },
    category: { en: 'Millet', kn: 'ಸಿರಿಧಾನ್ಯ' },
    market: { en: 'Kalaburagi APMC', kn: 'ಕಲಬುರಗಿ ಎಪಿಎಂಸಿ' },
    district: { en: 'Kalaburagi', kn: 'ಕಲಬುರಗಿ' },
    todayPrice: 4100,
    yesterdayPrice: 4180,
    change: -1.91,
    minPrice: 3800,
    maxPrice: 4350,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 4250, arrivalTons: 60 },
      { date: 'Sep 26', price: 4220, arrivalTons: 65 },
      { date: 'Sep 27', price: 4200, arrivalTons: 70 },
      { date: 'Sep 28', price: 4160, arrivalTons: 68 },
      { date: 'Sep 29', price: 4150, arrivalTons: 74 },
      { date: 'Sep 30', price: 4180, arrivalTons: 72 },
      { date: 'Oct 01', price: 4100, arrivalTons: 80 }
    ],
    insights: {
      en: 'Minor drop due to fresh arrivals from northern Karnataka and Maharashtra borders.',
      kn: 'ಉತ್ತರ ಕರ್ನಾಟಕ ಮತ್ತು ಗಡಿ ಪ್ರದೇಶಗಳಿಂದ ಹೆಚ್ಚಿನ ಆವಕ ಬರುತ್ತಿರುವುದರಿಂದ ದರದಲ್ಲಿ ಸಣ್ಣ ಇಳಿಕೆ.'
    }
  },
  {
    id: 'tur-dal',
    name: {
      en: 'Tur / Red Gram (Arhar)',
      kn: 'ತೊಗರಿ ಬೇಳೆ / ಕಾಳು'
    },
    category: { en: 'Pulse', kn: 'ದ್ವಿದಳ ಧಾನ್ಯ' },
    market: { en: 'Sedam (Kalaburagi)', kn: 'ಸೇಡಂ (ಕಲಬುರಗಿ)' },
    district: { en: 'Kalaburagi', kn: 'ಕಲಬುರಗಿ' },
    todayPrice: 10400,
    yesterdayPrice: 10150,
    change: 2.46,
    minPrice: 9800,
    maxPrice: 10850,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 9900, arrivalTons: 45 },
      { date: 'Sep 26', price: 10000, arrivalTons: 40 },
      { date: 'Sep 27', price: 10100, arrivalTons: 42 },
      { date: 'Sep 28', price: 10050, arrivalTons: 38 },
      { date: 'Sep 29', price: 10120, arrivalTons: 44 },
      { date: 'Sep 30', price: 10150, arrivalTons: 48 },
      { date: 'Oct 01', price: 10400, arrivalTons: 50 }
    ],
    insights: {
      en: 'High wholesale pulse mill buying ahead of peak festival consumption season.',
      kn: 'ಹಬ್ಬಗಳ ಸೀಸನ್ ಕಾರಣ ಬೇಳೆ ಗಿರಣಿಗಳಿಂದ ಭಾರಿ ಖರೀದಿ, ಬೆಲೆ ಏರಿಕೆ ಮುಂದುವರಿದಿದೆ.'
    }
  },
  {
    id: 'onion',
    name: {
      en: 'Onion (Bellary Red)',
      kn: 'ಈರುಳ್ಳಿ (ಬಳ್ಳಾರಿ ಕೆಂಪು)'
    },
    category: { en: 'Vegetable', kn: 'ತರಕಾರಿ' },
    market: { en: 'Hubballi APMC', kn: 'ಹುಬ್ಬಳ್ಳಿ ಎಪಿಎಂಸಿ' },
    district: { en: 'Dharwad', kn: 'ಧಾರವಾಡ' },
    todayPrice: 3200,
    yesterdayPrice: 3350,
    change: -4.48,
    minPrice: 2400,
    maxPrice: 3600,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 3600, arrivalTons: 310 },
      { date: 'Sep 26', price: 3520, arrivalTons: 330 },
      { date: 'Sep 27', price: 3450, arrivalTons: 350 },
      { date: 'Sep 28', price: 3400, arrivalTons: 340 },
      { date: 'Sep 29', price: 3380, arrivalTons: 365 },
      { date: 'Sep 30', price: 3350, arrivalTons: 380 },
      { date: 'Oct 01', price: 3200, arrivalTons: 410 }
    ],
    insights: {
      en: 'Heavy arrivals from Bagalkot and Gadag belts easing prices in northern mandis.',
      kn: 'ಗದಗ ಮತ್ತು ಬಾಗಲಕೋಟೆ ಭಾಗಗಳಿಂದ ಹೆಚ್ಚಿನ ಈರುಳ್ಳಿ ಮಾರುಕಟ್ಟೆಗೆ ಬಂದ ಕಾರಣ ಬೆಲೆಯಲ್ಲಿ ಇಳಿಕೆ.'
    }
  },
  {
    id: 'tomato',
    name: {
      en: 'Tomato (Hybrid)',
      kn: 'ಟೊಮೇಟೊ (ಹೈಬ್ರಿಡ್)'
    },
    category: { en: 'Vegetable', kn: 'ತರಕಾರಿ' },
    market: { en: 'Kolar APMC', kn: 'ಕೋಲಾರ ಎಪಿಎಂಸಿ' },
    district: { en: 'Kolar', kn: 'ಕೋಲಾರ' },
    todayPrice: 1950,
    yesterdayPrice: 1800,
    change: 8.33,
    minPrice: 1400,
    maxPrice: 2300,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 1650, arrivalTons: 520 },
      { date: 'Sep 26', price: 1700, arrivalTons: 490 },
      { date: 'Sep 27', price: 1720, arrivalTons: 480 },
      { date: 'Sep 28', price: 1780, arrivalTons: 460 },
      { date: 'Sep 29', price: 1750, arrivalTons: 475 },
      { date: 'Sep 30', price: 1800, arrivalTons: 450 },
      { date: 'Oct 01', price: 1950, arrivalTons: 430 }
    ],
    insights: {
      en: 'Interstate export orders to Tamil Nadu and Kerala surging up daily wholesale rates.',
      kn: 'ತಮಿಳುನಾಡು ಹಾಗೂ ಕೇರಳಕ್ಕೆ ರಫ್ತು ಬೇಡಿಕೆ ಹೆಚ್ಚಿರುವುದರಿಂದ ಕೋಲಾರ ಮಾರುಕಟ್ಟೆಯಲ್ಲಿ ದರ ಚೇತರಿಕೆ.'
    }
  },
  {
    id: 'potato',
    name: {
      en: 'Potato (Hassan Jyoti)',
      kn: 'ಆಲೂಗಡ್ಡೆ (ಹಾಸನ ಜ್ಯೋತಿ)'
    },
    category: { en: 'Vegetable', kn: 'ತರಕಾರಿ' },
    market: { en: 'Hassan APMC', kn: 'ಹಾಸನ ಎಪಿಎಂಸಿ' },
    district: { en: 'Hassan', kn: 'ಹಾಸನ' },
    todayPrice: 2200,
    yesterdayPrice: 2240,
    change: -1.79,
    minPrice: 1850,
    maxPrice: 2500,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 2350, arrivalTons: 220 },
      { date: 'Sep 26', price: 2300, arrivalTons: 230 },
      { date: 'Sep 27', price: 2280, arrivalTons: 225 },
      { date: 'Sep 28', price: 2260, arrivalTons: 240 },
      { date: 'Sep 29', price: 2250, arrivalTons: 235 },
      { date: 'Sep 30', price: 2240, arrivalTons: 250 },
      { date: 'Oct 01', price: 2200, arrivalTons: 260 }
    ],
    insights: {
      en: 'Good harvesting yields in Hassan district providing ample local cold storage stock.',
      kn: 'ಹಾಸನ ಜಿಲ್ಲೆಯಲ್ಲಿ ಉತ್ತಮ ಇಳುವರಿ ಬಂದಿದ್ದು, ಶೈತ್ಯಾಗಾರ ಹಾಗೂ ಮಾರುಕಟ್ಟೆಯಲ್ಲಿ ಸರಕು ಹೇರಳವಾಗಿದೆ.'
    }
  },
  {
    id: 'coconut',
    name: {
      en: 'Coconut (Medium Grade)',
      kn: 'ತೆಂಗಿನಕಾಯಿ (ಮಧ್ಯಮ ಗಾತ್ರ)'
    },
    category: { en: 'Plantation', kn: 'ತೋಟಗಾರಿಕೆ ಬೆಳೆ' },
    market: { en: 'Tiptur APMC', kn: 'ತಿಪಟೂರು ಎಪಿಎಂಸಿ' },
    district: { en: 'Tumakuru', kn: 'ತುಮಕೂರು' },
    todayPrice: 28500,
    yesterdayPrice: 28000,
    change: 1.79,
    minPrice: 26000,
    maxPrice: 31000,
    unit: '₹ / 1000 Nuts',
    unitKn: '₹ / ೧೦೦೦ ಕಾಯಿ',
    weeklyPrices: [
      { date: 'Sep 25', price: 27200, arrivalTons: 75 },
      { date: 'Sep 26', price: 27500, arrivalTons: 80 },
      { date: 'Sep 27', price: 27800, arrivalTons: 70 },
      { date: 'Sep 28', price: 28100, arrivalTons: 65 },
      { date: 'Sep 29', price: 28000, arrivalTons: 72 },
      { date: 'Sep 30', price: 28000, arrivalTons: 68 },
      { date: 'Oct 01', price: 28500, arrivalTons: 74 }
    ],
    insights: {
      en: 'Copra oil mill demand and Navratri puja orders driving healthy retail and bulk uplift.',
      kn: 'ಕೊಬ್ಬರಿ ಎಣ್ಣೆ ಗಿರಣಿ ಹಾಗೂ ನವರಾತ್ರಿ ಪೂಜಾ ಬೇಡಿಕೆಯಿಂದಾಗಿ ತಿಪಟೂರು ಕಾಯಿ ಧಾರಣೆ ಏರುಗತಿಯಲ್ಲಿದೆ.'
    }
  },
  {
    id: 'arecanut',
    name: {
      en: 'Arecanut (Rashi Chali)',
      kn: 'ಅಡಿಕೆ (ರಾಶಿ ಚಾಲಿ)'
    },
    category: { en: 'Commercial', kn: 'ವಾಣಿಜ್ಯ ಬೆಳೆ' },
    market: { en: 'Shivamogga APMC', kn: 'ಶಿವಮೊಗ್ಗ ಎಪಿಎಂಸಿ' },
    district: { en: 'Shivamogga', kn: 'ಶಿವಮೊಗ್ಗ' },
    todayPrice: 48600,
    yesterdayPrice: 47900,
    change: 1.46,
    minPrice: 44000,
    maxPrice: 51200,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 47100, arrivalTons: 35 },
      { date: 'Sep 26', price: 47400, arrivalTons: 32 },
      { date: 'Sep 27', price: 47600, arrivalTons: 30 },
      { date: 'Sep 28', price: 47800, arrivalTons: 28 },
      { date: 'Sep 29', price: 47700, arrivalTons: 33 },
      { date: 'Sep 30', price: 47900, arrivalTons: 34 },
      { date: 'Oct 01', price: 48600, arrivalTons: 36 }
    ],
    insights: {
      en: 'Firm pan-India industrial demand keeping Malnad areca nut prices resilient and bullish.',
      kn: 'ಉತ್ತರ ಭಾರತದ ಪಾನ್ ಮಸಾಲೆ ತಯಾರಕರಿಂದ ಸತತ ಖರೀದಿ, ಮಲೆನಾಡು ಅಡಿಕೆ ಧಾರಣೆ ದಾಖಲೆ ಮಟ್ಟದಲ್ಲಿದೆ.'
    }
  },
  {
    id: 'sugarcane',
    name: {
      en: 'Sugarcane (Crushing Grade)',
      kn: 'ಕಬ್ಬು'
    },
    category: { en: 'Commercial', kn: 'ವಾಣಿಜ್ಯ ಬೆಳೆ' },
    market: { en: 'Belagavi / Mandya Factory Gate', kn: 'ಬೆಳಗಾವಿ / ಮಂಡ್ಯ' },
    district: { en: 'Belagavi', kn: 'ಬೆಳಗಾವಿ' },
    todayPrice: 315,
    yesterdayPrice: 315,
    change: 0.00,
    minPrice: 305,
    maxPrice: 330,
    unit: '₹ / Quintal',
    unitKn: '₹ / ಕ್ವಿಂಟಾಲ್',
    weeklyPrices: [
      { date: 'Sep 25', price: 315, arrivalTons: 950 },
      { date: 'Sep 26', price: 315, arrivalTons: 980 },
      { date: 'Sep 27', price: 315, arrivalTons: 920 },
      { date: 'Sep 28', price: 315, arrivalTons: 940 },
      { date: 'Sep 29', price: 315, arrivalTons: 970 },
      { date: 'Sep 30', price: 315, arrivalTons: 960 },
      { date: 'Oct 01', price: 315, arrivalTons: 990 }
    ],
    insights: {
      en: 'FRP (Fair & Remunerative Price) set by mills with steady crushing operations scheduled.',
      kn: 'ಕಾರ್ಖಾನೆಗಳ ಬೆಂಬಲ ಬೆಲೆ ಆಧಾರದ ಮೇಲೆ ಕಟಾವು ಹಾಗೂ ಅರೆಯುವ ಕಾರ್ಯ ಸುಸೂತ್ರವಾಗಿ ಆರಂಭವಾಗಿದೆ.'
    }
  }
];
