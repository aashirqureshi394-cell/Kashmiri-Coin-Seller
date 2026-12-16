package com.qureshi.kashmiricoinseller;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

public class MainActivity extends Activity {
    private WebView webView;
    private static final String WHATSAPP_BUSINESS = "com.whatsapp.w4b";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setDatabaseEnabled(true);
        webView.setWebViewClient(new WebViewClient() {
            private boolean openExternal(Uri uri) {
                String scheme = uri.getScheme();
                if ("file".equals(scheme)) return false;
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                    if ("https".equals(scheme) && uri.getHost() != null &&
                        (uri.getHost().equals("wa.me") || uri.getHost().equals("api.whatsapp.com"))) {
                        intent.setPackage(WHATSAPP_BUSINESS);
                    } else if ("whatsapp".equals(scheme)) {
                        intent.setPackage(WHATSAPP_BUSINESS);
                    }
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                        "WhatsApp Business انسٹال نہیں ہے یا کھل نہیں سکا۔", Toast.LENGTH_LONG).show();
                }
                return true;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return openExternal(request.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url.startsWith("file:///android_asset/")) return false;
                return openExternal(Uri.parse(url));
            }
        });
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
