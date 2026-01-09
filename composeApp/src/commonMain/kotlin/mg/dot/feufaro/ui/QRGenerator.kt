package mg.dot.feufaro.ui

import androidx.compose.ui.graphics.ImageBitmap

expect fun generateQRCode(content: String, size: Int): ImageBitmap?