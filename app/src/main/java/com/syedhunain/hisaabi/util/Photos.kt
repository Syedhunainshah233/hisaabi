package com.syedhunain.hisaabi.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import kotlin.math.max

/**
 * Bill photos. They are copied (shrunk to about 1600px) into the app's private folder and never
 * leave the phone. Only the file name is kept in the entry.
 */
object Photos {
    private const val MAX_SIDE = 1600

    private fun dir(ctx: Context): File = File(ctx.filesDir, "photos").apply { mkdirs() }

    fun file(ctx: Context, name: String): File = File(dir(ctx), name)

    private fun cameraFile(ctx: Context): File =
        File(File(ctx.cacheDir, "camera").apply { mkdirs() }, "capture.jpg")

    /** Where the camera app should save a new picture (shared with it through our FileProvider). */
    fun cameraUri(ctx: Context): Uri {
        val f = cameraFile(ctx)
        f.delete()
        return FileProvider.getUriForFile(ctx, ctx.packageName + ".fileprovider", f)
    }

    fun importCamera(ctx: Context): String? = importFrom(ctx, Uri.fromFile(cameraFile(ctx)))
        .also { cameraFile(ctx).delete() }

    /** Copies and shrinks an image into the photos folder. Returns the new file name. */
    fun importFrom(ctx: Context, uri: Uri): String? = runCatching {
        val resolver = ctx.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return@runCatching null
        val rotation = resolver.openInputStream(uri)?.use {
            when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
        val scale = MAX_SIDE.toFloat() / max(decoded.width, decoded.height)
        val m = Matrix()
        if (scale < 1f) m.postScale(scale, scale)
        if (rotation != 0f) m.postRotate(rotation)
        val out = if (m.isIdentity) decoded else
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
        val name = "bill_${System.currentTimeMillis()}.jpg"
        file(ctx, name).outputStream().use { out.compress(Bitmap.CompressFormat.JPEG, 82, it) }
        name
    }.getOrNull()

    fun delete(ctx: Context, name: String) {
        if (name.isNotBlank()) runCatching { file(ctx, name).delete() }
    }

    /** Loads a photo for display, shrunk to about [maxPx] on its longer side. Null if missing. */
    fun load(ctx: Context, name: String, maxPx: Int): ImageBitmap? = runCatching {
        if (name.isBlank()) return@runCatching null
        val f = file(ctx, name)
        if (!f.exists()) return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, bounds)
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxPx) sample *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = sample })?.asImageBitmap()
    }.getOrNull()
}
