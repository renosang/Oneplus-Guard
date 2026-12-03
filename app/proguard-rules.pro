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
