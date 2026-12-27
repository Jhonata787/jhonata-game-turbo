package br.com.jhonata.gameturbo;

import android.content.Context;
import android.content.Intent;
import android.graphics.*;
import android.os.StatFs;
import android.os.Environment;
import android.provider.Settings;
import android.view.Choreographer;
import android.view.View;
import android.widget.*;

public class BoostActivity extends Ui.Screen {
    String title() { return "BOOSTING E FPS"; }
    @Override String subtitle() { return "Somente leituras reais do aparelho"; }

    /** Mede a taxa de quadros DESTE app; não é o FPS do jogo. */
    static final class Fps extends View implements Choreographer.FrameCallback {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] hist = new float[60];
        private int n, frames;
        private long start;
        Fps(Context c) { super(c); }
        @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); start = 0; Choreographer.getInstance().postFrameCallback(this); }
        @Override protected void onDetachedFromWindow() { Choreographer.getInstance().removeFrameCallback(this); super.onDetachedFromWindow(); }
        @Override public void doFrame(long now) {
            if (start == 0) { start = now; frames = 0; }
            else if (++frames > 0 && now - start >= 500_000_000L) {
                float v = frames * 1e9f / (now - start);
                if (n < hist.length) hist[n++] = v;
                else { System.arraycopy(hist, 1, hist, 0, n - 1); hist[n - 1] = v; }
                start = now; frames = 0;
                invalidate();
            }
            Choreographer.getInstance().postFrameCallback(this);
        }
        @Override protected void onDraw(Canvas c) {
            p.setColor(Ui.accent(getContext()));
            float bw = getWidth() / (float) hist.length, max = 30, top = Ui.dp(getContext(), 24);
            for (int i = 0; i < n; i++) max = Math.max(max, hist[i]);
            for (int i = 0; i < n; i++) c.drawRect(i * bw, getHeight() - hist[i] / max * (getHeight() - top), (i + 1) * bw - 2, getHeight(), p);
            p.setColor(Ui.TEXT); p.setTextSize(Ui.dp(getContext(), 13));
            int s = Logic.stability(hist, n);
            c.drawText(n == 0 ? "medindo..." : Math.round(hist[n - 1]) + " FPS · estabilidade " + (s < 0 ? "..." : s + "%"), 0, Ui.dp(getContext(), 14), p);
        }
    }

    void build() {
        LinearLayout c = Ui.card(body);
        LinearLayout g = Ui.row(this);
        int ramP = Device.ramPercent(this);
        float t = Device.temperature(this);
        StatFs f = new StatFs(Environment.getDataDirectory().getPath());
        int diskP = (int) (100 - 100 * f.getAvailableBytes() / Math.max(1, f.getTotalBytes()));
        Ui.Gauge a = new Ui.Gauge(this), b = new Ui.Gauge(this), d = new Ui.Gauge(this);
        a.set(ramP / 100f, ramP + "%", "RAM", Ui.accent(this));
        b.set(Float.isNaN(t) ? -1 : t / 60f, Float.isNaN(t) ? "--" : Math.round(t) + "°", "bateria", t >= 40 ? Ui.AMBER : Ui.GREEN);
        d.set(diskP / 100f, diskP + "%", "disco", diskP > 90 ? Ui.RED : Ui.BLUE);
        for (View v : new View[]{a, b, d}) g.addView(v, new LinearLayout.LayoutParams(0, Ui.dp(this, 96), 1));
        c.addView(g);

        Ui.section(body, "Modo de desempenho");
        String[] about = {"Não mexe em brilho nem volume", "Brilho em 75% para a partida", "Brilho 75% e Não perturbe", "Brilho 35% para aquecer menos"};
        int[] icons = {R.drawable.ic_speed, R.drawable.ic_bolt, R.drawable.ic_target, R.drawable.ic_battery};
        int[] colors = {Ui.accent(this), Ui.AMBER, Ui.RED, Ui.GREEN};
        View[] modes = new View[4];
        for (int i = 0; i < 4; i++) {
            int m = i;
            boolean on = Booster.active(this) && Store.p(this).getInt("mode", 0) == i;
            modes[i] = Ui.tile(this, icons[i], Logic.MODES[i], about[i], colors[i], on, () -> {
                toast(Booster.apply(this, Store.Profile.of("modo", 2, m)));
                redraw();
            });
        }
        Ui.grid(body, 2, modes);
        if (Booster.active(this))
            body.addView(Ui.button(this, "DESATIVAR E RESTAURAR", R.drawable.ic_close, false, () -> { Booster.restore(this); redraw(); }), Ui.full(this, 4, 4));

        Ui.section(body, "Fluidez deste app");
        c = Ui.card(body);
        c.addView(new Fps(this), new LinearLayout.LayoutParams(-1, Ui.dp(this, 100)));
        c.addView(Ui.text(this, "Não é o FPS do Free Fire: um app comum não consegue ler o FPS de outro sem root/ADB.", 11, Ui.MUTED));

        Ui.section(body, "Recursos");
        Ui.item(body, R.drawable.ic_storage, "Liberar armazenamento", "Abre a tela do Android", Ui.BLUE,
                () -> startActivity(new Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)));
        Ui.item(body, R.drawable.ic_battery, "Economia de bateria", "Deixe desligada para jogar", Ui.GREEN,
                () -> startActivity(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)));
        c = Ui.card(body);
        c.addView(Ui.text(this, Device.diagnostics(this), 12, Ui.TEXT));
        c.addView(Ui.button(this, "ATUALIZAR LEITURAS", R.drawable.ic_chart, false, this::redraw), Ui.full(this, 8, 0));
    }
}
