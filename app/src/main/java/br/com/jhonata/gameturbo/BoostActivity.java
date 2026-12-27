package br.com.jhonata.gameturbo;

import android.content.Context;
import android.graphics.*;
import android.graphics.Color;
import android.view.Choreographer;
import android.view.View;
import android.widget.*;

public class BoostActivity extends Ui.Screen {
    String title() { return "BOOSTING E FPS"; }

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
            float bw = getWidth() / (float) hist.length, max = 30;
            for (int i = 0; i < n; i++) max = Math.max(max, hist[i]);
            for (int i = 0; i < n; i++) c.drawRect(i * bw, getHeight() - hist[i] / max * (getHeight() - 60), (i + 1) * bw - 2, getHeight(), p);
            p.setColor(Color.WHITE); p.setTextSize(Ui.dp(getContext(), 14));
            int s = Logic.stability(hist, n);
            c.drawText(n == 0 ? "medindo..." : Math.round(hist[n - 1]) + " FPS · estabilidade " + (s < 0 ? "..." : s + "%"), 0, 44, p);
        }
    }

    void build() {
        for (int m = 0; m < 4; m++) {
            int mode = m;
            body.addView(Ui.button(this, "Ativar modo " + Logic.MODES[m], () -> {
                toast(Booster.apply(this, Store.Profile.of("modo", 2, mode)));
                redraw();
                if (mode == 2 && Store.p(this).getBoolean("anim", true)) { body.setAlpha(.1f); body.animate().alpha(1).setDuration(400); }
            }));
        }
        body.addView(Ui.button(this, "Desativar boosting e restaurar", () -> { Booster.restore(this); redraw(); }));
        LinearLayout c = Ui.card(body);
        c.addView(Ui.text(this, "Boosting: " + (Booster.active(this) ? Logic.MODES[Store.p(this).getInt("mode", 0)] : "desligado"), 16, Color.WHITE));
        ProgressBar ram = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        ram.setProgress(0);
        c.addView(Ui.text(this, Device.ram(this), 14, Color.WHITE));
        c.addView(ram);
        android.animation.ObjectAnimator.ofInt(ram, "progress", 0, Device.ramPercent(this)).setDuration(600).start();
        c = Ui.card(body);
        c.addView(Ui.text(this, "FPS desta tela do app. O FPS do Free Fire não é acessível a um app comum sem root/ADB.", 13, Color.LTGRAY));
        c.addView(new Fps(this), new LinearLayout.LayoutParams(-1, Ui.dp(this, 130)));
        c = Ui.card(body);
        c.addView(Ui.text(this, Device.diagnostics(this), 14, Color.WHITE));
        body.addView(Ui.button(this, "Atualizar diagnóstico", this::redraw));
    }
}
