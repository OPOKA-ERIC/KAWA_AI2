# KawaAI backend

FastAPI service for disease inference, symptom fusion, treatment ranking, and (Phase 2) weather proxying.

Refer to **Section 12** of [`../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf`](../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf).

## Current state

Partner API v0.1 is implemented and tested:

- `POST /v1/disease/analyze` — image analysis with partner references and idempotent `request_id`
- `GET /v1/analysis/{id}`, `GET /v1/diseases`, `GET /v1/usage`, `GET /v1/health`
- `POST /v1/feedback` — farmer/agronomist corrections and training consent (learning loop input)
- `GET /portal` — developer portal; `GET /docs` — interactive OpenAPI reference
- `python -m app.cli` — partner onboarding and key management (keys are shown once; only hashes are stored)
- Database schema: `supabase/migrations/20261224000000_b2b_api.sql` (applied and tested on PostgreSQL 16)

Not yet built: weather advisory endpoints, the usage/billing ledger and revenue-share calculations,
self-service partner sign-up, and the retraining pipeline behind `/v1/feedback`.

Model served here is `models/student_best.keras` (5 classes). The Android app keeps its own 4-class
offline model; the two are not interchangeable (see `ml/README.md`).

## Local development

```powershell
python -m venv .venv
.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

## Environment

Copy the values from Appendix B of the blueprint into a local `.env` (never committed):

```
SUPABASE_URL=
SUPABASE_SERVICE_ROLE_KEY=
MODEL_VERSION=
MODEL_PATH=
CONFIDENCE_HIGH=0.75
CONFIDENCE_LOW=0.60
RATE_LIMIT_PER_HOUR=30
ALLOWED_ORIGINS=
```

## Rules

- Verify the Supabase JWT (JWKS) on every request; never trust a client-provided user id.
- Re-check scan ownership before fetching an image.
- Log request ids, latency, and model version; never log images, symptoms, or full phone numbers.
- Return the standard error envelope: `{ "error": { "code", "message", "request_id" } }`.
- Model weights are artifacts, not source: load them from mounted storage.
