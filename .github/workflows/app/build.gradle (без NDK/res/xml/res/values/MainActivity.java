package com.pixelaim;

import android.app.Activity;
import android.content.Intent;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int REQ_OVERLAY = 100;
    private static final int REQ_PROJ = 101;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);

        Button b1 = new Button(this);
        b1.setText("1. Разрешить overlay");
        b1.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivityForResult(new Intent(
                        android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())), REQ_OVERLAY);
            } else Toast.makeText(this, "Overlay уже разрешён", Toast.LENGTH_SHORT).show();
        });

        Button b2 = new Button(this);
        b2.setText("2. Включить Accessibility");
        b2.setOnClickListener(v -> startActivity(new Intent(
                android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button b3 = new Button(this);
        b3.setText("3. Запустить PixelAim");
        b3.setOnClickListener(v -> {
            MediaProjectionManager mpm = (MediaProjectionManager)
                    getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_PROJ);
        });

        ll.addView(b1); ll.addView(b2); ll.addView(b3);
        setContentView(ll);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PROJ && res == RESULT_OK && data != null) {
            Intent i = new Intent(this, OverlayService.class);
            i.putExtra("resultCode", res);
            i.putExtra("data", data);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                startForegroundService(i);
            else startService(i);
        }
    }
}
