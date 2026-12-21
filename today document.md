# Today document — 21 December 2026

## Goal

Keep a clean, safe KawaAI snapshot for pitch day in `OPOKA-ERIC/KAWA_AI2`, separate from changes being made in the original repository.

## What was done

1. **New GitHub repository**
   - Pushed the full project snapshot to `https://github.com/OPOKA-ERIC/KAWA_AI2`.
   - Two commits were pushed:
     - `96c871d` — fix for Uganda district selection.
     - `189aa0a` — pitch decks, field research, screenshots and design assets.
   - The original `OPOKA-ERIC/Kawa-AI` repository was left untouched; in the local `Kawa-AI` folder it is kept as the `kawa-ai-original` remote.

2. **District bug fixed**
   - Registration previously had only 17 districts and required tapping a search suggestion, so typing `Gulu` never enabled **Next**.
   - Added a shared list of 141 Uganda districts/cities/legacy spellings in `android/app/src/main/java/com/kawaai/app/core/UgandaDistricts.kt`.
   - Registration now accepts a typed district even when no suggestion exists, and the profile screen uses the same list.
   - Unit tests were added in `android/app/src/test/java/com/kawaai/app/core/UgandaDistrictsTest.kt`.

3. **Local clone**
   - Cloned `KAWA_AI2` to `D:\MY LIFE\SOFTWARE PROJECTS\KAWA_AI2`.
   - Its `origin` points only to `https://github.com/OPOKA-ERIC/KAWA_AI2.git`.
   - The local `Kawa-AI` folder was also re-pointed so `origin` is now `KAWA_AI2`.

4. **AI models**
   - Reviewed `D:\MY LIFE\SOFTWARE PROJECTS\KAWA_MY_MODEL_TRAINING`.
   - Copied `efficientnet_b2_best.pth` (about 30 MB) into this repository's `models/` folder.
   - `student_best.keras` was not found on this machine; it still needs to be supplied before it can be added.
   - Updated `.gitignore` so trained model files placed in `models/` are committed instead of ignored.

## Still to do

- Add `student_best.keras` to `models/` once its location is provided.
- Run the Gradle unit tests and rebuild `app-debug.apk` on a machine with the Android SDK installed; the current APK predates the district fix.
- Push any further pitch-day changes to `KAWA_AI2` only.
