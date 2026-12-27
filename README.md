# KawaAI

AI-assisted coffee pest and disease detection for Ugandan farmers.

KawaAI lets a farmer photograph a coffee leaf and receive a likely disease with a
confidence level, ranked treatment options, and weather-aware activity advice.
The MVP works offline for authentication, diagnosis, history, and cached weather.

> **Status:** Android MVP implemented. Debug build and lint pass (`0 errors`).
> Backend/Supabase services remain future work; the app currently runs entirely
> on-device.

## Design documentation

| Document | Link |
|---|---|
| Design & implementation blueprint (v1.0) | [`docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf`](docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf) |
| Full UI design board | [`docs/design-board.html`](docs/design-board.html) · [PDF](docs/design/KawaAI%20—%20Full%20UI%20Design%20Board.pdf) · [PNG](docs/assets/design-board.png) |

The blueprint describes the wider product target. Where it differs from the
current implementation (local auth vs. Supabase, on-device inference vs. API),
the Android code and [`android/README.md`](android/README.md) are authoritative.

## What the app does

1. **Diagnose** — camera or gallery image, on-device EfficientNetB0 inference over
   `healthy`, `leaf_rust`, `cerscospora`, and `phoma`, with HIGH / MODERATE /
   INCONCLUSIVE confidence bands.
2. **Treat** — offline treatment catalog for each disease with type, active
   ingredient, cost range, dosage, withdrawal period, and precautions.
3. **Plan** — weather merged from Open-Meteo, MET Norway, and wttr.in, cached
   in Room, plus rules-based spraying,
   mulching, watering, and weeding advice.
4. **Track** — local account/session, farm profile, scan history, and offline
   cache controls.

No farmer, diagnosis, or weather data is fabricated: empty states are shown when
real data is unavailable.

## Repository structure

```
KawaAI/
├── docs/                  Design blueprint, UI board, and assets
├── android/               Kotlin · Jetpack Compose · MVVM app
│   └── app/src/main/
│       ├── assets/         kawaai_disease_model.tflite
│       ├── res/            strings (+ lg/nyn/sw), theme, xml configs
│       └── java/com/kawaai/app/
│           ├── core/       auth hashing, ML, datastore, DB, i18n, util
│           ├── data/       repository implementations (auth, scan, weather…)
│           ├── domain/     models and repository interfaces
│           ├── navigation/ single NavHost route graph
│           └── ui/         MainViewModel, components, screens, theme
├── backend/               Reserved for the future FastAPI service
├── supabase/              Reserved for future Postgres migrations
├── ml/                    Training notes and evaluation layout
├── models/                Trained model artifacts (Keras/H5/TFLite, plots)
└── scripts/               Localization / maintenance helpers
```

## Technology stack

| Layer | Technology |
|---|---|
| Android | Kotlin, Jetpack Compose, Material 3, Hilt, Navigation Compose |
| On-device ML | LiteRT 1.4 (TensorFlow Lite Interpreter API), EfficientNetB0 (128×128×3) |
| Local data | Room, DataStore, PBKDF2 local authentication |
| Weather | Open-Meteo + MET Norway + wttr.in consensus, cached in Room for offline use |
| Localization | English, Luganda (`lg`), Runyankole (`nyn`), Swahili (`sw`) |

## Getting started

1. Open **`android/`** (not the repository root) in Android Studio with JDK 17
   and Android SDK 34+. See [`android/README.md`](android/README.md).
2. Build the debug APK:

   ```bash
   cd android
   JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:assembleDebug
   ```

No Supabase project or backend server is required for the Android MVP.

## Model

- Source artifacts live in `models/`; the shipped asset is
  `android/app/src/main/assets/kawaai_disease_model.tflite`.
- Input: `128×128×3` float32, raw `0..255` values (normalization is built into
  the model).
- Output: 4-class softmax in the fixed order
  `["cerscospora", "healthy", "leaf_rust", "phoma"]`.
- Validation set: `kawaai_mvp_dataset` (4 classes × 7,500 images), kept outside
  the repository.

## Data

Training datasets are **not** stored in this repository. Dataset manifests,
split definitions, and model weights are tracked separately. Model binaries are
committed only where required for the offline Android MVP.

## Working conventions

- Branch from `main`: `feat/<scope>`, `fix/<scope>`, `docs/<scope>`.
- Keep commits small and descriptive.
- Never commit secrets, `local.properties`, service-role keys, or datasets.
- Every screen must handle loading, empty, offline, and error states.
- Treatment content requires a verified source before it is shown to farmers.
- UI text must come from `strings.xml`; new locales need native review.

## Confidentiality

This repository is private. Do not redistribute farmer data, credentials, or the
design blueprint outside the project team without approval.
