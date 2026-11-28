package com.zora.editor

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import java.io.File
import java.io.FileInputStream

/**
 * Creates a simple adaptive edit locally on the device:
 * images become 3.5 second clips, videos keep their original duration,
 * and all selected items are joined in the order selected.
 */
@androidx.media3.common.util.UnstableApi
class AutoEditEngine(private val context: Context) {
    fun export(
        sources: List<Uri>,
        onStarted: () -> Unit,
        onSuccess: (Uri) -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (sources.isEmpty()) {
            onFailure("Pilih minimal satu foto atau video.")
            return
        }

        val editedItems = try {
            sources.mapNotNull { uri ->
                val mime = context.contentResolver.getType(uri).orEmpty()
                val mediaItem = if (mime.startsWith("image/")) {
                    MediaItem.Builder()
                        .setUri(uri)
                        .setImageDurationMs(3_500)
                        .build()
                } else if (mime.startsWith("video/")) {
                    MediaItem.fromUri(uri)
                } else {
                    null
                }
                mediaItem?.let { item ->
                    EditedMediaItem.Builder(item)
                        .setFrameRate(30)
                        .build()
                }
            }
        } catch (error: Exception) {
            onFailure(error.message ?: "Media tidak dapat dibaca.")
            return
        }

        if (editedItems.isEmpty()) {
            onFailure("Format media tidak didukung. Pilih foto JPG/PNG atau video MP4 yang umum.")
            return
        }

        val outputDir = File(context.cacheDir, "zora_exports").apply { mkdirs() }
        val outputFile = File(outputDir, "ZORA_AUTO_EDIT_${System.currentTimeMillis()}.mp4")
        val sequence = EditedMediaItemSequence.Builder(
            setOf(
                androidx.media3.common.C.TRACK_TYPE_AUDIO,
                androidx.media3.common.C.TRACK_TYPE_VIDEO
            )
        ).addItems(editedItems).build()
        val composition = Composition.Builder(listOf(sequence)).build()

        val listener = object : Transformer.Listener {
            override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                try {
                    onSuccess(publishVideo(outputFile))
                } catch (error: Exception) {
                    onFailure(error.message ?: "Video selesai dibuat, tetapi gagal disimpan ke galeri.")
                }
            }

            override fun onError(
                composition: Composition,
                exportResult: ExportResult,
                exportException: ExportException
            ) {
                outputFile.delete()
                onFailure(exportException.message ?: "Proses ekspor gagal. Coba media lain.")
            }
        }

        try {
            val transformer = Transformer.Builder(context)
                .addListener(listener)
                .build()
            onStarted()
            transformer.start(composition, outputFile.absolutePath)
        } catch (error: Exception) {
            outputFile.delete()
            onFailure(error.message ?: "Tidak dapat memulai proses ekspor.")
        }
    }

    private fun publishVideo(file: File): Uri {
        if (!file.exists() || file.length() == 0L) {
            throw IllegalStateException("File hasil ekspor kosong.")
        }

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
                val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
                resolver.update(uri, done, null, null)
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
