package com.example.clientbook.data

/**
 * Sumber tunggal daftar kategori "Jenis Usaha".
 * Ubah di sini saja - otomatis dipakai di form Tambah/Edit Client.
 */
object BusinessCategories {

    /** Label item dropdown untuk masuk ke mode ketik bebas. */
    const val MANUAL_LABEL = "Tulis Manual"

    /** Kategori bawaan yang tampil di dropdown. */
    val ALL: List<String> = listOf(
        "Mainan",
        "Aksesoris",
        "Kuliner",
        "Pakaian",
        "Lainnya"
    )

    /** True jika [value] bukan salah satu kategori bawaan (berarti hasil ketik manual). */
    fun isCustom(value: String?): Boolean {
        if (value.isNullOrBlank()) return false
        return value !in ALL
    }
}
