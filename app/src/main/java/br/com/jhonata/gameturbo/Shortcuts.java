package br.com.jhonata.gameturbo;

import android.content.Context;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Atalhos do painel: quais aparecem e em que ordem. */
final class Shortcuts {
    static final String[] KEYS = {"boost", "mode", "dnd", "shot", "record", "sens", "tools", "diag", "settings"};
    static final String[] NAMES = {"Boost", "Trocar modo", "Não perturbe", "Captura de tela", "Gravação", "Sensibilidade", "Treinos", "Diagnóstico", "Ajustes"};

    static List<String> enabled(Context c) {
        String s = Store.p(c).getString("tiles", String.join(",", KEYS));
        List<String> l = new ArrayList<>();
        for (String k : s.split(",")) if (Arrays.asList(KEYS).contains(k)) l.add(k);
        return l;
    }
    static void save(Context c, List<String> l) { Store.p(c).edit().putString("tiles", String.join(",", l)).apply(); }
}
