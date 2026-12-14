#include "DexLoader.hpp"

namespace browsermod {
namespace {
jobject gModClassLoader = nullptr; // global ref
}

bool loadModDex(JNIEnv *env, const std::string &dexFilePath, const std::string &optimizedDir) {
  if (gModClassLoader) return true;

  jclass dexLoaderClass = env->FindClass("dalvik/system/DexClassLoader");
  if (!dexLoaderClass) { env->ExceptionClear(); return false; }
  jmethodID ctor = env->GetMethodID(dexLoaderClass, "<init>",
      "(Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/ClassLoader;)V");
  if (!ctor) { env->ExceptionClear(); env->DeleteLocalRef(dexLoaderClass); return false; }

  jclass threadClass = env->FindClass("java/lang/Thread");
  jmethodID currentThread = env->GetStaticMethodID(threadClass, "currentThread", "()Ljava/lang/Thread;");
  jobject thread = env->CallStaticObjectMethod(threadClass, currentThread);
  jmethodID getCcl = env->GetMethodID(threadClass, "getContextClassLoader", "()Ljava/lang/ClassLoader;");
  jobject parentLoader = env->CallObjectMethod(thread, getCcl);

  jstring jDexPath = env->NewStringUTF(dexFilePath.c_str());
  jstring jOptDir = env->NewStringUTF(optimizedDir.c_str());

  jobject loader = env->NewObject(dexLoaderClass, ctor, jDexPath, jOptDir, (jstring)nullptr, parentLoader);

  env->DeleteLocalRef(jDexPath);
  env->DeleteLocalRef(jOptDir);
  env->DeleteLocalRef(thread);
  env->DeleteLocalRef(threadClass);
  env->DeleteLocalRef(dexLoaderClass);

  if (!loader || env->ExceptionCheck()) {
    env->ExceptionClear();
    if (loader) env->DeleteLocalRef(loader);
    return false;
  }
  gModClassLoader = env->NewGlobalRef(loader);
  env->DeleteLocalRef(loader);
  return true;
}

jclass findModClass(JNIEnv *env, const char *dottedName) {
  if (!gModClassLoader) return nullptr;
  jclass loaderClass = env->GetObjectClass(gModClassLoader);
  jmethodID loadClassMethod = env->GetMethodID(loaderClass, "loadClass", "(Ljava/lang/String;)Ljava/lang/Class;");
  jstring jName = env->NewStringUTF(dottedName);
  jobject result = env->CallObjectMethod(gModClassLoader, loadClassMethod, jName);
  env->DeleteLocalRef(jName);
  env->DeleteLocalRef(loaderClass);
  if (!result || env->ExceptionCheck()) {
    env->ExceptionClear();
    if (result) env->DeleteLocalRef(result);
    return nullptr;
  }
  return static_cast<jclass>(result);
}

} // namespace browsermod
