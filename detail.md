# detail - mod "wanna search something?" (temuan, bug, hal belum teruji)

## Bug laporan user (14 Des 2026) dan perbaikan - SEMUA BELUM DIUJI DI PERANGKAT
1. UI browser tidak muncul di game. Akar masalah paling mungkin: ActivityTracker lama hanya mengandalkan ActivityLifecycleCallbacks. Mod dimuat SETELAH Activity game sudah resumed, jadi callback tidak pernah jalan dan currentActivity selalu null (overlay diam-diam tidak pernah dibuat). Fix: ActivityTracker.get() sekarang juga memindai ActivityThread.mActivities (refleksi, ambil yang paused=false) lalu fallback ke com.mojang.minecraftpe.MainActivity.mInstance; BrowserOverlayManager mencoba ulang tiap 500 ms sampai 60 detik. Penyebab tambahan yang ditangani: (a) Android 14+ menolak classes.dex yang writable -> BrowserMod.cpp menyalin ke dataDir dan chmod read-only sebelum DexClassLoader; (b) deadlock potensial mutex native saat Java memanggil balik -> semua pemanggilan Java kini hanya mem-post ke main thread (tidak menunggu).
2. Tombol toggle lama (ButtonBuilder HUD, teks "Browser") dihapus. Diganti LogoButton (Java, bulat, bisa digeser, posisi disimpan di SharedPreferences "wanna_search_something" key bx/by dalam dp).
3. Semua teks jadi Inggris (ModMenu, title bar, manifest). Komentar kode diminimalkan.
4. Nama mod "wanna search something?" (ModuleBuilder, manifest name, title bar). Id modul "ingame_browser", nama target xmake/.so (IngameBrowserMod) sengaja TIDAK diubah.
5. Logo: ikon Chrome monokrom putih penuh di latar hitam. Dibuat dengan PIL (lingkaran putih, 3 sekat hitam menyinggung cincin tengah, cincin hitam, pusat putih), 128 px palet 8 warna, ditanam base64 di BrowserLogo.java (tanpa ubah packaging). Tombol = logo yang sama dipotong bulat.

## Yang masih belum teruji / risiko
- Refleksi hidden API (ActivityThread.mActivities) bisa diblokir di sebagian ROM; fallback MainActivity.mInstance dan lifecycle callback tetap ada. Kalau overlay masih tidak muncul: cek logcat tag "IngameBrowserMod" (dex gagal dimuat / class tidak ditemukan) dan "WannaSearch" (sync gagal). Kalau Activity tidak ketemu, jalur lain: pakai pl API (belum ada yang mengekspos Activity di header publik, per catatan sebelumnya).
- Folder Drive sebelumnya TIDAK punya BrowserOverlayManager.java dan file detail (hanya ada di repo GitHub user); sekarang sudah lengkap di sini. Samakan repo GitHub dengan folder ini.
- onToggle ModMenu mungkin tidak dipanggil saat startup; tombol logo selalu tampil saat load meski modul pernah dimatikan.
- Slider lebar/tinggi di ModMenu bisa menampilkan angka usang setelah jendela digeser/di-resize.
- Tidak ada address bar: URL hanya lewat "Start URL" (default about:blank; URL baru dimuat saat jendela dibuka berikutnya). Keyboard WebView di dalam game belum diuji.
- ConfigType::Button (preset) dan ConfigType::Keybind kompilasi OK tapi perilaku runtime belum dikonfirmasi.
- ButtonBuilder punya .pngIcon(...)/.webpIcon(...)/.svgIcon(...)/.sizeScale(...) per dokumentasi resmi LeviLaunchroid, tapi tanda tangan persisnya belum diverifikasi; jadi tombol dibuat sendiri lewat Java.

## Catatan teknis
- API JNI Java (semua public static di BrowserOverlayManager): configure(String,IIIIZ), setEnabled(Z), toggle(), hide(), destroy(), setBounds(IIII), setAdblockEnabled(Z), setUrl(String). Native balik: nativeOnBoundsChanged(IIII) (RegisterNatives).
- Config native: config.json di configDir (url, xDp, yDp, widthDp, heightDp, adblockEnabled).
- Konektor Drive: read_file_content meng-escape file teks (\#, \_) dan meruntuhkan indentasi; untuk kode asli pakai download_file_content.
- Sandbox Claude tidak punya javac/NDK dan tanpa jaringan: kode hanya dicek keseimbangan tanda kurung, BELUM dikompilasi.

## Update log
- 11-13 Des 2026: versi awal 0.1.0 dibuat (Claude sebelumnya), diuji user: UI tidak muncul.
- 14 Des 2026: v0.2.0 - 5 perubahan di atas + perbaikan ActivityTracker. Menunggu build + uji user.
