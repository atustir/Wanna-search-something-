-- Mirrors the proven xmake.lua from the Freecam mod project (same preloader
-- package, same deps). Only the native .so is built here; classes.dex is
-- compiled separately by the workflow (javac + d8), then both are packaged
-- together by package_levipack.py. Works with all *.cpp/*.java in the repo
-- root (flat upload from a phone) same as Freecam.

add_rules("mode.debug", "mode.release")
set_policy("package.requires_lock", true)

package("preloader")
    set_homepage("https://github.com/LiteLDev/preloader-android")
    set_description("Preloader Android")
    add_urls("https://github.com/LiteLDev/preloader-android.git")
    add_versions("main", "main")
    add_deps("cmake")
    on_install("android", function (package)
        import("package.tools.cmake").install(package)
    end)
package_end()

add_requires("preloader")
add_requires("nlohmann_json v3.11.3")
add_requires("fmt", "glm", "entt")

target("IngameBrowserMod")
    set_kind("shared")
    set_languages("c++20")
    set_strip("all")
    add_files("*.cpp")
    add_includedirs(".")
    add_packages("preloader", "nlohmann_json", "fmt", "glm", "entt")

    if is_plat("android") then
        add_cxflags("-fPIC", "-fno-rtti", {force = true})
        add_links("android", "log")
    end
