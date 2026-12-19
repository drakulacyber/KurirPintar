# 🛡️ KurirPintar

**Cerdas • aman • setoran jelas**

KurirPintar adalah aplikasi pendamping kurir untuk mencatat paket COD —
nama customer, nomor HP, harga COD, dan kode barang/resi — lengkap dengan
pembayaran **QRIS dinamis** (nominal COD terisi otomatis, customer tinggal
scan), **Input Otomatis** (tempel teks, foto screenshot OCR, scan resi),
**Dashboard Kurir** (paket dibawa / di gudang / retur / diterima
customer, absensi, kalkulator estimasi penghasilan), dan laporan setoran.

- 🌐 **Versi web:** https://kurirpintar.vercel.app
- 📱 **APK Android:** offline, data tersimpan lokal di HP
- 🔒 **Aman:** tanpa akun, tanpa server, tanpa tracking, dan tidak pernah
  menyimpan ID/password apa pun

> KurirPintar adalah aplikasi pendamping mandiri, bukan aplikasi resmi
> J&T/Sprinter. Login tetap dilakukan di aplikasi Sprinter resmi;
> KurirPintar menjadi jembatan aman di sampingnya (buka Sprinter, salin
> resi, impor screenshot/CSV).

## Fitur

- **MULAI OTOMATIS** (v1.4) — satu tombol: KurirPintar mengarahkan ke
  aplikasi J&T Sprinter, membaca data paket yang tampil di layar
  (AccessibilityService milik KurirPintar, hanya package Sprinter, tidak
  mengetik/mengklik, tidak membaca password, data hanya lokal), lalu
  rangkuman dashboard + paket baru tersimpan otomatis (dedupe resi).
  Android mewajibkan izin aksesibilitas dinyalakan user satu kali secara
  manual — tidak ada aplikasi yang bisa mengaktifkannya diam-diam;
  setelah itu otomatis penuh. Yang terbaca hanya yang tampil di layar,
  daftar panjang perlu di-scroll di Sprinter.
- **Input Otomatis** (v1.4) — tidak perlu ketik satu-satu:
  - **Tempel Teks Pintar** — salin teks dari Sprinter/WhatsApp, tempel,
    nama customer, nomor HP (08/+62), COD, resi J&T, dan alamat dikenali
    otomatis; banyak paket sekaligus (pisahkan baris kosong), resi ganda
    dilewati, pratinjau bisa dikoreksi sebelum simpan.
  - **Foto Screenshot (OCR)** — screenshot Sprinter/label dibaca di
    perangkat dengan OCR native Tesseract4Android (Apache-2.0, bahasa
    Indonesia, offline di APK; versi web memakai Tesseract.js CDN), hasilnya masuk parser
    yang sama lalu pratinjau sebelum simpan. Screenshot dashboard
    Sprinter juga bisa mengisi 4 angka Snapshot otomatis.
  - **Scan Resi** — kamera membaca barcode label (BarcodeDetector /
    ZXing MIT dibundel); resi yang sudah ada langsung dibuka detailnya.

- **Dashboard Kurir** (layar pertama saat aplikasi dibuka) — kartu angka
  Hari Ini & Bulan Ini: paket **Dibawa**, **Di Gudang**, **Retur/Gagal**,
  **Diterima Customer**, COD terkumpul, COD belum tertagih, dan persentase
  keberhasilan antar, dihitung dari data lokal KurirPintar.
- **Snapshot Sprinter** — isi 4 angka menurut aplikasi J&T (dibawa /
  gudang / retur / diterima) sekali sehari; dashboard membandingkannya
  dengan hitungan KurirPintar beserta selisihnya. Ini jembatan jujur
  selama belum ada API resmi (sekarang bisa diisi otomatis dari foto screenshot).
- **Absensi** — kalender bulan berjalan; ketuk tanggal untuk menandai
  Masuk / Libur / Izin / Sakit, ringkasan hari masuk & libur, tombol
  "Absen masuk hari ini".
- **Kalkulator kurir (estimasi)** — tarif per paket terkirim + target
  harian/bulanan; estimasi penghasilan hari ini & bulan ini, sisa paket
  menuju target, rata-rata paket per hari masuk.
- **Beranda** — ringkasan paket, pencarian nama/resi/no HP, filter status
  (Belum / Di Jalan / Terkirim / Gagal / Gudang), aksi cepat WhatsApp,
  telepon, Maps, dan selesai.
- **Tambah/Edit Paket** — nama customer, nomor HP, harga COD (Rp),
  kode barang/resi, alamat & catatan, status pengiriman.
- **Detail Customer** — hubungi via WhatsApp/telepon, buka Maps, salin
  resi, tandai terkirim dengan waktu, gagal/retur, edit/hapus.
- **QRIS dinamis** — pasang gambar QRIS (DANA Bisnis / Merchant BCA)
  sekali saja; aplikasi membaca payload-nya secara offline, lalu di tiap
  paket COD menampilkan QRIS dengan **nominal sudah terisi otomatis**
  (konversi EMVCo: tag 01 → `12`, tag 54 = nominal, CRC16-CCITT tag 63
  dihitung ulang). Bila payload tidak terbaca, otomatis kembali ke gambar
  QRIS statis + nominal besar untuk diisi manual.
- **Koneksi & Laporan** — buka Sprinter yang sudah login, salin resi
  otomatis, impor screenshot/CSV, ekspor laporan CSV, total COD terkumpul
  hari ini, hapus data terkirim lama (dengan konfirmasi).

## Cara pakai QRIS

1. Buat QRIS usaha di **DANA Bisnis** atau **Merchant BCA**, simpan
   gambarnya.
2. Di KurirPintar buka menu **Koneksi → Pasang QRIS**, pilih gambar itu.
   Status "nominal otomatis" berarti payload terbaca dan QRIS dinamis siap.
3. Di paket COD, ketuk tombol **QRIS** — customer scan dari bank/e-wallet
   apa pun, nominal sudah terisi. Setelah dibayar, ketuk
   **Sudah dibayar — tandai terkirim**.

## Struktur proyek

| Path | Isi |
|---|---|
| `assets/index.html` | UI satu file mandiri (dipakai APK) |
| `web/index.html` | UI yang sama persis untuk web |
| `web/vercel.json` | Konfigurasi deploy Vercel |
| `src/com/ayunda/kurirpintar/MainActivity.java` | WebView + bridge Android (buka URL/WA/telp/Maps, salin teks, buka Sprinter, simpan CSV, pemilih file, izin kamera scan resi) |
| `res/` | Ikon perisai hijau KurirPintar (paket + centang) dan warna brand |
| `build.sh` | Build APK manual tanpa Gradle |
| `tests/qris-dinamis.test.js` | Tes konversi QRIS + CRC + encode/decode QR |
| `tests/dashboard.test.js` | Tes hitungan dashboard, absensi, kalkulator, snapshot |
| `tests/parser-otomatis.test.js` | Tes parser tempel teks/OCR + ekstrak snapshot |
| `unduh-ocr.sh` | Unduh bundel OCR offline (Tesseract.js) ke `assets/ocr/` sebelum build |

## Build APK

Prasyarat: JDK 21 dan Android SDK (platform 34, build-tools 35).
Catatan: d8 dari build-tools 34 bermasalah dengan JDK 21 — gunakan
build-tools 35.

```sh
bash unduh-ocr.sh   # sekali saja: OCR native offline (tidak di repo)
bash build.sh
# hasil: ~/workspace/apk-renovasi/hasil/KurirPintar.apk
# verifikasi tanda tangan + badging dicetak di akhir build
```

Keystore `kurirpintar.keystore` dibuat otomatis saat build pertama dan
**tidak pernah ikut** ke repo/zip sumber. Simpan keystore baik-baik:
update APK berikutnya harus ditandatangani kunci yang sama agar bisa
menimpa instalasi lama tanpa kehilangan data.

Pasang di HP: salin APK ke HP, buka file-nya, izinkan "pasang aplikasi
tidak dikenal" untuk aplikasi file manager bila diminta.

## Deploy web ke Vercel

Versi web live di https://kurirpintar.vercel.app (root deploy: folder
`web/`, framework: Other, tanpa build command). Deploy manual:

```sh
cd web
vercel        # preview
vercel --prod # production
```

Data web tersimpan di localStorage browser masing-masing; tombol
"Buka Sprinter" hanya berfungsi di APK, di web menampilkan penjelasan.

## Tes

```sh
node tests/qris-dinamis.test.js
node tests/dashboard.test.js
```

Memverifikasi CRC16-CCITT (vektor baku `123456789` → `29B1`), konversi
payload QRIS statis sintetis menjadi dinamis (tag 01/54/63), dan QR hasil
encode yang di-decode kembali harus identik dengan payload dinamisnya.

## Keamanan & privasi

- Tidak ada login langsung ke akun Sprinter (membutuhkan API resmi) dan
  KurirPintar tidak meminta, menyimpan, atau mengirim ID/password.
- Semua data paket dan gambar/payload QRIS hanya tersimpan lokal di
  perangkat (localStorage); tidak ada server dan tidak ada tracking.
- Library pihak ketiga yang dibundel offline di dalam satu file HTML:
  [jsQR](https://github.com/cozmo/jsQR) 1.4.0 (MIT) untuk membaca QR dari
  gambar, dan [qrcode-generator](https://github.com/kazuhikoarase/qrcode-generator)
  1.4.4 (MIT) untuk membuat QR dinamis. Lisensi MIT masing-masing tercantum
  di dalam file.

## Batasan jujur

- Impor screenshot: foto bisa dipilih dan ditampilkan, OCR otomatis
  nama/HP/COD/resi belum aktif — isi kolom manual sambil melihat foto.
- QRIS dinamis membutuhkan payload yang terbaca dari gambar; gambar yang
  buram/terpotong akan memakai mode statis (nominal diisi manual).
- Belum dites di HP fisik; verifikasi sebatas build, tanda tangan,
  manifest, sintaks JS, dan tes otomatis QRIS di atas.

## Lisensi

Kode KurirPintar: hak cipta pemilik repo, lisensi belum ditentukan.
Library pihak ketiga di atas berlisensi MIT sesuai keterangan masing-masing.
