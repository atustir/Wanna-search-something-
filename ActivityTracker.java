package com.levilauncher.ingamebrowser;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.util.Log;
import java.lang.reflect.Field;
import java.util.Map;

public final class ActivityTracker {
    private static final String TAG = "WannaSearch";
    private static volatile Activity current;
    private static boolean initialized;

    private ActivityTracker() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;
        try {
            Application app = currentApplication();
            if (app == null) {
                Log.w(TAG, "ActivityTracker.init: currentApplication() is null, lifecycle callback not registered");
                return;
            }
            app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
                @Override public void onActivityResumed(Activity a) { current = a; }
                @Override public void onActivityStarted(Activity a) { if (current == null) current = a; }
                @Override public void onActivityCreated(Activity a, Bundle b) { if (current == null) current = a; }
                @Override public void onActivityDestroyed(Activity a) { if (current == a) current = null; }
                @Override public void onActivityPaused(Activity a) {}
                @Override public void onActivityStopped(Activity a) {}
                @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            });
            Log.i(TAG, "ActivityTracker.init: lifecycle callback registered");
        } catch (Throwable t) {
            Log.w(TAG, "ActivityTracker.init failed", t);
        }
    }

    // The mod loads after the game Activity is already resumed, so the
    // lifecycle callbacks alone may never fire for it: scan for the live
    // Activity too, trying two independent methods so one being blocked
    // (e.g. hidden-API restrictions on some Android builds) doesn't sink
    // Activity discovery entirely.
    public static Activity get() {
        Activity a = current;
        if (usable(a)) return a;
        a = scanActivityThread();
        if (a != null) {
            Log.i(TAG, "Activity found via ActivityThread scan: " + a.getClass().getName());
        } else {
            a = gameInstance();
            if (a != null) Log.i(TAG, "Activity found via MainActivity.mInstance: " + a.getClass().getName());
        }
        if (a != null) current = a;
        return a;
    }

    private static boolean usable(Activity a) {
        return a != null && !a.isFinishing() && !a.isDestroyed();
    }

    private static Application currentApplication() {
        try {
            Object app = Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
            return app instanceof Application ? (Application) app : null;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Activity scanActivityThread() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            Object thread = at.getMethod("currentActivityThread").invoke(null);
            if (thread == null) return null;
            Field f = at.getDeclaredField("mActivities");
            f.setAccessible(true);
            Object map = f.get(thread);
            if (!(map instanceof Map)) return null;
            Activity fallback = null;
            for (Object rec : ((Map<?, ?>) map).values()) {
                Class<?> rc = rec.getClass();
                Field af = rc.getDeclaredField("activity");
                af.setAccessible(true);
                Object act = af.get(rec);
                if (!(act instanceof Activity) || !usable((Activity) act)) continue;
                Field pf = rc.getDeclaredField("paused");
                pf.setAccessible(true);
                if (!pf.getBoolean(rec)) return (Activity) act;
                fallback = (Activity) act;
            }
            return fallback;
        } catch (Throwable t) {
            Log.w(TAG, "ActivityThread scan failed (hidden API may be blocked): " + t);
            return null;
        }
    }

    private static Activity gameInstance() {
        try {
            Application app = currentApplication();
            ClassLoader cl = app != null ? app.getClassLoader() : ActivityTracker.class.getClassLoader();
            Class<?> c = Class.forName("com.mojang.minecraftpe.MainActivity", false, cl);
            Field f = c.getDeclaredField("mInstance");
            f.setAccessible(true);
            Object o = f.get(null);
            return o instanceof Activity && usable((Activity) o) ? (Activity) o : null;
        } catch (Throwable t) {
            Log.w(TAG, "MainActivity.mInstance lookup failed: " + t);
            return null;
        }
    }
}
