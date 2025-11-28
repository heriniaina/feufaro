package mg.dot.feufaro.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable

@Composable
actual fun  MyVerticalScrollbar (
    scrollState: ScrollState,
    content: @Composable () -> Unit
){
    content()
}