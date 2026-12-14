#pragma once
#include <jni.h>
#include <string>

namespace browsermod {

// Call once from BrowserMod::load(). vm = context.javaVm() (the preloader
// hands every mod a JavaVM via ModContext - confirmed in pl/Mod.hpp, so no
// JNI_OnLoad/JNI_GetCreatedJavaVMs guessing needed). dexPath/odexDir load our
// Java classes - see DexLoader.hpp for why that's needed at all.
void bridge_initialize(JavaVM *vm, const std::string &dexPath, const std::string &odexDir);

void bridge_show(const std::string &url, int xDp, int yDp, int widthDp, int heightDp, bool adblockEnabled);
void bridge_hide();
void bridge_destroy();
void bridge_set_bounds(int xDp, int yDp, int widthDp, int heightDp);
void bridge_set_adblock_enabled(bool enabled);
int  bridge_get_blocked_count();
bool bridge_is_showing();

} // namespace browsermod
