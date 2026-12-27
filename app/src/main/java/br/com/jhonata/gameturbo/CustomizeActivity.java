package br.com.jhonata.gameturbo;

import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.util.Collections;
import java.util.List;

public class CustomizeActivity extends Ui.Screen {
    String title() { return "PAINEL FLUTUANTE"; }
    @Override String subtitle() { return "As mudanças valem na hora no painel aberto"; }

    private void changed() { if (OverlayService.instance != null) OverlayService.instance.render(); }
    private void put(String k, int v) { Store.p(this).edit().putInt(k, v).apply(); changed(); }
    private void sw(LinearLayout c, String label, String key, boolean def) {
        c.addView(Ui.toggle(this, label, Store.p(this).getBoolean(key, def), v -> { Store.p(this).edit().putBoolean(key, v).apply(); changed(); }));
    }
    private void choice(LinearLayout c, String label, String key, int def, String[] o, int[] values) {
        c.addView(Ui.text(this, label, 12, Ui.MUTED));
        int cur = Store.p(this).getInt(key, def), sel = 0;
        for (int i = 0; i < values.length; i++) if (values[i] == cur) sel = i;
        Ui.segmented(c, o, sel, k -> { put(key, values[k]); redraw(); });
    }

    void build() {
        body.addView(Ui.button(this, "MOSTRAR PAINEL AGORA", R.drawable.ic_eye, true, () -> {
            if (!Settings.canDrawOverlays(this)) { toast("Conceda a sobreposição em Permissões"); return; }
            OverlayService.start(this, "");
        }), Ui.full(this, 4, 4));

        Ui.section(body, "Cor de destaque");
        View[] colors = new View[Ui.THEMES.length];
        for (int i = 0; i < colors.length; i++) {
            int k = i;
            colors[i] = Ui.tile(this, R.drawable.ic_palette, Ui.THEMES[i], null, Ui.accentAt(i), Store.p(this).getInt("theme", 0) == i,
                    () -> { put("theme", k); redraw(); });
        }
        Ui.grid(body, 3, colors);

        Ui.section(body, "Aparência");
        LinearLayout c = Ui.card(body);
        choice(c, "Largura do painel", "width", 1, new String[]{"Pequeno", "Médio", "Grande"}, new int[]{0, 1, 2});
        choice(c, "Formato do botão", "shape", 0, new String[]{"Redondo", "Angular"}, new int[]{0, 1});
        choice(c, "Ícone do botão", "bubble_icon", 0, new String[]{"Raio", "Controle", "Mira"}, new int[]{0, 1, 2});
        Ui.slider(c, "Tamanho do botão (dp)", 40, 80, Store.p(this).getInt("size", 52), v -> put("size", v));
        Ui.slider(c, "Opacidade %", 40, 100, Store.p(this).getInt("alpha", 90), v -> put("alpha", v));
        sw(c, "Borda iluminada", "glow", true);
        sw(c, "Temperatura no botão e no status", "show_temp", true);
        sw(c, "RAM no status", "show_ram", true);
        sw(c, "Aviso de FPS no status", "show_fps", true);

        Ui.section(body, "Posição e comportamento");
        c = Ui.card(body);
        String[] corners = {"Sup. esq.", "Sup. dir.", "Meio esq.", "Meio dir."};
        Ui.segmented(c, corners, -1, k -> {
            android.util.DisplayMetrics m = getResources().getDisplayMetrics();
            Store.p(this).edit().putInt("x", k % 2 == 0 ? 0 : 100000).putInt("y", k < 2 ? 0 : m.widthPixels / 3).apply();
            changed();
            toast("Posição aplicada");
        });
        sw(c, "Grudar o botão na borda ao soltar", "snap", true);
        sw(c, "Recolher ao tocar no jogo", "outside", false);
        choice(c, "Recolher sozinho", "collapse", 0, new String[]{"Nunca", "5 s", "10 s", "20 s"}, new int[]{0, 5, 10, 20});
        sw(c, "Animações", "anim", true);
        sw(c, "Sons de toque", "sound", false);

        Ui.section(body, "Atalhos do painel");
        c = Ui.card(body);
        List<String> on = Shortcuts.enabled(this);
        for (int i = 0; i < Shortcuts.KEYS.length; i++) {
            String k = Shortcuts.KEYS[i];
            LinearLayout r = Ui.row(this);
            r.addView(Ui.toggle(this, Shortcuts.NAMES[i], on.contains(k), v -> {
                if (v) on.add(k); else on.remove(k);
                Shortcuts.save(this, on); changed(); redraw();
            }), Ui.weight());
            int at = on.indexOf(k);
            if (at > 0) r.addView(Ui.button(this, (at + 1) + "º  subir", 0, false, () -> {
                Collections.swap(on, at, at - 1);
                Shortcuts.save(this, on); changed(); redraw();
            }));
            c.addView(r);
        }
    }
}
