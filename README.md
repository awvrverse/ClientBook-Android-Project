# ClientBook — Aplikasi Android Pencatat Data Client Lapak/Pasar

Aplikasi Android offline-first berbasis Kotlin, Jetpack Compose (Material 3), dan Room Database untuk mencatat data pedagang/client beserta nomor lapak mereka.

## Fitur Utama
- **CRUD Client & Multi-Lapak**: Satu client dapat memiliki lebih dari satu nomor lapak (relasi 1-ke-banyak di Room).
- **Urut Abjad & Pencarian Cepat**: Daftar client diurutkan otomatis A–Z (`COLLATE NOCASE`) dan dapat difilter berdasarkan nama, jenis usaha, atau nomor lapak.
- **Export & Import JSON**: Validasi skema otomatis dengan opsi **Gabung** (Merge) atau **Ganti Semua** (Replace All).
- **Unduh ZIP**: Menghasilkan satu paket `.zip` di `Downloads/ClientBook/` berisi `clients.json`, `clients.csv` (siap buka di Excel), dan `README.txt`.

## Cara Build APK Debug
1. Pastikan **JDK 17** dan **Android SDK 35** sudah terpasang.
2. Buka folder proyek ini di Android Studio atau jalankan perintah berikut di terminal root proyek:
   ```bash
   ./gradlew assembleDebug
   ```
3. APK hasil build tersedia di:
   `app/build/outputs/apk/debug/app-debug.apk`
