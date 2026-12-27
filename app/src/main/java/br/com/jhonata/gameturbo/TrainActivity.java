package br.com.jhonata.gameturbo;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

/** Simuladores próprios, sem ligação com o Free Fire. */
public class TrainActivity extends Activity {
    static final String[] NAMES = {"Teste de toque", "Velocidade de resposta (toques em 10 s)", "Reflexo", "Precisão",
            "Puxada de capa", "Mira em alvo móvel", "Cronômetro", "Treino 60 s"};

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setContentView(new Game(this, getIntent().getIntExtra("kind", 0)));
    }

    static final class Game extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path trail = new Path();
        private final int kind;
        private float tx, ty, vx = 4, vy = 3, downY;
        private long start, goAt, total;
        private int hits, tries, points;
        private boolean running, waiting;
        private String msg = "Toque para começar";

        Game(Context c, int kind) { super(c); this.kind = kind; }
        private float radius() { return Ui.dp(getContext(), 32); }
        private long now() { return SystemClock.elapsedRealtime(); }
        private void place() {
            tx = radius() + (float) Math.random() * (getWidth() - 2 * radius());
            ty = getHeight() * .25f + (float) Math.random() * (getHeight() * .6f);
        }
        private final Runnable go = () -> { goAt = now(); waiting = false; msg = "JÁ!"; invalidate(); };

        private void best(int v, boolean lower) {
            int old = Store.p(getContext()).getInt("best" + kind, -1);
            if (old < 0 || (lower ? v < old : v > old)) Store.p(getContext()).edit().putInt("best" + kind, v).apply();
        }
        @Override protected void onDetachedFromWindow() { removeCallbacks(go); super.onDetachedFromWindow(); }

        @Override protected void onDraw(Canvas c) {
            c.drawColor(kind == 2 && running && !waiting ? 0xFF0A5A2A : Ui.BG);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1); p.setColor(0x14FFFFFF);
            for (int gx = 0; gx < getWidth(); gx += Ui.dp(getContext(), 40)) c.drawLine(gx, 0, gx, getHeight(), p);
            for (int gy = 0; gy < getHeight(); gy += Ui.dp(getContext(), 40)) c.drawLine(0, gy, getWidth(), gy, p);
            long t = running ? now() - start : total;
            if (running && kind == 1 && t >= 10000) { running = false; total = 10000; best(hits, false); msg = hits + " toques (" + hits / 10f + "/s)"; }
            if (running && kind == 7 && t >= 60000) { running = false; total = 60000; best(points, false); msg = points + " pontos"; }
            if (running && kind == 5) {
                tx += vx; ty += vy;
                if (tx < radius() || tx > getWidth() - radius()) vx = -vx;
                if (ty < getHeight() * .2f || ty > getHeight() - radius()) vy = -vy;
            }
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6); p.setColor(Ui.accent(getContext()));
            if (kind == 0 || kind == 4) c.drawPath(trail, p);
            p.setStyle(Paint.Style.FILL);
            if (running && (kind == 3 || kind == 5 || kind == 7)) {
                c.drawCircle(tx, ty, radius(), p); p.setColor(Color.RED); c.drawCircle(tx, ty, radius() / 3, p);
            }
            if (kind == 4) {
                p.setColor(0xFFFF2D55); c.drawCircle(getWidth() / 2f, getHeight() * .25f, radius(), p);
                p.setColor(0xFF555566); c.drawRect(getWidth() / 2f - radius(), getHeight() * .25f + radius(), getWidth() / 2f + radius(), getHeight() * .55f, p);
            }
            p.setColor(Color.WHITE); p.setTextSize(Ui.dp(getContext(), 16));
            int b = Store.p(getContext()).getInt("best" + kind, -1);
            c.drawText(NAMES[kind], 30, Ui.dp(getContext(), 50), p);
            c.drawText(msg, 30, Ui.dp(getContext(), 76), p);
            String info = kind == 6 || kind == 1 || kind == 7 ? String.format("%.1f s", t / 1000f) : "";
            if (b >= 0) info += "  recorde: " + b + (kind == 2 ? " ms" : "");
            c.drawText(info, 30, Ui.dp(getContext(), 102), p);
            if (running && (kind == 1 || kind >= 5)) postInvalidateOnAnimation();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            int a = e.getActionMasked();
            float x = e.getX(), y = e.getY();
            if (kind == 0) {
                if (a == MotionEvent.ACTION_DOWN) trail.moveTo(x, y);
                else if (a == MotionEvent.ACTION_MOVE) trail.lineTo(x, y);
                msg = "Dedos na tela: " + (a == MotionEvent.ACTION_UP ? 0 : e.getPointerCount());
            } else if (kind == 4) {
                if (a == MotionEvent.ACTION_DOWN) { trail.reset(); trail.moveTo(x, y); downY = y; start = now(); }
                else if (a == MotionEvent.ACTION_MOVE) trail.lineTo(x, y);
                else if (a == MotionEvent.ACTION_UP) {
                    int s = y < downY ? Logic.score((float) Math.hypot(x - getWidth() / 2f, y - getHeight() * .25f), radius()) : 0;
                    tries++; if (s > 0) hits++;
                    best(s, false);
                    msg = (s > 0 ? "CAPA! " + s + " pts em " + (now() - start) + " ms" : "Errou: arraste de baixo para a cabeça") + " (" + hits + "/" + tries + ")";
                }
            } else if (a == MotionEvent.ACTION_DOWN) {
                if (kind == 6) {
                    if (running) { total = now() - start; running = false; msg = "Toque para reiniciar"; }
                    else { start = now(); running = true; msg = "Toque para parar"; }
                } else if (kind == 2) {
                    if (!running) { running = true; waiting = true; msg = "Espere o verde"; postDelayed(go, 1000 + (long) (Math.random() * 2500)); }
                    else if (waiting) { removeCallbacks(go); running = false; msg = "Cedo demais. Toque de novo"; }
                    else { int ms = (int) (now() - goAt); best(ms, true); running = false; msg = ms + " ms. Toque de novo"; }
                } else if (!running) {
                    running = true; start = now(); hits = tries = points = 0;
                    msg = kind == 1 ? "Toque o mais rápido que puder" : "Acerte o alvo";
                    place();
                } else if (kind == 1) hits++;
                else {
                    int s = Logic.score((float) Math.hypot(x - tx, y - ty), radius());
                    tries++;
                    if (s > 0) { hits++; points += s; place(); }
                    msg = hits + "/" + tries + " acertos · " + points + " pts";
                    if (kind == 3 && tries >= 20) { running = false; best(points, false); msg += " · fim"; }
                }
            }
            invalidate();
            return true;
        }
    }
}
