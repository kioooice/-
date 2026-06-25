package com.openclaw.brain.data

import java.net.URI
import java.security.MessageDigest

data class CaptureDraft(
    val kind: ItemKind,
    val title: String,
    val content: String,
    val sourceUrl: String = "",
    val sourcePath: String = "",
    val fingerprint: String,
)

object CaptureClassifier {
    fun fromText(input: String): CaptureDraft {
        val trimmed = input.trim()
        val url = trimmed.takeIf(::isHttpUrl).orEmpty()
        val kind = if (url.isNotEmpty()) ItemKind.Link else ItemKind.Text
        val title = if (kind == ItemKind.Link) {
            runCatching { URI(url).host.removePrefix("www.") }.getOrNull()?.ifBlank { null } ?: url
        } else {
            trimmed.lineSequence().firstOrNull()?.take(64).orEmpty()
        }.ifBlank { "未命名文本" }
        return CaptureDraft(
            kind = kind,
            title = title,
            content = trimmed,
            sourceUrl = url,
            fingerprint = fingerprint(kind, if (url.isNotEmpty()) url else trimmed),
        )
    }

    fun fromStoredFile(displayName: String, localPath: String, mimeType: String?): CaptureDraft {
        val kind = if (mimeType?.startsWith("image/") == true) ItemKind.Image else ItemKind.File
        val title = displayName.ifBlank { if (kind == ItemKind.Image) "分享图片" else "分享文件" }
        return CaptureDraft(
            kind = kind,
            title = title,
            content = localPath,
            sourcePath = localPath,
            fingerprint = fingerprint(kind, localPath),
        )
    }

    private fun isHttpUrl(value: String): Boolean {
        return runCatching {
            val uri = URI(value)
            uri.scheme == "http" || uri.scheme == "https"
        }.getOrDefault(false)
    }

    private fun fingerprint(kind: ItemKind, value: String): String {
        val input = "${kind.storageValue}:${value.trim()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString(separator = "") { byte -> "%02x".format(byte) }
    }
}
