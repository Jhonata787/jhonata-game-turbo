package br.com.jhonata.gameturbo;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.provider.Settings;
import android.widget.*;
import java.util.*;

public class LibraryActivity extends Ui.Screen {
    String title() { return "MEUS JOGOS"; }

    private Map<String, ApplicationInfo> launchable() {
        Map<String, ApplicationInfo> m = new LinkedHashMap<>();
        Intent i = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        for (ResolveInfo r : getPackageManager().queryIntentActivities(i, 0))
            if (!r.activityInfo.packageName.equals(getPackageName())) m.put(r.activityInfo.packageName, r.activityInfo.applicationInfo);
        return m;
    }
    private String name(ApplicationInfo a) { return a.loadLabel(getPackageManager()).toString(); }

    void build() {
        Map<String, ApplicationInfo> all = launchable();
        Set<String> added = new HashSet<>(Store.p(this).getStringSet("added", new HashSet<>()));
        Set<String> removed = new HashSet<>(Store.p(this).getStringSet("removed", new HashSet<>()));
        List<String> games = new ArrayList<>();
        for (ApplicationInfo a : all.values()) {
            boolean auto = a.category == ApplicationInfo.CATEGORY_GAME || Logic.isFreeFire(a.packageName);
            if ((auto && !removed.contains(a.packageName)) || added.contains(a.packageName)) games.add(a.packageName);
        }
        games.sort(Comparator.comparing((String p) -> !Logic.isFreeFire(p)).thenComparing(p -> name(all.get(p))));
        if (games.isEmpty()) body.addView(Ui.text(this, "Nenhum jogo encontrado. Adicione abaixo.", 15, Color.LTGRAY));
        for (String pkg : games) {
            boolean ff = Logic.isFreeFire(pkg);
            LinearLayout card = Ui.card(body);
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(all.get(pkg).loadIcon(getPackageManager()));
            icon.setOnClickListener(v -> launch(pkg));
            card.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, ff ? 88 : 56), Ui.dp(this, ff ? 88 : 56)));
            card.addView(Ui.text(this, (ff ? "🔥 " : "") + name(all.get(pkg)), ff ? 22 : 17, Color.WHITE));
            card.addView(Ui.button(this, "INICIAR JOGO", () -> launch(pkg)));
            card.addView(Ui.button(this, "Perfil: " + Store.forGame(this, pkg).name, () -> {
                List<Store.Profile> l = Store.profiles(this);
                String[] n = l.stream().map(x -> x.name).toArray(String[]::new);
                new AlertDialog.Builder(this).setTitle("Perfil do jogo").setItems(n, (d, k) -> {
                    Store.p(this).edit().putString("game_profile_" + pkg, n[k]).apply();
                    redraw();
                }).show();
            }));
            card.addView(Ui.button(this, "Remover da biblioteca", () -> { edit(pkg, false); redraw(); }));
        }
        body.addView(Ui.button(this, "+ Adicionar jogo instalado", () -> {
            List<ApplicationInfo> l = new ArrayList<>(all.values());
            l.removeIf(a -> games.contains(a.packageName));
            l.sort(Comparator.comparing(this::name));
            new AlertDialog.Builder(this).setTitle("Adicionar")
                    .setItems(l.stream().map(this::name).toArray(String[]::new), (d, k) -> { edit(l.get(k).packageName, true); redraw(); }).show();
        }));
    }

    private void edit(String pkg, boolean add) {
        Set<String> a = new HashSet<>(Store.p(this).getStringSet("added", new HashSet<>()));
        Set<String> r = new HashSet<>(Store.p(this).getStringSet("removed", new HashSet<>()));
        if (add) { a.add(pkg); r.remove(pkg); } else { a.remove(pkg); r.add(pkg); }
        Store.p(this).edit().putStringSet("added", a).putStringSet("removed", r).apply();
    }

    private void launch(String pkg) {
        Intent game = getPackageManager().getLaunchIntentForPackage(pkg);
        if (game == null) { toast("Jogo não encontrado. Foi desinstalado?"); return; }
        if (!Settings.canDrawOverlays(this)) {
            toast("Libere a sobreposição para o painel aparecer");
            startActivity(new Intent(this, PermissionsActivity.class));
            return;
        }
        if (!OverlayService.usageGranted(this)) toast("Sem acesso de uso: feche o painel manualmente ao sair");
        toast(Booster.apply(this, Store.forGame(this, pkg)));
        startForegroundService(new Intent(this, OverlayService.class).putExtra("game", pkg));
        LinearLayout energy = Ui.column(this);
        energy.setBackgroundColor(Ui.accent(this));
        energy.setAlpha(0);
        addContentView(energy, new android.view.ViewGroup.LayoutParams(-1, -1));
        energy.animate().alpha(.8f).setDuration(Store.p(this).getBoolean("anim", true) ? 250 : 0)
                .withEndAction(() -> startActivity(game));
    }
}
