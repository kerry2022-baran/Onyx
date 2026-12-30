package my.onyx;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.webkit.*;
import java.io.*;

public class Main extends Activity {
  WebView web;
  ValueCallback<Uri[]> pick;
  int top, bot;
  void insets() { float d = getResources().getDisplayMetrics().density; web.evaluateJavascript("document.documentElement.style.setProperty('--top','" + (int)(top / d) + "px');document.documentElement.style.setProperty('--bot','" + (int)(bot / d) + "px')", null); }
  protected void onCreate(Bundle b) {
    super.onCreate(b);
    web = new WebView(this);
    setContentView(web);
    web.setBackgroundColor(0xff000000);
    web.getSettings().setJavaScriptEnabled(true);
    web.getSettings().setDomStorageEnabled(true);
    getWindow().setStatusBarColor(0);
    getWindow().setNavigationBarColor(0);
    if (Build.VERSION.SDK_INT >= 29) getWindow().setNavigationBarContrastEnforced(false);
    web.setSystemUiVisibility(0x100 | 0x200 | 0x400);
    web.setOverScrollMode(2);
    web.setLongClickable(false);
    web.setHapticFeedbackEnabled(false);
    web.setOnApplyWindowInsetsListener((v, i) -> { top = i.getSystemWindowInsetTop(); bot = i.getSystemWindowInsetBottom(); insets(); return i; });
    web.setWebViewClient(new WebViewClient() { public void onPageFinished(WebView v, String u) { insets(); } });
    web.setWebChromeClient(new WebChromeClient() {
      public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (pick != null) pick.onReceiveValue(null);
        pick = cb;
        Intent i = p.createIntent();
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE);
        startActivityForResult(i, 1);
        return true;
      }
      public void onPermissionRequest(PermissionRequest r) { runOnUiThread(() -> r.grant(r.getResources())); }
    });
    web.setDownloadListener((url, ua, cd, mime, len) -> {
      DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
      r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
      r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, URLUtil.guessFileName(url, cd, mime));
      ((DownloadManager) getSystemService(DOWNLOAD_SERVICE)).enqueue(r);
    });
    if (checkSelfPermission("android.permission.RECORD_AUDIO") != 0) requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, 2);
    try (InputStream in = getAssets().open("index.html"); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
      byte[] buf = new byte[8192];
      for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
      web.loadDataWithBaseURL("https://onyx.local/", out.toString("UTF-8"), "text/html", "UTF-8", null);
    } catch (IOException e) { throw new RuntimeException(e); }
  }
  protected void onActivityResult(int req, int res, Intent d) {
    if (req != 1 || pick == null) return;
    Uri[] out = WebChromeClient.FileChooserParams.parseResult(res, d);
    if (d != null && d.getClipData() != null) {
      out = new Uri[d.getClipData().getItemCount()];
      for (int i = 0; i < out.length; i++) out[i] = d.getClipData().getItemAt(i).getUri();
    }
    pick.onReceiveValue(out);
    pick = null;
  }
  public void onBackPressed() {
    web.evaluateJavascript("document.body.classList.contains('chatting')&&(document.body.classList.remove('chatting'),true)", v -> { if (!"true".equals(v)) finish(); });
  }
}
