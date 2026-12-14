package com.intellinote.app.ui.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlin.math.max

enum class MediaAction { IMAGE, DRAW, RECORD }

// These files must never be copied into the user's cloud backup.
internal fun noteDirectory(context: Context, padId: Long) = File(context.noBackupFilesDir, "notes/$padId")

internal fun File.attachments() = listFiles().orEmpty().filter {
    it.extension in setOf("image", "png", "m4a")
}.sortedByDescending { it.lastModified() }

fun hasNoteMedia(context: Context, padId: Long) = noteDirectory(context, padId).attachments().isNotEmpty()

internal fun File.draft(): File {
    if (!isDirectory && !mkdirs()) throw IOException("Cannot open attachment directory")
    return File.createTempFile("note-", ".tmp", this)
}

internal fun File.publish(extension: String): File {
    val target = File(parentFile, "$nameWithoutExtension.$extension")
    if (!renameTo(target)) throw IOException("Cannot save attachment")
    return target
}

internal fun File.addImage(context: Context, uri: Uri): File {
    val file = draft()
    try {
        context.contentResolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IOException("Cannot read photo")
        // Validate the picked image before making it visible in the note.
        file.decodeImage(128).recycle()
        return file.publish("image")
    } finally {
        file.delete()
    }
}

internal fun File.decodeImage(limit: Int): Bitmap {
    val options = BitmapFactory.Options().also { it.inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, options)
    options.inJustDecodeBounds = false
    options.inSampleSize = 1
    while (max(options.outWidth, options.outHeight) / options.inSampleSize > limit * 1.5f) options.inSampleSize *= 2
    val image = BitmapFactory.decodeFile(path, options) ?: throw IOException("Invalid photo")
    val orientation = runCatching {
        ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    val rotation = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90, ExifInterface.ORIENTATION_TRANSPOSE -> 90f
        ExifInterface.ORIENTATION_ROTATE_180, ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180f
        ExifInterface.ORIENTATION_ROTATE_270, ExifInterface.ORIENTATION_TRANSVERSE -> 270f
        else -> 0f
    }
    val flip = orientation in listOf(ExifInterface.ORIENTATION_FLIP_HORIZONTAL, ExifInterface.ORIENTATION_FLIP_VERTICAL,
        ExifInterface.ORIENTATION_TRANSPOSE, ExifInterface.ORIENTATION_TRANSVERSE)
    if (!flip && rotation == 0f) return image
    val transform = Matrix().apply {
        setRotate(rotation)
        if (flip) postScale(-1f, 1f)
    }
    return Bitmap.createBitmap(image, 0, 0, image.width, image.height, transform, true)
}
