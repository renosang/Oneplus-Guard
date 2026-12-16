package com.luckyzyx.luckytool.hook

import com.highcapable.yukihookapi.hook.xposed.YukiHookXposedModule
import com.highcapable.yukihookapi.runtime.libxposed.entry.LibXposed102Entry

/**
 * LibXposed API 102 entry adapter that hosts LuckyTool-Reborn's [MainHook]
 * inside OnePlus Guard's single `java_init.list` entry (`ColorLyricModule`).
 */
class LuckyToolLibXposedEntry : LibXposed102Entry() {
    override fun createHookEntry(): YukiHookXposedModule = MainHook()
}
