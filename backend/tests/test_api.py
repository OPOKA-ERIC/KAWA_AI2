from __future__ import annotations

import io
from datetime import datetime, timedelta, timezone
from pathlib import Path

import pytest
from fastapi.testclient import TestClient
from PIL import Image
from sqlalchemy import select

from app.config import DEFAULT_CLASS_NAMES, Settings
from app.db import Analysis, ApiClient, ApiKey, Base, UsageEvent, make_engine, make_session_factory
from app.inference import InvalidImageError, Prediction
from app.main import create_app
from app.security import generate_api_key


def png_bytes(color=(40, 120, 40)) -> bytes:
    buf = io.BytesIO()
    Image.new("RGB", (64, 64), color).save(buf, format="PNG")
    return buf.getvalue()


class StubClassifier:
    """Stands in for the Keras model. Validates the image, returns a fixed prediction."""

    def __init__(self, condition="coffee_leaf_rust", confidence=0.94):
        self.condition = condition
        self.confidence = confidence
        self.class_names = DEFAULT_CLASS_NAMES

    def predict(self, image_bytes: bytes) -> Prediction:
        try:
            Image.open(io.BytesIO(image_bytes)).convert("RGB")
        except Exception as exc:
            raise InvalidImageError("bad image") from exc
        others = (1.0 - self.confidence) / 4
        probs = {c.lower(): others for c in DEFAULT_CLASS_NAMES}
        probs[self.condition] = self.confidence
        return Prediction(condition=self.condition, confidence=self.confidence, probabilities=probs)


@pytest.fixture
def settings(tmp_path: Path) -> Settings:
    return Settings(
        database_url=f"sqlite:///{tmp_path / 'test.db'}",
        model_path=tmp_path / "missing.keras",
        rate_limit_per_hour=30,
    )


def make_client_with_key(settings: Settings, name: str) -> tuple[str, str]:
    engine = make_engine(settings.database_url)
    Base.metadata.create_all(engine)
    Session = make_session_factory(engine)
    with Session() as s:
        client = ApiClient(name=name, organisation=f"{name} Org")
        s.add(client)
        s.flush()
        plaintext, prefix, digest = generate_api_key()
        s.add(ApiKey(client_id=client.id, key_prefix=prefix, key_hash=digest))
        s.commit()
        cid = client.id
    engine.dispose()
    return cid, plaintext


@pytest.fixture
def api(settings):
    app = create_app(settings=settings, classifier=StubClassifier())
    with TestClient(app) as c:
        yield c


def auth(key: str) -> dict:
    return {"Authorization": f"Bearer {key}"}


def analyze(c, key, request_id="REQ-1", **extra):
    data = {"request_id": request_id, "language": "en", **extra}
    return c.post(
        "/v1/disease/analyze",
        headers=auth(key),
        data=data,
        files={"file": ("leaf.png", png_bytes(), "image/png")},
    )


def test_health_is_public(api):
    r = api.get("/v1/health")
    assert r.status_code == 200
    assert r.json()["status"] == "ok"
    assert r.headers["X-Request-ID"]


def test_portal_is_served(api):
    r = api.get("/portal")
    assert r.status_code == 200
    assert "KawaAI Developer Portal" in r.text


def test_protected_routes_require_key(api):
    assert api.get("/v1/diseases").status_code == 401
    r = api.get("/v1/diseases")
    assert r.json()["error"]["code"] == "unauthenticated"
    assert r.json()["error"]["request_id"]


def test_invalid_key_rejected(api, settings):
    make_client_with_key(settings, "Partner")
    r = api.get("/v1/diseases", headers=auth("kwa_live_wrong"))
    assert r.status_code == 401
    assert r.json()["error"]["code"] == "invalid_api_key"


def test_diseases_lists_classes(api, settings):
    _, key = make_client_with_key(settings, "Partner")
    body = api.get("/v1/diseases", headers=auth(key)).json()
    ids = [c["id"] for c in body["classes"]]
    assert ids == ["healthy", "coffee_leaf_rust", "phoma", "cercospora", "leaf_miner"]


def test_analyze_returns_result_and_band(api, settings):
    _, key = make_client_with_key(settings, "Partner")
    r = analyze(api, key, external_farmer_id="F001", external_plot_id="P005")
    assert r.status_code == 201
    body = r.json()
    assert body["analysis_id"].startswith("KWA-")
    assert body["detected_condition"] == "coffee_leaf_rust"
    assert body["confidence_band"] == "HIGH"
    assert body["recommendation_available"] is True
    assert body["request_id"] == "REQ-1"


def test_analyze_is_idempotent_per_request_id(api, settings):
    _, key = make_client_with_key(settings, "Partner")
    first = analyze(api, key, request_id="SAME").json()
    second = analyze(api, key, request_id="SAME").json()
    assert first["analysis_id"] == second["analysis_id"]


def test_low_confidence_is_inconclusive(settings):
    app = create_app(settings=settings, classifier=StubClassifier(confidence=0.4))
    with TestClient(app) as c:
        _, key = make_client_with_key(settings, "Partner")
        body = analyze(c, key, request_id="LOW").json()
        assert body["confidence_band"] == "INCONCLUSIVE"
        assert body["recommendation_available"] is False


def test_wrong_media_type_rejected(api, settings):
    _, key = make_client_with_key(settings, "Partner")
    r = api.post(
        "/v1/disease/analyze",
        headers=auth(key),
        data={"request_id": "X1"},
        files={"file": ("leaf.gif", b"GIF89a", "image/gif")},
    )
    assert r.status_code == 415
    assert r.json()["error"]["code"] == "unsupported_media_type"


def test_corrupt_image_rejected(api, settings):
    _, key = make_client_with_key(settings, "Partner")
    r = api.post(
        "/v1/disease/analyze",
        headers=auth(key),
        data={"request_id": "X2"},
        files={"file": ("leaf.jpg", b"not really a jpeg", "image/jpeg")},
    )
    assert r.status_code == 422
    assert r.json()["error"]["code"] == "invalid_image"


def test_oversized_image_rejected(settings):
    small = settings.model_copy(update={"max_upload_bytes": 100})
    app = create_app(settings=small, classifier=StubClassifier())
    with TestClient(app) as c:
        _, key = make_client_with_key(small, "Partner")
        r = analyze(c, key, request_id="BIG")
        assert r.status_code == 413


def test_unsupported_crop_rejected(api, settings):
    _, key = make_client_with_key(settings, "Partner")
    r = analyze(api, key, request_id="CROP", crop="maize")
    assert r.status_code == 422
    assert r.json()["error"]["code"] == "unsupported_crop"


def test_rate_limit_enforced(settings):
    limited = settings.model_copy(update={"rate_limit_per_hour": 2})
    app = create_app(settings=limited, classifier=StubClassifier())
    with TestClient(app) as c:
        _, key = make_client_with_key(limited, "Partner")
        assert analyze(c, key, request_id="R1").status_code == 201
        assert analyze(c, key, request_id="R2").status_code == 201
        r = analyze(c, key, request_id="R3")
        assert r.status_code == 429
        assert r.json()["error"]["code"] == "rate_limited"


def test_clients_cannot_read_each_others_analyses(api, settings):
    _, key_a = make_client_with_key(settings, "A")
    _, key_b = make_client_with_key(settings, "B")
    analysis_id = analyze(api, key_a, request_id="PRIV").json()["analysis_id"]
    assert api.get(f"/v1/analysis/{analysis_id}", headers=auth(key_a)).status_code == 200
    r = api.get(f"/v1/analysis/{analysis_id}", headers=auth(key_b))
    assert r.status_code == 404


def test_feedback_accepted_and_validated(api, settings):
    _, key = make_client_with_key(settings, "Partner")
    analysis_id = analyze(api, key, request_id="FB").json()["analysis_id"]
    ok = api.post(
        "/v1/feedback",
        headers=auth(key),
        json={"analysis_id": analysis_id, "reported_condition": "phoma", "consent_training": True},
    )
    assert ok.status_code == 201
    bad = api.post(
        "/v1/feedback",
        headers=auth(key),
        json={"analysis_id": analysis_id, "reported_condition": "not_a_disease"},
    )
    assert bad.status_code == 422
    assert bad.json()["error"]["code"] == "invalid_condition"


def test_feedback_stores_consent_flag(api, settings):
    cid, key = make_client_with_key(settings, "Partner")
    analysis_id = analyze(api, key, request_id="CONSENT").json()["analysis_id"]
    api.post(
        "/v1/feedback",
        headers=auth(key),
        json={"analysis_id": analysis_id, "reported_condition": "unsure", "consent_training": False},
    )
    from app.db import Feedback

    engine = make_engine(settings.database_url)
    with make_session_factory(engine)() as s:
        fb = s.scalar(select(Feedback).where(Feedback.analysis_id == analysis_id))
        assert fb is not None
        assert fb.consent_training is False
        assert fb.verified is False  # nothing trains on unverified feedback
    engine.dispose()


def test_usage_counts_calls(api, settings):
    _, key = make_client_with_key(settings, "Partner")
    analyze(api, key, request_id="U1")
    analyze(api, key, request_id="U2")
    body = api.get("/v1/usage", headers=auth(key)).json()
    counts = {(c["endpoint"], c["status"]): c["count"] for c in body["calls"]}
    assert counts[("disease/analyze", 201)] == 2


def test_revoked_key_stops_working(api, settings):
    cid, key = make_client_with_key(settings, "Partner")
    assert api.get("/v1/diseases", headers=auth(key)).status_code == 200
    engine = make_engine(settings.database_url)
    with make_session_factory(engine)() as s:
        for k in s.scalars(select(ApiKey).where(ApiKey.client_id == cid)):
            k.revoked_at = datetime.now(timezone.utc)
        s.commit()
    engine.dispose()
    assert api.get("/v1/diseases", headers=auth(key)).status_code == 401


def test_suspended_client_blocked(api, settings):
    cid, key = make_client_with_key(settings, "Partner")
    engine = make_engine(settings.database_url)
    with make_session_factory(engine)() as s:
        s.get(ApiClient, cid).status = "suspended"
        s.commit()
    engine.dispose()
    r = api.get("/v1/diseases", headers=auth(key))
    assert r.status_code == 403
    assert r.json()["error"]["code"] == "client_suspended"


def test_model_missing_returns_503(api, settings):
    app = create_app(settings=settings)  # no injected classifier, model file absent
    with TestClient(app) as c:
        _, key = make_client_with_key(settings, "Partner")
        r = analyze(c, key, request_id="NOMODEL")
        assert r.status_code == 503
        assert r.json()["error"]["code"] == "model_unavailable"


REAL_MODEL = Path(__file__).resolve().parents[2] / "models" / "student_best.keras"
MANIFEST = Path("/home/erick/DATASETS/COMBINED_DATASETS/KAWAAI_MASTER/manifest.csv")


@pytest.mark.skipif(not REAL_MODEL.exists(), reason="student_best.keras not present")
def test_real_model_end_to_end(tmp_path):
    import csv

    settings = Settings(database_url=f"sqlite:///{tmp_path / 'real.db'}", model_path=REAL_MODEL)
    app = create_app(settings=settings)
    image_path = None
    if MANIFEST.exists():
        with MANIFEST.open() as f:
            for row in csv.DictReader(f):
                if row["split"] == "test":
                    image_path = Path(row["path"])
                    break
    if image_path is None or not image_path.exists():
        pytest.skip("no test image available")
    with TestClient(app) as c:
        _, key = make_client_with_key(settings, "Partner")
        with image_path.open("rb") as img:
            r = c.post(
                "/v1/disease/analyze",
                headers=auth(key),
                data={"request_id": "REAL-1"},
                files={"file": (image_path.name, img, "image/jpeg")},
            )
        assert r.status_code == 201, r.text
        body = r.json()
        assert body["detected_condition"] in {c.lower() for c in DEFAULT_CLASS_NAMES}
        assert 0.0 <= body["confidence"] <= 1.0
        assert set(body["probabilities"]) == {c.lower() for c in DEFAULT_CLASS_NAMES}
