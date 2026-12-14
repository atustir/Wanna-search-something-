#pragma once
#include <pl/Mod.hpp>
#include <string>
#include <mutex>
#include <filesystem>

namespace browsermod {

struct BrowserConfig {
    std::string url = "about:blank";
    int xDp = 20;
    int yDp = 80;
    int widthDp = 340;
    int heightDp = 460;
    bool adblockEnabled = true;
};

class BrowserMod {
public:
    static BrowserMod &instance();

    bool load(pl::mod::ModContext &context);
    bool enable(pl::mod::ModContext &context);
    bool disable(pl::mod::ModContext &context);
    bool unload(pl::mod::ModContext &context);

    void onUiBoundsChanged(int xDp, int yDp, int widthDp, int heightDp);

private:
    void applyPreset(const char *name);
    void pushBounds();
    void saveConfig();
    void loadConfig();

    std::mutex mutex_;
    BrowserConfig config_;
    std::filesystem::path configPath_;
};

} // namespace browsermod
