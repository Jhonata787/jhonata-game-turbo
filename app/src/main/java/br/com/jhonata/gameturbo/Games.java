package br.com.jhonata.gameturbo;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ResolveInfo;
import android.provider.Settings;
import android.widget.Toast;
import java.util.*;

/** Biblioteca de jogos e lançamento com o painel. Usa as mesmas chaves da 1.0. */
final class Games {
    static Map<String, ApplicationInfo> launchable(Context c) {
        Map<String, ApplicationInfo> m = new LinkedHashMap<>();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : c.getPackageManager().queryIntentActivities(i, 0))
            if (!r.activityInfo.packageName.equals(c.getPackageName())) m.put(r.activityInfo.packageName, r.activityInfo.applicationInfo);
        return m;
    }
    static String name(Context c, ApplicationInfo a) { return a.loadLabel(c.getPackageManager()).toString(); }

    static List<String> list(Context c, Map<String, ApplicationInfo> all) {
        Set<String> added = Store.p(c).getStringSet("added", new HashSet<>());
        Set<String> removed = Store.p(c).getStringSet("removed", new HashSet<>());
        List<String> games = new ArrayList<>();
        for (ApplicationInfo a : all.values()) {
            boolean auto = a.category == ApplicationInfo.CATEGORY_GAME || Logic.isFreeFire(a.packageName);
            if ((auto && !removed.contains(a.packageName)) || added.contains(a.packageName)) games.add(a.packageName);
        }
        games.sort(Comparator.comparing((String p) -> !Logic.isFreeFire(p)).thenComparing(p -> name(c, all.get(p))));
        return games;
    }
    static void edit(Context c, String pkg, boolean add) {
        Set<String> a = new HashSet<>(Store.p(c).getStringSet("added", new HashSet<>()));
        Set<String> r = new HashSet<>(Store.p(c).getStringSet("removed", new HashSet<>()));
        if (add) { a.add(pkg); r.remove(pkg); } else { a.remove(pkg); r.add(pkg); }
        Store.p(c).edit().putStringSet("added", a).putStringSet("removed", r).apply();
    }
    /** Jogo principal; sem escolha, o primeiro da lista. null se não houver. */
    static String selected(Context c) {
        List<String> l = list(c, launchable(c));
        String s = Store.p(c).getString("selected", "");
        return l.contains(s) ? s : l.isEmpty() ? null : l.get(0);
    }
    static void launch(Activity a, String pkg) {
        Intent game = a.getPackageManager().getLaunchIntentForPackage(pkg);
        if (game == null) { say(a, "Jogo não encontrado. Foi desinstalado?"); return; }
        if (!Settings.canDrawOverlays(a)) {
            say(a, "Libere a sobreposição para o painel aparecer");
            a.startActivity(new Intent(a, PermissionsActivity.class));
            return;
        }
        Store.p(a).edit().putString("selected", pkg).apply();
        try { say(a, Booster.apply(a, Store.forGame(a, pkg))); }
        catch (RuntimeException e) { Diag.log(a, "ERRO ao aplicar boosting: " + e); }
        OverlayService.start(a, pkg);
        a.startActivity(game);
    }
    private static void say(Context c, String s) { Toast.makeText(c, s, Toast.LENGTH_LONG).show(); }
}
