package com.ayunda.kurirpintar;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Pembaca layar Sprinter (Mode Otomatis).
 * HANYA membaca teks yang tampil saat aplikasi J&T Sprinter di foreground.
 * Aplikasi lain diabaikan. Tidak mengetik, tidak mengklik, tidak membaca
 * kolom password. Hasil bacaan disimpan lokal (SharedPreferences) untuk
 * dirangkum KurirPintar; tidak dikirim ke server mana pun.
 */
public class SprinterReaderService extends AccessibilityService {
    static final String SPRINTER_PKG = "com.jt.express.indonesia.operate.out";
    static final String PREFS = "kurirpintar_sprinter";
    private long terakhirProses = 0;
    private String teksTerakhir = "";

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        if (!SPRINTER_PKG.equals(event.getPackageName().toString())) return;
        long sekarang = System.currentTimeMillis();
        if (sekarang - terakhirProses < 700) return;
        terakhirProses = sekarang;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;
        List<String> baris = new ArrayList<>();
        kumpulkan(root, baris, 0);
        root.recycle();
        if (baris.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        String sebelumnya = null;
        for (String b : baris) {
            if (b.equals(sebelumnya)) continue;
            sebelumnya = b;
            if (sb.length() > 0) sb.append('\n');
            sb.append(b);
            if (sb.length() > 20000) break;
        }
        String teks = sb.toString();
        if (teks.equals(teksTerakhir)) return;
        teksTerakhir = teks;
        SharedPreferences.Editor e = getSharedPreferences(PREFS, MODE_PRIVATE).edit();
        e.putString("teks", teks);
        e.putLong("waktu", sekarang);
        e.apply();
    }

    private void kumpulkan(AccessibilityNodeInfo node, List<String> out, int kedalaman) {
        if (node == null || kedalaman > 40 || out.size() > 600) return;
        try {
            if (!node.isPassword() && node.isVisibleToUser()) {
                CharSequence t = node.getText();
                if (t == null || t.toString().trim().isEmpty()) {
                    t = node.getContentDescription();
                }
                if (t != null) {
                    String s = t.toString().trim();
                    if (!s.isEmpty()) out.add(s);
                }
            }
            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo anak = node.getChild(i);
                if (anak != null) {
                    kumpulkan(anak, out, kedalaman + 1);
                    anak.recycle();
                }
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onInterrupt() {
    }
}
