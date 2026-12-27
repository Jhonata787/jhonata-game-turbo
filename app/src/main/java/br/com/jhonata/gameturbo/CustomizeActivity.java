package br.com.jhonata.gameturbo;

public class CustomizeActivity extends Ui.Screen {
    String title() { return "PERSONALIZAR"; }
    private void put(String k, int v) { Store.p(this).edit().putInt(k, v).apply(); }
    private void sw(String label, String key, boolean def) {
        body.addView(Ui.toggle(this, label, Store.p(this).getBoolean(key, def), v -> Store.p(this).edit().putBoolean(key, v).apply()));
    }
    void build() {
        for (int i = 0; i < Ui.THEMES.length; i++) {
            int k = i;
            body.addView(Ui.button(this, (Store.p(this).getInt("theme", 0) == i ? "● " : "") + Ui.THEMES[i], () -> { put("theme", k); redraw(); }));
        }
        Ui.slider(body, "Tamanho do botão flutuante (dp)", 40, 90, Store.p(this).getInt("size", 56), v -> put("size", v));
        Ui.slider(body, "Opacidade %", 30, 100, Store.p(this).getInt("alpha", 90), v -> put("alpha", v));
        body.addView(Ui.button(this, "Formato: " + (Store.p(this).getInt("shape", 0) == 0 ? "redondo" : "angular"), () -> { put("shape", 1 - Store.p(this).getInt("shape", 0)); redraw(); }));
        body.addView(Ui.button(this, "Posição: canto esquerdo", () -> { put("x", 0); put("y", 200); toast("Aplicada ao abrir o painel"); }));
        body.addView(Ui.button(this, "Posição: canto direito", () -> { put("x", getResources().getDisplayMetrics().widthPixels); put("y", 200); toast("Aplicada ao abrir o painel"); }));
        sw("Animações e partículas", "anim", true);
        sw("Brilho na borda", "glow", true);
        sw("Sons", "sound", false);
        sw("Painel compacto", "compact", false);
        sw("Mostrar aviso de FPS", "show_fps", true);
        sw("Mostrar RAM", "show_ram", true);
        sw("Mostrar temperatura", "show_temp", true);
    }
}
