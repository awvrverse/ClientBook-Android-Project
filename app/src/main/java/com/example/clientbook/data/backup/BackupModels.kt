package com.example.clientbook.data.backup

import com.example.clientbook.data.model.Client
import java.time.Instant
import java.time.format.DateTimeFormatter

const val APP_IDENTIFIER = "ClientBook"
const val CURRENT_SCHEMA_VERSION = 1

data class BackupPayload(
    val app: String = APP_IDENTIFIER,
    val version: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: String = DateTimeFormatter.ISO_INSTANT.format(Instant.now()),
    val clients: List<ClientBackupDto>
)

data class ClientBackupDto(
    val id: String,
    val nama: String,
    val kontak: String? = null,
    val jenisUsaha: String? = null,
    val nomorLapak: List<String> = emptyList(),
    val createdAt: String,
    val updatedAt: String
)

fun Client.toDto(): ClientBackupDto = ClientBackupDto(
    id = id,
    nama = nama,
    kontak = kontak,
    jenisUsaha = jenisUsaha,
    nomorLapak = nomorLapak,
    createdAt = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(createdAt)),
    updatedAt = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(updatedAt))
)

fun ClientBackupDto.toDomain(): Client {
    val now = System.currentTimeMillis()
    val createdMillis = runCatching { Instant.parse(createdAt).toEpochMilli() }.getOrDefault(now)
    val updatedMillis = runCatching { Instant.parse(updatedAt).toEpochMilli() }.getOrDefault(now)
    return Client(
        id = id,
        nama = nama.trim(),
        kontak = kontak?.trim()?.takeIf { it.isNotEmpty() },
        jenisUsaha = jenisUsaha?.trim()?.takeIf { it.isNotEmpty() },
        nomorLapak = nomorLapak.map { it.trim() }.filter { it.isNotEmpty() },
        createdAt = createdMillis,
        updatedAt = updatedMillis
    )
}
