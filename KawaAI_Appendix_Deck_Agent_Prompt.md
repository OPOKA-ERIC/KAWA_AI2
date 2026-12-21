# KawaAI Appendix Deck — Agent Prompt v3

## ROLE

You are a senior presentation designer creating the **separate appendix deck** for KawaAI's MIIC TES Demo Day pitch. This is not the main deck. It is the backup pack for Q&A.

The main deck is exactly 12 slides and ends with the closing. This appendix is a separate 8-slide document. Do not merge it into the main deck.

## MISSION

Create a clean, visual, 8-slide appendix deck that answers the questions a judge is likely to ask:

1. How accurate is the model, really?
2. What data do you have, and what is missing?
3. How does the treatment recommendation work?
4. How does weather become an action?
5. Why not Nuru, Plantix, or MAAIF extension?
6. What exactly did the 12-farmer pilot test?
7. Where does the US$2,000 go?
8. What are your sources?

Use the same design system as the main deck. Use real Ugandan coffee images. Keep each slide scannable. This is a reference document, not a second pitch.

## OUTPUT REQUIREMENTS

- Exactly **8 slides**.
- **16:9** widescreen, 13.333 x 7.5 inches.
- Editable PowerPoint (`.pptx`) and PDF.
- Speaker notes on every slide.
- No more than one core idea per slide.
- Real photos, credited on the final slide.
- No emojis.
- Same palette and type system as the main deck.

## FACT BANK — USE THESE, DO NOT INVENT

### Accuracy
- ~99% on a **curated 30,000-image evaluation set**.
- This is **not** farmer-captured field accuracy.
- Release gates:
  - Macro F1 ≥ 0.85
  - Per-class recall ≥ 0.75
  - Precision ≥ 0.70
  - Calibration error ≤ 0.10
  - Top-3 accuracy ≥ 0.95
- The missing three threats are **Coffee Wilt Disease**, **Twig Borer**, and **Red Blister**. They are next data-collection milestones, not current classes.

### Dataset
- **61,769** valid images cleaned and deduplicated.
- **30,000** balanced MVP training/evaluation set.
- **5** current classes: Healthy, Coffee Leaf Rust, Phoma, Cercospora, Leaf Miner.

### Treatment engine
- Score: **0.50 effectiveness + 0.25 environmental impact + 0.15 cost + 0.10 farmer preference**.
- Only verified treatments are displayed.
- Show dosage, withdrawal period, precautions, and source.
- Safety gates:
  - No uprooting without expert confirmation.
  - Inconclusive when confidence is below 60%.
  - Top alternatives always shown.
  - Image/symptom disagreement caps confidence at 70%.

### Weather rules
- Rain <20% for 3 days → mulch.
- Rain within 24 hours → delay spraying.
- Rain in 3–4 days during flowering → plan spraying.
- Humidity ≥80% for 3 days → rust/Cercospora watch.
- No rain for 14 days during fruiting → drought alert.
- Wind >20 km/h → avoid spraying.
- Offline >6 hours → label "cached — may be out of date".

### Competition
- PlantVillage Nuru: strong, free, offline, farmer-friendly; built for multiple crops.
- Plantix / FarmFundi: broad crop coverage and image-based diagnosis.
- MAAIF extension: trusted, local, human; scarce (1:2,500–3,000), 12–25 km travel.
- KawaAI edge: coffee-only, confidence-aware, verified treatment economics, weather-to-action, offline, cooperative distribution.

### Pilot
- **12 farmers** tested the MVP.
- It was a **usability pilot**, not a clinical or yield trial.
- Tested: photo capture in real conditions, confidence clarity, treatment comprehension, weather actions, offline behaviour.
- Not tested: willingness to pay, yield impact at scale, real-farmer accuracy on the missing three threats, cooperative dashboard adoption.
- Next: **Kibinje 100-farmer pilot**, starting with 12 lead farmers. Baseline time-to-diagnosis, treatment choice, and follow-up confirmation.

### Budget
- Existing **UGX 700,000** TES milestone budget.
- **US$2,000** prize, proposed allocation:
  - Farmer image collection & labelling: **US$600**.
  - Agronomist validation: **US$300**.
  - Kibinje 100-farmer pilot: **US$550**.
  - Cloud, domain, Play Console, test device: **US$300**.
  - Contingency: **US$250**.
- Total: **US$2,000**. Finalise with MIIC coach.

### Sources and labels
- National stats: 1.7M coffee households; 8.4M bags exported in 12 months to Oct 2025; US$2.4B export earnings; 20–40% sector yield loss; extension ratio 1:2,500–3,000.
- Field evidence: 5 structured phone interviews + 2 farm visits; n=5; purposive sample; label as field-reported.
- Own evidence: dataset manifest; model evaluation; 4 agronomist sessions; 12-farmer pilot; Google Play internal testing; budget.
- Always distinguish national context, field-reported evidence, and own measured evidence.

## HARD EXCLUSIONS

Do not include:
- Old claims: 33 screens, 120 endpoints, 301 tests, 31 districts, 97.3% accuracy, US$310M SAM, US$150k raise, US$300/month SaaS, 3% commission, US$25/farm/month, 50,000 farmers.
- "Free for farmers."
- Four-provider AI ensemble.
- Price signals, marketplace, payments, yield forecasting.
- Any claim that Wilt, Twig Borer, or Red Blister are supported today.
- Any claim that the 12-farmer pilot measured yield impact.
- Any revenue forecast or valuation.
- Unconfirmed team members.

## DESIGN SYSTEM

Inherit the main deck system:

- Deep coffee green `#173A2A`
- Leaf green `#2E7D32`
- Amber `#E8A317`
- Cream `#F7F4EC`
- Ink `#1C2A22`
- Muted grey `#6F7B72`
- Sand `#E9E2D3`
- Alert red `#B3261E`
- Segoe UI for text; Georgia Italic for pull quotes.
- 0.62-inch margins; 12-column grid; 0.22-inch gutters.
- Footer: `KawaAI · Appendix · MIIC TES Demo Day 2026` left, slide number right.
- Title 28–34 pt; body 9–12 pt; labels 8–9 pt.
- Use one real photo per slide where it helps. Do not decorate every slide with a photo.

## SLIDE-BY-SLIDE BRIEF

### A1 — Accuracy
- Eyebrow: `APPENDIX · A1`
- Title: `~99% is a curated-set number — and we say so.`
- Subtitle: `The field number is the next milestone, not a claim we have already earned.`
- Left: giant `~99%` with `on the curated 30,000-image evaluation set` and `Not farmer-captured photos. Not a field accuracy claim.`
- Right: release gates list with check marks:
  - Macro F1 ≥ 0.85
  - Per-class recall ≥ 0.75
  - Precision ≥ 0.70
  - Calibration error ≤ 0.10
  - Top-3 accuracy ≥ 0.95
- Bottom bar: `Next: real-farmer-image validation, recalibrated thresholds, and the three missing threats — Wilt, Twig Borer, Red Blister.`
- Visual: small `leaf_rust.jpg` or `rust_defoliation.jpg` on the right edge.
- Speaker note: state the caveat before anyone asks. The gates are the discipline. Field validation is funded by the prize.

### A2 — Dataset
- Eyebrow: `APPENDIX · A2`
- Title: `61,769 cleaned images. 30,000 balanced. Five classes.`
- Subtitle: `A real dataset, not a demo-only sample.`
- Three stat cards:
  - `61,769` / `valid images cleaned and deduplicated`
  - `30,000` / `balanced MVP training/evaluation set`
  - `5` / `coffee classes in the current model`
- Class chips: `Healthy`, `Leaf Rust`, `Phoma`, `Cercospora`, `Leaf Miner`.
- Missing section: `Coffee Wilt Disease`, `Twig Borer`, `Red Blister` in amber, labelled `NEXT DATA COLLECTION`.
- Bottom: `The missing three are the threats farmers cite most. Closing this gap is the first use of the US$2,000.`
- Visual: small `coffee_plant.jpg` or `cercospora.jpg`.
- Speaker note: be precise. Five classes today, three missing tomorrow. Do not imply the missing three are supported.

### A3 — Treatment engine
- Eyebrow: `APPENDIX · A3`
- Title: `Verified, ranked, safe.`
- Subtitle: `The treatment engine is a transparent score, not a black box.`
- Top: horizontal score bar:
  - `Effectiveness 50%`
  - `Environmental impact 25%`
  - `Cost 15%`
  - `Preference 10%`
- Left: `VERIFIED SOURCES ONLY` list:
  - Dosage and application rate
  - Withdrawal period
  - Precautions and PPE
  - Source and agronomist review
- Right: `SAFETY GATES` list:
  - No uprooting without expert confirmation
  - Inconclusive below 60%
  - Top alternatives always shown
  - Image/symptom disagreement caps confidence at 70%
- Visual: small `berry_borer.jpg` or `coffee_wilt.jpg`.
- Speaker note: the score is transparent. Only verified treatments. Safety gates are non-negotiable.

### A4 — Weather rules
- Eyebrow: `APPENDIX · A4`
- Title: `Forecast → farm action.`
- Subtitle: `Seven rules that turn a district forecast into a decision a farmer can use.`
- Table with two columns: `TRIGGER`, `ACTION`.
  - Rain <20% for 3 days → Mulch to retain moisture
  - Rain within 24 hours → Delay spraying
  - Rain in 3–4 days during flowering → Plan spraying window
  - Humidity ≥80% for 3 days → Rust / Cercospora watch
  - No rain for 14 days during fruiting → Drought alert
  - Wind >20 km/h → Avoid spraying
  - Offline >6 hours → Label “cached — may be out of date”
- Visual: `farmer_rain.jpg` as a narrow banner or right-side image.
- Bottom: `Rules are deterministic and offline-friendly. Weather is cached; stale data is labelled, never hidden.`
- Speaker note: the stale-data label is the key safety behaviour. After 6 hours offline, the app says the forecast may be out of date.

### A5 — Competition detail
- Eyebrow: `APPENDIX · A5`
- Title: `The gap is coffee-specific action.`
- Subtitle: `We respect the alternatives. We are built for a narrower job.`
- Three cards:
  - `PLANTVILLAGE NURU`
    - Strong: free, offline, farmer-friendly, multi-crop.
    - Missing: coffee-specific classes, Ugandan treatment cost ranking, weather-to-activity.
  - `PLANTIX / FARMFUNDI`
    - Strong: broad crop coverage, image-based diagnosis.
    - Missing: coffee depth, local treatment economics, offline-first field workflow.
  - `MAAIF EXTENSION`
    - Strong: trusted, local, human; the gold standard for confirmation.
    - Missing: reach (1:2,500–3,000), 12–25 km travel, not a second opinion at 6am.
- Bottom bar: `KawaAI’s edge: coffee-only, confidence-aware, verified treatment economics, weather-to-action, offline, cooperative distribution.`
- Visual: small `plantation.jpg` or `farmers_work.jpg`.
- Speaker note: concede what each alternative does well. The edge is the combination and the narrow coffee focus.

### A6 — Pilot
- Eyebrow: `APPENDIX · A6`
- Title: `12 farmers. What we tested. What we did not.`
- Subtitle: `The pilot was a usability test, not a clinical or yield trial.`
- Three columns:
  - `WHAT WE TESTED`: photo capture in real conditions; confidence clarity and inconclusive state; treatment comprehension; weather actions and offline behaviour.
  - `WHAT WE DID NOT TEST`: willingness to pay; yield impact at scale; real-farmer accuracy on the missing three threats; cooperative dashboard adoption.
  - `NEXT`: Kibinje 100-farmer pilot; baseline time to diagnosis and treatment choice; follow-up confirmation with extension; real-farmer-image validation.
- Visual: `training.jpg` or `farmers_harvest.jpg`.
- Bottom: `Priority fixes were applied before the Google Play internal release.`
- Speaker note: be precise. 12 farmers, usability test. The next pilot is the evidence milestone.

### A7 — Budget detail
- Eyebrow: `APPENDIX · A7`
- Title: `UGX 700,000 committed. US$2,000 fills the milestone gap.`
- Subtitle: `No invented revenue. No invented valuation. A milestone budget.`
- Left card: `EXISTING TES BUDGET` / `UGX 700,000` / list: data and image work, cloud and hosting, agronomist sessions, 12-farmer pilot, branding and Play setup.
- Right card: `US$2,000 PRIZE` / `The milestone gap` / list: local images and labelling for Wilt, Twig Borer, Red Blister; agronomist validation; 12-farmer pilot; server and domain; Play internal + contingency.
- Bottom: `Proposed allocation; finalise with the MIIC coach. The prize is milestone funding, not a raise.`
- Visual: small `farmer_hands.jpg`.
- Speaker note: do not invent line-item amounts beyond the proposed allocation. Finalise with the coach.

### A8 — Sources and photo credits
- Eyebrow: `APPENDIX · A8`
- Title: `Evidence, labels and citations.`
- Subtitle: `Every number in the main deck has a status. Keep it that way in Q&A.`
- Three columns:
  - `NATIONAL STATS`: 1.7M coffee households; 8.4M bags exported, 12 months to Oct 2025; US$2.4B export earnings; 20–40% sector yield loss; extension ratio 1:2,500–3,000; cite UCDA/UBOS/MAAIF source and date.
  - `FIELD EVIDENCE`: 5 structured phone interviews + 2 farm visits; n=5; purposive sample; label as field-reported; 15–25% loss; UGX 250k–600k+ per acre; 5.2/10 access; 8.8/10 urgency; quotes with permission.
  - `OWN EVIDENCE`: dataset manifest 61,769 / 30,000 / 5 classes; model evaluation on curated set; 4 agronomist sessions; 12-farmer pilot; Google Play internal; budget UGX 700,000 + US$2,000.
- Bottom: `Final check: add exact citations and dates; confirm quote permissions; replace all [CONFIRM] placeholders.`
- Photo credits, small:
  - Jameswasswa, CC BY-SA 4.0: coffee farmer harvesting, farmer in rain, farmers harvesting, farmers at work, coffee beans in hands, woman harvesting coffee.
  - Kateregga1, CC BY-SA 4.0: coffee and banana plantation.
  - Denis kasozi, CC BY 4.0 / CC BY-SA 4.0: coffee plant, ripe coffee.
  - CharleneN / The Mediae Company, CC BY-SA 4.0: coffee wilt disease.
  - Smartse, CC BY-SA 3.0: coffee leaf rust.
  - Michael.C.Wright, CC BY-SA 4.0: rust defoliation.
  - L. Shyamal, CC BY-SA 3.0: coffee berry borer.
  - Scot Nelson, CC0: Cercospora berry blotch.
  - USAID Africa Bureau, public domain: farmer training.
- Speaker note: national statistics need exact citations. Field evidence is n=5. Own evidence needs the manifest, gates, agronomist dates, pilot forms, and Play internal listing. Confirm photo credits before publishing.

## QUALITY CHECKLIST

- Exactly 8 slides.
- 16:9, no content outside the slide.
- Same palette and type system as the main deck.
- Every slide has one core idea and a readable table/list.
- The ~99% number is caveated every time.
- The missing three threats are clearly labelled as future work.
- The 12-farmer pilot is a usability pilot, not a yield trial.
- The budget adds up to US$2,000.
- No old claims or "free for farmers".
- Photo credits are present on A8.
- Speaker notes exist on all 8 slides.
- Text does not overflow.

## FINAL DELIVERABLES

- `KawaAI_Appendix_Deck_v3.pptx`
- `KawaAI_Appendix_Deck_v3.pdf`
- Speaker notes embedded in the PPTX.
- A short list of placeholders to replace before presenting.
