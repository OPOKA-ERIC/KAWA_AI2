# KawaAI backend

FastAPI service for disease inference, symptom fusion, treatment ranking, and (Phase 2) weather proxying.

Refer to **Section 12** of [`../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf`](../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf).

## Current state

Directory scaffold only. The service, requirements, and Dockerfile are added in Phase 4 once the model baseline exists.

## Planned layout

```
backend/
├── app/
│   ├── main.py
│   ├── core/        config, security (Supabase JWT/JWKS), logging
│   ├── api/         deps.py, v1/ (diagnose, treatments, diseases, weather, feedback)
│   ├── services/    inference, symptoms, ranking, storage
│   ├── schemas/     pydantic request/response models
│   └── db/          Supabase client and queries
├── models/          weights mounted at runtime (not committed)
├── tests/
├── requirements.txt
└── Dockerfile
```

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
