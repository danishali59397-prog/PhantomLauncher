package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Adaptive RAM LruCache (16MB Lite / 32MB Ultra) backed by styled 128x128 WebP files in cacheDir/icons_<style>/.
 * All icon styling, decoding, and disk writes run strictly on Dispatchers.IO.
 */
class IconCacheManager(private val context: Context) {

    companion object {
        const val ICON_SIZE_PX = 128
        private const val LITE_CACHE_BYTES = 16 * 1024 * 1024
        private const val ULTRA_CACHE_BYTES = 32 * 1024 * 1024
        private const val WEBP_QUALITY = 84
    }

    private val customIconsDir: File by lazy {
        File(context.filesDir, "custom_icons").apply { if (!exists()) mkdirs() }
    }

    @Volatile
    private var maxBytes: Int = LITE_CACHE_BYTES

    private val memoryCache = object : LruCache<String, ImageBitmap>(ULTRA_CACHE_BYTES) {
        override fun sizeOf(key: String, value: ImageBitmap): Int {
            return (value.width * value.height * 4).coerceAtLeast(1)
        }
    }

    fun setUltraMode(isUltra: Boolean) {
        val next = if (isUltra) ULTRA_CACHE_BYTES else LITE_CACHE_BYTES
        maxBytes = next
        memoryCache.resize(next)
    }

    private fun safeFileName(packageName: String): String {
        return packageName.replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".webp"
    }

    private fun styleFolderName(style: IconStyleOption, accentArgb: Int): String {
        return when (style) {
            IconStyleOption.ORIGINAL -> "icons"
            IconStyleOption.FROSTED_GLASS -> "icons_glass"
            IconStyleOption.OBSIDIAN_METALLIC -> "icons_metallic_${accentHex(accentArgb)}"
            IconStyleOption.MONOCHROME -> "icons_mono_${accentHex(accentArgb)}"
        }
    }

    private fun accentHex(argb: Int): String = String.format("%06X", 0xFFFFFF and argb)

    private fun cacheKey(
        packageName: String,
        customIconPath: String?,
        style: IconStyleOption,
        accentArgb: Int,
    ): String {
        val base = if (!customIconPath.isNullOrEmpty()) "$packageName|c|$customIconPath" else packageName
        return "$base|${style.key}|${if (style == IconStyleOption.ORIGINAL || style == IconStyleOption.FROSTED_GLASS) "" else accentHex(accentArgb)}"
    }

    fun getCachedFromMemory(
        packageName: String,
        customIconPath: String? = null,
        style: IconStyleOption = IconStyleOption.ORIGINAL,
        accentArgb: Int = 0xFF00E5FF.toInt(),
    ): ImageBitmap? {
        return memoryCache.get(cacheKey(packageName, customIconPath, style, accentArgb))
    }

    suspend fun loadIcon(
        packageName: String,
        customIconPath: String? = null,
        style: IconStyleOption = IconStyleOption.ORIGINAL,
        accentArgb: Int = 0xFF00E5FF.toInt(),
    ): ImageBitmap? = withContext(Dispatchers.IO) {
        val key = cacheKey(packageName, customIconPath, style, accentArgb)
        memoryCache.get(key)?.let { return@withContext it }

        // Custom gallery icon bypasses universal styler so user photos remain clean
        if (!customIconPath.isNullOrEmpty()) {
            val customFile = File(customIconPath)
            if (customFile.exists()) {
                decodeBitmapFile(customFile)?.let { bmp ->
                    val img = bmp.asImageBitmap()
                    memoryCache.put(key, img)
                    return@withContext img
                }
            }
        }

        // Check styled disk WebP cache
        val styleDir = File(context.cacheDir, styleFolderName(style, accentArgb)).apply {
            if (!exists()) mkdirs()
        }
        val styledFile = File(styleDir, safeFileName(packageName))
        if (styledFile.exists()) {
            decodeBitmapFile(styledFile)?.let { bmp ->
                val img = bmp.asImageBitmap()
                memoryCache.put(key, img)
                return@withContext img
            }
        }

        // Obtain base 128x128 original icon (disk cache first, else PackageManager)
        val baseDir = File(context.cacheDir, "icons").apply { if (!exists()) mkdirs() }
        val baseFile = File(baseDir, safeFileName(packageName))
        val baseBitmap = (if (baseFile.exists()) decodeBitmapFile(baseFile) else null)
            ?: runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bmp = drawableTo128Bitmap(drawable)
                saveWebp(bmp, baseFile)
                bmp
            }.getOrNull()
            ?: return@withContext null

        val finalBitmap = if (style == IconStyleOption.ORIGINAL) {
            baseBitmap
        } else {
            val styled = applyStyle(baseBitmap, style, accentArgb)
            if (styled !== baseBitmap) baseBitmap.recycle()
            saveWebp(styled, styledFile)
            styled
        }

        val imageBitmap = finalBitmap.asImageBitmap()
        memoryCache.put(key, imageBitmap)
        imageBitmap
    }

    private fun applyStyle(src: Bitmap, style: IconStyleOption, accentArgb: Int): Bitmap {
        val out = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val size = ICON_SIZE_PX.toFloat()
        val full = RectF(2f, 2f, size - 2f, size - 2f)
        val radius = size * 0.28f

        when (style) {
            IconStyleOption.ORIGINAL -> canvas.drawBitmap(src, 0f, 0f, null)

            IconStyleOption.OBSIDIAN_METALLIC -> {
                // Dark carbon-metallic backing
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, size, size,
                        Color.parseColor("#1D232E"),
                        Color.parseColor("#0B0E14"),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(full, radius, radius, bgPaint)

                // Draw scaled inner icon inside metallic frame
                val pad = size * 0.17f
                val dst = RectF(pad, pad, size - pad, size - pad)
                canvas.drawBitmap(src, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

                // Razor-thin accent rim
                val rimColor = Color.argb(175, Color.red(accentArgb), Color.green(accentArgb), Color.blue(accentArgb))
                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 3f
                    color = rimColor
                }
                canvas.drawRoundRect(RectF(3f, 3f, size - 3f, size - 3f), radius, radius, rimPaint)
            }

            IconStyleOption.MONOCHROME -> {
                // Deep luxury carbon base matching theme
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, size,
                        Color.parseColor("#181B22"),
                        Color.parseColor("#0A0C10"),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(full, radius, radius, bgPaint)

                // Lightweight ColorMatrix monochrome duotone synced to active theme accent
                val r = Color.red(accentArgb) / 255f
                val g = Color.green(accentArgb) / 255f
                val b = Color.blue(accentArgb) / 255f
                val monoMatrix = ColorMatrix(
                    floatArrayOf(
                        0.299f * r, 0.587f * r, 0.114f * r, 0f, r * 18f,
                        0.299f * g, 0.587f * g, 0.114f * g, 0f, g * 18f,
                        0.299f * b, 0.587f * b, 0.114f * b, 0f, b * 18f,
                        0f, 0f, 0f, 1f, 0f,
                    ),
                )
                val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(monoMatrix)
                }
                val pad = size * 0.16f
                canvas.drawBitmap(src, null, RectF(pad, pad, size - pad, size - pad), iconPaint)

                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    color = Color.argb(120, Color.red(accentArgb), Color.green(accentArgb), Color.blue(accentArgb))
                }
                canvas.drawRoundRect(RectF(3f, 3f, size - 3f, size - 3f), radius, radius, rimPaint)
            }

            IconStyleOption.FROSTED_GLASS -> {
                val glassBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, size,
                        Color.argb(115, 226, 238, 255),
                        Color.argb(58, 30, 41, 59),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(full, radius, radius, glassBg)

                val pad = size * 0.16f
                canvas.drawBitmap(src, null, RectF(pad, pad, size - pad, size - pad), Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

                // Specular top sheen
                val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, size * 0.48f,
                        Color.argb(90, 255, 255, 255),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                }
                canvas.drawRoundRect(full, radius, radius, sheenPaint)

                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = 2.5f
                    shader = LinearGradient(
                        0f, 0f, 0f, size,
                        Color.argb(150, 255, 255, 255),
                        Color.argb(35, 148, 163, 184),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRoundRect(RectF(3f, 3f, size - 3f, size - 3f), radius, radius, rimPaint)
            }
        }
        return out
    }

    suspend fun saveCustomIconFromUri(packageName: String, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, ICON_SIZE_PX)
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                val scaled = centerCropAndScale(raw, ICON_SIZE_PX)
                if (raw !== scaled) raw.recycle()

                val file = File(customIconsDir, "${safeFileName(packageName).removeSuffix(".webp")}_${System.currentTimeMillis()}.webp")
                saveWebp(scaled, file)
                val path = file.absolutePath
                memoryCache.put(cacheKey(packageName, path, IconStyleOption.ORIGINAL, 0), scaled.asImageBitmap())
                path
            }.getOrNull()
        }

    suspend fun deleteCustomIconFile(path: String?) = withContext(Dispatchers.IO) {
        if (path.isNullOrEmpty()) return@withContext
        runCatching { File(path).delete() }
    }

    fun evictPackage(packageName: String) {
        val snapshot = memoryCache.snapshot().keys
        for (key in snapshot) {
            if (key.startsWith("$packageName|")) {
                memoryCache.remove(key)
            }
        }
        val fname = safeFileName(packageName)
        context.cacheDir.listFiles { f -> f.isDirectory && f.name.startsWith("icons") }
            ?.forEach { dir -> runCatching { File(dir, fname).delete() } }
    }

    fun clearMemory() {
        memoryCache.evictAll()
    }

    suspend fun getDiskCacheSizeKb(): Long = withContext(Dispatchers.IO) {
        var totalBytes = 0L
        context.cacheDir.listFiles { f -> f.isDirectory && f.name.startsWith("icons") }
            ?.forEach { dir ->
                totalBytes += dir.listFiles()?.sumOf { it.length() } ?: 0L
            }
        totalBytes / 1024L
    }

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        memoryCache.evictAll()
        context.cacheDir.listFiles { f -> f.isDirectory && f.name.startsWith("icons") }
            ?.forEach { dir ->
                dir.listFiles()?.forEach { runCatching { it.delete() } }
            }
    }

    private fun decodeBitmapFile(file: File): Bitmap? = runCatching {
        BitmapFactory.decodeFile(file.absolutePath)
    }.getOrNull()

    private fun drawableTo128Bitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            if (src.width == ICON_SIZE_PX && src.height == ICON_SIZE_PX) {
                return src.copy(Bitmap.Config.ARGB_8888, false)
            }
            return Bitmap.createScaledBitmap(src, ICON_SIZE_PX, ICON_SIZE_PX, true)
        }
        val bitmap = Bitmap.createBitmap(ICON_SIZE_PX, ICON_SIZE_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun centerCropAndScale(src: Bitmap, targetPx: Int): Bitmap {
        val minDim = minOf(src.width, src.height)
        val x = (src.width - minDim) / 2
        val y = (src.height - minDim) / 2
        val cropped = if (src.width != src.height) {
            Bitmap.createBitmap(src, x, y, minDim, minDim)
        } else {
            src
        }
        val scaled = Bitmap.createScaledBitmap(cropped, targetPx, targetPx, true)
        if (cropped !== src && cropped !== scaled) cropped.recycle()
        return scaled
    }

    private fun calculateInSampleSize(width: Int, height: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (height > reqSize || width > reqSize) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while (halfHeight / inSampleSize >= reqSize && halfWidth / inSampleSize >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    @Suppress("DEPRECATION")
    private fun saveWebp(bitmap: Bitmap, dest: File) {
        runCatching {
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                Bitmap.CompressFormat.WEBP
            }
            FileOutputStream(dest).use { out ->
                bitmap.compress(format, WEBP_QUALITY, out)
            }
        }
    }
}
