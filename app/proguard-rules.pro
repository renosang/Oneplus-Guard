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

# Keep LuckyTool-Reborn hooks, YukiHookAPI, KavaRef, CorePatch, AIDL & tiles (GNU GPL-3.0)
-keep class com.luckyzyx.luckytool.hook.** { *; }
-keep class com.luckyzyx.luckytool.service.** { *; }
-keep class com.luckyzyx.luckytool.receiver.** { *; }
-keep class com.luckyzyx.luckytool.data.** { *; }
-keep class com.luckyzyx.luckytool.utils.** { *; }
-keep class com.luckyzyx.luckytool.ui.service.** { *; }
-keep class com.luckyzyx.luckytool.I** { *; }
-keep class org.lsposed.corepatch.** { *; }
-keep class com.highcapable.yukihookapi.** { *; }
-keep class com.highcapable.kavaref.** { *; }
-keep class com.highcapable.betterandroid.** { *; }
-keep class org.luckypray.dexkit.** { *; }
-keepattributes *Annotation*,Signature

# Suppress R8 missing-class warnings for compileOnly hidden-api-stub & system classes
-dontwarn com.oplus.**
-dontwarn com.android.internal.**
-dontwarn android.**
-dontwarn com.highcapable.**
-dontwarn com.drake.**
-dontwarn com.hjq.**
-dontwarn com.canhub.**
-dontwarn kotlinx.serialization.**
