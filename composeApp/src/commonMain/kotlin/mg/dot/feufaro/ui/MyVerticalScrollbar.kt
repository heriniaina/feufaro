package mg.dot.feufaro.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
expect fun MyVerticalScrollbar (
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
    lazyListState: LazyListState? = null,
    content: @Composable () -> Unit
)
