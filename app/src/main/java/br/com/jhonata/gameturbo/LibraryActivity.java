package br.com.jhonata.gameturbo;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.net.Uri;
import android.provider.Settings;
import android.widget.*;
import java.util.*;

public class LibraryActivity extends Ui.Screen {
    String title() { return "MEUS JOGOS"; }
    @Override String subtitle() { return "Toque no jogo para torná-lo o principal"; }

    void build() {
        Map<String, ApplicationInfo> all = Games.launchable(this);
        List<String> games = Games.list(this, all);
        String selected = Games.selected(this);
        if (games.isEmpty()) Ui.card(body).addView(Ui.text(this, "Nenhum jogo encontrado. Adicione abaixo.", 13, Ui.MUTED));
        for (String pkg : games) {
            boolean sel = pkg.equals(selected);
            String name = Games.name(this, all.get(pkg));
            LinearLayout card = Ui.card(body);
            card.setBackground(Ui.box(this, Ui.CARD, sel ? Ui.accent(this) : Ui.LINE, 16));
            LinearLayout r = Ui.row(this);
            ImageView icon = new ImageView(this);
            icon.setImageDrawable(all.get(pkg).loadIcon(getPackageManager()));
            r.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            LinearLayout t = Ui.column(this);
            t.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 6), 0);
            t.addView(Ui.bold(this, name, 15, Ui.TEXT));
            t.addView(Ui.text(this, "Perfil: " + Store.forGame(this, pkg).name, 11, Ui.MUTED));
            if (sel) t.addView(Ui.bold(this, "PRINCIPAL", 10, Ui.GREEN));
            r.addView(t, Ui.weight());
            ImageView play = Ui.badge(this, R.drawable.ic_play, Ui.GREEN, 40);
            Ui.click(play, () -> Games.launch(this, pkg));
            r.addView(play);
            ImageView more = Ui.badge(this, R.drawable.ic_more, Ui.MUTED, 40);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
            lp.leftMargin = Ui.dp(this, 6);
            Ui.click(more, () -> menu(pkg, name));
            r.addView(more, lp);
            card.addView(r);
            Ui.click(card, () -> { Store.p(this).edit().putString("selected", pkg).apply(); redraw(); });
        }
        body.addView(Ui.button(this, "ADICIONAR JOGO INSTALADO", R.drawable.ic_plus, false, () -> {
            List<ApplicationInfo> l = new ArrayList<>(all.values());
            l.removeIf(a -> games.contains(a.packageName));
            l.sort(Comparator.comparing(a -> Games.name(this, a)));
            new AlertDialog.Builder(this).setTitle("Adicionar")
                    .setItems(l.stream().map(a -> Games.name(this, a)).toArray(String[]::new),
                            (d, k) -> { Games.edit(this, l.get(k).packageName, true); redraw(); }).show();
        }), Ui.full(this, 10, 0));
    }

    private void menu(String pkg, String name) {
        String[] o = {"Escolher perfil", "Editar perfis", "Informações do app (bateria)", "Remover da biblioteca"};
        new AlertDialog.Builder(this).setTitle(name).setItems(o, (d, k) -> {
            if (k == 0) {
                String[] n = Store.profiles(this).stream().map(x -> x.name).toArray(String[]::new);
                new AlertDialog.Builder(this).setTitle("Perfil do jogo").setItems(n, (d2, i) -> {
                    Store.p(this).edit().putString("game_profile_" + pkg, n[i]).apply();
                    redraw();
                }).show();
            } else if (k == 1) startActivity(new Intent(this, ProfilesActivity.class));
            else if (k == 2) startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + pkg)));
            else { Games.edit(this, pkg, false); redraw(); }
        }).show();
    }
}
