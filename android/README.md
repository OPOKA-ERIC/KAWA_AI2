# KawaAI Android app

Native Android application: Kotlin, Jetpack Compose, Material 3, MVVM with
repository pattern, Hilt, Room, DataStore, and on-device LiteRT (TensorFlow Lite
Interpreter API).

The app is offline-first: local accounts/sessions, on-device diagnosis, local scan
history, seeded treatment guidance, and cached weather merged from multiple providers.

## Prerequisites

- Android Studio (latest stable)
- JDK 17 (`/usr/lib/jvm/java-17-openjdk-amd64` on this machine)
- Android SDK 34+, minimum SDK 26
- No Supabase project or backend server needed for the MVP

## Open the project

**Open the `android/` folder, not the repository root.**

In Android Studio: `File ▸ Open… ▸` select `/home/erick/KawaAI/android`.

## Current state

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:assembleDebug
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:lintDebug
```

Debug build succeeds and lint reports **0 errors**. Output APK:
`app/build/outputs/apk/debug/app-debug.apk`.

Screens use real app state (no sample data): registration/login, startup routing,
scan capture/import, inference, results, history, profile, weather, offline data,
and help.

## Screen → file map

| Screen | File |
|---|---|
| Landing / language | `ui/screens/landing/LandingScreen.kt` |
| Register | `ui/screens/auth/RegisterScreen.kt` |
| Login | `ui/screens/auth/LoginScreen.kt` |
| Home dashboard | `ui/screens/home/HomeScreen.kt` |
| Scan leaf entry / capture | `ui/screens/scan/ScanEntryScreen.kt` |
| Diagnosis result | `ui/screens/diagnosis/DiagnosisResultScreen.kt` |
| Scan history | `ui/screens/history/HistoryScreen.kt` |
| Farm profile | `ui/screens/profile/ProfileScreen.kt` |
| Weather & activity advisor | `ui/screens/weather/WeatherScreen.kt` |
| More menu | `ui/screens/more/MoreScreen.kt` |
| Offline mode | `ui/screens/offline/OfflineDataScreen.kt` |
| Help / FAQ | `ui/screens/help/HelpScreen.kt` |

Navigation is defined in `navigation/KawaNavGraph.kt`; the activity-scoped state
holder is `ui/MainViewModel.kt`.

## Package layout

```
android/
├── gradlew, gradlew.bat, gradle/wrapper/
├── app/
│   ├── build.gradle.kts                 compileSdk 34, minSdk 26
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── assets/kawaai_disease_model.tflite
│       ├── AndroidManifest.xml
│       ├── res/
│       │   ├── values/                  strings, colors, theme
│       │   ├── values-b+lg/             Luganda
│       │   ├── values-b+nyn/            Runyankole
│       │   ├── values-b+sw/             Swahili
│       │   ├── drawable/, font/, mipmap-anydpi-v26/
│       │   └── xml/                     FileProvider, locale, network security
│       └── java/com/kawaai/app/
│           ├── KawaAIApplication.kt     @HiltAndroidApp
│           ├── MainActivity.kt          AppCompatActivity + Compose host
│           ├── navigation/KawaNavGraph.kt
│           ├── core/
│           │   ├── FarmContext.kt       rules-based activity advice
│           │   ├── connectivity/        network state
│           │   ├── database/            Room database, entities, DAOs
│           │   ├── datastore/           single "kawa_prefs" DataStore
│           │   ├── di/                  Hilt repository bindings
│           │   ├── i18n/                locale + weather day labels
│           │   ├── ml/DiseaseClassifier.kt
│           │   └── util/ImageStore.kt   capture/import/downscale/EXIF
│           ├── domain/
│           │   ├── model/               User, ScanResult, Treatment, weather…
│           │   └── repository/          repository interfaces
│           ├── data/
│           │   ├── auth/                PBKDF2 hashing + local auth
│           │   ├── farm/, scan/, treatment/, weather/
│           │   └── treatment/TreatmentCatalog.kt
│           └── ui/
│               ├── MainViewModel.kt
│               ├── components/          bottom bar, cards, weather, inputs…
│               ├── screens/             one package per screen
│               └── theme/               colors, typography, theme
```

## Configuration

`local.properties` is created locally and never committed:

```properties
sdk.dir=/home/erick/Android/Sdk
```

The MVP does not require API keys. Weather is fetched concurrently from the
public Open-Meteo, MET Norway, and wttr.in endpoints, merged into one consensus
forecast, and cached in Room. Failed providers are skipped.

## Model contract

- Asset: `app/src/main/assets/kawaai_disease_model.tflite`
- Input: `[1, 128, 128, 3]` float32, raw `0..255` values (normalization is built into the model)
- Output: `[1, 4]` softmax in class order
  `["cerscospora", "healthy", "leaf_rust", "phoma"]`
- Confidence bands: `>= 75%` HIGH, `>= 60%` MODERATE, otherwise INCONCLUSIVE

## Build and test

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:assembleDebug
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:testDebugUnitTest
JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64 ./gradlew :app:lintDebug
```

## Rules

- No network, database, or TFLite calls from composables; use ViewModels and
  repositories.
- Every screen handles loading, empty, offline, and error states.
- Downscale images to a 1024 px long edge and correct EXIF orientation.
- Keep all user-facing text in `strings.xml`; new translations need native review.
- Do not create a second DataStore delegate — use `KawaDataStore`.
- Add tests with each feature (unit, ViewModel, and one UI test for critical flows).
