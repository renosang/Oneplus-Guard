plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.protobuf")
}

android {
    namespace = "com.oneplusguard.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.oneplusguard.app"
        minSdk = 31
        targetSdk = 35
        versionCode = 4
        versionName = "1.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    signingConfigs {
        create("release") {
            val keystoreFile = rootProject.file("release.keystore")
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "oneplusguard"
                keyAlias = "oneplusguard"
                keyPassword = System.getenv("KEY_PASSWORD") ?: "oneplusguard"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = if (rootProject.file("release.keystore").exists()) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
                "hle-provider-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        aidl = true
        compose = true
        buildConfig = true
    }

    androidResources {
        noCompress += "ttf"
        additionalParameters += listOf("--allow-reserved-package-id", "--package-id", "0x64")
    }

    packaging {
        dex {
            useLegacyPackaging = true
        }
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "META-INF/versions/9/OSGI-INF/MANIFEST.MF"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        freeCompilerArgs.add("-Xcontext-parameters")
    }
}

// Sync root changelogs/*.md into APK assets/changelogs/ for offline in-app Changelog viewing.
val syncChangelogsToAssets by tasks.registering(Sync::class) {
    from(rootProject.file("changelogs")) {
        include("*.md")
        into("changelogs")
    }
    into(layout.buildDirectory.dir("generated/changelogAssets"))
}

android.sourceSets.getByName("main").assets.srcDir(syncChangelogsToAssets)

// libxposed 102.0.0 & lyricon 0.1.70 declare minCompileSdk=36/37 in AAR metadata,
// though all runtime hooks work on compileSdk=35 (API 35) with reflection for newer APIs.
tasks.configureEach {
    if (name == "checkDebugAarMetadata" || name == "checkReleaseAarMetadata") {
        enabled = false
    }
}

protobuf {
    protoc {
        artifact = "com.google.protobuf:protoc:3.25.5"
    }
    generateProtoTasks {
        all().forEach { task ->
            task.builtins {
                register("java") {
                    option("lite")
                }
            }
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.github.topjohnwu.libsu:core:6.0.0")
    implementation("com.github.topjohnwu.libsu:service:6.0.0")
    implementation("com.github.topjohnwu.libsu:io:6.0.0")

    // OTA Query & Payload Partition Extraction (selectively ported from OTA-Pulse)
    implementation("com.squareup.okhttp3:okhttp:5.3.2")
    implementation("com.squareup.okhttp3:okhttp-brotli:5.3.2")
    implementation("com.google.protobuf:protobuf-javalite:3.25.5")
    implementation("org.apache.commons:commons-compress:1.27.1")
    implementation("org.tukaani:xz:1.10")
    implementation("org.brotli:dec:0.1.2")

    // Fluid Cloud Lyrics + LuckyTool-Reborn (ColorOS / OxygenOS LSPosed API 102 Module)
    compileOnly(project(":hidden-api-stub"))
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation("io.github.libxposed:service:102.0.0")

    implementation(platform("com.highcapable.yukihookapi:yukihook-bom:1.5.0"))
    implementation("com.highcapable.yukihookapi:yukihook-core")
    implementation("com.highcapable.yukihookapi:yukihook-runtime-libxposed")
    implementation("com.highcapable.yukihookapi:yukihook-extension-kavaref")

    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.10.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-protobuf:1.10.0")
    implementation("org.luckypray:dexkit:2.3.0")
    implementation("org.lsposed.hiddenapibypass:hiddenapibypass:6.2")
    implementation("com.highcapable.kavaref:kavaref-core:1.1.1")
    implementation("com.highcapable.kavaref:kavaref-android:1.1.1")
    implementation("com.highcapable.kavaref:kavaref-extension:1.1.1")
    implementation("com.highcapable.betterandroid:ui-component:1.1.6")
    implementation("com.highcapable.betterandroid:ui-extension:1.1.6")
    implementation("com.highcapable.betterandroid:system-extension:1.1.6")
    implementation("me.zhanghai.android.appiconloader:appiconloader-iconloaderlib:1.5.0")
    implementation("com.github.liangjingkanji:Net:3.7.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("com.vanniktech:android-image-cropper:4.7.0")
    implementation("com.github.getActivity:DeviceCompat:2.6")
    implementation("com.github.getActivity:XXPermissions:28.3")

    implementation("io.github.proify.lyricon.lyric:model:0.1.70")
    implementation("io.github.proify.lyricon:subscriber:0.1.70")
    implementation("io.github.proify.lyricon:provider:0.1.70")
    implementation("com.github.HChenX:SuperLyricApi:4.0")

    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

