package car.parts.chozuba.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun AppVerticalScrollbar(
    listState: LazyListState,
    modifier: Modifier = Modifier,
    thumbColor: Color = Color(0xFFFF8A00),
    trackColor: Color = Color(0xFF30313A),
    thickness: Float = 4f,
    autoHide: Boolean = true,
    hideDelayMillis: Int = 2500
) {
    var isDragging by remember { mutableStateOf(false) }
    val scrollbarAlpha = remember {
        Animatable(0f)
    }

    LaunchedEffect(
        listState.isScrollInProgress,
        isDragging,
        autoHide,
        hideDelayMillis
    ) {
        if (!autoHide) {
            scrollbarAlpha.snapTo(1f)
        } else if (listState.isScrollInProgress || isDragging) {
            scrollbarAlpha.snapTo(1f)
        } else {
            delay(hideDelayMillis.toLong().milliseconds)

            scrollbarAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 6500,
                    easing = LinearEasing
                )
            )
        }
    }
    val layoutInfo by remember {
        derivedStateOf { listState.layoutInfo }
    }
    val totalItems = layoutInfo.totalItemsCount
    val visibleItems = layoutInfo.visibleItemsInfo
    val viewportHeight =
        layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset

    if (totalItems > 0 && visibleItems.isNotEmpty() && viewportHeight > 0) {

        val averageItemSize =
            visibleItems.map { it.size }.average().toFloat()

        val estimatedContentHeight =
            averageItemSize * totalItems

        val maxScrollDistance =
            (estimatedContentHeight - viewportHeight).coerceAtLeast(1f)

        val thumbFraction =
            (viewportHeight / estimatedContentHeight)
                .coerceIn(0.05f, 1f)

        val progress by remember(
            listState,
            averageItemSize,
            maxScrollDistance
        ) {
            derivedStateOf {
                (
                        (listState.firstVisibleItemIndex * averageItemSize) +
                                listState.firstVisibleItemScrollOffset
                        ) / maxScrollDistance
            }
        }

        Box(
            modifier = modifier
                .width(10.dp)
                .fillMaxHeight()
                .pointerInput(listState, totalItems, viewportHeight) {
                    detectDragGestures(
                        onDragStart = {
                            isDragging = true
                        },
                        onDragEnd = {
                            isDragging = false
                        },
                        onDragCancel = {
                            isDragging = false
                        }
                    ) { change, dragAmount ->
                        change.consume()

                        val thumbHeight =
                            (size.height * thumbFraction)
                                .coerceAtLeast(30.dp.toPx())
                                .coerceAtMost(size.height.toFloat())

                        val availableTrack =
                            (size.height - thumbHeight).coerceAtLeast(1f)

                        val scrollDelta =
                            dragAmount.y *
                                    maxScrollDistance / availableTrack

                        listState.dispatchRawDelta(scrollDelta)
                    }
                }
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxHeight()
                    .alpha(scrollbarAlpha.value)
            ) {
                val thumbHeight =
                    (size.height * thumbFraction)
                        .coerceAtLeast(30.dp.toPx())
                        .coerceAtMost(size.height)

                val thumbOffset =
                    (size.height - thumbHeight) *
                            progress.coerceIn(0f, 1f)

                // Background track
                drawLine(
                    color = trackColor,
                    start = Offset(size.width / 2, 0f),
                    end = Offset(size.width / 2, size.height),
                    strokeWidth = 2.dp.toPx()
                )

                // Orange thumb
                drawLine(
                    color = thumbColor,
                    start = Offset(size.width / 2, thumbOffset),
                    end = Offset(
                        size.width / 2,
                        thumbOffset + thumbHeight
                    ),
                    strokeWidth = thickness.dp.toPx()
                )
            }
        }
    }
}

@Composable
fun AppScrollStateScrollbar(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    thumbColor: Color = Color(0xFFFF8A00),
    trackColor: Color = Color(0xFF30313A),
    thickness: Float = 4f
) {
    var isDragging by remember { mutableStateOf(false) }
    var viewportHeight by remember { mutableIntStateOf(0) }

    Box(
        modifier = modifier
            .width(10.dp)
            .fillMaxHeight()
            .onSizeChanged {
                viewportHeight = it.height
            }
            .pointerInput(scrollState, viewportHeight) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                    },
                    onDragEnd = {
                        isDragging = false
                    },
                    onDragCancel = {
                        isDragging = false
                    }
                ) { change, dragAmount ->
                    change.consume()

                    val maxScroll = scrollState.maxValue

                    if (maxScroll > 0 && viewportHeight > 0) {
                        val contentHeight = viewportHeight + maxScroll

                        val thumbFraction =
                            (viewportHeight.toFloat() / contentHeight)
                                .coerceIn(0.05f, 1f)

                        val thumbHeight =
                            (size.height * thumbFraction)
                                .coerceAtLeast(30.dp.toPx())
                                .coerceAtMost(size.height.toFloat())

                        val availableTrack =
                            (size.height - thumbHeight).coerceAtLeast(1f)

                        val scrollDelta =
                            dragAmount.y * maxScroll / availableTrack

                        scrollState.dispatchRawDelta(scrollDelta)
                    }
                }
            }
    ) {
        if (scrollState.maxValue > 0 && viewportHeight > 0) {
            val contentHeight = viewportHeight + scrollState.maxValue

            val thumbFraction =
                (viewportHeight.toFloat() / contentHeight)
                    .coerceIn(0.05f, 1f)

            val progress by remember {
                derivedStateOf {
                    scrollState.value.toFloat() /
                            scrollState.maxValue.coerceAtLeast(1)
                }
            }

            Canvas(modifier = Modifier.fillMaxHeight()) {
                val thumbHeight =
                    (size.height * thumbFraction)
                        .coerceAtLeast(30.dp.toPx())
                        .coerceAtMost(size.height)

                val thumbOffset =
                    (size.height - thumbHeight) *
                            progress.coerceIn(0f, 1f)

                // Background track
                drawLine(
                    color = trackColor,
                    start = Offset(size.width / 2, 0f),
                    end = Offset(size.width / 2, size.height),
                    strokeWidth = 2.dp.toPx()
                )

                // Orange thumb
                drawLine(
                    color = thumbColor,
                    start = Offset(size.width / 2, thumbOffset),
                    end = Offset(
                        size.width / 2,
                        thumbOffset + thumbHeight
                    ),
                    strokeWidth = thickness.dp.toPx()
                )
            }
        }
    }
}