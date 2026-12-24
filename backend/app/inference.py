from __future__ import annotations

import io
from dataclasses import dataclass

import numpy as np
from PIL import Image


@dataclass(frozen=True)
class Prediction:
    condition: str  # snake_case class id, e.g. "coffee_leaf_rust"
    confidence: float
    probabilities: dict[str, float]


def to_api_label(class_name: str) -> str:
    return class_name.lower()


class InvalidImageError(ValueError):
    """The uploaded bytes are not a readable image."""


def preprocess(image_bytes: bytes, image_size: int) -> np.ndarray:
    """Decode, convert to RGB, resize; returns a (1, H, W, 3) float32 batch.

    Matches the evaluation pipeline in evaluate_student.py (raw 0..255 values
    passed through EfficientNet's preprocess_input).
    """
    try:
        img = Image.open(io.BytesIO(image_bytes)).convert("RGB").resize((image_size, image_size))
    except Exception as exc:  # PIL raises several exception types for bad input
        raise InvalidImageError("could not decode image") from exc
    arr = np.asarray(img, dtype=np.float32)[None, ...]
    import tensorflow as tf  # imported lazily so the API can start without TF loaded

    return np.asarray(tf.keras.applications.efficientnet.preprocess_input(arr), dtype=np.float32)


class Classifier:
    """Wraps the Keras model. Loaded once per process."""

    def __init__(self, model_path, class_names: list[str], image_size: int):
        import tensorflow as tf

        self._model = tf.keras.models.load_model(str(model_path), compile=False)
        self.class_names = class_names
        self.image_size = image_size
        if self._model.output_shape[-1] != len(class_names):
            raise ValueError(
                f"Model has {self._model.output_shape[-1]} outputs but {len(class_names)} class names"
            )

    def predict(self, image_bytes: bytes) -> Prediction:
        batch = preprocess(image_bytes, self.image_size)
        probs = self._model.predict(batch, verbose=0)[0]
        idx = int(np.argmax(probs))
        return Prediction(
            condition=to_api_label(self.class_names[idx]),
            confidence=float(probs[idx]),
            probabilities={to_api_label(c): float(p) for c, p in zip(self.class_names, probs)},
        )


def confidence_band(confidence: float, high: float, low: float) -> str:
    if confidence >= high:
        return "HIGH"
    if confidence >= low:
        return "MODERATE"
    return "INCONCLUSIVE"
