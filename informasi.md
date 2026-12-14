# informasi — In-Game Browser Mod (Levi Launcher)

## Apa ini
Mod WebView browser di dalam game untuk Levi Launcher. Mirip konsep
"ChunkBaseUI" (browser + adblock + floating button) tapi ini implementasi
ORIGINAL dari nol, BUKAN porting/turunan dari source ChunkBaseUI pihak ketiga
(lihat /areas/chunkbase-ui-mod.md di memori Claude — source itu berlisensi
No-Derivatives, porting-nya masih dihentikan menunggu konfirmasi izin). Fitur
pembeda: ukuran jendela browser bisa disesuaikan bebas (drag-resize dari
pojok, bukan cuma preset tetap).

## Status saat ini (revisi ke-3)
- API `pl::` sudah diverifikasi ke header asli (bukan tebakan) dengan
  meng-clone `github.com/atustir/Freecam` (repo mod user sendiri) dan
  `github.com/LiteLDev/preloader-android` (SDK resmi).
- Drag geser (pindah jendela) dan drag pojok (resize) sekarang melapor balik
  ke native lewat `nativeOnBoundsChanged` (JNI `RegisterNatives`), jadi
  posisi/ukuran hasil drag tersimpan ke `config.json` dan tidak ditimpa lagi
  oleh ModMenu.
- Jendela browser juga sudah dibatasi (clamp) supaya tidak bisa digeser
  sampai keluar layar sepenuhnya.
- 5 mockup UI sudah dibuat sebagai Design artifact di claude.ai (lihat
  histori percakapan proyek ini untuk link-nya).
- BELUM PERNAH dikompilasi/diuji di perangkat nyata — lihat file "detail"
  untuk daftar bagian yang paling perlu diperhatikan saat uji coba pertama.

## Temuan arsitektur penting: mod ini butuh classes.dex sendiri
Mod native lain di proyek ini (Freecam, dll.) cuma mengirim satu file `.so` —
tidak ada kelas Java/Kotlin sendiri, karena mod dimuat lewat `dlopen` biasa
(`acquireModHandle`), BUKAN lewat ClassLoader Java, dan manifest cuma
menunjuk satu native library. Itu cukup untuk Freecam karena dia tidak butuh
UI Android. Mod browser ini beda: dia wajib punya kelas Java sendiri (WebView
wrapper, subclass `WebViewClient` untuk adblock, pelacak Activity) karena
kelas itu tidak ada di aplikasi Levi Launcher/Minecraft, dan SDK resmi
(`pl::`) tidak punya cara untuk mod mengirim kode Java sendiri. Solusinya
pakai `dalvik.system.DexClassLoader` (API Android publik standar) untuk
memuat `classes.dex` yang dibundel di dalam `.levipack` sendiri.

## Struktur file (semua FLAT di repo root, sama seperti Freecam)
- `BrowserMod.hpp/.cpp` — kelas mod, ModMenu (slider lebar/tinggi, 4 tombol
  preset, toggle adblock, field URL, keybind opsional), tombol apung buat
  toggle tampil/sembunyi, config JSON manual, `onUiBoundsChanged()` buat
  terima laporan balik dari drag di sisi Java.
- `BrowserBridge.hpp/.cpp` — JNI native→Java (show/hide/setBounds/dst.) dan
  Java→native (`RegisterNatives` buat `nativeOnBoundsChanged`).
- `DexLoader.hpp/.cpp` — muat `classes.dex` via `DexClassLoader`.
- `ActivityTracker.java` — cari Activity aktif via reflection.
- `BrowserOverlayManager.java` — facade dipanggil dari native, pakai
  `Activity.addContentView()` (tanpa izin `SYSTEM_ALERT_WINDOW`).
- `BrowserFrameView.java` — title bar (geser pindah) + WebView + handle
  resize pojok; sekarang juga melapor balik ke native saat drag selesai
  (`ACTION_UP`/`ACTION_CANCEL`) dan membatasi posisi ke area parent.
- `AdblockWebViewClient.java` / `AdblockFilter.java` — daftar domain iklan
  publik + `shouldInterceptRequest`.
- `xmake.lua` — build native .so, sama persis polanya dengan Freecam.
- `package_levipack.py` — bikin manifest.json + bundel `.so` + `classes.dex`
  jadi satu `.levipack`.
- `.github/workflows/build.yml` — CI: build native, compile Java→`classes.dex`
  (javac + d8), lalu packaging. Sudah di path yang benar di zip ini.

## Cara pakai zip ini
1. Push semua isi zip ini (flat, termasuk folder `.github/`) ke repo GitHub
   baru, sama seperti repo Freecam.
2. GitHub Actions otomatis build dan hasilkan `IngameBrowserMod.levipack`
   sebagai artifact — download dari tab Actions.
3. Install `.levipack` itu di Levi Launcher, lalu test di perangkat.
4. Kalau ada error/bug: catat, lalu update file "detail" di folder "Claude"
   Google Drive (proyek "Levi Launcher - InGame Browser Mod") dan ganti file
   yang salah di "data proyek" dengan versi yang sudah diperbaiki.
