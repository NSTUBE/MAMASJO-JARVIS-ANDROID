# MAMASJO JARVIS Android

Aplikasi prototype asisten suara Android berbahasa Indonesia.

## Status build

- Versi aplikasi: **0.1.1**.
- Build debug APK terakhir: **berhasil** melalui GitHub Actions.
- Target Android: Android 8.0 (API 26) ke atas; target SDK 35.
- Pengujian pada perangkat fisik Samsung A05: **belum dilakukan**.

## Fitur yang tersedia

- Speech-to-Text menggunakan Android SpeechRecognizer.
- Text-to-Speech bahasa Indonesia.
- Perintah dasar: membuka YouTube, WhatsApp, kamera, dan menyebutkan waktu.
- Input perintah melalui teks.
- Antarmuka Jetpack Compose.

## Mengunduh APK

1. Buka tab **Actions** pada repository.
2. Pilih workflow **Build Android APK** dengan status berhasil.
3. Pada bagian **Artifacts**, unduh `MAMASJO-JARVIS-debug-apk`.
4. Ekstrak ZIP, lalu instal `app-debug.apk` pada perangkat Android.

APK tersebut adalah **debug build untuk pengujian**, bukan rilis Play Store. Android mungkin meminta izin instalasi aplikasi dari sumber tersebut.

## Build lokal

Buka proyek dengan Android Studio menggunakan JDK 17 dan Android SDK 35. Setelah Gradle Sync selesai, jalankan:

```bash
gradle :app:assembleDebug
```

APK akan dibuat di `app/build/outputs/apk/debug/app-debug.apk`.

## Keamanan dan batasan

Aplikasi meminta izin mikrofon saat fitur suara digunakan. Pembukaan aplikasi dilakukan melalui intent Android dan hanya untuk aplikasi yang tersedia. Belum ada AI backend, MCP server aktif, kontrol universal perangkat, atau Accessibility Service. Fitur sensitif di masa mendatang harus memakai izin yang jelas dan konfirmasi pengguna; aplikasi tidak boleh melewati lock screen atau kontrol keamanan Android.

## Pengembangan berikutnya

Lihat [docs/ROADMAP.md](docs/ROADMAP.md).
