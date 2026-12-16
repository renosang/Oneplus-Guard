package shop.terramoor.github.io

import android.util.Log
import com.luckyzyx.luckytool.hook.LuckyToolLibXposedEntry
import io.github.andrealtb.coloroslyrics.provider.universal.UniversalModuleEntry
import io.github.libxposed.api.XposedModule
import io.github.libxposed.api.XposedModuleInterface.HotReloadedParam
import io.github.libxposed.api.XposedModuleInterface.HotReloadingParam
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageLoadedParam
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam
import io.github.libxposed.api.XposedModuleInterface.SystemServerStartingParam
import shop.terramoor.github.io.lyrics.provider.HleProviderModule
import shop.terramoor.github.io.systemui.TerraMoorModule

/**
 * The single Java entry in `java_init.list`. LSPosed only hot reloads a module that declares
 * exactly one entry class, so this one hosts all parts (Fluid Cloud Lyrics + LuckyTool-Reborn)
 * and forwards every callback to them cleanly.
 */
class ColorLyricModule : XposedModule() {
    private val capsule = TerraMoorModule()
    private val builtin = UniversalModuleEntry()
    private val players = HleProviderModule()
    private val luckyTool = LuckyToolLibXposedEntry()
    private val parts = listOf(capsule, builtin, players, luckyTool)
    private var systemServer = false

    init {
        // The parts reach the framework through this entry, exactly as if LSPosed had attached them.
        parts.forEach { it.attachFramework(this) {} }
    }

    override fun onModuleLoaded(param: ModuleLoadedParam) = forEach("onModuleLoaded") { it.onModuleLoaded(param) }

    override fun onPackageLoaded(param: PackageLoadedParam) = forEach("onPackageLoaded") { it.onPackageLoaded(param) }

    override fun onPackageReady(param: PackageReadyParam) = forEach("onPackageReady") { it.onPackageReady(param) }

    override fun onSystemServerStarting(param: SystemServerStartingParam) {
        systemServer = true
        forEach("onSystemServerStarting") { it.onSystemServerStarting(param) }
    }

    override fun onHotReloading(param: HotReloadingParam): Boolean {
        if (!systemServer) return false
        val builtinOk = runCatching { builtin.onHotReloading(param) }.getOrDefault(false)
        val luckyOk = runCatching { luckyTool.onHotReloading(param) }.getOrDefault(false)
        return builtinOk && luckyOk
    }

    override fun onHotReloaded(param: HotReloadedParam) {
        systemServer = true
        forEach("onModuleLoaded") { if (it !== builtin && it !== luckyTool) it.onModuleLoaded(param) }
        runCatching { builtin.onHotReloaded(param) }
            .onFailure { log(Log.ERROR, TAG, "onHotReloaded failed in UniversalModuleEntry", it) }
        runCatching { luckyTool.onHotReloaded(param) }
            .onFailure { log(Log.ERROR, TAG, "onHotReloaded failed in LuckyToolLibXposedEntry", it) }
    }

    /** Runs each part separately, so one failing part can't keep the others from loading. */
    private inline fun forEach(callback: String, action: (XposedModule) -> Unit) {
        parts.forEach { part ->
            try {
                action(part)
            } catch (failure: Throwable) {
                log(Log.ERROR, TAG, "$callback failed in ${part.javaClass.simpleName}", failure)
            }
        }
    }

    private companion object {
        const val TAG = "Color lyric"
    }
}
