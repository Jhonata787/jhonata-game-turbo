package br.com.jhonata.gameturbo;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.*;
import android.view.Gravity;
import android.widget.*;

public class SplashActivity extends Activity {
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable next = () -> { startActivity(new Intent(this, MainActivity.class)); finish(); };
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (OverlayService.instance == null && Booster.active(this) && !Store.p(this).getBoolean("panel_on", false))
            Booster.restore(this); // sessão anterior interrompida
        FrameLayout f = new FrameLayout(this);
        f.addView(new Ui.Particles(this));
        LinearLayout c = Ui.column(this);
        c.setGravity(Gravity.CENTER);
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.foto);
        c.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 180), Ui.dp(this, 180)));
        TextView t = Ui.bold(this, "JHÔNATA\nGAME TURBO BOOSTING", 24, Color.WHITE);
        t.setGravity(Gravity.CENTER);
        t.setShadowLayer(24, 0, 0, Ui.accent(this));
        c.addView(t);
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.accent(this)));
        c.addView(bar, new LinearLayout.LayoutParams(Ui.dp(this, 200), -2));
        f.addView(c);
        setContentView(f);
        logo.setScaleX(.3f); logo.setScaleY(.3f);
        logo.animate().scaleX(1).scaleY(1).setDuration(900);
        android.animation.ObjectAnimator.ofInt(bar, "progress", 0, 1000).setDuration(1500).start();
    }
    @Override protected void onStart() { super.onStart(); h.postDelayed(next, 1600); }
    @Override protected void onStop() { h.removeCallbacks(next); super.onStop(); }
}
