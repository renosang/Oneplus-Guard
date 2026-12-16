package com.luckyzyx.luckytool.hook

import android.annotation.SuppressLint
import com.highcapable.yukihookapi.annotation.xposed.YukiHookLibXposedEntry
import com.highcapable.yukihookapi.hook.factory.configure
import com.highcapable.yukihookapi.hook.factory.encase
import com.highcapable.yukihookapi.hook.xposed.YukiHookXposedModule
import com.luckyzyx.luckytool.hook.hookers.HookAlarmClock
import com.luckyzyx.luckytool.hook.hookers.HookAndroid
import com.luckyzyx.luckytool.hook.hookers.HookAudioEffectCenter
import com.luckyzyx.luckytool.hook.hookers.HookAudioMonitor
import com.luckyzyx.luckytool.hook.hookers.HookBattery
import com.luckyzyx.luckytool.hook.hookers.HookBeaconLink
import com.luckyzyx.luckytool.hook.hookers.HookBrowser
import com.luckyzyx.luckytool.hook.hookers.HookCalendar
import com.luckyzyx.luckytool.hook.hookers.HookCamera
import com.luckyzyx.luckytool.hook.hookers.HookClaw
import com.luckyzyx.luckytool.hook.hookers.HookCloudService
import com.luckyzyx.luckytool.hook.hookers.HookCorePatch
import com.luckyzyx.luckytool.hook.hookers.HookDirectUI
import com.luckyzyx.luckytool.hook.hookers.HookDisableFlagSecure
import com.luckyzyx.luckytool.hook.hookers.HookDisableFlagSecureApp
import com.luckyzyx.luckytool.hook.hookers.HookEngineerMode
import com.luckyzyx.luckytool.hook.hookers.HookExternalStorage
import com.luckyzyx.luckytool.hook.hookers.HookFileManager
import com.luckyzyx.luckytool.hook.hookers.HookGallery
import com.luckyzyx.luckytool.hook.hookers.HookGesture
import com.luckyzyx.luckytool.hook.hookers.HookHealth
import com.luckyzyx.luckytool.hook.hookers.HookKeyguardClock
import com.luckyzyx.luckytool.hook.hookers.HookKeyguardPersonality
import com.luckyzyx.luckytool.hook.hookers.HookLauncher
import com.luckyzyx.luckytool.hook.hookers.HookMarket
import com.luckyzyx.luckytool.hook.hookers.HookMediaController
import com.luckyzyx.luckytool.hook.hookers.HookMetis
import com.luckyzyx.luckytool.hook.hookers.HookMultiApp
import com.luckyzyx.luckytool.hook.hookers.HookNfc
import com.luckyzyx.luckytool.hook.hookers.HookNotificationManager
import com.luckyzyx.luckytool.hook.hookers.HookOShare
import com.luckyzyx.luckytool.hook.hookers.HookOplusCosa
import com.luckyzyx.luckytool.hook.hookers.HookOplusGames
import com.luckyzyx.luckytool.hook.hookers.HookOplusKeyboard
import com.luckyzyx.luckytool.hook.hookers.HookOplusMMS
import com.luckyzyx.luckytool.hook.hookers.HookOplusOta
import com.luckyzyx.luckytool.hook.hookers.HookPackageInstaller
import com.luckyzyx.luckytool.hook.hookers.HookPermissionController
import com.luckyzyx.luckytool.hook.hookers.HookPhone
import com.luckyzyx.luckytool.hook.hookers.HookPhoneManager
import com.luckyzyx.luckytool.hook.hookers.HookPictorial
import com.luckyzyx.luckytool.hook.hookers.HookQuickSearchBox
import com.luckyzyx.luckytool.hook.hookers.HookSafeCenter
import com.luckyzyx.luckytool.hook.hookers.HookScreenshot
import com.luckyzyx.luckytool.hook.hookers.HookSecuritypPermission
import com.luckyzyx.luckytool.hook.hookers.HookSettings
import com.luckyzyx.luckytool.hook.hookers.HookSmartSidebar
import com.luckyzyx.luckytool.hook.hookers.HookSoundRecorder
import com.luckyzyx.luckytool.hook.hookers.HookSpeechAssist
import com.luckyzyx.luckytool.hook.hookers.HookSystemUI
import com.luckyzyx.luckytool.hook.hookers.HookThemeStore
import com.luckyzyx.luckytool.hook.hookers.HookUIEngine
import com.luckyzyx.luckytool.hook.hookers.HookWeather
import com.luckyzyx.luckytool.hook.hookers.HookWirelessSettings
import com.luckyzyx.luckytool.hook.scopes.otherapp.HookADM
import com.luckyzyx.luckytool.hook.scopes.otherapp.HookAlphaBackupPro
import com.luckyzyx.luckytool.hook.scopes.otherapp.HookFakeGpsJoyStick
import com.luckyzyx.luckytool.hook.scopes.otherapp.HookKsWeb
import org.lsposed.lsparanoid.Obfuscate
import java.io.File

@Obfuscate
class MainHook : YukiHookXposedModule {

    override fun onInit() {
        configure {
            logging {
                tag = MainHook.TAG
            }
        }
    }

    companion object {
        const val TAG = "LuckyTool"

        @SuppressLint("SdCardPath")
        fun isMasterEnabled(): Boolean {
            return try {
                File("/sdcard/disable_lt").exists()
            } catch (_: Throwable) {
                false
            }
        }
    }

    override fun onHook() = encase {
        if (isMasterEnabled()) return@encase

        //系统框架
        loadSystem(HookAndroid)
        //核心破解
        loadSystem(HookCorePatch)
        //禁用安全标记（system_server 侧）
        loadSystem(HookDisableFlagSecure)

        //系统界面
        loadApp("com.android.systemui", HookSystemUI, HookDisableFlagSecureApp)

        //经典主题 Clock
        loadApp("com.oplus.keyguard.clock.base", HookKeyguardClock)
        loadApp("com.oplus.keyguard.personality.clocks", HookKeyguardPersonality)

        //通知管理
        loadApp("com.oplus.notificationmanager", HookNotificationManager)

        //时钟
        loadApp("com.coloros.alarmclock", HookAlarmClock)

        //桌面
        loadApp("com.oppo.launcher", HookLauncher)
        loadApp("com.android.launcher", HookLauncher)

        //百变引擎
        loadApp("com.oplus.uiengine", HookUIEngine)

        //截屏
        loadApp("com.oplus.screenshot", HookScreenshot, HookDisableFlagSecureApp)
        //应用平台服务（截图安全标记）
        loadApp("com.oplus.appplatform", HookDisableFlagSecureApp)

        //安全中心
        loadApp("com.oplus.safecenter", HookSafeCenter)
        loadApp("com.coloros.safecenter", HookSafeCenter)

        //应用安装器
        loadApp("com.android.packageinstaller", HookPackageInstaller)

        //外部存储设备
        loadApp("com.android.externalstorage", HookExternalStorage)

        //电池
        loadApp("com.oplus.battery", HookBattery)

        //设置
        loadApp("com.android.settings", HookSettings)

        //相机
        loadApp("com.oplus.camera", HookCamera)
        loadApp("com.oneplus.camera", HookCamera)

        //相册
        loadApp("com.coloros.gallery3d", HookGallery)

        //主题商店
        loadApp("com.heytap.themestore", HookThemeStore)
        loadApp("com.oplus.themestore", HookThemeStore)

        //云服务
        loadApp("com.heytap.cloud", HookCloudService)

        //游戏助手
        loadApp("com.oplus.games", HookOplusGames)

        //应用增强服务
        loadApp("com.oplus.cosa", HookOplusCosa)

        //软件更新
        loadApp("com.oplus.ota", HookOplusOta)

        //乐划锁屏
        loadApp("com.heytap.pictorial", HookPictorial)

        //信息
        loadApp("com.android.mms", HookOplusMMS)

        //电话服务
        loadApp("com.android.phone", HookPhone)

        //浏览器
        loadApp("com.heytap.browser", HookBrowser)

        //手势体感
        loadApp("com.oplus.gesture", HookGesture)

        //权限控制器
        loadApp("com.android.permissioncontroller", HookPermissionController)

        //小布助手
        loadApp("com.heytap.speechassist", HookSpeechAssist)

        //小布输入法
        loadApp("com.oplus.keyboard", HookOplusKeyboard)

        //小布识屏
        loadApp("com.coloros.directui", HookDirectUI)

        //全局搜索
        loadApp("com.heytap.quicksearchbox", HookQuickSearchBox)

        //软件商店
        loadApp("com.heytap.market", HookMarket)

        //天气
        loadApp("com.coloros.weather2", HookWeather)

        //日历
        loadApp("com.coloros.calendar", HookCalendar)

        //智能侧边栏
        loadApp("com.coloros.smartsidebar", HookSmartSidebar)

        //手机管家
        loadApp("com.coloros.phonemanager", HookPhoneManager)

        //应用分身
        loadApp("com.oplus.multiapp", HookMultiApp)

        //录音
        loadApp("com.coloros.soundrecorder", HookSoundRecorder)

        //三方应用通话录音 / 智慧语音
        loadApp("com.oplus.audiomonitor", HookAudioMonitor)

        //audioEffectCenter
        loadApp("com.oplus.audio.effectcenter", HookAudioEffectCenter)

        //MediaController
        loadApp("com.oplus.mediacontroller", HookMediaController)

        //无网畅聊
        loadApp("com.oplus.beaconlink", HookBeaconLink)

        //无线设置
        loadApp("com.oplus.wirelesssettings", HookWirelessSettings)

        //健康
        loadApp("com.heytap.health", HookHealth)

        //NFC服务
        loadApp("com.android.nfc", HookNfc)

        //互传
        loadApp("com.coloros.oshare", HookOShare)

        //权限管理
        loadApp("com.oplus.securitypermission", HookSecuritypPermission)

        //文件管理
        loadApp("com.coloros.filemanager", HookFileManager)

        //工程模式
        loadApp("com.oplus.engineermode", HookEngineerMode)

        //小布Next
        loadApp("com.oplus.claw", HookClaw)

        //流体云
        loadApp("com.oplus.metis", HookMetis)

        //其他APP
        loadApp("com.theappninjas.fakegpsjoystick", HookFakeGpsJoyStick)
        loadApp("com.ruet_cse_1503050.ragib.appbackup.pro", HookAlphaBackupPro)
        loadApp("ru.kslabs.ksweb", HookKsWeb)
        loadApp("com.dv.adm", HookADM)
    }

}
