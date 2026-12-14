# Java UI (WebView/overlay) dari mod native Levi Launcher

- Mod preload-native hanya memuat satu .so lewat dlopen. Untuk kelas Java sendiri: bundel classes.dex di .levipack (javac -classpath android.jar *.java -> d8), muat via DexClassLoader dari native memakai JavaVM dari ModContext::javaVm().
- Android 14+: classes.dex tidak boleh writable. Salin ke dataDir lalu chmod 0444 (fs::permissions owner_read) sebelum DexClassLoader.
- Activity game: JANGAN hanya pakai ActivityLifecycleCallbacks (mod dimuat setelah Activity resumed, callback tidak pernah jalan). Pindai ActivityThread.currentActivityThread().mActivities (field activity/paused) + fallback com.mojang.minecraftpe.MainActivity.mInstance; coba ulang berkala.
- Overlay tanpa izin SYSTEM_ALERT_WINDOW: Activity.addContentView(view, FrameLayout.LayoutParams); semua operasi View lewat Handler(Looper.getMainLooper()).
- Jangan menahan mutex native saat Java bisa memanggil balik dari UI thread (risiko deadlock); panggilan native->Java sebaiknya hanya post.
- HUD button resmi: pl::modmenu::ButtonBuilder punya .pngIcon/.webpIcon/.svgIcon/.sizeScale (dokumentasi LeviLaunchroid examples/full-cpp-mod); signature belum diverifikasi.
- Logo kecil bisa ditanam sebagai base64 PNG di kelas Java (tanpa mengubah packaging).
