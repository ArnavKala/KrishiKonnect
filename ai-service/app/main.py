import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app.config import get_settings
from app.routes.prediction import router as prediction_router
from app.services.qwen_service import QwenInferenceError, get_qwen_service

settings = get_settings()
logging.basicConfig(
    level=settings.log_level.upper(),
    format="%(asctime)s %(levelname)s [%(name)s] %(message)s",
)
logger = logging.getLogger(__name__)


@asynccontextmanager
async def lifespan(app: FastAPI):
    if settings.qwen_preload:
        try:
            get_qwen_service().load()
        except QwenInferenceError as exc:
            # Keep the server up; /predict will retry loading and report a clear error.
            logger.error("Model preload failed: %s", exc.message)
    yield


app = FastAPI(
    title="KrishiKonnect AI Service",
    description="Qwen3-based crop recommendation explanations (inference only).",
    version="1.0.0",
    lifespan=lifespan,
)
app.include_router(prediction_router)


@app.exception_handler(QwenInferenceError)
async def qwen_error_handler(_: Request, exc: QwenInferenceError) -> JSONResponse:
    if exc.code == "UNSUPPORTED_REGION":
        status = 422
    elif exc.code == "QWEN_MODEL_LOAD_FAILED":
        status = 503
    else:
        status = 500
    return JSONResponse(status_code=status, content={"error": exc.code, "message": exc.message})


@app.get("/health")
def health() -> dict:
    return {
        "status": "UP",
        "modelLoaded": get_qwen_service().is_loaded,
        "model": settings.qwen_model_name,
        "adapter": bool(settings.qwen_adapter_path),
    }
