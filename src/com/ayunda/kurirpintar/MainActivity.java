package com.ayunda.kurirpintar;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.ViewGroup;
import android.Manifest;
import android.content.pm.PackageManager;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.content.ComponentName;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Base64;
import com.googlecode.tesseract.android.TessBaseAPI;
import org.json.JSONObject;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private WebView webView;
    private ValueCallback<Uri[]> fileCallback;
    private static final int REQ_FILE = 42;
    private static final String SPRINTER_PKG = "com.jt.express.indonesia.operate.out";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(true);
        // OCR offline (Tesseract.js worker + data bahasa di assets/ocr)
        // dimuat dari file:// — izinkan akses antar-file lokal aplikasi ini.
        s.setAllowFileAccessFromFileURLs(true);
        s.setAllowUniversalAccessFromFileURLs(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        if (Build.VERSION.SDK_INT >= 23
                && checkSelfPermission(Manifest.permission.CAMERA)
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 43);
        }
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                // Hanya kamera (scan resi); sumber daya lain ditolak.
                for (String resource : request.getResources()) {
                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
                        runOnUiThread(new Runnable() {
                            @Override
                            public void run() {
                                request.grant(new String[]{
                                        PermissionRequest.RESOURCE_VIDEO_CAPTURE});
                            }
                        });
                        return;
                    }
                }
                request.deny();
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback,
                                             FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                Intent intent = params.createIntent();
                try {
                    startActivityForResult(intent, REQ_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    toast("Tidak ada aplikasi pemilih file.");
                    return false;
                }
                return true;
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                if (url.startsWith("file:///android_asset/")) return false;
                openExternal(url);
                return true;
            }
        });
        webView.addJavascriptInterface(new Bridge(), "AndroidBridge");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE && fileCallback != null) {
            Uri[] result = null;
            if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                result = new Uri[]{data.getData()};
            }
            fileCallback.onReceiveValue(result);
            fileCallback = null;
        }
    }

    private void openExternal(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Exception e) {
            toast("Tidak ada aplikasi untuk membuka: " + url);
        }
    }

    private void toast(final String msg) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    public class Bridge {
        @JavascriptInterface
        public void openUrl(String url) { openExternal(url); }

        @JavascriptInterface
        public void copyText(String text) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("resi", text));
            toast("Disalin: " + text);
        }

        @JavascriptInterface
        public String openSprinter() {
            Intent launch = getPackageManager().getLaunchIntentForPackage(SPRINTER_PKG);
            if (launch == null) {
                return "Aplikasi Sprinter tidak ditemukan di HP ini. Pasang/buka Sprinter resmi dulu, lalu coba lagi.";
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                startActivity(launch);
                return "Membuka Sprinter… login tetap di aplikasi resmi.";
            } catch (Exception e) {
                return "Gagal membuka Sprinter: " + e.getMessage();
            }
        }


        @JavascriptInterface
        public boolean isAccessibilityEnabled() {
            String enabled = Settings.Secure.getString(
                    getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (enabled == null) return false;
            ComponentName cn = new ComponentName(MainActivity.this, SprinterReaderService.class);
            TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
            splitter.setString(enabled);
            while (splitter.hasNext()) {
                ComponentName c = ComponentName.unflattenFromString(splitter.next());
                if (cn.equals(c)) return true;
            }
            return false;
        }

        @JavascriptInterface
        public String openAccessibilitySettings() {
            // Deep link sedekat mungkin ke layanan KurirPintar (Android 13+),
            // fallback daftar aksesibilitas umum.
            try {
                Intent intent = new Intent(
                        "android.settings.ACCESSIBILITY_DETAILS_SETTINGS");
                intent.putExtra("android.provider.extra.ACCESSIBILITY_COMPONENT_NAME",
                        new ComponentName(MainActivity.this,
                                SprinterReaderService.class).flattenToString());
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                return "Nyalakan Pembaca Sprinter KurirPintar di halaman ini, sekali saja.";
            } catch (Exception e) {
                try {
                    Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    return "Pilih KurirPintar lalu nyalakan, sekali saja.";
                } catch (Exception e2) {
                    return "Pengaturan aksesibilitas tidak bisa dibuka: " + e2.getMessage();
                }
            }
        }

        @JavascriptInterface
        public String getSprinterReading() {
            SharedPreferences sp = getSharedPreferences(
                    SprinterReaderService.PREFS, Context.MODE_PRIVATE);
            try {
                JSONObject o = new JSONObject();
                o.put("waktu", sp.getLong("waktu", 0));
                o.put("teks", sp.getString("teks", ""));
                return o.toString();
            } catch (Exception e) {
                return "{\"waktu\":0,\"teks\":\"\"}";
            }
        }

        @JavascriptInterface
        public void ocrImage(final String base64Jpeg) {
            // OCR native offline (Tesseract4Android + bahasa Indonesia).
            new Thread(new Runnable() {
                @Override
                public void run() {
                    String hasil = "";
                    String galat = "";
                    TessBaseAPI api = null;
                    try {
                        File dir = new File(getFilesDir(), "tessdata");
                        File data = new File(dir, "ind.traineddata");
                        if (!data.exists() || data.length() == 0) {
                            dir.mkdirs();
                            InputStream in = new GZIPInputStream(
                                    getAssets().open("ocr/ind.traineddata.gz"));
                            FileOutputStream out = new FileOutputStream(data);
                            byte[] buf = new byte[65536];
                            int n;
                            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                            out.close();
                            in.close();
                        }
                        byte[] bytes = Base64.decode(base64Jpeg, Base64.DEFAULT);
                        Bitmap bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                        if (bmp == null) throw new Exception("Gambar tidak terbaca");
                        api = new TessBaseAPI();
                        if (!api.init(getFilesDir().getAbsolutePath(), "ind")) {
                            throw new Exception("Mesin OCR gagal mulai");
                        }
                        api.setPageSegMode(6);
                        api.setImage(bmp);
                        hasil = api.getUTF8Text();
                        if (hasil == null) hasil = "";
                    } catch (Exception e) {
                        galat = e.getMessage() == null ? "OCR gagal" : e.getMessage();
                    } finally {
                        if (api != null) {
                            try { api.recycle(); } catch (Exception ignored) {}
                        }
                    }
                    final String js = "window.__ocrSelesai && window.__ocrSelesai("
                            + JSONObject.quote(hasil) + "," + JSONObject.quote(galat) + ")";
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            if (webView != null) webView.evaluateJavascript(js, null);
                        }
                    });
                }
            }).start();
        }

        @JavascriptInterface
        public String saveCsv(String fileName, String content) {
            try {
                byte[] bytes = content.getBytes(StandardCharsets.UTF_8);
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                    cv.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
                    cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    Uri uri = getContentResolver().insert(
                            MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (uri == null) return "Gagal membuat file di Download.";
                    OutputStream os = getContentResolver().openOutputStream(uri);
                    if (os == null) return "Gagal membuka file di Download.";
                    os.write(bytes);
                    os.close();
                    return "CSV tersimpan di folder Download: " + fileName;
                } else {
                    File dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                    if (dir == null) dir = getFilesDir();
                    File f = new File(dir, fileName);
                    FileOutputStream fos = new FileOutputStream(f);
                    fos.write(bytes);
                    fos.close();
                    return "CSV tersimpan: " + f.getAbsolutePath();
                }
            } catch (Exception e) {
                return "Gagal menyimpan CSV: " + e.getMessage();
            }
        }
    }
}
