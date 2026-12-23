package com.pixelaim;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.PixelFormat;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.Image;
import android.media.ImageReader;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.TextView;

import java.nio.ByteBuffer;

public class OverlayService extends Service {
    private MediaProjection projection;
    private VirtualDisplay vdisplay;
    private ImageReader reader;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final AimLogic logic = new AimLogic();
    private TextView status;

    private final ImageReader.OnImageAvailableListener listener = ir -> {
        Image img = null;
        try {
            img = ir.acquireLatestImage();
            if (img == null) return;
            Image.Plane plane = img.getPlanes()[0];
            ByteBuffer buf = plane.getBuffer();
            int w = img.getWidth(), h = img.getHeight();
            int rowStride = plane.getRowStride();
            int pixelStride = plane.getPixelStride();

            float[] t = logic.findCentroid(buf, w, h, rowStride, pixelStride);
            if (t != null) {
                TapService.swipeTo(t[0], t[1], Settings.swipeDuration);
            }
        } finally {
            if (img != null) img.close();
        }
    };

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        int code = intent.getIntExtra("resultCode", -1);
        Intent data = intent.getParcelableExtra("data");
        if (code == -1 || data == null) return START_NOT_STICKY;

        NotificationChannel ch = new NotificationChannel(
                "aim", "PixelAim", NotificationManager.IMPORTANCE_LOW);
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                .createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "aim")
                .setContentTitle("PixelAim")
                .setContentText("Работает")
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .build();
        startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);

        MediaProjectionManager mpm = (MediaProjectionManager)
                getSystemService(MEDIA_PROJECTION_SERVICE);
        projection = mpm.getMediaProjection(code, data);

        DisplayMetrics dm = getResources().getDisplayMetrics();
        int w = dm.widthPixels, h = dm.heightPixels, dpi = dm.densityDpi;

        reader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2);
        reader.setOnImageAvailableListener(listener, handler);

        vdisplay = projection.createVirtualDisplay("aim",
                w, h, dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.getSurface(), null, handler);

        addOverlayWindow();
        return START_STICKY;
    }

    private void addOverlayWindow() {
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        status = new TextView(this);
        status.setText("PixelAim: ON");
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 20; lp.y = 100;
        wm.addView(status, lp);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (vdisplay != null) vdisplay.release();
        if (reader != null) reader.close();
        if (projection != null) projection.stop();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
