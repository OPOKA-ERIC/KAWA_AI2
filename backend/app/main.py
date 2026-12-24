from __future__ import annotations

import threading
import uuid
from contextlib import asynccontextmanager
from datetime import datetime, timedelta, timezone
from pathlib import Path
from typing import Literal

from fastapi import Depends, FastAPI, File, Form, Header, Request, UploadFile
from fastapi.exceptions import RequestValidationError
from fastapi.responses import FileResponse, JSONResponse
from pydantic import BaseModel, Field
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app import __version__
from app.config import Settings, get_settings
from app.db import Analysis, ApiClient, ApiKey, Base, Feedback, UsageEvent, make_engine, make_session_factory
from app.inference import Classifier, InvalidImageError, confidence_band
from app.security import hash_api_key

STATIC_DIR = Path(__file__).parent / "static"
ALLOWED_IMAGE_TYPES = {"image/jpeg", "image/png"}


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


class FeedbackIn(BaseModel):
    analysis_id: str
    reported_condition: str = Field(description="One of the disease ids from GET /v1/diseases, or 'unsure'.")
    consent_training: bool = Field(
        default=False,
        description="True only if the farmer agreed to their image being used to improve KawaAI.",
    )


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
        return FileResponse(STATIC_DIR / "portal.html")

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

    return app


app = create_app()
