# MAMASJO-JARVIS-ANDROID
Prototype awal asisten suara Android berbahasa Indonesia.

## Fitur prototype
- Speech-to-Text melalui Android SpeechRecognizer.
- Text-to-Speech bahasa Indonesia.
- Perintah dasar: membuka YouTube, WhatsApp, kamera, dan menyebutkan waktu.
- UI Jetpack Compose.

## Build
Buka folder ini dengan Android Studio (JDK 17 dan Android SDK 35), tunggu Gradle Sync, lalu jalankan task `:app:assembleDebug`.

APK debug akan berada di `app/build/outputs/apk/debug/app-debug.apk`.

## Keamanan dan batasan
Aplikasi hanya menjalankan intent Android yang tersedia dan meminta izin mikrofon. Belum ada kontrol universal perangkat, Accessibility Service, AI API, maupun MCP aktif. Fitur sensitif harus meminta konfirmasi eksplisit dan tidak boleh melewati lock screen atau kontrol keamanan Android.

## Build APK otomatis via GitHub Actions
Setelah source code di-push ke branch `main`, buka tab **Actions** pada repository dan tunggu workflow **Build Android APK** selesai. Unduh file `MAMASJO-JARVIS-debug-apk` dari bagian Artifacts pada workflow yang berhasil. Ini adalah APK debug untuk pengujian, bukan rilis Play Store.
