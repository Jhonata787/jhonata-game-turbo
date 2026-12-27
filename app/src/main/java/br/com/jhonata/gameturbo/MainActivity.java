package br.com.jhonata.gameturbo;

import android.content.Intent;
import android.graphics.Color;

public class MainActivity extends Ui.Screen {
    private static boolean checked;
    String title() { return "JHÔNATA GAME TURBO"; }
    void build() {
        body.addView(Ui.text(this, Device.ram(this) + String.format("  ·  %.1f °C", Device.temperature(this)), 14, Color.LTGRAY));
        android.widget.ImageView foto = new android.widget.ImageView(this);
        foto.setImageResource(R.drawable.foto);
        body.addView(foto, new android.widget.LinearLayout.LayoutParams(-1, Ui.dp(this, 160)));
        body.addView(Ui.button(this, "⬇  VERIFICAR ATUALIZAÇÃO (v" + BuildConfig.VERSION_NAME + ")", () -> Updater.check(this, true)));
        if (!checked) { checked = true; Updater.check(this, false); }
        Object[][] m = {{"🎮  MEUS JOGOS", LibraryActivity.class}, {"🎯  MODO CAPA", CapaActivity.class},
                {"⚡  BOOSTING E FPS", BoostActivity.class}, {"🛠  GAMER TOOLS", ToolsActivity.class},
                {"👤  PERFIS", ProfilesActivity.class}, {"🎨  PERSONALIZAR PAINEL", CustomizeActivity.class},
                {"🔐  PERMISSÕES", PermissionsActivity.class}};
        for (Object[] x : m) body.addView(Ui.button(this, (String) x[0], () -> startActivity(new Intent(this, (Class<?>) x[1]))));
    }
}
