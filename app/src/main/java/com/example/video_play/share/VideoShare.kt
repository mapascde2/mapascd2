package com.example.video_play.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit

object VideoShare {

    private val client = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.MINUTES)
        .writeTimeout(10, TimeUnit.MINUTES)
        .build()

    suspend fun downloadAndShareVideoFile(
        context: Context,
        url: String,
        displayName: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            val ext = extensionFromUrl(displayName, url)
            val outFile = File(dir, "share_${System.currentTimeMillis()}.$ext")
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("HTTP ${response.code}")
                val body = response.body ?: error("Sin cuerpo")
                body.byteStream().use { input ->
                    outFile.outputStream().use { output -> input.copyTo(output) }
                }
            }
            val mime = mimeForExtension(ext)
            shareVideoFile(context, outFile, displayName, mime)
        }
    }

    private fun shareVideoFile(context: Context, file: File, title: String, mime: String) {
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newUri(context.contentResolver, title, uri)
        }
        context.startActivity(Intent.createChooser(send, "Compartir vídeo"))
    }

    private fun extensionFromUrl(displayName: String, url: String): String {
        val fromName = displayName.substringAfterLast('.', "").lowercase()
        if (fromName.length in 2..5) return fromName
        val path = Uri.parse(url).path?.substringAfterLast('.', "")?.lowercase().orEmpty()
        if (path.length in 2..5) return path
        return "mp4"
    }

    private fun mimeForExtension(ext: String): String = when (ext) {
        "mp4", "m4v" -> "video/mp4"
        "webm" -> "video/webm"
        "mkv" -> "video/x-matroska"
        "avi" -> "video/x-msvideo"
        "mov" -> "video/quicktime"
        "3gp" -> "video/3gpp"
        else -> "video/*"
    }
}
