package br.com.jhonata.gameturbo;

import android.app.Activity;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;

final class Ui {
    static final String[] THEMES = {"Neon Blue", "Cyber Purple", "Fire Red", "Dark Gaming", "Ultra Black"};
    private static final int[] ACCENT = {0xFF00D9FF, 0xFFB14DFF, 0xFFFF2D55, 0xFF39FF88, 0xFFE0E0E0};
    static int accent(Context c) { return ACCENT[Logic.clamp(Store.p(c).getInt("theme", 0), 0, 4)]; }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable glass(Context c, int radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0x30FFFFFF, 0x10FFFFFF});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(dp(c, 1), accent(c) & 0x99FFFFFF);
        return g;
    }
    static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        t.setPadding(0, dp(c, 4), 0, dp(c, 4));
        return t;
    }
    static Button button(Context c, String s, Runnable r) {
        Button b = new Button(c);
        b.setText(s); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setStateListAnimator(null);
        boolean round = Store.p(c).getInt("shape", 0) == 0;
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(accent(c)), glass(c, round ? 24 : 4), null));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(c, 5), 0, dp(c, 5));
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> {
            if (Store.p(c).getBoolean("anim", true))
                v.animate().scaleX(.95f).scaleY(.95f).setDuration(70).withEndAction(() -> v.animate().scaleX(1).scaleY(1).setDuration(90));
            beep(c);
            r.run();
        });
        return b;
    }
    static void beep(Context c) {
        if (!Store.p(c).getBoolean("sound", false)) return;
        ToneGenerator t = new ToneGenerator(AudioManager.STREAM_MUSIC, 40);
        t.startTone(ToneGenerator.TONE_PROP_BEEP, 60);
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(t::release, 150);
    }
    static Switch toggle(Context c, String label, boolean on, java.util.function.Consumer<Boolean> r) {
        Switch s = new Switch(c);
        s.setText(label); s.setTextColor(Color.WHITE); s.setChecked(on);
        s.setPadding(0, dp(c, 8), 0, dp(c, 8));
        s.setOnCheckedChangeListener((v, b) -> r.accept(b));
        return s;
    }
    static void slider(LinearLayout into, String label, int min, int max, int value, IntConsumer r) {
        Context c = into.getContext();
        TextView t = text(c, label + ": " + value, 14, Color.WHITE);
        SeekBar s = new SeekBar(c);
        s.setMin(min); s.setMax(max); s.setProgress(value);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int v, boolean user) { t.setText(label + ": " + v); if (user) r.accept(v); }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        into.addView(t); into.addView(s);
    }
    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    static LinearLayout card(LinearLayout into) {
        Context c = into.getContext();
        LinearLayout l = column(c);
        l.setBackground(glass(c, 16));
        int d = dp(c, 14); l.setPadding(d, d, d, d);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(c, 6), 0, dp(c, 6));
        into.addView(l, lp);
        return l;
    }

    /** Fundo preto com brilho e partículas; para quando a view sai da tela. */
    static final class Particles extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] s = new float[96];
        Particles(Context c) {
            super(c);
            for (int i = 0; i < s.length; i++) s[i] = (float) Math.random();
        }
        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight(), a = accent(getContext());
            cv.drawColor(Color.BLACK);
            p.setShader(new RadialGradient(w * .8f, h * .1f, Math.max(1, w), a & 0x33FFFFFF, 0, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, p);
            p.setShader(null);
            boolean move = Store.p(getContext()).getBoolean("anim", true);
            for (int i = 0; i < s.length; i += 3) {
                if (move) { s[i + 1] -= .0004f + s[i + 2] * .0008f; if (s[i + 1] < 0) s[i + 1] = 1; }
                p.setColor(i % 9 == 0 ? 0x66FF2D55 : a & 0x55FFFFFF);
                cv.drawCircle(s[i] * w, s[i + 1] * h, 1 + s[i + 2] * 4, p);
            }
            if (move) postInvalidateDelayed(50);
        }
    }

    /** Base das telas: fundo animado, título e coluna rolável. */
    static abstract class Screen extends Activity {
        LinearLayout body;
        abstract String title();
        abstract void build();
        @Override protected void onCreate(Bundle b) { super.onCreate(b); }
        @Override protected void onResume() { super.onResume(); redraw(); }
        void redraw() {
            FrameLayout root = new FrameLayout(this);
            root.addView(new Particles(this));
            ScrollView sv = new ScrollView(this);
            body = column(this);
            int d = dp(this, 18); body.setPadding(d, d * 2, d, d);
            TextView t = text(this, title(), 24, accent(this));
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setShadowLayer(20, 0, 0, accent(this));
            body.addView(t);
            sv.addView(body);
            root.addView(sv);
            setContentView(root);
            build();
        }
        void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    }
}
