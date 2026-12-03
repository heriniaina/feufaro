package mg.dot.feufaro.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

@Composable
actual fun MyVerticalScrollbar(
    modifier: Modifier,
    scrollState: ScrollState?,
    lazyListState: LazyListState?,
    content: @Composable () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    var containerHeight by remember { mutableStateOf(0f) }
    val thumbHeight = 75.dp

    val scrollPercentage: Float = when {
        scrollState != null && scrollState.maxValue > 0 -> {
            (scrollState.value.toFloat() / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
        }
        lazyListState != null -> {
            val layoutInfo = lazyListState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems <= 1) {
                0f
            } else {
                val firstVisibleItem = lazyListState.firstVisibleItemIndex.toFloat()
                val firstVisibleOffset = lazyListState.firstVisibleItemScrollOffset.toFloat()
                val avgItemSize = layoutInfo.visibleItemsInfo.firstOrNull()?.size?.toFloat()?.coerceAtLeast(1f) ?: 1f
                ((firstVisibleItem + (firstVisibleOffset / avgItemSize)) / (totalItems - 1).coerceAtLeast(1)).coerceIn(0f, 1f)
            }
        }
        else -> 0f
    }

    Box(
        modifier = modifier.onGloballyPositioned { coordinates ->
            containerHeight = coordinates.size.height.toFloat()
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            content()
        }

        if (containerHeight > 0f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(15.dp)
                    .background(Color.Transparent)
            ) {
                val thumbHeightPx = with(density) { thumbHeight.toPx() }
                val maxOffset = (containerHeight - thumbHeightPx).coerceAtLeast(0f)
                val currentThumbOffset = (scrollPercentage * maxOffset).coerceIn(0f, maxOffset)

                Box(
                    modifier = Modifier
                        .offset(y = with(density) { currentThumbOffset.toDp() })
                        .width(10.dp)
                        .height(thumbHeight)
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 1f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.75f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                                )
                            )
                        )
                        .draggable(
                            orientation = Orientation.Vertical,
                            state = rememberDraggableState { delta ->
                                coroutineScope.launch {
                                    if (maxOffset > 0f) {
                                        val scrollRatio = delta / maxOffset
                                        if (scrollState != null && scrollState.maxValue > 0) {
                                            scrollState.scrollBy(scrollRatio * scrollState.maxValue)
                                        } else if (lazyListState != null) {
                                            val totalItems = lazyListState.layoutInfo.totalItemsCount.coerceAtLeast(1)
                                            lazyListState.scrollBy(scrollRatio * totalItems * 120f)
                                        }
                                    }
                                }
                            }
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 4.dp)
                            .size(6.dp)
                            .blur(1.dp)
                            .background(MaterialTheme.colorScheme.background, RoundedCornerShape(3.dp))
                    )
                }
            }
        }
    }
}