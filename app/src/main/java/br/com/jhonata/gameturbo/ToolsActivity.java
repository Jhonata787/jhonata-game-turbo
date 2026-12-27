package br.com.jhonata.gameturbo;

import android.content.Intent;
import android.media.AudioManager;
import android.provider.Settings;
import android.view.View;
import android.widget.LinearLayout;

public class ToolsActivity extends Ui.Screen {
    String title() { return "GAMER TOOLS"; }
    @Override String subtitle() { return "Treinos próprios e atalhos do aparelho"; }

    private View train(int kind, int icon, String name, int color) {
        int best = Store.p(this).getInt("best" + kind, -1);
        String sub = best < 0 ? "sem recorde" : "recorde " + best + (kind == 2 ? " ms" : "");
        return Ui.tile(this, icon, name, sub, color, false,
                () -> startActivity(new Intent(this, TrainActivity.class).putExtra("kind", kind)));
    }
    private void shortcut(int icon, String name, String sub, String action) {
        Ui.item(body, icon, name, sub, Ui.accent(this), () -> startActivity(new Intent(action)));
    }

    void build() {
        Ui.section(body, "Resposta");
        Ui.grid(body, 2,
                train(0, R.drawable.ic_touch, "Teste de toque", Ui.accentAt(0)),
                train(1, R.drawable.ic_speed, "Velocidade", Ui.AMBER),
                train(2, R.drawable.ic_eye, "Reflexo", Ui.GREEN),
                train(3, R.drawable.ic_crosshair, "Precisão", Ui.BLUE),
                train(4, R.drawable.ic_swipe, "Puxada de capa", Ui.RED),
                train(5, R.drawable.ic_moving, "Alvo móvel", 0xFFB14DFF));
        Ui.section(body, "Tempo");
        Ui.grid(body, 2,
                train(6, R.drawable.ic_timer, "Cronômetro", Ui.accentAt(4)),
                train(7, R.drawable.ic_hour, "Treino 60 s", Ui.AMBER));

        Ui.section(body, "Ajustes rápidos");
        LinearLayout c = Ui.card(body);
        AudioManager a = getSystemService(AudioManager.class);
        Ui.slider(c, "Volume de mídia", 0, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC), a.getStreamVolume(AudioManager.STREAM_MUSIC),
                v -> a.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0));
        if (Settings.System.canWrite(this))
            Ui.slider(c, "Brilho %", 5, 100, Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255, v -> Booster.brightness(this, v));
        else c.addView(Ui.button(this, "LIBERAR CONTROLE DE BRILHO", R.drawable.ic_sun, false,
                () -> startActivity(new Intent(this, PermissionsActivity.class))));

        Ui.section(body, "Atalhos do Android");
        shortcut(R.drawable.ic_moon, "Não perturbe", "Acesso às interrupções", Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
        shortcut(R.drawable.ic_screen, "Tela", "Brilho, taxa de atualização e tempo de tela", Settings.ACTION_DISPLAY_SETTINGS);
        shortcut(R.drawable.ic_battery, "Economia de bateria", "Ligar ou desligar", Settings.ACTION_BATTERY_SAVER_SETTINGS);
        shortcut(R.drawable.ic_storage, "Armazenamento", "Espaço livre no aparelho", Settings.ACTION_INTERNAL_STORAGE_SETTINGS);
    }
}
