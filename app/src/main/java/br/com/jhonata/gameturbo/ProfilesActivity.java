package br.com.jhonata.gameturbo;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.*;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Map;

public class ProfilesActivity extends Ui.Screen {
    private static final int[] AVATARS = {R.drawable.ic_bolt, R.drawable.ic_target, R.drawable.ic_game, R.drawable.ic_user, R.drawable.ic_crosshair};
    private static final String[] AVATAR_NAMES = {"Raio", "Alvo", "Controle", "Jogador", "Mira"};
    private String photoFor;
    String title() { return "PERFIS"; }
    @Override String subtitle() { return "Ajustes aplicados ao iniciar cada jogo"; }

    void build() {
        List<Store.Profile> l = Store.profiles(this);
        for (Store.Profile x : l) {
            LinearLayout c = Ui.card(body);
            LinearLayout r = Ui.row(this);
            ImageView av;
            Bitmap b = x.photo.isEmpty() ? null : BitmapFactory.decodeFile(new File(getFilesDir(), x.photo).getPath());
            if (b != null) {
                av = new ImageView(this);
                av.setImageBitmap(b);
                av.setScaleType(ImageView.ScaleType.CENTER_CROP);
                av.setBackground(Ui.box(this, Ui.CARD_HI, 0, 24));
                av.setClipToOutline(true);
            } else av = Ui.badge(this, AVATARS[Logic.clamp(x.avatar, 0, AVATARS.length - 1)], Ui.accentAt(x.color), 48);
            r.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
            LinearLayout t = Ui.column(this);
            t.setPadding(Ui.dp(this, 12), 0, 0, 0);
            t.addView(Ui.bold(this, x.name, 15, Ui.TEXT));
            t.addView(Ui.text(this, Logic.STYLES[Logic.clamp(x.style, 0, 2)] + " · " + Logic.MODES[Logic.clamp(x.mode, 0, 3)], 11, Ui.MUTED));
            t.addView(Ui.text(this, "Brilho " + pct(x.brightness) + " · Volume " + pct(x.volume) + (x.dnd ? " · Não perturbe" : ""), 11, Ui.MUTED));
            r.addView(t, Ui.weight());
            c.addView(r);
            Ui.grid(c, 3,
                    Ui.button(this, "Editar", R.drawable.ic_gear, false, () -> edit(l, x)),
                    Ui.button(this, "Copiar", R.drawable.ic_plus, false, () -> {
                        try {
                            Store.Profile y = Store.Profile.from(x.json());
                            y.name = unique(l, x.name);
                            l.add(y); Store.save(this, l); redraw();
                        } catch (org.json.JSONException e) { toast(e.getMessage()); }
                    }),
                    Ui.button(this, "Excluir", R.drawable.ic_close, false, () -> {
                        if (l.size() == 1) { toast("Mantenha ao menos um perfil"); return; }
                        new AlertDialog.Builder(this).setMessage("Excluir " + x.name + "?").setNegativeButton("Não", null)
                                .setPositiveButton("Excluir", (d, w) -> { l.remove(x); Store.save(this, l); redraw(); }).show();
                    }));
        }
        body.addView(Ui.button(this, "NOVO PERFIL", R.drawable.ic_plus, true, () -> {
            l.add(Store.Profile.of(unique(l, "Perfil"), 2, 0));
            Store.save(this, l); redraw();
        }), Ui.full(this, 8, 0));
    }

    private static String pct(int v) { return v < 0 ? "atual" : v + "%"; }

    private String unique(List<Store.Profile> l, String base) {
        for (int i = 2; ; i++) {
            String n = base + " " + i;
            if (l.stream().noneMatch(p -> p.name.equals(n))) return n;
        }
    }

    /** Renomear não pode soltar o vínculo dos jogos, que é feito pelo nome. */
    private void rename(String from, String to) {
        for (Map.Entry<String, ?> e : Store.p(this).getAll().entrySet())
            if (e.getKey().startsWith("game_profile_") && from.equals(e.getValue()))
                Store.p(this).edit().putString(e.getKey(), to).apply();
    }

    private void edit(List<Store.Profile> l, Store.Profile x) {
        LinearLayout c = Ui.column(this);
        int d = Ui.dp(this, 16); c.setPadding(d, d, d, d);
        EditText name = new EditText(this);
        name.setText(x.name);
        c.addView(name);
        choice(c, "Avatar", AVATAR_NAMES, x.avatar, v -> { x.avatar = v; x.photo = ""; });
        choice(c, "Cor", Ui.THEMES, x.color, v -> x.color = v);
        choice(c, "Estilo de capa", Logic.STYLES, x.style, v -> x.style = v);
        choice(c, "Modo", Logic.MODES, x.mode, v -> x.mode = v);
        Ui.slider(c, "Brilho % (-1 não mexe)", -1, 100, x.brightness, v -> x.brightness = v);
        Ui.slider(c, "Volume % (-1 não mexe)", -1, 100, x.volume, v -> x.volume = v);
        c.addView(Ui.toggle(this, "Não perturbe", x.dnd, v -> x.dnd = v));
        for (int i = 0; i < x.sens.length; i++) { int k = i; Ui.slider(c, Logic.SENS_NAMES[i], 0, Logic.SENS_MAX, x.sens[i], v -> x.sens[k] = v); }
        Ui.slider(c, "Botão de tiro %", 20, 100, x.fireSize, v -> x.fireSize = v);
        ScrollView sv = new ScrollView(this);
        sv.addView(c);
        String old = x.name;
        Runnable save = () -> {
            String n = name.getText().toString().trim();
            if (!n.isEmpty() && l.stream().noneMatch(p -> p != x && p.name.equals(n))) x.name = n;
            if (!old.equals(x.name)) rename(old, x.name);
            Store.save(this, l);
        };
        new AlertDialog.Builder(this).setView(sv).setNegativeButton("Cancelar", (a, b) -> redraw())
                .setNeutralButton("Salvar e escolher foto", (a, b) -> {
                    save.run();
                    photoFor = x.name;
                    startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE), 7);
                })
                .setPositiveButton("Salvar", (a, b) -> { save.run(); redraw(); }).show();
    }

    private void choice(LinearLayout c, String label, String[] options, int value, java.util.function.IntConsumer r) {
        c.addView(Ui.text(this, label, 12, Ui.MUTED));
        Spinner s = new Spinner(this);
        s.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, options));
        int start = Logic.clamp(value, 0, options.length - 1);
        s.setSelection(start);
        s.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            int last = start;
            public void onItemSelected(AdapterView<?> p, android.view.View v, int pos, long id) { if (pos != last) { last = pos; r.accept(pos); } }
            public void onNothingSelected(AdapterView<?> p) {}
        });
        c.addView(s);
    }

    @Override protected void onSaveInstanceState(android.os.Bundle b) { super.onSaveInstanceState(b); b.putString("photoFor", photoFor); }
    @Override protected void onRestoreInstanceState(android.os.Bundle b) { super.onRestoreInstanceState(b); photoFor = b.getString("photoFor"); }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (req != 7 || res != RESULT_OK || data == null || photoFor == null) return;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            try (InputStream in = getContentResolver().openInputStream(data.getData())) { BitmapFactory.decodeStream(in, null, o); }
            o.inSampleSize = Math.max(1, Math.max(o.outWidth, o.outHeight) / 256);
            o.inJustDecodeBounds = false;
            Bitmap b;
            try (InputStream in = getContentResolver().openInputStream(data.getData())) { b = BitmapFactory.decodeStream(in, null, o); }
            if (b == null) throw new IOException("imagem inválida");
            String file = "avatar_" + System.currentTimeMillis() + ".png";
            try (OutputStream out = new FileOutputStream(new File(getFilesDir(), file))) { b.compress(Bitmap.CompressFormat.PNG, 100, out); }
            List<Store.Profile> l = Store.profiles(this);
            for (Store.Profile x : l) if (x.name.equals(photoFor)) x.photo = file;
            Store.save(this, l);
            redraw();
        } catch (IOException | RuntimeException e) { toast("Não consegui usar a foto: " + e.getMessage()); }
    }
}
