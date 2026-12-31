from __future__ import annotations

import base64
import hashlib
import os
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from app.config import Settings
from app.main import create_app
from test_api import StubClassifier

TOKEN = "tok-login-test"


@pytest.fixture
def client(tmp_path: Path):
    settings = Settings(
        database_url=f"sqlite:///{tmp_path / 'login.db'}",
        model_path=tmp_path / "missing.keras",
        app_route_enabled=True,
        app_token=TOKEN,
    )
    app = create_app(settings=settings, classifier=StubClassifier())
    with TestClient(app) as c:
        yield c


def credential(secret: str) -> dict:
    salt = os.urandom(16)
    digest = hashlib.pbkdf2_hmac("sha256", secret.encode("utf-8"), salt, 120_000, dklen=32)
    return {
        "kind": "pin" if len(secret) == 4 and secret.isdigit() else "password",
        "salt": base64.b64encode(salt).decode(),
        "hash": base64.b64encode(digest).decode(),
    }


def register(c, secret: str = "s3cret-pass"):
    c.post("/v1/app/users/upsert", headers={"x-app-token": TOKEN}, json={
        "user_id": "farm-1", "phone": "764052945", "full_name": "Amina", "district": "Kasese",
        "farm_size_acres": 2.0, "coffee_variety": "Robusta", "language": "English",
        "credential": credential(secret),
    })


def test_login_returns_the_account_for_the_right_secret(client):
    register(client)
    r = client.post("/v1/app/login", headers={"x-app-token": TOKEN},
                    json={"phone": "764052945", "secret": "s3cret-pass"})
    assert r.status_code == 200
    body = r.json()
    assert body["user_id"] == "farm-1"
    assert body["district"] == "Kasese"


def test_login_rejects_wrong_secret_and_unknown_phone_the_same_way(client):
    register(client)
    wrong = client.post("/v1/app/login", headers={"x-app-token": TOKEN},
                        json={"phone": "764052945", "secret": "not-it"})
    unknown = client.post("/v1/app/login", headers={"x-app-token": TOKEN},
                          json={"phone": "700000000", "secret": "s3cret-pass"})
    assert wrong.status_code == 401
    assert unknown.status_code == 401
    assert wrong.json() == unknown.json()


def test_login_needs_the_app_token(client):
    register(client)
    r = client.post("/v1/app/login", json={"phone": "764052945", "secret": "s3cret-pass"})
    assert r.status_code == 401
