from __future__ import annotations

import uuid
from datetime import datetime, timezone

from sqlalchemy import (
    Boolean,
    DateTime,
    Float,
    ForeignKey,
    Integer,
    JSON,
    String,
    UniqueConstraint,
    create_engine,
)
from sqlalchemy.engine import Engine
from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column, relationship, sessionmaker


def _now() -> datetime:
    return datetime.now(timezone.utc)


def _uid() -> str:
    return str(uuid.uuid4())


class Base(DeclarativeBase):
    pass


class ApiClient(Base):
    """A partner organisation that consumes the KawaAI API."""

    __tablename__ = "api_clients"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uid)
    name: Mapped[str] = mapped_column(String(120))
    organisation: Mapped[str] = mapped_column(String(160))
    status: Mapped[str] = mapped_column(String(16), default="active")  # active | suspended
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)

    keys: Mapped[list[ApiKey]] = relationship(back_populates="client")


class ApiKey(Base):
    """Only a SHA-256 hash of the key is stored; the plaintext is shown once at creation.

    `name` labels the key for the system or person it was issued to.
    """

    __tablename__ = "api_keys"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uid)
    client_id: Mapped[str] = mapped_column(ForeignKey("api_clients.id"), index=True)
    name: Mapped[str] = mapped_column(String(80), default="Default key")
    key_prefix: Mapped[str] = mapped_column(String(16))
    key_hash: Mapped[str] = mapped_column(String(64), unique=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)
    revoked_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)
    last_used_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True), nullable=True)

    client: Mapped[ApiClient] = relationship(back_populates="keys")


class DeveloperUser(Base):
    """A person who signs in to the developer portal to manage their organisation's keys."""

    __tablename__ = "developer_users"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uid)
    email: Mapped[str] = mapped_column(String(254), unique=True)  # stored lowercase
    password_hash: Mapped[str] = mapped_column(String(255))
    name: Mapped[str] = mapped_column(String(120))
    client_id: Mapped[str] = mapped_column(ForeignKey("api_clients.id"), index=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)


class PortalSession(Base):
    """A browser login. Only a hash of the session token is stored."""

    __tablename__ = "portal_sessions"

    token_hash: Mapped[str] = mapped_column(String(64), primary_key=True)
    user_id: Mapped[str] = mapped_column(ForeignKey("developer_users.id"), index=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True))


class Analysis(Base):
    """One disease analysis. The image itself is not stored here."""

    __tablename__ = "analyses"
    __table_args__ = (UniqueConstraint("client_id", "request_id", name="uq_analysis_request"),)

    id: Mapped[str] = mapped_column(String(32), primary_key=True)
    client_id: Mapped[str] = mapped_column(ForeignKey("api_clients.id"), index=True)
    request_id: Mapped[str] = mapped_column(String(64))
    external_farmer_id: Mapped[str | None] = mapped_column(String(64), nullable=True)
    external_plot_id: Mapped[str | None] = mapped_column(String(64), nullable=True)
    crop: Mapped[str] = mapped_column(String(32))
    language: Mapped[str] = mapped_column(String(8))
    detected_condition: Mapped[str] = mapped_column(String(48))
    confidence: Mapped[float] = mapped_column(Float)
    confidence_band: Mapped[str] = mapped_column(String(16))
    model_version: Mapped[str] = mapped_column(String(64))
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)


class UsageEvent(Base):
    """One row per billable API call. Basis for rate limiting and partner billing."""

    __tablename__ = "usage_events"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    client_id: Mapped[str] = mapped_column(ForeignKey("api_clients.id"), index=True)
    endpoint: Mapped[str] = mapped_column(String(64))
    status_code: Mapped[int] = mapped_column(Integer)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now, index=True)


class Feedback(Base):
    """Farmer or agronomist feedback on an analysis. Input to the learning loop.

    Rows are only used for training after `verified` is set by a reviewer and
    `consent_training` is true.
    """

    __tablename__ = "feedback"

    id: Mapped[str] = mapped_column(String(36), primary_key=True, default=_uid)
    analysis_id: Mapped[str] = mapped_column(ForeignKey("analyses.id"), index=True)
    client_id: Mapped[str] = mapped_column(ForeignKey("api_clients.id"), index=True)
    reported_condition: Mapped[str] = mapped_column(String(48))  # a class name, or "unsure"
    consent_training: Mapped[bool] = mapped_column(Boolean, default=False)
    verified: Mapped[bool] = mapped_column(Boolean, default=False)
    verified_condition: Mapped[str | None] = mapped_column(String(48), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)


class AppUser(Base):
    """Mobile app user tracked when online mode is enabled."""

    __tablename__ = "app_users"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    phone: Mapped[str] = mapped_column(String(32), index=True)
    # Salted PBKDF2 hash from the phone, so the server can check a login. Nullable for older rows.
    credential_kind: Mapped[str | None] = mapped_column(String(16), nullable=True)
    credential_salt: Mapped[str | None] = mapped_column(String(64), nullable=True)
    credential_hash: Mapped[str | None] = mapped_column(String(128), nullable=True)
    full_name: Mapped[str] = mapped_column(String(120), default="")
    district: Mapped[str] = mapped_column(String(120), default="")
    farm_size_acres: Mapped[float] = mapped_column(Float, default=0.0)
    coffee_variety: Mapped[str] = mapped_column(String(80), default="")
    language: Mapped[str] = mapped_column(String(32), default="English")
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)
    last_seen_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)


class FarmProfileRow(Base):
    """Farm profile synced from the mobile app."""

    __tablename__ = "farm_profiles"

    user_id: Mapped[str] = mapped_column(ForeignKey("app_users.id"), primary_key=True)
    full_name: Mapped[str] = mapped_column(String(120), default="")
    phone: Mapped[str] = mapped_column(String(32), default="")
    district: Mapped[str] = mapped_column(String(120), default="")
    farm_size_acres: Mapped[float] = mapped_column(Float, default=0.0)
    coffee_variety: Mapped[str] = mapped_column(String(80), default="")
    crop_stage: Mapped[str] = mapped_column(String(80), default="")
    alerts_enabled: Mapped[bool] = mapped_column(Boolean, default=True)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)


class ScanRecord(Base):
    """Diagnosis result synced from the mobile app."""

    __tablename__ = "scan_records"

    id: Mapped[str] = mapped_column(String(64), primary_key=True)
    user_id: Mapped[str] = mapped_column(ForeignKey("app_users.id"), index=True)
    image_ref: Mapped[str | None] = mapped_column(String(512), nullable=True)
    predicted_class: Mapped[str] = mapped_column(String(64))
    display_name: Mapped[str] = mapped_column(String(120), default="")
    confidence: Mapped[float] = mapped_column(Float)
    confidence_band: Mapped[str] = mapped_column(String(16))
    explanation: Mapped[str] = mapped_column(String(2000), default="")
    top_k: Mapped[list] = mapped_column(JSON, default=list)
    symptoms: Mapped[list] = mapped_column(JSON, default=list)
    crop_stage: Mapped[str | None] = mapped_column(String(80), nullable=True)
    model_version: Mapped[str] = mapped_column(String(64), default="")
    status: Mapped[str] = mapped_column(String(24), default="COMPLETED")
    source: Mapped[str] = mapped_column(String(32), default="device")
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)


class AppEvent(Base):
    """Mobile app event audit log (login, register, consent, ...)."""

    __tablename__ = "app_events"

    id: Mapped[int] = mapped_column(Integer, primary_key=True, autoincrement=True)
    user_id: Mapped[str | None] = mapped_column(ForeignKey("app_users.id"), index=True, nullable=True)
    event_type: Mapped[str] = mapped_column(String(64))
    payload: Mapped[dict] = mapped_column(JSON, default=dict)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=_now)


def make_engine(database_url: str) -> Engine:
    connect_args = {"check_same_thread": False} if database_url.startswith("sqlite") else {}
    return create_engine(database_url, connect_args=connect_args, pool_pre_ping=True)


def make_session_factory(engine: Engine):
    return sessionmaker(bind=engine, autoflush=False, expire_on_commit=False)
