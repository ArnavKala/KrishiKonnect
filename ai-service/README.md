# KrishiKonnect AI Service

FastAPI inference service for the Soil Health Card module. See the main README in the
project root for full setup instructions.

    python -m venv .venv && source .venv/bin/activate   # Windows: .venv\Scripts\activate
    pip install -r requirements.txt
    uvicorn app.main:app --host 0.0.0.0 --port 8000

Endpoints: `POST /predict`, `GET /health`. Interactive docs: http://localhost:8000/docs

The model is chosen only via environment variables (`QWEN_MODEL_NAME`, `QWEN_ADAPTER_PATH`).
