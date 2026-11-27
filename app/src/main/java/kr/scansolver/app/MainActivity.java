package kr.scansolver.app;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.webkit.JavascriptInterface;
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String CAMERA = "android.permission.CAMERA";
    private static final int REQ_CAM = 1;
    private static final int REQ_FILE = 2;

    private WebView web;
    private TextToSpeech tts;
    private volatile boolean ttsReady = false;
    private PermissionRequest pending;
    private ValueCallback<Uri[]> fileCb;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(0x00000080); // FLAG_KEEP_SCREEN_ON

        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.addJavascriptInterface(new Bridge(), "AndroidBridge");
        web.setWebViewClient(new WebViewClient());
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest r) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        if (checkSelfPermission(CAMERA) == 0) {
                            r.grant(r.getResources());
                        } else {
                            pending = r;
                            requestPermissions(new String[]{CAMERA}, REQ_CAM);
                        }
                    }
                });
            }

            @Override
            public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, WebChromeClient.FileChooserParams p) {
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    startActivityForResult(p.createIntent(), REQ_FILE);
                } catch (Exception e) {
                    fileCb = null;
                    return false;
                }
                return true;
            }
        });
        setContentView(web);

        tts = new TextToSpeech(this, new TextToSpeech.OnInitListener() {
            public void onInit(int status) {
                if (status != 0) return; // SUCCESS
                tts.setLanguage(Locale.KOREAN);
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    public void onStart(String id) { }
                    public void onDone(String id) { notifyDone(id); }
                    public void onError(String id) { notifyDone(id); }
                });
                ttsReady = true;
            }
        });

        if (checkSelfPermission(CAMERA) != 0) {
            requestPermissions(new String[]{CAMERA}, REQ_CAM);
        }
        web.loadDataWithBaseURL("https://scansolver.app/", readAsset("index.html"), "text/html", "utf-8", null);
    }

    private String readAsset(String name) {
        try {
            InputStream in = getAssets().open(name);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return new String(out.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return "<p>앱 파일을 읽지 못했습니다.</p>";
        }
    }

    private void notifyDone(String id) {
        final String safe = id == null ? "" : id.replaceAll("[^A-Za-z0-9_]", "");
        runOnUiThread(new Runnable() {
            public void run() {
                if (web != null) web.evaluateJavascript("window.__ttsDone&&window.__ttsDone('" + safe + "')", null);
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        if (code != REQ_CAM || pending == null) return;
        boolean ok = results != null && results.length > 0 && results[0] == 0;
        if (ok) pending.grant(pending.getResources()); else pending.deny();
        pending = null;
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        if (code == REQ_FILE && fileCb != null) {
            fileCb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result, data));
            fileCb = null;
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        if (web != null) web.destroy();
        super.onDestroy();
    }

    class Bridge {
        @JavascriptInterface
        public boolean ready() { return ttsReady; }

        @JavascriptInterface
        public void speak(String text, float rate, String id) {
            if (!ttsReady || text == null) { notifyDone(id); return; }
            tts.setSpeechRate(rate);
            tts.speak(text, 0 /* QUEUE_FLUSH */, null, id);
        }

        /** lang: "ko", "en-US" or "en-GB". English text is read by the engine's native English voice. */
        @JavascriptInterface
        public void speakLang(String text, float rate, String id, String lang) {
            if (!ttsReady || text == null) { notifyDone(id); return; }
            Locale loc = "en-GB".equals(lang) ? Locale.UK : "en-US".equals(lang) ? Locale.US : Locale.KOREAN;
            int r = tts.setLanguage(loc);
            if (r < 0 && loc == Locale.UK) r = tts.setLanguage(Locale.US);
            if (r < 0) tts.setLanguage(Locale.KOREAN);
            tts.setSpeechRate(rate);
            tts.speak(text, 0 /* QUEUE_FLUSH */, null, id);
        }

        @JavascriptInterface
        public void stop() {
            if (tts != null) tts.stop();
        }
    }
}
