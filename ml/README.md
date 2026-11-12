# Machine learning

Training, evaluation, and export of the KawaAI coffee leaf classifier.

Refer to **Section 13** of [`../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf`](../docs/KawaAI_Mobile_App_Design_Document_v1.0.pdf).

## Layout

```
ml/
├── notebooks/      Exploratory work, including the Kaggle EDA notebook
├── training/       Training scripts and configuration
├── evaluation/     Metrics, confusion matrices, calibration reports
├── data/manifests/ File provenance and split definitions (CSV/Parquet, no images)
└── exports/        TorchScript/ONNX/TFLite artifacts (gitignored)
```

## Dataset

Not stored in this repository. Current inventory:

| Source | Classes | Files | Unreadable |
|---|---|---|---|
| Uganda collection | Healthy (1,179), Leaf Rust (1,033), Phoma (1,110) | 3,322 | 102 |
| JMuBEN collection | Healthy (18,983), Leaf Rust (8,336), Phoma (6,571), Cercospora (7,681), Miner (16,978) | 58,549 | 0 |
| **Total** | **5 classes** | **61,871** | **102** |

Valid after cleaning: **61,769** images.

## Non-negotiables

- Deduplicate (SHA-256 and pHash clusters) **before** splitting; whole clusters stay in one split.
- Stratify by class; report metrics overall, per source, and on a cross-source holdout.
- Gate releases on macro F1 ≥ 0.85, per-class recall ≥ 0.75, and ECE ≤ 0.10.
- Apply temperature scaling and re-validate confidence thresholds for every release.
- Record a model card (intended use, data sources, metrics, limitations) for each version.
- Never commit datasets or model binaries.

## Reproducibility

Pin seeds, package versions, and the dataset manifest for every run. A training result without a committed config and manifest is not accepted.
