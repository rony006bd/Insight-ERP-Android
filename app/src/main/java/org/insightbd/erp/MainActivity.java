package org.insightbd.erp;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.*;
import android.widget.*;

public final class MainActivity extends Activity {
    private static final String HOME = "https://web.insightbd.org/erp/";
    private static final int PICK_FILE = 110;
    private WebView web;
    private ProgressBar progress;
    private LinearLayout root, toolbar;
    private ValueCallback<Uri[]> chooser;
    private boolean failed;
    private static final int SAVE_DOCUMENT = 111;
    private static final long MAX_DOCUMENT = 100L * 1024 * 1024;
    private volatile boolean downloading;
    private java.io.File pendingDocument;
    private String pendingMime;
    private int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private boolean trusted(Uri uri) {
        return uri != null && "https".equalsIgnoreCase(uri.getScheme())
            && "web.insightbd.org".equalsIgnoreCase(uri.getHost())
            && (uri.getPort() == -1 || uri.getPort() == 443) && uri.getUserInfo() == null;
    }
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        java.io.File[] oldDocuments = getCacheDir().listFiles((dir,name) -> name.startsWith("erp-doc-"));
        if (oldDocuments != null) for (java.io.File f : oldDocuments)
            if (System.currentTimeMillis() - f.lastModified() > 86400000L) f.delete();
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                android.graphics.Insets ime = insets.getInsets(WindowInsets.Type.ime());
                v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            } else { v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(), insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom()); }
            return insets;
        });
        if (Build.VERSION.SDK_INT >= 30) getWindow().setDecorFitsSystemWindows(false);
        toolbar = new LinearLayout(this); toolbar.setGravity(Gravity.CENTER_VERTICAL); toolbar.setPadding(dp(6),dp(4),dp(6),dp(4)); toolbar.setBackgroundColor(Color.rgb(18,56,73));
        TextView title = new TextView(this); title.setText("Insight ERP"); title.setTextColor(Color.WHITE); title.setTextSize(19); title.setTypeface(null, android.graphics.Typeface.BOLD); title.setPadding(dp(8),0,0,0);
        toolbar.addView(title,new LinearLayout.LayoutParams(0,dp(48),1)); title.setGravity(Gravity.CENTER_VERTICAL);
        button(toolbar,"Back",() -> goBack()); button(toolbar,"Home",() -> web.loadUrl(HOME)); button(toolbar,"Reload",() -> { if (failed) web.loadUrl(HOME); else web.reload(); });
        root.addView(toolbar); toolbar.setVisibility(View.GONE);
        progress = new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); progress.setMax(100); root.addView(progress,new LinearLayout.LayoutParams(-1,dp(3)));
        web = new WebView(this); root.addView(web,new LinearLayout.LayoutParams(-1,0,1)); setContentView(root); root.requestApplyInsets();
        WebSettings s = web.getSettings(); s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setAllowFileAccess(false); s.setAllowContentAccess(false); s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW); s.setSupportZoom(true); s.setBuiltInZoomControls(true); s.setDisplayZoomControls(false); s.setUseWideViewPort(true); s.setLoadWithOverviewMode(false); s.setJavaScriptCanOpenWindowsAutomatically(false); s.setSupportMultipleWindows(false);
        s.setUserAgentString(s.getUserAgentString() + " InsightERPAndroid/1.0.5");
        if (Build.VERSION.SDK_INT >= 26) s.setSafeBrowsingEnabled(true);
        CookieManager.getInstance().setAcceptCookie(true); CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                if (!request.isForMainFrame()) return false;
                if (trusted(request.getUrl())) return false;
                if (request.hasGesture()) external(request.getUrl());
                return true;
            }
            @Override public boolean shouldOverrideUrlLoading(WebView view, String url) { Uri uri=Uri.parse(url); if(trusted(uri)) return false; external(uri); return true; }
            @Override public void onPageStarted(WebView view,String url,android.graphics.Bitmap favicon) {
                if(!trusted(Uri.parse(url))) { view.stopLoading(); return; }
                failed=false; progress.setVisibility(View.VISIBLE);
            }
            @Override public void onPageFinished(WebView view,String url) {
                progress.setVisibility(View.GONE); CookieManager.getInstance().flush();
                if (!trusted(Uri.parse(url))) { toolbar.setVisibility(View.VISIBLE); return; }
                if (failed) { toolbar.setVisibility(View.VISIBLE); return; }
                view.evaluateJavascript("(function(){if(!document.querySelector('.login-shell .login'))return false;if(document.querySelector('meta[name=insight-login-layout]'))return true;var s=document.getElementById('insight-android-mobile-fit');if(!s){s=document.createElement('style');s.id='insight-android-mobile-fit';s.textContent=\"@media screen and (max-width:760px){.login-shell{display:flex!important;flex-direction:column;align-items:center;justify-content:center;min-height:100vh;min-height:100svh;height:auto!important;gap:12px;padding:14px 12px 10px;overflow:visible!important}.login-shell:after{display:none}.login-brand{width:100%;max-width:480px;flex:none;text-align:center;align-self:center;margin:0}.login-logo{width:min(200px,76%);height:58px;margin:0 auto 6px;justify-content:center}.login-logo img{width:100%;height:100%;object-fit:contain;object-position:center}.login-company{font-size:clamp(20px,5.4vw,26px);line-height:1.15;letter-spacing:-.35px;overflow-wrap:anywhere}.login-subbrand{font-size:15px;line-height:1.25;margin-top:5px}.login-tagline{font-size:10px;line-height:1.3;margin-top:6px}.login-features,.login-brand-bottom{display:none!important}.login-shell .login{width:100%;max-width:440px;flex:none;align-self:center;margin:0;padding:18px 16px 14px;border-radius:16px}.login-heading h1{font-size:23px;line-height:1.2;margin:0 0 5px}.login-heading p{font-size:13px;line-height:1.35;margin:0 0 13px}.login form{gap:9px}.login label{gap:3px;font-size:13px}.login input{height:44px;font-size:16px;margin-top:3px;padding:8px 12px}.login button{min-height:44px;font-size:15px;margin-top:3px;padding:9px 12px}.login-foot{font-size:11px;line-height:1.35;margin-top:12px;padding-top:9px}.login-copy{width:100%;max-width:480px;margin:0;padding:8px 4px 0;border:0;background:transparent;font-size:10px;line-height:1.35;gap:3px;align-self:center}.login-copy .copy-web{white-space:normal}} @media screen and (max-width:760px) and (max-height:580px){.login-shell{justify-content:flex-start;gap:9px;padding-top:10px}.login-logo{height:48px}.login-subbrand{display:none}.login-shell .login{padding-top:14px}.login-heading p{margin-bottom:8px}}\";document.head.appendChild(s);}return true;})()", result -> {
                    if (!url.equals(view.getUrl())) return;
                    boolean login = "true".equals(result);
                    toolbar.setVisibility(login ? View.GONE : View.VISIBLE);
                    if (login && !view.hasFocus()) view.post(() -> view.scrollTo(0,0));
                });
            }
            @Override public void onReceivedError(WebView view,WebResourceRequest req,WebResourceError error) {
                if (req.isForMainFrame()) { failed=true; toolbar.setVisibility(View.VISIBLE); progress.setVisibility(View.GONE); Toast.makeText(MainActivity.this,"Cannot connect to ERP. Check internet and tap Reload.",Toast.LENGTH_LONG).show(); }
            }
            @Override public void onReceivedSslError(WebView view,SslErrorHandler handler,android.net.http.SslError error) {
                handler.cancel(); failed=true; toolbar.setVisibility(View.VISIBLE); Toast.makeText(MainActivity.this,"ERP certificate could not be verified. Connection blocked.",Toast.LENGTH_LONG).show();
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onProgressChanged(WebView view,int value) { progress.setProgress(value); progress.setVisibility(value >= 100 ? View.GONE : View.VISIBLE); }
            @Override public boolean onShowFileChooser(WebView view, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (!trusted(Uri.parse(view.getUrl()==null?"":view.getUrl()))) { callback.onReceiveValue(null); return true; }
                if (chooser!=null) chooser.onReceiveValue(null); chooser=callback;
                try { startActivityForResult(params.createIntent(),PICK_FILE); }
                catch (ActivityNotFoundException ex) { chooser.onReceiveValue(null); chooser=null; Toast.makeText(MainActivity.this,"No file picker available",Toast.LENGTH_SHORT).show(); }
                return true;
            }
            @Override public void onPermissionRequest(PermissionRequest request) { request.deny(); }
        });
        web.setDownloadListener((url,agent,disposition,mime,length) -> {
            Uri uri=Uri.parse(url);
            if (erpDownload(uri)) fetchDocument(uri,agent,mime,disposition);
            else Toast.makeText(this,"Only secure ERP document downloads are supported.",Toast.LENGTH_LONG).show();
        });
        if (state == null || web.restoreState(state)==null) web.loadUrl(HOME);
    }

    private boolean erpDownload(Uri uri) {
        return trusted(uri) && uri.getPath()!=null &&
            (uri.getPath().equals("/erp") || uri.getPath().startsWith("/erp/"));
    }
    private void message(String text) {
        Toast.makeText(this,text,Toast.LENGTH_LONG).show();
    }
    private void fetchDocument(Uri uri,String agent,String hintedMime,String hintedDisposition) {
        if (downloading || pendingDocument != null) { message("Finish the current document first."); return; }
        if (CookieManager.getInstance().getCookie(uri.toString()) == null) {
            message("Sign in to ERP before downloading a document."); return;
        }
        downloading=true;
        message("Downloading securely from ERP...");
        new Thread(() -> {
            java.io.File file=null;
            try {
                java.net.URL target=new java.net.URL(uri.toString());
                String mime=null, filename=null;
                boolean complete=false;
                for(int redirects=0; redirects<=5; redirects++) {
                    Uri next=Uri.parse(target.toString());
                    if(!erpDownload(next)) throw new java.io.IOException("Download redirected outside ERP.");
                    javax.net.ssl.HttpsURLConnection c=(javax.net.ssl.HttpsURLConnection)target.openConnection();
                    try {
                        c.setInstanceFollowRedirects(false);
                        c.setConnectTimeout(20000); c.setReadTimeout(60000);
                        c.setRequestProperty("Accept","*/*");
                        if(agent!=null && !agent.isEmpty()) c.setRequestProperty("User-Agent",agent);
                        String cookie=CookieManager.getInstance().getCookie(target.toString());
                        if(cookie==null || cookie.isEmpty()) throw new java.io.IOException("ERP session expired. Sign in again.");
                        c.setRequestProperty("Cookie",cookie);
                        c.setRequestProperty("Cache-Control","no-cache");
                        int status=c.getResponseCode();
                        if(status==301 || status==302 || status==303 || status==307 || status==308) {
                            String location=c.getHeaderField("Location");
                            if(location==null) throw new java.io.IOException("Invalid download redirect.");
                            target=new java.net.URL(target,location);
                            continue;
                        }
                        if(status==401 || status==403) throw new java.io.IOException("ERP denied access. Sign in again or check your document permissions.");
                        if(status!=200) throw new java.io.IOException("ERP download failed (HTTP "+status+").");
                        String type=c.getContentType();
                        mime=type==null?"application/octet-stream":type.split(";")[0].trim().toLowerCase(java.util.Locale.ROOT);
                        if(mime.equals("text/html") || mime.equals("application/xhtml+xml") || mime.equals("application/json"))
                            throw new java.io.IOException("ERP returned a web page instead of a document. Sign in again and retry.");
                        String disp=c.getHeaderField("Content-Disposition");
                        if(disp==null) disp=hintedDisposition;
                        if(mime.equals("application/octet-stream") && hintedMime!=null && hintedMime.equalsIgnoreCase("application/pdf")) mime="application/pdf";
                        boolean pdf=mime.equals("application/pdf");
                        if(!pdf && mime.startsWith("text/") && (disp==null || !disp.toLowerCase(java.util.Locale.ROOT).contains("attachment")))
                            throw new java.io.IOException("ERP returned an error message instead of a file.");
                        if(c.getContentLength()>MAX_DOCUMENT) throw new java.io.IOException("Document exceeds the 100 MB limit.");
                        filename=URLUtil.guessFileName(target.toString(),disp,mime).replaceAll("[\\\\/\\p{Cntrl}]","_");
                        if(filename.length()>180) filename=filename.substring(0,170)+(pdf?".pdf":"");
                        if(pdf && !filename.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) filename+=".pdf";
                        file=java.io.File.createTempFile("erp-doc-",".tmp",getCacheDir());
                        try(java.io.BufferedInputStream in=new java.io.BufferedInputStream(c.getInputStream());
                            java.io.FileOutputStream out=new java.io.FileOutputStream(file)) {
                            if(pdf) {
                                in.mark(1024);
                                byte[] prefix=new byte[5]; int n=0;
                                while(n<5) { int r=in.read(prefix,n,5-n); if(r<0) break; n+=r; }
                                in.reset();
                                if(n!=5 || !"%PDF-".equals(new String(prefix,java.nio.charset.StandardCharsets.US_ASCII)))
                                    throw new java.io.IOException("ERP did not return a valid PDF file.");
                            }
                            byte[] buffer=new byte[32768]; long total=0; int count;
                            while((count=in.read(buffer))!=-1) {
                                total+=count;
                                if(total>MAX_DOCUMENT) throw new java.io.IOException("Document exceeds the 100 MB limit.");
                                out.write(buffer,0,count);
                            }
                            if(total==0) throw new java.io.IOException("ERP returned an empty file.");
                        }
                        complete=true;
                        break;
                    } finally { c.disconnect(); }
                }
                if(!complete) throw new java.io.IOException("Too many download redirects.");
                final java.io.File ready=file;
                final String readyMime=mime, readyName=filename;
                runOnUiThread(() -> {
                    downloading=false;
                    if(isFinishing() || isDestroyed()) { ready.delete(); return; }
                    pendingDocument=ready; pendingMime=readyMime;
                    Intent save=new Intent(Intent.ACTION_CREATE_DOCUMENT);
                    save.addCategory(Intent.CATEGORY_OPENABLE);
                    save.setType(readyMime);
                    save.putExtra(Intent.EXTRA_TITLE,readyName);
                    try { startActivityForResult(save,SAVE_DOCUMENT); }
                    catch(ActivityNotFoundException e) { ready.delete(); pendingDocument=null; message("No Android file picker is available."); }
                });
            } catch(Exception ex) {
                if(file!=null) file.delete();
                final String why=ex instanceof java.io.IOException && ex.getMessage()!=null &&
                    !ex.getMessage().contains("https://") ? ex.getMessage() : "Download failed. Check connection and sign in again.";
                runOnUiThread(() -> { downloading=false; if(!isFinishing() && !isDestroyed()) message(why); });
            }
        },"erp-download").start();
    }
    private void saveDocument(int result,Intent data) {
        final java.io.File source=pendingDocument;
        final String mime=pendingMime;
        pendingDocument=null; pendingMime=null;
        if(source==null) return;
        if(result!=RESULT_OK || data==null || data.getData()==null) { source.delete(); return; }
        final Uri destination=data.getData();
        if(!"content".equals(destination.getScheme())) { source.delete(); message("Invalid save location."); return; }
        downloading=true;
        new Thread(() -> {
            boolean success=false;
            try(java.io.InputStream in=new java.io.FileInputStream(source);
                java.io.OutputStream out=getContentResolver().openOutputStream(destination,"w")) {
                if(out==null) throw new java.io.IOException();
                byte[] buf=new byte[32768]; int n;
                while((n=in.read(buf))!=-1) out.write(buf,0,n);
                out.flush(); success=true;
            } catch(Exception ignored) { success=false; }
            finally { source.delete(); }
            final boolean saved=success;
            runOnUiThread(() -> {
                downloading=false;
                if(isFinishing() || isDestroyed()) return;
                if(!saved) { message("Could not save the document. Delete any incomplete copy and retry."); return; }
                message("Document saved.");
                if("application/vnd.android.package-archive".equals(mime)) return;
                Intent view=new Intent(Intent.ACTION_VIEW);
                view.setDataAndType(destination,mime);
                view.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                try { startActivity(view); }
                catch(ActivityNotFoundException | SecurityException e) { message("File saved. Open it from Files using a compatible viewer."); }
            });
        },"erp-save").start();
    }
    private void button(LinearLayout layout,String label,Runnable action) { Button b=new Button(this,null,android.R.attr.borderlessButtonStyle); b.setText(label); b.setAllCaps(false); b.setTextColor(Color.WHITE); b.setMinWidth(0); b.setMinimumWidth(0); b.setPadding(dp(8),0,dp(8),0); b.setOnClickListener(v->action.run()); layout.addView(b,new LinearLayout.LayoutParams(-2,dp(48))); }
    private void openExternal(Uri uri) {
        try { startActivity(new Intent(Intent.ACTION_VIEW,uri)); } catch (ActivityNotFoundException ex) { Toast.makeText(this,"No compatible app",Toast.LENGTH_SHORT).show(); }
    }
    private void external(Uri uri) {
        String scheme=uri.getScheme();
        if (scheme==null || !(scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("mailto") || scheme.equalsIgnoreCase("tel"))) return;
        new AlertDialog.Builder(this).setTitle("Open outside ERP?").setMessage(uri.toString()).setNegativeButton("Cancel",null).setPositiveButton("Open",(d,w)->openExternal(uri)).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data) { super.onActivityResult(request,result,data); if(request==SAVE_DOCUMENT) { saveDocument(result,data); return; } if(request==PICK_FILE && chooser!=null) { chooser.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(result,data)); chooser=null; } }
    private void goBack() { if (web.canGoBack()) web.goBack(); else new AlertDialog.Builder(this).setTitle("Close Insight ERP?").setNegativeButton("Cancel",null).setPositiveButton("Close",(d,w)->finish()).show(); }
    @Override public void onBackPressed() { goBack(); }
    @Override protected void onSaveInstanceState(Bundle state) { web.saveState(state); super.onSaveInstanceState(state); }
    @Override protected void onPause() { web.onPause(); CookieManager.getInstance().flush(); super.onPause(); }
    @Override protected void onResume() { super.onResume(); if(web!=null)web.onResume(); }
    @Override protected void onDestroy() { if(pendingDocument!=null) { pendingDocument.delete(); pendingDocument=null; } if(chooser!=null) { chooser.onReceiveValue(null); chooser=null; } if(web!=null) { root.removeView(web); web.destroy(); } super.onDestroy(); }
}
