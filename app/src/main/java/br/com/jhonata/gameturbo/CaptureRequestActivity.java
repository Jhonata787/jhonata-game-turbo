package br.com.jhonata.gameturbo;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.os.Bundle;

/** Diálogo de consentimento do sistema; o Android exige a cada sessão. */
public class CaptureRequestActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (b == null) startActivityForResult(getSystemService(MediaProjectionManager.class).createScreenCaptureIntent(), 1);
    }
    @Override protected void onActivityResult(int req, int res, Intent data) {
        if (res == RESULT_OK && data != null)
            startForegroundService(new Intent(this, CaptureService.class).setAction(getIntent().getStringExtra("what"))
                    .putExtra("code", res).putExtra("data", data));
        finish();
    }
}
