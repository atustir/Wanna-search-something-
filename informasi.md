# informasi - mod "wanna search something?" (In-Game Browser, Levi Launcher)

## Apa ini
Mod browser (WebView) di dalam game untuk Levi Launcher. Implementasi ORIGINAL (bukan turunan ChunkBaseUI). Jendela browser bisa digeser (title bar) dan di-resize bebas (pojok kanan bawah), ada adblock domain. Nama mod: "wanna search something?" (semua teks mod berbahasa Inggris).

## Cara pakai (sisi pemain)
Tombol logo bulat (Chrome putih di latar hitam) muncul di layar saat mod aktif. Tap = buka/tutup browser. Tombol bisa digeser (posisi disimpan). Pengaturan (lebar/tinggi, preset, adblock, URL awal, keybind opsional) ada di menu Levi Mod, modul "wanna search something?".

## Struktur "data proyek" (FLAT, semua di root repo GitHub)
- BrowserMod.hpp/.cpp - kelas mod + ModMenu + config JSON + salin classes.dex jadi read-only lalu load.
- BrowserBridge.hpp/.cpp - JNI native -> Java (API: configure, setEnabled, toggle, hide, setBounds, setAdblock, setUrl, destroy).
- DexLoader.hpp/.cpp - DexClassLoader untuk classes.dex (TIDAK diubah).
- BrowserOverlayManager.java - state + semua operasi UI (selalu lewat main thread), cari Activity dengan retry, buat tombol logo + jendela browser via Activity.addContentView.
- LogoButton.java - tombol logo bulat, tap/geser. BrowserLogo.java - logo PNG (base64) tertanam. logo.png = file logo yang sama.
- BrowserFrameView.java - title bar + WebView + handle resize. ActivityTracker.java - cari Activity aktif.
- AdblockWebViewClient.java / AdblockFilter.java - adblock (tidak diubah).
- xmake.lua, github-workflow-build.yml (taruh di .github/workflows/build.yml), package_levipack.py (manifest: name "wanna search something?", versi 0.2.0).

## Melanjutkan proyek (Claude lain)
1. Baca file "detail" dulu (akar masalah bug, hal yang belum teruji, tips debug).
2. Bug fix: GANTI file lama di "data proyek" dengan versi baru (nama sama), lalu update "detail".
3. Build: user upload semua file ke GitHub (flat), GitHub Actions menghasilkan IngameBrowserMod.levipack. javac mengompilasi semua *.java di root, jadi file Java baru otomatis ikut.
