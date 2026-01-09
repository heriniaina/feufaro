package mg.dot.feufaro.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.lazy.LazyListState

@Composable
expect fun ScrollableDrawerContent(
    modifier: Modifier,
    lazyListState: LazyListState,
    content: @Composable () -> Unit
)