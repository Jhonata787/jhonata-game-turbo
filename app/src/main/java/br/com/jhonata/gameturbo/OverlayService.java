package br.com.jhonata.gameturbo;

import android.app.*;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class OverlayService extends Service {
    static OverlayService instance;
    private final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private FrameLayout root;
    private TextView bubble, stats;
    private String game = "";
    private boolean open, seenGame;
    private long lastQuery, awaySince;
    private String foreground = "";

    static boolean usageGranted(Context c) {
        AppOpsManager a = c.getSystemService(AppOpsManager.class);
        return a.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), c.getPackageName()) == AppOpsManager.MODE_ALLOWED;
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && "stop".equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("turbo", "Game Turbo", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 1, new Intent(this, OverlayService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        Notification note = new Notification.Builder(this, "turbo").setSmallIcon(R.drawable.ic_fg)
                .setContentTitle("Game Turbo ativo").setContentText("Toque em Encerrar para fechar o painel")
                .addAction(new Notification.Action.Builder(null, "Encerrar", stop).build()).build();
        if (Build.VERSION.SDK_INT >= 34) startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        else startForeground(1, note);
        if (i == null || !Settings.canDrawOverlays(this)) { stopSelf(); return START_NOT_STICKY; }
        String g = i.getStringExtra("game");
        game = g == null ? "" : g;
        seenGame = false; awaySince = 0; foreground = ""; lastQuery = System.currentTimeMillis() - 1000;
        instance = this;
        if (root == null) show();
        h.removeCallbacks(tick); h.post(tick);
        return START_NOT_STICKY;
    }

    private void show() {
        wm = getSystemService(WindowManager.class);
        lp = new WindowManager.LayoutParams(-2, -2, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = Store.p(this).getInt("x", 0);
        lp.y = Store.p(this).getInt("y", 200);
        root = new FrameLayout(this);
        render();
        wm.addView(root, lp);
    }

    private void drag(View v, Runnable click) {
        v.setOnTouchListener(new View.OnTouchListener() {
            float dx, dy; int sx, sy; boolean moved;
            @Override public boolean onTouch(View view, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN: dx = e.getRawX(); dy = e.getRawY(); sx = lp.x; sy = lp.y; moved = false; return true;
                    case MotionEvent.ACTION_MOVE:
                        if (Math.hypot(e.getRawX() - dx, e.getRawY() - dy) > ViewConfiguration.get(view.getContext()).getScaledTouchSlop()) moved = true;
                        if (moved) { lp.x = sx + (int) (e.getRawX() - dx); lp.y = sy + (int) (e.getRawY() - dy); wm.updateViewLayout(root, lp); }
                        return true;
                    case MotionEvent.ACTION_UP:
                        if (moved) Store.p(view.getContext()).edit().putInt("x", lp.x).putInt("y", lp.y).apply();
                        else if (click != null) click.run();
                        return true;
                    default: return true;
                }
            }
        });
    }

    private void render() {
        root.removeAllViews();
        root.setAlpha(Store.p(this).getInt("alpha", 90) / 100f);
        lp.flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
        if (Booster.active(this)) lp.flags |= WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON;
        stats = null; bubble = null;
        if (!open) {
            int size = Ui.dp(this, Store.p(this).getInt("size", 56));
            bubble = Ui.text(this, "⚡", 18, Color.WHITE);
            bubble.setGravity(Gravity.CENTER);
            GradientDrawable g = new GradientDrawable();
            g.setColor(0xDD050510);
            g.setCornerRadius(Store.p(this).getInt("shape", 0) == 0 ? size : size / 6f);
            g.setStroke(Ui.dp(this, Store.p(this).getBoolean("glow", true) ? 3 : 1), Ui.accent(this));
            bubble.setBackground(g);
            drag(bubble, () -> { open = true; render(); });
            root.addView(bubble, new FrameLayout.LayoutParams(size, size));
        } else panel();
        if (root.isAttachedToWindow()) wm.updateViewLayout(root, lp);
        if (Store.p(this).getBoolean("anim", true)) { root.setScaleX(.8f); root.setScaleY(.8f); root.animate().scaleX(1).scaleY(1).setDuration(160); }
    }

    private void panel() {
        boolean compact = Store.p(this).getBoolean("compact", false);
        LinearLayout col = Ui.column(this);
        int d = Ui.dp(this, 12); col.setPadding(d, d, d, d);
        TextView head = Ui.text(this, "JHÔNATA TURBO  (arraste)", 15, Ui.accent(this));
        drag(head, null);
        col.addView(head);
        stats = Ui.text(this, "", 13, Color.WHITE);
        col.addView(stats);
        col.addView(Ui.button(this, Booster.active(this) ? "BOOSTING: ligado" : "BOOSTING: desligado", () -> {
            if (Booster.active(this)) Booster.restore(this); else toast(Booster.apply(this, Store.forGame(this, game)));
            render();
        }));
        if (!compact) {
            col.addView(Ui.button(this, "Modo: " + Logic.MODES[Store.p(this).getInt("mode", 0)], () -> {
                Store.Profile x = Store.Profile.of("painel", 2, (Store.p(this).getInt("mode", 0) + 1) % 4);
                toast(Booster.apply(this, x)); render();
            }));
            col.addView(Ui.button(this, "Não perturbe", this::toggleDnd));
            col.addView(Ui.button(this, "Sensibilidade", () -> {
                Store.Profile x = Store.forGame(this, game);
                StringBuilder s = new StringBuilder(x.name);
                for (int k = 0; k < x.sens.length; k++) s.append('\n').append(Logic.SENS_NAMES[k]).append(": ").append(x.sens[k]);
                toast(s.toString());
            }));
            if (Settings.System.canWrite(this))
                Ui.slider(col, "Brilho %", 5, 100, Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255, v -> Booster.brightness(this, v));
            AudioManager a = getSystemService(AudioManager.class);
            Ui.slider(col, "Volume", 0, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC), a.getStreamVolume(AudioManager.STREAM_MUSIC),
                    v -> a.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0));
            col.addView(Ui.button(this, "Captura de tela", () -> capture("shot")));
            col.addView(Ui.button(this, CaptureService.recording ? "Parar gravação" : "Gravar tela", () -> {
                if (CaptureService.recording) { startService(new Intent(this, CaptureService.class).setAction("stop")); open = false; render(); }
                else capture("record");
            }));
            col.addView(Ui.button(this, "Otimização / diagnóstico", () -> go(BoostActivity.class)));
            col.addView(Ui.button(this, "Ferramentas de jogo", () -> go(ToolsActivity.class)));
            col.addView(Ui.button(this, "Configurações", () -> go(CustomizeActivity.class)));
        }
        col.addView(Ui.button(this, compact ? "Modo completo" : "Modo compacto", () -> { Store.p(this).edit().putBoolean("compact", !compact).apply(); render(); }));
        col.addView(Ui.button(this, "Minimizar", () -> { open = false; render(); }));
        col.addView(Ui.button(this, "Fechar painel", this::stopSelf));
        ScrollView sv = new ScrollView(this);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xEE07070F); bg.setCornerRadius(Ui.dp(this, 16)); bg.setStroke(Ui.dp(this, 1), Ui.accent(this));
        sv.setBackground(bg);
        sv.addView(col);
        int max = getResources().getDisplayMetrics().heightPixels * 8 / 10;
        root.addView(sv, new FrameLayout.LayoutParams(Ui.dp(this, 250), compact ? -2 : max));
        update();
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    private void go(Class<?> c) { open = false; render(); startActivity(new Intent(this, c).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
    private void capture(String what) {
        open = false; render();
        startActivity(new Intent(this, CaptureRequestActivity.class).putExtra("what", what).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
    private void toggleDnd() {
        NotificationManager n = getSystemService(NotificationManager.class);
        if (!n.isNotificationPolicyAccessGranted()) { toast("Conceda o acesso em Permissões"); return; }
        boolean on = n.getCurrentInterruptionFilter() != NotificationManager.INTERRUPTION_FILTER_ALL;
        n.setInterruptionFilter(on ? NotificationManager.INTERRUPTION_FILTER_ALL : NotificationManager.INTERRUPTION_FILTER_PRIORITY);
        toast(on ? "Não perturbe desligado" : "Não perturbe ligado");
    }
    void hide(boolean hidden) { if (root != null) root.setVisibility(hidden ? View.INVISIBLE : View.VISIBLE); }

    private void update() {
        float t = Device.temperature(this);
        if (stats != null) {
            StringBuilder s = new StringBuilder();
            if (Store.p(this).getBoolean("show_fps", true)) s.append("FPS do jogo: não liberado pelo Android\n");
            if (Store.p(this).getBoolean("show_ram", true)) s.append(Device.ram(this)).append('\n');
            if (Store.p(this).getBoolean("show_temp", true)) s.append(String.format("Bateria %.1f °C\n", t)).append(Logic.heat(t));
            stats.setText(s.toString().trim());
        }
        if (bubble != null) {
            bubble.setText(Store.p(this).getBoolean("show_temp", true) && !Float.isNaN(t) ? "⚡\n" + Math.round(t) + "°" : "⚡");
            bubble.setTextColor(t >= 45 ? 0xFFFF2D55 : Color.WHITE);
        }
    }

    /** Encerra o painel quando o jogo sai do primeiro plano por 6 s. */
    private void watchGame() {
        if (game.isEmpty() || !usageGranted(this)) return;
        long now = System.currentTimeMillis();
        UsageEvents ev = getSystemService(UsageStatsManager.class).queryEvents(lastQuery, now);
        lastQuery = now - 2000; // sobreposição: eventos podem chegar atrasados
        UsageEvents.Event e = new UsageEvents.Event();
        while (ev.getNextEvent(e)) {
            if (e.getEventType() != UsageEvents.Event.ACTIVITY_RESUMED) continue;
            String pk = e.getPackageName();
            if (pk.equals(getPackageName()) || pk.equals("com.android.systemui") || CaptureRequestActivity.class.getName().equals(e.getClassName())) continue;
            foreground = pk;
        }
        if (foreground.equals(game)) { seenGame = true; awaySince = 0; }
        else if (seenGame) {
            if (awaySince == 0) awaySince = now;
            else if (now - awaySince > 6000) stopSelf();
        }
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            update();
            watchGame();
            h.postDelayed(this, Booster.active(OverlayService.this) && Store.p(OverlayService.this).getInt("mode", 0) == 3 ? 3000 : 1500);
        }
    };

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (root != null && root.isAttachedToWindow()) wm.removeView(root);
        root = null; instance = null;
        if (CaptureService.recording) startService(new Intent(this, CaptureService.class).setAction("stop"));
        Booster.restore(this);
        super.onDestroy();
    }
}
