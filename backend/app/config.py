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
    model_path: Path = REPO_ROOT / "models" / "KawaModel.keras"
    model_version: str = "kawamodel-2026.12"
    class_names: list[str] = DEFAULT_CLASS_NAMES
    image_size: int = 128

    confidence_high: float = 0.75
    confidence_low: float = 0.60
    rate_limit_per_hour: int = 30
    max_upload_bytes: int = 5 * 1024 * 1024
    allowed_languages: list[str] = ["en", "lg", "nyn", "sw"]

    # Developer portal accounts
    session_hours: int = 12
    max_active_keys_per_client: int = 20
    cookie_secure: bool = False  # set True when served over HTTPS
    min_password_length: int = 10
    # Sign-up and sign-in attempts allowed per client IP and email in each window.
    auth_attempts_per_window: int = 10
    auth_window_seconds: int = 900

    # App route: the mobile app calls the model directly, without a partner key.
    # Disabled unless APP_ROUTE_ENABLED=true AND APP_TOKEN is set. Kill switch: set false.
    app_route_enabled: bool = False
    app_token: str = ""
    app_rate_limit_per_hour: int = 120  # per client IP; mobile networks share IPs

    # Comma-separated browser origins allowed to call the API, e.g.
    # "https://portal.partner.example,https://app.partner.example". Empty = none.
    allowed_origins: str = ""

    # Admin dashboard (/admin). Disabled until ADMIN_PASSWORD is set.
    admin_password: str = ""
    admin_session_hours: int = 12

    @property
    def origins_list(self) -> list[str]:
        return [o.strip() for o in self.allowed_origins.split(",") if o.strip()]


@lru_cache
def get_settings() -> Settings:
    return Settings()
