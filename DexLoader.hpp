#pragma once
#include <jni.h>
#include <string>

// Checked against the real SDK (preloader-android): ModInfo/ModContext carry
// no Java/dex entry at all, and NativeModLifecycle.cpp loads mods with a
// plain dlopen-style handle (acquireModHandle), not via a Java ClassLoader.
// So a mod's own Java classes (our WebView wrapper, adblock WebViewClient,
// Activity tracker) don't exist in the host app and can't be reached with a
// plain FindClass. This loads them from a classes.dex bundled in the
// .levipack using dalvik.system.DexClassLoader - the standard public Android
// mechanism for loading extra code at runtime, not anything preloader- or
// ChunkBaseUI-specific. Unverified on-device - see file 'detail'.
namespace browsermod {

bool loadModDex(JNIEnv *env, const std::string &dexFilePath, const std::string &optimizedDir);

// Resolves a class by its dotted name (e.g. "com.levilauncher.ingamebrowser.BrowserOverlayManager")
// through the loaded mod ClassLoader. loadModDex must have succeeded first. Returns a local
// ref (caller deletes it) or nullptr.
jclass findModClass(JNIEnv *env, const char *dottedName);

} // namespace browsermod
