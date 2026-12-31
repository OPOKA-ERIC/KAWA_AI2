from __future__ import annotations

from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app
from test_api import StubClassifier

TOKEN = "tok-outbreak-test"


@pytest.fixture
def client(tmp_path: Path):
    settings = Settings(
        database_url=f"sqlite:///{tmp_path / 'outbreak.db'}",
        model_path=tmp_path / "missing.keras",
        app_route_enabled=True,
        app_token=TOKEN,
    )
    app = create_app(settings=settings, classifier=StubClassifier())
    with TestClient(app) as c:
        yield c


def add_scan(c, user: str, district: str, scan_id: str, predicted: str, name: str):
    h = {"x-app-token": TOKEN}
    c.post("/v1/app/users/upsert", headers=h, json={
        "user_id": user, "phone": user, "full_name": user, "district": district,
        "farm_size_acres": 1, "coffee_variety": "Robusta", "language": "English",
    })
    c.post("/v1/app/scans", headers=h, json={
        "id": scan_id, "user_id": user, "predicted_class": predicted,
        "display_name": name, "confidence": 0.9, "confidence_band": "HIGH", "source": "device",
    })


def test_outbreak_needs_three_farms(client):
    for i in range(2):
        add_scan(client, f"f{i}", "Mbale", f"s{i}", "coffee_leaf_rust", "Coffee Leaf Rust")
    r = client.get("/v1/app/outbreaks", params={"district": "Mbale"}, headers={"x-app-token": TOKEN})
    assert r.status_code == 200
    assert r.json()["warning"] is False
    assert "farms" not in r.json()


def test_outbreak_warning_counts_sick_scans_only(client):
    add_scan(client, "a", "Mbale", "a1", "coffee_leaf_rust", "Coffee Leaf Rust")
    add_scan(client, "b", "mbale", "b1", "coffee_leaf_rust", "Coffee Leaf Rust")
    add_scan(client, "c", "Mbale", "c1", "healthy", "Healthy")
    add_scan(client, "c", "Mbale", "c2", "cercospora", "Cercospora")
    body = client.get("/v1/app/outbreaks", params={"district": "MBALE"}, headers={"x-app-token": TOKEN}).json()
    assert body["warning"] is True
    assert body["farms"] == 3
    assert body["cases"] == 3
    assert body["condition"] == "Coffee Leaf Rust"


def test_outbreak_requires_app_token(client):
    r = client.get("/v1/app/outbreaks", params={"district": "Mbale"})
    assert r.status_code == 401
