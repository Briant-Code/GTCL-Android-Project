# GT Custom Launcher (GTCL) 1.0

Starter project Android native (Java) dengan LuaJ runtime.

## Fitur yang tersedia
- UI launcher dark mode.
- Tombol membuka paket Growtopia resmi `com.rtsoft.growtopia`.
- Lua editor sederhana.
- Menjalankan Lua di sandbox aplikasi GTCL.
- Menampilkan output/error di console.
- Menyimpan dan membuka file `.lua` di penyimpanan internal aplikasi.
- Tidak memerlukan root.

## Batasan penting
Lua berjalan di proses/aplikasi GTCL sendiri. Project ini TIDAK menyuntikkan kode ke Growtopia, tidak mengendalikan gameplay, tidak mengubah protokol/server, dan tidak melewati anti-cheat. Tombol buka game hanya membuka aplikasi Growtopia yang sudah terpasang. Package ID dapat berbeda menurut distribusi/versi game dan perlu disesuaikan bila tombol tidak menemukan game.

## Build
Project menggunakan:
- Android Gradle Plugin 8.6.1
- Gradle 8.7 (gunakan Gradle wrapper 8.7 jika builder meminta)
- JDK 17
- Android SDK Platform 35
- Min SDK 26 (Android 8.0)
- LuaJ 3.0.1

Buka folder project ini pada IDE/build environment Android yang mendukung Gradle. Pilih build APK (debug). Dependensi Gradle perlu diunduh saat build, jadi koneksi internet diperlukan.

## Catatan pengujian
Source ini adalah project awal yang perlu dibuild dan diuji di perangkat. Belum disediakan APK terkompilasi atau APK yang ditandatangani untuk distribusi.


## Build APK dari HP Android (tanpa PC) melalui GitHub Actions
Cara ini menggunakan browser HP; kompilasi berjalan di server GitHub, bukan di HP.

1. Buat akun atau masuk di https://github.com
2. Buat repository baru bernama `GTCL-Android-Project` dan pilih **Public** atau **Private**.
3. Ekstrak ZIP project di HP. Upload semua ISI folder `GTCL_Android_Project` ke repository, termasuk folder tersembunyi `.github`.
   - Pastikan `settings.gradle`, `build.gradle`, `gradle.properties`, `app/`, dan `.github/` berada di root repository.
4. Buka tab **Actions** pada repository.
5. Pilih workflow **Build GTCL APK** lalu tekan **Run workflow** (atau tunggu build otomatis setelah push).
6. Tunggu hingga workflow selesai dengan tanda centang hijau.
7. Buka hasil run, cari **Artifacts**, lalu unduh `GTCL-debug-APK`.
8. Ekstrak artifact ZIP dan pasang `app-debug.apk`. Android mungkin meminta izin memasang aplikasi dari browser/file manager.

Jika build gagal, buka run yang merah, salin bagian error terakhir, lalu kirimkan kepada asisten agar bisa diperbaiki.

Catatan: workflow ini menambahkan kompilasi cloud agar pengguna tetap bisa bekerja dari HP. Tidak perlu memasang Android Studio di HP. Jangan membagikan token, password, atau kredensial GitHub.
