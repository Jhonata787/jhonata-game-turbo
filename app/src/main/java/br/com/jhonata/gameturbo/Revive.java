package br.com.jhonata.gameturbo;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.SystemClock;
import android.provider.Settings;

/** Vigia: um alarme do sistema religa o painel se o processo tiver sido morto. */
public class Revive extends BroadcastReceiver {
    static final long PERIOD = 60_000;

    private static PendingIntent pending(Context c) {
        return PendingIntent.getBroadcast(c, 9, new Intent(c, Revive.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    static void schedule(Context c, long delay) {
        AlarmManager a = c.getSystemService(AlarmManager.class);
        long at = SystemClock.elapsedRealtime() + delay;
        try {
            if (Build.VERSION.SDK_INT < 31 || a.canScheduleExactAlarms())
                a.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending(c));
            else a.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending(c));
        } catch (SecurityException e) { a.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pending(c)); }
    }
    static void cancel(Context c) { c.getSystemService(AlarmManager.class).cancel(pending(c)); }

    @Override public void onReceive(Context c, Intent i) {
        if (!Store.p(c).getBoolean("panel_on", false)) return;
        schedule(c, PERIOD);
        if (OverlayService.instance == null && Settings.canDrawOverlays(c)) {
            Diag.log(c, "Vigia: painel tinha sido morto, religando");
            OverlayService.start(c, Store.p(c).getString("panel_game", ""));
        }
    }
}
