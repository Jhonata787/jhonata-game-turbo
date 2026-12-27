package br.com.jhonata.gameturbo;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.*;

final class Device {
    /** Temperatura da BATERIA em °C (única leitura pública); NaN se ausente. */
    static float temperature(Context c) {
        Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int t = i == null ? Integer.MIN_VALUE : i.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Integer.MIN_VALUE);
        return t == Integer.MIN_VALUE ? Float.NaN : t / 10f;
    }
    static ActivityManager.MemoryInfo memory(Context c) {
        ActivityManager.MemoryInfo m = new ActivityManager.MemoryInfo();
        c.getSystemService(ActivityManager.class).getMemoryInfo(m);
        return m;
    }
    static String ram(Context c) {
        ActivityManager.MemoryInfo m = memory(c);
        return String.format("RAM %.1f / %.1f GB", (m.totalMem - m.availMem) / 1e9, m.totalMem / 1e9);
    }
    static int ramPercent(Context c) {
        ActivityManager.MemoryInfo m = memory(c);
        return (int) (100 * (m.totalMem - m.availMem) / Math.max(1, m.totalMem));
    }
    static String summary(Context c) {
        float hz = c.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(0).getRefreshRate();
        return Build.MODEL + "  ·  Android " + Build.VERSION.RELEASE + "  ·  " + Math.round(hz) + " Hz";
    }
    static String thermal(Context c) {
        String[] n = {"normal", "leve", "moderado", "severo", "crítico", "emergência", "desligamento"};
        int s = c.getSystemService(PowerManager.class).getCurrentThermalStatus();
        return "Estado térmico: " + (s >= 0 && s < n.length ? n[s] : "desconhecido");
    }
    static String diagnostics(Context c) {
        ActivityManager.MemoryInfo m = memory(c);
        StatFs f = new StatFs(Environment.getDataDirectory().getPath());
        float hz = c.getSystemService(android.hardware.display.DisplayManager.class).getDisplay(0).getRefreshRate();
        float t = temperature(c);
        StringBuilder s = new StringBuilder();
        s.append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append("\nAndroid ").append(Build.VERSION.RELEASE)
         .append("\nNúcleos: ").append(Runtime.getRuntime().availableProcessors())
         .append("\nTela: ").append(Math.round(hz)).append(" Hz\n").append(ram(c))
         .append(String.format("\nLivre em disco: %.1f GB", f.getAvailableBytes() / 1e9))
         .append(String.format("\nBateria: %.1f °C\n", t)).append(thermal(c))
         .append("\nMemória deste app: ").append(Debug.getPss() / 1024).append(" MB");
        s.append("\n\nRecomendações:\n• ").append(Logic.heat(t));
        if (m.lowMemory) s.append("\n• Memória baixa: feche apps pelos recentes");
        if (f.getAvailableBytes() < 3e9) s.append("\n• Pouco espaço: libere pelo menos 3 GB");
        if (c.getSystemService(PowerManager.class).isPowerSaveMode()) s.append("\n• Desligue a economia de bateria para jogar");
        return s.toString();
    }
}
