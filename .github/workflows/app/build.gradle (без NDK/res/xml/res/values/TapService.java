package com.pixelaim;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.util.DisplayMetrics;
import android.view.accessibility.AccessibilityEvent;

public class TapService extends AccessibilityService {
    private static TapService instance;

    @Override public void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
    }

    public static void swipeTo(float tx, float ty, long dur) {
        if (instance == null) return;
        DisplayMetrics dm = instance.getResources().getDisplayMetrics();
        float sx = dm.widthPixels / 2f, sy = dm.heightPixels / 2f;
        Path p = new Path();
        p.moveTo(sx, sy);
        p.lineTo(tx, ty);
        GestureDescription.StrokeDescription st =
                new GestureDescription.StrokeDescription(p, 0, dur);
        instance.dispatchGesture(
                new GestureDescription.Builder().addStroke(st).build(), null, null);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}
}
