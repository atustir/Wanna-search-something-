#pragma once
#include <jni.h>
#include <string>

namespace browsermod {

void bridge_initialize(JavaVM *vm, const std::string &dexPath, const std::string &odexDir);
void bridge_configure(const std::string &url, int xDp, int yDp, int widthDp, int heightDp, bool adblockEnabled);
void bridge_set_enabled(bool enabled);
void bridge_toggle();
void bridge_hide();
void bridge_destroy();
void bridge_set_bounds(int xDp, int yDp, int widthDp, int heightDp);
void bridge_set_adblock(bool enabled);
void bridge_set_url(const std::string &url);

} // namespace browsermod
