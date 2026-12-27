package br.com.jhonata.gameturbo;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;

/** Sistema visual: cores, cartões, botões, indicadores e base das telas. */
final class Ui {
    static final int BG = 0xFF05070B, CARD = 0xF00D121C, CARD_HI = 0xFF141C2B, LINE = 0xFF1E2A3D;
    static final int TEXT = 0xFFEAF2FF, MUTED = 0xFF8493AB, GREEN = 0xFF2BF5A0, BLUE = 0xFF3D7BFF;
    static final int RED = 0xFFFF4D6A, AMBER = 0xFFFFB84D;
    static final String[] THEMES = {"Ciano Neon", "Roxo Cyber", "Vermelho Fogo", "Verde Gaming", "Ultra Black", "Azul Elétrico"};
    private static final int[] ACCENT = {0xFF00D9FF, 0xFFB14DFF, 0xFFFF2D55, 0xFF2BF5A0, 0xFFD5DCE8, 0xFF3D7BFF};

    static int accentAt(int i) { return ACCENT[Logic.clamp(i, 0, ACCENT.length - 1)]; }
    static int accent(Context c) { return accentAt(Store.p(c).getInt("theme", 0)); }
    static int alpha(int color, int a) { return (color & 0x00FFFFFF) | (a << 24); }
    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    static boolean anim(Context c) { return Store.p(c).getBoolean("anim", true); }

    static GradientDrawable box(Context c, int fill, int stroke, float radius) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radius));
        if (stroke != 0) g.setStroke(dp(c, 1), stroke);
        return g;
    }
    static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        return t;
    }
    static TextView bold(Context c, String s, float sp, int color) {
        TextView t = text(c, s, sp, color);
        t.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
        t.setLetterSpacing(.03f);
        return t;
    }
    static ImageView icon(Context c, int res, int color) {
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(color));
        return i;
    }
    /** Ícone dentro de um quadrado translúcido. */
    static ImageView badge(Context c, int res, int color, int size) {
        ImageView i = icon(c, res, color);
        int pad = dp(c, size / 4f);
        i.setPadding(pad, pad, pad, pad);
        i.setBackground(box(c, alpha(color, 0x1F), alpha(color, 0x55), size / 3.5f));
        i.setLayoutParams(new LinearLayout.LayoutParams(dp(c, size), dp(c, size)));
        return i;
    }
    /** Toque com onda, animação, som e proteção contra exceções. */
    static void click(View v, Runnable r) {
        Context c = v.getContext();
        v.setClickable(true);
        v.setForeground(new RippleDrawable(ColorStateList.valueOf(alpha(accent(c), 0x55)), null, box(c, Color.WHITE, 0, 14)));
        v.setOnClickListener(x -> {
            if (anim(c)) x.animate().scaleX(.96f).scaleY(.96f).setDuration(60)
                    .withEndAction(() -> x.animate().scaleX(1).scaleY(1).setDuration(90));
            beep(c);
            try { r.run(); }
            catch (RuntimeException e) {
                Diag.log(c, "ERRO no botão: " + e);
                Toast.makeText(c, "Não foi possível: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
    static LinearLayout column(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    static LinearLayout row(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    static LinearLayout.LayoutParams full(Context c, int top, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(c, top), 0, dp(c, bottom));
        return lp;
    }
    static LinearLayout.LayoutParams weight() { return new LinearLayout.LayoutParams(0, -2, 1); }

    static LinearLayout card(LinearLayout into) {
        Context c = into.getContext();
        LinearLayout l = column(c);
        l.setBackground(box(c, CARD, LINE, 16));
        int d = dp(c, 14); l.setPadding(d, d, d, d);
        into.addView(l, full(c, 5, 5));
        return l;
    }
    static void section(LinearLayout into, String s) {
        Context c = into.getContext();
        LinearLayout r = row(c);
        View mark = new View(c);
        mark.setBackground(box(c, accent(c), 0, 2));
        r.addView(mark, new LinearLayout.LayoutParams(dp(c, 3), dp(c, 14)));
        TextView t = bold(c, s.toUpperCase(), 13, TEXT);
        t.setPadding(dp(c, 8), 0, 0, 0);
        r.addView(t);
        into.addView(r, full(c, 16, 4));
    }
    static LinearLayout button(Context c, String label, int res, boolean primary, Runnable r) {
        LinearLayout b = row(c);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(c, 44));
        b.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
        if (primary) {
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{accent(c), BLUE});
            g.setCornerRadius(dp(c, 14));
            b.setBackground(g);
        } else b.setBackground(box(c, CARD_HI, LINE, 14));
        int fg = primary ? BG : TEXT;
        if (res != 0) {
            ImageView i = icon(c, res, primary ? BG : accent(c));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, 18), dp(c, 18));
            lp.rightMargin = dp(c, 8);
            b.addView(i, lp);
        }
        TextView t = bold(c, label, 13, fg);
        t.setGravity(Gravity.CENTER);
        b.addView(t);
        click(b, r);
        return b;
    }
    /** Cartão vertical com ícone, para grades. */
    static LinearLayout tile(Context c, int res, String title, String sub, int color, boolean on, Runnable r) {
        LinearLayout l = column(c);
        l.setBackground(box(c, on ? alpha(color, 0x26) : CARD, on ? color : LINE, 16));
        int d = dp(c, 12); l.setPadding(d, d, d, d);
        l.addView(badge(c, res, color, 36));
        TextView t = bold(c, title, 14, TEXT);
        t.setPadding(0, dp(c, 8), 0, 0);
        l.addView(t);
        if (sub != null) l.addView(text(c, sub, 11, MUTED));
        click(l, r);
        return l;
    }
    static void grid(LinearLayout into, int cols, View... items) {
        Context c = into.getContext();
        LinearLayout r = null;
        for (int i = 0; i < items.length; i++) {
            if (i % cols == 0) { r = new LinearLayout(c); r.setBaselineAligned(false); into.addView(r, full(c, 0, 0)); }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(dp(c, 4), dp(c, 4), dp(c, 4), dp(c, 4));
            r.addView(items[i], lp);
        }
        for (int i = items.length % cols; i > 0 && i < cols; i++) r.addView(new View(c), new LinearLayout.LayoutParams(0, 1, 1));
    }
    /** Linha de lista: ícone, título, descrição. */
    static LinearLayout item(LinearLayout into, int res, String title, String sub, int color, Runnable r) {
        Context c = into.getContext();
        LinearLayout l = row(c);
        l.setBackground(box(c, CARD, LINE, 14));
        int d = dp(c, 10); l.setPadding(d, d, d, d);
        l.addView(badge(c, res, color, 38));
        LinearLayout t = column(c);
        t.setPadding(dp(c, 12), 0, 0, 0);
        t.addView(bold(c, title, 14, TEXT));
        if (sub != null) t.addView(text(c, sub, 11, MUTED));
        l.addView(t, weight());
        into.addView(l, full(c, 3, 3));
        if (r != null) click(l, r);
        return l;
    }
    static void segmented(LinearLayout into, String[] labels, int selected, IntConsumer pick) {
        Context c = into.getContext();
        LinearLayout r = row(c);
        r.setBackground(box(c, CARD, LINE, 12));
        int d = dp(c, 3); r.setPadding(d, d, d, d);
        for (int i = 0; i < labels.length; i++) {
            int k = i;
            TextView t = bold(c, labels[i], 11, i == selected ? BG : MUTED);
            t.setGravity(Gravity.CENTER);
            t.setMinHeight(dp(c, 34));
            if (i == selected) t.setBackground(box(c, accent(c), 0, 10));
            click(t, () -> pick.accept(k));
            r.addView(t, weight());
        }
        into.addView(r, full(c, 4, 4));
    }
    static void beep(Context c) {
        if (!Store.p(c).getBoolean("sound", false)) return;
        try {
            ToneGenerator t = new ToneGenerator(AudioManager.STREAM_MUSIC, 40);
            t.startTone(ToneGenerator.TONE_PROP_BEEP, 60);
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(t::release, 150);
        } catch (RuntimeException ignored) {} // sem recurso de áudio livre
    }
    static Switch toggle(Context c, String label, boolean on, java.util.function.Consumer<Boolean> r) {
        Switch s = new Switch(c);
        s.setText(label); s.setTextColor(TEXT); s.setTextSize(13); s.setChecked(on);
        s.setPadding(0, dp(c, 8), 0, dp(c, 8));
        s.setThumbTintList(ColorStateList.valueOf(on ? accent(c) : MUTED));
        s.setOnCheckedChangeListener((v, b) -> { s.setThumbTintList(ColorStateList.valueOf(b ? accent(c) : MUTED)); r.accept(b); });
        return s;
    }
    static void slider(LinearLayout into, String label, int min, int max, int value, IntConsumer r) {
        Context c = into.getContext();
        TextView t = text(c, label + "  " + value, 12, MUTED);
        t.setPadding(0, dp(c, 6), 0, 0);
        SeekBar s = new SeekBar(c);
        s.setMin(min); s.setMax(max); s.setProgress(value);
        s.setProgressTintList(ColorStateList.valueOf(accent(c)));
        s.setThumbTintList(ColorStateList.valueOf(accent(c)));
        s.setMinimumHeight(dp(c, 32));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int v, boolean user) {
                t.setText(label + "  " + v);
                if (!user) return;
                try { r.accept(v); } catch (RuntimeException e) { Diag.log(c, "ERRO no controle " + label + ": " + e); }
            }
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) {}
        });
        into.addView(t); into.addView(s, full(c, 0, 0));
    }

    /** Anel indicador. fraction < 0 = sem leitura. */
    static final class Gauge extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        private float fraction = -1;
        private int color = MUTED;
        private String value = "--", label = "";
        Gauge(Context c) { super(c); }
        void set(float fraction, String value, String label, int color) {
            this.fraction = fraction; this.value = value; this.label = label; this.color = color;
            invalidate();
        }
        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()), w = s * .08f, cx = getWidth() / 2f, cy = getHeight() / 2f;
            r.set(cx - s / 2 + w, cy - s / 2 + w, cx + s / 2 - w, cy + s / 2 - w);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(w); p.setStrokeCap(Paint.Cap.ROUND);
            p.setColor(LINE); c.drawArc(r, 135, 270, false, p);
            if (fraction >= 0) { p.setColor(color); c.drawArc(r, 135, 270 * Math.min(1, fraction), false, p); }
            p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create("sans-serif-condensed", Typeface.BOLD));
            p.setColor(TEXT); p.setTextSize(s * .22f); c.drawText(value, cx, cy + s * .07f, p);
            p.setColor(MUTED); p.setTextSize(s * .11f); c.drawText(label, cx, cy + s * .28f, p);
        }
    }

    /** Fundo com grade, brilho e partículas; para quando a view sai da tela. */
    static final class Particles extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float[] s = new float[48];
        private RadialGradient glow;
        Particles(Context c) {
            super(c);
            for (int i = 0; i < s.length; i++) s[i] = (float) Math.random();
        }
        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            glow = new RadialGradient(w * .85f, 0, Math.max(1, w), alpha(accent(getContext()), 0x2A), 0, Shader.TileMode.CLAMP);
        }
        @Override protected void onDraw(Canvas cv) {
            int w = getWidth(), h = getHeight(), a = accent(getContext());
            cv.drawColor(BG);
            p.setStrokeWidth(1); p.setColor(0x0DFFFFFF);
            int step = dp(getContext(), 36);
            for (int x = 0; x < w; x += step) cv.drawLine(x, 0, x, h, p);
            for (int y = 0; y < h; y += step) cv.drawLine(0, y, w, y, p);
            p.setColor(Color.WHITE); p.setShader(glow); cv.drawRect(0, 0, w, h, p); p.setShader(null);
            boolean move = anim(getContext());
            for (int i = 0; i < s.length; i += 3) {
                if (move) { s[i + 1] -= .0004f + s[i + 2] * .0008f; if (s[i + 1] < 0) s[i + 1] = 1; }
                p.setColor(alpha(a, 0x44));
                cv.drawCircle(s[i] * w, s[i + 1] * h, 1 + s[i + 2] * 3, p);
            }
            if (move) postInvalidateDelayed(66);
        }
    }

    /** Base das telas: fundo, cabeçalho compacto e coluna rolável que mantém a posição. */
    static abstract class Screen extends Activity {
        LinearLayout body;
        private ScrollView scroll;
        abstract String title();
        String subtitle() { return null; }
        boolean home() { return false; }
        abstract void build();
        @Override protected void onCreate(Bundle b) { super.onCreate(b); }
        @Override protected void onResume() { super.onResume(); redraw(); }
        void redraw() {
            int y = scroll == null ? 0 : scroll.getScrollY();
            FrameLayout root = new FrameLayout(this);
            root.addView(new Particles(this));
            scroll = new ScrollView(this);
            body = column(this);
            int d = dp(this, 14); body.setPadding(d, d, d, d * 2);
            if (!home()) {
                LinearLayout head = row(this);
                ImageView back = badge(this, R.drawable.ic_back, accent(this), 38);
                click(back, this::finish);
                head.addView(back);
                LinearLayout t = column(this);
                t.setPadding(dp(this, 12), 0, 0, 0);
                t.addView(bold(this, title(), 20, TEXT));
                if (subtitle() != null) t.addView(text(this, subtitle(), 11, MUTED));
                head.addView(t, weight());
                body.addView(head, full(this, 0, 6));
            }
            scroll.addView(body);
            root.addView(scroll);
            setContentView(root);
            build();
            ScrollView s = scroll;
            s.post(() -> s.setScrollY(y));
        }
        void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }
    }
}
