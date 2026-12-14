package com.levilauncher.ingamebrowser;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

// Finds the current foreground Activity with no special permission, using the
// standard "ActivityThread.currentApplication()" reflection trick (public,
// widely used by many libraries, not specific to this app or to any other
// mod). Needed because pl/Platform.hpp only exposes clipboard + httpGet, and
// the SDK's own Activity tracking (src/pl/runtime/JavaRuntime.h) is internal,
// not part of the installed include/pl/ headers mods can use.
public final class ActivityTracker {
    private static volatile Activity currentActivity;
    private static volatile boolean initialized = false;

    private ActivityTracker() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> athread = Class.forName("android.app.ActivityThread");
            Object app = athread.getMethod("currentApplication").invoke(null);
            if (!(app instanceof Application)) return;
            ((Application) app).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityResumed(Activity activity) { currentActivity = activity; }
                @Override public void onActivityPaused(Activity activity) {
                    if (currentActivity == activity) currentActivity = null;
                }
                @Override public void onActivityDestroyed(Activity activity) {
                    if (currentActivity == activity) currentActivity = null;
                }
                @Override public void onActivityCreated(Activity activity, Bundle b) {}
                @Override public void onActivityStarted(Activity activity) {}
                @Override public void onActivityStopped(Activity activity) {}
                @Override public void onActivitySaveInstanceState(Activity activity, Bundle b) {}
            });
        } catch (Throwable ignored) {
            // Reflection failed (OEM/Android-version quirk) - overlay stays unavailable
            // until a different Activity-access path is added; nothing else breaks.
        }
    }

    public static Activity getCurrentActivity() { return currentActivity; }
}
