package com.zora.editor

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.LinearGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.SpannableString
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.effect.Presentation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.TextOverlay
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.RgbFilter
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import java.io.FileInputStream

@androidx.media3.common.util.UnstableApi
class AutoEditEngine(private val context: Context) {
    fun export(
        sources: List<Uri>,
        quality: String = "1080p",
        ratio: String = "9:16",
        filter: String = "Normal",
        photoDurationSeconds: Int = 4,
        soundtrack: Uri? = null,
        introTitle: String = "",
        overlayText: String = "",
        onStarted: () -> Unit,
        onSuccess: (Uri) -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (sources.isEmpty()) {
            onFailure("Pilih minimal satu foto atau video.")
            return
        }
        val (width, height) = when (ratio) {
            "16:9" -> if (quality == "720p") 1280 to 720 else 1920 to 1080
            "1:1" -> if (quality == "720p") 720 to 720 else 1080 to 1080
            else -> if (quality == "720p") 720 to 1280 else 1080 to 1920
        }
        val videoEffects = buildList {
            add(Presentation.createForWidthAndHeight(width, height, Presentation.LAYOUT_SCALE_TO_FIT))
            if (filter == "Hitam putih") add(RgbFilter.createGrayscaleFilter())
            if (overlayText.isNotBlank()) add(OverlayEffect(listOf(TextOverlay.createStaticTextOverlay(SpannableString(overlayText.trim())))))
        }
        val introFile = if (introTitle.isNotBlank()) createIntroCard(introTitle.trim(), width, height) else null
        val editedItems = try {
            val clips = sources.mapNotNull { uri ->
                val mime = context.contentResolver.getType(uri).orEmpty()
                val item = when {
                    mime.startsWith("image/") -> MediaItem.Builder().setUri(uri).setImageDurationMs(photoDurationSeconds * 1_000L).build()
                    mime.startsWith("video/") -> MediaItem.fromUri(uri)
                    else -> null
                }
                item?.let {
                    val clipEffects = if (mime.startsWith("image/")) {
                        videoEffects + MatrixTransformation { presentationTimeUs ->
                            val progress = (presentationTimeUs.toFloat() / (photoDurationSeconds * 1_000_000f)).coerceIn(0f, 1f)
                            val zoom = 1f + 0.06f * progress
                            Matrix().apply { postScale(zoom, zoom, width / 2f, height / 2f) }
                        }
                    } else videoEffects
                    EditedMediaItem.Builder(it).setFrameRate(30)
                        .setEffects(Effects(emptyList(), clipEffects)).build()
                }
            }
            if (introFile != null) {
                val introMedia = MediaItem.Builder().setUri(Uri.fromFile(introFile))
                    .setImageDurationMs(photoDurationSeconds * 1_000L).build()
                val introEffects = Effects(emptyList(), videoEffects)
                clips.toMutableList().apply {
                    add(0, EditedMediaItem.Builder(introMedia).setFrameRate(30).setEffects(introEffects).build())
                }
            } else clips
        } catch (error: Exception) {
            introFile?.delete()
            onFailure(error.message ?: "Media tidak dapat dibaca.")
            return
        }
        if (editedItems.isEmpty()) {
            onFailure("Format media tidak didukung. Pilih foto JPG/PNG atau video yang umum.")
            return
        }
        val outputDir = File(context.cacheDir, "zora_exports").apply { mkdirs() }
        val outputFile = File(outputDir, "ZORA_AUTO_EDIT_${System.currentTimeMillis()}.mp4")
        val videoSequence = EditedMediaItemSequence.Builder(editedItems).build()
        val sequences = mutableListOf(videoSequence)
        if (soundtrack != null) {
            val audioItem = EditedMediaItem.Builder(MediaItem.fromUri(soundtrack)).build()
            val musicSequence = EditedMediaItemSequence.Builder(listOf(audioItem))
                .experimentalSetForceAudioTrack(true)
                .setIsLooping(true)
                .build()
            sequences.add(musicSequence)
        }
        val composition = Composition.Builder(sequences).build()
        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                introFile?.delete()
                try { onSuccess(publishVideo(outputFile)) }
                catch (error: Exception) { onFailure(error.message ?: "Gagal menyimpan video ke galeri.") }
            }
            override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                outputFile.delete()
                introFile?.delete()
                onFailure(exportException.message ?: "Proses ekspor gagal. Coba media lain.")
            }
        }
        try {
            val transformer = Transformer.Builder(context).addListener(listener).build()
            onStarted()
            transformer.start(composition, outputFile.absolutePath)
        } catch (error: Exception) {
            outputFile.delete()
            onFailure(error.message ?: "Tidak dapat memulai proses ekspor.")
        }
    }

    private fun createIntroCard(title: String, width: Int, height: Int): File {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, width.toFloat(), height.toFloat(),
            intArrayOf(AndroidColor.rgb(7, 19, 33), AndroidColor.rgb(20, 65, 87), AndroidColor.rgb(7, 19, 33)),
            null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        paint.color = AndroidColor.rgb(66, 221, 245)
        paint.textSize = width * 0.035f
        paint.typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("ZORA EDITOR", width / 2f, height * 0.39f, paint)
        paint.color = AndroidColor.WHITE
        paint.textSize = width * 0.065f
        paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
        val maxWidth = width * 0.82f
        val words = title.split(" ")
        val lines = mutableListOf<String>()
        var line = ""
        for (word in words) {
            val candidate = if (line.isEmpty()) word else "$line $word"
            if (paint.measureText(candidate) > maxWidth && line.isNotEmpty()) {
                lines.add(line)
                line = word
            } else line = candidate
        }
        if (line.isNotEmpty()) lines.add(line)
        val lineHeight = paint.textSize * 1.25f
        val startY = height * 0.52f - (lines.size - 1) * lineHeight / 2f
        lines.forEachIndexed { index, value -> canvas.drawText(value, width / 2f, startY + index * lineHeight, paint) }
        val file = File(context.cacheDir, "zora_intro_${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file
    }

    private fun publishVideo(file: File): Uri {
        if (!file.exists() || file.length() == 0L) throw IllegalStateException("File hasil ekspor kosong.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, file.name)
                put(MediaStore.Video.Media.MIME_TYPE, MimeTypes.VIDEO_MP4)
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/ZORA EDITOR")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Tidak bisa membuat file di galeri.")
            try {
                resolver.openOutputStream(uri)?.use { output ->
                    FileInputStream(file).use { input -> input.copyTo(output) }
                } ?: throw IllegalStateException("Tidak bisa menulis video.")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }, null, null)
                file.delete()
                return uri
            } catch (error: Exception) {
                resolver.delete(uri, null, null)
                throw error
            }
        }
        val folder = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)
            ?: throw IllegalStateException("Penyimpanan video tidak tersedia.")
        val destination = File(folder, file.name)
        file.copyTo(destination, overwrite = true)
        file.delete()
        return Uri.fromFile(destination)
    }
}
