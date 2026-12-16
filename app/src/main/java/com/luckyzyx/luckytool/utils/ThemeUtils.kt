package com.luckyzyx.luckytool.utils

import android.content.Context
import android.content.res.Configuration

/** Minimal night-mode detector used by SystemUI transparency hooks. */
object ThemeUtils {
    val Context.isNightMode: Boolean
        get() = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
}
