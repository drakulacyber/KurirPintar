// Tes parser Input Otomatis v1.4 — jalankan: node tests/parser-otomatis.test.js
"use strict";
const fs = require("fs"), path = require("path"), assert = require("assert");
const html = fs.readFileSync(path.join(__dirname, "..", "assets", "index.html"), "utf8");
const awal = html.indexOf("// === PARSER-MURNI-MULAI ===");
const akhir = html.indexOf("// === PARSER-MURNI-SELESAI ===");
assert(awal >= 0 && akhir > awal, "penanda parser tidak ditemukan");
const api = {};
eval(html.slice(awal, akhir) +
  ";api.parseTeksPaket=parseTeksPaket;api.ekstrakSnapshot=ekstrakSnapshot;api.angkaRupiah=angkaRupiah;");

// Format label Sprinter
let r = api.parseTeksPaket("J&T EXPRESS\nJT1234567890123\nPenerima: Budi Santoso\n081234567890\nJl. Merdeka No. 10, RT 02/RW 03, Denpasar\nCOD: Rp150.000");
assert.strictEqual(r.length, 1);
assert.strictEqual(r[0].nama, "Budi Santoso");
assert.strictEqual(r[0].hp, "081234567890");
assert.strictEqual(r[0].cod, 150000);
assert.strictEqual(r[0].resi, "JT1234567890123");
assert.ok(/Merdeka/.test(r[0].alamat));
// Format WA bebas
r = api.parseTeksPaket("Siti Rahayu\n+62 812-3456-7891\nAlamat: Perumahan Griya Asri Blok C5, Gianyar\nTotal bayar 275rb\nResi JX9876543210987");
assert.strictEqual(r[0].hp, "081234567891");
assert.strictEqual(r[0].cod, 275000);
assert.strictEqual(r[0].resi, "JX9876543210987");
// Banyak paket + dedupe resi
r = api.parseTeksPaket("Andi Wijaya 081300011122 COD Rp75.000 JT1112223334445 Jl. Kenanga 3\n\nDewi Lestari\n085711122233\nRp 1.250.000\nJT5556667778889\nJl. Melati 8, Tabanan\n\nAndi Wijaya 081300011122 COD Rp75.000 JT1112223334445");
assert.strictEqual(r.length, 2);
assert.strictEqual(r[1].cod, 1250000);
// Hasil OCR berisik
r = api.parseTeksPaket("Penerima : Made Wirawan\nHP 0812 3456 7892\nCOD Rp 98.500,-\nJT0O1234567890\nJalan Raya Ubud No 21");
assert.strictEqual(r[0].cod, 98500);
assert.strictEqual(r[0].hp, "081234567892");
// Snapshot dashboard Sprinter (label+angka sebaris dan angka di baris berikut)
assert.deepStrictEqual(
  api.ekstrakSnapshot("Dashboard Sprinter\nPaket Dibawa 42\nTersimpan di Gudang 17\nRetur/Gagal 3\nDiterima Customer 35"),
  { dibawa: 42, gudang: 17, retur: 3, diterima: 35 });
const s = api.ekstrakSnapshot("Pengantaran\n28\nDi Gudang\n9\nGagal\n2\nTerkirim\n21");
assert.strictEqual(s.dibawa, 28);
assert.strictEqual(s.diterima, 21);
assert.strictEqual(api.angkaRupiah("150rb"), 150000);
assert.strictEqual(api.angkaRupiah("1,5jt"), 1500000);
assert.deepStrictEqual(api.parseTeksPaket(""), []);
console.log("PARSER OTOMATIS OK");

// Teks layar Sprinter sintetis: dashboard angka + daftar paket tanpa baris kosong
const layar = [
  "Halo, Kurir", "Paket Dibawa", "42", "Tersimpan di Gudang", "17",
  "Retur", "3", "Diterima Customer", "35",
  "Budi Santoso", "081234567890", "Jl. Merdeka No. 10, Denpasar", "COD Rp150.000", "JT1234567890123",
  "Siti Rahayu", "085711122233", "Jl. Melati 8, Tabanan", "COD Rp275.000", "JX9876543210987"
].join("\n");
const snapLayar = api.ekstrakSnapshot(layar);
assert.strictEqual(snapLayar.dibawa, 42);
assert.strictEqual(snapLayar.gudang, 17);
assert.strictEqual(snapLayar.diterima, 35);
const paketLayar = api.parseTeksPaket(layar).filter((p) => p.resi);
assert.strictEqual(paketLayar.length, 2);
assert.strictEqual(paketLayar[0].cod, 150000);
assert.strictEqual(paketLayar[1].hp, "085711122233");
console.log("LAYAR SPRINTER OK");
