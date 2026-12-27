package br.com.jhonata.gameturbo;

import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioManager;
import android.provider.Settings;

/** Aplica só o que o Android permite e guarda o estado anterior para restaurar. */
final class Booster {
    static boolean active(Context c) { return Store.p(c).getBoolean("boost", false); }

    static String apply(Context c, Store.Profile x) {
        if (active(c)) restore(c);
        SharedPreferences.Editor e = Store.p(c).edit().putBoolean("boost", true).putInt("mode", x.mode);
        StringBuilder r = new StringBuilder("Modo " + Logic.MODES[x.mode]);
        NotificationManager n = c.getSystemService(NotificationManager.class);
        if (x.dnd) {
            if (n.isNotificationPolicyAccessGranted()) {
                e.putInt("old_dnd", n.getCurrentInterruptionFilter());
                n.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY);
                r.append(" · Não perturbe");
            } else r.append(" · Não perturbe sem permissão");
        }
        if (x.brightness >= 0) {
            if (Settings.System.canWrite(c)) {
                e.putInt("old_bri", Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, 128));
                e.putInt("old_brimode", Settings.System.getInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0));
                brightness(c, x.brightness);
                r.append(" · Brilho ").append(x.brightness).append('%');
            } else r.append(" · Brilho sem permissão");
        }
        if (x.volume >= 0) {
            AudioManager a = c.getSystemService(AudioManager.class);
            e.putInt("old_vol", a.getStreamVolume(AudioManager.STREAM_MUSIC));
            try {
                a.setStreamVolume(AudioManager.STREAM_MUSIC, a.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * x.volume / 100, 0);
                r.append(" · Volume ").append(x.volume).append('%');
            } catch (SecurityException ex) { r.append(" · Volume bloqueado pelo sistema"); }
        }
        e.apply();
        return r.toString();
    }
    static void brightness(Context c, int percent) {
        if (!Settings.System.canWrite(c)) return;
        Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, 0);
        Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, Logic.clamp(255 * percent / 100, 10, 255));
    }
    static void restore(Context c) {
        SharedPreferences p = Store.p(c);
        NotificationManager n = c.getSystemService(NotificationManager.class);
        if (p.contains("old_dnd") && n.isNotificationPolicyAccessGranted()) n.setInterruptionFilter(p.getInt("old_dnd", 1));
        if (p.contains("old_bri") && Settings.System.canWrite(c)) {
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS, p.getInt("old_bri", 128));
            Settings.System.putInt(c.getContentResolver(), Settings.System.SCREEN_BRIGHTNESS_MODE, p.getInt("old_brimode", 0));
        }
        if (p.contains("old_vol")) c.getSystemService(AudioManager.class).setStreamVolume(AudioManager.STREAM_MUSIC, p.getInt("old_vol", 0), 0);
        p.edit().putBoolean("boost", false).remove("old_dnd").remove("old_bri").remove("old_brimode").remove("old_vol").apply();
    }
}
