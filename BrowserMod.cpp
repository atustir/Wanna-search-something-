// pl:: di bawah ini sudah dicocokkan ke header asli SDK preloader-android
// (bukan tebakan). Yang belum teruji di perangkat nyata: ButtonBuilder
// (tombol apung) dan ConfigType::Button (preset) - lihat file 'detail'.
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
constexpr const char *kKeyWidth = "width";
constexpr const char *kKeyHeight = "height";
constexpr const char *kKeyPresetSmall = "preset_small";
constexpr const char *kKeyPresetMedium = "preset_medium";
constexpr const char *kKeyPresetLarge = "preset_large";
constexpr const char *kKeyPresetFull = "preset_full";
constexpr const char *kKeyAdblock = "adblock";
constexpr const char *kKeyUrl = "url";
constexpr const char *kKeyToggleKey = "toggle_key";
constexpr const char *kButtonId = "ingame_browser_toggle";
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

  // DexClassLoader needs its own writable "optimized dir" and does not
  // create it - must exist before bridge_initialize() calls into Java.
  std::error_code ec;
  std::filesystem::create_directories(context.dataDir() / "odex", ec);

  bridge_initialize(context.javaVm(), (context.modRootPath() / "classes.dex").string(),
                     (context.dataDir() / "odex").string());

  pl::modmenu::ModuleBuilder builder(kModuleId, "In-Game Browser");
  builder.description("Browser WebView di dalam game. Ukuran jendelanya bisa diatur bebas "
                      "(geser pojok jendela) atau pakai preset di bawah. Ada pemblokir iklan bawaan.")
      .modId(context.id())
      .defaultEnabled(true)
      .onToggle([](std::string_view, bool enabled) {
        if (!enabled) bridge_hide();
      })
      .onKeybind([](std::string_view, std::string_view key, bool isDown) {
        if (key == kKeyToggleKey && isDown) instance().toggleVisible();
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
          bridge_set_adblock_enabled(self.config_.adblockEnabled);
        } else if (key == kKeyUrl) {
          self.config_.url = std::string(value);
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
      .config(kKeyWidth, "Lebar (dp)", pl::modmenu::ConfigType::SliderInt,
              std::to_string(config_.widthDp), "180", "2000")
      .config(kKeyHeight, "Tinggi (dp)", pl::modmenu::ConfigType::SliderInt,
              std::to_string(config_.heightDp), "200", "2000")
      .config(kKeyPresetSmall, "Preset: Kecil", pl::modmenu::ConfigType::Button)
      .config(kKeyPresetMedium, "Preset: Sedang", pl::modmenu::ConfigType::Button)
      .config(kKeyPresetLarge, "Preset: Besar", pl::modmenu::ConfigType::Button)
      .config(kKeyPresetFull, "Preset: Layar penuh", pl::modmenu::ConfigType::Button)
      .config(kKeyAdblock, "Pemblokir iklan", pl::modmenu::ConfigType::Toggle,
              config_.adblockEnabled ? "true" : "false")
      .config(kKeyUrl, "URL awal", pl::modmenu::ConfigType::Text, config_.url)
      .config(kKeyToggleKey, "Toggle Browser (tombol fisik, opsional)",
              pl::modmenu::ConfigType::Keybind, "0");

  if (!builder.registerModule()) {
    context.logger().error("ModMenu registration failed");
  }

  pl::modmenu::ButtonBuilder button(kButtonId, "Browser");
  button.moduleId(kModuleId)
      .modId(context.id())
      .behavior(pl::modmenu::ButtonBehavior::Toggle)
      .defaultVisible(true)
      .onEvent([](std::string_view, pl::modmenu::ButtonEvent event, float) {
        if (event == pl::modmenu::ButtonEvent::StateChanged ||
            event == pl::modmenu::ButtonEvent::Click) {
          instance().toggleVisible();
        }
      });
  if (!button.registerButton()) {
    context.logger().error("floating button registration failed");
  }

  return true;
}

bool BrowserMod::enable(pl::mod::ModContext &) { return true; }

bool BrowserMod::disable(pl::mod::ModContext &) {
  bridge_hide();
  return true;
}

bool BrowserMod::unload(pl::mod::ModContext &) {
  bridge_destroy();
  return true;
}

void BrowserMod::applyPreset(const char *name) {
  std::string n = name;
  if (n == "small")       { config_.widthDp = 220; config_.heightDp = 260; }
  else if (n == "medium") { config_.widthDp = 340; config_.heightDp = 460; }
  else if (n == "large")  { config_.widthDp = 370; config_.heightDp = 760; }
  else if (n == "full")   { config_.widthDp = 390; config_.heightDp = 844; }
  pushBounds();
}

void BrowserMod::toggleVisible() {
  std::lock_guard<std::mutex> lock(mutex_);
  config_.visible = !config_.visible;
  saveConfig();
  if (config_.visible) {
    bridge_show(config_.url, config_.xDp, config_.yDp, config_.widthDp, config_.heightDp, config_.adblockEnabled);
  } else {
    bridge_hide();
  }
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
  // Not re-pushed to Java: the drag that produced this value is already
  // reflected on screen there. ModMenu's width/height sliders may show a
  // stale number until the user touches them again - see file 'detail'.
}

} // namespace browsermod

PL_REGISTER_MOD(browsermod::BrowserMod, browsermod::BrowserMod::instance())
