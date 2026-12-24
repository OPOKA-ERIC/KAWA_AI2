from __future__ import annotations

from functools import lru_cache
from pathlib import Path

from pydantic_settings import BaseSettings, SettingsConfigDict

REPO_ROOT = Path(__file__).resolve().parents[2]

# Training order of the server-side model. Must match training (train_student.py).
DEFAULT_CLASS_NAMES = ["Healthy", "Coffee_Leaf_Rust", "Phoma", "Cercospora", "Leaf_Miner"]


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    database_url: str = "sqlite:///./kawaai_api.db"
    model_path: Path = REPO_ROOT / "models" / "student_best.keras"
    model_version: str = "student_best-2026.12"
    class_names: list[str] = DEFAULT_CLASS_NAMES
    image_size: int = 128

    confidence_high: float = 0.75
    confidence_low: float = 0.60
    rate_limit_per_hour: int = 30
    max_upload_bytes: int = 5 * 1024 * 1024
    allowed_languages: list[str] = ["en", "lg", "nyn", "sw"]


@lru_cache
def get_settings() -> Settings:
    return Settings()
