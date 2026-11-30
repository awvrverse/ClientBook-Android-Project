package com.example.clientbook.data

/**
 * Aturan normalisasi nomor lapak supaya pembandingan duplikat konsisten.
 * Contoh: "  a-12 ", "A-12", "a - 12" -> dibandingkan sebagai "A-12".
 */
object LapakNumber {
    private val MULTI_SPACE = Regex("\\s+")

    /** Bentuk baku untuk perbandingan (uppercase, spasi dirapikan). */
    fun normalize(raw: String?): String =
        raw.orEmpty().trim().replace(MULTI_SPACE, " ").uppercase()

    /** Bentuk rapi untuk ditampilkan / disimpan. */
    fun display(raw: String): String =
        raw.trim().replace(MULTI_SPACE, " ")
}
