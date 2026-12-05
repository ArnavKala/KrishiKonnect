from fastapi import APIRouter, Depends

from app.schemas.prediction import PredictionRequest, PredictionResponse
from app.services.qwen_service import QwenService, get_qwen_service

router = APIRouter()


# Plain `def` (not async): FastAPI runs it in a worker thread so the blocking
# model inference does not freeze the event loop.
@router.post("/predict", response_model=PredictionResponse)
def predict(
    request: PredictionRequest,
    service: QwenService = Depends(get_qwen_service),
) -> PredictionResponse:
    return service.predict(request)
