package com.example.plantcare.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import java.io.File
import kotlin.math.max
import kotlin.math.min

/** The longest side, in pixels, that a plant photo is kept at. Plenty for identification, and small enough to send quickly. */
private const val MAX_PHOTO_SIDE = 1280

/**
 * Sets up the camera for taking a full-resolution plant photo and returns a function that opens it.
 * The system camera app saves the picture to a temporary file that this app shares with it through
 * a FileProvider (see the manifest). When the picture comes back it is shrunk to at most 1280 pixels
 * on its longest side, turned the right way up, and handed to [onPhoto]. The temporary file is then
 * deleted. This replaces the earlier small preview picture, which was too small for identification.
 * @param onPhoto called with the finished photo, only if the user actually took one
 */
@Composable
fun rememberPlantCamera(onPhoto: (Bitmap) -> Unit): () -> Unit {
    val context = LocalContext.current
    // The path survives the screen being recreated while the camera app is open
    var pendingPath by rememberSaveable { mutableStateOf<String?>(null) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        val file = pendingPath?.let { File(it) }
        if (success && file != null) decodePhoto(file)?.let(onPhoto)
        file?.delete()
        pendingPath = null
    }

    return {
        val folder = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(folder, "capture_${System.currentTimeMillis()}.jpg")
        pendingPath = file.path
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        launcher.launch(uri)
    }
}

/**
 * Loads a photo file as a bitmap no larger than [MAX_PHOTO_SIDE] pixels on its longest side. Phone
 * cameras often store the picture sideways with a note saying how to turn it, so the note is read
 * and the picture is rotated to match. Returns null if the file cannot be read.
 */
private fun decodePhoto(file: File): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    // Let the decoder skip pixels while loading, so a 12-megapixel photo never has to fit in memory
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_PHOTO_SIDE) sample *= 2
    val raw = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: return null

    val degrees = when (ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val scale = min(1f, MAX_PHOTO_SIDE.toFloat() / max(raw.width, raw.height))
    val matrix = Matrix().apply { postRotate(degrees); postScale(scale, scale) }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
}