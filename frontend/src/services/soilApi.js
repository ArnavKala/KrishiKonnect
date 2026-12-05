const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

/**
 * Upload a Soil Health Card (JPG, PNG, PDF) to the KrishiKonnect OCR + Suitability + AI pipeline.
 * POST /api/soil/analyze
 */
export async function analyzeSoilCard(file) {
  const formData = new FormData();
  formData.append('file', file);

  const response = await fetch(`${API_BASE}/api/soil/analyze`, {
    method: 'POST',
    body: formData,
  });

  const text = await response.text();
  let parsed = null;
  try {
    parsed = text ? JSON.parse(text) : null;
  } catch {
    parsed = null;
  }

  if (!response.ok) {
    const code = parsed?.error ? `[${parsed.error}] ` : '';
    const msg = parsed?.message || text || `HTTP ${response.status}`;
    throw new Error(`${code}${msg}`);
  }

  return parsed;
}

/**
 * Analyze manually entered soil parameters (assumes Karnataka region).
 * POST /api/soil/analyze-manual
 */
export async function analyzeManualSoil(params) {
  const response = await fetch(`${API_BASE}/api/soil/analyze-manual`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(params),
  });

  const text = await response.text();
  let parsed = null;
  try {
    parsed = text ? JSON.parse(text) : null;
  } catch {
    parsed = null;
  }

  if (!response.ok) {
    const code = parsed?.error ? `[${parsed.error}] ` : '';
    const msg = parsed?.message || text || `HTTP ${response.status}`;
    throw new Error(`${code}${msg}`);
  }

  return parsed;
}

/**
 * Fallback upload for structured CSV / TXT / JSON soil files.
 * POST /api/soil/upload
 */
export async function uploadStructuredSoilFile(file) {
  const formData = new FormData();
  formData.append('file', file);

  const response = await fetch(`${API_BASE}/api/soil/upload`, {
    method: 'POST',
    body: formData,
  });

  const text = await response.text();
  if (!response.ok) {
    let errMsg = text;
    try {
      errMsg = JSON.parse(text)?.error || text;
    } catch {
      // ignore
    }
    throw new Error(errMsg);
  }
  return JSON.parse(text);
}

/**
 * Fetch a saved Soil Health analysis by ID.
 * GET /api/soil/analysis/{id}
 */
export async function getSoilAnalysisById(id) {
  const response = await fetch(`${API_BASE}/api/soil/analysis/${id}`);
  if (!response.ok) {
    throw new Error(`Failed to fetch soil analysis #${id}`);
  }
  return response.json();
}

/**
 * Fetch recent saved Soil Health analyses from the database.
 * GET /api/soil/analyses
 */
export async function getRecentSoilAnalyses() {
  const response = await fetch(`${API_BASE}/api/soil/analyses`);
  if (!response.ok) {
    throw new Error('Failed to load recent soil analyses');
  }
  return response.json();
}

/**
 * Check backend health.
 * GET /api/health
 */
export async function checkBackendHealth() {
  const response = await fetch(`${API_BASE}/api/health`);
  if (!response.ok) {
    throw new Error('Backend health check failed');
  }
  return response.json();
}
