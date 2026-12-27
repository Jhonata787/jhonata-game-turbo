package br.com.jhonata.gameturbo;

import android.app.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.media.AudioManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

/**
 * Painel flutuante. Só encerra quando o usuário manda (ou a sobreposição é revogada):
 * sair do jogo apenas recolhe o painel, e se o sistema matar o processo o serviço volta (START_STICKY).
 */
public class OverlayService extends Service {
    static OverlayService instance;
    private final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private FrameLayout root;
    private TextView bubbleText, stats;
    private Ui.Gauge ram, temp;
    private String game = "", foreground = "";
    private boolean open, hidden, closing;
    private int tab, closeTaps;
    private long lastQuery;

    static void start(Context c, String game) {
        try { c.startForegroundService(new Intent(c, OverlayService.class).putExtra("game", game)); }
        catch (RuntimeException e) { Diag.log(c, "Android recusou iniciar o painel: " + e.getMessage()); }
    }
    static boolean usageGranted(Context c) {
        AppOpsManager a = c.getSystemService(AppOpsManager.class);
        return a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (!foregroundNotice()) { stopSelf(); return START_NOT_STICKY; }
        if (i != null && "stop".equals(i.getAction())) { close("Fechado pela notificação"); return START_NOT_STICKY; }
        if (i != null && "toggle".equals(i.getAction()) && root != null) { open = !open; render(); return START_STICKY; }
        if (!Settings.canDrawOverlays(this)) { close("Sem permissão de sobreposição"); return START_NOT_STICKY; }
        String g = i == null ? null : i.getStringExtra("game");
        if (i == null) Diag.log(this, "Serviço recriado pelo Android após ser interrompido");
        else if (root == null) Diag.log(this, "Painel iniciado");
        game = g != null ? g : Store.p(this).getString("panel_game", "");
        Store.p(this).edit().putBoolean("panel_on", true).putString("panel_game", game).apply();
        closing = false; instance = this; foreground = game; lastQuery = System.currentTimeMillis();
        attach();
        Revive.schedule(this, Revive.PERIOD);
        h.removeCallbacks(tick); h.post(tick);
        return START_STICKY;
    }

    private boolean foregroundNotice() {
        try {
            NotificationManager n = getSystemService(NotificationManager.class);
            n.createNotificationChannel(new NotificationChannel("turbo", "Game Turbo", NotificationManager.IMPORTANCE_LOW));
            Notification note = new Notification.Builder(this, "turbo").setSmallIcon(R.drawable.ic_bolt)
                    .setContentTitle("Game Turbo ativo").setContentText("Toque para abrir ou recolher o painel")
                    .setOngoing(true)
                    .setContentIntent(action("toggle", 3))
                    .addAction(new Notification.Action.Builder(null, "Encerrar", action("stop", 1)).build()).build();
            if (Build.VERSION.SDK_INT >= 34) startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else startForeground(1, note);
            return true;
        } catch (RuntimeException e) {
            Diag.log(this, "Falha no serviço em primeiro plano: " + e.getMessage());
            return false;
        }
    }
    private PendingIntent action(String a, int code) {
        return PendingIntent.getService(this, code, new Intent(this, OverlayService.class).setAction(a), PendingIntent.FLAG_IMMUTABLE);
    }

    /** Cria a janela, ou recria se o sistema a removeu. */
    private void attach() {
        if (root != null && root.isAttachedToWindow()) return;
        if (root != null && root.getParent() != null) return; // ainda sendo anexada
        try {
            wm = getSystemService(WindowManager.class);
            lp = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
            lp.gravity = Gravity.TOP | Gravity.START;
            lp.x = Store.p(this).getInt("x", 0);
            lp.y = Store.p(this).getInt("y", 200);
            root = new FrameLayout(this) {
                @Override public boolean dispatchTouchEvent(MotionEvent e) {
                    if (e.getActionMasked() == MotionEvent.ACTION_OUTSIDE) {
                        if (open && Store.p(getContext()).getBoolean("outside", false)) { open = false; post(() -> render()); }
                        return false;
                    }
                    armCollapse();
                    return super.dispatchTouchEvent(e);
                }
            };
            render();
            wm.addView(root, lp);
            root.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE);
            root.post(this::clamp);
        } catch (RuntimeException e) {
            Diag.log(this, "Falha ao criar a janela: " + e.getMessage());
            root = null;
        }
    }

    private final Runnable collapse = () -> { if (open) { open = false; render(); } };
    private void armCollapse() {
        h.removeCallbacks(collapse);
        int s = Store.p(this).getInt("collapse", 0);
        if (open && s > 0) h.postDelayed(collapse, s * 1000L);
    }

    private void update_() {
        if (root != null && root.isAttachedToWindow()) wm.updateViewLayout(root, lp);
    }
    private void clamp() {
        if (root == null) return;
        int w = getResources().getDisplayMetrics().widthPixels, hh = getResources().getDisplayMetrics().heightPixels;
        lp.x = Logic.clamp(lp.x, 0, Math.max(0, w - root.getWidth()));
        lp.y = Logic.clamp(lp.y, 0, Math.max(0, hh - root.getHeight()));
        update_();
    }

    private void drag(View v, boolean save, Runnable click) {
        v.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy; int sx, sy; boolean moved;
            @Override public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: dx = e.getRawX(); dy = e.getRawY(); sx = lp.x; sy = lp.y; moved = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.hypot(e.getRawX() - dx, e.getRawY() - dy) > ViewConfiguration.get(view.getContext()).getScaledTouchSlop()) moved = true;
                        if (moved) { lp.x = sx + (int) (e.getRawX() - dx); lp.y = sy + (int) (e.getRawY() - dy); update_(); }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (moved) {
                            clamp();
                            if (save) {
                                if (Store.p(view.getContext()).getBoolean("snap", true)) {
                                    int w = getResources().getDisplayMetrics().widthPixels;
                                    lp.x = lp.x + view.getWidth() / 2 < w / 2 ? 0 : w - view.getWidth();
                                    update_();
                                }
                                Store.p(view.getContext()).edit().putInt("x", lp.x).putInt("y", lp.y).apply();
                            }
                        } else if (click != null) click.run();
                        return true;
                    default: return true;
                }
            }
        });
    }

    void render() {
        if (root == null) return;
        root.removeAllViews();
        stats = null; bubbleText = null; ram = null; temp = null; closeTaps = 0;
        lp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH;
        if (Booster.active(this)) lp.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        root.setAlpha(Store.p(this).getInt("alpha", 90) / 100f);
        if (open) panel(); else { bubble(); lp.x = Store.p(this).getInt("x", 0); lp.y = Store.p(this).getInt("y", 200); }
        update_();
        update();
        armCollapse();
        root.post(this::clamp);
        if (Ui.anim(this)) { root.setScaleX(.85f); root.setScaleY(.85f); root.animate().scaleX(1).scaleY(1).setDuration(140); }
    }

    private static final int[] BUBBLE_ICONS = {R.drawable.ic_bolt, R.drawable.ic_game, R.drawable.ic_target};

    private void bubble() {
        int size = Ui.dp(this, Store.p(this).getInt("size", 52));
        int a = Ui.accent(this);
        LinearLayout b = Ui.column(this);
        b.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable g = Ui.box(this, 0xE605070B, 0, 0);
        g.setCornerRadius(Store.p(this).getInt("shape", 0) == 0 ? size : size / 4f);
        g.setStroke(Ui.dp(this, Store.p(this).getBoolean("glow", true) ? 2 : 1), a);
        b.setBackground(g);
        int icon = BUBBLE_ICONS[Logic.clamp(Store.p(this).getInt("bubble_icon", 0), 0, 2)];
        b.addView(Ui.icon(this, icon, a), new LinearLayout.LayoutParams(size * 2 / 5, size * 2 / 5));
        if (Store.p(this).getBoolean("show_temp", true)) {
            bubbleText = Ui.bold(this, "", 10, Color.WHITE);
            bubbleText.setGravity(Gravity.CENTER);
            b.addView(bubbleText);
        }
        drag(b, true, () -> { open = true; render(); });
        root.addView(b, new FrameLayout.LayoutParams(size, size));
    }

    /** ScrollView com altura máxima, para o painel nunca cobrir a tela toda. */
    private static final class MaxScroll extends ScrollView {
        private final int max;
        MaxScroll(Context c, int max) { super(c); this.max = max; }
        @Override protected void onMeasure(int w, int hh) { super.onMeasure(w, MeasureSpec.makeMeasureSpec(max, MeasureSpec.AT_MOST)); }
    }

    private ImageView headButton(int res, int color, Runnable r) {
        ImageView i = Ui.badge(this, res, color, 30);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(Ui.dp(this, 30), Ui.dp(this, 30));
        p.leftMargin = Ui.dp(this, 6);
        i.setLayoutParams(p);
        Ui.click(i, r);
        return i;
    }

    private void panel() {
        android.util.DisplayMetrics m = getResources().getDisplayMetrics();
        int[] widths = {232, 264, 300};
        int width = Math.min(Ui.dp(this, widths[Logic.clamp(Store.p(this).getInt("width", 1), 0, 2)]), m.widthPixels * 9 / 10);
        int a = Ui.accent(this);
        LinearLayout col = Ui.column(this);
        int d = Ui.dp(this, 10); col.setPadding(d, d, d, d);
        col.setBackground(Ui.box(this, 0xF205070B, Ui.alpha(a, Store.p(this).getBoolean("glow", true) ? 0xCC : 0x55), 18));

        LinearLayout head = Ui.row(this);
        LinearLayout title = Ui.column(this);
        title.addView(Ui.bold(this, "GAME TURBO", 13, a));
        stats = Ui.text(this, "", 10, Ui.MUTED);
        title.addView(stats);
        drag(title, false, null);
        head.addView(title, Ui.weight());
        head.addView(headButton(R.drawable.ic_minimize, Ui.TEXT, () -> { open = false; render(); }));
        head.addView(headButton(R.drawable.ic_close, Ui.RED, () -> {
            if (++closeTaps < 2) toast("Toque de novo para encerrar o painel");
            else close("Fechado no painel");
        }));
        col.addView(head);

        Ui.segmented(col, new String[]{"Atalhos", "Status", "Mídia"}, tab, k -> { tab = k; render(); });

        LinearLayout body = Ui.column(this);
        if (tab == 0) shortcuts(body);
        else if (tab == 1) status(body);
        else media(body);
        MaxScroll sv = new MaxScroll(this, Math.max(Ui.dp(this, 120), m.heightPixels * 7 / 10 - Ui.dp(this, 100)));
        sv.addView(body);
        col.addView(sv);
        root.addView(col, new FrameLayout.LayoutParams(width, -2));
    }

    private LinearLayout small(int res, String label, boolean on, Runnable r) {
        LinearLayout l = Ui.column(this);
        l.setGravity(Gravity.CENTER);
        l.setMinimumHeight(Ui.dp(this, 58));
        int a = Ui.accent(this);
        l.setBackground(Ui.box(this, on ? Ui.alpha(a, 0x33) : Ui.CARD_HI, on ? a : Ui.LINE, 12));
        l.addView(Ui.icon(this, res, on ? a : Ui.TEXT), new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
        TextView t = Ui.text(this, label, 10, on ? a : Ui.MUTED);
        t.setGravity(Gravity.CENTER);
        l.addView(t);
        Ui.click(l, r);
        return l;
    }

    private void shortcuts(LinearLayout body) {
        java.util.List<View> v = new java.util.ArrayList<>();
        for (String k : Shortcuts.enabled(this)) {
            switch (k) {
                case "boost": v.add(small(R.drawable.ic_bolt, "Boost", Booster.active(this), () -> {
                    if (Booster.active(this)) Booster.restore(this); else toast(Booster.apply(this, Store.forGame(this, game)));
                    render();
                })); break;
                case "mode": v.add(small(R.drawable.ic_speed, Logic.MODES[Store.p(this).getInt("mode", 0)], false, () -> {
                    Store.Profile x = Store.Profile.of("painel", 2, (Store.p(this).getInt("mode", 0) + 1) % 4);
                    toast(Booster.apply(this, x)); render();
                })); break;
                case "dnd": v.add(small(R.drawable.ic_moon, "Não perturbe", dnd(), this::toggleDnd)); break;
                case "shot": v.add(small(R.drawable.ic_camera, "Captura", false, () -> capture("shot"))); break;
                case "record": v.add(small(R.drawable.ic_record, CaptureService.recording ? "Parar" : "Gravar", CaptureService.recording, () -> {
                    if (CaptureService.recording) { startService(new Intent(this, CaptureService.class).setAction("stop")); open = false; render(); }
                    else capture("record");
                })); break;
                case "sens": v.add(small(R.drawable.ic_target, "Sensi", false, () -> {
                    Store.Profile x = Store.forGame(this, game);
                    StringBuilder s = new StringBuilder(x.name);
                    for (int i = 0; i < x.sens.length; i++) s.append('\n').append(Logic.SENS_NAMES[i]).append(": ").append(x.sens[i]);
                    toast(s.toString());
                })); break;
                case "tools": v.add(small(R.drawable.ic_tools, "Treinos", false, () -> go(ToolsActivity.class))); break;
                case "diag": v.add(small(R.drawable.ic_chart, "Diagnóstico", false, () -> go(BoostActivity.class))); break;
                case "settings": v.add(small(R.drawable.ic_gear, "Ajustes", false, () -> go(CustomizeActivity.class))); break;
                default: break;
            }
        }
        if (v.isEmpty()) body.addView(Ui.text(this, "Nenhum atalho ativo. Ligue em Painel, no app.", 11, Ui.MUTED));
        else Ui.grid(body, 3, v.toArray(new View[0]));
    }

    private void status(LinearLayout body) {
        LinearLayout g = Ui.row(this);
        ram = new Ui.Gauge(this); temp = new Ui.Gauge(this);
        if (Store.p(this).getBoolean("show_ram", true)) g.addView(ram, new LinearLayout.LayoutParams(0, Ui.dp(this, 86), 1));
        if (Store.p(this).getBoolean("show_temp", true)) g.addView(temp, new LinearLayout.LayoutParams(0, Ui.dp(this, 86), 1));
        body.addView(g);
        body.addView(Ui.text(this, Device.thermal(this), 11, Ui.MUTED));
        if (Store.p(this).getBoolean("show_fps", true))
            body.addView(Ui.text(this, "FPS do jogo: o Android não libera para apps comuns", 11, Ui.MUTED));
    }

    private void media(LinearLayout body) {
        AudioManager a = getSystemService(AudioManager.class);
        Ui.slider(body, "Volume", 0, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC), a.getStreamVolume(AudioManager.STREAM_MUSIC),
                v -> a.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0));
        if (Settings.System.canWrite(this))
            Ui.slider(body, "Brilho %", 5, 100, Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255,
                    v -> Booster.brightness(this, v));
        else body.addView(Ui.text(this, "Brilho: conceda a permissão no app", 11, Ui.MUTED));
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    private void go(Class<?> c) { open = false; render(); startActivity(new Intent(this, c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
    private void capture(String what) {
        open = false; render();
        startActivity(new Intent(this, CaptureRequestActivity.class).putExtra("what", what).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
    private boolean dnd() {
        return getSystemService(NotificationManager.class).getCurrentInterruptionFilter() > NotificationManager.INTERRUPTION_FILTER_ALL;
    }
    private void toggleDnd() {
        NotificationManager n = getSystemService(NotificationManager.class);
        if (!n.isNotificationPolicyAccessGranted()) { toast("Conceda o acesso em Permissões"); return; }
        boolean on = dnd();
        n.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_ALL : NotificationManager.INTERRUPTION_FILTER_PRIORITY);
        toast(on ? "Não perturbe desligado" : "Não perturbe ligado");
        render();
    }
    void hide(boolean h) { hidden = h; if (root != null) root.setVisibility(h ? View.INVISIBLE : View.VISIBLE); }

    private void update() {
        float t = Device.temperature(this);
        int p = Device.ramPercent(this);
        String tt = Float.isNaN(t) ? "--" : Math.round(t) + "°";
        if (stats != null) stats.setText("RAM " + p + "%  ·  Bateria " + tt);
        if (bubbleText != null) { bubbleText.setText(tt); bubbleText.setTextColor(t >= 45 ? Ui.RED : Color.WHITE); }
        if (ram != null) ram.set(p / 100f, p + "%", "RAM", Ui.accent(this));
        if (temp != null) temp.set(Float.isNaN(t) ? -1 : t / 60f, tt, "bateria", t >= 45 ? Ui.RED : t >= 40 ? Ui.AMBER : Ui.GREEN);
    }

    /** Recolhe o painel aberto quando outro app vem para a frente. Nunca encerra. */
    private void watchGame() {
        if (game.isEmpty() || !usageGranted(this)) return;
        long now = System.currentTimeMillis();
        UsageEvents ev = getSystemService(UsageStatsManager.class).queryEvents(lastQuery, now);
        lastQuery = now - 2000; // eventos podem chegar atrasados
        if (ev == null) return;
        UsageEvents.Event e = new UsageEvents.Event();
        String last = foreground;
        while (ev.getNextEvent(e)) {
            if (e.getEventType() != UsageEvents.Event.ACTIVITY_RESUMED) continue;
            String pk = e.getPackageName();
            if (!pk.equals(getPackageName()) && !pk.equals("com.android.systemui")) last = pk;
        }
        if (foreground.equals(game) && !last.equals(game) && open) { open = false; render(); }
        foreground = last;
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            try {
                if (!Settings.canDrawOverlays(OverlayService.this)) { close("Permissão de sobreposição revogada"); return; }
                attach();
                update();
                watchGame();
            } catch (RuntimeException e) { Diag.log(OverlayService.this, "ERRO no monitor: " + e); }
            h.postDelayed(this, 2000);
        }
    };

    private void close(String why) {
        closing = true;
        Store.p(this).edit().putBoolean("panel_on", false).apply();
        Diag.log(this, why);
        Revive.cancel(this);
        stopForeground(STOP_FOREGROUND_REMOVE);
        stopSelf();
    }

    /** App removido dos recentes: alguns aparelhos matam o serviço junto. */
    @Override public void onTaskRemoved(Intent i) {
        if (Store.p(this).getBoolean("panel_on", false)) Revive.schedule(this, 3000);
        super.onTaskRemoved(i);
    }
    @Override public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        h.post(this::render); // rotação: redimensiona e traz para dentro da tela
    }
    @Override public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level == TRIM_MEMORY_RUNNING_CRITICAL) Diag.log(this, "Android avisou memória crítica");
    }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (root != null && root.isAttachedToWindow()) wm.removeView(root);
        root = null; instance = null;
        if (CaptureService.recording) startService(new Intent(this, CaptureService.class).setAction("stop"));
        if (closing) Booster.restore(this);
        else Diag.log(this, "Serviço destruído pelo Android");
        super.onDestroy();
    }
}
