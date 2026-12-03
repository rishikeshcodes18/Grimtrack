package com.rishi.habits.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rishi.habits.ui.theme.GrimTrackTheme
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.roundToInt

private val itemWidth = 56.dp
private val stripHeight = 72.dp
private val numberHeight = 44.dp
private const val TICKS_PER_ITEM = 5
private val snapEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
private const val SNAP_MS = 220

// Horizontal ruler: swipe to move, the number under the centre line is the value.
// onSelect is called once the strip has stopped. A change of selected from outside jumps there.
// spokenValue: what TalkBack reads for a value, when the visible label alone is not enough.
@Composable
fun RulerPicker(
    values: List<Int>,
    selected: Int,
    label: (Int) -> String,
    onSelect: (Int) -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    spokenValue: (Int) -> String = label,
) {
    val selectedIndex = values.indexOf(selected).coerceAtLeast(0)
    val state = rememberLazyListState(initialFirstVisibleItemIndex = selectedIndex)
    val currentIndex by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelect)
    val centre by remember(state) { derivedStateOf { state.centreIndex() ?: currentIndex } }

    LaunchedEffect(selectedIndex) {
        if (!state.isScrollInProgress && state.centreIndex() != selectedIndex) state.scrollToItem(selectedIndex)
    }
    LaunchedEffect(state, values) {
        snapshotFlow { state.isScrollInProgress }.collectLatest { scrolling ->
            if (scrolling) return@collectLatest
            // One frame: a fling that follows the drag cancels this.
            withFrameNanos {}
            val index = state.centreIndex() ?: return@collectLatest
            if (index != currentIndex) currentOnSelect(values[index])
        }
    }

    val decay = rememberSplineBasedDecay<Float>()
    val fling = remember(state, decay) {
        snapFlingBehavior(SnapLayoutInfoProvider(state, SnapPosition.Center), decay, tween(SNAP_MS, easing = snapEasing))
    }
    val accent = MaterialTheme.colorScheme.primary
    val muted = MaterialTheme.colorScheme.outline
    val hairline = MaterialTheme.colorScheme.outlineVariant

    // One accessibility node: TalkBack reads the value and swipes up or down to change it.
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(stripHeight)
            .clearAndSetSemantics {
                this.contentDescription = contentDescription
                stateDescription = spokenValue(values[centre])
                progressBarRangeInfo = ProgressBarRangeInfo(
                    centre.toFloat(), 0f..values.lastIndex.toFloat(), steps = (values.size - 2).coerceAtLeast(0),
                )
                setProgress { target ->
                    val index = target.roundToInt().coerceIn(0, values.lastIndex)
                    if (index != currentIndex) currentOnSelect(values[index])
                    true
                }
            },
    ) {
        LazyRow(
            state = state,
            flingBehavior = fling,
            // Lets the first and last values reach the centre.
            contentPadding = PaddingValues(horizontal = ((maxWidth - itemWidth) / 2).coerceAtLeast(0.dp)),
        ) {
            itemsIndexed(values) { index, value ->
                val isCentre = index == centre
                Column(Modifier.width(itemWidth).height(stripHeight)) {
                    Box(Modifier.fillMaxWidth().height(numberHeight), contentAlignment = Alignment.Center) {
                        Text(
                            text = label(value),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = if (isCentre) 24.sp else 16.sp,
                                fontWeight = if (isCentre) FontWeight.Medium else FontWeight.Normal,
                                letterSpacing = 0.sp,
                                fontFeatureSettings = "tnum",
                            ),
                            color = if (isCentre) accent else muted,
                            maxLines = 1,
                        )
                    }
                    // One major tick under the number, two minor ticks on each side (four between numbers).
                    Canvas(Modifier.fillMaxWidth().height(stripHeight - numberHeight)) {
                        val gap = size.width / TICKS_PER_ITEM
                        for (tick in -2..2) {
                            val x = size.width / 2 + tick * gap
                            drawLine(
                                color = if (tick == 0) muted else hairline,
                                start = Offset(x, 0f),
                                end = Offset(x, (if (tick == 0) 14.dp else 8.dp).toPx()),
                                strokeWidth = 1.dp.toPx(),
                            )
                        }
                    }
                }
            }
        }
        // Centre line, over the ticks.
        Canvas(Modifier.fillMaxSize()) {
            val top = numberHeight.toPx()
            drawLine(
                color = accent,
                start = Offset(size.width / 2, top),
                end = Offset(size.width / 2, top + 22.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}

// The item closest to the middle of the strip; null before the first layout.
private fun LazyListState.centreIndex(): Int? {
    val info = layoutInfo
    val middle = (info.viewportStartOffset + info.viewportEndOffset) / 2
    return info.visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - middle) }?.index
}

@Preview(name = "Dark", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true, backgroundColor = 0xFF141415)
@Preview(name = "Light", showBackground = true, backgroundColor = 0xFFFAFAFA)
@Composable
private fun RulerPickerPreview() {
    GrimTrackTheme { RulerPicker((0..23).toList(), 20, { "$it" }, {}, "Hour") }
}
