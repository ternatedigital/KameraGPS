<p align="center">
  <img src="web/icon-192.png" width="96" alt="Logo CAMLOC">
</p>

<h1 align="center">CAMLOC</h1>
<p align="center"><b>Camera · Location</b> — kamera lokasi profesional untuk dokumentasi lapangan</p>

<p align="center">
  <a href="https://ternatedigital.github.io/KameraGPS/"><b>▶ Buka aplikasi web</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/ternatedigital/KameraGPS/releases/latest"><b>⬇ Unduh APK Android</b></a>
</p>

<p align="center">
  <img src="docs/beranda.png" width="250" alt="Beranda CAMLOC">
  <img src="docs/editor.png" width="250" alt="Foto dengan stempel lokasi">
  <img src="docs/gaya.png" width="250" alt="Pilihan gaya stempel">
</p>

## Fitur

- **Ambil foto** dengan kamera: jam sekarang dan GPS perangkat terisi otomatis.
- **Dari galeri**: lokasi GPS, ketinggian, jam, dan zona waktu dibaca dari metadata (EXIF) foto.
- **Peta interaktif**: ketuk titik di peta, koordinat langsung terisi. Ada peta jalan, satelit, dan hibrid.
- **Nomor titik manual** (Titik, Patok, STA, BM, dll.) dengan tombol − / + dan naik otomatis setiap simpan. Nomor tampil di foto, penanda peta, nama file, dan EXIF.
- **Koordinat manual** dalam format desimal atau derajat (LU/LS · BT/BB, N/S/E/W).
- **Cari lokasi** dengan mengetik nama kota, tempat, atau alamat.
- **Alamat otomatis** format Indonesia: Jl., Desa/Kel., Kec., Kab./Kota, Provinsi, sesuai titik koordinat.
- **11 template stempel**: Profesional, Timemark, Survei, Sorotan, Kartu sudut, Bingkai, Elegan, Pita berita, Klasik, Laporan, Minimal.
- Peta asli di stempel, lencana koordinat, logo dan nama perusahaan, 6 huruf, 10 warna aksen, latar gelap/terang/kaca.
- Foto disimpan sebagai JPEG resolusi penuh dengan **koordinat dan jam di EXIF**, terbaca di Google Foto.

<p align="center"><img src="docs/template.jpg" width="760" alt="Contoh 11 template stempel"></p>

## Cara memakai — tanpa domain, gratis

**Aplikasi web (semua HP & komputer).** Buka **https://ternatedigital.github.io/KameraGPS/** di Chrome atau Safari. Untuk memasangnya seperti aplikasi:
- Android (Chrome): menu **⋮ → Instal aplikasi** / **Tambahkan ke layar utama**, atau tombol **Pasang aplikasi** di Beranda.
- iPhone (Safari): tombol **Bagikan → Tambahkan ke Layar Utama**.

**Aplikasi Android (APK).** Buka halaman [Releases](https://github.com/ternatedigital/KameraGPS/releases/latest), unduh `CAMLOC-build-N.apk`, lalu buka file itu untuk memasang. Izinkan "Instal aplikasi tidak dikenal" bila diminta. Saat pertama membuka Galeri, izinkan **akses lokasi media** agar lokasi dari foto terbaca. Versi baru bisa dipasang menimpa versi lama.

## Pembaruan otomatis

Setiap perubahan di cabang `main` otomatis:
1. menerbitkan ulang aplikasi web di GitHub Pages (`.github/workflows/pages.yml`), dan
2. membangun APK baru di halaman Releases (`.github/workflows/build-apk.yml`).

## Struktur

| Lokasi | Isi |
|---|---|
| `app/src/main/assets/index.html` | Seluruh aplikasi: antarmuka, stempel, peta, EXIF |
| `web/` | Berkas aplikasi web: manifest, service worker, ikon |
| `app/src/main/java/.../MainActivity.java` | Pembungkus Android: kamera, GPS, simpan ke Galeri, bagikan |
| `.github/workflows/` | Pembangun APK dan penerbit GitHub Pages |

Membangun APK sendiri: buka folder ini di Android Studio lalu **Build → Build APK(s)**, atau jalankan `./gradlew assembleRelease` (JDK 17 + Android SDK).

> Kunci penandatanganan di `app/kameragps.keystore` hanya untuk pemakaian pribadi. Untuk Google Play, buat kunci rilis sendiri dan jangan simpan di repositori publik.
