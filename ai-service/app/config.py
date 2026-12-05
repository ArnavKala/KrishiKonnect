"""Configuration, read from environment variables (or a local .env file)."""
import os
from functools import lru_cache
from typing import Optional

from pydantic_settings import BaseSettings, SettingsConfigDict

_DEFAULT_ADAPTER = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "models",
    "karnataka-qwen3-1.7b-lora",
)


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    # --- Which model to run -------------------------------------------------
    # Hugging Face id (e.g. "Qwen/Qwen3-1.7B") OR a local folder with a
    # (merged) fine-tuned model. Changing this is all that is needed to swap models.
    qwen_model_name: str = "Qwen/Qwen3-1.7B"
    # Fine-tuned Karnataka LoRA adapter folder (auto-enabled when present).
    qwen_adapter_path: Optional[str] = _DEFAULT_ADAPTER if os.path.isdir(_DEFAULT_ADAPTER) else None

    # --- Hardware -------------------------------------------------------------
    qwen_device: str = "auto"         # "cpu" | "cuda" | "auto"
    qwen_dtype: str = "auto"          # "float32" | "bfloat16" | "float16" | "auto"
    qwen_cpu_threads: Optional[int] = None

    # --- Generation -----------------------------------------------------------
    qwen_max_new_tokens: int = 700
    qwen_do_sample: bool = False      # greedy by default → most stable JSON
    qwen_temperature: float = 0.3     # used when sampling (also for retries)
    qwen_top_p: float = 0.9
    qwen_max_attempts: int = 2        # retries use sampling if the first output is invalid JSON
    qwen_enable_thinking: bool = False  # Qwen3 "thinking" mode off → shorter, faster output
    qwen_trust_remote_code: bool = False

    # Load the model when the server starts (instead of on the first request)
    qwen_preload: bool = True

    log_level: str = "INFO"


@lru_cache
def get_settings() -> Settings:
    return Settings()
