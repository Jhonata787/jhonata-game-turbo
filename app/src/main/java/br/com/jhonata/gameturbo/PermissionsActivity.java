package br.com.jhonata.gameturbo;

import android.app.NotificationManager;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.LinearLayout;

public class PermissionsActivity extends Ui.Screen {
    String title() { return "PERMISSÕES"; }
    @Override String subtitle() { return "Toque em um item para conceder ou revisar"; }

    private void item(String name, String why, boolean ok, Runnable ask) {
        Ui.item(body, ok ? R.drawable.ic_check : R.drawable.ic_shield, name, (ok ? "Concedida · " : "Pendente · ") + why,
                ok ? Ui.GREEN : Ui.AMBER, ask);
    }
    private void open(String action, boolean pkg) {
        Intent i = new Intent(action);
        if (pkg) i.setData(Uri.parse("package:" + getPackageName()));
        startActivity(i);
    }
    void build() {
        item("Sobrepor outros apps", "Obrigatória para o painel.", Settings.canDrawOverlays(this),
                () -> open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, true));
        item("Bateria sem restrição", "Evita que o sistema mate o painel. Procure este app e escolha Sem restrições.",
                getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName()),
                () -> open(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, false));
        if (Build.VERSION.SDK_INT >= 33)
            item("Notificações", "Aviso fixo com abrir e encerrar.",
                    checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0,
                    () -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1));
        item("Acesso de uso", "Recolhe o painel quando você sai do jogo.", OverlayService.usageGranted(this),
                () -> open(Settings.ACTION_USAGE_ACCESS_SETTINGS, false));
        item("Não perturbe", "Silencia interrupções na partida.", getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted(),
                () -> open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, false));
        item("Modificar configurações", "Controle de brilho.", Settings.System.canWrite(this),
                () -> open(Settings.ACTION_MANAGE_WRITE_SETTINGS, true));
        Ui.item(body, R.drawable.ic_gear, "Informações do app", "Em Xiaomi, Samsung e outros: libere início automático e segundo plano",
                Ui.accent(this), () -> open(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, true));

        Ui.section(body, "Registro do painel");
        LinearLayout c = Ui.card(body);
        String log = Diag.read(this);
        c.addView(Ui.text(this, log.isEmpty() ? "Nenhum evento ainda." : log, 11, Ui.MUTED));
        c.addView(Ui.button(this, "COPIAR REGISTRO", 0, false, () -> {
            getSystemService(android.content.ClipboardManager.class)
                    .setPrimaryClip(android.content.ClipData.newPlainText("registro", Diag.read(this)));
            toast("Copiado");
        }), Ui.full(this, 10, 0));
    }
}
