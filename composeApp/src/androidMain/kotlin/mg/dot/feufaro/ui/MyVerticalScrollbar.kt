package mg.dot.feufaro.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun  MyVerticalScrollbar (
    modifier: Modifier,
    scrollState: ScrollState?,
    lazyListState: LazyListState?,
    content: @Composable () -> Unit
){
    content()
}