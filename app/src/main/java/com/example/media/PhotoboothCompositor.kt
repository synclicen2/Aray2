package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.TemplateEntity
import com.example.data.model.FrameThemePalette
import com.example.data.model.TemplateLayoutType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PhotoboothCompositor(private val context: Context) {

    private val sessionsDir: File by lazy {
        File(context.filesDir, "sessions").apply { mkdirs() }
    }

    private val displayTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.space_grotesk) }
            .getOrNull() ?: Typeface.DEFAULT_BOLD
    }

    private val monoTypeface: Typeface by lazy {
        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }
            .getOrNull() ?: Typeface.MONOSPACE
    }

    suspend fun saveRawPhoto(bytes: ByteArray, sessionStamp: String, shotIndex: Int): File =
        withContext(Dispatchers.IO) {
            val file = File(sessionsDir, "raw_${sessionStamp}_${shotIndex}.jpg")
            FileOutputStream(file).use { it.write(bytes) }
            file
        }

    suspend fun composeAndSave(
        rawPaths: List<String>,
        template: TemplateEntity,
        mirrorPhotos: Boolean,
        sessionStamp: String
    ): File = withContext(Dispatchers.IO) {
        val bitmaps = rawPaths.mapNotNull { path ->
            decodeSampledBitmap(path, maxDimension = 1600)
        }
        val composed = renderComposedBitmap(
            photos = bitmaps,
            template = template,
            mirrorPhotos = mirrorPhotos
        )
        val outFile = File(sessionsDir, "strip_${sessionStamp}.jpg")
        FileOutputStream(outFile).use { stream ->
            composed.compress(Bitmap.CompressFormat.JPEG, 94, stream)
        }
        bitmaps.forEach { it.recycle() }
        composed.recycle()
        outFile
    }

    fun renderComposedBitmap(
        photos: List<Bitmap>,
        template: TemplateEntity,
        mirrorPhotos: Boolean = false
    ): Bitmap {
        val layout = runCatching { TemplateLayoutType.valueOf(template.layoutType) }
            .getOrDefault(TemplateLayoutType.STRIP_3)
        val theme = runCatching { FrameThemePalette.valueOf(template.frameTheme) }
            .getOrDefault(FrameThemePalette.OBSIDIAN)

        val width = layout.widthPx
        val height = layout.heightPx
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Frame background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.backgroundHex.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle outer border stroke
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.borderHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = if (layout.isStrip) 3f else 4f
        }
        val inset = if (layout.isStrip) 14f else 22f
        canvas.drawRoundRect(
            RectF(inset, inset, width - inset, height - inset),
            if (layout.isStrip) 18f else 28f,
            if (layout.isStrip) 18f else 28f,
            borderPaint
        )

        // Compute photo slot rectangles
        val slotRects = computePhotoSlots(layout, width.toFloat(), height.toFloat())
        val cornerRadius = if (layout.isStrip) 16f else 22f
        val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.borderHex.toInt()
            alpha = 110
        }

        slotRects.forEachIndexed { idx, rect ->
            val clipPath = Path().apply {
                addRoundRect(rect, cornerRadius, cornerRadius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            val photo = photos.getOrNull(idx)
            if (photo != null) {
                drawCenterCrop(canvas, photo, rect, mirrorPhotos)
            } else {
                canvas.drawRect(rect, placeholderPaint)
            }
            canvas.restore()

            if (template.showCornerAccent) {
                val frameOutline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = theme.accentHex.toInt()
                    alpha = 120
                    style = Paint.Style.STROKE
                    strokeWidth = if (layout.isStrip) 2f else 3f
                }
                canvas.drawRoundRect(rect, cornerRadius, cornerRadius, frameOutline)
            }
        }

        // Draw footer typography & decorative mark
        val footerTop = slotRects.lastOrNull()?.bottom ?: (height * 0.8f)
        val footerCenterY = footerTop + (height - footerTop) / 2f

        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.accentHex.toInt()
            style = Paint.Style.FILL
        }
        val barWidth = if (layout.isStrip) 68f else 110f
        val barTop = footerTop + (height - footerTop) * 0.16f
        canvas.drawRoundRect(
            RectF(
                (width - barWidth) / 2f,
                barTop,
                (width + barWidth) / 2f,
                barTop + (if (layout.isStrip) 5f else 7f)
            ),
            4f,
            4f,
            accentPaint
        )

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.primaryTextHex.toInt()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(displayTypeface, Typeface.BOLD)
            textSize = if (layout.isStrip) 36f else 56f
            letterSpacing = 0.08f
        }
        val titleText = template.footerTitle.ifBlank { "ALPHABOOTH" }.uppercase(Locale("id", "ID"))
        canvas.drawText(
            titleText,
            width / 2f,
            footerCenterY - (if (layout.isStrip) 8f else 14f),
            titlePaint
        )

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = theme.secondaryTextHex.toInt()
            textAlign = Paint.Align.CENTER
            typeface = monoTypeface
            textSize = if (layout.isStrip) 19f else 28f
            letterSpacing = 0.06f
        }
        val dateStr = if (template.showDate) {
            SimpleDateFormat("dd MMM yyyy", Locale("id", "ID")).format(Date()).uppercase(Locale("id", "ID"))
        } else ""
        val subtitleLine = listOf(template.footerSubtitle.trim(), dateStr)
            .filter { it.isNotBlank() }
            .joinToString(" • ")

        if (subtitleLine.isNotBlank()) {
            canvas.drawText(
                subtitleLine,
                width / 2f,
                footerCenterY + (if (layout.isStrip) 30f else 42f),
                subtitlePaint
            )
        }

        // Corner accent mark (aperture ring)
        if (template.showCornerAccent) {
            val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = theme.accentHex.toInt()
                style = Paint.Style.STROKE
                strokeWidth = if (layout.isStrip) 3f else 4f
            }
            val cx = width / 2f
            val cy = height - (if (layout.isStrip) 50f else 68f)
            val r = if (layout.isStrip) 10f else 14f
            canvas.drawCircle(cx, cy, r, markPaint)
            canvas.drawCircle(cx, cy, r * 0.35f, accentPaint)
        }

        return bitmap
    }

    private fun computePhotoSlots(
        layout: TemplateLayoutType,
        width: Float,
        height: Float
    ): List<RectF> {
        return when (layout) {
            TemplateLayoutType.STRIP_3 -> {
                val padX = 44f
                val padTop = 52f
                val gap = 26f
                val footerH = 270f
                val availH = height - padTop - footerH - gap * 2f
                val slotH = availH / 3f
                (0 until 3).map { i ->
                    val top = padTop + i * (slotH + gap)
                    RectF(padX, top, width - padX, top + slotH)
                }
            }
            TemplateLayoutType.GRID_4R -> {
                val padX = 56f
                val padTop = 64f
                val gap = 28f
                val footerH = 290f
                val slotW = (width - padX * 2f - gap) / 2f
                val slotH = (height - padTop - footerH - gap) / 2f
                listOf(
                    RectF(padX, padTop, padX + slotW, padTop + slotH),
                    RectF(padX + slotW + gap, padTop, width - padX, padTop + slotH),
                    RectF(padX, padTop + slotH + gap, padX + slotW, padTop + slotH * 2f + gap),
                    RectF(
                        padX + slotW + gap,
                        padTop + slotH + gap,
                        width - padX,
                        padTop + slotH * 2f + gap
                    )
                )
            }
            TemplateLayoutType.DUO_4R -> {
                val padX = 64f
                val padTop = 64f
                val gap = 34f
                val footerH = 290f
                val slotH = (height - padTop - footerH - gap) / 2f
                listOf(
                    RectF(padX, padTop, width - padX, padTop + slotH),
                    RectF(padX, padTop + slotH + gap, width - padX, padTop + slotH * 2f + gap)
                )
            }
            TemplateLayoutType.SINGLE_4R -> {
                val padX = 68f
                val padTop = 74f
                val footerH = 310f
                listOf(RectF(padX, padTop, width - padX, height - footerH))
            }
        }
    }

    private fun drawCenterCrop(
        canvas: Canvas,
        source: Bitmap,
        dest: RectF,
        mirror: Boolean
    ) {
        val srcRatio = source.width.toFloat() / source.height.toFloat().coerceAtLeast(1f)
        val dstRatio = dest.width() / dest.height().coerceAtLeast(1f)

        val srcRect = if (srcRatio > dstRatio) {
            val cropW = (source.height * dstRatio).toInt()
            val left = (source.width - cropW) / 2
            Rect(left, 0, left + cropW, source.height)
        } else {
            val cropH = (source.width / dstRatio).toInt()
            val top = (source.height - cropH) / 2
            Rect(0, top, source.width, top + cropH)
        }

        val drawPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (mirror) {
            canvas.save()
            val cx = dest.centerX()
            val matrix = Matrix().apply { postScale(-1f, 1f, cx, dest.centerY()) }
            canvas.concat(matrix)
            canvas.drawBitmap(source, srcRect, dest, drawPaint)
            canvas.restore()
        } else {
            canvas.drawBitmap(source, srcRect, dest, drawPaint)
        }
    }

    private fun decodeSampledBitmap(path: String, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(path, opts)
    }

    suspend fun exportToMediaStore(file: File, displayName: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.jpg")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(
                            MediaStore.Images.Media.RELATIVE_PATH,
                            "${Environment.DIRECTORY_PICTURES}/AlphaBooth"
                        )
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { out ->
                    file.inputStream().use { input -> input.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                true
            }.getOrDefault(false)
        }

    fun shareComposedImage(file: File, title: String) {
        if (!file.exists()) return
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Bagikan hasil AlphaBooth").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
