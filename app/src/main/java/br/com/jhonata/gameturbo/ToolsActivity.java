package br.com.jhonata.gameturbo;

import android.content.Intent;
import android.media.AudioManager;
import android.provider.Settings;

public class ToolsActivity extends Ui.Screen {
    String title() { return "GAMER TOOLS"; }
    void build() {
        for (int i = 0; i < TrainActivity.NAMES.length; i++) {
            int k = i;
            body.addView(Ui.button(this, TrainActivity.NAMES[i], () -> startActivity(new Intent(this, TrainActivity.class).putExtra("kind", k))));
        }
        if (Settings.System.canWrite(this))
            Ui.slider(body, "Brilho %", 5, 100, Settings.System.getInt(getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128) * 100 / 255, v -> Booster.brightness(this, v));
        AudioManager a = getSystemService(AudioManager.class);
        Ui.slider(body, "Volume de mídia", 0, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC), a.getStreamVolume(AudioManager.STREAM_MUSIC),
                v -> a.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0));
        String[][] s = {{"Não perturbe", Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS}, {"Configurações de tela", Settings.ACTION_DISPLAY_SETTINGS},
                {"Economia de bateria", Settings.ACTION_BATTERY_SAVER_SETTINGS}, {"Armazenamento", Settings.ACTION_INTERNAL_STORAGE_SETTINGS}};
        for (String[] x : s) body.addView(Ui.button(this, "Atalho: " + x[0], () -> startActivity(new Intent(x[1]))));
        body.addView(Ui.button(this, "Personalizar painel", () -> startActivity(new Intent(this, CustomizeActivity.class))));
    }
}
