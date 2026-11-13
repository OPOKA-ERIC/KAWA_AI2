# Machine learning

Training, evaluation, and export of the KawaAI coffee leaf classifier.

Refer to **Section 13** of [`../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf`](../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf)
for the full research plan.

## Shipped MVP model

| Item | Value |
|---|---|
| Architecture | EfficientNetB0 |
| Input | `128 × 128 × 3` float32 |
| Preprocessing | Raw `0..255` float32 (normalization is built into the model) |
| Output | 4-class softmax |
| Class order | `["cerscospora", "healthy", "leaf_rust", "phoma"]` |
| Keras source | `../models/kawaai_disease_model.keras` |
| TFLite export | `../models/kawaai_disease_model.tflite` |
| Android asset | `../android/app/src/main/assets/kawaai_disease_model.tflite` |
| Validation set | `kawaai_mvp_dataset` (4 classes × 7,500 images, outside repo) |

Keep the training spelling `cerscospora`; the app maps it to the display name
Cercospora leaf spot.

The export uses `FULLY_CONNECTED` op version 12, so the Android runtime must be
LiteRT 1.4.2 or newer. The old `org.tensorflow:tensorflow-lite:2.16.1` runtime
cannot load this model.

Confidence bands used by the app: `>= 0.75` HIGH, `>= 0.60` MODERATE, otherwise
INCONCLUSIVE.

## Layout

```
ml/
├── notebooks/      Exploratory work
├── training/       Training scripts and configuration
├── evaluation/     Metrics, confusion matrices, calibration reports
├── data/manifests/ File provenance and split definitions (CSV/Parquet, no images)
└── exports/        Additional TorchScript/ONNX/TFLite artifacts (gitignored)

models/             Current trained model artifacts and plots
```

## Dataset history

The original research inventory covered five classes (Healthy, Leaf Rust, Phoma,
Cercospora, Miner) across Ugandan and JMuBEN collections. The shipped MVP model
uses four classes and its own validation set; do not assume the older metrics
apply to this export.

## Non-negotiables

- Deduplicate (SHA-256 and pHash clusters) **before** splitting; whole clusters
  stay in one split.
- Stratify by class; report metrics overall, per source, and on a cross-source
  holdout.
- Gate releases on macro F1 ≥ 0.85, per-class recall ≥ 0.75, and ECE ≤ 0.10.
- Apply temperature scaling and re-validate confidence thresholds for every
  release.
- Record a model card (intended use, data sources, metrics, limitations) for each
  version.
- Never commit datasets. The current TFLite model is committed intentionally
  because the Android MVP must run offline; keep future artifacts in `ml/exports/`
  unless they are required as app assets.

## Reproducibility

Pin seeds, package versions, and the dataset manifest for every run. A training
result without a committed config and manifest is not accepted.
