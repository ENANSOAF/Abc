package vn.dulich.game;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class Main extends Activity {
  ServerSocket ss;
  final Map<String,String> data = new HashMap<String,String>();
  final Map<String,Long> seen = new HashMap<String,Long>();

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    WebView w = new WebView(this);
    w.getSettings().setJavaScriptEnabled(true);
    w.getSettings().setDomStorageEnabled(true);
    w.addJavascriptInterface(this, "App");
    w.loadUrl("file:///android_asset/index.html");
    setContentView(w);
  }

  @JavascriptInterface public String host() {
    try {
      if (ss == null) {
        ss = new ServerSocket(8765);
        new Thread() { public void run() { serve(); } }.start();
      }
      for (NetworkInterface n : Collections.list(NetworkInterface.getNetworkInterfaces()))
        for (InetAddress a : Collections.list(n.getInetAddresses()))
          if (a.isSiteLocalAddress()) return a.getHostAddress();
    } catch (Exception e) {}
    return "không rõ";
  }

  void serve() {
    while (!ss.isClosed()) try (Socket s = ss.accept()) {
      s.setSoTimeout(500);
      String line = new BufferedReader(new InputStreamReader(s.getInputStream())).readLine();
      String q = URLDecoder.decode(line.split(" ")[1].substring(2), "UTF-8");
      String id = q.split(";")[0];
      long now = System.currentTimeMillis();
      data.put(id, q);
      seen.put(id, now);
      String out = "";
      for (String k : data.keySet()) if (now - seen.get(k) < 3000) out += data.get(k) + "\n";
      s.getOutputStream().write(("HTTP/1.1 200 OK\r\nAccess-Control-Allow-Origin: *\r\nConnection: close\r\n\r\n" + out).getBytes("UTF-8"));
    } catch (Exception e) {}
  }

  @Override protected void onDestroy() {
    try { if (ss != null) ss.close(); } catch (Exception e) {}
    super.onDestroy();
  }
}
