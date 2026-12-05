# Unified Agricultural Platform (MajorProject)

Combined full-stack application integrating:
1. **Market & Direct Trade (`MarketPrice`)** — Karnataka APMC crop prices, 7-day trend analysis, and price forecasting (`/api/prices/**`).
2. **Government Scheme Advisor (`SchemeAdvisor`)** — Farmer eligibility matching across 135 Central & State schemes plus a RAG chatbot (`/api/schemes/**`) and multilingual translation (`/api/translate`).
3. **Soil Health Card Analysis (`SoilAdvisory` — KrishiKonnect)** — Tesseract OCR & PDFBox extraction, layout-aware soil nutrient parsing, rule-based crop suitability scoring, database persistence, and optional Qwen3 FastAPI explanations (`/api/soil/analyze`, `/api/soil/analysis/{id}`, `/api/soil/analyses`).

## Project Structure

```
MajorProject/
├── backend/       # Unified Spring Boot 3.3.5 REST API (port 8080)
├── frontend/      # React 19 + Vite UI (port 5173)
├── ai-service/    # Optional Python FastAPI + Qwen3 inference service (port 8000)
├── ocr_module/    # Sample Soil Health Cards (sample_cards/) & OCR helper scripts
└── scripts/       # Windows startup scripts (start_backend.bat, start_frontend.bat, start_ai.bat)
```

## Quick Start (Frontend + Backend)

### 1. Start the Unified Backend (Port 8080)

```powershell
cd backend
mvn spring-boot:run
```
Or run `scripts\start_backend.bat`.

* By default, the backend uses a persistent embedded **H2** database (`./backend/data/majorproject`) and automatically seeds:
  * 8 APMC crops + 7-day price history
  * 135 Government Schemes (`schemes.json`)
  * 7 Demo crop nutrient requirements (`Wheat`, `Rice`, `Maize`, `Cotton`, `Groundnut`, `Soybean`, `Sugarcane`)
* **To use PostgreSQL or MySQL instead:** set `SPRING_PROFILES_ACTIVE=postgres` or `SPRING_PROFILES_ACTIVE=mysql` (see `backend/src/main/resources/application-*.properties` and `.env.example`).
* **OCR Requirement:** Tesseract OCR is used for image/scanned PDF Soil Health Cards (`TESSERACT_PATH=tesseract` by default).

### 2. Start the Frontend (Port 5173)

```powershell
cd frontend
npm install
npm run dev
```
Or run `scripts\start_frontend.bat`. Open http://localhost:5173 in your browser.

### 3. Optional: Start the Qwen3 AI Explanation Service (Port 8000)

If the Python AI service is not running, the backend automatically provides a grounded rule-based soil summary and fertilizer guidance (`AI_FALLBACK_ON_UNAVAILABLE=true`). To enable Qwen3 natural-language explanations:

```powershell
cd ai-service
python -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8000
```
Or run `scripts\start_ai.bat`.

## Testing

```powershell
# Backend unit & controller tests
cd backend
mvn test

# Frontend production build check
cd frontend
npm run build
```
"# KrishiKonnect" 
