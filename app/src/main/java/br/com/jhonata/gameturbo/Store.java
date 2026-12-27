package br.com.jhonata.gameturbo;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

/** Persistência local em SharedPreferences. Nada sai do aparelho. */
final class Store {
    static SharedPreferences p(Context c) { return c.getSharedPreferences("jgt", Context.MODE_PRIVATE); }

    static final class Profile {
        String name; int style, mode, brightness, volume, fireSize; boolean dnd; int[] sens;
        int avatar, color; String photo = ""; // campos novos: ausentes em perfis antigos
        static Profile of(String name, int style, int mode) {
            Profile x = new Profile();
            x.name = name; x.style = style; x.mode = mode; x.avatar = style; x.color = mode;
            x.sens = Logic.sensitivity(style); x.fireSize = Logic.fireButtonPercent(style);
            x.dnd = mode == 2; x.brightness = mode == 3 ? 35 : mode == 0 ? -1 : 75; x.volume = -1; // -1 = não mexer
            return x;
        }
        JSONObject json() throws JSONException {
            JSONArray s = new JSONArray();
            for (int v : sens) s.put(v);
            return new JSONObject().put("n", name).put("s", style).put("m", mode).put("b", brightness)
                    .put("v", volume).put("f", fireSize).put("d", dnd).put("x", s)
                    .put("a", avatar).put("c", color).put("p", photo);
        }
        static Profile from(JSONObject o) throws JSONException {
            Profile x = of(o.getString("n"), o.getInt("s"), o.getInt("m"));
            x.brightness = o.getInt("b"); x.volume = o.getInt("v"); x.fireSize = o.getInt("f"); x.dnd = o.getBoolean("d");
            JSONArray s = o.getJSONArray("x");
            for (int i = 0; i < x.sens.length && i < s.length(); i++) x.sens[i] = s.getInt(i);
            x.avatar = o.optInt("a", x.style); x.color = o.optInt("c", x.mode); x.photo = o.optString("p", "");
            return x;
        }
    }

    static List<Profile> profiles(Context c) {
        List<Profile> l = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(p(c).getString("profiles", "[]"));
            for (int i = 0; i < a.length(); i++) l.add(Profile.from(a.getJSONObject(i)));
        } catch (JSONException e) { l.clear(); }
        if (l.isEmpty()) {
            l.add(Profile.of("Meu Perfil de Capa", 0, 0));
            l.add(Profile.of("Meu Perfil Competitivo", 1, 2));
            l.add(Profile.of("Meu Perfil de Desempenho", 2, 1));
            l.add(Profile.of("Meu Perfil Personalizado", 2, 0));
        }
        return l;
    }
    static void save(Context c, List<Profile> l) {
        JSONArray a = new JSONArray();
        try { for (Profile x : l) a.put(x.json()); } catch (JSONException e) { throw new IllegalStateException(e); }
        p(c).edit().putString("profiles", a.toString()).apply();
    }
    /** Perfil do jogo (por nome); cai no primeiro se foi excluído. */
    static Profile forGame(Context c, String pkg) {
        String n = p(c).getString("game_profile_" + pkg, "");
        List<Profile> l = profiles(c);
        for (Profile x : l) if (x.name.equals(n)) return x;
        return l.get(0);
    }
}
