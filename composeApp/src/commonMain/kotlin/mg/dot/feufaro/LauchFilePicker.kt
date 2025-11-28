package mg.dot.feufaro

import androidx.compose.runtime.Composable

expect fun launchFilePicker(
    mimeTypes: Array<String>,
    onFileSelected: (path: String?) -> Unit
): Unit