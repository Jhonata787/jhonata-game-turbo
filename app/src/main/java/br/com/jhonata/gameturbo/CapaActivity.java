package br.com.jhonata.gameturbo;

import android.content.Intent;
import android.content.Context;
import android.graphics.*;
import android.graphics.Color;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import java.util.List;

public class CapaActivity extends Ui.Screen {
    private int style;
    String title() { return "MODO CAPA"; }

    /** Planejador de HUD: arraste os botões e reproduza a posição no editor do jogo. */
    static final class Hud extends View {
        private static final String[] N = {"TIRO", "PULO", "AGACHAR", "MIRA", "GELO"};
        private final float[][] pos = {{.82f, .6f}, {.93f, .78f}, {.82f, .85f}, {.92f, .4f}, {.7f, .8f}};
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int style, fire;
        private int held = -1;
        Hud(Context c, int style, int fire) {
            super(c); this.style = style; this.fire = fire;
            for (int i = 0; i < N.length; i++) for (int k = 0; k < 2; k++)
                pos[i][k] = Store.p(c).getFloat("hud" + style + "_" + i + "_" + k, pos[i][k]);
        }
        @Override protected void onDraw(Canvas c) {
            c.drawColor(Ui.BG);
            p.setTextAlign(Paint.Align.CENTER); p.setTextSize(Ui.dp(getContext(), 9));
            for (int i = 0; i < N.length; i++) {
                float r = Ui.dp(getContext(), i == 0 ? 8 + fire / 4f : 18);
                p.setColor(i == 0 ? 0xCCFF2D55 : Ui.accent(getContext()) & 0x88FFFFFF);
                c.drawCircle(pos[i][0] * getWidth(), pos[i][1] * getHeight(), r, p);
                p.setColor(Color.WHITE);
                c.drawText(N[i], pos[i][0] * getWidth(), pos[i][1] * getHeight() + 8, p);
            }
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float x = e.getX() / getWidth(), y = e.getY() / getHeight();
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                getParent().requestDisallowInterceptTouchEvent(true);
                held = -1; double best = .15;
                for (int i = 0; i < N.length; i++) {
                    double d = Math.hypot(x - pos[i][0], y - pos[i][1]);
                    if (d < best) { best = d; held = i; }
                }
            } else if (held >= 0 && e.getAction() == MotionEvent.ACTION_MOVE) {
                pos[held][0] = Math.max(0, Math.min(1, x)); pos[held][1] = Math.max(0, Math.min(1, y));
                invalidate();
            } else if (held >= 0 && e.getAction() == MotionEvent.ACTION_UP) {
                Store.p(getContext()).edit().putFloat("hud" + style + "_" + held + "_0", pos[held][0])
                        .putFloat("hud" + style + "_" + held + "_1", pos[held][1]).apply();
            }
            return true;
        }
    }

    @Override String subtitle() { return "Sensibilidade, HUD e treino. Nada altera o jogo."; }

    void build() {
        Ui.segmented(body, Logic.STYLES, style, i -> { style = i; redraw(); });
        String key = "capa" + style + "_";

        Ui.section(body, "Sensibilidade");
        LinearLayout c = Ui.card(body);
        c.addView(Ui.text(this, Logic.advice(style), 12, Ui.TEXT));
        c.addView(Ui.text(this, "Pontos de partida, não valores oficiais. Copie para o jogo e ajuste.", 11, Ui.MUTED));
        int[] sens = Logic.sensitivity(style);
        for (int i = 0; i < sens.length; i++) {
            int k = i;
            sens[i] = Store.p(this).getInt(key + i, sens[i]);
            Ui.slider(c, Logic.SENS_NAMES[i], 0, Logic.SENS_MAX, sens[i], v -> { sens[k] = v; Store.p(this).edit().putInt(key + k, v).apply(); });
        }
        int[] fire = {Store.p(this).getInt(key + "fire", Logic.fireButtonPercent(style))};
        Ui.slider(c, "Botão de tiro %", 20, 100, fire[0], v -> { fire[0] = v; Store.p(this).edit().putInt(key + "fire", v).apply(); });
        c.addView(Ui.button(this, "SALVAR NO PERFIL DE CAPA", R.drawable.ic_check, true, () -> {
            List<Store.Profile> l = Store.profiles(this);
            Store.Profile t = null;
            for (Store.Profile x : l) if (x.name.equals("Meu Perfil de Capa")) t = x;
            if (t == null) { t = Store.Profile.of("Meu Perfil de Capa", style, 0); l.add(t); }
            t.style = style; t.sens = sens.clone(); t.fireSize = fire[0];
            Store.save(this, l);
            toast("Salvo");
        }), Ui.full(this, 8, 0));

        Ui.section(body, "Posição dos botões (HUD)");
        c = Ui.card(body);
        c.addView(Ui.text(this, "Arraste e reproduza no editor do jogo. Deixe espaço livre acima do tiro para a puxada.", 11, Ui.MUTED));
        c.addView(new Hud(this, style, fire[0]), new LinearLayout.LayoutParams(-1, Ui.dp(this, 200)));

        Ui.section(body, "Tela e treino");
        Ui.item(body, R.drawable.ic_screen, "DPI (largura mínima)", "Opções do desenvolvedor. Ajuste de 20 a 40 dp e anote o original.", Ui.BLUE, () -> {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
            catch (android.content.ActivityNotFoundException e) { startActivity(new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)); }
        });
        Ui.item(body, R.drawable.ic_swipe, "Treinar puxada", "Simulador próprio do app", Ui.RED,
                () -> startActivity(new Intent(this, TrainActivity.class).putExtra("kind", 4)));
        Ui.item(body, R.drawable.ic_moving, "Mira em alvo móvel", "Acompanhe e acerte", 0xFFB14DFF,
                () -> startActivity(new Intent(this, TrainActivity.class).putExtra("kind", 5)));
    }
}
