package mg.dot.feufaro.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CustomKeyboard(
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit,
    onClearClick: () -> Unit,
    onPrefixClick: (String) -> Unit,
    onToggleKeyboardClick: () -> Unit,
    isFullScreen: Boolean,
    isAndroidLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth(),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
               .then(
                    if (isFullScreen) Modifier.navigationBarsPadding() else Modifier
               ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val keyboardButtonHeight = if (isAndroidLandscape) 35.dp else 44.dp
            val prefixes = listOf("EWS", "FFPM", "FF", "Antema", "Tsanta", "Salamo")
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 1.dp)
            ) {
                items(prefixes) { prefix ->
                    Button(
                        onClick = { onPrefixClick("$prefix ") },
                        modifier = Modifier.height(keyboardButtonHeight-6.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = prefix,
                            fontSize = MaterialTheme.typography.titleLarge.fontSize,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            val keys = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("↓", "0", "⌫")
            )

            for (row in keys) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (key in row) {
                        if (key == "⌫") {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Button(
                                    onClick = onDeleteClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(keyboardButtonHeight),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                                    ),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = "⌫",
                                        fontSize = MaterialTheme.typography.headlineMedium.fontSize,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Button(
                                    onClick = onToggleKeyboardClick,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(keyboardButtonHeight),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.tertiary,
                                        contentColor = MaterialTheme.colorScheme.onTertiary
                                    ),
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(
                                        text = "ABC",
                                        fontSize = MaterialTheme.typography.titleMedium.fontSize,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else {
                            val isActionKey = key == "↓"
                            Button(
                                onClick = {
                                    when (key) {
                                        "⌫" -> onDeleteClick()
                                        "↓" -> onClearClick()
                                        else -> onDigitClick(key)
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(keyboardButtonHeight),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isActionKey)
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                                    else
                                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f),
                                    contentColor = if (isActionKey)
                                        MaterialTheme.colorScheme.onErrorContainer
                                    else
                                        Color.White
                                )
                            ) {
                                Text(
                                    text = key,
                                    fontSize = if(isAndroidLandscape) MaterialTheme.typography.labelLarge.fontSize else  MaterialTheme.typography.headlineLarge.fontSize,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}