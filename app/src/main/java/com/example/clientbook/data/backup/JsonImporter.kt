package com.example.clientbook.data.backup

import android.content.Context
import android.net.Uri
import com.example.clientbook.data.model.Client
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class JsonImporter(private val context: Context) {

    private val gson = Gson()

    suspend fun parseAndValidate(uri: Uri): Result<List<Client>> = withContext(Dispatchers.IO) {
        runCatching {
            val rawJson = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: throw IllegalArgumentException("File tidak dapat dibaca.")

            val payload = gson.fromJson(rawJson, BackupPayload::class.java)
                ?: throw IllegalArgumentException("Format JSON tidak valid.")

            if (payload.app != APP_IDENTIFIER) {
                throw IllegalArgumentException("File bukan cadangan resmi ClientBook.")
            }

            if (payload.version > CURRENT_SCHEMA_VERSION) {
                throw IllegalArgumentException(
                    "Versi skema file (v${payload.version}) lebih baru dari versi aplikasi (v$CURRENT_SCHEMA_VERSION). Harap perbarui aplikasi."
                )
            }

            val validClients = payload.clients
                .filter { it.nama.isNotBlank() }
                .map { it.toDomain() }

            if (validClients.isEmpty()) {
                throw IllegalArgumentException("Tidak ditemukan data client yang valid di dalam file.")
            }

            validClients
        }
    }
}
