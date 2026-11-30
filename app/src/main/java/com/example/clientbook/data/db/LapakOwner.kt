package com.example.clientbook.data.db

/**
 * Proyeksi hasil JOIN tabel lapak + clients.
 * Dipakai untuk validasi duplikat nomor lapak antar client.
 */
data class LapakOwner(
    val nomor: String,
    val namaClient: String,
    val clientId: String
)
