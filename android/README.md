# KawaAI Android app

Native Android application: Kotlin, Jetpack Compose, Material 3, MVVM with repository pattern.

Refer to **Sections 4–10 and Appendix A** of [`../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf`](../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf).

## Prerequisites

- Android Studio (latest stable)
- JDK 17
- Android SDK 35, minimum SDK 26
- A Supabase project (Section 11 of the blueprint)

## Current state

Phase 0 scaffold: directory structure and conventions only. Gradle files, the Compose theme, and `MainActivity` arrive in the first implementation commit.

## Planned package layout

```
com.kawaai.app
├── KawaAIApplication.kt
├── MainActivity.kt
├── navigation/     KawaNavHost, Destinations
├── core/           designsystem, network, database, datastore,
│                   connectivity, permissions, sync, util
├── data/           auth, profile, scan, treatment, weather, model
├── domain/         model, repository, usecase
└── ui/             welcome, auth, home, scan, result, treatments,
                    history, weather, more, farm, offlinedata,
                    settings, help
```

## Configuration

Create `local.properties` (never committed):

```properties
sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk
SUPABASE_URL=https://<project>.supabase.co
SUPABASE_ANON_KEY=<publishable-anon-key>
API_BASE_URL=http://10.0.2.2:8000
```

- Use only the **anon** key in the app. The `service_role` key belongs to the backend.
- Use `10.0.2.2` from the emulator to reach the local FastAPI service.

## Build

Once Gradle files are added:

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

## Rules

- No network, database, or Supabase calls from composables; use ViewModels and use cases.
- Every screen defines loading, empty, offline, and error states.
- Downscale images to a 1024 px long edge before upload and strip EXIF.
- Add tests with each feature (unit, ViewModel, and one UI test for critical flows).
