package mg.dot.feufaro.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
actual fun  MyVerticalScrollbar (
    scrollState: ScrollState,
    modifier: Modifier,
    content: @Composable () -> Unit
){
    content()
}