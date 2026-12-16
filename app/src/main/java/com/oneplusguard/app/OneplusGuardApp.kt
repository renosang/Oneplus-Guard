package com.oneplusguard.app

import android.app.Application
import com.highcapable.yukihookapi.hook.xposed.application.ModuleApplication
import com.luckyzyx.luckytool.hook.MainHook
import com.luckyzyx.luckytool.ui.service.XposedServiceBridge
import com.topjohnwu.superuser.Shell
import shop.terramoor.github.io.settings.ColorLyricBridge

class OneplusGuardApp : ModuleApplication() {
    override fun onCreate() {
        super.onCreate()
        if (Application.getProcessName() == "$packageName:superlyric") return
        runCatching { MainHook().onInit() }
        Shell.enableVerboseLogging = BuildConfig.DEBUG
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(30)
        )
        XposedServiceBridge.init()
        ColorLyricBridge.install(this)
    }
}
