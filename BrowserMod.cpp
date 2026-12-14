#include "BrowserMod.hpp"
#include "BrowserBridge.hpp"
#include <pl/ModMenu.hpp>
#include <nlohmann/json.hpp>
#include <fstream>
#include <cstdlib>
#include <algorithm>

namespace browsermod {
namespace {
constexpr const char *kModuleId = "ingame_browser";
constexpr const char *kModName = "wanna search something?";
constexpr const char *kKeyWidth = "width";
constexpr const char *kKeyHeight = "height";
constexpr const char *kKeyPresetSmall = "preset_small";
constexpr const char *kKeyPresetMedium = "preset_medium";
constexpr const char *kKeyPresetLarge = "preset_large";
constexpr const char *kKeyPresetFull = "preset_full";
constexpr const char *kKeyAdblock = "adblock";
constexpr const char *kKeyUrl = "url";
constexpr const char *kKeyToggleKey = "toggle_key";
} // namespace

BrowserMod &BrowserMod::instance() {
    static BrowserMod inst;
    return inst;
}

void BrowserMod::saveConfig() {
    if (configPath_.empty()) return;
    try {
        nlohmann::json j;
        j["url"] = config_.url;
        j["xDp"] = config_.xDp;
        j["yDp"] = config_.yDp;
        j["widthDp"] = config_.widthDp;
        j["heightDp"] = config_.heightDp;
        j["adblockEnabled"] = config_.adblockEnabled;
        std::error_code ec;
        std::filesystem::create_directories(configPath_.parent_path(), ec);
        std::ofstream out(configPath_, std::ios::trunc);
        out << j.dump(2);
    } catch (...) {
    }
}

void BrowserMod::loadConfig() {
    if (configPath_.empty()) return;
    try {
        std::ifstream in(configPath_);
        if (!in) return;
        const auto j = nlohmann::json::parse(in);
        if (j.contains("url")) config_.url = j["url"].get<std::string>();
        if (j.contains("xDp")) config_.xDp = j["xDp"].get<int>();
        if (j.contains("yDp")) config_.yDp = j["yDp"].get<int>();
        if (j.contains("widthDp")) config_.widthDp = j["widthDp"].get<int>();
        if (j.contains("heightDp")) config_.heightDp = j["heightDp"].get<int>();
        if (j.contains("adblockEnabled")) config_.adblockEnabled = j["adblockEnabled"].get<bool>();
    } catch (...) {
    }
}

bool BrowserMod::load(pl::mod::ModContext &context) {
    configPath_ = context.configDir() / "config.json";
    loadConfig();

    // Android 14+ rejects a writable dex: load a read-only copy from the data dir.
    namespace fs = std::filesystem;
    const fs::path dataDir = context.dataDir();
    const fs::path dexSrc = context.modRootPath() / "classes.dex";
    const fs::path dexDst = dataDir / "classes.dex";
    std::string dexPath = dexSrc.string();
    std::error_code ec;
    fs::create_directories(dataDir / "odex", ec);
    fs::remove(dexDst, ec);
    ec.clear();
    fs::copy_file(dexSrc, dexDst, ec);
    if (!ec) {
        dexPath = dexDst.string();
        std::error_code permEc;
        fs::permissions(dexDst, fs::perms::owner_read, fs::perm_options::replace, permEc);
    }

    bridge_initialize(context.javaVm(), dexPath, (dataDir / "odex").string());

    pl::modmenu::ModuleBuilder builder(kModuleId, kModName);
    builder.description("In-game web browser. Tap the logo button on screen to open or close it. "
                        "Drag the title bar to move it and the bottom-right corner to resize it.")
        .modId(context.id())
        .defaultEnabled(true)
        .onToggle([](std::string_view, bool enabled) {
            bridge_set_enabled(enabled);
        })
        .onKeybind([](std::string_view, std::string_view key, bool isDown) {
            if (key == kKeyToggleKey && isDown) bridge_toggle();
        })
        .onConfigChanged([](std::string_view, std::string_view key, std::string_view value) {
            auto &self = instance();
            std::lock_guard<std::mutex> lock(self.mutex_);
            if (key == kKeyWidth) {
                self.config_.widthDp = std::atoi(std::string(value).c_str());
                self.pushBounds();
            } else if (key == kKeyHeight) {
                self.config_.heightDp = std::atoi(std::string(value).c_str());
                self.pushBounds();
            } else if (key == kKeyAdblock) {
                self.config_.adblockEnabled = (value == "true" || value == "1");
                bridge_set_adblock(self.config_.adblockEnabled);
            } else if (key == kKeyUrl) {
                self.config_.url = std::string(value);
                bridge_set_url(self.config_.url);
            } else if (key == kKeyPresetSmall) {
                self.applyPreset("small");
            } else if (key == kKeyPresetMedium) {
                self.applyPreset("medium");
            } else if (key == kKeyPresetLarge) {
                self.applyPreset("large");
            } else if (key == kKeyPresetFull) {
                self.applyPreset("full");
            }
            self.saveConfig();
        })
        .config(kKeyWidth, "Width (dp)", pl::modmenu::ConfigType::SliderInt,
                std::to_string(config_.widthDp), "180", "2000")
        .config(kKeyHeight, "Height (dp)", pl::modmenu::ConfigType::SliderInt,
                std::to_string(config_.heightDp), "200", "2000")
        .config(kKeyPresetSmall, "Preset: Small", pl::modmenu::ConfigType::Button)
        .config(kKeyPresetMedium, "Preset: Medium", pl::modmenu::ConfigType::Button)
        .config(kKeyPresetLarge, "Preset: Large", pl::modmenu::ConfigType::Button)
        .config(kKeyPresetFull, "Preset: Full screen", pl::modmenu::ConfigType::Button)
        .config(kKeyAdblock, "Ad blocker", pl::modmenu::ConfigType::Toggle,
                config_.adblockEnabled ? "true" : "false")
        .config(kKeyUrl, "Start URL", pl::modmenu::ConfigType::Text, config_.url)
        .config(kKeyToggleKey, "Toggle browser key (optional)",
                pl::modmenu::ConfigType::Keybind, "0");

    if (!builder.registerModule()) {
        context.logger().error("ModMenu registration failed");
    }

    bridge_configure(config_.url, config_.xDp, config_.yDp, config_.widthDp, config_.heightDp,
                     config_.adblockEnabled);
    bridge_set_enabled(true);
    return true;
}

bool BrowserMod::enable(pl::mod::ModContext &) {
    bridge_set_enabled(true);
    return true;
}

bool BrowserMod::disable(pl::mod::ModContext &) {
    bridge_set_enabled(false);
    return true;
}

bool BrowserMod::unload(pl::mod::ModContext &) {
    bridge_destroy();
    return true;
}

void BrowserMod::applyPreset(const char *name) {
    std::string n = name;
    if (n == "small") { config_.widthDp = 220; config_.heightDp = 260; }
    else if (n == "medium") { config_.widthDp = 340; config_.heightDp = 460; }
    else if (n == "large") { config_.widthDp = 370; config_.heightDp = 760; }
    else if (n == "full") { config_.widthDp = 390; config_.heightDp = 844; }
    pushBounds();
}

void BrowserMod::pushBounds() {
    bridge_set_bounds(config_.xDp, config_.yDp, config_.widthDp, config_.heightDp);
}

void BrowserMod::onUiBoundsChanged(int xDp, int yDp, int widthDp, int heightDp) {
    std::lock_guard<std::mutex> lock(mutex_);
    config_.xDp = std::max(0, xDp);
    config_.yDp = std::max(0, yDp);
    config_.widthDp = widthDp;
    config_.heightDp = heightDp;
    saveConfig();
}

} // namespace browsermod

PL_REGISTER_MOD(browsermod::BrowserMod, browsermod::BrowserMod::instance())
