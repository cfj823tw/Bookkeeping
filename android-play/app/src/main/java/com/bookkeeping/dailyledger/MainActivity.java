package com.bookkeeping.dailyledger;

import android.Manifest;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.speech.RecognizerIntent;
import android.view.View;
import android.view.Window;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import android.util.Base64;

import org.json.JSONObject;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int VOICE_REQUEST = 4101;
    private static final int AUDIO_PERMISSION_REQUEST = 4102;
    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(0xFFF3F5EF);
        getWindow().setNavigationBarColor(0xFFF3F5EF);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);

        webView = new WebView(this);
        webView.setBackgroundColor(0xFFF3F5EF);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setDatabaseEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setAllowContentAccess(false);
        webView.getSettings().setMediaPlaybackRequiresUserGesture(true);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                return !"file".equals(uri.getScheme());
            }
        });
        webView.addJavascriptInterface(new AndroidVoiceBridge(), "AndroidVoice");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    private final class AndroidVoiceBridge {
        @JavascriptInterface
        public void startVoiceInput() {
            runOnUiThread(() -> {
                if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, AUDIO_PERMISSION_REQUEST);
                } else {
                    launchSpeechRecognizer();
                }
            });
        }

        @JavascriptInterface
        public void saveCsv(String base64Csv) {
            runOnUiThread(() -> writeCsvToDownloads(base64Csv));
        }
    }

    private void launchSpeechRecognizer() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "zh-TW");
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "zh-TW");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, getString(R.string.voice_prompt));
        try {
            startActivityForResult(intent, VOICE_REQUEST);
        } catch (Exception error) {
            sendToPage("onNativeVoiceError", getString(R.string.voice_unavailable));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == AUDIO_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                launchSpeechRecognizer();
            } else {
                sendToPage("onNativeVoiceError", getString(R.string.mic_permission_needed));
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != VOICE_REQUEST) return;
        if (resultCode == RESULT_OK && data != null) {
            ArrayList<String> matches = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (matches != null && !matches.isEmpty()) {
                sendToPage("onNativeVoiceResult", matches.get(0));
                return;
            }
        }
        sendToPage("onNativeVoiceError", getString(R.string.voice_not_recognized));
    }

    private void sendToPage(String callback, String value) {
        if (webView == null) return;
        String js = "window." + callback + "(" + JSONObject.quote(value) + ")";
        runOnUiThread(() -> webView.evaluateJavascript(js, null));
    }

    private void writeCsvToDownloads(String base64Csv) {
        Uri savedUri = null;
        try {
            byte[] csv = Base64.decode(base64Csv, Base64.DEFAULT);
            String date = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
            ContentValues values = new ContentValues();
            values.put(MediaStore.MediaColumns.DISPLAY_NAME, "daily-bookkeeping-" + date + ".csv");
            values.put(MediaStore.MediaColumns.MIME_TYPE, "text/csv");
            values.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/DailyBookkeeping");
            savedUri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
            if (savedUri == null) throw new IllegalStateException("Could not create download file");
            try (OutputStream output = getContentResolver().openOutputStream(savedUri)) {
                if (output == null) throw new IllegalStateException("Could not open download file");
                output.write(csv);
            }
            Toast.makeText(this, R.string.csv_saved, Toast.LENGTH_LONG).show();
        } catch (Exception error) {
            if (savedUri != null) getContentResolver().delete(savedUri, null, null);
            Toast.makeText(this, R.string.csv_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("AndroidVoice");
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
