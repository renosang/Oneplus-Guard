@file:Suppress("unused")

package com.luckyzyx.luckytool.ui.compose.components

import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialDropdownItem
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialItem
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialItemContainer
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialSwitchItem
import com.luckyzyx.luckytool.ui.compose.components.material.aquamorphicSegmentShape
import com.luckyzyx.luckytool.ui.compose.components.material.materialGroupColors
import com.luckyzyx.luckytool.utils.PrefState
import com.oneplusguard.app.ui.theme.AquamorphicTheme
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

internal val LocalScopeTopInset = compositionLocalOf { 0.dp }
internal val LocalScopeListState = compositionLocalOf<LazyListState?> { null }

data class ScrollTarget(val key: String, val position: Int)

data class PrefIndexItem(
    val key: String,
    val title: String?,
    val summary: String?,
    val visible: () -> Boolean = { true },
    val slot: Int,
    val pageTarget: String? = null,
)

class PrefScopeBuilder internal constructor(
    val state: PrefState,
) {
    internal var sendValue: (key: String, value: Any) -> Unit = { _, _ -> }
    internal var navigate: ((target: String, title: String?) -> Unit)? = null
    var context: Context? = null
    internal val highlightSlot = mutableStateOf<Int?>(null)

    internal data class Entry(
        val key: Any,
        val indexKey: String?,
        val slot: Int,
        val title: String?,
        val summary: String?,
        val pageTarget: String?,
        val groupable: Boolean,
        val bare: Boolean,
        val groupBreak: Boolean,
        val animate: Boolean,
        val render: @Composable LazyItemScope.(slot: Int, segIndex: Int, segCount: Int) -> Unit,
    )

    internal val entries = mutableListOf<Entry>()
    private var slotCounter = 0

    fun beginBuild() {
        entries.clear()
        slotCounter = 0
    }

    fun snapshotIndex(): List<PrefIndexItem> = entries.mapNotNull { entry ->
        val k = entry.indexKey ?: entry.pageTarget ?: return@mapNotNull null
        if (entry.title.isNullOrBlank()) return@mapNotNull null
        PrefIndexItem(
            key = k,
            title = entry.title,
            summary = entry.summary,
            slot = entry.slot,
            pageTarget = entry.pageTarget,
        )
    }

    @Composable
    internal fun highlightColor(slot: Int): Color {
        val c = AquamorphicTheme.colors
        val target = if (highlightSlot.value == slot) c.primaryContainer else c.cardSurface
        val animated by animateColorAsState(target, label = "pref_highlight_$slot")
        return animated
    }

    @Composable
    internal fun itemColors(slot: Int): ListItemColors = materialGroupColors(highlightColor(slot))

    private fun emit(
        itemKey: Any?,
        prefKey: String?,
        title: String?,
        summary: String?,
        pageTarget: String? = null,
        groupable: Boolean = true,
        bare: Boolean = false,
        groupBreak: Boolean = false,
        animate: Boolean = false,
        render: @Composable LazyItemScope.(slot: Int, segIndex: Int, segCount: Int) -> Unit,
    ) {
        val slot = slotCounter++
        entries.add(
            Entry(
                key = itemKey ?: "slot_$slot",
                indexKey = prefKey,
                slot = slot,
                title = title,
                summary = summary,
                pageTarget = pageTarget,
                groupable = groupable,
                bare = bare,
                groupBreak = groupBreak,
                animate = animate,
                render = render,
            )
        )
    }

    internal fun computeSegments(): List<Pair<Int, Int>> {
        val segs = MutableList(entries.size) { 0 to 1 }
        var i = 0
        while (i < entries.size) {
            if (!entries[i].groupable) {
                i++
                continue
            }
            var j = i
            while (j < entries.size && entries[j].groupable && !entries[j].groupBreak) {
                j++
            }
            val count = j - i
            for (k in i until j) {
                segs[k] = (k - i) to count
            }
            i = j
        }
        return segs
    }

    fun group() = emit(
        null, null, null, null,
        groupable = false,
        bare = true,
        groupBreak = true,
    ) { _, _, _ ->
        Spacer(Modifier.height(6.dp))
    }

    fun category(title: String, summary: String? = null) =
        emit(null, null, null, null, groupable = false, bare = true) { _, _, _ ->
            val c = AquamorphicTheme.colors
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 4.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = c.primary,
                )
                if (!summary.isNullOrBlank()) {
                    Text(
                        text = summary,
                        fontSize = 11.sp,
                        color = c.textSecondary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }

    fun switch(
        key: String,
        title: String,
        summary: String? = null,
        default: Boolean = false,
        enabled: Boolean = true,
        notify: Boolean = false,
        leading: (@Composable () -> Unit)? = null,
        beforeApply: ((Boolean, (Boolean) -> Unit) -> Unit)? = null,
        onChange: ((Boolean) -> Unit)? = null,
    ) = emit(key, key, title, summary) { slot, segIndex, segCount ->
        val st = state
        val checked by st.booleanFlow(key, default).collectAsStateWithLifecycle()
        fun apply(newValue: Boolean) {
            st.set(key, newValue)
            if (notify) sendValue(key, newValue)
            onChange?.invoke(newValue)
        }
        MaterialItemContainer(index = segIndex, count = segCount) {
            MaterialSwitchItem(
                title = title,
                summary = summary,
                checked = checked,
                enabled = enabled,
                leadingContent = leading,
                colors = itemColors(slot),
                onCheckedChange = { newValue ->
                    if (beforeApply != null) beforeApply(newValue, ::apply) else apply(newValue)
                },
            )
        }
    }

    fun list(
        key: String,
        title: String,
        entries: Array<String>,
        entryValues: Array<String>,
        default: String = "",
        summary: String? = null,
        leading: (@Composable () -> Unit)? = null,
        enabled: Boolean = true,
        notify: Boolean = false,
        onChange: ((String) -> Unit)? = null,
    ) = emit(key, key, title, summary) { slot, segIndex, segCount ->
        val st = state ?: return@emit
        val current by st.stringFlow(key, default).collectAsStateWithLifecycle()
        val selectedIndex = entryValues.indexOf(current).coerceAtLeast(0)
        MaterialItemContainer(index = segIndex, count = segCount) {
            MaterialDropdownItem(
                title = title,
                summary = summary,
                entries = entries,
                selectedIndex = selectedIndex,
                enabled = enabled,
                leadingContent = leading,
                colors = itemColors(slot),
                onSelectedIndexChange = { idx ->
                    val v = entryValues.getOrNull(idx) ?: return@MaterialDropdownItem
                    st.set(key, v)
                    if (notify) sendValue(key, v)
                    onChange?.invoke(v)
                },
            )
        }
    }

    fun slider(
        key: String,
        title: String,
        valueRange: IntRange,
        step: Int = 1,
        default: Int? = null,
        summary: String? = null,
        valueLabel: ((Int) -> String)? = null,
        enabled: Boolean = true,
        notify: Boolean = false,
        onChange: ((Int) -> Unit)? = null,
    ) = emit(key, key, title, summary) { slot, segIndex, segCount ->
        val st = state ?: return@emit
        val c = AquamorphicTheme.colors
        val defVal = default ?: valueRange.first
        val stored by st.intFlow(key, defVal).collectAsStateWithLifecycle()
        var dragging by remember(stored) { mutableFloatStateOf(stored.toFloat()) }
        val stepSize = step.coerceAtLeast(1)
        val stepsCount = ((valueRange.last - valueRange.first) / stepSize - 1).coerceAtLeast(0)

        fun persist(value: Float) {
            val snapped = (valueRange.first + ((value - valueRange.first) / stepSize).roundToInt() * stepSize)
                .coerceIn(valueRange.first, valueRange.last)
            st.set(key, snapped)
            if (notify) sendValue(key, snapped)
            onChange?.invoke(snapped)
        }

        val displayVal = dragging.roundToInt().coerceIn(valueRange.first, valueRange.last)
        val labelText = valueLabel?.invoke(displayVal) ?: displayVal.toString()

        MaterialItemContainer(index = segIndex, count = segCount) {
            Surface(
                color = highlightColor(slot),
                shape = aquamorphicSegmentShape(segIndex, segCount),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = c.textPrimary,
                            )
                            if (!summary.isNullOrBlank()) {
                                Text(
                                    text = summary,
                                    fontSize = 12.sp,
                                    color = c.textSecondary,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = c.primaryContainer,
                        ) {
                            Text(
                                text = labelText,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = c.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Slider(
                        value = dragging.coerceIn(valueRange.first.toFloat(), valueRange.last.toFloat()),
                        onValueChange = { dragging = it },
                        onValueChangeFinished = { persist(dragging) },
                        valueRange = valueRange.first.toFloat()..valueRange.last.toFloat(),
                        steps = stepsCount,
                        enabled = enabled,
                        colors = SliderDefaults.colors(
                            thumbColor = c.primary,
                            activeTrackColor = c.primary,
                            inactiveTrackColor = c.secondarySurface,
                        ),
                    )
                }
            }
        }
    }

    fun editText(
        key: String,
        title: String,
        summary: String? = null,
        hint: String? = null,
        dialogMessage: String? = null,
        default: String = "",
        keyboardType: KeyboardType = KeyboardType.Text,
        enabled: Boolean = true,
        notify: Boolean = false,
        maxLines: Int = 1,
        validate: ((String) -> String?)? = null,
        onChange: ((String) -> Unit)? = null,
    ) = emit(key, key, title, summary) { slot, segIndex, segCount ->
        val st = state ?: return@emit
        val c = AquamorphicTheme.colors
        val current by st.stringFlow(key, default).collectAsStateWithLifecycle()
        var showDialog by remember { mutableStateOf(false) }

        val effectiveSummary = when {
            !summary.isNullOrBlank() && current.isNotBlank() -> "$summary · $current"
            !summary.isNullOrBlank() -> summary
            current.isNotBlank() -> current
            else -> hint
        }

        MaterialItemContainer(index = segIndex, count = segCount) {
            MaterialItem(
                title = title,
                summary = effectiveSummary,
                enabled = enabled,
                colors = itemColors(slot),
                onClick = { showDialog = true },
            )
        }

        if (showDialog) {
            var draft by remember(current) { mutableStateOf(current) }
            var error by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { showDialog = false },
                containerColor = c.cardSurface,
                shape = RoundedCornerShape(24.dp),
                title = {
                    Text(
                        text = title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = c.textPrimary,
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!dialogMessage.isNullOrBlank()) {
                            Text(text = dialogMessage, fontSize = 13.sp, color = c.textSecondary)
                        }
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { newText ->
                                draft = newText
                                error = null
                            },
                            placeholder = hint?.let { h ->
                                { Text(h, color = c.textSecondary) }
                            },
                            isError = error != null,
                            supportingText = error?.let { errMsg ->
                                { Text(errMsg, color = c.danger) }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                            maxLines = maxLines,
                            singleLine = maxLines == 1,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val err = validate?.invoke(draft)
                            if (err != null) {
                                error = err
                                return@Button
                            }
                            st.set(key, draft)
                            if (notify) sendValue(key, draft)
                            onChange?.invoke(draft)
                            showDialog = false
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                    ) {
                        Text(stringResource(android.R.string.ok), color = Color.White)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDialog = false }) {
                        Text(stringResource(android.R.string.cancel), color = c.textSecondary)
                    }
                },
            )
        }
    }

    fun page(
        title: String,
        target: String,
        summary: String? = null,
        enabled: Boolean = true,
    ) {
        emit(
            itemKey = "page_$target",
            prefKey = null,
            title = title,
            summary = summary,
            pageTarget = target,
        ) { slot, segIndex, segCount ->
            val c = AquamorphicTheme.colors
            MaterialItemContainer(index = segIndex, count = segCount) {
                MaterialItem(
                    title = title,
                    summary = summary,
                    enabled = enabled,
                    colors = itemColors(slot),
                    onClick = { navigate?.invoke(target, title) },
                    trailingContent = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = c.textSecondary,
                        )
                    },
                )
            }
        }
    }

    fun click(
        title: String,
        summary: String? = null,
        enabled: Boolean = true,
        leading: (@Composable () -> Unit)? = null,
        value: String? = null,
        trailing: (@Composable () -> Unit)? = null,
        onLongClick: (() -> Unit)? = null,
        onClick: (() -> Unit)? = null,
        itemKey: String? = null,
        animate: Boolean = false,
    ) = emit(itemKey, null, title, summary, animate = animate) { slot, segIndex, segCount ->
        val c = AquamorphicTheme.colors
        val finalTrailing: (@Composable () -> Unit)? = when {
            trailing != null -> trailing
            !value.isNullOrBlank() -> {
                {
                    Surface(shape = RoundedCornerShape(50), color = c.secondarySurface) {
                        Text(
                            text = value,
                            fontSize = 11.sp,
                            color = c.textSecondary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            else -> null
        }
        MaterialItemContainer(index = segIndex, count = segCount) {
            MaterialItem(
                title = title,
                summary = summary,
                enabled = enabled,
                leadingContent = leading,
                trailingContent = finalTrailing,
                colors = itemColors(slot),
                onLongClick = onLongClick,
                onClick = onClick,
            )
        }
    }

    fun custom(
        key: String? = null,
        title: String? = null,
        summary: String? = null,
        bare: Boolean = false,
        standalone: Boolean = false,
        content: @Composable PrefScopeBuilder.(slot: Int) -> Unit,
    ) = emit(
        itemKey = key,
        prefKey = key,
        title = title,
        summary = summary,
        groupable = !standalone && !bare,
        bare = bare,
        render = { slot, segIndex, segCount ->
            if (bare) {
                content(slot)
            } else {
                MaterialItemContainer(index = segIndex, count = segCount) {
                    content(slot)
                }
            }
        },
    )
}

@Composable
fun ScopeScreen(
    state: PrefState,
    modifier: Modifier = Modifier,
    sendValue: (key: String, value: Any) -> Unit = { _, _ -> },
    scrollTarget: ScrollTarget? = null,
    onNavigate: ((target: String, title: String?) -> Unit)? = null,
    onRefresh: (suspend () -> Unit)? = null,
    fullContent: (@Composable LazyItemScope.(PrefScopeBuilder) -> Unit)? = null,
    content: PrefScopeBuilder.() -> Unit,
) {
    val ctx = LocalContext.current
    state.revision.collectAsStateWithLifecycle().value

    val builder = remember(state) { PrefScopeBuilder(state) }
    builder.sendValue = sendValue
    builder.navigate = onNavigate
    builder.context = ctx
    builder.beginBuild()
    builder.content()
    val segs = builder.computeSegments()
    val entriesSnapshot = builder.entries.toList()
    val listState = rememberLazyListState()

    if (fullContent != null) {
        CompositionLocalProvider(LocalScopeListState provides listState) {
            LazyColumn(
                state = listState,
                modifier = modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 2.dp,
                    end = 2.dp,
                    top = LocalScopeTopInset.current + 4.dp,
                    bottom = 16.dp,
                ),
            ) {
                item(key = "full_content") {
                    fullContent(this, builder)
                }
            }
        }
        return
    }

    LaunchedEffect(scrollTarget) {
        val target = scrollTarget ?: return@LaunchedEffect
        val targetSlot = if (target.key.isNotBlank()) {
            entriesSnapshot.firstOrNull { it.indexKey == target.key }?.slot ?: return@LaunchedEffect
        } else {
            target.position.takeIf { it in entriesSnapshot.indices } ?: return@LaunchedEffect
        }
        listState.animateScrollToItem(targetSlot)
        builder.highlightSlot.value = targetSlot
        delay(1600.milliseconds)
        if (builder.highlightSlot.value == targetSlot) builder.highlightSlot.value = null
    }

    CompositionLocalProvider(LocalScopeListState provides listState) {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 2.dp,
                end = 2.dp,
                top = LocalScopeTopInset.current + 4.dp,
                bottom = 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            items(
                count = entriesSnapshot.size,
                key = { idx -> "${idx}_${entriesSnapshot[idx].key}" },
            ) { idx ->
                val entry = entriesSnapshot[idx]
                val (segIndex, segCount) = segs[idx]
                val topPad = if (entry.groupable && segIndex == 0 && idx > 0) 8.dp else 0.dp
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = topPad)
                ) {
                    entry.render(this@items, idx, segIndex, segCount)
                }
            }
        }
    }
}
