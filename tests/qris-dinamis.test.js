// Tes QRIS dinamis KurirPintar: konversi payload statis -> dinamis,
// CRC16-CCITT, dan encode QR lalu decode kembali (jsQR) harus sama persis.
// Jalankan: node tests/qris-dinamis.test.js
"use strict";
const fs = require("fs");
const path = require("path");
const assert = require("assert");

const html = fs.readFileSync(path.join(__dirname, "..", "assets", "index.html"), "utf8");
const scripts = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map((m) => m[1]);
assert.strictEqual(scripts.length, 3, "harus ada 3 blok script (jsQR, ZXing, aplikasi)");

// Blok 1: jsQR + qrcode-generator (MIT, dibundel offline)
const lib = {};
const termuat = new Function("self", scripts[0] +
  "\n;return {jsQR: (typeof jsQR!=='undefined'?jsQR:self.jsQR), qrcode: qrcode};")
  .call(lib, lib);
const { jsQR, qrcode } = termuat;
assert.strictEqual(typeof jsQR, "function", "jsQR termuat");
assert.strictEqual(typeof qrcode, "function", "qrcode-generator termuat");

// Blok terakhir: ambil fungsi QRIS murni saja (sebelum kode UI yang butuh DOM)
const app = scripts[scripts.length - 1];
const potong = app.slice(0, app.indexOf('var KUNCI="kurirpintar_paket_v1"'));
const fn = new Function(potong + "\n;return {crc16Qris, parseTlvQris, qrisValid, qrisDinamis};")();

// CRC16-CCITT vektor baku: "123456789" -> 29B1
assert.strictEqual(fn.crc16Qris("123456789"), "29B1", "CRC16-CCITT vektor baku");

// Payload QRIS statis sintetis (bukan QRIS asli siapa pun)
function tlv(tag, val) { return tag + String(val.length).padStart(2, "0") + val; }
const merchant = tlv("00", "ID.CO.QRIS.WWW") + tlv("01", "9360091530000000002") +
  tlv("02", "26000000000003") + tlv("03", "UMI");
let statis = tlv("00", "01") + tlv("01", "11") + tlv("26", merchant) +
  tlv("51", tlv("00", "ID.CO.QRIS.WWW") + tlv("02", "ID1020000000000") + tlv("03", "UMI")) +
  tlv("52", "5411") + tlv("53", "360") + tlv("58", "ID") +
  tlv("59", "TOKO CONTOH") + tlv("60", "JAKARTA") + tlv("61", "10110") +
  tlv("62", tlv("07", "A01")) + "6304";
statis += fn.crc16Qris(statis);
assert.ok(fn.qrisValid(statis), "payload statis sintetis valid");

for (const nominal of [1000, 75500, 150000, 2500000]) {
  const dinamis = fn.qrisDinamis(statis, nominal);
  assert.ok(dinamis, "dinamis terbentuk untuk " + nominal);
  assert.ok(fn.qrisValid(dinamis), "CRC dinamis valid untuk " + nominal);
  const tags = Object.fromEntries(fn.parseTlvQris(dinamis).map((e) => [e.tag, e.val]));
  assert.strictEqual(tags["01"], "12", "tag 01 jadi dinamis (12)");
  assert.strictEqual(tags["54"], String(nominal), "tag 54 = nominal COD");
  assert.strictEqual(tags["53"], "360", "mata uang IDR tetap");
  assert.strictEqual(tags["59"], "TOKO CONTOH", "nama merchant tidak berubah");
  // Encode ke QR (mode byte, EC M) lalu decode dengan jsQR: harus identik
  const qr = qrcode(0, "M");
  qr.addData(dinamis, "Byte");
  qr.make();
  const n = qr.getModuleCount(), skala = 6, tepi = 4, ukuran = (n + tepi * 2) * skala;
  const piksel = new Uint8ClampedArray(ukuran * ukuran * 4).fill(255);
  for (let r = 0; r < n; r++) for (let c = 0; c < n; c++) if (qr.isDark(r, c)) {
    for (let dy = 0; dy < skala; dy++) for (let dx = 0; dx < skala; dx++) {
      const i = (((r + tepi) * skala + dy) * ukuran + (c + tepi) * skala + dx) * 4;
      piksel[i] = piksel[i + 1] = piksel[i + 2] = 0;
    }
  }
  const hasil = jsQR(piksel, ukuran, ukuran);
  assert.ok(hasil, "QR dinamis terbaca jsQR untuk " + nominal);
  assert.strictEqual(hasil.data, dinamis, "decode QR = payload dinamis persis");
}

// Kasus gagal harus aman (fallback statis di UI)
assert.strictEqual(fn.qrisDinamis(statis, 0), null, "nominal 0 ditolak");
assert.strictEqual(fn.qrisDinamis("bukan qris", 50000), null, "payload rusak ditolak");
assert.strictEqual(fn.qrisValid(statis.slice(0, -1) + "0"), false, "CRC salah terdeteksi");

console.log("LULUS: CRC16, konversi statis->dinamis (tag 01/54/63), encode QR + decode jsQR identik untuk 4 nominal.");
