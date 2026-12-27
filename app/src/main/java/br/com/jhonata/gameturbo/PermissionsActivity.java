package br.com.jhonata.gameturbo;

import android.app.NotificationManager;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.widget.LinearLayout;

public class PermissionsActivity extends Ui.Screen {
    String title() { return "PERMISSÕES"; }
    private void item(String name, String why, boolean ok, Runnable ask) {
        LinearLayout c = Ui.card(body);
        c.addView(Ui.text(this, (ok ? "✔ " : "✖ ") + name, 17, ok ? Color.GREEN : Color.WHITE));
        c.addView(Ui.text(this, why, 13, Color.LTGRAY));
        c.addView(Ui.button(this, ok ? "Revisar" : "Conceder", ask));
    }
    private void open(String action, boolean pkg) {
        Intent i = new Intent(action);
        if (pkg) i.setData(Uri.parse("package:" + getPackageName()));
        startActivity(i);
    }
    void build() {
        item("Sobrepor outros apps", "Obrigatória para o painel flutuante.", Settings.canDrawOverlays(this),
                () -> open(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, true));
        item("Acesso de uso", "Só para saber quando você saiu do jogo e fechar o painel.", OverlayService.usageGranted(this),
                () -> open(Settings.ACTION_USAGE_ACCESS_SETTINGS, false));
        item("Não perturbe", "Silencia interrupções durante a partida.", getSystemService(NotificationManager.class).isNotificationPolicyAccessGranted(),
                () -> open(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, false));
        item("Modificar configurações", "Controle de brilho.", Settings.System.canWrite(this),
                () -> open(Settings.ACTION_MANAGE_WRITE_SETTINGS, true));
        if (Build.VERSION.SDK_INT >= 33)
            item("Notificações", "Aviso com botão para encerrar o painel.",
                    checkSelfPermission("android.permission.POST_NOTIFICATIONS") == 0,
                    () -> requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1));
    }
}
