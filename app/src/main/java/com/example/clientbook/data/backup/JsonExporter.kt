package com.example.clientbook.data.backup

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.clientbook.data.model.Client
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class JsonExporter(private val context: Context) {

    private val gson = GsonBuilder().setPrettyPrinting().serializeNulls().create()

    fun buildJsonString(clients: List<Client>): String {
        val payload = BackupPayload(
            clients = clients.map { it.toDto() }
        )
        return gson.toJson(payload)
    }

    suspend fun exportToDownloads(clients: List<Client>): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val fileName = "ClientBook_$timestamp.json"
            val jsonContent = buildJsonString(clients)
            saveFileToDownloads(
                context = context,
                fileName = fileName,
                mimeType = "application/json",
                bytes = jsonContent.toByteArray(Charsets.UTF_8)
            )
        }
    }
}

internal fun saveFileToDownloads(
    context: Context,
    fileName: String,
    mimeType: String,
    bytes: ByteArray
): Uri {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, fileName)
            put(MediaStore.Downloads.MIME_TYPE, mimeType)
            put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ClientBook")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("Gagal membuat file di MediaStore")

        resolver.openOutputStream(uri)?.use { out ->
            out.write(bytes)
        } ?: throw IllegalStateException("Gagal membuka OutputStream")

        values.clear()
        values.put(MediaStore.Downloads.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        uri
    } else {
        @Suppress("DEPRECATION")
        val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val appDir = File(downloadsDir, "ClientBook").apply { if (!exists()) mkdirs() }
        val file = File(appDir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        Uri.fromFile(file)
    }
}
