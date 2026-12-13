# Keep libsu classes
-keep class com.topjohnwu.superuser.** { *; }

# Keep Protobuf lite generated classes for payload.bin parsing
-keep class chromeos_update_engine.** { *; }
-keep class * extends com.google.protobuf.GeneratedMessageLite { *; }

# Keep OTA query & extractor models
-keep class com.oneplusguard.app.ota.** { *; }
-keep class com.oneplusguard.app.data.** { *; }

# Keep Android SystemProperties reflection
-keep class android.os.SystemProperties { *; }

# Keep LSPosed API 102 module entry points, providers, receivers & Fluid Cloud Lyrics hooks
-keep class shop.terramoor.github.io.ColorLyricModule { *; }
-keep class shop.terramoor.github.io.systemui.** { *; }
-keep class shop.terramoor.github.io.lyrics.** { *; }
-keep class shop.terramoor.github.io.diagnostics.** { *; }
-keep class shop.terramoor.github.io.settings.** { *; }
-keep class io.github.libxposed.** { *; }
-keep class io.github.andrealtb.coloroslyrics.** { *; }
-keep class io.github.proify.lyricon.** { *; }
-keep class com.juren233.hyperlyricsenhanced.** { *; }
-keep class com.hchen.superlyricapi.** { *; }
-dontwarn io.github.libxposed.**
-dontwarn org.luckypray.dexkit.**
-dontwarn android.os.ServiceManager
