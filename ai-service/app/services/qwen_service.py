"""
QwenService: loads a Qwen3 model with Hugging Face Transformers, builds the prompt,
runs inference, parses the JSON answer and returns a structured response.

Model abstraction
-----------------
Which model runs is decided ONLY by configuration (app/config.py / env vars):
  * Base model:        QWEN_MODEL_NAME=Qwen/Qwen3-1.7B
  * Fine-tuned model:  QWEN_MODEL_NAME=/models/krishikonnect-qwen3-merged
  * LoRA adapter:      QWEN_MODEL_NAME=Qwen/Qwen3-1.7B  +  QWEN_ADAPTER_PATH=/models/lora
The Spring Boot backend only calls POST /predict and never sees these details.

The model is NOT responsible for the suitability scores. Scores come from the backend
and are copied through unchanged; the model only writes explanations and advice.
"""
from __future__ import annotations

import json
import logging
import re
import threading
import time
from functools import lru_cache
from typing import Any, Dict, List, Optional

import torch
from transformers import AutoModelForCausalLM, AutoTokenizer

from app.config import Settings, get_settings
from app.schemas.prediction import PredictionRequest, PredictionResponse, RecommendationItem

logger = logging.getLogger(__name__)

DISCLAIMER = (
    "These suggestions are indicative only and are not professional agronomic advice. "
    "Please confirm with a local Karnataka agriculture officer, Krishi Vigyan Kendra (KVK), "
    "or accredited soil testing laboratory before applying fertilizers."
)

SYSTEM_PROMPT = """You are the Karnataka Soil Health Card assistant for KrishiKonnect.
You are fine-tuned ONLY for Soil Health Cards from regions of Karnataka, India.

Rules:
1. Check the "Region" field first. If the region is outside Karnataka or cannot be verified as Karnataka, DO NOT generate crop recommendations. Respond ONLY with:
   {"supported": false, "error": "UNSUPPORTED_REGION", "message": "Soil Health Card region '<region>' is outside the supported Karnataka training dataset. This analyzer only accepts Soil Health Cards from Karnataka districts."}
2. For verified Karnataka regions, use ONLY the soil values given in the user message. Never invent, estimate, or assume missing values; mention unavailable parameters when relevant.
3. Discuss ONLY the candidate crops supplied by the backend and keep their exact names. Do not recompute scores.
4. Provide Karnataka-grounded soil summaries and cautious soil-management advice (3 to 5 short items). Do not give exact chemical fertilizer doses; recommend confirming with a local Karnataka Krishi Vigyan Kendra (KVK) or soil testing laboratory.
5. Respond with ONE valid JSON object and nothing else."""


class QwenInferenceError(Exception):
    """Raised when the model cannot be loaded or does not produce a usable answer."""

    def __init__(self, code: str, message: str):
        super().__init__(message)
        self.code = code
        self.message = message


def extract_json(text: str) -> Dict[str, Any]:
    """Find the first valid JSON object in the model output (tolerates <think> blocks, fences, chatter)."""
    cleaned = re.sub(r"<think>.*?</think>", "", text, flags=re.DOTALL).strip()
    cleaned = cleaned.replace("```json", "").replace("```", "")
    decoder = json.JSONDecoder()
    for match in re.finditer(r"\{", cleaned):
        try:
            obj, _ = decoder.raw_decode(cleaned[match.start():])
        except json.JSONDecodeError:
            continue
        if isinstance(obj, dict):
            return obj
    raise ValueError("No valid JSON object found in model output")


class QwenService:
    def __init__(self, settings: Settings):
        self._settings = settings
        self._tokenizer = None
        self._model = None
        self._load_lock = threading.Lock()
        self._infer_lock = threading.Lock()  # one generation at a time (CPU friendly)

    # ------------------------------------------------------------------ loading
    @property
    def is_loaded(self) -> bool:
        return self._model is not None and self._tokenizer is not None

    def load(self) -> None:
        with self._load_lock:
            if self.is_loaded:
                return
            s = self._settings
            started = time.time()
            logger.info("Loading Qwen model '%s' (device=%s, dtype=%s)...",
                        s.qwen_model_name, s.qwen_device, s.qwen_dtype)
            try:
                if s.qwen_cpu_threads:
                    torch.set_num_threads(s.qwen_cpu_threads)

                device = self._resolve_device(s.qwen_device)
                dtype = self._resolve_dtype(s.qwen_dtype, device)

                tokenizer = AutoTokenizer.from_pretrained(
                    s.qwen_model_name, trust_remote_code=s.qwen_trust_remote_code)
                model = AutoModelForCausalLM.from_pretrained(
                    s.qwen_model_name,
                    dtype=dtype,
                    low_cpu_mem_usage=True,
                    trust_remote_code=s.qwen_trust_remote_code,
                )

                if s.qwen_adapter_path:
                    from peft import PeftModel  # imported lazily: only needed for LoRA adapters

                    logger.info("Applying LoRA adapter from '%s'", s.qwen_adapter_path)
                    model = PeftModel.from_pretrained(model, s.qwen_adapter_path)
                    model = model.merge_and_unload()

                model.to(device)
                model.eval()
                self._tokenizer, self._model = tokenizer, model
            except Exception as exc:  # noqa: BLE001
                logger.exception("Failed to load Qwen model")
                raise QwenInferenceError(
                    "QWEN_MODEL_LOAD_FAILED",
                    f"Could not load model '{s.qwen_model_name}': {exc}",
                ) from exc
            logger.info("Qwen model loaded in %.1fs", time.time() - started)

    @staticmethod
    def _resolve_device(name: str) -> str:
        if name == "auto":
            return "cuda" if torch.cuda.is_available() else "cpu"
        return name

    @staticmethod
    def _resolve_dtype(name: str, device: str):
        if name == "auto":
            return torch.float32 if device == "cpu" else "auto"
        mapping = {"float32": torch.float32, "bfloat16": torch.bfloat16, "float16": torch.float16}
        if name not in mapping:
            raise ValueError(f"Unsupported QWEN_DTYPE '{name}'")
        return mapping[name]

    # --------------------------------------------------------------- prediction
    def predict(self, request: PredictionRequest) -> PredictionResponse:
        self.load()
        messages = self._build_messages(request)

        last_error: Optional[Exception] = None
        for attempt in range(max(1, self._settings.qwen_max_attempts)):
            sample = self._settings.qwen_do_sample or attempt > 0
            started = time.time()
            raw = self._generate(messages, sample=sample)
            logger.info("Generation attempt %d finished in %.1fs", attempt + 1, time.time() - started)
            try:
                return self._build_response(request, extract_json(raw))
            except ValueError as exc:
                last_error = exc
                logger.warning("Attempt %d produced unusable output: %s", attempt + 1, exc)

        raise QwenInferenceError(
            "QWEN_INVALID_OUTPUT",
            f"The model did not return a valid JSON answer: {last_error}",
        )

    def _build_messages(self, request: PredictionRequest) -> List[Dict[str, str]]:
        soil = request.soil.model_dump(by_alias=True)
        provided = {k: v for k, v in soil.items() if v is not None}
        missing = [k for k, v in soil.items() if v is None]
        candidates = [
            {"crop": c.crop, "score": c.score, "ruleBasedNote": c.reason}
            for c in request.candidate_crops
        ]
        region_label = (request.region or "Unspecified / Outside Karnataka").strip()
        user_prompt = (
            f"Region: {region_label}\n\n"
            "Soil values provided (units as on a typical Soil Health Card: N, P, K in kg/ha, "
            "organic carbon in %):\n"
            f"{json.dumps(provided, ensure_ascii=False)}\n\n"
            "Soil values NOT available (do not guess these):\n"
            f"{json.dumps(missing)}\n\n"
            "Candidate crops chosen and scored by the backend (best first):\n"
            f"{json.dumps(candidates, ensure_ascii=False)}\n\n"
            "Return the JSON object now."
        )
        return [
            {"role": "system", "content": SYSTEM_PROMPT},
            {"role": "user", "content": user_prompt},
        ]

    def _generate(self, messages: List[Dict[str, str]], sample: bool) -> str:
        tokenizer, model, s = self._tokenizer, self._model, self._settings
        try:
            if getattr(tokenizer, "chat_template", None):
                prompt = tokenizer.apply_chat_template(
                    messages,
                    tokenize=False,
                    add_generation_prompt=True,
                    enable_thinking=s.qwen_enable_thinking,
                )
            else:  # raw pre-trained checkpoints have no chat template
                prompt = messages[0]["content"] + "\n\n" + messages[1]["content"] + "\n"

            inputs = tokenizer([prompt], return_tensors="pt").to(model.device)
            kwargs: Dict[str, Any] = {
                "max_new_tokens": s.qwen_max_new_tokens,
                "pad_token_id": tokenizer.pad_token_id or tokenizer.eos_token_id,
            }
            if sample:
                kwargs.update(do_sample=True, temperature=s.qwen_temperature, top_p=s.qwen_top_p)
            else:
                kwargs.update(do_sample=False)

            with self._infer_lock, torch.inference_mode():
                output_ids = model.generate(**inputs, **kwargs)

            new_tokens = output_ids[0][inputs["input_ids"].shape[1]:]
            return tokenizer.decode(new_tokens, skip_special_tokens=True)
        except Exception as exc:  # noqa: BLE001
            logger.exception("Qwen generation failed")
            raise QwenInferenceError("QWEN_INFERENCE_FAILED", f"Model inference failed: {exc}") from exc

    # ---------------------------------------------------------- response build
    def _build_response(self, request: PredictionRequest, data: Dict[str, Any]) -> PredictionResponse:
        if data.get("supported") is False or str(data.get("error", "")).upper() == "UNSUPPORTED_REGION":
            region_label = (request.region or "Unspecified").strip()
            msg = str(
                data.get("message")
                or f"Soil Health Card region '{region_label}' is outside the supported Karnataka training dataset. "
                   "This fine-tuned Qwen3-1.7B model only accepts Soil Health Cards from Karnataka."
            ).strip()
            raise QwenInferenceError("UNSUPPORTED_REGION", msg)

        summary = str(data.get("soilSummary") or data.get("soil_summary") or "").strip()
        if not summary:
            raise ValueError("missing 'soilSummary'")

        reasons: Dict[str, str] = {}
        raw_recs = data.get("recommendations")
        if isinstance(raw_recs, list):
            for item in raw_recs:
                if isinstance(item, dict):
                    crop = str(item.get("crop", "")).strip().lower()
                    reason = str(item.get("reason", "")).strip()
                    if crop and reason:
                        reasons[crop] = reason
        if not reasons:
            raise ValueError("no usable 'recommendations'")

        # Only backend candidates are returned; scores always come from the backend.
        recommendations = [
            RecommendationItem(
                crop=c.crop,
                score=c.score,
                reason=reasons.get(c.crop.lower())
                or (f"Rule-based assessment: {c.reason}" if c.reason else "Ranked by the backend suitability score."),
            )
            for c in request.candidate_crops
        ]

        raw_advice = data.get("fertilizerAdvice") or data.get("fertilizer_advice") or []
        if isinstance(raw_advice, str):
            raw_advice = [raw_advice]
        advice = [str(a).strip() for a in raw_advice if str(a).strip()]
        advice.append(DISCLAIMER)

        return PredictionResponse(
            soil_summary=summary,
            recommendations=recommendations,
            fertilizer_advice=advice,
        )


@lru_cache
def get_qwen_service() -> QwenService:
    return QwenService(get_settings())
