# CI workflows

Workflows are added once the Android project becomes buildable (Gradle wrapper committed in Phase 1).

Planned pipelines:

1. **Android PR** — ktlint/detekt, unit and ViewModel tests, `assembleDebug`, secret scan.
2. **Android nightly** — instrumented tests on an emulator, Compose UI tests.
3. **Backend PR** — ruff, mypy, pytest; Docker image build.
4. **Model release** — evaluation report and regression gates before promotion.
5. **Release** — signed AAB to the internal track with a staged rollout.

Rules: no secrets in workflow logs, use repository secrets, and fail the build on a leaked key.
