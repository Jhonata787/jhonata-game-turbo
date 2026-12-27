package br.com.jhonata.gameturbo;

import android.app.AlertDialog;
import android.graphics.Color;
import android.widget.EditText;
import android.widget.LinearLayout;
import java.util.List;

public class ProfilesActivity extends Ui.Screen {
    String title() { return "PERFIS"; }
    void build() {
        List<Store.Profile> l = Store.profiles(this);
        for (Store.Profile x : l) {
            LinearLayout c = Ui.card(body);
            c.addView(Ui.text(this, x.name, 18, Color.WHITE));
            c.addView(Ui.text(this, Logic.STYLES[x.style] + " · " + Logic.MODES[x.mode], 13, Color.LTGRAY));
            c.addView(Ui.button(this, "Editar", () -> edit(l, x)));
            c.addView(Ui.button(this, "Duplicar", () -> {
                try {
                    Store.Profile y = Store.Profile.from(x.json());
                    y.name = unique(l, x.name);
                    l.add(y); Store.save(this, l); redraw();
                } catch (org.json.JSONException e) { toast(e.getMessage()); }
            }));
            c.addView(Ui.button(this, "Excluir", () -> {
                if (l.size() == 1) { toast("Mantenha ao menos um perfil"); return; }
                new AlertDialog.Builder(this).setMessage("Excluir " + x.name + "?").setNegativeButton("Não", null)
                        .setPositiveButton("Excluir", (d, w) -> { l.remove(x); Store.save(this, l); redraw(); }).show();
            }));
        }
    }
    private String unique(List<Store.Profile> l, String base) {
        for (int i = 2; ; i++) {
            String n = base + " " + i;
            if (l.stream().noneMatch(p -> p.name.equals(n))) return n;
        }
    }
    private void edit(List<Store.Profile> l, Store.Profile x) {
        LinearLayout c = Ui.column(this);
        int d = Ui.dp(this, 16); c.setPadding(d, d, d, d);
        EditText name = new EditText(this);
        name.setText(x.name);
        c.addView(name);
        Ui.slider(c, "Estilo (0 rápido, 1 preciso, 2 equilibrado)", 0, 2, x.style, v -> x.style = v);
        Ui.slider(c, "Modo (0 equil., 1 desemp., 2 compet., 3 econ.)", 0, 3, x.mode, v -> x.mode = v);
        Ui.slider(c, "Brilho % (-1 não mexe)", -1, 100, x.brightness, v -> x.brightness = v);
        Ui.slider(c, "Volume % (-1 não mexe)", -1, 100, x.volume, v -> x.volume = v);
        c.addView(Ui.toggle(this, "Não perturbe", x.dnd, v -> x.dnd = v));
        for (int i = 0; i < x.sens.length; i++) { int k = i; Ui.slider(c, Logic.SENS_NAMES[i], 0, Logic.SENS_MAX, x.sens[i], v -> x.sens[k] = v); }
        Ui.slider(c, "Botão de tiro %", 20, 100, x.fireSize, v -> x.fireSize = v);
        android.widget.ScrollView sv = new android.widget.ScrollView(this);
        sv.addView(c);
        new AlertDialog.Builder(this).setView(sv).setNegativeButton("Cancelar", (a, b) -> redraw())
                .setPositiveButton("Salvar", (a, b) -> {
                    String n = name.getText().toString().trim();
                    if (!n.isEmpty() && l.stream().noneMatch(p -> p != x && p.name.equals(n))) x.name = n;
                    Store.save(this, l); redraw();
                }).show();
    }
}
