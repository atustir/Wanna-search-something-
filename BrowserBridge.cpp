#include "BrowserBridge.hpp"
#include "BrowserMod.hpp"
#include "DexLoader.hpp"
#include <android/log.h>

#define TAG "IngameBrowserMod"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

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

// Called from BrowserFrameView via BrowserOverlayManager.nativeOnBoundsChanged
// once a drag (move or resize) ends on the Java side - keeps native config in
// sync with what the user actually dragged to.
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
  env->DeleteLocalRef(cls);
  return rc == JNI_OK;
}

bool ensureDexLoaded(JNIEnv *env) {
  if (gDexLoaded) return true;
  if (gDexPath.empty()) return false;
  gDexLoaded = loadModDex(env, gDexPath, gOdexDir);
  if (!gDexLoaded) {
    LOGE("classes.dex not loaded (path=%s) - browser overlay unavailable", gDexPath.c_str());
    return false;
  }
  if (!registerNativeCallbacks(env)) {
    LOGE("RegisterNatives for nativeOnBoundsChanged failed - drags won't persist");
  }
  return true;
}

} // namespace

void bridge_initialize(JavaVM *vm, const std::string &dexPath, const std::string &odexDir) {
  gVm = vm;
  gDexPath = dexPath;
  gOdexDir = odexDir;
  EnvGuard guard;
  if (guard.env && ensureDexLoaded(guard.env)) {
    jclass tracker = findModClass(guard.env, kTrackerClass);
    if (tracker) {
      jmethodID init = guard.env->GetStaticMethodID(tracker, "init", "()V");
      if (init) guard.env->CallStaticVoidMethod(tracker, init);
      guard.env->DeleteLocalRef(tracker);
    }
  }
}

void bridge_show(const std::string &url, int xDp, int yDp, int widthDp, int heightDp, bool adblockEnabled) {
  EnvGuard guard;
  if (!guard.env || !ensureDexLoaded(guard.env)) return;
  jclass cls = findModClass(guard.env, kManagerClass);
  if (!cls) return;
  jmethodID mid = guard.env->GetStaticMethodID(cls, "show", "(Ljava/lang/String;IIIIZ)V");
  if (mid) {
    jstring jurl = guard.env->NewStringUTF(url.c_str());
    guard.env->CallStaticVoidMethod(cls, mid, jurl, xDp, yDp, widthDp, heightDp, (jboolean)adblockEnabled);
    guard.env->DeleteLocalRef(jurl);
  }
  guard.env->DeleteLocalRef(cls);
}

void bridge_hide() {
  EnvGuard guard;
  if (!guard.env || !ensureDexLoaded(guard.env)) return;
  jclass cls = findModClass(guard.env, kManagerClass);
  if (!cls) return;
  jmethodID mid = guard.env->GetStaticMethodID(cls, "hide", "()V");
  if (mid) guard.env->CallStaticVoidMethod(cls, mid);
  guard.env->DeleteLocalRef(cls);
}

void bridge_destroy() {
  EnvGuard guard;
  if (!guard.env || !ensureDexLoaded(guard.env)) return;
  jclass cls = findModClass(guard.env, kManagerClass);
  if (!cls) return;
  jmethodID mid = guard.env->GetStaticMethodID(cls, "destroy", "()V");
  if (mid) guard.env->CallStaticVoidMethod(cls, mid);
  guard.env->DeleteLocalRef(cls);
}

void bridge_set_bounds(int xDp, int yDp, int widthDp, int heightDp) {
  EnvGuard guard;
  if (!guard.env || !ensureDexLoaded(guard.env)) return;
  jclass cls = findModClass(guard.env, kManagerClass);
  if (!cls) return;
  jmethodID mid = guard.env->GetStaticMethodID(cls, "setBounds", "(IIII)V");
  if (mid) guard.env->CallStaticVoidMethod(cls, mid, xDp, yDp, widthDp, heightDp);
  guard.env->DeleteLocalRef(cls);
}

void bridge_set_adblock_enabled(bool enabled) {
  EnvGuard guard;
  if (!guard.env || !ensureDexLoaded(guard.env)) return;
  jclass cls = findModClass(guard.env, kManagerClass);
  if (!cls) return;
  jmethodID mid = guard.env->GetStaticMethodID(cls, "setAdblockEnabled", "(Z)V");
  if (mid) guard.env->CallStaticVoidMethod(cls, mid, (jboolean)enabled);
  guard.env->DeleteLocalRef(cls);
}

int bridge_get_blocked_count() {
  EnvGuard guard;
  if (!guard.env || !ensureDexLoaded(guard.env)) return 0;
  jclass cls = findModClass(guard.env, kManagerClass);
  if (!cls) return 0;
  int result = 0;
  jmethodID mid = guard.env->GetStaticMethodID(cls, "getBlockedCount", "()I");
  if (mid) result = guard.env->CallStaticIntMethod(cls, mid);
  guard.env->DeleteLocalRef(cls);
  return result;
}

bool bridge_is_showing() {
  EnvGuard guard;
  if (!guard.env || !ensureDexLoaded(guard.env)) return false;
  jclass cls = findModClass(guard.env, kManagerClass);
  if (!cls) return false;
  bool result = false;
  jmethodID mid = guard.env->GetStaticMethodID(cls, "isShowing", "()Z");
  if (mid) result = guard.env->CallStaticBooleanMethod(cls, mid);
  guard.env->DeleteLocalRef(cls);
  return result;
}

} // namespace browsermod
