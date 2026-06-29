package com.discuz.foxapp;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.button.MaterialButton;

public class MainActivity extends AppCompatActivity {

    public static final String EXTRA_SERVER_URL = "extra_server_url";
    private static final String DEFAULT_URL = "http://192.168.1.66";

    private WebView webView;
    private ProgressBar progressBar;
    private LinearLayout layoutError;
    private TextView tvError;
    private TextView tvTitle;
    private MaterialButton btnRetry;
    private Toolbar toolbar;
    private ImageButton btnSwitchServer;
    private ImageButton btnGoHome;

    private String currentServerUrl = DEFAULT_URL;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Set status bar color
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            Window window = getWindow();
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            window.setStatusBarColor(getResources().getColor(R.color.fox_status_bar));
        }

        setContentView(R.layout.activity_main);

        toolbar = findViewById(R.id.toolbar);
        tvTitle = findViewById(R.id.tvTitle);
        progressBar = findViewById(R.id.progressBar);
        webView = findViewById(R.id.webView);
        layoutError = findViewById(R.id.layoutError);
        tvError = findViewById(R.id.tvError);
        btnRetry = findViewById(R.id.btnRetry);
        btnSwitchServer = findViewById(R.id.btnSwitchServer);
        btnGoHome = findViewById(R.id.btnGoHome);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        setupWebView();
        setupRetryButton();
        setupToolbarButtons();

        // Get server URL from intent or preferences
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra(EXTRA_SERVER_URL)) {
            currentServerUrl = intent.getStringExtra(EXTRA_SERVER_URL);
        } else {
            ServerPrefs prefs = new ServerPrefs(this);
            String last = prefs.getLastServer();
            if (last != null && !last.isEmpty()) {
                currentServerUrl = last;
            }
        }

        loadUrl(currentServerUrl);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setupWebView() {
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setAllowContentAccess(true);
        webView.getSettings().setDatabaseEnabled(true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            webView.getSettings().setMixedContentMode(
                android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            );
        }

        webView.getSettings().setUseWideViewPort(true);
        webView.getSettings().setLoadWithOverviewMode(true);
        webView.getSettings().setSupportZoom(true);
        webView.getSettings().setBuiltInZoomControls(false);
        webView.getSettings().setDisplayZoomControls(false);

        String originalUA = webView.getSettings().getUserAgentString();
        webView.getSettings().setUserAgentString(
            originalUA + " FoxForum/1.0 (Discuz-X3.5)"
        );

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                String url = request.getUrl().toString();
                Uri uri = Uri.parse(url);
                String host = uri.getHost() != null ? uri.getHost() : "";

                // Check if the URL belongs to current server
                String currentHost = Uri.parse(currentServerUrl).getHost();
                if (currentHost != null && host.contains(currentHost)) {
                    view.loadUrl(url);
                    return false;
                }
                // Also allow relative paths
                if (url.startsWith(currentServerUrl)) {
                    view.loadUrl(url);
                    return false;
                }
                // Open external links in browser
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                try {
                    startActivity(intent);
                } catch (Exception e) {
                    view.loadUrl(url);
                }
                return true;
            }

            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                progressBar.setVisibility(View.VISIBLE);
                layoutError.setVisibility(View.GONE);
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE);
                layoutError.setVisibility(View.GONE);
                if (view.getTitle() != null && !view.getTitle().isEmpty()) {
                    tvTitle.setText(view.getTitle());
                }
            }

            @Override
            public void onReceivedError(WebView view, int errorCode,
                                        String description, String failingUrl) {
                super.onReceivedError(view, errorCode, description, failingUrl);
                showError(description);
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress == 100) {
                    progressBar.setVisibility(View.GONE);
                } else {
                    progressBar.setVisibility(View.VISIBLE);
                    progressBar.setProgress(newProgress);
                }
            }
        });
    }

    private void setupRetryButton() {
        btnRetry.setOnClickListener(v -> {
            layoutError.setVisibility(View.GONE);
            webView.setVisibility(View.VISIBLE);
            loadUrl(currentServerUrl);
        });
    }

    private void setupToolbarButtons() {
        // Switch server button - opens server list
        btnSwitchServer.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ServerListActivity.class);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        // Go home button - reload current server root
        btnGoHome.setOnClickListener(v -> {
            loadUrl(currentServerUrl);
        });
    }

    private void loadUrl(String url) {
        currentServerUrl = url;
        layoutError.setVisibility(View.GONE);
        webView.setVisibility(View.VISIBLE);
        webView.loadUrl(url);
        // Save to preferences
        ServerPrefs prefs = new ServerPrefs(this);
        prefs.saveServer(url);
    }

    private void showError(String message) {
        runOnUiThread(() -> {
            webView.setVisibility(View.GONE);
            layoutError.setVisibility(View.VISIBLE);
            tvError.setText(message != null ? message : getString(R.string.error_network));
            progressBar.setVisibility(View.GONE);
        });
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK && webView.canGoBack()) {
            webView.goBack();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) {
            webView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) {
            webView.onPause();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.loadDataWithBaseURL(null, "", "text/html", "utf-8", null);
            webView.clearHistory();
            webView.destroy();
        }
        super.onDestroy();
    }
}
