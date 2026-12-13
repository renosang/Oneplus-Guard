package com.oneplusguard.app

import android.app.Application
import com.topjohnwu.superuser.Shell
import shop.terramoor.github.io.settings.ColorLyricBridge

class OneplusGuardApp : Application() {
    override fun onCreate() {
        super.onCreate()
        if (Application.getProcessName() == "$packageName:superlyric") return
        Shell.enableVerboseLogging = BuildConfig.DEBUG
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(30)
        )
        ColorLyricBridge.install(this)
    }
}
