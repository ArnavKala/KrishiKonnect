"""Request/response schemas. JSON uses camelCase to match the Spring Boot DTOs."""
from typing import List, Optional

from pydantic import BaseModel, ConfigDict, Field
from pydantic.alias_generators import to_camel


class CamelModel(BaseModel):
    model_config = ConfigDict(alias_generator=to_camel, populate_by_name=True)


class SoilData(CamelModel):
    ph: Optional[float] = Field(default=None, ge=0, le=14)
    nitrogen: Optional[float] = Field(default=None, ge=0)
    phosphorus: Optional[float] = Field(default=None, ge=0)
    potassium: Optional[float] = Field(default=None, ge=0)
    organic_carbon: Optional[float] = Field(default=None, ge=0)
    sulphur: Optional[float] = Field(default=None, ge=0)
    zinc: Optional[float] = Field(default=None, ge=0)
    iron: Optional[float] = Field(default=None, ge=0)
    manganese: Optional[float] = Field(default=None, ge=0)
    copper: Optional[float] = Field(default=None, ge=0)
    boron: Optional[float] = Field(default=None, ge=0)


class CandidateCrop(CamelModel):
    crop: str = Field(min_length=1)
    score: float = Field(ge=0, le=1)
    # Optional rule-based note from the backend (how the score was derived)
    reason: Optional[str] = None


class PredictionRequest(CamelModel):
    soil: SoilData
    candidate_crops: List[CandidateCrop] = Field(min_length=1)
    region: Optional[str] = None


class RecommendationItem(CamelModel):
    crop: str
    reason: str
    score: float


class PredictionResponse(CamelModel):
    soil_summary: str
    recommendations: List[RecommendationItem]
    fertilizer_advice: List[str]
