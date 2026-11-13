package com.kawaai.app.core.ml

import android.content.Context
import android.graphics.Bitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import org.tensorflow.lite.Interpreter
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class Prediction(val className: String, val probability: Float)

data class ClassificationResult(
    val predictions: List<Prediction>,
    val modelVersion: String,
) {
    val top: Prediction get() = predictions.first()
}

/**
 * On-device classifier for the trained KawaAI EfficientNetB0 model.
 *
 * Training contract (see ml/README.md and the training notebook):
 *  - input: 128 x 128 RGB, raw 0..255 float32 (normalization is inside the model)
 *  - output: softmax over ["cerscospora", "healthy", "leaf_rust", "phoma"]
 */
@Singleton
class DiseaseClassifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        private const val MODEL_ASSET = "kawaai_disease_model.tflite"
        private const val INPUT_SIZE = 128
        const val MODEL_VERSION = "efficientnetb0-128-tflite-v1"
        private val classNames = listOf("cerscospora", "healthy", "leaf_rust", "phoma")
    }

    private val interpreterDelegate = lazy {
        val bytes = context.assets.open(MODEL_ASSET).use { it.readBytes() }
        val buffer = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        buffer.put(bytes)
        buffer.rewind()
        Interpreter(buffer, Interpreter.Options().apply { setNumThreads(4) })
    }

    private val interpreter: Interpreter by interpreterDelegate

    @Synchronized
    fun classify(bitmap: Bitmap): ClassificationResult {
        val input = toInput(bitmap)
        val output = Array(1) { FloatArray(classNames.size) }
        interpreter.run(input, output)

        val predictions = output[0]
            .mapIndexed { index, probability -> Prediction(classNames[index], probability.coerceIn(0f, 1f)) }
            .sortedByDescending { it.probability }

        return ClassificationResult(predictions, MODEL_VERSION)
    }

    fun close() {
        if (interpreterDelegate.isInitialized()) interpreter.close()
    }

    private fun toInput(bitmap: Bitmap): ByteBuffer {
        val scaled = Bitmap.createScaledBitmap(bitmap, INPUT_SIZE, INPUT_SIZE, true)
        val pixels = IntArray(INPUT_SIZE * INPUT_SIZE)
        scaled.getPixels(pixels, 0, INPUT_SIZE, 0, 0, INPUT_SIZE, INPUT_SIZE)
        if (scaled !== bitmap) scaled.recycle()

        val buffer = ByteBuffer.allocateDirect(INPUT_SIZE * INPUT_SIZE * 3 * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())

        for (pixel in pixels) {
            val r = (pixel shr 16) and 0xFF
            val g = (pixel shr 8) and 0xFF
            val b = pixel and 0xFF
            buffer.putFloat(r.toFloat())
            buffer.putFloat(g.toFloat())
            buffer.putFloat(b.toFloat())
        }
        buffer.rewind()
        return buffer
    }
}

fun confidencePercent(probability: Float): Int = (probability * 100).roundToInt()
