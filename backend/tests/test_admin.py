from __future__ import annotations

from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app
from test_api import StubClassifier


@pytest.fixture
def admin_client(tmp_path: Path):
    settings = Settings(
        database_url=f"sqlite:///{tmp_path / 'admin.db'}",
        model_path=tmp_path / "missing.keras",
        admin_password="s3cret-admin-pass",
    )
    app = create_app(settings=settings, classifier=StubClassifier())
    with TestClient(app) as c:
        yield c


def seed(c):
    h = {"x-app-token": "tok"}
    c.post("/v1/app/users/upsert", headers=h, json={
        "user_id": "u1", "phone": "7001", "full_name": "Alice", "district": "Mbale",
        "farm_size_acres": 3.5, "coffee_variety": "Arabica", "language": "English",
    })
    c.post("/v1/app/profile/upsert", headers=h, json={
        "user_id": "u1", "full_name": "Alice", "phone": "7001", "district": "Mbale",
        "crop_stage": "Flowering", "alerts_enabled": True,
    })
    c.post("/v1/app/scans", headers=h, json={
        "id": "s1", "user_id": "u1", "predicted_class": "coffee_leaf_rust",
        "display_name": "Coffee Leaf Rust", "confidence": 0.91, "confidence_band": "HIGH",
        "source": "device",
    })
    c.post("/v1/app/events", headers=h, json={"user_id": "u1", "event_type": "online_consent"})
    # App token is empty by default; set it for this seed via patched settings is not needed
    # because require_app_token checks settings.app_token. Use configured token instead.


def test_admin_requires_login(admin_client):
    assert admin_client.get("/v1/admin/overview").status_code == 401
    assert admin_client.get("/v1/admin/users").status_code == 401
    assert admin_client.get("/v1/admin/scans").status_code == 401
    assert admin_client.get("/v1/admin/events").status_code == 401
    assert admin_client.get("/admin").status_code == 200


def test_admin_login_and_data(admin_client):
    assert admin_client.post("/v1/admin/login", json={"password": "wrong"}).status_code == 401
    assert admin_client.post("/v1/admin/login", json={"password": "s3cret-admin-pass"}).status_code == 200
    assert admin_client.get("/v1/admin/me").status_code == 200

    o = admin_client.get("/v1/admin/overview").json()
    assert o["totals"]["users"] == 0
    assert len(o["daily"]) == 30

    users = admin_client.get("/v1/admin/users").json()
    assert users["total"] == 0
    assert admin_client.get("/v1/admin/scans").json()["scans"] == []
    assert admin_client.get("/v1/admin/events").json()["events"] == []
    r = admin_client.get("/v1/admin/export/users.csv")
    assert r.status_code == 200
    assert "text/csv" in r.headers["content-type"]
    assert admin_client.post("/v1/admin/logout").status_code == 200
    assert admin_client.get("/v1/admin/me").status_code == 401


def test_admin_disabled(tmp_path: Path):
    settings = Settings(database_url=f"sqlite:///{tmp_path / 'd.db'}", model_path=tmp_path / "m.keras")
    with TestClient(create_app(settings=settings, classifier=StubClassifier())) as c:
        assert c.post("/v1/admin/login", json={"password": "x"}).status_code == 503
        assert c.get("/v1/admin/overview").status_code == 503


def test_admin_full_flow(tmp_path: Path):
    settings = Settings(
        database_url=f"sqlite:///{tmp_path / 'full.db'}",
        model_path=tmp_path / "m.keras",
        app_route_enabled=True,
        app_token="tok",
        admin_password="adminpass",
    )
    with TestClient(create_app(settings=settings, classifier=StubClassifier())) as c:
        seed(c)
        assert c.post("/v1/admin/login", json={"password": "adminpass"}).status_code == 200

        o = c.get("/v1/admin/overview").json()
        assert o["totals"]["users"] == 1
        assert o["totals"]["scans"] == 1
        assert o["totals"]["farm_profiles"] == 1
        assert o["totals"]["events"] >= 2
        assert o["by_district"] == [{"name": "Mbale", "count": 1}]
        assert o["by_condition"][0]["name"] == "Coffee Leaf Rust"

        users = c.get("/v1/admin/users?q=alice").json()
        assert users["total"] == 1
        assert users["users"][0]["scan_count"] == 1
        assert users["users"][0]["crop_stage"] == "Flowering"

        detail = c.get("/v1/admin/users/u1").json()
        assert detail["user"]["full_name"] == "Alice"
        assert len(detail["scans"]) == 1
        assert any(e["event_type"] == "online_consent" for e in detail["events"])

        assert "Alice" in c.get("/v1/admin/export/users.csv").text
        assert len(c.get("/v1/admin/scans").json()["scans"]) == 1
        assert len(c.get("/v1/admin/events").json()["events"]) >= 2

        assert c.delete("/v1/admin/users/u1").status_code == 200
        assert c.get("/v1/admin/overview").json()["totals"]["users"] == 0
        assert c.get("/v1/admin/scans").json()["scans"] == []
        assert c.get("/v1/admin/events").json()["events"] == []
