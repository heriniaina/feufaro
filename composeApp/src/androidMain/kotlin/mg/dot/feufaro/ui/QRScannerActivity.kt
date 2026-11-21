package mg.dot.feufaro.ui

import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.Manifest
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.Icons
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.ChecksumException
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.DecodeHintType
import com.google.zxing.FormatException
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.RGBLuminanceSource
import feufaro.composeapp.generated.resources.icon
import feufaro.composeapp.generated.resources.Res
import java.util.concurrent.Executors
import org.jetbrains.compose.resources.painterResource

class QRScannerActivity : ComponentActivity() {

    companion object {
        var pendingResultCallback: ((String) -> Unit)? = null
    }

    private val cameraExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@registerForActivityResult

        cameraExecutor.execute {
            var bitmap: Bitmap? = null
            try {
                bitmap = contentResolver.openInputStream(uri)?.use { inputStream ->
                    BitmapFactory.decodeStream(inputStream)
                }

                if (bitmap == null) {
                    mainHandler.post {
                        Toast.makeText(this, "Erreur lors de la lecture de l'image", Toast.LENGTH_SHORT).show()
                    }
                    return@execute
                }

                val decodedText = decodeQrCodeFromBitmap(bitmap)

                mainHandler.post {
                    if (!decodedText.isNullOrBlank()) {
                        println("QR Code décodé depuis la galerie : $decodedText")
                        Toast.makeText(this, "QR Code détecté depuis la galerie !", Toast.LENGTH_SHORT).show()
                        pendingResultCallback?.invoke(decodedText)
                        pendingResultCallback = null
                        finish()
                    } else {
                        Toast.makeText(this, "Aucun QR code valide trouvé dans l'image", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                mainHandler.post {
                    Toast.makeText(this, "Erreur lors de la lecture de l'image", Toast.LENGTH_SHORT).show()
                }
            } finally {
                bitmap?.recycle()
            }
        }
    }

    private fun decodeQrCodeFromBitmap(bitmap: Bitmap): String? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val source = RGBLuminanceSource(width, height, pixels)
        val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
        val reader = QRCodeReader()
        val hints = mapOf(
            DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
            DecodeHintType.TRY_HARDER to true
        )

        return try {
            reader.decode(binaryBitmap, hints).text
        } catch (_: NotFoundException) {
            null
        } catch (_: ChecksumException) {
            null
        } catch (_: FormatException) {
            null
        } finally {
            reader.reset()
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            Toast.makeText(this, "Permission caméra requise pour scanner le QR Code", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        setContent {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.onSecondary) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { context ->
                            PreviewView(context).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                startCamera(this) { scannedValue ->
                                    mainHandler.post {
                                        println("Résultat QR Code scanné : $scannedValue")
                                        Toast.makeText(this@QRScannerActivity, "QR Code détecté !", Toast.LENGTH_SHORT).show()

                                        pendingResultCallback?.invoke(scannedValue)
                                        pendingResultCallback = null
                                        finish()
                                    }
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 48.dp)
                        ) {
                            Text(
                                text = "Scanner un QR code Feufar.ooo",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 22.sp
                                )
                            )
                        }

                        Box(
                            modifier = Modifier.size(280.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val strokeWidth = 8f
                                val length = 40f
                                val color = android.graphics.Color.WHITE
                                val paint = android.graphics.Paint().apply {
                                    this.color = color
                                    this.strokeWidth = strokeWidth
                                    this.style = android.graphics.Paint.Style.STROKE
                                    this.isAntiAlias = true
                                    this.strokeCap = android.graphics.Paint.Cap.ROUND
                                }

                                val w = size.width
                                val h = size.height

                                drawContext.canvas.nativeCanvas.apply {
                                    drawLine(0f, 0f, length, 0f, paint)
                                    drawLine(0f, 0f, 0f, length, paint)
                                    drawLine(w, 0f, w - length, 0f, paint)
                                    drawLine(w, 0f, w, length, paint)
                                    drawLine(0f, h, length, h, paint)
                                    drawLine(0f, h, 0f, h - length, paint)
                                    drawLine(w, h, w - length, h, paint)
                                    drawLine(w, h, w, h - length, paint)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(45.dp)
                                    .background(MaterialTheme.colorScheme.onPrimary, shape = RoundedCornerShape(8.dp))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(Res.drawable.icon),
                                    contentDescription = "App Logo",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(6.dp))
                                )
                            }
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(bottom = 24.dp)
                        ) {
                            OutlinedButton(
                                onClick = { galleryLauncher.launch("image/*") },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(width = 0.dp),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = "Galerie",
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Importer depuis la galerie",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 14.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            IconButton(
                                onClick = { finish() },
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Fermer le scanner",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

private fun startCamera(previewView: PreviewView, onScan: (String) -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        if (cameraExecutor.isShutdown) return

        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            if (isFinishing || isDestroyed || cameraExecutor.isShutdown) return@addListener

            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val imageAnalyzer = ImageAnalysis.Builder()
                    .setTargetResolution(android.util.Size(1280, 720))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { analyzerUseCase ->
                        analyzerUseCase.setAnalyzer(cameraExecutor, ZxingBarcodeAnalyzer { qrResult ->
                            onScan(qrResult)
                        })
                    }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalyzer
                )
            } catch (exc: Exception) {
                exc.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}

class ZxingBarcodeAnalyzer(
    private val onQrCodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {

    private val reader = QRCodeReader()
    private val hints = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(com.google.zxing.BarcodeFormat.QR_CODE),
        DecodeHintType.TRY_HARDER to true
    )

    @Volatile
    private var isHandled = false

    override fun analyze(imageProxy: ImageProxy) {
        try {
            if (isHandled) return
            if (imageProxy.format != ImageFormat.YUV_420_888) return

            val yPlane = imageProxy.planes[0]
            val srcWidth = imageProxy.width
            val srcHeight = imageProxy.height
            val rowStride = yPlane.rowStride
            val pixelStride = yPlane.pixelStride
            val buffer = yPlane.buffer

            // Extraction propre du plan Y en tenant compte de rowStride et pixelStride
            val rawY = ByteArray(srcWidth * srcHeight)
            val rowData = ByteArray(rowStride)
            var outIdx = 0

            for (row in 0 until srcHeight) {
                val rowStart = row * rowStride
                if (rowStart + rowStride > buffer.capacity()) return
                buffer.position(rowStart)
                val bytesToRead = minOf(rowStride, buffer.remaining())
                buffer.get(rowData, 0, bytesToRead)

                if (pixelStride == 1) {
                    System.arraycopy(rowData, 0, rawY, outIdx, srcWidth)
                    outIdx += srcWidth
                } else {
                    for (col in 0 until srcWidth) {
                        val idx = col * pixelStride
                        if (idx < bytesToRead) {
                            rawY[outIdx++] = rowData[idx]
                        }
                    }
                }
            }

            val rotation = imageProxy.imageInfo.rotationDegrees
            val (orientedY, outW, outH) = rotateYuv90Multiple(rawY, srcWidth, srcHeight, rotation)

            val source = PlanarYUVLuminanceSource(
                orientedY,
                outW,
                outH,
                0,
                0,
                outW,
                outH,
                false
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))

            val text = try {
                reader.decode(bitmap, hints).text
            } catch (_: NotFoundException) {
                null
            } catch (_: ChecksumException) {
                null
            } catch (_: FormatException) {
                null
            } finally {
                reader.reset()
            }

            if (!text.isNullOrBlank()) {
                isHandled = true
                onQrCodeDetected(text)
            }
        } finally {
            imageProxy.close()
        }
    }

    private fun rotateYuv90Multiple(
        data: ByteArray,
        width: Int,
        height: Int,
        rotationDegrees: Int
    ): Triple<ByteArray, Int, Int> {
        return when ((rotationDegrees % 360 + 360) % 360) {
            90 -> {
                val rotated = ByteArray(width * height)
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        val newX = height - 1 - y
                        val newY = x
                        rotated[newY * height + newX] = data[y * width + x]
                    }
                }
                Triple(rotated, height, width)
            }
            180 -> {
                val rotated = ByteArray(width * height)
                for (i in data.indices) {
                    rotated[data.size - 1 - i] = data[i]
                }
                Triple(rotated, width, height)
            }
            270 -> {
                val rotated = ByteArray(width * height)
                for (y in 0 until height) {
                    for (x in 0 until width) {
                        val newX = y
                        val newY = width - 1 - x
                        rotated[newY * height + newX] = data[y * width + x]
                    }
                }
                Triple(rotated, height, width)
            }
            else -> Triple(data, width, height)
        }
    }
}
