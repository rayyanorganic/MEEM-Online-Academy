package com.meem.academy;

import android.app.Activity;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.core.content.FileProvider;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private WebView web;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(0xff062c5b);
        getWindow().setNavigationBarColor(0xff062c5b);
        web = new WebView(this);
        web.setBackgroundColor(0xffdff3ff);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.addJavascriptInterface(new BookBridge(), "MeemBooks");
        web.setWebViewClient(new WebViewClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private boolean validBook(String name) {
        return name != null && name.matches("book([0-1][0-9]|18)\\.pdf") && !name.contains("..");
    }
    private class BookBridge {
        @JavascriptInterface public void downloadBook(String name) {
            runOnUiThread(() -> {
                try {
                    if (!validBook(name)) throw new Exception("Invalid book");
                    String path = "books/" + name;
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Downloads.DISPLAY_NAME, name);
                    values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
                    values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MEEM Online Academy");
                    Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                    if (uri == null) throw new Exception("Could not create download");
                    try (InputStream in = getAssets().open(path); OutputStream out = getContentResolver().openOutputStream(uri)) {
                        if (out == null) throw new Exception("Could not save file");
                        byte[] buffer = new byte[8192]; int n; while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
                    }
                    Toast.makeText(MainActivity.this, "PDF Downloads folder میں محفوظ ہوگئی", Toast.LENGTH_LONG).show();
                } catch (Exception e) { Toast.makeText(MainActivity.this, "Download ناکام: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
            });
        }
        @JavascriptInterface public void readBook(String name) {
            runOnUiThread(() -> {
                try {
                    if (!validBook(name)) throw new Exception("Invalid book");
                    File dir = new File(getCacheDir(), "books"); dir.mkdirs();
                    File file = new File(dir, name);
                    try (InputStream in = getAssets().open("books/" + name); FileOutputStream out = new FileOutputStream(file)) {
                        byte[] buffer = new byte[8192]; int n; while ((n = in.read(buffer)) > 0) out.write(buffer, 0, n);
                    }
                    Uri uri = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".provider", file);
                    Intent intent = new Intent(Intent.ACTION_VIEW); intent.setDataAndType(uri, "application/pdf");
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    startActivity(Intent.createChooser(intent, "PDF کھولنے کے لیے ایپ منتخب کریں"));
                } catch (Exception e) { Toast.makeText(MainActivity.this, "PDF نہیں کھل سکی: " + e.getMessage(), Toast.LENGTH_LONG).show(); }
            });
        }
    }
    @Override public void onBackPressed() { if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
