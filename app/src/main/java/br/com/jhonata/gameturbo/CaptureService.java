package br.com.jhonata.gameturbo;

import android.app.*;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.widget.Toast;
import java.io.OutputStream;

public class CaptureService extends Service {
    static boolean recording;
    private final Handler h = new Handler(Looper.getMainLooper());
    private MediaProjection projection;
    private VirtualDisplay display;
    private MediaRecorder recorder;
    private ImageReader reader;
    private ParcelFileDescriptor file;
    private Uri uri;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i == null || "stop".equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        NotificationManager n = getSystemService(NotificationManager.class);
        n.createNotificationChannel(new NotificationChannel("capture", "Captura", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 2, new Intent(this, CaptureService.class).setAction("stop"), PendingIntent.FLAG_IMMUTABLE);
        startForeground(2, new Notification.Builder(this, "capture").setSmallIcon(R.drawable.ic_fg).setContentTitle("Capturando a tela")
                .addAction(new Notification.Action.Builder(null, "Parar", stop).build()).build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        if (projection != null) return START_NOT_STICKY;
        try {
            projection = getSystemService(MediaProjectionManager.class).getMediaProjection(i.getIntExtra("code", 0), i.getParcelableExtra("data"));
            projection.registerCallback(new MediaProjection.Callback() { @Override public void onStop() { stopSelf(); } }, h);
            DisplayMetrics m = new DisplayMetrics();
            getSystemService(DisplayManager.class).getDisplay(0).getRealMetrics(m);
            if ("record".equals(i.getAction())) record(m); else shot(m);
        } catch (Exception e) {
            toast("Falha na captura: " + e.getMessage());
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    private Uri create(Uri collection, String name, String mime, String dir) {
        ContentValues v = new ContentValues();
        v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        v.put(MediaStore.MediaColumns.MIME_TYPE, mime);
        v.put(MediaStore.MediaColumns.RELATIVE_PATH, dir);
        Uri u = getContentResolver().insert(collection, v);
        if (u == null) throw new IllegalStateException("MediaStore recusou o arquivo");
        return u;
    }

    private void record(DisplayMetrics m) throws Exception {
        int w = Math.min(1280, m.widthPixels) & ~15;
        int hh = (int) ((long) w * m.heightPixels / m.widthPixels) & ~15;
        uri = create(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, "jgt_" + System.currentTimeMillis() + ".mp4", "video/mp4", "Movies/JhonataTurbo");
        file = getContentResolver().openFileDescriptor(uri, "rw");
        recorder = Build.VERSION.SDK_INT >= 31 ? new MediaRecorder(this) : new MediaRecorder();
        recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
        recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
        recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
        recorder.setVideoSize(w, hh);
        recorder.setVideoFrameRate(30);
        recorder.setVideoEncodingBitRate(8_000_000);
        recorder.setOutputFile(file.getFileDescriptor());
        recorder.prepare();
        display = projection.createVirtualDisplay("jgt", w, hh, m.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, recorder.getSurface(), null, h);
        recorder.start();
        recording = true;
        toast("Gravando (sem áudio)");
    }

    private void shot(DisplayMetrics m) {
        int w = m.widthPixels, hh = m.heightPixels;
        if (OverlayService.instance != null) OverlayService.instance.hide(true);
        reader = ImageReader.newInstance(w, hh, PixelFormat.RGBA_8888, 2);
        display = projection.createVirtualDisplay("jgt", w, hh, m.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.getSurface(), null, h);
        h.postDelayed(() -> {
            try (Image img = reader.acquireLatestImage()) {
                if (img == null) throw new IllegalStateException("nenhum quadro");
                Image.Plane p = img.getPlanes()[0];
                Bitmap full = Bitmap.createBitmap(p.getRowStride() / p.getPixelStride(), hh, Bitmap.Config.ARGB_8888);
                full.copyPixelsFromBuffer(p.getBuffer());
                Uri u = create(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "jgt_" + System.currentTimeMillis() + ".png", "image/png", "Pictures/JhonataTurbo");
                try (OutputStream o = getContentResolver().openOutputStream(u)) {
                    Bitmap.createBitmap(full, 0, 0, w, hh).compress(Bitmap.CompressFormat.PNG, 100, o);
                }
                toast("Captura salva em Pictures/JhonataTurbo");
            } catch (Exception e) { toast("Falha na captura: " + e.getMessage()); }
            stopSelf();
        }, 900);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    @Override public void onDestroy() {
        h.removeCallbacksAndMessages(null);
        if (recorder != null) {
            try { if (recording) { recorder.stop(); toast("Vídeo salvo em Movies/JhonataTurbo"); } }
            catch (RuntimeException e) { getContentResolver().delete(uri, null, null); }
            recorder.release();
        }
        recording = false;
        if (display != null) display.release();
        if (reader != null) reader.close();
        if (projection != null) { MediaProjection p = projection; projection = null; p.stop(); }
        try { if (file != null) file.close(); } catch (java.io.IOException ignored) {}
        if (OverlayService.instance != null) OverlayService.instance.hide(false);
        super.onDestroy();
    }
}
