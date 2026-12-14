package com.levilauncher.ingamebrowser;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;

public final class BrowserOverlayManager {
    private static final String TAG = "WannaSearch";
    private static final String PREFS = "wanna_search_something";
    private static final int BUTTON_DP = 48;
    private static final int RETRY_MS = 500;
    private static final Handler UI = new Handler(Looper.getMainLooper());

    private static Activity host;
    private static BrowserFrameView frame;
    private static LogoButton button;
    private static String url = "about:blank";
    private static int xDp = 20, yDp = 80, wDp = 340, hDp = 460;
    private static boolean adblock = true;
    private static boolean enabled = false;
    private static boolean frameOpen = false;
    private static boolean urlDirty = false;
    private static int gen = 0;

    private static native void nativeOnBoundsChanged(int x, int y, int w, int h);

    private BrowserOverlayManager() {}

    public static void configure(final String u, final int x, final int y, final int w, final int h, final boolean ab) {
        UI.post(() -> {
            url = u; xDp = x; yDp = y; wDp = w; hDp = h; adblock = ab;
            if (frame != null) {
                frame.setAdblockEnabled(ab);
                frame.setBoundsDp(x, y, w, h);
            }
        });
    }

    public static void setEnabled(final boolean on) {
        UI.post(() -> {
            enabled = on;
            if (!on) frameOpen = false;
            gen++;
            sync(0);
        });
    }

    public static void toggle() {
        UI.post(() -> {
            if (!enabled) {
                Log.w(TAG, "toggle() ignored: module not enabled yet");
                return;
            }
            frameOpen = !frameOpen;
            gen++;
            sync(0);
        });
    }

    public static void hide() {
        UI.post(() -> {
            frameOpen = false;
            gen++;
            sync(0);
        });
    }

    public static void setBounds(final int x, final int y, final int w, final int h) {
        UI.post(() -> {
            xDp = x; yDp = y; wDp = w; hDp = h;
            if (frame != null) frame.setBoundsDp(x, y, w, h);
        });
    }

    public static void setAdblockEnabled(final boolean ab) {
        UI.post(() -> {
            adblock = ab;
            if (frame != null) frame.setAdblockEnabled(ab);
        });
    }

    public static void setUrl(final String u) {
        UI.post(() -> {
            url = u;
            urlDirty = true;
        });
    }

    public static void destroy() {
        UI.post(() -> {
            enabled = false;
            frameOpen = false;
            gen++;
            release();
        });
    }

    // Retries forever (every RETRY_MS) as long as the module stays enabled and
    // no newer sync() call has superseded this one (gen check) - no hard try
    // cap, and an exception here reschedules instead of giving up for good,
    // so a transient failure (Activity not ready, addContentView too early)
    // self-heals instead of leaving the overlay stuck missing.
    private static void sync(final int tries) {
        try {
            if (!enabled) {
                if (frame != null) frame.setShown(false);
                if (button != null) button.setVisibility(View.GONE);
                return;
            }
            Activity a = ActivityTracker.get();
            if (a == null) {
                if (tries == 0 || tries % 10 == 0) {
                    Log.w(TAG, "sync: no Activity yet (try " + tries + "), retrying every " + RETRY_MS + "ms");
                }
                retry(tries);
                return;
            }
            if (a != host) {
                release();
                host = a;
            }
            if (button == null) createButton(a);
            button.setVisibility(View.VISIBLE);
            if (frameOpen) {
                if (frame == null) createFrame(a);
                if (urlDirty) {
                    frame.loadUrl(normalize(url));
                    urlDirty = false;
                }
                frame.setShown(true);
                frame.bringToFront();
            } else if (frame != null) {
                frame.setShown(false);
            }
            button.bringToFront();
        } catch (Throwable t) {
            Log.e(TAG, "sync failed (try " + tries + "), retrying", t);
            retry(tries);
        }
    }

    private static void retry(final int tries) {
        final int g = gen;
        UI.postDelayed(() -> {
            if (g == gen) sync(tries + 1);
        }, RETRY_MS);
    }

    private static void createButton(Activity a) {
        DisplayMetrics m = a.getResources().getDisplayMetrics();
        float d = m.density;
        final SharedPreferences sp = a.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int maxX = Math.max(0, Math.round(m.widthPixels / d) - BUTTON_DP);
        int maxY = Math.max(0, Math.round(m.heightPixels / d) - BUTTON_DP);
        int bx = Math.max(0, Math.min(sp.getInt("bx", 12), maxX));
        int by = Math.max(0, Math.min(sp.getInt("by", 140), maxY));
        button = new LogoButton(a, new LogoButton.Listener() {
            @Override public void onTap() {
                frameOpen = !frameOpen;
                gen++;
                sync(0);
            }
            @Override public void onMoved(int x, int y) {
                sp.edit().putInt("bx", x).putInt("by", y).apply();
            }
        });
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.round(BUTTON_DP * d), Math.round(BUTTON_DP * d));
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.leftMargin = Math.round(bx * d);
        lp.topMargin = Math.round(by * d);
        a.addContentView(button, lp);
        Log.i(TAG, "logo button added to " + a.getClass().getName());
    }

    private static void createFrame(Activity a) {
        frame = new BrowserFrameView(a);
        frame.setOnBoundsCommittedListener((x, y, w, h) -> {
            xDp = x; yDp = y; wDp = w; hDp = h;
            try {
                nativeOnBoundsChanged(x, y, w, h);
            } catch (Throwable ignored) {
            }
        });
        frame.setAdblockEnabled(adblock);
        a.addContentView(frame, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        frame.setBoundsDp(xDp, yDp, wDp, hDp);
        frame.loadUrl(normalize(url));
        urlDirty = false;
    }

    private static void release() {
        if (frame != null) {
            frame.detachFromParent();
            frame.destroyWebView();
            frame = null;
        }
        if (button != null) {
            ViewParent p = button.getParent();
            if (p instanceof ViewGroup) ((ViewGroup) p).removeView(button);
            button = null;
        }
        host = null;
    }

    private static String normalize(String u) {
        if (u == null) return "about:blank";
        String s = u.trim();
        if (s.isEmpty()) return "about:blank";
        if (s.contains("://") || s.startsWith("about:")) return s;
        return "https://".concat(s);
    }
}
