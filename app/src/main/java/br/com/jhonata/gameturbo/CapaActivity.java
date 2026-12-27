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
            c.drawColor(0xFF101020);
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

    void build() {
        for (int i = 0; i < 3; i++) {
            int s = i;
            body.addView(Ui.button(this, (s == style ? "● " : "") + Logic.STYLES[i], () -> { style = s; redraw(); }));
        }
        String key = "capa" + style + "_";
        LinearLayout c = Ui.card(body);
        c.addView(Ui.text(this, Logic.advice(style), 14, Color.WHITE));
        c.addView(Ui.text(this, "Sensibilidade: pontos de partida, não valores oficiais. Copie para o jogo e ajuste.", 12, Color.LTGRAY));
        int[] sens = Logic.sensitivity(style);
        for (int i = 0; i < sens.length; i++) {
            int k = i;
            sens[i] = Store.p(this).getInt(key + i, sens[i]);
            Ui.slider(c, Logic.SENS_NAMES[i], 0, Logic.SENS_MAX, sens[i], v -> { sens[k] = v; Store.p(this).edit().putInt(key + k, v).apply(); });
        }
        int[] fire = {Store.p(this).getInt(key + "fire", Logic.fireButtonPercent(style))};
        Ui.slider(c, "Botão de tiro %", 20, 100, fire[0], v -> { fire[0] = v; Store.p(this).edit().putInt(key + "fire", v).apply(); });
        c.addView(Ui.button(this, "Salvar no Meu Perfil de Capa", () -> {
            List<Store.Profile> l = Store.profiles(this);
            Store.Profile t = null;
            for (Store.Profile x : l) if (x.name.equals("Meu Perfil de Capa")) t = x;
            if (t == null) { t = Store.Profile.of("Meu Perfil de Capa", style, 0); l.add(t); }
            t.style = style; t.sens = sens.clone(); t.fireSize = fire[0];
            Store.save(this, l);
            toast("Salvo");
        }));
        c = Ui.card(body);
        c.addView(Ui.text(this, "HUD e posição do tiro: arraste. Deixe o botão de tiro sob o polegar direito, com espaço livre acima para a puxada.", 13, Color.WHITE));
        c.addView(new Hud(this, style, fire[0]), new LinearLayout.LayoutParams(-1, Ui.dp(this, 210)));
        c = Ui.card(body);
        c.addView(Ui.text(this, "DPI: ative as Opções do desenvolvedor (7 toques em Número da versão) e ajuste \"Largura mínima\" em passos de 20 a 40 dp. Anote o valor original para voltar.", 13, Color.WHITE));
        c.addView(Ui.button(this, "Abrir opções do desenvolvedor", () -> {
            try { startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)); }
            catch (android.content.ActivityNotFoundException e) { startActivity(new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)); }
        }));
        body.addView(Ui.button(this, "Treinos de capa, mira e reflexo", () -> startActivity(new Intent(this, ToolsActivity.class))));
    }
}
