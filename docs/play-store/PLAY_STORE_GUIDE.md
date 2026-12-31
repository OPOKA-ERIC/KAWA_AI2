# KawaAI — Google Play Store submission guide

## Build artifacts (local, git-ignored)
- Signed AAB: `android/app/build/outputs/bundle/release/app-release.aab` (versionCode 2, versionName 1.1, targetSdk 36)
- Release APK (for internal testing direct install): `android/app/build/outputs/apk/release/app-release.apk`
- Upload keystore: `android/app/kawaai-upload.jks` (alias `kawaai-upload`, store/key password in `android/local.properties`)
- Signing certificate SHA-256: `38:C3:D3:03:A8:F8:17:F1:83:CC:DA:BC:51:1B:C3:B9:A2:98:99:32:BF:E9:08:EF:24:93:31:D5:60:3D:0A:39`
- Back up `kawaai-upload.jks` and its password safely — you need the same key for every future update.

## Store listing assets (`docs/play-store/`)
- `icon-512.png` — 512x512 app icon
- `feature-1024x500.png` — 1024x500 feature graphic
- Phone screenshots (540x1080): `docs/assets/screenshots/` — recommended order:
  1. `home.jpeg`
  2. `scan_options.jpeg`
  3. `diagnosis_top.jpeg`
  4. `diagnosis_biological.jpeg`
  5. `weather_forecast.jpeg`
  6. `more.jpeg`

## App details
- App name: KawaAI
- Category: Education / Food & Drink (Agriculture is not a category; "Education" or "Food & Drink" are closest)
- Tags: Coffee, Agriculture, Farming, Disease diagnosis
- Content rating: Everyone
- Target audience: Everyone (farmers)
- Privacy policy URL: `https://kawa-ai2.onrender.com/privacy`
- App supports 4 languages: English, Luganda, Runyankole, Swahili

## Short description (max 80 chars)
`Scan coffee leaves offline to spot diseases early and save your harvest.`

## Full description
```
KawaAI helps coffee farmers spot leaf diseases early, right from their phone — even without internet.

TAKE A PHOTO. KNOW THE PROBLEM.
Point your phone camera at a coffee leaf and KawaAI's on-device AI checks it for the four most common conditions: healthy, coffee leaf rust, cercospora leaf spot, and phoma leaf spot. You get a clear diagnosis, a confidence level, symptoms to look for, and ranked biological, cultural, and chemical treatments with cost, effectiveness, and safety guidance.

WORKS OFFLINE
The disease model, treatment guidance, and scan history live on your phone. Scanning works in the field with no signal. Weather forecasts are cached once downloaded so farm advice stays available offline.

WEATHER & FARM ADVICE
Get a local forecast and practical advice on when to mulch, water, or spray — with rain and dry-spell alerts to help you time farm work.

BUILT FOR UGANDAN FARMERS
Available in English, Luganda, Runyankole, and Swahili. Designed with district-level weather and treatment costs in UGX.

OPTIONAL ONLINE SECOND OPINION
With your permission, you can send a leaf photo to KawaAI's server for an additional check. Your account and scan results are synced when you are online so they are not lost if you change phones. Without permission, everything stays on your phone.

KawaAI is a decision-support tool, not a replacement for an agronomist. For serious outbreaks, confirm with your district coffee extension officer before buying chemicals.

Privacy policy: https://kawa-ai2.onrender.com/privacy
Contact: opokaeric9@gmail.com
```

## Data Safety (Play Console form)
- **Data collected:**
  - Personal info: Name, Phone number
  - App info and performance: Diagnostics (usage events)
  - Other data: Farm details (district, farm size, coffee variety, crop stage), Scan results & leaf photos
- **How data is used:** App functionality, Analytics, Improve the app
- **Is data encrypted in transit?** Yes (HTTPS)
- **Can users request data deletion?** Yes — via email to opokaeric9@gmail.com (also in the app's FAQ / privacy policy)
- **Is data shared with third parties?** Yes — district coordinates are sent to weather providers (Open-Meteo, MET Norway, wttr.in); account/scan data is stored with service providers (Supabase, Render) solely to operate the app. No sale of data, no advertising.
- **Account creation:** The app supports local account creation (name + phone) synced to our server, so provide the deletion email above in the form.

## Test track (personal account created after 13 Nov 2023)
1. Create the app in Play Console, complete the store listing, Data Safety, content rating, and upload the signed AAB.
2. Start an **Internal testing** release first to verify the AAB installs and works on real devices.
3. Then create a **Closed testing** track and opt in **at least 12 testers continuously for 14 days** (internal testing does not count toward this).
4. Apply for production access from the Dashboard; review usually takes 7 days or less.

## Checklist before uploading
- [ ] Play Console account created and $25 fee paid
- [ ] Store listing, icon, feature graphic, screenshots uploaded
- [ ] Privacy policy URL live: https://kawa-ai2.onrender.com/privacy
- [ ] Data Safety form completed
- [ ] Content rating questionnaire completed (Everyone)
- [ ] Signed AAB uploaded (app-release.aab)
- [ ] App bundle (not APK) used for Play Console
