package com.openclaw.brain.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import java.io.File

object SharedCaptureHandler {
    suspend fun captureIntent(context: Context, intent: Intent, repository: BrainRepository, boxId: Long): Int {
        val drafts = when (intent.action) {
            Intent.ACTION_SEND -> singleDraft(context, intent)?.let(::listOf).orEmpty()
            Intent.ACTION_SEND_MULTIPLE -> multipleDrafts(context, intent)
            else -> emptyList()
        }
        return drafts.count { repository.capture(boxId, it) }
    }

    private fun singleDraft(context: Context, intent: Intent): CaptureDraft? {
        val text = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (!text.isNullOrBlank()) return CaptureClassifier.fromText(text)
        val stream = intent.streamExtra() ?: return null
        return fileDraft(context, stream)
    }

    private fun multipleDrafts(context: Context, intent: Intent): List<CaptureDraft> {
        val streams = intent.streamExtras()
        return streams.mapNotNull { fileDraft(context, it) }
    }

    private fun fileDraft(context: Context, uri: Uri): CaptureDraft? {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)
        val displayName = displayName(context, uri)
        val target = File(context.filesDir, "captures").also { it.mkdirs() }
        val safeName = sanitize(displayName.ifBlank { "shared-${System.currentTimeMillis()}" })
        val file = uniqueFile(target, safeName)
        resolver.openInputStream(uri)?.use { input ->
            file.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        return CaptureClassifier.fromStoredFile(displayName, file.absolutePath, mimeType)
    }

    private fun displayName(context: Context, uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index).orEmpty()
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: ""
    }

    private fun sanitize(value: String): String {
        return value.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "shared-file" }
    }

    private fun uniqueFile(directory: File, name: String): File {
        var candidate = File(directory, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.', name)
        val extension = name.substringAfterLast('.', "")
        var index = 1
        while (candidate.exists()) {
            val nextName = if (extension.isBlank()) "$base-$index" else "$base-$index.$extension"
            candidate = File(directory, nextName)
            index += 1
        }
        return candidate
    }

    private fun Intent.streamExtra(): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
        }
    }

    private fun Intent.streamExtras(): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
        } else {
            @Suppress("DEPRECATION")
            getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM).orEmpty()
        }
    }
}
