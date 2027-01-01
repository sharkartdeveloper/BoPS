package gevo.bops.sharkart;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import org.json.JSONObject;
import java.io.*;
import java.net.*;

public class MainActivity extends Activity {
    static final String HOME = "https://bopssharkart.blogspot.com/";
    static final String API = "https://api.github.com/repos/sharkartdeveloper/BoPS/releases/latest";
    static final String RELEASES = "https://github.com/sharkartdeveloper/BoPS/releases";
    final Handler ui = new Handler(Looper.getMainLooper());
    WebView web;
    FrameLayout root;
    boolean splashDone, failed;
    String newVersion;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = Build.VERSION.SDK_INT >= 30
                    ? WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                    : WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        root = new FrameLayout(this);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, String url) {
                String host = Uri.parse(url).getHost();
                if (host != null && host.startsWith("bopssharkart.blogspot.")) return false;
                open(url);
                return true;
            }
            @Override public void onReceivedError(WebView v, int code, String desc, String url) {
                if (url.equals(v.getUrl()) && !failed) { failed = true; offline(); }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override public void onCloseWindow(WebView w) { confirmExit(); }
        });
        root.addView(web);
        setContentView(root);
        web.loadUrl(HOME);
        fullscreen();
        splash();
        checkUpdate();
    }

    // Satu logo kecil di tengah: muncul, tahan, lalu memudar (total 5 detik)
    void splash() {
        FrameLayout cover = new FrameLayout(this);
        cover.setBackgroundColor(getResources().getColor(R.color.bg));
        cover.setClickable(true);
        ImageView img = new ImageView(this);
        img.setImageResource(R.drawable.studio);
        img.setAdjustViewBounds(true);
        int width = (int) (getResources().getDisplayMetrics().widthPixels * 0.3f);
        cover.addView(img, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER));
        root.addView(cover);
        img.setAlpha(0f);
        img.animate().alpha(1f).setDuration(1000).start();
        ui.postDelayed(() -> img.animate().alpha(0f).setDuration(1000).start(), 4000);
        ui.postDelayed(() -> {
            root.removeView(cover);
            splashDone = true;
            if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
            else announce();
        }, 5000);
    }

    @Override public void onRequestPermissionsResult(int c, String[] p, int[] r) { announce(); }

    void checkUpdate() {
        new Thread(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(API).openConnection();
                c.setConnectTimeout(8000);
                c.setReadTimeout(8000);
                StringBuilder body = new StringBuilder();
                try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), "UTF-8"))) {
                    for (String line; (line = in.readLine()) != null; ) body.append(line);
                }
                String latest = new JSONObject(body.toString()).getString("tag_name").replaceFirst("^[vV]", "");
                String current = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
                if (newer(latest, current)) ui.post(() -> { newVersion = latest; announce(); });
            } catch (Exception ignored) { }
        }).start();
    }

    static boolean newer(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int m = i < x.length ? Integer.parseInt(x[i]) : 0;
            int n = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (m != n) return m > n;
        }
        return false;
    }

    void announce() {
        if (!splashDone || newVersion == null || isFinishing()) return;
        String text = "Versi " + newVersion + " sudah tersedia.";
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 26)
            nm.createNotificationChannel(new NotificationChannel("update", "Pembaruan", NotificationManager.IMPORTANCE_HIGH));
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, "update") : new Notification.Builder(this);
        PendingIntent tap = PendingIntent.getActivity(this, 0,
                new Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES)), PendingIntent.FLAG_IMMUTABLE);
        nm.notify(1, b.setSmallIcon(android.R.drawable.stat_sys_download_done).setContentTitle("Update tersedia")
                .setContentText(text).setContentIntent(tap).setAutoCancel(true).build());
        new AlertDialog.Builder(this).setTitle("Update tersedia").setMessage(text)
                .setPositiveButton("Download", (d, w) -> open(RELEASES))
                .setNegativeButton("Nanti", null).show();
        newVersion = null;
    }

    void open(String url) {
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (ActivityNotFoundException ignored) { }
    }

    void offline() {
        new AlertDialog.Builder(this).setTitle("Tidak ada koneksi").setMessage("Periksa internet Anda.")
                .setCancelable(false)
                .setPositiveButton("Coba lagi", (d, w) -> { failed = false; web.loadUrl(HOME); })
                .setNegativeButton("Keluar", (d, w) -> finish()).show();
    }

    Dialog exitPopup;

    void confirmExit() {
        if (exitPopup != null && exitPopup.isShowing()) return;
        exitPopup = new Dialog(this);
        exitPopup.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(24), dp(22), dp(24), dp(22));
        panel.setBackground(box(0xF20F1530, 0xF21B1B4A, 0xFF2E5090, 24));

        panel.addView(label("KELUAR GAME?", 20, Color.WHITE, true));
        TextView info = label("Yakin ingin meninggalkan pertempuran?", 14, 0xFFA9B4CC, false);
        info.setPadding(0, dp(10), 0, dp(20));
        panel.addView(info);

        LinearLayout row = new LinearLayout(this);
        TextView stay = button("BATAL", 0xFF3D4C63, 0xFF334155);
        stay.setOnClickListener(v -> exitPopup.dismiss());
        TextView leave = button("KELUAR", 0xFFFDB54E, 0xFFE8890B);
        leave.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams left = new LinearLayout.LayoutParams(0, dp(46), 1);
        left.rightMargin = dp(12);
        row.addView(stay, left);
        row.addView(leave, new LinearLayout.LayoutParams(0, dp(46), 1));
        panel.addView(row, new LinearLayout.LayoutParams(-1, -2));

        exitPopup.setContentView(panel);
        Window w = exitPopup.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        w.setDimAmount(0.7f);
        // tetap layar penuh saat pop up tampil
        w.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        exitPopup.show();
        w.setLayout(dp(340), -2);
        w.getDecorView().setSystemUiVisibility(getWindow().getDecorView().getSystemUiVisibility());
        w.clearFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE);
        panel.setScaleX(0.85f);
        panel.setScaleY(0.85f);
        panel.animate().scaleX(1f).scaleY(1f).setDuration(180).start();
    }

    int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    GradientDrawable box(int top, int bottom, int border, int radius) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{top, bottom});
        g.setCornerRadius(dp(radius));
        g.setStroke(dp(2), border);
        return g;
    }

    TextView label(String text, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            t.setLetterSpacing(0.08f);
        }
        return t;
    }

    TextView button(String text, int top, int bottom) {
        TextView t = label(text, 15, Color.WHITE, true);
        t.setBackground(box(top, bottom, bottom, 16));
        t.setClickable(true);
        return t;
    }

    @Override public void onBackPressed() {
        if (!splashDone) return;
        if (web.canGoBack()) web.goBack(); else confirmExit();
    }

    void fullscreen() {
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }

    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) fullscreen();
    }
}
