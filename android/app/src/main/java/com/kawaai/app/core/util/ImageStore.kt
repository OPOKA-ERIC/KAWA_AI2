package com.kawaai.app.core.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ImageStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    companion object {
        private const val MAX_EDGE = 1024
        private const val JPEG_QUALITY = 88
    }

    val authority: String get() = "${context.packageName}.fileprovider"

    private val scansDir: File
        get() = File(context.filesDir, "scans").apply { mkdirs() }

    fun newCaptureFile(): File =
        File(scansDir, "scan_${UUID.randomUUID()}.jpg").apply { createNewFile() }

    fun importFromUri(uri: Uri): File {
        val target = File(scansDir, "scan_${UUID.randomUUID()}.jpg")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalArgumentException("Could not read the selected image")

            val bitmap = decodeSampled(target, MAX_EDGE)
                ?: throw IllegalArgumentException("Could not read the selected image")
            try {
                writeJpeg(bitmap, target)
            } finally {
                bitmap.recycle()
            }
            return target
        } catch (throwable: Throwable) {
            target.delete()
            throw throwable
        }
    }

    fun normaliseCapturedFile(file: File) {
        if (!file.exists() || file.length() == 0L) {
            throw IllegalStateException("The camera did not return a photo")
        }
        val bitmap = decodeSampled(file, MAX_EDGE) ?: return
        writeJpeg(bitmap, file)
        bitmap.recycle()
    }

    fun loadBitmap(path: String, maxEdge: Int = MAX_EDGE): Bitmap? {
        val file = File(path)
        if (!file.exists()) return null
        return decodeSampled(file, maxEdge)
    }

    fun delete(path: String) {
        runCatching { File(path).delete() }
    }

    private fun decodeSampled(file: File, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        return applyExifRotation(decoded, file)
    }

    private fun sampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var sample = 1
        while (width / sample > maxEdge || height / sample > maxEdge) sample *= 2
        return sample
    }

    private fun applyExifRotation(bitmap: Bitmap, file: File): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        return rotate(bitmap, orientation)
    }

    private fun rotate(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun writeJpeg(bitmap: Bitmap, target: File) {
        target.parentFile?.mkdirs()
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
    }
}
