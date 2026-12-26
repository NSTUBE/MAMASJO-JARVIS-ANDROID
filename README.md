# MAMASJO JARVIS Android

Prototype asisten suara Android berbahasa Indonesia.

## Fitur versi 0.2.0

- Foreground voice service dengan notifikasi permanen saat mikrofon aktif.
- Pengenalan ucapan bahasa Indonesia yang mencoba mendengarkan kembali setelah satu perintah.
- Membuka YouTube, WhatsApp, Pengaturan, dan kamera.
- Perintah aksesibilitas opsional: Kembali, Home, notifikasi, quick settings, recent apps, gulir, geser, ketuk elemen berdasarkan teks, dan ketik teks ke kolom aktif.
- Input perintah manual dari aplikasi.

## Cara mengaktifkan

1. Instal APK dan buka MAMASJO JARVIS.
2. Tekan **Aktifkan suara latar belakang** dan izinkan mikrofon. Pada Android 13+, izinkan notifikasi agar indikator layanan terlihat.
3. Untuk kontrol layar, tekan **Buka pengaturan aksesibilitas**, pilih MAMASJO JARVIS, lalu aktifkan sendiri.
4. Kembali ke aplikasi. Saat layanan berjalan, notifikasi menunjukkan bahwa mikrofon sedang aktif.
5. Ucapkan perintah seperti "Buka WhatsApp", "Kembali", "Ke Home", "Gulir bawah", "Geser kiri", "Ketuk Kirim", atau "Ketik Halo".
6. Ucapkan **"Jarvis berhenti"** atau tekan tombol berhenti untuk mematikan layanan suara.

## Batasan penting Android

- Layanan mikrofon foreground harus dimulai ketika aplikasi terlihat dan pengguna menekan tombol; Android membatasi memulai layanan mikrofon dari latar belakang.
- Notifikasi permanen tampil selama layanan aktif. Tidak ada perekaman tersembunyi atau always-on hotword saat layanan mati.
- Android/OEM dapat menghentikan layanan karena penghemat baterai. Untuk kestabilan, atur baterai aplikasi ke Unrestricted jika tersedia, tanpa menonaktifkan proteksi keamanan.
- Accessibility hanya bekerja setelah pengguna mengaktifkannya secara eksplisit. Beberapa aplikasi sensitif, layar aman, pembayaran, dan layar sistem dapat membatasi otomasi.
- Perintah "ketuk" saat ini mencari elemen UI berdasarkan teks atau content description yang sama persis. Tidak semua aplikasi menyediakan label aksesibilitas yang baik.
- Perintah ketik bekerja pada kolom teks yang sedang aktif dan mendukung ACTION_SET_TEXT.
- Belum ada AI backend, MCP server, wake word offline, kendali semua pengaturan perangkat, maupun pengujian fisik Samsung A05.

## Keamanan

Layanan aksesibilitas dapat membaca struktur antarmuka yang sedang aktif untuk menemukan kontrol yang diminta. Gunakan hanya pada perangkat milik sendiri. Jangan gunakan untuk melewati lock screen, persetujuan keamanan, atau melakukan transaksi tanpa konfirmasi.

## Build

GitHub Actions membangun debug APK menggunakan JDK 17 dan Gradle 8.9. APK debug bukan rilis Play Store dan belum ditandatangani sebagai rilis produksi.
