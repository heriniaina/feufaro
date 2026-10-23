package mg.dot.feufaro.data

import android.content.Intent
import mg.dot.feufaro.AppContext
import mg.dot.feufaro.ui.QRScannerActivity

actual fun openQRCodeScanner(onResult: (String) -> Unit) {
    val context = AppContext.instance
    val intent = Intent(context, QRScannerActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    QRScannerActivity.pendingResultCallback = onResult
    context.startActivity(intent)
}