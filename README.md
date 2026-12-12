# CAMLOC — Camera · Location (Aplikasi Android)

Aplikasi untuk menempelkan stempel lokasi GPS pada foto: ambil foto dengan kamera atau galeri, pilih titik di peta, cari lokasi, isi alamat (Jl., Desa, Kec., Kab.) otomatis, pilih 11 template stempel, lalu simpan ke Galeri atau bagikan.

## Mengunduh APK

Setiap kali kode di repositori ini diperbarui, GitHub Actions membangun APK secara otomatis.

1. Buka tab **Releases** di repositori ini (atau tab **Actions** → build terbaru → bagian *Artifacts*).
2. Unduh file `CAMLOC-build-N.apk` dari HP Android.
3. Buka file tersebut untuk memasang. Jika diminta, izinkan **"Instal aplikasi tidak dikenal"** untuk browser/pengelola file.

Versi baru bisa dipasang menimpa versi lama karena semua build ditandatangani dengan kunci yang sama (`app/kameragps.keystore`).

## Fitur Android

- Menu **Beranda**: Ambil foto, Dari galeri, Pilih di peta, Cari lokasi, Template, Data proyek, dan foto terakhir disimpan.
- Foto dari galeri: lokasi GPS, ketinggian, jam, dan zona waktu diambil otomatis dari metadata foto, lalu alamat dicari otomatis.
- Foto dari kamera: jam sekarang dan GPS perangkat terisi otomatis.
- GPS perangkat (izin lokasi diminta saat tombol GPS ditekan).
- **Simpan foto** langsung ke Galeri, folder `Pictures/CAMLOC`, lengkap dengan data GPS di EXIF.
- **Bagikan** foto ke WhatsApp, Telegram, email, dan lainnya.
- Peta, pencarian lokasi, dan alamat otomatis membutuhkan koneksi internet.

## Membangun sendiri (opsional)

Dengan Android Studio: buka folder ini, tunggu sinkronisasi Gradle, lalu **Build → Build APK(s)**.

Dengan baris perintah (JDK 17 + Android SDK):

```
./gradlew assembleRelease
```

Hasil: `app/build/outputs/apk/release/app-release.apk`.

## Struktur

- `app/src/main/assets/index.html` — seluruh aplikasi (antarmuka, stempel, peta, EXIF).
- `app/src/main/java/id/kameragps/app/MainActivity.java` — pembungkus WebView: kamera, GPS, simpan ke Galeri, bagikan.
- `.github/workflows/build-apk.yml` — pembangun APK otomatis.

Catatan: kunci penandatanganan di repositori ini hanya untuk pemakaian pribadi. Untuk menerbitkan di Google Play, buat kunci rilis sendiri dan jangan simpan di repositori publik.
