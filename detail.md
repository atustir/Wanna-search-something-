# detail — In-Game Browser Mod

## Sudah diperbaiki sesi ini
- Drag geser/resize sekarang melapor balik ke native (`nativeOnBoundsChanged`
  via `RegisterNatives`, dipanggil dari `BrowserFrameView` saat
  `ACTION_UP`/`ACTION_CANCEL`) — sebelumnya posisi/ukuran hasil drag cuma
  berubah di Java dan akan ketimpa lagi oleh ModMenu.
- Jendela browser dibatasi (clamp) ke ukuran parent saat drag, supaya tidak
  bisa digeser sampai hilang total dari layar.

## Belum teruji di perangkat nyata (prioritas tinggi)
- **`classes.dex` via `DexClassLoader`** — tidak ada mod lain di proyek ini
  yang butuh kelas Java sendiri, jadi tidak ada presedennya. Yang perlu
  dicek di perangkat:
  - Apakah `env->FindClass("dalvik/system/DexClassLoader")` berhasil dari
    thread native yang dipakai Preloader untuk memanggil `load()`.
  - Apakah path `context.modRootPath() / "classes.dex"` itu BENAR — ini masih
    ASUMSI (modRootPath dianggap folder tempat isi `.levipack` diekstrak).
    Kalau salah, log semua field path di `context.info()` saat `load()`.
  - Folder odex (`context.dataDir() / "odex"`) sudah dibuat otomatis di
    `BrowserMod::load()` sebelum `bridge_initialize()` dipanggil.
  - `env->RegisterNatives()` untuk `nativeOnBoundsChanged` juga lewat jalur
    yang sama (`ensureDexLoaded`) — kalau dex-nya gagal dimuat, laporan drag
    juga otomatis tidak akan jalan (sudah ditangani dengan aman, cuma log
    error, tidak crash).
- **`ActivityThread.currentApplication()` reflection** (`ActivityTracker.java`)
  — teknik publik umum, tapi masih hidden API; kemungkinan besar sudah bisa
  dipakai di lingkungan ini (Preloader sendiri sudah hooking berat), tapi
  belum dikonfirmasi langsung.
- **`pl::modmenu::ButtonBuilder`** (tombol apung) dan **`ConfigType::Button`**
  (4 tombol preset) — nama API-nya benar (dari header asli), tapi belum ada
  contoh penggunaan nyata di proyek lain (Freecam tidak pakai keduanya). Yang
  perlu dicek: apakah tombol preset benar-benar memicu `onConfigChanged` saat
  diketuk, dan dengan `value` apa.
- **`.github/workflows/build.yml`**: versi `build-tools;34.0.0` dan
  `platforms;android-34` masih tebakan — cek apakah sdkmanager di runner
  benar-benar punya paket itu.
- **`manifest.json`**: field `"minecraft_versions": ["*"]` masih tebakan.

## Belum dikerjakan (prioritas rendah, boleh ditunda)
- Tidak ada indikator loading/error di WebView (layar kosong saat memuat,
  tidak ada tombol retry kalau gagal load).
- Slider lebar/tinggi di ModMenu bisa menampilkan angka basi (stale) setelah
  drag manual, karena tidak ada API di ModMenu untuk mendorong ulang nilai
  "current" ke tampilan slider (`registerModule()` cuma dipanggil sekali saat
  `load()`). Fungsinya tetap benar (ukuran asli tersimpan), cuma kosmetik.

## Keputusan desain (supaya tidak diulang-ulang Claude lain)
- **Config pakai JSON manual, BUKAN `pl::config::ConfigFile<T>`** — walau
  `pl::config::ConfigFile` ada di header asli, dia butuh
  `<boost/pfr.hpp>`/`<magic_enum/magic_enum.hpp>` ter-include saat compile
  kode MOD, dan belum terbukti paket xmake "preloader" otomatis menyediakan
  header itu (Freecam sendiri tidak pernah pakai `pl/Config.hpp`). JSON
  manual meniru pola Freecam yang sudah terbukti compile.
- **`Activity.addContentView()`, BUKAN `WindowManager` overlay** — supaya
  tidak perlu izin `SYSTEM_ALERT_WINDOW` yang harus di-grant manual oleh
  user. Konsekuensi: browser cuma tampil di dalam window Activity Minecraft
  sendiri (tidak masalah untuk use-case mod ini).

## Catatan lisensi (penting, jangan dihapus)
Mod ini TIDAK memakai kode dari source ChunkBaseUI v1.5.6 milik TheRealBatu
sama sekali — ditulis dari nol, dan bagian paling sulit (muat kelas Java
sendiri) diselesaikan pakai `DexClassLoader` (API Android publik), bukan
dengan membaca ulang source ChunkBaseUI untuk meniru caranya. Jangan salin
apa pun dari `libChunkBaseUI_V1_5_6_Source.zip` ke proyek ini tanpa
konfirmasi izin tertulis dari TheRealBatu. Detail lengkap: memori Claude
`/areas/chunkbase-ui-mod.md`.

Daftar domain iklan di `AdblockFilter.java` adalah daftar publik umum,
bukan dari ChunkBaseUI.

## Kalau menemukan breakthrough/perbaikan baru
Ganti file lama di "data proyek" (Google Drive) dengan versi baru (nama
sama), lalu pindahkan poin yang sudah selesai dari "Belum teruji" ke
"Sudah diperbaiki" dengan catatan singkat. Jangan hapus poin yang masih
relevan untuk sesi berikutnya.
