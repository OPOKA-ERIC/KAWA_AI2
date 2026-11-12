# KawaAI

AI-assisted coffee pest and disease detection for Ugandan farmers.

KawaAI helps a farmer photograph a coffee leaf (or describe symptoms), receive a likely pest or disease with a confidence level, and see ranked, sourced treatment options with cost, environmental impact, and safety precautions. A weather and activity advisor follows in Phase 2.

> **Status:** Phase 0 — project scaffold. The design and implementation blueprint is complete; the Android build starts next.

## Design documentation

| Document | Link |
|---|---|
| Design & implementation blueprint (v1.0, 54 pages) | [`docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf`](docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf) |
| Full UI design board | [`docs/design-board.html`](docs/design-board.html) · [PNG](docs/assets/design-board.png) |

Read the blueprint before starting any feature. It is the single source of truth for architecture, screens, database schema, APIs, and the delivery roadmap.

## What the app does

1. **Diagnose** — camera or gallery image, optional symptom checklist, confidence-aware result.
2. **Treat** — ranked biological and chemical treatments with verified sources, cost in UGX, dosage, withdrawal period, and precautions.
3. **Plan** — offline-first access to cached guidance, farm profile, history, and (Phase 2) district weather advice.

## Repository structure

```
Kawa-AI/
├── docs/                  Design blueprint, UI board, and assets
├── android/               Android app (Kotlin · Jetpack Compose · MVVM)
│   └── app/src/main/java/com/kawaai/app/
│       ├── core/          Design system, network, database, datastore, sync
│       ├── data/          Repositories, Room DAOs, API clients, DTOs
│       ├── domain/        Models, repository interfaces, use cases
│       ├── navigation/    Type-safe routes and NavHost
│       └── ui/            One package per screen
├── backend/               FastAPI inference and recommendation service
│   └── app/               api/v1, core, services, schemas, db
├── supabase/              Postgres migrations and seed data
├── ml/                    Training, evaluation, manifests, exports
└── .github/workflows/     CI pipelines (added with the first buildable app)
```

## Technology stack

| Layer | Technology |
|---|---|
| Android | Kotlin, Jetpack Compose, Material 3, MVVM, Hilt, Navigation Compose |
| Auth & data | Supabase Auth (email/password), Postgres with RLS, Storage |
| Offline | Room, DataStore, WorkManager |
| Backend | Python 3.12, FastAPI, Uvicorn |
| ML | PyTorch, torchvision (MobileNetV3 baseline) |
| Images | CameraX, Android Photo Picker, Coil |

## Getting started

1. Read the [design document](docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf), starting with Sections 4–5 (screens) and 8–12 (engineering).
2. **Android:** open `android/` in Android Studio (JDK 17, SDK 35). See [`android/README.md`](android/README.md).
3. **Backend:** create a Python 3.12 virtual environment and install from `backend/requirements.txt` (added in Phase 4). See [`backend/README.md`](backend/README.md).
4. **Database:** apply migrations with the Supabase CLI. See [`supabase/README.md`](supabase/README.md).

## Data

The training datasets are **not** stored in this repository. They contain about 61,871 image files across five classes, with 102 known unreadable files. Dataset manifests, split definitions, and model weights are tracked separately as described in Section 13 of the blueprint.

## Working conventions

- Branch from `main`: `feat/<scope>`, `fix/<scope>`, `docs/<scope>`.
- Keep commits small and descriptive, e.g. `feat(scan): add camera capture and image compression`.
- Never commit secrets, `local.properties`, service-role keys, datasets, or model binaries.
- Every feature must handle loading, empty, offline, and error states.
- Treatment content requires a verified source before it is displayed to farmers.

## Confidentiality

This repository is private. Do not redistribute farmer data, credentials, or the design blueprint outside the project team without approval.
