package id.kameragps.app;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.ViewGroup;
import android.webkit.GeolocationPermissions;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.webkit.WebViewAssetLoader;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Kamera GPS: membungkus aplikasi web (assets/index.html) dalam WebView,
 * lalu menyambungkan kamera, GPS, galeri, dan bagikan milik Android.
 */
public class MainActivity extends Activity {

    private static final String HOST = "appassets.androidplatform.net";
    private static final String HOME = "https://" + HOST + "/assets/index.html";
    private static final int REQ_FILE = 10;
    private static final int REQ_LOC = 11;
    private static final int REQ_STORAGE = 12;
    private static final int REQ_MEDIA = 13;
    private static final String MEDIA_LOC = "android.permission.ACCESS_MEDIA_LOCATION";

    private WebView web;
    private ValueCallback<Uri[]> fileCb;
    private Uri cameraUri;
    private GeolocationPermissions.Callback geoCb;
    private String geoOrigin;
    private Intent pendingPick;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0B0C0E"));
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#0B0C0E"));
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        // Jaga konten agar tidak tertutup status bar / navigasi (Android 15 edge-to-edge).
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            v.setPadding(i.left, i.top, i.right, i.bottom);
            return WindowInsetsCompat.CONSUMED;
        });

        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this))
                .build();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setGeolocationEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false);

        web.addJavascriptInterface(new Bridge(), "AndroidBridge");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                return loader.shouldInterceptRequest(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri u = request.getUrl();
                if (HOST.equals(u.getHost())) return false;
                // Tautan luar (mis. Google Maps) dibuka di aplikasi lain.
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception ignored) {
                }
                return true;
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onGeolocationPermissionsShowPrompt(String origin, GeolocationPermissions.Callback callback) {
                if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    callback.invoke(origin, true, false);
                    return;
                }
                geoCb = callback;
                geoOrigin = origin;
                requestPermissions(new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOC);
            }

            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = callback;
                cameraUri = null;
                Intent intent;
                if (params.isCaptureEnabled()) {
                    // Tombol "Buka kamera": langsung ke aplikasi kamera.
                    try {
                        File dir = new File(getCacheDir(), "camera");
                        dir.mkdirs();
                        File f = new File(dir, "IMG_" + System.currentTimeMillis() + ".jpg");
                        cameraUri = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".files", f);
                        intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
                        intent.putExtra(MediaStore.EXTRA_OUTPUT, cameraUri);
                        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    } catch (Exception e) {
                        intent = galleryIntent();
                    }
                } else {
                    intent = galleryIntent();
                    // Izin agar data GPS di foto galeri tidak dihapus oleh Android (10+).
                    if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(MEDIA_LOC) != PackageManager.PERMISSION_GRANTED) {
                        pendingPick = intent;
                        requestPermissions(new String[]{MEDIA_LOC}, REQ_MEDIA);
                        return true;
                    }
                }
                try {
                    startActivityForResult(intent, REQ_FILE);
                } catch (Exception e) {
                    try {
                        startActivityForResult(Intent.createChooser(contentIntent(), "Pilih foto"), REQ_FILE);
                    } catch (Exception e2) {
                        fileCb.onReceiveValue(null);
                        fileCb = null;
                        return false;
                    }
                }
                return true;
            }
        });

        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl(HOME);
    }

    /**
     * Salin foto pilihan ke cache dalam bentuk aslinya (dengan metadata GPS bila
     * diizinkan), supaya aplikasi web bisa membaca lokasi dan jam dari EXIF.
     */
    private Uri copyOriginal(Uri src) {
        try {
            Uri media = src;
            if (!"media".equals(src.getAuthority())) {
                // Google Foto menyelipkan URI media asli di dalam path-nya.
                for (String seg : src.getPathSegments()) {
                    if (seg.startsWith("content://media/")) {
                        media = Uri.parse(seg);
                        break;
                    }
                }
            }
            InputStream in = null;
            if (Build.VERSION.SDK_INT >= 29 && "media".equals(media.getAuthority())
                    && checkSelfPermission(MEDIA_LOC) == PackageManager.PERMISSION_GRANTED) {
                try {
                    in = getContentResolver().openInputStream(MediaStore.setRequireOriginal(media));
                } catch (Exception e) {
                    in = null;
                }
            }
            if (in == null) in = getContentResolver().openInputStream(src);
            if (in == null) return src;
            String type = getContentResolver().getType(src);
            String ext = "jpg";
            if (type != null) {
                if (type.contains("png")) ext = "png";
                else if (type.contains("webp")) ext = "webp";
                else if (type.contains("heic") || type.contains("heif")) ext = "heic";
            }
            File dir = new File(getCacheDir(), "camera");
            dir.mkdirs();
            File f = new File(dir, "PICK_" + System.currentTimeMillis() + "." + ext);
            try (InputStream is = in; FileOutputStream os = new FileOutputStream(f)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
            }
            return FileProvider.getUriForFile(this, getPackageName() + ".files", f);
        } catch (Exception e) {
            return src;
        }
    }

    private Intent galleryIntent() {
        return new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
    }

    private Intent contentIntent() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        return i;
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_FILE || fileCb == null) return;
        Uri[] result = null;
        if (resultCode == RESULT_OK) {
            if (data != null && data.getData() != null) result = new Uri[]{copyOriginal(data.getData())};
            else if (cameraUri != null) result = new Uri[]{cameraUri};
        }
        fileCb.onReceiveValue(result);
        fileCb = null;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_MEDIA && pendingPick != null) {
            Intent it = pendingPick;
            pendingPick = null;
            try {
                startActivityForResult(it, REQ_FILE);
            } catch (Exception e) {
                try {
                    startActivityForResult(Intent.createChooser(contentIntent(), "Pilih foto"), REQ_FILE);
                } catch (Exception e2) {
                    if (fileCb != null) fileCb.onReceiveValue(null);
                    fileCb = null;
                }
            }
            return;
        }
        if (requestCode == REQ_LOC && geoCb != null) {
            boolean ok = false;
            for (int g : grantResults) if (g == PackageManager.PERMISSION_GRANTED) ok = true;
            geoCb.invoke(geoOrigin, ok, false);
            geoCb = null;
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        web.saveState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onPause() {
        web.onPause();
        super.onPause();
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    /** Dipanggil dari JavaScript sebagai window.AndroidBridge. */
    private class Bridge {

        @JavascriptInterface
        public String saveImage(String b64, String name) {
            try {
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                    cv.put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg");
                    cv.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/KameraGPS");
                    cv.put(MediaStore.Images.Media.IS_PENDING, 1);
                    Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv);
                    if (u == null) return "error";
                    try (OutputStream os = getContentResolver().openOutputStream(u)) {
                        if (os == null) return "error";
                        os.write(bytes);
                    }
                    cv.clear();
                    cv.put(MediaStore.Images.Media.IS_PENDING, 0);
                    getContentResolver().update(u, cv, null, null);
                } else {
                    if (checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                        runOnUiThread(() -> requestPermissions(
                                new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_STORAGE));
                        return "perm";
                    }
                    File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "KameraGPS");
                    dir.mkdirs();
                    File f = new File(dir, name);
                    try (FileOutputStream os = new FileOutputStream(f)) {
                        os.write(bytes);
                    }
                    sendBroadcast(new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.fromFile(f)));
                }
                return "ok";
            } catch (Exception e) {
                return "error";
            }
        }

        @JavascriptInterface
        public String shareImage(String b64, String name) {
            try {
                byte[] bytes = Base64.decode(b64, Base64.DEFAULT);
                File dir = new File(getCacheDir(), "share");
                dir.mkdirs();
                File f = new File(dir, name);
                try (FileOutputStream os = new FileOutputStream(f)) {
                    os.write(bytes);
                }
                Uri u = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".files", f);
                final Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("image/jpeg");
                send.putExtra(Intent.EXTRA_STREAM, u);
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                runOnUiThread(() -> startActivity(Intent.createChooser(send, "Bagikan foto")));
                return "ok";
            } catch (Exception e) {
                return "error";
            }
        }

        @JavascriptInterface
        public void toast(String text) {
            runOnUiThread(() -> Toast.makeText(MainActivity.this, text, Toast.LENGTH_SHORT).show());
        }
    }
}
