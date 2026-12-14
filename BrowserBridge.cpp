#include "BrowserBridge.hpp"
#include "BrowserMod.hpp"
#include "DexLoader.hpp"
#include <android/log.h>

#define TAG "IngameBrowserMod"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

namespace browsermod {
namespace {

JavaVM *gVm = nullptr;
std::string gDexPath;
std::string gOdexDir;
bool gDexLoaded = false;
const char *kManagerClass = "com.levilauncher.ingamebrowser.BrowserOverlayManager";
const char *kTrackerClass = "com.levilauncher.ingamebrowser.ActivityTracker";

struct EnvGuard {
    JNIEnv *env = nullptr;
    bool didAttach = false;
    EnvGuard() {
        if (!gVm) return;
        jint rc = gVm->GetEnv((void **)&env, JNI_VERSION_1_6);
        if (rc == JNI_EDETACHED) {
            if (gVm->AttachCurrentThread(&env, nullptr) == 0) didAttach = true;
            else env = nullptr;
        } else if (rc != JNI_OK) {
            env = nullptr;
        }
    }
    ~EnvGuard() {
        if (didAttach && gVm) gVm->DetachCurrentThread();
    }
};

void JNICALL nativeOnBoundsChanged(JNIEnv *, jclass, jint x, jint y, jint w, jint h) {
    BrowserMod::instance().onUiBoundsChanged(x, y, w, h);
}

bool registerNativeCallbacks(JNIEnv *env) {
    jclass cls = findModClass(env, kManagerClass);
    if (!cls) return false;
    JNINativeMethod methods[] = {
        {(char *)"nativeOnBoundsChanged", (char *)"(IIII)V", (void *)&nativeOnBoundsChanged},
    };
    jint rc = env->RegisterNatives(cls, methods, 1);
    if (env->ExceptionCheck()) env->ExceptionClear();
    env->DeleteLocalRef(cls);
    return rc == JNI_OK;
}

bool ensureDexLoaded(JNIEnv *env) {
    if (gDexLoaded) return true;
    if (gDexPath.empty()) return false;
    gDexLoaded = loadModDex(env, gDexPath, gOdexDir);
    if (!gDexLoaded) {
        LOGE("classes.dex not loaded (path=%s)", gDexPath.c_str());
        return false;
    }
    LOGI("classes.dex loaded OK (path=%s)", gDexPath.c_str());
    if (!registerNativeCallbacks(env)) LOGE("RegisterNatives failed - window moves won't persist");
    return true;
}

template <typename F>
void withManager(F &&fn) {
    EnvGuard guard;
    if (!guard.env || !ensureDexLoaded(guard.env)) return;
    jclass cls = findModClass(guard.env, kManagerClass);
    if (!cls) {
        LOGE("BrowserOverlayManager class not found");
        return;
    }
    fn(guard.env, cls);
    if (guard.env->ExceptionCheck()) {
        guard.env->ExceptionDescribe();
        guard.env->ExceptionClear();
    }
    guard.env->DeleteLocalRef(cls);
}

void callVoid(const char *name) {
    withManager([&](JNIEnv *env, jclass cls) {
        if (jmethodID m = env->GetStaticMethodID(cls, name, "()V")) env->CallStaticVoidMethod(cls, m);
    });
}

void callBool(const char *name, bool value) {
    withManager([&](JNIEnv *env, jclass cls) {
        if (jmethodID m = env->GetStaticMethodID(cls, name, "(Z)V")) env->CallStaticVoidMethod(cls, m, (jboolean)value);
    });
}

} // namespace

void bridge_initialize(JavaVM *vm, const std::string &dexPath, const std::string &odexDir) {
    gVm = vm;
    gDexPath = dexPath;
    gOdexDir = odexDir;
    EnvGuard guard;
    if (!guard.env || !ensureDexLoaded(guard.env)) return;
    jclass tracker = findModClass(guard.env, kTrackerClass);
    if (tracker) {
        if (jmethodID init = guard.env->GetStaticMethodID(tracker, "init", "()V")) guard.env->CallStaticVoidMethod(tracker, init);
        if (guard.env->ExceptionCheck()) guard.env->ExceptionClear();
        guard.env->DeleteLocalRef(tracker);
    } else {
        LOGE("ActivityTracker class not found");
    }
}

void bridge_configure(const std::string &url, int xDp, int yDp, int widthDp, int heightDp, bool adblockEnabled) {
    withManager([&](JNIEnv *env, jclass cls) {
        jmethodID m = env->GetStaticMethodID(cls, "configure", "(Ljava/lang/String;IIIIZ)V");
        if (!m) return;
        jstring jurl = env->NewStringUTF(url.c_str());
        env->CallStaticVoidMethod(cls, m, jurl, xDp, yDp, widthDp, heightDp, (jboolean)adblockEnabled);
        env->DeleteLocalRef(jurl);
    });
}

void bridge_set_url(const std::string &url) {
    withManager([&](JNIEnv *env, jclass cls) {
        jmethodID m = env->GetStaticMethodID(cls, "setUrl", "(Ljava/lang/String;)V");
        if (!m) return;
        jstring jurl = env->NewStringUTF(url.c_str());
        env->CallStaticVoidMethod(cls, m, jurl);
        env->DeleteLocalRef(jurl);
    });
}

void bridge_set_bounds(int xDp, int yDp, int widthDp, int heightDp) {
    withManager([&](JNIEnv *env, jclass cls) {
        if (jmethodID m = env->GetStaticMethodID(cls, "setBounds", "(IIII)V")) env->CallStaticVoidMethod(cls, m, xDp, yDp, widthDp, heightDp);
    });
}

void bridge_set_enabled(bool enabled) { callBool("setEnabled", enabled); }
void bridge_set_adblock(bool enabled) { callBool("setAdblockEnabled", enabled); }
void bridge_toggle() { callVoid("toggle"); }
void bridge_hide() { callVoid("hide"); }
void bridge_destroy() { callVoid("destroy"); }

} // namespace browsermod
