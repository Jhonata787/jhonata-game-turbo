package br.com.jhonata.gameturbo;

import android.content.Context;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Últimos eventos do painel, guardados só no aparelho. */
final class Diag {
    static void log(Context c, String s) {
        String line = new SimpleDateFormat("dd/MM HH:mm:ss", Locale.US).format(new Date()) + "  " + s;
        String[] old = read(c).split("\n");
        StringBuilder b = new StringBuilder(line);
        for (int i = 0; i < old.length && i < 29; i++) if (!old[i].isEmpty()) b.append('\n').append(old[i]);
        Store.p(c).edit().putString("log", b.toString()).commit(); // commit: o processo pode morrer em seguida
    }
    static String read(Context c) { return Store.p(c).getString("log", ""); }
}
