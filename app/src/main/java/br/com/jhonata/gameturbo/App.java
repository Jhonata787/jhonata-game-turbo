package br.com.jhonata.gameturbo;

import android.app.Application;

/** Registra exceções não tratadas para aparecerem no diagnóstico. */
public class App extends Application {
    @Override public void onCreate() {
        super.onCreate();
        Thread.UncaughtExceptionHandler next = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            StackTraceElement[] s = e.getStackTrace();
            Diag.log(this, "ERRO " + e + (s.length > 0 ? " em " + s[0] : ""));
            if (next != null) next.uncaughtException(t, e);
        });
    }
}
