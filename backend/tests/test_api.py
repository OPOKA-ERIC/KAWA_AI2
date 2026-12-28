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


REAL_MODEL = Path(__file__).resolve().parents[2] / "models" / "KawaModel.keras"
MANIFEST = Path("/home/erick/DATASETS/COMBINED_DATASETS/KAWAAI_MASTER/manifest.csv")


@pytest.mark.skipif(not REAL_MODEL.exists(), reason="KawaModel.keras not present")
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


# ---------- developer accounts and named keys ----------

PASSWORD = "correct horse battery"


def signup(c, email="dev@partner.test", org="Partner Ltd"):
    return c.post(
        "/v1/portal/signup",
        json={"name": "Dev One", "organisation": org, "email": email, "password": PASSWORD},
    )


def create_key(c, name):
    return c.post("/v1/portal/keys", json={"name": name})


def test_signup_signs_in_and_creates_organisation(api):
    r = signup(api)
    assert r.status_code == 201
    assert r.json()["organisation"] == "Partner Ltd"
    assert "kawa_session" in r.cookies
    me = api.get("/v1/portal/me")
    assert me.status_code == 200
    assert me.json()["email"] == "dev@partner.test"


def test_portal_routes_require_sign_in(api):
    assert api.get("/v1/portal/me").status_code == 401
    assert api.get("/v1/portal/keys").json()["error"]["code"] == "not_signed_in"


def test_signup_validation_and_duplicates(api):
    assert signup(api, email="not-an-email").status_code == 422
    short = api.post(
        "/v1/portal/signup",
        json={"name": "A", "organisation": "O", "email": "a@b.test", "password": "short"},
    )
    assert short.status_code == 422
    assert signup(api, email="dup@partner.test").status_code == 201
    other = TestClient(api.app)
    dup = signup(other, email="DUP@partner.test")
    assert dup.status_code == 409
    assert dup.json()["error"]["code"] == "email_taken"


def test_login_checks_password(api):
    signup(api, email="login@partner.test")
    api.post("/v1/portal/logout")
    bad = api.post("/v1/portal/login", json={"email": "login@partner.test", "password": "wrong-password"})
    assert bad.status_code == 401
    assert bad.json()["error"]["code"] == "invalid_credentials"
    good = api.post("/v1/portal/login", json={"email": "login@partner.test", "password": PASSWORD})
    assert good.status_code == 200
    assert api.get("/v1/portal/me").status_code == 200


def test_logout_ends_session(api):
    signup(api, email="out@partner.test")
    assert api.post("/v1/portal/logout").status_code == 200
    assert api.get("/v1/portal/me").status_code == 401


def test_named_keys_are_created_listed_and_work(api):
    signup(api, email="keys@partner.test")
    system = create_key(api, "Platform A production").json()
    person = create_key(api, "Agronomist - Gulu").json()
    assert system["api_key"].startswith("kwa_live_")
    assert person["api_key"] != system["api_key"]

    listing = api.get("/v1/portal/keys").json()["keys"]
    names = {k["name"] for k in listing}
    assert names == {"Platform A production", "Agronomist - Gulu"}
    assert all("api_key" not in k for k in listing)  # secrets are never listed again

    for issued in (system, person):
        r = api.get("/v1/diseases", headers=auth(issued["api_key"]))
        assert r.status_code == 200


def test_revoking_one_key_leaves_others_working(api):
    signup(api, email="revoke@partner.test")
    a = create_key(api, "System A").json()
    b = create_key(api, "System B").json()
    assert api.post(f"/v1/portal/keys/{a['id']}/revoke").status_code == 200
    assert api.get("/v1/diseases", headers=auth(a["api_key"])).status_code == 401
    assert api.get("/v1/diseases", headers=auth(b["api_key"])).status_code == 200
    statuses = {k["name"]: k["status"] for k in api.get("/v1/portal/keys").json()["keys"]}
    assert statuses == {"System A": "revoked", "System B": "active"}


def test_accounts_cannot_see_or_revoke_each_others_keys(api):
    signup(api, email="owner@partner.test", org="Owner Org")
    owner_key = create_key(api, "Owner system").json()
    other = TestClient(api.app)
    signup(other, email="other@partner.test", org="Other Org")
    assert other.get("/v1/portal/keys").json()["keys"] == []
    r = other.post(f"/v1/portal/keys/{owner_key['id']}/revoke")
    assert r.status_code == 404
    assert api.get("/v1/diseases", headers=auth(owner_key["api_key"])).status_code == 200


def test_key_limit_per_organisation(settings):
    limited = settings.model_copy(update={"max_active_keys_per_client": 2})
    app = create_app(settings=limited, classifier=StubClassifier())
    with TestClient(app) as c:
        signup(c, email="limit@partner.test")
        assert create_key(c, "one").status_code == 201
        assert create_key(c, "two").status_code == 201
        r = create_key(c, "three")
        assert r.status_code == 409
        assert r.json()["error"]["code"] == "key_limit"


def test_login_attempts_are_rate_limited(settings):
    limited = settings.model_copy(update={"auth_attempts_per_window": 4})  # sign-up counts too
    app = create_app(settings=limited, classifier=StubClassifier())
    with TestClient(app) as c:
        signup(c, email="brute@partner.test")
        codes = [
            c.post("/v1/portal/login", json={"email": "brute@partner.test", "password": "wrong-password"}).status_code
            for _ in range(4)
        ]
        assert codes[:3] == [401, 401, 401]
        assert codes[3] == 429


def test_cors_only_for_configured_origins(settings):
    configured = settings.model_copy(update={"allowed_origins": "https://portal.partner.example"})
    app = create_app(settings=configured, classifier=StubClassifier())
    with TestClient(app) as c:
        ok = c.options(
            "/v1/health",
            headers={"Origin": "https://portal.partner.example", "Access-Control-Request-Method": "GET"},
        )
        assert ok.headers.get("access-control-allow-origin") == "https://portal.partner.example"
        other = c.options(
            "/v1/health",
            headers={"Origin": "https://evil.example", "Access-Control-Request-Method": "GET"},
        )
        assert "access-control-allow-origin" not in other.headers


def test_portal_usage_counts_calls_made_with_keys(api):
    signup(api, email="usage@partner.test")
    key = create_key(api, "Usage system").json()["api_key"]
    analyze(api, key, request_id="PU-1")
    analyze(api, key, request_id="PU-2")
    body = api.get("/v1/portal/usage").json()
    assert body["window_days"] == 30
    assert body["total_calls"] == 2
    assert body["successful"] == 2
    assert body["failed"] == 0
    assert body["by_endpoint"][0]["endpoint"] == "disease/analyze"
    assert len(body["daily"]) == 30
    assert body["daily"][-1]["calls"] == 2


def test_last_used_is_recorded_when_a_key_is_used(api):
    signup(api, email="lastused@partner.test")
    issued = create_key(api, "Tracked system").json()
    assert api.get("/v1/portal/keys").json()["keys"][0]["last_used_at"] is None
    api.get("/v1/diseases", headers=auth(issued["api_key"]))
    assert api.get("/v1/portal/keys").json()["keys"][0]["last_used_at"] is not None


def test_portal_page_is_not_cached(api):
    r = api.get("/portal")
    assert r.headers["cache-control"] == "no-cache"
    assert "Developer Portal" in r.text and "__BASE__" in r.text


# ---------- App route (mobile app calls the model without a partner key) ----------

APP_TOKEN = "test-app-token-123456"


def app_settings(tmp_path: Path, **overrides) -> Settings:
    base = dict(
        database_url=f"sqlite:///{tmp_path / 'app.db'}",
        model_path=tmp_path / "missing.keras",
        app_route_enabled=True,
        app_token=APP_TOKEN,
        app_rate_limit_per_hour=100,
    )
    base.update(overrides)
    return Settings(**base)


def app_post(c, token: str | None = APP_TOKEN, content_type: str = "image/png", data: bytes | None = None):
    headers = {"X-App-Token": token} if token is not None else {}
    return c.post(
        "/v1/app/analyze",
        headers=headers,
        files={"file": ("leaf.png", data if data is not None else png_bytes(), content_type)},
    )


def test_app_route_is_off_by_default(tmp_path):
    app = create_app(settings=Settings(database_url=f"sqlite:///{tmp_path / 'x.db'}", model_path=tmp_path / "m.keras"),
                     classifier=StubClassifier())
    with TestClient(app) as c:
        assert app_post(c).status_code == 503


def test_app_route_rejects_wrong_or_missing_token(tmp_path):
    app = create_app(settings=app_settings(tmp_path), classifier=StubClassifier())
    with TestClient(app) as c:
        assert app_post(c, token="wrong").status_code == 401
        assert app_post(c, token=None).status_code == 401


def test_app_route_classifies_without_a_partner_key(tmp_path):
    app = create_app(settings=app_settings(tmp_path), classifier=StubClassifier())
    with TestClient(app) as c:
        r = app_post(c)
        assert r.status_code == 200, r.text
        body = r.json()
        assert set(body) == {"predicted_class", "confidence", "confidence_band", "probabilities", "model_version"}
        assert body["model_version"] == "kawamodel-2026.12"


def test_app_route_rejects_non_images(tmp_path):
    app = create_app(settings=app_settings(tmp_path), classifier=StubClassifier())
    with TestClient(app) as c:
        assert app_post(c, content_type="text/plain", data=b"hello").status_code == 415


def test_app_route_rate_limits_by_ip(tmp_path):
    app = create_app(settings=app_settings(tmp_path, app_rate_limit_per_hour=2), classifier=StubClassifier())
    with TestClient(app) as c:
        assert app_post(c).status_code == 200
        assert app_post(c).status_code == 200
        assert app_post(c).status_code == 429


def test_app_route_stores_nothing(tmp_path):
    settings = app_settings(tmp_path)
    app = create_app(settings=settings, classifier=StubClassifier())
    with TestClient(app) as c:
        assert app_post(c).status_code == 200
    engine = make_engine(settings.database_url)
    Base.metadata.create_all(engine)
    with make_session_factory(engine)() as s:
        from sqlalchemy import func, select
        assert s.scalar(select(func.count()).select_from(Analysis)) == 0
    engine.dispose()
