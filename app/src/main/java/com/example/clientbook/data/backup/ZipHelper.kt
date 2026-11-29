package com.example.clientbook.data.backup

import android.content.Context
import android.net.Uri
import com.example.clientbook.data.model.Client
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ZipHelper(
    private val context: Context,
    private val jsonExporter: JsonExporter
) {

    suspend fun exportZipToDownloads(clients: List<Client>): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            val zipFileName = "ClientBook_Backup_$timestamp.zip"

            val jsonBytes = jsonExporter.buildJsonString(clients).toByteArray(Charsets.UTF_8)
            val readmeBytes = buildReadmeText(clients.size).toByteArray(Charsets.UTF_8)
            val csvBytes = buildCsvText(clients).toByteArray(Charsets.UTF_8)

            val baos = ByteArrayOutputStream()
            ZipOutputStream(baos).use { zos ->
                zos.putNextEntry(ZipEntry("clients.json"))
                zos.write(jsonBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("README.txt"))
                zos.write(readmeBytes)
                zos.closeEntry()

                zos.putNextEntry(ZipEntry("clients.csv"))
                zos.write(csvBytes)
                zos.closeEntry()
            }

            saveFileToDownloads(
                context = context,
                fileName = zipFileName,
                mimeType = "application/zip",
                bytes = baos.toByteArray()
            )
        }
    }

    private fun buildReadmeText(totalClients: Int): String = """
        ========================================
        BACKUP DATA CLIENTBOOK
        ========================================
        Aplikasi      : $APP_IDENTIFIER
        Versi Skema   : $CURRENT_SCHEMA_VERSION
        Waktu Export  : ${SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale("id", "ID")).format(Date())}
        Total Client  : $totalClients

        Isi Arsip ZIP:
        1. clients.json -> File cadangan utama untuk fitur Import di aplikasi ClientBook.
        2. clients.csv  -> File tabel yang dapat dibuka langsung menggunakan Microsoft Excel / Google Sheets.
        3. README.txt   -> Keterangan struktur berkas cadangan ini.
    """.trimIndent()

    private fun buildCsvText(clients: List<Client>): String {
        val sb = StringBuilder()
        sb.append("\uFEFF")
        sb.appendLine("ID,Nama,Kontak,Jenis Usaha,Nomor Lapak")
        clients.forEach { client ->
            val id = escapeCsv(client.id)
            val nama = escapeCsv(client.nama)
            val kontak = escapeCsv(client.kontak ?: "")
            val jenis = escapeCsv(client.jenisUsaha ?: "")
            val lapak = escapeCsv(client.nomorLapak.joinToString("; "))
            sb.appendLine("$id,$nama,$kontak,$jenis,$lapak")
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
