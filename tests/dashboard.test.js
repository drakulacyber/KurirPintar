// Tes fungsi murni Dashboard Kurir v1.3 — jalankan: node tests/dashboard.test.js
"use strict";
const fs = require("fs"), path = require("path"), assert = require("assert");
const html = fs.readFileSync(path.join(__dirname, "..", "assets", "index.html"), "utf8");
const awal = html.indexOf("// === DASHBOARD-MURNI-MULAI ===");
const akhir = html.indexOf("// === DASHBOARD-MURNI-SELESAI ===");
assert(awal >= 0 && akhir > awal, "penanda fungsi murni tidak ditemukan");
const api = {};
eval(html.slice(awal, akhir) +
  ";api.hitungDashboard=hitungDashboard;api.ringkasAbsensi=ringkasAbsensi;" +
  "api.hitungKalkulator=hitungKalkulator;api.bandingSnapshot=bandingSnapshot;api.kunciTanggal=kunciTanggal;");

// Sekarang: 20 Des 2026 10:00 lokal
const kini = new Date(2026, 11, 20, 10, 0, 0).getTime();
const jam = (h) => new Date(2026, 11, 20, h, 0, 0).getTime();
const tgl = (d, h) => new Date(2026, 11, d, h || 9, 0, 0).getTime();
const paket = [
  { status: "belum", cod: 100000, dibuat: jam(7), terkirimPada: null },
  { status: "jalan", cod: 50000, dibuat: jam(7), terkirimPada: null },
  { status: "gudang", cod: 75000, dibuat: jam(7), terkirimPada: null },
  { status: "gagal", cod: 60000, dibuat: jam(7), terkirimPada: null },
  { status: "terkirim", cod: 200000, dibuat: jam(7), terkirimPada: jam(9) },
  { status: "terkirim", cod: 300000, dibuat: tgl(19), terkirimPada: tgl(19, 15) },
  { status: "terkirim", cod: 999000, dibuat: new Date(2026, 10, 5).getTime(), terkirimPada: new Date(2026, 10, 5).getTime() },
];
const dash = api.hitungDashboard(paket, kini);
assert.deepStrictEqual(dash.hari, { dibawa: 2, gudang: 1, retur: 1, diterima: 1, codTerkumpul: 200000, codBelum: 225000, berhasilPersen: 50 });
assert.strictEqual(dash.bulan.diterima, 2);
assert.strictEqual(dash.bulan.codTerkumpul, 500000);
assert.strictEqual(dash.bulan.berhasilPersen, 67); // 2 diterima, 1 retur

const absensi = { "2026-12-01": "masuk", "2026-12-02": "masuk", "2026-12-03": "libur",
  "2026-12-04": "izin", "2026-12-05": "sakit", "2026-11-30": "masuk", "2026-12-20": "masuk" };
assert.deepStrictEqual(api.ringkasAbsensi(absensi, 2026, 11), { masuk: 3, libur: 1, izin: 1, sakit: 1 });

const kalk = api.hitungKalkulator(paket, absensi, { tarif: 2000, targetHari: 80, targetBulan: 100 }, kini);
assert.strictEqual(kalk.estimasiHari, 2000);
assert.strictEqual(kalk.estimasiBulan, 4000);
assert.strictEqual(kalk.sisaTargetHari, 79);
assert.strictEqual(kalk.sisaTargetBulan, 98);
assert.strictEqual(kalk.rataRataPerHariMasuk, 0.7); // 2 paket / 3 hari masuk
assert.strictEqual(kalk.hariLiburBulan, 1);

const banding = api.bandingSnapshot({ dibawa: 85, gudang: 12, retur: 3, diterima: 40 }, dash.hari);
assert.deepStrictEqual(banding.dibawa, { sprinter: 85, lokal: 2, selisih: 83 });
assert.strictEqual(banding.diterima.selisih, 39);
assert.strictEqual(api.kunciTanggal(new Date(2026, 0, 5)), "2026-01-05");

// status gudang terdaftar di UI + form
assert(html.includes('gudang:"GUDANG"') && html.includes('value="gudang"'), "status gudang belum lengkap");
assert(html.includes("Dashboard Kurir") && html.includes("ABSEN MASUK HARI INI"), "penanda dashboard hilang");
console.log("LULUS dashboard: hitungan hari/bulan, absensi, kalkulator, snapshot OK");
