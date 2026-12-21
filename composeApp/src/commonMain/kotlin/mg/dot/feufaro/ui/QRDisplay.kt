package mg.dot.feufaro.ui

import SharedScreenModel
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import feufaro.composeapp.generated.resources.Res
import feufaro.composeapp.generated.resources.compose_multiplatform
import feufaro.composeapp.generated.resources.icon
import mg.dot.feufaro.FileRepository
import mg.dot.feufaro.MGButton
import mg.dot.feufaro.solfa.ColorPrefixA
import mg.dot.feufaro.solfa.ColorPrefixB
import mg.dot.feufaro.solfa.ColorValue
import org.jetbrains.compose.resources.painterResource
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.zip.GZIPOutputStream
import kotlin.io.encoding.Base64

@Composable
fun QRDisplay(
    sharedScreenModel: SharedScreenModel,
    fileRepository: FileRepository,
    playlistName: String? = null,
    playlistRawText: String? = null,
    isAndroidLandscape: Boolean? = false,
    onClose: () -> Unit = { sharedScreenModel.toggleQRCodeVisibility() }
) {
    val content by sharedScreenModel.fileContent
    val path by sharedScreenModel.activeFilePath
    val fileName = path.substringAfterLast('/').substringAfterLast(':')
    val isLandscape = isAndroidLandscape == true

    val qrCodeImage by produceState<ImageBitmap?>(initialValue = null, content, path, playlistName, playlistRawText) {
        if (!playlistName.isNullOrEmpty() && !playlistRawText.isNullOrEmpty()) {
            val bos = ByteArrayOutputStream()
            GZIPOutputStream(bos).use { it.write(playlistRawText.toByteArray(Charsets.UTF_8)) }
            val compressedData = Base64.UrlSafe.encode(bos.toByteArray()).trim('=')
            val encodedName = URLEncoder.encode(playlistName, "UTF-8")

            val uri = "feufaro://playlist?name=${encodedName}&data=$compressedData"
            value = generateQRCode(uri, size = 1200)
        } else {
            val expandedSource = expandInclusions(
                content = content,
                currentFilePath = path,
                fileRepository = fileRepository
            )
            if (expandedSource.isNotEmpty()) {
                val bos = ByteArrayOutputStream()
                GZIPOutputStream(bos).use { it.write(expandedSource.toByteArray(Charsets.UTF_8)) }
                val compressedBytes = bos.toByteArray()

                val compressedData = Base64.UrlSafe.encode(compressedBytes).trim('=')
                val encodedFName = URLEncoder.encode(fileName, "UTF-8")

                val uri = "feufaro://song?file=${compressedData}&name=$encodedFName"
                value = generateQRCode(uri, size = 1200)
            }
        }
    }

    val titleText = if (!playlistName.isNullOrEmpty()) "Playlist : $playlistName" else "Scanner ce QR Code"
    val subtitleText = if (!playlistName.isNullOrEmpty()) {
        "Partager la playlist complète"
    } else {
        "Partager et charger rapidement cette partition"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable { onClose() },
        contentAlignment = Alignment.BottomCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter
        ) {
            val screenHeight = maxHeight
            val screenWidth = maxWidth
            val cardHeight = if (isLandscape) screenHeight * 0.95f else screenHeight * 0.85f
            val cardWidthModifier = if (isLandscape) {
                Modifier
                    .widthIn(min = 320.dp, max = (screenWidth * 0.94f).coerceAtMost(760.dp))
                    .fillMaxWidth(0.92f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 450.dp)
            }

            Card(
                modifier = cardWidthModifier
                    .height(cardHeight)
                    .clickable(enabled = false) {}
                    .shadow(16.dp, shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)),
                shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .weight(1.15f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            val qrSize = minOf(maxWidth, maxHeight)
                            QRCodeContent(
                                qrCodeImage = qrCodeImage,
                                modifier = Modifier.size(qrSize)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.85f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = subtitleText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    letterSpacing = 0.2.sp
                                ),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(24.dp))
                            Button(
                                onClick = onClose,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Fermer",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp)
                            .padding(top = 12.dp, bottom = 32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 40.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(5.dp))

                        QRCodeContent(
                            qrCodeImage = qrCodeImage,
                            modifier = Modifier
                                .weight(10f)
                                .fillMaxHeight(1f)
                                .aspectRatio(1f)
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                letterSpacing = 0.2.sp
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onClose,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 450.dp)
                        ) {
                            Text(
                                text = "Fermer",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QRCodeContent(
    qrCodeImage: ImageBitmap?,
    modifier: Modifier = Modifier
) {
    if (qrCodeImage != null) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .clip(RoundedCornerShape(24.dp))
                .padding(8.dp)
        ) {
            Image(
                bitmap = qrCodeImage,
                contentDescription = "Code QR du fichier actif",
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight(0.18f)
                    .aspectRatio(1f)
                    .background(Color.White, shape = RoundedCornerShape(12.dp))
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(Res.drawable.icon),
                    contentDescription = "App Logo",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                )
            }
        }
    } else {
        Box(
            modifier = modifier.size(280.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    modifier = Modifier.size(48.dp),
                    color = ColorPrefixA,
                    strokeWidth = 4.dp,
                    trackColor = ColorPrefixB.copy(alpha = 0.2f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Génération du QR Code...",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                )
            }
        }
    }
}

private suspend fun expandInclusions(
    content: String?,
    currentFilePath: String,
    fileRepository: FileRepository
): String {
    if (content.isNullOrEmpty()) return ""
    val lines = content.split("\n")
    val result = StringBuilder()
    val lastSlash = currentFilePath.lastIndexOf('/')
    val directory = if (lastSlash != -1) currentFilePath.substring(0, lastSlash + 1) else ""

    lines.forEach { line ->
        if (line.startsWith("I0:")) {
            try {
                val parts = line.substring(3).split(":")
                val fileName = parts[0]
                val ignorePattern = if (parts.size > 1) parts[1] else ""

                val fullPath = directory + fileName
                val includedLines = fileRepository.readFileLines(fullPath)

                val regexIgnore = if (ignorePattern.isNotEmpty()) Regex(ignorePattern) else null

                includedLines.forEach { incLine ->
                    if (regexIgnore == null || !regexIgnore.containsMatchIn(incLine)) {
                        result.append(incLine).append("\n")
                    }
                }
            } catch (e: Exception) {
                result.append("// Erreur inclusion: ${e.message}\n")
            }
        } else {
            result.append(line).append("\n")
        }
    }
    return result.toString().trimEnd()
}