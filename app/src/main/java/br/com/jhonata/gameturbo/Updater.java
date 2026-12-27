package br.com.jhonata.gameturbo;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.net.Uri;
import android.provider.Settings;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Consulta a última release pública do repositório e instala pelo PackageInstaller. */
final class Updater {
    private static boolean busy;

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("User-Agent", "JhonataGameTurbo");
        if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
        return c;
    }

    /** manual = o usuário tocou no botão; a checagem automática fica silenciosa. */
    static void check(Activity a, boolean manual) {
        if (BuildConfig.REPO.isEmpty()) { if (manual) say(a, "Atualização só funciona no APK gerado pelo GitHub Actions"); return; }
        new Thread(() -> {
            try (InputStream in = open("https://api.github.com/repos/" + BuildConfig.REPO + "/releases/latest").getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                copy(in, out);
                JSONObject r = new JSONObject(out.toString("UTF-8"));
                int version = Logic.versionFromTag(r.optString("tag_name"));
                JSONArray assets = r.getJSONArray("assets");
                String apk = null;
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject x = assets.getJSONObject(i);
                    if (x.getString("name").endsWith(".apk")) apk = x.getString("browser_download_url");
                }
                String url = apk;
                a.runOnUiThread(() -> {
                    if (a.isFinishing() || a.isDestroyed()) return;
                    if (version <= BuildConfig.VERSION_CODE || url == null) { if (manual) say(a, "Você já está na versão mais nova"); return; }
                    new AlertDialog.Builder(a).setTitle("Atualização disponível")
                            .setMessage("Versão 1.0." + version + ". Baixar e instalar?")
                            .setNegativeButton("Depois", null)
                            .setPositiveButton("Atualizar", (d, w) -> install(a, url)).show();
                });
            } catch (Exception e) {
                if (manual) a.runOnUiThread(() -> say(a, "Não consegui verificar: " + e.getMessage()));
            }
        }).start();
    }

    private static void install(Activity a, String url) {
        if (!a.getPackageManager().canRequestPackageInstalls()) {
            say(a, "Permita instalar apps e toque em verificar de novo");
            a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + a.getPackageName())));
            return;
        }
        if (busy) return;
        busy = true;
        say(a, "Baixando atualização...");
        android.content.Context c = a.getApplicationContext();
        new Thread(() -> {
            PackageInstaller pi = c.getPackageManager().getPackageInstaller();
            int id = -1;
            try {
                PackageInstaller.SessionParams params = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                params.setAppPackageName(c.getPackageName());
                id = pi.createSession(params);
                try (PackageInstaller.Session s = pi.openSession(id)) {
                    try (InputStream in = open(url).getInputStream(); OutputStream out = s.openWrite("apk", 0, -1)) {
                        copy(in, out);
                        s.fsync(out);
                    }
                    int flags = PendingIntent.FLAG_UPDATE_CURRENT | (android.os.Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
                    s.commit(PendingIntent.getBroadcast(c, id, new Intent(c, InstallReceiver.class), flags).getIntentSender());
                }
            } catch (Exception e) {
                if (id >= 0) try { pi.abandonSession(id); } catch (RuntimeException ignored) {}
                a.runOnUiThread(() -> say(a, "Falha ao atualizar: " + e.getMessage()));
            }
            busy = false;
        }).start();
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] b = new byte[65536];
        for (int n; (n = in.read(b)) > 0; ) out.write(b, 0, n);
    }
    private static void say(Activity a, String s) { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); }
}
