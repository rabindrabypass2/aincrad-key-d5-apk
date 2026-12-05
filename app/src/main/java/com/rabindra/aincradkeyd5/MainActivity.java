package com.rabindra.aincradkeyd5;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Bundle;
import android.view.View;
import android.webkit.CookieManager;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.SslErrorHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;

public class MainActivity extends AppCompatActivity {

    private static final String TARGET_URL = "https://aincradmod.com/getkey";
    private static final String CHROME_MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Pro) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/130.0.6723.102 Mobile Safari/537.36";

    private WebView webView;
    private Button btnReload;
    private Button btnBookmark;
    private TextView tvStatus;
    private ProgressBar progressBar;
    private String bookmarkScript = "";
    private boolean mainFrameError = false;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        btnReload = findViewById(R.id.btn_reload);
        btnBookmark = findViewById(R.id.btn_bookmark);
        tvStatus = findViewById(R.id.tv_status);
        progressBar = findViewById(R.id.progress_bar);
        webView = findViewById(R.id.webview);

        bookmarkScript = loadAssetText("bookmark.js");

        webView.setBackgroundColor(Color.WHITE);

        CookieManager cookieManager = CookieManager.getInstance();
        cookieManager.setAcceptCookie(true);
        cookieManager.setAcceptThirdPartyCookies(webView, true);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowContentAccess(true);
        settings.setAllowFileAccess(true);
        settings.setLoadsImagesAutomatically(true);
        settings.setSupportMultipleWindows(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setUserAgentString(CHROME_MOBILE_UA);

        if (WebViewFeature.isFeatureSupported(WebViewFeature.REQUESTED_WITH_HEADER_ALLOW_LIST)) {
            WebSettingsCompat.setRequestedWithHeaderOriginAllowList(settings, Collections.emptySet());
        }

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                progressBar.setVisibility(newProgress < 100 ? View.VISIBLE : View.GONE);
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                result.confirm();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                result.confirm();
                return true;
            }

            @Override
            public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, JsPromptResult result) {
                result.confirm();
                return true;
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @SuppressLint("WebViewClientOnReceivedSslError")
            @Override
            public void onReceivedSslError(WebView view, SslErrorHandler handler, SslError error) {
                handler.proceed();
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request != null && request.getUrl() != null ? request.getUrl().toString() : "";
                return handleUrl(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(url);
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                if (url != null && !"about:blank".equals(url)) {
                    mainFrameError = false;
                    setStatus("#FFA500", "Loading " + extractHost(url));
                }
            }

            @Override
            public void onReceivedError(WebView view, android.webkit.WebResourceRequest request, android.webkit.WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (request != null && request.isForMainFrame()) {
                    mainFrameError = true;
                    setStatus("#FF5252", "Error: " + extractHost(request.getUrl().toString()));
                }
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                if (url == null || "about:blank".equals(url) || mainFrameError) {
                    return;
                }
                String host = extractHost(url);
                if (isScriptBlockedHost(url)) {
                    setStatus("#B0BEC5", "Skip: " + host);
                    return;
                }
                setStatus("#00E676", host);
                runBookmarkScript(url, false);
            }
        });

        btnReload.setOnClickListener(v -> {
            if (webView != null) {
                String current = webView.getUrl();
                if (current == null || current.isEmpty() || "about:blank".equals(current)) {
                    webView.loadUrl(TARGET_URL);
                } else {
                    webView.reload();
                }
            }
        });

        btnReload.setOnLongClickListener(v -> {
            if (webView != null) {
                setStatus("#FFA500", "Home...");
                webView.loadUrl(TARGET_URL);
                Toast.makeText(this, "Loading " + TARGET_URL, Toast.LENGTH_SHORT).show();
            }
            return true;
        });

        btnBookmark.setOnClickListener(v -> {
            String currentUrl = webView != null ? webView.getUrl() : null;
            if (isScriptBlockedHost(currentUrl)) {
                String host = extractHost(currentUrl);
                setStatus("#B0BEC5", "Skip: " + host);
                Toast.makeText(this, "Script disabled on " + host, Toast.LENGTH_SHORT).show();
                return;
            }
            runBookmarkScript(currentUrl, true);
            Toast.makeText(this, "Bookmark executed", Toast.LENGTH_SHORT).show();
        });

        setStatus("#FFA500", "Loading...");
        webView.loadUrl(TARGET_URL);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
            return;
        }
        super.onBackPressed();
    }

    private boolean handleUrl(String url) {
        if (url == null || url.isEmpty()) {
            return true;
        }
        return !(url.startsWith("http://") || url.startsWith("https://"));
    }

    private boolean isScriptBlockedHost(String url) {
        String host = extractHost(url).toLowerCase(java.util.Locale.ROOT);
        return host.equals("aincradmod.com") || host.endsWith(".aincradmod.com")
                || host.equals("vplink.in") || host.endsWith(".vplink.in");
    }

    private void runBookmarkScript(String url, boolean manual) {
        if (webView == null || bookmarkScript.isEmpty() || isScriptBlockedHost(url)) {
            return;
        }
        String payload = manual
                ? bookmarkScript
                : "(function(){try{var t=(document.title||'').toLowerCase();" +
                  "var b=document.body?(document.body.innerText||''):'';" +
                  "if(t.indexOf('just a moment')!==-1||b.indexOf('Performing security verification')!==-1||document.querySelector('#challenge-form'))return;" +
                  "}catch(e){}" +
                  bookmarkScript + "})();";
        webView.evaluateJavascript(payload, value -> {
            if (manual) {
                String host = extractHost(webView.getUrl());
                setStatus("#00E676", "Bookmark -> " + host);
            }
        });
    }

    private void setStatus(String hexColor, String text) {
        if (tvStatus != null) {
            tvStatus.setTextColor(Color.parseColor(hexColor));
            tvStatus.setText(text);
        }
    }

    private String extractHost(String url) {
        if (url == null) {
            return "";
        }
        try {
            String host = Uri.parse(url).getHost();
            return host != null ? host : url;
        } catch (Exception e) {
            return url;
        }
    }

    private String loadAssetText(String name) {
        StringBuilder sb = new StringBuilder();
        try (InputStream is = getAssets().open(name);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (IOException e) {
            return "";
        }
        return sb.toString();
    }
}
