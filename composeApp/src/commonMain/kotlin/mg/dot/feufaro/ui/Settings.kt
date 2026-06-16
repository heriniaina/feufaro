package mg.dot.feufaro.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import SharedScreenModel
import androidx.compose.material.icons.automirrored.filled.Undo
import mg.dot.feufaro.getPlatform
import mg.dot.feufaro.midi.Dynamic

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Settings(
    sharedScreenModel: SharedScreenModel,
    onDismissRequest: () -> Unit
) {
    var isDynamicEnabled by remember { mutableStateOf(Dynamic.isGloballyEnabled) }
    var refreshTrigger by remember { mutableStateOf(0) }
    var expandedGeneral by remember { mutableStateOf(true) }
    var expandedPrint by remember { mutableStateOf(false) }
    var expandedAudio by remember { mutableStateOf(false) }
    val isFullScreenEnabled by sharedScreenModel.isFullScreen.collectAsState()
    val platform = getPlatform()
    val isAndroid = platform.name.startsWith("Android")
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = "Paramètres",
                fontWeight = FontWeight.Black,
                fontSize = 22.sp
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                SettingsAccordion(
                    title = "Paramètres Général",
                    isExpanded = expandedGeneral,
                    onToggle = { expandedGeneral = !expandedGeneral }
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if(isAndroid) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Mode Plein Écran")
                                Switch(
                                    checked = isFullScreenEnabled,
                                    onCheckedChange = { isChecked ->
                                        sharedScreenModel.toggleFullScreen(isChecked)
                                    }
                                )
                            }
                        }
                    }
                }

                SettingsAccordion(
                    title = "Paramètres Impression",
                    isExpanded = expandedPrint,
                    onToggle = { expandedPrint = !expandedPrint }
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {

                        }
                    }
                }

                SettingsAccordion(
                    title = "Paramètres Audio & Nuances",
                    isExpanded = expandedAudio,
                    onToggle = { expandedAudio = !expandedAudio }
                ) {
                    Column(modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(if(isDynamicEnabled) "Désactiver" else "Activer", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Switch(
                                    checked = isDynamicEnabled,
                                    onCheckedChange = { enabled ->
                                        isDynamicEnabled = enabled
                                        Dynamic.isGloballyEnabled = enabled
                                        refreshTrigger++
                                    }
                                )

                                OutlinedButton(
                                    onClick = {
                                        Dynamic.resetToDefaults()
                                        isDynamicEnabled = true
                                        refreshTrigger++
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Default.Undo,
                                        contentDescription = null,
                                        tint = Color.Red
                                    )
                                }
                            }
                        }


                        key(refreshTrigger) {
                            val dynamicEntries = Dynamic.entries
                            val minF = 0.22f
                            val maxF = 2.33f
                            val step = 0.05f

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF121212).copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(0.dp)
                                ) {
                                    dynamicEntries.forEachIndexed { index, dynamicItem ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(1.dp),
                                            modifier = Modifier.padding(vertical = 0.dp)
                                        ) {
                                            // (-)
                                            if(index == 0) {
                                                FilledIconButton(
                                                    onClick = {
                                                        if (isDynamicEnabled) {
                                                            val delta = - step
                                                            var insideBounds = true
                                                            dynamicEntries.forEach { item ->
                                                                val projectedValue = item.savedFactor + delta
                                                                if (projectedValue < minF || projectedValue > maxF) {
                                                                    insideBounds = false
                                                                }
                                                            }
                                                            if (insideBounds) {
                                                                dynamicEntries.forEach { item ->
                                                                    item.savedFactor = (item.savedFactor + delta).coerceIn(minF, maxF)
                                                                }
                                                                refreshTrigger++
                                                            }
                                                        }
                                                    },
                                                    enabled = isDynamicEnabled,
                                                    colors = IconButtonDefaults.filledIconButtonColors(
                                                        containerColor = Color(0xFF2C2C2C),
                                                        contentColor = Color.White
                                                    ),
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Text("-", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(32.dp))
                                            }
                                            Text(
                                                text = dynamicItem.label.lowercase(),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDynamicEnabled) Color.White else Color.Gray,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.width(30.dp)
                                            )

                                            Slider(
                                                value = dynamicItem.savedFactor,
                                                onValueChange = { newValue ->
                                                    if (isDynamicEnabled) {
                                                        val oldValue = dynamicItem.savedFactor
                                                        val delta = newValue - oldValue
                                                        var insideBounds = true

                                                        dynamicEntries.forEach { item ->
                                                            val projectedValue = item.savedFactor + delta
                                                            if (projectedValue < minF || projectedValue > maxF) {
                                                                insideBounds = false
                                                            }
                                                        }

                                                        if (insideBounds) {
                                                            dynamicEntries.forEach { item ->
                                                                item.savedFactor = (item.savedFactor + delta).coerceIn(minF, maxF)
                                                            }
                                                            refreshTrigger++
                                                        }
                                                    }
                                                },
                                                valueRange = minF..maxF,
                                                enabled = isDynamicEnabled,
                                                track = { sliderState ->
                                                    SliderDefaults.Track(
                                                        sliderState = sliderState,
                                                        enabled = isDynamicEnabled,
                                                        colors = SliderDefaults.colors(
                                                            activeTrackColor = if (isDynamicEnabled) Color.Blue else Color.Gray,
                                                            inactiveTrackColor = Color.LightGray
                                                        ),
                                                        modifier = Modifier.height(6.dp)
                                                    )
                                                },
                                                thumb = {
                                                    SliderDefaults.Thumb(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        colors = SliderDefaults.colors(thumbColor = if(isDynamicEnabled) Color(0xFFFF4081) else Color.LightGray),
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                },
                                                colors = SliderDefaults.colors(
                                                    activeTrackColor = Color(0xFF7C4DFF),
                                                    inactiveTrackColor = Color(0xFF2C2C2C)
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(horizontal = 8.dp)
                                                    .height(16.dp)
                                            )

                                            Text(
                                                text = String.format("%.2f", if (isDynamicEnabled) dynamicItem.savedFactor else 1.00f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isDynamicEnabled) Color(0xFFDEFF9A) else Color.DarkGray,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier.width(30.dp)
                                            )

                                            //  (+)
                                            if(index == 0) {
                                                FilledIconButton(
                                                    onClick = {
                                                        if (isDynamicEnabled) {
                                                            val delta = step
                                                            var insideBounds = true
                                                            dynamicEntries.forEach { item ->
                                                                val projectedValue = item.savedFactor + delta
                                                                if (projectedValue < minF || projectedValue > maxF) {
                                                                    insideBounds = false
                                                                }
                                                            }
                                                            if (insideBounds) {
                                                                dynamicEntries.forEach { item ->
                                                                    item.savedFactor =
                                                                        (item.savedFactor + delta).coerceIn(minF, maxF)
                                                                }
                                                                refreshTrigger++
                                                            }
                                                        }
                                                    },
                                                    enabled = isDynamicEnabled,
                                                    colors = IconButtonDefaults.filledIconButtonColors(
                                                        containerColor = Color(0xFF2C2C2C),
                                                        contentColor = Color.White
                                                    ),
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Text("+", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                }
                                            } else {
                                                Spacer(modifier = Modifier.width(32.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Enregistrer", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Annuler")
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp)
    )
}

@Composable
fun SettingsAccordion(
    title: String,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val arrowRotationDegree by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "ArrowRotation"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp)),
        colors = CardDefaults.cardColors(
            containerColor = if (isExpanded) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            }
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (isExpanded) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    fontWeight = if (isExpanded) FontWeight.ExtraBold else FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )

                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(arrowRotationDegree)
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.1f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    content()
                }
            }
        }
    }
}