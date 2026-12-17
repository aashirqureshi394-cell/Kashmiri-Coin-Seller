package com.qureshi.kashmiricoinseller;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.ViewGroup;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.WebChromeClient;
import android.widget.EditText;
import android.widget.LinearLayout;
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
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onJsPrompt(WebView view, String url, String message, String defaultValue, JsPromptResult result) {
                EditText input = new EditText(MainActivity.this);
                input.setSingleLine(true);
                input.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
                input.setText(defaultValue == null ? "" : defaultValue);
                input.setSelectAllOnFocus(true);
                int pad = (int) (20 * getResources().getDisplayMetrics().density);
                LinearLayout container = new LinearLayout(MainActivity.this);
                container.setPadding(pad, 0, pad, 0);
                container.addView(input, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                AlertDialog dialog = new AlertDialog.Builder(MainActivity.this)
                    .setTitle("ادائیگی درج کریں")
                    .setMessage(message)
                    .setView(container)
                    .setPositiveButton("محفوظ کریں", (d, w) -> result.confirm(input.getText().toString()))
                    .setNegativeButton("منسوخ", (d, w) -> result.cancel())
                    .create();
                dialog.setOnCancelListener(d -> result.cancel());
                dialog.show();
                input.requestFocus();
                return true;
            }

            @Override
            public boolean onJsAlert(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this).setMessage(message)
                    .setPositiveButton("ٹھیک ہے", (d, w) -> result.confirm())
                    .setOnCancelListener(d -> result.cancel()).show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView view, String url, String message, JsResult result) {
                new AlertDialog.Builder(MainActivity.this).setMessage(message)
                    .setPositiveButton("ہاں", (d, w) -> result.confirm())
                    .setNegativeButton("نہیں", (d, w) -> result.cancel())
                    .setOnCancelListener(d -> result.cancel()).show();
                return true;
            }
        });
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
