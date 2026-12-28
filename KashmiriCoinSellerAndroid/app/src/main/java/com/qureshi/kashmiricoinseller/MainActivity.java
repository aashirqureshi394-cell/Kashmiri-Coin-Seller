package com.qureshi.kashmiricoinseller;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.text.InputType;
import android.view.ViewGroup;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.WebChromeClient;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient.FileChooserParams;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.os.Bundle;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.content.Intent;
import android.content.ClipData;
import android.util.Base64;
import android.net.Uri;
import android.widget.Toast;
import android.webkit.JavascriptInterface;
import android.content.ContentValues;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.OutputStream;
import java.io.IOException;
import android.print.PrintManager;
import android.print.PrintAttributes;
import android.webkit.WebView;

public class MainActivity extends Activity {
    private WebView webView;
    private ValueCallback<Uri[]> filePathCallback;
    private Uri selectedPaymentScreenshot;
    private static final int FILE_CHOOSER_REQUEST = 4102;
    private static final String WHATSAPP_BUSINESS = "com.whatsapp.w4b";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        webView.getSettings().setJavaScriptEnabled(true);
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (filePathCallback != null) filePathCallback.onReceiveValue(null);
                filePathCallback = callback;
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                String mime = "application/json";
                for (String type : params.getAcceptTypes()) {
                    if (type != null && type.startsWith("image/")) { mime = "image/*"; break; }
                }
                intent.setType(mime);
                try {
                    startActivityForResult(Intent.createChooser(intent, "بیک اپ فائل منتخب کریں"), FILE_CHOOSER_REQUEST);
                } catch (Exception e) {
                    filePathCallback = null;
                    Toast.makeText(MainActivity.this, "فائل منتخب کرنے کا آپشن نہیں کھل سکا۔", Toast.LENGTH_LONG).show();
                    return false;
                }
                return true;
            }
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
        webView.addJavascriptInterface(new BackupBridge(), "AndroidBackup");
        webView.addJavascriptInterface(new AndroidShareBridge(), "AndroidShare");
        webView.addJavascriptInterface(new ShareBridge(), "AndroidShare");
        webView.addJavascriptInterface(new PrintBridge(), "AndroidPrint");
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

    private class ShareBridge {
        @JavascriptInterface
        public void sharePaymentScreenshot(String phone, String message) {
            runOnUiThread(() -> {
                if (selectedPaymentScreenshot == null) {
                    Toast.makeText(MainActivity.this, "ادائیگی کا اسکرین شاٹ منتخب نہیں ہوا۔", Toast.LENGTH_LONG).show();
                    return;
                }
                String cleanPhone = phone == null ? "" : phone.replaceAll("[^0-9]", "");
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("image/*");
                send.putExtra(Intent.EXTRA_STREAM, selectedPaymentScreenshot);
                send.putExtra(Intent.EXTRA_TEXT, message == null ? "" : message);
                if (!cleanPhone.isEmpty()) send.putExtra("jid", cleanPhone + "@s.whatsapp.net");
                send.setPackage(WHATSAPP_BUSINESS);
                send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try {
                    startActivity(send);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this, "WhatsApp Business میں تصویر شیئر نہیں ہو سکی۔", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private class PrintBridge {
        @JavascriptInterface
        public void printHtml(String html) {
            runOnUiThread(() -> {
                WebView printView = new WebView(MainActivity.this);
                printView.getSettings().setJavaScriptEnabled(false);
                printView.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String url) {
                        PrintManager manager = (PrintManager) getSystemService(PRINT_SERVICE);
                        if (manager != null) {
                            manager.print("Customer Statement", view.createPrintDocumentAdapter("Customer Statement"),
                                new PrintAttributes.Builder()
                                    .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                                    .setResolution(new PrintAttributes.Resolution("statement", "Statement", 300, 300))
                                    .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                                    .build());
                        }
                    }
                });
                printView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null);
            });
        }
    }

    private class AndroidShareBridge {
        @JavascriptInterface
        public void sharePaymentScreenshot(String base64, String mimeType, String fileName, String phone, String message) {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                    Toast.makeText(MainActivity.this, "Screenshot sharing needs Android 10 or newer.", Toast.LENGTH_LONG).show();
                    return;
                }
                Uri imageUri = null;
                try {
                    byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                    String safeName = (fileName == null || fileName.trim().isEmpty()) ? "withdrawal-payment.jpg" : fileName.replaceAll("[^A-Za-z0-9._-]", "_");
                    ContentValues values = new ContentValues();
                    values.put(MediaStore.Images.Media.DISPLAY_NAME, "KCS-" + System.currentTimeMillis() + "-" + safeName);
                    values.put(MediaStore.Images.Media.MIME_TYPE, (mimeType == null || !mimeType.startsWith("image/")) ? "image/jpeg" : mimeType);
                    values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/KashmiriCoinSeller");
                    values.put(MediaStore.Images.Media.IS_PENDING, 1);
                    imageUri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
                    if (imageUri == null) throw new IOException("Could not create image");
                    try (OutputStream out = getContentResolver().openOutputStream(imageUri)) {
                        if (out == null) throw new IOException("Could not open image");
                        out.write(bytes);
                    }
                    values.clear();
                    values.put(MediaStore.Images.Media.IS_PENDING, 0);
                    getContentResolver().update(imageUri, values, null, null);

                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType((mimeType == null || !mimeType.startsWith("image/")) ? "image/jpeg" : mimeType);
                    share.putExtra(Intent.EXTRA_STREAM, imageUri);
                    share.putExtra(Intent.EXTRA_TEXT, message == null ? "" : message);
                    share.setClipData(ClipData.newUri(getContentResolver(), "Withdrawal payment screenshot", imageUri));
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    share.setPackage(WHATSAPP_BUSINESS);
                    try {
                        startActivity(share);
                    } catch (Exception noBusinessWhatsApp) {
                        share.setPackage("com.whatsapp");
                        try {
                            startActivity(share);
                        } catch (Exception noWhatsApp) {
                            share.setPackage(null);
                            startActivity(Intent.createChooser(share, "ادائیگی کا اسکرین شاٹ شیئر کریں"));
                        }
                    }
                } catch (Exception e) {
                    if (imageUri != null) getContentResolver().delete(imageUri, null, null);
                    Toast.makeText(MainActivity.this, "اسکرین شاٹ WhatsApp پر شیئر نہیں ہو سکا۔", Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private class BackupBridge {
        @JavascriptInterface
        public void saveBackup(String fileName, String content) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, fileName);
                values.put(MediaStore.Downloads.MIME_TYPE, "application/json");
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                values.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    Toast.makeText(MainActivity.this, "بیک اپ محفوظ نہیں ہو سکا۔", Toast.LENGTH_LONG).show();
                    return;
                }
                try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                    out.write(content.getBytes("UTF-8"));
                    values.clear();
                    values.put(MediaStore.Downloads.IS_PENDING, 0);
                    getContentResolver().update(uri, values, null, null);
                    Toast.makeText(MainActivity.this, "بیک اپ Downloads فولڈر میں محفوظ ہو گیا ہے۔", Toast.LENGTH_LONG).show();
                } catch (Exception e) {
                    getContentResolver().delete(uri, null, null);
                    Toast.makeText(MainActivity.this, "بیک اپ محفوظ کرنے میں مسئلہ ہوا۔", Toast.LENGTH_LONG).show();
                }
            } else {
                Toast.makeText(MainActivity.this, "اس Android ورژن پر بیک اپ محفوظ کرنے کا طریقہ دستیاب نہیں۔", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        if (requestCode == FILE_CHOOSER_REQUEST) {
            if (filePathCallback != null) {
                Uri[] results = null;
                if (resultCode == RESULT_OK && data != null && data.getData() != null) {
                    results = new Uri[]{data.getData()};
                    selectedPaymentScreenshot = data.getData();
                }
                filePathCallback.onReceiveValue(results);
                filePathCallback = null;
            }
            return;
        }
        super.onActivityResult(requestCode, resultCode, data);
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
