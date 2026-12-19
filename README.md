# KurirPintar

Aplikasi pendamping kurir (bukan aplikasi resmi J&T/Sprinter). Offline, data
tersimpan lokal (localStorage), tanpa akun/server/tracking, dan tidak
menyimpan ID/password apa pun. Login tetap di aplikasi Sprinter resmi;
KurirPintar adalah jembatan aman: buka Sprinter, salin resi, impor
screenshot/CSV, catat nama customer, no HP, COD, resi, status, dan laporan.

Blueprint: `../blueprint-kurirpintar-v3.png` (4 layar: Beranda,
Tambah/Edit Paket, Detail Customer, Koneksi & Laporan).

## Struktur

- `assets/index.html` — UI yang sama untuk APK dan web (satu file mandiri)
- `src/com/ayunda/kurirpintar/MainActivity.java` — WebView + bridge Android
  (buka URL/WA/telp/maps, salin teks, buka Sprinter, simpan CSV, pemilih file)
- `res/` — ikon perisai hijau KurirPintar + warna
- `web/` — versi web statis siap deploy Vercel (`index.html` + `vercel.json`)
- `build.sh` — build APK manual tanpa Gradle

## Build APK

Prasyarat (sudah ada di mesin Ayunda): JDK 21 di `~/workspace/tools/jdk`,
Android platform 34 + build-tools 35 di `~/workspace/tools/android-sdk`.
Catatan: d8 dari build-tools 34 NPE pada anotasi `@JavascriptInterface`
dengan JDK 21 — gunakan build-tools 35.

```sh
bash build.sh
# hasil: ~/workspace/apk-renovasi/hasil/KurirPintar.apk
# verifikasi tanda tangan + badging dicetak di akhir build
```

Keystore `kurirpintar.keystore` dibuat otomatis saat build pertama dan
TIDAK ikut di zip sumber. Simpan keystore baik-baik: update APK berikutnya
harus ditandatangani kunci yang sama agar bisa menimpa instalasi lama.

Pasang di HP: salin `KurirPintar.apk` ke HP, buka file-nya, izinkan
"pasang aplikasi tidak dikenal" untuk aplikasi file manager bila diminta.

## Deploy web ke Vercel (manual oleh pemilik akun)

Belum di-deploy dan tidak ada login yang dilakukan dari proyek ini.
Setelah akun Vercel terhubung, dari folder proyek:

```sh
cd web
vercel        # preview
vercel --prod # production
```

Atau impor folder `web/` lewat dashboard Vercel (framework: Other,
tanpa build command, output directory: `.`). Data web tersimpan di
localStorage browser masing-masing; tombol Buka Sprinter hanya berfungsi
di APK, di web menampilkan penjelasan.

## Batasan jujur

- Tidak ada login langsung ke akun Sprinter (butuh API resmi).
- Scan/foto dan impor screenshot: foto bisa dipilih dan ditampilkan,
  OCR otomatis belum aktif — isi kolom manual sambil melihat foto.
- Belum dites di HP fisik; verifikasi sebatas build, tanda tangan,
  manifest, dan sintaks JS.
