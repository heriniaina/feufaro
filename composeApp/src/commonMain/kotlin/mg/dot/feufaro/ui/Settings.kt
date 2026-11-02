package mg.dot.feufaro.ui

import SharedScreenModel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.russhwolf.settings.Settings
import feufaro.composeapp.generated.resources.Emmentaler
import feufaro.composeapp.generated.resources.Res
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import mg.dot.feufaro.DisplayConfigManager
import mg.dot.feufaro.SaveSettings
import mg.dot.feufaro.midi.Dynamic
import mg.dot.feufaro.midi.MidiInstrument
import mg.dot.feufaro.provideSettings
import mg.dot.feufaro.ui.MyVerticalScrollbar
import mg.dot.feufaro.ui.ThemeDefaults
import mg.dot.feufaro.ui.toColorOrDefault
import org.jetbrains.compose.resources.Font
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun Settings(
    sharedScreenModel: SharedScreenModel,
    onDismissRequest: () -> Unit,
    expandedDropdownN: Boolean,
    isAndroid: Boolean
) {
    val prefs: Settings = provideSettings()
    var hasCountIn by remember { mutableStateOf(prefs.getBoolean("isCountIn", true)) }
    var isSmartPointBLoop by remember { mutableStateOf(prefs.getBoolean("smartBpoint", true)) }
    var rotationMode by remember { mutableStateOf(prefs.getString("screen_rotation_mode", "LANDSCAPE")) }
    var isDynamicEnabled by remember { mutableStateOf(Dynamic.isGloballyEnabled) }
    var refreshTrigger by remember { mutableStateOf(0) }
    val isFullScreenEnabled by sharedScreenModel.isFullScreen.collectAsState()

    // Load Configurations
    val displayConfigManager = koinInject<DisplayConfigManager>()
    val currentDisplayConfig by displayConfigManager.displayConfig.collectAsState()

    val currentTheme = currentDisplayConfig.themeMode
    val isDarkModeActive = currentTheme == "DARK"
    val configScope = CoroutineScope(Dispatchers.Default)

    var tempDarkMode by remember(currentDisplayConfig.themeMode) {
        mutableStateOf(currentDisplayConfig.themeMode == "DARK")
    }
    var tempFontSize by remember(currentDisplayConfig.fontSize) {
        mutableStateOf(currentDisplayConfig.fontSize)
    }

    var emmentaler = FontFamily(Font(Res.font.Emmentaler))
    val player = sharedScreenModel.mediaPlayer
    var expandedAudio by remember { mutableStateOf(player?.getCurrentPosition() != 0L) }
    var expandedGeneral by remember { mutableStateOf(true) }

    fun openExclusive(target: String) {
        expandedGeneral = (target == "General")
        expandedAudio = (target == "Audio")
    }

    val instruments = remember {
        (player?.getAvalaibleInstruments() ?: emptyList())
            .distinctBy { it.program }
            .sortedBy { it.program }
    }
    var globalInstrumentProgram by remember {
        mutableStateOf(player?.getVoiceInstrument() ?: 1)
    }
    val selectedInstrument = instruments.find { it.program == globalInstrumentProgram }
        ?: MidiInstrument(program = globalInstrumentProgram, name = "Instrument $globalInstrumentProgram")

    val saveSettings = remember { SaveSettings() }

    AlertDialog(
        properties = DialogProperties(
            usePlatformDefaultWidth = false
        ),
        modifier = Modifier
            .widthIn(
                min = 300.dp,
                max = 600.dp
            )
            .fillMaxWidth(0.9f),
        onDismissRequest = onDismissRequest,
        title = {
            Text(
                text = "Paramètres",
                fontWeight = FontWeight.Black,
                fontSize = 22.sp
            )
        },
        text = {
            val settingsScrollState = rememberScrollState()

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 11.dp)
                        .verticalScroll(settingsScrollState),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsAccordion(
                        title = "Paramètres Général",
                        isExpanded = expandedGeneral,
                        onToggle = {
                            openExclusive("General")
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isAndroid) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Mode Plein Écran",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Switch(
                                        checked = isFullScreenEnabled,
                                        onCheckedChange = { isChecked ->
                                            sharedScreenModel.toggleFullScreen(isChecked)
                                        }
                                    )
                                }
                            }

                            if (isAndroid) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Orientation de l'écran",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    val rotationOptions = listOf(
                                        Triple("LANDSCAPE", "Paysage", Icons.Default.StayCurrentLandscape),
                                        Triple("PORTRAIT", "Portrait", Icons.Default.StayCurrentPortrait),
                                        Triple("AUTO", "Auto", Icons.Default.ScreenRotation)
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rotationOptions.forEach { (key, label, icon) ->
                                            val isSelected = rotationMode == key
                                            IconButton(
                                                onClick = {
                                                    rotationMode = key
                                                    prefs.putString("screen_rotation_mode", key)
                                                    saveSettings.setScreenOrientation(key)
                                                    onDismissRequest()
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp),
                                                colors = IconButtonColors(
                                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent,
                                                    contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    disabledContainerColor = MaterialTheme.colorScheme.onSecondary,
                                                    disabledContentColor = MaterialTheme.colorScheme.onSecondary
                                                )
                                            ) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                    verticalArrangement = Arrangement.Center
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = label,
                                                        modifier = Modifier.size(25.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Thème Sombre",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Switch(
                                    checked = tempDarkMode,
                                    onCheckedChange = { checked ->
                                        val newMode = if (checked) "DARK" else "LIGHT"
                                        displayConfigManager.updateThemeMode(newMode)
                                    },
                                    thumbContent = {
                                        Icon(
                                            imageVector = if (tempDarkMode) Icons.Default.DarkMode else Icons.Default.LightMode,
                                            contentDescription = "Btn dark mode",
                                            tint = MaterialTheme.colorScheme.onSecondary
                                        )
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = MaterialTheme.colorScheme.primary,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                        uncheckedThumbColor = MaterialTheme.colorScheme.error,
                                        uncheckedTrackColor = MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
                                        checkedBorderColor = Color.Transparent,
                                        uncheckedBorderColor = Color.Transparent,
                                        checkedIconColor = Color.White,
                                        uncheckedIconColor = MaterialTheme.colorScheme.onTertiary,
                                    )
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Taille de la police",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    IconButton(
                                        onClick = {
                                            if (currentDisplayConfig.fontSize > 8f) {
                                                displayConfigManager.updateFontSize(currentDisplayConfig.fontSize - 0.5f)
                                            }
                                        },
                                        modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primary, CircleShape)
                                    ) {
                                        Text(
                                            "-",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    OutlinedTextField(
                                        value = tempFontSize.toString(),
                                        onValueChange = {},
                                        readOnly = true,
                                        textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                                        modifier = Modifier.width(80.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    )

                                    Spacer(modifier = Modifier.width(16.dp))

                                    IconButton(
                                        onClick = {
                                            if (currentDisplayConfig.fontSize < 30f) {
                                                displayConfigManager.updateFontSize(currentDisplayConfig.fontSize + 0.5f)
                                            }
                                        },
                                        modifier = Modifier.size(32.dp)
                                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                                    ) {
                                        Text(
                                            "+",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Personnalisation des couleurs",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )

                                val colorPickers = listOf(
                                    Triple(
                                        "Couleur Primaire",
                                        "primaryBlueHex",
                                        currentDisplayConfig.primaryBlueHex
                                    ),
                                    Triple(
                                        "Couleur Secondaire",
                                        "accentGreenHex",
                                        currentDisplayConfig.accentGreenHex
                                    ),
                                    Triple(
                                        "Couleur Tertiaire",
                                        "accentYellowHex",
                                        currentDisplayConfig.accentYellowHex
                                    ),
                                    Triple("Autre couleur", "accentPinkHex", currentDisplayConfig.accentPinkHex)
                                )

                                val availableColors = ThemeDefaults.availableColors

                                colorPickers.forEach { (label, configKey, currentHex) ->
                                    var showLocalPicker by remember { mutableStateOf(false) }

                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(label, style = MaterialTheme.typography.bodyMedium)

                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(currentHex.toColorOrDefault(Color.Gray))
                                                    .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                    .clickable { showLocalPicker = !showLocalPicker }
                                            )
                                        }

                                        AnimatedVisibility(visible = showLocalPicker) {
                                            FlowRow(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                availableColors.forEach { colorHex ->
                                                    Box(
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(CircleShape)
                                                            .background(colorHex.toColorOrDefault(Color.Gray))
                                                            .border(
                                                                width = if (currentHex.uppercase() == colorHex.uppercase()) 2.5.dp else 0.dp,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                shape = CircleShape
                                                            )
                                                            .clickable {
                                                                displayConfigManager.updateCustomColor(
                                                                    configKey,
                                                                    colorHex
                                                                )
                                                            }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = { displayConfigManager.resetToDefault() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Réinitialiser", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }

                    SettingsAccordion(
                        title = "Paramètres Audio & Nuances",
                        isExpanded = expandedAudio,
                        onToggle = {
                            openExclusive("Audio")
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Réglage de la nuance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Switch(
                                            checked = isDynamicEnabled,
                                            onCheckedChange = { enabled ->
                                                isDynamicEnabled = enabled
                                                Dynamic.isGloballyEnabled = enabled
                                                refreshTrigger++
                                            }
                                        )
                                        Text(
                                            text = if (isDynamicEnabled) "Désactiver" else "Activer",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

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
                                            contentDescription = "Btn reset dynamic volumes",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }


                            key(refreshTrigger) {
                                val dynamicEntries = Dynamic.entries
                                val minF = 0.10f
                                val maxF = 2.50f
                                val gapStep = 0.01f
                                val zeroIndex = dynamicEntries.indexOfFirst { it == Dynamic.ZERO }.let { if (it == -1) 4 else it }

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
                                                if (index == 0) {
                                                    FilledIconButton(
                                                        onClick = {
                                                            if (isDynamicEnabled) {
                                                                val deltaGap = gapStep
                                                                val projected = dynamicEntries.mapIndexed { i, item ->
                                                                    item.savedFactor + ((i - zeroIndex) * deltaGap)
                                                                }
                                                                val insideBounds = projected.all { it in minF..maxF }
                                                                val maintainsOrder = projected.zipWithNext().all { (a, b) -> a < b }

                                                                if (insideBounds && maintainsOrder) {
                                                                    dynamicEntries.forEachIndexed { i, item ->
                                                                        item.savedFactor = projected[i].coerceIn(minF, maxF)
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
                                                    style = MaterialTheme.typography.displaySmall.copy(
                                                        fontFamily = emmentaler
                                                    ),
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDynamicEnabled) MaterialTheme.colorScheme.onSecondary else Color.Gray,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.width(30.dp)
                                                )

                                                Slider(
                                                    value = dynamicItem.savedFactor,
                                                    onValueChange = { newValue ->
                                                        if (isDynamicEnabled && dynamicItem != Dynamic.ZERO) {
                                                            val oldValue = dynamicItem.savedFactor
                                                            val delta = newValue - oldValue

                                                            if (delta != 0f) {
                                                                val deltaGap = delta
                                                                val projected = dynamicEntries.mapIndexed { i, item ->
                                                                    item.savedFactor + ((i - zeroIndex) * deltaGap)
                                                                }
                                                                val insideBounds = projected.all { it in minF..maxF }
                                                                val maintainsOrder = projected.zipWithNext().all { (a, b) -> a < b }

                                                                if (insideBounds && maintainsOrder) {
                                                                    dynamicEntries.forEachIndexed { i, item ->
                                                                        item.savedFactor = projected[i].coerceIn(minF, maxF)
                                                                    }
                                                                    refreshTrigger++
                                                                }
                                                            }
                                                        }
                                                    },
                                                    valueRange = minF..maxF,
                                                    enabled = isDynamicEnabled && dynamicItem != Dynamic.ZERO,
                                                    track = { sliderState ->
                                                        SliderDefaults.Track(
                                                            sliderState = sliderState,
                                                            enabled = isDynamicEnabled && dynamicItem != Dynamic.ZERO,
                                                            colors = SliderDefaults.colors(
                                                                activeTrackColor = if (isDynamicEnabled && dynamicItem != Dynamic.ZERO) Color.Blue else Color.Gray,
                                                                inactiveTrackColor = Color.LightGray
                                                            ),
                                                            modifier = Modifier.height(6.dp)
                                                        )
                                                    },
                                                    thumb = {
                                                        SliderDefaults.Thumb(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            colors = SliderDefaults.colors(
                                                                thumbColor = if (isDynamicEnabled && dynamicItem != Dynamic.ZERO) Color(0xFFFF4081) else Color.LightGray
                                                            ),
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
                                                    text = String.format(
                                                        "%.2f",
                                                        if (isDynamicEnabled) dynamicItem.savedFactor else 1.00f
                                                    ),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isDynamicEnabled) Color(0xFFDEFF9A) else Color.DarkGray,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.width(30.dp)
                                                )

                                                // (+)
                                                if (index == 0) {
                                                    FilledIconButton(
                                                        onClick = {
                                                            if (isDynamicEnabled) {
                                                                val deltaGap = -gapStep
                                                                val projected = dynamicEntries.mapIndexed { i, item ->
                                                                    item.savedFactor + ((i - zeroIndex) * deltaGap)
                                                                }
                                                                val insideBounds = projected.all { it in minF..maxF }
                                                                val maintainsOrder = projected.zipWithNext().all { (a, b) -> a < b }

                                                                if (insideBounds && maintainsOrder) {
                                                                    dynamicEntries.forEachIndexed { i, item ->
                                                                        item.savedFactor = projected[i].coerceIn(minF, maxF)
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

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            var showInstrumentDialog by remember { mutableStateOf(false) }
                            Text(
                                text = "Règlage des Instruments",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Surface(
                                onClick = { showInstrumentDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${selectedInstrument.program} - ${selectedInstrument.name}",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = "Changer l'instrument",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            if (showInstrumentDialog) {
                                InstrumentPickerDialog(
                                    instruments = instruments,
                                    selectedProgram = globalInstrumentProgram,
                                    onInstrumentSelected = { instrument ->
                                        globalInstrumentProgram = instrument.program
                                        sharedScreenModel.saveVoiceInstrument(instrument.program)
                                        showInstrumentDialog = false
                                    },
                                    onDismissRequest = { showInstrumentDialog = false }
                                )
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                modifier = Modifier.padding(vertical = 12.dp)
                            )

                            Text(
                                text = "Règlage du lecteur",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Décompte avant la lecture ",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (!isAndroid) {
                                                val countInStat = if (hasCountIn) "Désactiver" else "Activer"
                                                Text(
                                                    text = countInStat,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                            Switch(
                                                checked = hasCountIn,
                                                onCheckedChange = { enabled ->
                                                    hasCountIn = enabled
                                                    prefs.putBoolean("isCountIn", enabled)
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                                                ),
                                                modifier = Modifier.size(45.dp)
                                            )
                                        }
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "A-B looping intelligent",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(bottom = 8.dp)
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (!isAndroid) {
                                                val stat = if (isSmartPointBLoop) "Désactiver" else "Activer"
                                                Text(
                                                    text = stat,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                            Switch(
                                                checked = isSmartPointBLoop,
                                                onCheckedChange = { enabled ->
                                                    isSmartPointBLoop = enabled
                                                    prefs.putBoolean("smartBpoint", enabled)
                                                },
                                                colors = SwitchDefaults.colors(
                                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                                                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                                                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    uncheckedBorderColor = MaterialTheme.colorScheme.outline
                                                ),
                                                modifier = Modifier.size(45.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                MyVerticalScrollbar(
                    scrollState = settingsScrollState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) { }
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
                    contentDescription = "Setting $title",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InstrumentPickerDialog(
    instruments: List<MidiInstrument>,
    selectedProgram: Int,
    onInstrumentSelected: (MidiInstrument) -> Unit,
    onDismissRequest: () -> Unit
) {
    val filteredInstruments = remember(instruments) {
        instruments
    }

    val selectedInstrument = remember(selectedProgram, instruments) {
        instruments.find { it.program == selectedProgram }
    }

    val selectedIndex = remember(filteredInstruments, selectedProgram) {
        filteredInstruments.indexOfFirst { it.program == selectedProgram }.coerceAtLeast(0)
    }

    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = selectedIndex
    )

    AlertDialog(
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .widthIn(min = 320.dp, max = 550.dp)
            .fillMaxHeight(0.85f)
            .fillMaxWidth(0.9f),
        onDismissRequest = onDismissRequest,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Choisir un Instrument",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                IconButton(onClick = onDismissRequest) {
                    Icon(Icons.Default.Close, contentDescription = "Fermer")
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = filteredInstruments,
                        key = { it.program }
                    ) { instrument ->
                        val isSelected = instrument.program == selectedProgram

                        ListItem(
                            headlineContent = {
                                Text(
                                    text = "${instrument.program} - ${instrument.name}",
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            leadingContent = {
                                Text(
                                    text = instrument.icon.ifBlank { "🎵" },
                                    fontSize = 18.sp
                                )
                            },
                            trailingContent = {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Valider ${instrument.name}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onInstrumentSelected(instrument) },
                            colors = ListItemDefaults.colors(
                                containerColor = if (isSelected) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                } else {
                                    Color.Transparent
                                }
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {}
    )
}