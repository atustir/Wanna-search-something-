package com.levilauncher.ingamebrowser;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

// Static facade called from native (JNI) via BrowserBridge.cpp. Attaches the
// browser into the current Activity's own content view (Activity.addContentView),
// NOT a system overlay window - so no SYSTEM_ALERT_WINDOW permission is needed.
public final class BrowserOverlayManager {
    private static BrowserFrameView frame;
    private static Activity attachedTo;

    private BrowserOverlayManager() {}

    // Bound at runtime by BrowserBridge.cpp via JNI RegisterNatives (this
    // class is loaded through DexClassLoader, not System.loadLibrary, so the
    // usual Java_pkg_Class_method naming convention doesn't apply - see
    // DexLoader.cpp / registerNativeCallbacks).
    private static native void nativeOnBoundsChanged(int xDp, int yDp, int widthDp, int heightDp);

    public static synchronized void show(String url, int xDp, int yDp, int widthDp, int heightDp, boolean adblockEnabled) {
        Activity activity = ActivityTracker.getCurrentActivity();
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            ensureAttached(activity);
            if (frame == null) return;
            frame.setAdblockEnabled(adblockEnabled);
            frame.setBoundsDp(xDp, yDp, widthDp, heightDp);
            frame.loadUrl(url);
            frame.setVisibility(View.VISIBLE);
        });
    }

    public static synchronized void hide() {
        if (frame != null) frame.post(() -> frame.setVisibility(View.GONE));
    }

    public static synchronized void destroy() {
        if (frame != null && attachedTo != null) {
            Activity activity = attachedTo;
            BrowserFrameView toRemove = frame;
            frame = null;
            attachedTo = null;
            activity.runOnUiThread(toRemove::detachFromParent);
        }
    }

    public static synchronized void setBounds(int xDp, int yDp, int widthDp, int heightDp) {
        if (frame != null) frame.post(() -> frame.setBoundsDp(xDp, yDp, widthDp, heightDp));
    }

    public static synchronized void setAdblockEnabled(boolean enabled) {
        if (frame != null) frame.post(() -> frame.setAdblockEnabled(enabled));
    }

    public static synchronized int getBlockedCount() {
        return frame != null ? frame.getBlockedCount() : 0;
    }

    public static synchronized boolean isShowing() {
        return frame != null && frame.getVisibility() == View.VISIBLE;
    }

    // Must run on the UI thread.
    private static void ensureAttached(Activity activity) {
        if (frame != null && attachedTo == activity) return;
        if (frame != null && attachedTo != null) {
            frame.detachFromParent();
        }
        frame = new BrowserFrameView(activity);
        frame.setOnBoundsCommittedListener((x, y, w, h) -> nativeOnBoundsChanged(x, y, w, h));
        attachedTo = activity;
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(0, 0);
        lp.gravity = Gravity.TOP | Gravity.START;
        activity.addContentView(frame, lp);
    }
}
