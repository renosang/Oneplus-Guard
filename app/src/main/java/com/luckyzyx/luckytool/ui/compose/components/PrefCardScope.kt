package com.luckyzyx.luckytool.ui.compose.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialPreferenceGroup

interface PrefCardScope {
    fun item(key: Any? = null, visible: Boolean = true, content: @Composable () -> Unit)

    @Composable
    fun render(preferMiuix: Boolean, modifier: Modifier)
}

class PrefCardEntry(
    val key: Any?,
    val visible: Boolean,
    val content: @Composable () -> Unit,
)

class PrefCardEntries {
    private val list = mutableListOf<PrefCardEntry>()
    val entries: List<PrefCardEntry> get() = list

    fun add(key: Any?, visible: Boolean, content: @Composable () -> Unit) {
        list.add(PrefCardEntry(key, visible, content))
    }
}

@Composable
internal fun PrefCardGroupRenderer(
    entries: List<PrefCardEntry>,
    preferMiuix: Boolean,
    modifier: Modifier,
    title: String = "",
) {
    MaterialPreferenceGroup(entries = entries, modifier = modifier, title = title)
}
