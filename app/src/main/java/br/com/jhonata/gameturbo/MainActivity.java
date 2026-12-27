package br.com.jhonata.gameturbo;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.*;

public class MainActivity extends Ui.Screen {
    private static boolean checked;
    private final Handler h = new Handler(Looper.getMainLooper());
    private Ui.Gauge ram, temp;
    String title() { return "JHÔNATA GAME TURBO"; }
    @Override boolean home() { return true; }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            int p = Device.ramPercent(MainActivity.this);
            ram.set(p / 100f, p + "%", "RAM em uso", p > 85 ? Ui.AMBER : Ui.accent(MainActivity.this));
            float t = Device.temperature(MainActivity.this);
            if (Float.isNaN(t)) temp.set(-1, "--", "indisponível", Ui.MUTED);
            else temp.set(t / 60f, Math.round(t) + "°", "bateria", t >= 45 ? Ui.RED : t >= 40 ? Ui.AMBER : Ui.GREEN);
            h.postDelayed(this, 2000);
        }
    };
    @Override protected void onPause() { h.removeCallbacks(tick); super.onPause(); }

    private void go(Class<?> c) { startActivity(new Intent(this, c)); }

    void build() {
        h.removeCallbacks(tick);
        LinearLayout head = Ui.row(this);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.foto);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setBackground(Ui.box(this, 0xFF000000, Ui.accent(this), 14));
        logo.setClipToOutline(true);
        int pad = Ui.dp(this, 2); logo.setPadding(pad, pad, pad, pad);
        head.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56)));
        LinearLayout name = Ui.column(this);
        name.setPadding(Ui.dp(this, 12), 0, 0, 0);
        name.addView(Ui.bold(this, "JHÔNATA", 22, Ui.TEXT));
        name.addView(Ui.bold(this, "GAME TURBO", 16, Ui.accent(this)));
        head.addView(name, Ui.weight());
        ImageView up = Ui.badge(this, R.drawable.ic_download, Ui.GREEN, 40);
        Ui.click(up, () -> Updater.check(this, true));
        head.addView(up);
        body.addView(head);

        LinearLayout c = Ui.card(body);
        LinearLayout g = Ui.row(this);
        ram = new Ui.Gauge(this); temp = new Ui.Gauge(this);
        g.addView(ram, new LinearLayout.LayoutParams(0, Ui.dp(this, 108), 1));
        g.addView(temp, new LinearLayout.LayoutParams(0, Ui.dp(this, 108), 1));
        c.addView(g);
        TextView info = Ui.text(this, Device.summary(this) + "  ·  v" + BuildConfig.VERSION_NAME, 11, Ui.MUTED);
        info.setGravity(Gravity.CENTER);
        c.addView(info);
        tick.run();

        hero();
        if (!Settings.canDrawOverlays(this))
            Ui.item(body, R.drawable.ic_shield, "Permissão pendente", "Libere a sobreposição para o painel aparecer", Ui.AMBER, () -> go(PermissionsActivity.class));

        Ui.section(body, "Central");
        int a = Ui.accent(this);
        Ui.grid(body, 3,
                Ui.tile(this, R.drawable.ic_game, "Jogos", null, a, false, () -> go(LibraryActivity.class)),
                Ui.tile(this, R.drawable.ic_target, "Modo Capa", null, Ui.RED, false, () -> go(CapaActivity.class)),
                Ui.tile(this, R.drawable.ic_bolt, "Boosting", null, Ui.GREEN, false, () -> go(BoostActivity.class)),
                Ui.tile(this, R.drawable.ic_tools, "Ferramentas", null, Ui.AMBER, false, () -> go(ToolsActivity.class)),
                Ui.tile(this, R.drawable.ic_user, "Perfis", null, Ui.BLUE, false, () -> go(ProfilesActivity.class)),
                Ui.tile(this, R.drawable.ic_palette, "Painel", null, 0xFFB14DFF, false, () -> go(CustomizeActivity.class)));
        Ui.item(body, R.drawable.ic_shield, "Permissões e diagnóstico", "Estabilidade do painel e registro de eventos", Ui.MUTED, () -> go(PermissionsActivity.class));

        if (OverlayService.instance == null && Store.p(this).getBoolean("panel_on", false) && Settings.canDrawOverlays(this)) {
            Diag.log(this, "Painel tinha sido interrompido; reativado ao abrir o app");
            OverlayService.start(this, Store.p(this).getString("panel_game", ""));
        }
        if (!checked) { checked = true; Updater.check(this, false); }
    }

    /** Cartão principal: jogo selecionado e botão de iniciar. */
    private void hero() {
        String pkg = Games.selected(this);
        LinearLayout c = Ui.card(body);
        c.setBackground(Ui.box(this, Ui.CARD, Ui.alpha(Ui.accent(this), 0x88), 18));
        LinearLayout r = Ui.row(this);
        ImageView icon = new ImageView(this);
        String label = "Escolha um jogo";
        if (pkg != null) try {
            PackageManager pm = getPackageManager();
            icon.setImageDrawable(pm.getApplicationIcon(pkg));
            label = pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) { pkg = null; }
        if (pkg == null) { icon = Ui.icon(this, R.drawable.ic_game, Ui.accent(this)); }
        r.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        LinearLayout t = Ui.column(this);
        t.setPadding(Ui.dp(this, 12), 0, 0, 0);
        t.addView(Ui.bold(this, label, 17, Ui.TEXT));
        String status = Booster.active(this) ? "Boosting ativo: " + Logic.MODES[Store.p(this).getInt("mode", 0)] : "Pronto para iniciar";
        t.addView(Ui.text(this, status, 11, Booster.active(this) ? Ui.GREEN : Ui.MUTED));
        r.addView(t, Ui.weight());
        c.addView(r);
        String g = pkg;
        c.addView(Ui.button(this, g == null ? "ABRIR BIBLIOTECA" : "INICIAR COM TURBO", R.drawable.ic_play, true,
                () -> { if (g == null) go(LibraryActivity.class); else Games.launch(this, g); }), Ui.full(this, 10, 0));
    }
}
