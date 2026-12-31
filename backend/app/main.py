from __future__ import annotations

import base64
import csv
import hashlib
import hmac
import io
import re
import threading
import uuid
from contextlib import asynccontextmanager
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Literal

from fastapi import Depends, FastAPI, File, Form, Header, HTTPException, Request, Response, UploadFile
from fastapi.exceptions import RequestValidationError
from fastapi.middleware.cors import CORSMiddleware
from fastapi.responses import FileResponse, JSONResponse, StreamingResponse
from pydantic import BaseModel, Field
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app import __version__
from app.config import Settings, get_settings
from app.db import (
    Analysis,
    ApiClient,
    ApiKey,
    AppEvent,
    AppUser,
    Base,
    DeveloperUser,
    FarmProfileRow,
    Feedback,
    PortalSession,
    ScanRecord,
    UsageEvent,
    make_engine,
    make_session_factory,
)
from app.inference import Classifier, InvalidImageError, confidence_band
from app.ratelimit import SlidingWindowLimiter
from app.security import (
    generate_api_key,
    hash_api_key,
    hash_password,
    new_session_token,
    verify_password,
)

STATIC_DIR = Path(__file__).parent / "static"
ALLOWED_IMAGE_TYPES = {"image/jpeg", "image/png"}
SESSION_COOKIE = "kawa_session"
ADMIN_COOKIE = "kawa_admin_session"
EMAIL_RE = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]+$")


def _as_utc(dt: datetime) -> datetime:
    """SQLite returns naive datetimes; treat them as UTC."""
    return dt if dt.tzinfo is not None else dt.replace(tzinfo=timezone.utc)


class SignupIn(BaseModel):
    email: str = Field(max_length=254)
    password: str = Field(min_length=1, max_length=128)
    name: str = Field(min_length=1, max_length=120)
    organisation: str = Field(min_length=1, max_length=160)


class LoginIn(BaseModel):
    email: str = Field(max_length=254)
    password: str = Field(min_length=1, max_length=128)


class KeyIn(BaseModel):
    name: str = Field(min_length=1, max_length=80, description="The system or person this key is for.")


class ApiError(Exception):
    def __init__(self, status: int, code: str, message: str):
        self.status = status
        self.code = code
        self.message = message


class AnalysisOut(BaseModel):
    analysis_id: str
    request_id: str
    status: Literal["completed"] = "completed"
    crop: str
    detected_condition: str
    confidence: float
    confidence_band: Literal["HIGH", "MODERATE", "INCONCLUSIVE"]
    recommendation_available: bool
    probabilities: dict[str, float]
    model_version: str
    timestamp: datetime



class AppCredentialIn(BaseModel):
    kind: Literal["pin", "password"]
    salt: str = Field(max_length=64)
    hash: str = Field(max_length=128)


class AppLoginIn(BaseModel):
    phone: str = Field(min_length=9, max_length=32)
    secret: str = Field(min_length=1, max_length=128)


class AppUserIn(BaseModel):
    user_id: str = Field(min_length=1, max_length=64)
    phone: str = Field(default="", max_length=32)
    full_name: str = Field(default="", max_length=120)
    credential: AppCredentialIn | None = None
    district: str = Field(default="", max_length=120)
    farm_size_acres: float = 0.0
    coffee_variety: str = Field(default="", max_length=80)
    language: str = Field(default="English", max_length=32)

class AppProfileIn(BaseModel):
    user_id: str = Field(min_length=1, max_length=64)
    full_name: str = Field(default="", max_length=120)
    phone: str = Field(default="", max_length=32)
    district: str = Field(default="", max_length=120)
    farm_size_acres: float = 0.0
    coffee_variety: str = Field(default="", max_length=80)
    crop_stage: str = Field(default="", max_length=80)
    alerts_enabled: bool = True

class AppScanIn(BaseModel):
    id: str = Field(min_length=1, max_length=64)
    user_id: str = Field(min_length=1, max_length=64)
    image_ref: str | None = Field(default=None, max_length=512)
    predicted_class: str = Field(min_length=1, max_length=64)
    display_name: str = Field(default="", max_length=120)
    confidence: float
    confidence_band: str = Field(default="INCONCLUSIVE", max_length=16)
    explanation: str = Field(default="", max_length=2000)
    top_k: list[dict] = Field(default_factory=list)
    symptoms: list[str] = Field(default_factory=list)
    crop_stage: str | None = Field(default=None, max_length=80)
    model_version: str = Field(default="", max_length=64)
    status: str = Field(default="COMPLETED", max_length=24)
    source: str = Field(default="device", max_length=32)
    created_at: datetime | None = None

class AppEventIn(BaseModel):
    user_id: str | None = Field(default=None, max_length=64)
    event_type: str = Field(min_length=1, max_length=64)
    payload: dict = Field(default_factory=dict)
class FeedbackIn(BaseModel):
    analysis_id: str
    reported_condition: str = Field(description="One of the disease ids from GET /v1/diseases, or 'unsure'.")
    consent_training: bool = Field(
        default=False,
        description="True only if the farmer agreed to their image being used to improve KawaAI.",
    )


class AdminLoginIn(BaseModel):
    password: str = Field(min_length=1, max_length=256)


def create_app(settings: Settings | None = None, classifier: Classifier | None = None) -> FastAPI:
    settings = settings or get_settings()
    engine = make_engine(settings.database_url)
    SessionLocal = make_session_factory(engine)
    class_ids = [c.lower() for c in settings.class_names]
    load_lock = threading.Lock()

    @asynccontextmanager
    async def lifespan(app: FastAPI):
        Base.metadata.create_all(engine)
        yield
        engine.dispose()

    app = FastAPI(
        title="KawaAI Partner API",
        version=__version__,
        description=(
            "Coffee leaf disease analysis for partner platforms. "
            "Authenticate with `Authorization: Bearer <api key>`. "
            "See the developer portal at `/portal` for a walkthrough."
        ),
        lifespan=lifespan,
    )
    app.state.settings = settings
    app.state.classifier = classifier
    auth_limiter = SlidingWindowLimiter(settings.auth_attempts_per_window, settings.auth_window_seconds)

    if settings.origins_list:
        app.add_middleware(
            CORSMiddleware,
            allow_origins=settings.origins_list,
            allow_credentials=True,  # the portal uses a session cookie
            allow_methods=["GET", "POST", "OPTIONS"],
            allow_headers=["Authorization", "Content-Type", "X-Request-ID"],
            expose_headers=["X-Request-ID"],
        )

    # ---------- error envelope ----------

    def envelope(request: Request, status: int, code: str, message: str) -> JSONResponse:
        return JSONResponse(
            status_code=status,
            content={"error": {"code": code, "message": message, "request_id": request_id_of(request)}},
        )

    def request_id_of(request: Request) -> str:
        return getattr(request.state, "request_id", "")

    @app.middleware("http")
    async def add_request_id(request: Request, call_next):
        request.state.request_id = request.headers.get("X-Request-ID") or uuid.uuid4().hex
        response = await call_next(request)
        response.headers["X-Request-ID"] = request.state.request_id
        return response

    @app.exception_handler(ApiError)
    async def api_error_handler(request: Request, exc: ApiError):
        return envelope(request, exc.status, exc.code, exc.message)

    @app.exception_handler(RequestValidationError)
    async def validation_error(request: Request, exc: RequestValidationError):
        first = exc.errors()[0] if exc.errors() else {}
        loc = ".".join(str(p) for p in first.get("loc", []) if p != "body")
        return envelope(request, 422, "invalid_request", f"Invalid field '{loc}': {first.get('msg', 'invalid')}.")

    @app.exception_handler(Exception)
    async def unhandled(request: Request, exc: Exception):
        return envelope(request, 500, "internal_error", "Unexpected server error.")

    # ---------- dependencies ----------

    def get_session():
        session = SessionLocal()
        try:
            yield session
        finally:
            session.close()

    def get_client(
        authorization: str | None = Header(default=None),
        session: Session = Depends(get_session),
    ) -> ApiClient:
        if not authorization or not authorization.lower().startswith("bearer "):
            raise ApiError(401, "unauthenticated", "Missing 'Authorization: Bearer <api key>' header.")
        token = authorization[7:].strip()
        key = session.scalar(select(ApiKey).where(ApiKey.key_hash == hash_api_key(token)))
        if key is None or key.revoked_at is not None:
            raise ApiError(401, "invalid_api_key", "The API key is invalid or has been revoked.")
        client = session.get(ApiClient, key.client_id)
        if client is None or client.status != "active":
            raise ApiError(403, "client_suspended", "This API client is suspended.")
        key.last_used_at = datetime.now(timezone.utc)
        session.commit()
        return client

    def get_classifier() -> Classifier:
        if app.state.classifier is None:
            with load_lock:
                if app.state.classifier is None:
                    if not settings.model_path.exists():
                        raise ApiError(503, "model_unavailable", "The analysis model is not deployed.")
                    app.state.classifier = Classifier(settings.model_path, settings.class_names, settings.image_size)
        return app.state.classifier

    def check_rate_limit(session: Session, client: ApiClient) -> None:
        since = datetime.now(timezone.utc) - timedelta(hours=1)
        used = session.scalar(
            select(func.count(UsageEvent.id)).where(
                UsageEvent.client_id == client.id,
                UsageEvent.endpoint == "disease/analyze",
                UsageEvent.created_at >= since,
                UsageEvent.status_code == 201,
            )
        )
        if (used or 0) >= settings.rate_limit_per_hour:
            raise ApiError(429, "rate_limited", f"Limit of {settings.rate_limit_per_hour} analyses per hour reached.")

    def record_usage(session: Session, client: ApiClient, endpoint: str, status: int) -> None:
        session.add(UsageEvent(client_id=client.id, endpoint=endpoint, status_code=status))

    def to_out(row: Analysis, probabilities: dict[str, float]) -> AnalysisOut:
        return AnalysisOut(
            analysis_id=row.id,
            request_id=row.request_id,
            crop=row.crop,
            detected_condition=row.detected_condition,
            confidence=round(row.confidence, 4),
            confidence_band=row.confidence_band,
            recommendation_available=row.confidence_band != "INCONCLUSIVE",
            probabilities={k: round(v, 4) for k, v in probabilities.items()},
            model_version=row.model_version,
            timestamp=row.created_at,
        )

    # Probabilities are not stored per row; they are re-derived only for the creating call.
    # Later GETs return the stored top prediction with an empty probability map.

    # ---------- routes ----------

    @app.get("/portal", include_in_schema=False)
    def developer_portal():
        return FileResponse(STATIC_DIR / "portal.html", headers={"Cache-Control": "no-cache"})

    @app.get("/privacy", include_in_schema=False)
    def privacy_policy():
        return FileResponse(STATIC_DIR / "privacy.html")

    @app.get("/v1/health", tags=["system"])
    def health():
        return {
            "status": "ok",
            "version": __version__,
            "model_version": settings.model_version,
            "model_loaded": app.state.classifier is not None,
        }

    @app.get("/v1/diseases", tags=["reference"])
    def diseases(_: ApiClient = Depends(get_client)):
        return {
            "model_version": settings.model_version,
            "classes": [{"id": c, "training_name": n} for c, n in zip(class_ids, settings.class_names)],
        }

    @app.post("/v1/disease/analyze", tags=["analysis"], status_code=201, response_model=AnalysisOut)
    async def analyze(
        request: Request,
        file: UploadFile = File(..., description="Coffee leaf photo, JPEG or PNG, max 5 MB."),
        request_id: str = Form(..., min_length=1, max_length=64),
        crop: str = Form(default="coffee"),
        language: str = Form(default="en"),
        external_farmer_id: str | None = Form(default=None, max_length=64),
        external_plot_id: str | None = Form(default=None, max_length=64),
        client: ApiClient = Depends(get_client),
        session: Session = Depends(get_session),
    ):
        endpoint = "disease/analyze"
        try:
            if crop.lower() != "coffee":
                raise ApiError(422, "unsupported_crop", "Only 'coffee' is supported.")
            if language not in settings.allowed_languages:
                raise ApiError(422, "unsupported_language", f"Language must be one of {settings.allowed_languages}.")
            # Idempotency: a repeated request_id returns the original analysis.
            existing = session.scalar(
                select(Analysis).where(Analysis.client_id == client.id, Analysis.request_id == request_id)
            )
            if existing is not None:
                return to_out(existing, {})
            check_rate_limit(session, client)
            if file.content_type not in ALLOWED_IMAGE_TYPES:
                raise ApiError(415, "unsupported_media_type", "Upload a JPEG or PNG image.")
            data = await file.read(settings.max_upload_bytes + 1)
            if len(data) > settings.max_upload_bytes:
                raise ApiError(413, "image_too_large", "Image exceeds 5 MB.")
            classifier = get_classifier()
            try:
                prediction = classifier.predict(data)
            except InvalidImageError:
                raise ApiError(422, "invalid_image", "The file could not be read as an image.")
            band = confidence_band(prediction.confidence, settings.confidence_high, settings.confidence_low)
            row = Analysis(
                id="KWA-" + uuid.uuid4().hex[:8].upper(),
                client_id=client.id,
                request_id=request_id,
                external_farmer_id=external_farmer_id,
                external_plot_id=external_plot_id,
                crop="coffee",
                language=language,
                detected_condition=prediction.condition,
                confidence=prediction.confidence,
                confidence_band=band,
                model_version=settings.model_version,
            )
            session.add(row)
            record_usage(session, client, endpoint, 201)
            session.commit()
            return to_out(row, prediction.probabilities)
        except ApiError as err:
            session.rollback()
            record_usage(session, client, endpoint, err.status)
            session.commit()
            raise

    app_limiter = SlidingWindowLimiter(settings.app_rate_limit_per_hour, 3600)

    @app.post("/v1/app/analyze", tags=["app"])
    async def app_analyze(request: Request, file: UploadFile = File(..., description="Coffee leaf photo.")):
        """Mobile app route. Nothing is stored on the server; the photo is only classified."""
        if not settings.app_route_enabled or not settings.app_token:
            raise ApiError(503, "app_route_disabled", "The online analysis service is not available.")
        supplied = request.headers.get("x-app-token", "").encode()
        if not hmac.compare_digest(supplied, settings.app_token.encode()):
            raise ApiError(401, "unauthenticated", "Invalid app token.")
        ip = request.client.host if request.client else "unknown"
        if not app_limiter.hit(ip):
            raise ApiError(429, "rate_limited", "Too many analyses from this network. Try again later.")
        if file.content_type not in ALLOWED_IMAGE_TYPES:
            raise ApiError(415, "unsupported_media_type", "Upload a JPEG or PNG image.")
        data = await file.read(settings.max_upload_bytes + 1)
        if len(data) > settings.max_upload_bytes:
            raise ApiError(413, "image_too_large", "Image exceeds 5 MB.")
        try:
            prediction = get_classifier().predict(data)
        except InvalidImageError:
            raise ApiError(422, "invalid_image", "The file could not be read as an image.")
        return {
            "predicted_class": prediction.condition,
            "confidence": prediction.confidence,
            "confidence_band": confidence_band(prediction.confidence, settings.confidence_high, settings.confidence_low),
            "probabilities": prediction.probabilities,
            "model_version": settings.model_version,
        }

    @app.get("/v1/analysis/{analysis_id}", tags=["analysis"], response_model=AnalysisOut)
    def get_analysis(analysis_id: str, client: ApiClient = Depends(get_client), session: Session = Depends(get_session)):
        row = session.scalar(select(Analysis).where(Analysis.id == analysis_id, Analysis.client_id == client.id))
        if row is None:
            raise ApiError(404, "not_found", "No analysis with that id for this client.")
        return to_out(row, {})

    @app.post("/v1/feedback", tags=["learning"], status_code=201)
    def submit_feedback(
        body: FeedbackIn,
        client: ApiClient = Depends(get_client),
        session: Session = Depends(get_session),
    ):
        allowed = set(class_ids) | {"unsure"}
        if body.reported_condition not in allowed:
            raise ApiError(422, "invalid_condition", f"reported_condition must be one of {sorted(allowed)}.")
        analysis = session.scalar(
            select(Analysis).where(Analysis.id == body.analysis_id, Analysis.client_id == client.id)
        )
        if analysis is None:
            raise ApiError(404, "not_found", "No analysis with that id for this client.")
        fb = Feedback(
            analysis_id=analysis.id,
            client_id=client.id,
            reported_condition=body.reported_condition,
            consent_training=body.consent_training,
        )
        session.add(fb)
        session.commit()
        return {"feedback_id": fb.id, "status": "received"}

    @app.get("/v1/usage", tags=["billing"])
    def usage(client: ApiClient = Depends(get_client), session: Session = Depends(get_session)):
        since = datetime.now(timezone.utc) - timedelta(days=30)
        rows = session.execute(
            select(UsageEvent.endpoint, UsageEvent.status_code, func.count(UsageEvent.id))
            .where(UsageEvent.client_id == client.id, UsageEvent.created_at >= since)
            .group_by(UsageEvent.endpoint, UsageEvent.status_code)
        ).all()
        return {
            "window_days": 30,
            "calls": [{"endpoint": e, "status": s, "count": n} for e, s, n in rows],
        }

    # ---------- developer accounts (portal) ----------

    def get_developer(request: Request, session: Session = Depends(get_session)) -> DeveloperUser:
        token = request.cookies.get(SESSION_COOKIE)
        if not token:
            raise ApiError(401, "not_signed_in", "Sign in to the developer portal.")
        row = session.get(PortalSession, hash_api_key(token))
        if row is None or _as_utc(row.expires_at) <= datetime.now(timezone.utc):
            raise ApiError(401, "session_expired", "Your session has expired. Sign in again.")
        user = session.get(DeveloperUser, row.user_id)
        if user is None:
            raise ApiError(401, "not_signed_in", "Sign in to the developer portal.")
        return user

    def start_session(session: Session, user: DeveloperUser, response: Response) -> None:
        token, token_hash = new_session_token()
        session.add(
            PortalSession(
                token_hash=token_hash,
                user_id=user.id,
                expires_at=datetime.now(timezone.utc) + timedelta(hours=settings.session_hours),
            )
        )
        response.set_cookie(
            SESSION_COOKIE,
            token,
            max_age=settings.session_hours * 3600,
            httponly=True,
            samesite="lax",
            secure=settings.cookie_secure,
            path="/",
        )

    def account_summary(session: Session, user: DeveloperUser) -> dict:
        client = session.get(ApiClient, user.client_id)
        return {
            "email": user.email,
            "name": user.name,
            "organisation": client.organisation if client else "",
            "client_id": user.client_id,
        }

    def check_auth_limit(request: Request, email: str) -> None:
        ip = request.client.host if request.client else "unknown"
        if not auth_limiter.hit(f"{ip}|{email}"):
            raise ApiError(429, "rate_limited", "Too many attempts. Wait a few minutes and try again.")

    @app.post("/v1/portal/signup", tags=["portal"], status_code=201)
    def portal_signup(
        body: SignupIn,
        request: Request,
        response: Response,
        session: Session = Depends(get_session),
    ):
        email = body.email.strip().lower()
        check_auth_limit(request, email)
        if not EMAIL_RE.match(email):
            raise ApiError(422, "invalid_email", "Enter a valid email address.")
        if len(body.password) < settings.min_password_length:
            raise ApiError(
                422, "weak_password", f"Password must be at least {settings.min_password_length} characters."
            )
        if session.scalar(select(DeveloperUser).where(DeveloperUser.email == email)) is not None:
            raise ApiError(409, "email_taken", "An account with this email already exists.")
        client = ApiClient(name=body.organisation.strip(), organisation=body.organisation.strip())
        session.add(client)
        session.flush()
        user = DeveloperUser(
            email=email,
            password_hash=hash_password(body.password),
            name=body.name.strip(),
            client_id=client.id,
        )
        session.add(user)
        session.flush()
        start_session(session, user, response)
        session.commit()
        return account_summary(session, user)

    @app.post("/v1/portal/login", tags=["portal"])
    def portal_login(
        body: LoginIn,
        request: Request,
        response: Response,
        session: Session = Depends(get_session),
    ):
        email = body.email.strip().lower()
        check_auth_limit(request, email)
        user = session.scalar(select(DeveloperUser).where(DeveloperUser.email == email))
        if user is None or not verify_password(body.password, user.password_hash):
            raise ApiError(401, "invalid_credentials", "Email or password is incorrect.")
        start_session(session, user, response)
        session.commit()
        return account_summary(session, user)

    @app.post("/v1/portal/logout", tags=["portal"])
    def portal_logout(request: Request, response: Response, session: Session = Depends(get_session)):
        token = request.cookies.get(SESSION_COOKIE)
        if token:
            row = session.get(PortalSession, hash_api_key(token))
            if row is not None:
                session.delete(row)
                session.commit()
        response.delete_cookie(SESSION_COOKIE, path="/")
        return {"status": "signed_out"}

    @app.get("/v1/portal/me", tags=["portal"])
    def portal_me(user: DeveloperUser = Depends(get_developer), session: Session = Depends(get_session)):
        return account_summary(session, user)

    def key_view(key: ApiKey) -> dict:
        return {
            "id": key.id,
            "name": key.name,
            "prefix": key.key_prefix,
            "created_at": key.created_at,
            "last_used_at": key.last_used_at,
            "revoked_at": key.revoked_at,
            "status": "revoked" if key.revoked_at else "active",
        }

    @app.get("/v1/portal/keys", tags=["portal"])
    def list_keys(user: DeveloperUser = Depends(get_developer), session: Session = Depends(get_session)):
        keys = session.scalars(
            select(ApiKey).where(ApiKey.client_id == user.client_id).order_by(ApiKey.created_at.desc())
        ).all()
        return {"keys": [key_view(k) for k in keys]}

    @app.post("/v1/portal/keys", tags=["portal"], status_code=201)
    def create_key(
        body: KeyIn,
        user: DeveloperUser = Depends(get_developer),
        session: Session = Depends(get_session),
    ):
        active = session.scalar(
            select(func.count(ApiKey.id)).where(ApiKey.client_id == user.client_id, ApiKey.revoked_at.is_(None))
        )
        if (active or 0) >= settings.max_active_keys_per_client:
            raise ApiError(
                409,
                "key_limit",
                f"Your organisation can have at most {settings.max_active_keys_per_client} active keys. Revoke one first.",
            )
        plaintext, prefix, digest = generate_api_key()
        key = ApiKey(client_id=user.client_id, name=body.name.strip(), key_prefix=prefix, key_hash=digest)
        session.add(key)
        session.commit()
        view = key_view(key)
        view["api_key"] = plaintext
        view["note"] = "This key is shown once. Copy it now and store it securely."
        return view

    @app.get("/v1/portal/usage", tags=["portal"])
    def portal_usage(
        days: int = 30,
        user: DeveloperUser = Depends(get_developer),
        session: Session = Depends(get_session),
    ):
        days = max(1, min(days, 90))
        since = datetime.now(timezone.utc) - timedelta(days=days)
        events = session.execute(
            select(UsageEvent.endpoint, UsageEvent.status_code, UsageEvent.created_at).where(
                UsageEvent.client_id == user.client_id, UsageEvent.created_at >= since
            )
        ).all()
        by_endpoint: dict[str, dict[str, int]] = {}
        daily: dict[str, int] = {}
        ok = failed = 0
        for endpoint, status, created in events:
            bucket = by_endpoint.setdefault(endpoint, {"total": 0, "successful": 0, "failed": 0})
            bucket["total"] += 1
            if 200 <= status < 300:
                bucket["successful"] += 1
                ok += 1
            else:
                bucket["failed"] += 1
                failed += 1
            day = _as_utc(created).date().isoformat()
            daily[day] = daily.get(day, 0) + 1
        # Fill empty days so the chart has a bar for every day in the window.
        today = datetime.now(timezone.utc).date()
        series = []
        for offset in range(days - 1, -1, -1):
            d = (today - timedelta(days=offset)).isoformat()
            series.append({"date": d, "calls": daily.get(d, 0)})
        return {
            "window_days": days,
            "total_calls": ok + failed,
            "successful": ok,
            "failed": failed,
            "by_endpoint": [{"endpoint": e, **v} for e, v in sorted(by_endpoint.items())],
            "daily": series,
        }

    @app.post("/v1/portal/keys/{key_id}/revoke", tags=["portal"])
    def revoke_key(
        key_id: str,
        user: DeveloperUser = Depends(get_developer),
        session: Session = Depends(get_session),
    ):
        key = session.get(ApiKey, key_id)
        if key is None or key.client_id != user.client_id:
            raise ApiError(404, "not_found", "No key with that id in your organisation.")
        if key.revoked_at is None:
            key.revoked_at = datetime.now(timezone.utc)
            session.commit()
        return key_view(key)

    # ---------- mobile app online sync (tracks users/scans/events in DB) ----------

    def require_app_token(request: Request) -> None:
        if not settings.app_route_enabled or not settings.app_token:
            raise ApiError(503, "app_route_disabled", "The online service is not available.")
        supplied = request.headers.get("x-app-token", "").encode()
        if not hmac.compare_digest(supplied, settings.app_token.encode()):
            raise ApiError(401, "unauthenticated", "Invalid app token.")

    @app.post("/v1/app/users/upsert", tags=["app"])
    def app_upsert_user(body: AppUserIn, request: Request, session: Session = Depends(get_session)):
        require_app_token(request)
        row = session.get(AppUser, body.user_id)
        now = datetime.now(timezone.utc)
        if row is None:
            row = AppUser(id=body.user_id, phone=body.phone, full_name=body.full_name, district=body.district,
                          farm_size_acres=body.farm_size_acres, coffee_variety=body.coffee_variety,
                          language=body.language, created_at=now, updated_at=now, last_seen_at=now)
            session.add(row)
            session.flush()
            session.add(AppEvent(user_id=body.user_id, event_type="user_registered", payload={"phone": body.phone}))
        else:
            row.phone = body.phone or row.phone
            row.full_name = body.full_name or row.full_name
            row.district = body.district or row.district
            row.farm_size_acres = body.farm_size_acres or row.farm_size_acres
            row.coffee_variety = body.coffee_variety or row.coffee_variety
            row.language = body.language or row.language
            row.updated_at = now
            row.last_seen_at = now
        if body.credential is not None:
            row.credential_kind = body.credential.kind
            row.credential_salt = body.credential.salt
            row.credential_hash = body.credential.hash
        session.commit()
        return {"ok": True, "user_id": row.id}

    @app.post("/v1/app/login", tags=["app"])
    def app_login(body: AppLoginIn, request: Request, session: Session = Depends(get_session)):
        """Check a phone and PIN/password against the stored hash and return the account.

        Wrong number, unknown account and wrong secret all return the same 401,
        so the response does not reveal which phone numbers are registered.
        """
        require_app_token(request)
        phone = re.sub(r"\D", "", body.phone)
        row = session.scalars(
            select(AppUser)
            .where(AppUser.phone == phone, AppUser.credential_hash.is_not(None))
            .order_by(AppUser.updated_at.desc())
        ).first()
        if row is None or not row.credential_salt:
            raise HTTPException(status_code=401, detail="invalid_credentials")
        salt = base64.b64decode(row.credential_salt)
        expected = base64.b64decode(row.credential_hash or "")
        actual = hashlib.pbkdf2_hmac("sha256", body.secret.encode("utf-8"), salt, 120_000, dklen=32)
        if not hmac.compare_digest(expected, actual):
            raise HTTPException(status_code=401, detail="invalid_credentials")
        row.last_seen_at = datetime.now(timezone.utc)
        session.commit()
        return {
            "user_id": row.id,
            "phone": row.phone,
            "full_name": row.full_name,
            "district": row.district,
            "farm_size_acres": row.farm_size_acres,
            "coffee_variety": row.coffee_variety,
            "language": row.language,
        }

    @app.post("/v1/app/profile/upsert", tags=["app"])
    def app_upsert_profile(body: AppProfileIn, request: Request, session: Session = Depends(get_session)):
        require_app_token(request)
        user = session.get(AppUser, body.user_id)
        if user is None:
            user = AppUser(id=body.user_id, phone=body.phone, full_name=body.full_name, district=body.district,
                           farm_size_acres=body.farm_size_acres, coffee_variety=body.coffee_variety)
            session.add(user)
            session.flush()
        row = session.get(FarmProfileRow, body.user_id)
        now = datetime.now(timezone.utc)
        if row is None:
            row = FarmProfileRow(user_id=body.user_id, full_name=body.full_name, phone=body.phone, district=body.district,
                                 farm_size_acres=body.farm_size_acres, coffee_variety=body.coffee_variety,
                                 crop_stage=body.crop_stage, alerts_enabled=body.alerts_enabled, updated_at=now)
            session.add(row)
        else:
            row.full_name, row.phone, row.district = body.full_name, body.phone, body.district
            row.farm_size_acres, row.coffee_variety = body.farm_size_acres, body.coffee_variety
            row.crop_stage, row.alerts_enabled, row.updated_at = body.crop_stage, body.alerts_enabled, now
        user.full_name, user.phone, user.district = body.full_name, body.phone, body.district
        user.farm_size_acres, user.coffee_variety, user.updated_at = body.farm_size_acres, body.coffee_variety, now
        session.add(AppEvent(user_id=body.user_id, event_type="profile_updated", payload={"district": body.district}))
        session.commit()
        return {"ok": True}

    @app.get("/v1/app/outbreaks", tags=["app"])
    def app_outbreaks(district: str, request: Request, session: Session = Depends(get_session)):
        """Disease outbreak signal for a district over the last 14 days.

        Only counts non-healthy scans, and only reports a warning when at least
        OUTBREAK_MIN_FARMS different farms are involved, so one farm is never exposed.
        """
        require_app_token(request)
        name = district.strip()
        window_days = 14
        min_farms = 3
        since = datetime.now(timezone.utc) - timedelta(days=window_days)
        rows = session.execute(
            select(ScanRecord.predicted_class, ScanRecord.display_name, ScanRecord.user_id)
            .join(AppUser, AppUser.id == ScanRecord.user_id)
            .where(func.lower(AppUser.district) == name.lower())
            .where(ScanRecord.created_at >= since)
        ).all()
        sick = [r for r in rows if r.predicted_class.lower() != "healthy"]
        farms = {r.user_id for r in sick}
        if len(farms) < min_farms:
            return {"district": name, "window_days": window_days, "warning": False}
        tally_counts: dict[str, int] = {}
        for r in sick:
            label = r.display_name or r.predicted_class
            tally_counts[label] = tally_counts.get(label, 0) + 1
        top = max(tally_counts, key=tally_counts.get)
        return {
            "district": name,
            "window_days": window_days,
            "warning": True,
            "condition": top,
            "farms": len(farms),
            "cases": len(sick),
        }

    @app.post("/v1/app/scans", tags=["app"], status_code=201)
    def app_record_scan(body: AppScanIn, request: Request, session: Session = Depends(get_session)):
        require_app_token(request)
        if session.get(AppUser, body.user_id) is None:
            session.add(AppUser(id=body.user_id, phone=""))
            session.flush()
        existing = session.get(ScanRecord, body.id)
        if existing is not None:
            return {"ok": True, "id": existing.id, "deduped": True}
        row = ScanRecord(id=body.id, user_id=body.user_id, image_ref=body.image_ref,
                         predicted_class=body.predicted_class, display_name=body.display_name,
                         confidence=body.confidence, confidence_band=body.confidence_band,
                         explanation=body.explanation, top_k=body.top_k, symptoms=body.symptoms,
                         crop_stage=body.crop_stage, model_version=body.model_version,
                         status=body.status, source=body.source, created_at=body.created_at or datetime.now(timezone.utc))
        session.add(row)
        session.add(AppEvent(user_id=body.user_id, event_type="scan_recorded",
                             payload={"scan_id": body.id, "predicted_class": body.predicted_class,
                                      "confidence": body.confidence, "source": body.source}))
        session.commit()
        return {"ok": True, "id": row.id}

    @app.post("/v1/app/events", tags=["app"], status_code=201)
    def app_record_event(body: AppEventIn, request: Request, session: Session = Depends(get_session)):
        require_app_token(request)
        if body.user_id and session.get(AppUser, body.user_id) is None:
            session.add(AppUser(id=body.user_id, phone=""))
            session.flush()
        session.add(AppEvent(user_id=body.user_id, event_type=body.event_type, payload=body.payload))
        session.commit()
        return {"ok": True}

    # ---------- admin dashboard ----------

    def _admin_enabled() -> bool:
        return bool(settings.admin_password)

    def _admin_token() -> str:
        exp = int((datetime.now(timezone.utc) + timedelta(hours=settings.admin_session_hours)).timestamp())
        sig = hmac.new(settings.admin_password.encode(), str(exp).encode(), hashlib.sha256).hexdigest()
        return f"{exp}.{sig}"

    def get_admin(request: Request) -> None:
        if not _admin_enabled():
            raise ApiError(503, "admin_disabled", "The admin dashboard is not configured.")
        raw = request.cookies.get(ADMIN_COOKIE, "")
        parts = raw.split(".", 1)
        if len(parts) != 2:
            raise ApiError(401, "not_signed_in", "Sign in to the admin dashboard.")
        exp_s, sig = parts
        expected = hmac.new(settings.admin_password.encode(), exp_s.encode(), hashlib.sha256).hexdigest()
        if not hmac.compare_digest(sig, expected):
            raise ApiError(401, "not_signed_in", "Invalid admin session.")
        try:
            exp = int(exp_s)
        except ValueError:
            raise ApiError(401, "not_signed_in", "Invalid admin session.")
        if exp <= int(datetime.now(timezone.utc).timestamp()):
            raise ApiError(401, "session_expired", "Your admin session has expired. Sign in again.")

    @app.get("/admin", include_in_schema=False)
    def admin_page():
        return FileResponse(STATIC_DIR / "admin.html", headers={"Cache-Control": "no-cache"})

    @app.post("/v1/admin/login", tags=["admin"])
    def admin_login(body: AdminLoginIn, response: Response):
        if not _admin_enabled():
            raise ApiError(503, "admin_disabled", "The admin dashboard is not configured.")
        if not hmac.compare_digest(body.password, settings.admin_password):
            raise ApiError(401, "invalid_credentials", "Incorrect admin password.")
        response.set_cookie(
            ADMIN_COOKIE,
            _admin_token(),
            max_age=settings.admin_session_hours * 3600,
            httponly=True,
            samesite="lax",
            secure=settings.cookie_secure,
            path="/",
        )
        return {"ok": True}

    @app.post("/v1/admin/logout", tags=["admin"])
    def admin_logout(response: Response):
        response.delete_cookie(ADMIN_COOKIE, path="/")
        return {"ok": True}

    @app.get("/v1/admin/me", tags=["admin"])
    def admin_me(_: None = Depends(get_admin)):
        return {"ok": True}

    def _user_view(u: AppUser, profile: FarmProfileRow | None, scans: int, events: int) -> dict:
        return {
            "id": u.id,
            "phone": u.phone,
            "full_name": u.full_name,
            "district": u.district,
            "farm_size_acres": u.farm_size_acres,
            "coffee_variety": u.coffee_variety,
            "language": u.language,
            "created_at": u.created_at,
            "updated_at": u.updated_at,
            "last_seen_at": u.last_seen_at,
            "scan_count": scans,
            "event_count": events,
            "crop_stage": profile.crop_stage if profile else "",
            "alerts_enabled": profile.alerts_enabled if profile else True,
        }

    @app.get("/v1/admin/overview", tags=["admin"])
    def admin_overview(_: None = Depends(get_admin), session: Session = Depends(get_session)):
        users = session.scalars(select(AppUser)).all()
        profiles = session.scalars(select(FarmProfileRow)).all()
        scans = session.scalars(select(ScanRecord).order_by(ScanRecord.created_at.desc())).all()
        events = session.scalars(select(AppEvent).order_by(AppEvent.created_at.desc())).all()
        user_names = {u.id: u.full_name or u.phone for u in users}

        days = 30
        today = datetime.now(timezone.utc).date()
        startup = today - timedelta(days=days - 1)
        daily = [{"date": (startup + timedelta(days=i)).isoformat(), "registrations": 0, "scans": 0, "events": 0}
                 for i in range(days)]
        idx = {d["date"]: d for d in daily}

        def bucket(dt: datetime) -> str:
            day = _as_utc(dt).date()
            return day.isoformat() if day >= startup and day <= today else ""

        for u in users:
            key = bucket(u.created_at)
            if key:
                idx[key]["registrations"] += 1
        for s in scans:
            key = bucket(s.created_at)
            if key:
                idx[key]["scans"] += 1
        for e in events:
            key = bucket(e.created_at)
            if key:
                idx[key]["events"] += 1

        def tally(rows, key_fn):
            counts: dict[str, int] = {}
            for r in rows:
                k = key_fn(r) or "Unknown"
                counts[k] = counts.get(k, 0) + 1
            return [{"name": k, "count": v} for k, v in sorted(counts.items(), key=lambda kv: -kv[1])]

        return {
            "totals": {
                "users": len(users),
                "farm_profiles": len(profiles),
                "scans": len(scans),
                "events": len(events),
                "districts": len({u.district for u in users if u.district}),
                "consents": sum(1 for e in events if e.event_type == "online_consent"),
                "avg_confidence": round(sum(s.confidence for s in scans) / len(scans), 4) if scans else 0.0,
            },
            "daily": daily,
            "by_district": tally(users, lambda u: u.district),
            "by_condition": tally(scans, lambda s: s.display_name or s.predicted_class),
            "by_confidence_band": tally(scans, lambda s: s.confidence_band),
            "by_event_type": tally(events, lambda e: e.event_type),
            "recent_scans": [
                {
                    "id": s.id, "user_id": s.user_id,
                    "user_name": user_names.get(s.user_id, s.user_id),
                    "predicted_class": s.predicted_class,
                    "display_name": s.display_name,
                    "confidence": round(s.confidence, 4),
                    "confidence_band": s.confidence_band,
                    "source": s.source, "created_at": s.created_at,
                }
                for s in scans[:12]
            ],
            "recent_events": [
                {
                    "id": e.id, "user_id": e.user_id,
                    "user_name": user_names.get(e.user_id or "", "") if e.user_id else "",
                    "event_type": e.event_type, "payload": e.payload, "created_at": e.created_at,
                }
                for e in events[:15]
            ],
        }

    @app.get("/v1/admin/users", tags=["admin"])
    def admin_users(
        q: str = "",
        district: str = "",
        limit: int = 100,
        offset: int = 0,
        _: None = Depends(get_admin),
        session: Session = Depends(get_session),
    ):
        users = session.scalars(select(AppUser).order_by(AppUser.created_at.desc())).all()
        profiles = {p.user_id: p for p in session.scalars(select(FarmProfileRow)).all()}
        scan_counts: dict[str, int] = {}
        for uid, n in session.execute(select(ScanRecord.user_id, func.count(ScanRecord.id)).group_by(ScanRecord.user_id)).all():
            scan_counts[uid] = n
        event_counts: dict[str, int] = {}
        for uid, n in session.execute(select(AppEvent.user_id, func.count(AppEvent.id)).group_by(AppEvent.user_id)).all():
            if uid:
                event_counts[uid] = n
        term = q.strip().lower()
        rows = [
            _user_view(u, profiles.get(u.id), scan_counts.get(u.id, 0), event_counts.get(u.id, 0))
            for u in users
        ]
        if term:
            rows = [r for r in rows if term in (r["full_name"] or "").lower() or term in r["phone"].lower()
                    or term in r["district"].lower() or term in r["id"].lower()]
        if district.strip():
            rows = [r for r in rows if r["district"].lower() == district.strip().lower()]
        return {"total": len(rows), "users": rows[offset:offset + max(1, min(limit, 500))]}

    @app.get("/v1/admin/users/{user_id}", tags=["admin"])
    def admin_user_detail(user_id: str, _: None = Depends(get_admin), session: Session = Depends(get_session)):
        u = session.get(AppUser, user_id)
        if u is None:
            raise ApiError(404, "not_found", "No user with that id.")
        profile = session.get(FarmProfileRow, user_id)
        scans = session.scalars(
            select(ScanRecord).where(ScanRecord.user_id == user_id).order_by(ScanRecord.created_at.desc())
        ).all()
        events = session.scalars(
            select(AppEvent).where(AppEvent.user_id == user_id).order_by(AppEvent.created_at.desc())
        ).all()
        return {
            "user": _user_view(u, profile, len(scans), len(events)),
            "scans": [
                {
                    "id": s.id, "predicted_class": s.predicted_class, "display_name": s.display_name,
                    "confidence": round(s.confidence, 4), "confidence_band": s.confidence_band,
                    "explanation": s.explanation, "symptoms": s.symptoms, "top_k": s.top_k,
                    "crop_stage": s.crop_stage, "model_version": s.model_version,
                    "status": s.status, "source": s.source, "created_at": s.created_at,
                }
                for s in scans
            ],
            "events": [
                {"id": e.id, "event_type": e.event_type, "payload": e.payload, "created_at": e.created_at}
                for e in events
            ],
        }

    @app.delete("/v1/admin/users/{user_id}", tags=["admin"])
    def admin_delete_user(user_id: str, _: None = Depends(get_admin), session: Session = Depends(get_session)):
        u = session.get(AppUser, user_id)
        if u is None:
            raise ApiError(404, "not_found", "No user with that id.")
        for e in session.scalars(select(AppEvent).where(AppEvent.user_id == user_id)).all():
            session.delete(e)
        for s in session.scalars(select(ScanRecord).where(ScanRecord.user_id == user_id)).all():
            session.delete(s)
        profile = session.get(FarmProfileRow, user_id)
        if profile is not None:
            session.delete(profile)
        session.delete(u)
        session.commit()
        return {"ok": True, "deleted_user_id": user_id}

    @app.get("/v1/admin/scans", tags=["admin"])
    def admin_scans(_: None = Depends(get_admin), session: Session = Depends(get_session)):
        scans = session.scalars(select(ScanRecord).order_by(ScanRecord.created_at.desc())).all()
        names = {u.id: u.full_name or u.phone for u in session.scalars(select(AppUser)).all()}
        return {"scans": [
            {
                "id": s.id, "user_id": s.user_id, "user_name": names.get(s.user_id, s.user_id),
                "predicted_class": s.predicted_class, "display_name": s.display_name,
                "confidence": round(s.confidence, 4), "confidence_band": s.confidence_band,
                "explanation": s.explanation, "symptoms": s.symptoms, "top_k": s.top_k,
                "crop_stage": s.crop_stage, "model_version": s.model_version,
                "status": s.status, "source": s.source, "created_at": s.created_at,
            }
            for s in scans
        ]}

    @app.get("/v1/admin/events", tags=["admin"])
    def admin_events(_: None = Depends(get_admin), session: Session = Depends(get_session)):
        events = session.scalars(select(AppEvent).order_by(AppEvent.created_at.desc())).all()
        names = {u.id: u.full_name or u.phone for u in session.scalars(select(AppUser)).all()}
        return {"events": [
            {"id": e.id, "user_id": e.user_id, "user_name": names.get(e.user_id or "", "") if e.user_id else "",
             "event_type": e.event_type, "payload": e.payload, "created_at": e.created_at}
            for e in events
        ]}

    @app.get("/v1/admin/export/users.csv", tags=["admin"])
    def admin_export_users(_: None = Depends(get_admin), session: Session = Depends(get_session)):
        users = session.scalars(select(AppUser).order_by(AppUser.created_at.desc())).all()
        profiles = {p.user_id: p for p in session.scalars(select(FarmProfileRow)).all()}
        buf = io.StringIO()
        cols = ["id", "full_name", "phone", "district", "farm_size_acres", "coffee_variety",
                "crop_stage", "language", "alerts_enabled", "created_at", "last_seen_at"]
        writer = csv.DictWriter(buf, fieldnames=cols)
        writer.writeheader()
        for u in users:
            p = profiles.get(u.id)
            writer.writerow({
                "id": u.id, "full_name": u.full_name, "phone": u.phone, "district": u.district,
                "farm_size_acres": u.farm_size_acres, "coffee_variety": u.coffee_variety,
                "crop_stage": p.crop_stage if p else "", "language": u.language,
                "alerts_enabled": p.alerts_enabled if p else "",
                "created_at": u.created_at.isoformat() if u.created_at else "",
                "last_seen_at": u.last_seen_at.isoformat() if u.last_seen_at else "",
            })
        return StreamingResponse(
            iter([buf.getvalue()]),
            media_type="text/csv",
            headers={"Content-Disposition": 'attachment; filename="kawaai-users.csv"'},
        )

    return app


app = create_app()
