package mg.dot.feufaro.ui

import SharedScreenModel
import SharedScreenModel.ABModeState
import androidx.compose.animation.*
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.KeyboardDoubleArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.paint
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.russhwolf.settings.Settings
import feufaro.composeapp.generated.resources.Res
import feufaro.composeapp.generated.resources.ic_mixer_satb
import feufaro.composeapp.generated.resources.ic_organ
import feufaro.composeapp.generated.resources.mixer_bg
import feufaro.composeapp.generated.resources.mixer_fader
import kotlinx.coroutines.delay
import mg.dot.feufaro.getPlatform
import mg.dot.feufaro.midi.FMediaPlayer
import mg.dot.feufaro.provideSettings
import org.jetbrains.compose.resources.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MidiControlPanel(
    isPause: Boolean,
    currentPos: Float,
    volume: Float,
    duration: Float,
    solfaScrollState: ScrollState,
    onPlayPauseClick: () -> Unit,
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVoiceVolumeChange: (voiceIndex: Int, newVolume: Float) -> Unit,
    mediaPlayer: FMediaPlayer,
    sharedScreenModel: SharedScreenModel,
    modifier: Modifier = Modifier
) {
    val momo = duration.toInt() - currentPos.toInt()

    val loopState by produceState(Triple(-1L, -1L, false), mediaPlayer) {
        while (true) {
            value = mediaPlayer.getLoopState()
            delay(200)
        }
    }

    val sliderVolumes = remember {
        mediaPlayer.getVoiceVolumes().map { mutableStateOf(it) }.toMutableStateList()
    }
    val labels = listOf("S", "A", "T", "B")
    listOf("Soprano", "Alto", "Ténor", "Basse")
    val activeBpm by sharedScreenModel.getBpmFlow().collectAsState(initial = 120f)
    var tempo by remember { mutableStateOf(120f) }

    LaunchedEffect(activeBpm) {
        if (activeBpm > 0f) {
            tempo = activeBpm
        }
    }
    var currentBpm by remember { mutableStateOf(mediaPlayer.getCurrentBPM()) }

    var isPianoSelected by remember { mutableStateOf(true) }

    var showSATBTools by remember { mutableStateOf(false) }
    var expandedCtl by remember { mutableStateOf(false) }
    val platform = getPlatform().name
    val coroutineScope = rememberCoroutineScope()

    val prefs: Settings = provideSettings()
    val activeIndex by sharedScreenModel.activeIndex.collectAsState()
    val tuoTimestamps by sharedScreenModel.tuoTimestamps.collectAsState()
    val tuoList by sharedScreenModel.tuoList.collectAsState()

    val targetAutoScrollY by remember(
        isPause,
        currentPos,
        duration,
        activeIndex,
        tuoTimestamps,
        tuoList,
        solfaScrollState.viewportSize,
        solfaScrollState.maxValue,
        platform
    ) {
        derivedStateOf {
            val maxScroll = solfaScrollState.maxValue
            val viewport = solfaScrollState.viewportSize
            if (isPause || maxScroll <= 0 || viewport <= 0) {
                null
            } else {
                val isAndroidLandscapeNow = platform.startsWith("Android") && viewport < 650
                val totalTuos = (tuoList.size - 1).coerceAtLeast(1)

                val progress = if (activeIndex >= 0 && totalTuos > 0) {
                    (activeIndex.toFloat() / totalTuos.toFloat()).coerceIn(0f, 1f)
                } else if (duration > 0f) {
                    (currentPos / duration).coerceIn(0f, 1f)
                } else {
                    0f
                }

                val bottomGuardPx = if (isAndroidLandscapeNow) {
                    (viewport * 0.35f).coerceAtLeast(120f)
                } else {
                    (viewport * 0.25f).coerceAtLeast(140f)
                }
                val focusOffsetPx = if (isAndroidLandscapeNow) {
                    viewport * 0.22f
                } else {
                    viewport * 0.42f
                }

                val effectiveMaxScroll = (maxScroll.toFloat() - bottomGuardPx).coerceAtLeast(0f)
                val rawTarget = (progress * (maxScroll.toFloat() + viewport * 0.2f)) - focusOffsetPx
                rawTarget.coerceIn(0f, effectiveMaxScroll).toInt()
            }
        }
    }

    LaunchedEffect(targetAutoScrollY) {
        val target = targetAutoScrollY ?: return@LaunchedEffect
        val delta = kotlin.math.abs(solfaScrollState.value - target)
        if (delta > 6) {
            solfaScrollState.animateScrollTo(
                value = target,
                animationSpec = tween(
                    durationMillis = 180,
                    easing = LinearEasing
                )
            )
        }
    }
    /*LaunchedEffect(tempo) {
        currentBpm = mediaPlayer.getCurrentBPM()
    }*/
    fun updateTempoToBpm(newBpm: Int) {
        tempo = newBpm.toFloat()
        mediaPlayer?.setTempo(tempo)
    }
    fun updateTempoByBpmStep(step: Int) {
        val currentBpm = mediaPlayer!!.getCurrentBPM()
        val nextBpm = currentBpm.toInt() + step
        updateTempoToBpm(nextBpm)
    }

    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = modifier
                    .padding(24.dp)
                    .fillMaxWidth(if (platform.startsWith("Android")) 1f else 0.6f)
                    .background(
                        color = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .shadow(
                        elevation = 40.dp,
                        shape = RoundedCornerShape(24.dp),
                        clip = false,
                        ambientColor = Color.Black.copy(alpha = 0.1f),
                        spotColor = Color.Black.copy(alpha = 0.3f)
                    ),
                    /*.background(color = Color.Gray.copy(alpha = 0.5f), shape = RoundedCornerShape(size = 5.dp)),*/
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedVisibility(
                    visible = !expandedCtl
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("${currentPos.toInt() / 1000}s", color = MaterialTheme.colorScheme.onSecondary, fontSize = MaterialTheme.typography.titleSmall.fontSize)
                        Slider(
                            value = currentPos,
                            onValueChange = onSeek,
                            valueRange = 0f..(if (duration > 0) duration else 1f),
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = Color.White.copy(alpha = 0.2f),
                                thumbColor = MaterialTheme.colorScheme.secondary,
                                disabledThumbColor = Color.Gray,
                                disabledActiveTrackColor = Color.Gray.copy(alpha = 0.5f)
                            ),
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(MaterialTheme.colorScheme.secondary, CircleShape)
                                        .shadow(4.dp, CircleShape)
                                )
                            },
                            track = { sliderState ->
                                SliderDefaults.Track(
                                    sliderState = sliderState,
                                    modifier = Modifier.height(6.dp).clip(CircleShape),
                                    colors = SliderDefaults.colors(
                                        activeTrackColor = MaterialTheme.colorScheme.primary,
                                        inactiveTrackColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = 0.6f)
                                    ),
                                    drawStopIndicator = null,
                                    thumbTrackGapSize = 2.dp,
                                )
                            }
                        )
                        Text("${momo / 1000}s", color = MaterialTheme.colorScheme.onSecondary, fontSize = MaterialTheme.typography.titleSmall.fontSize)
                    }
                }

                AnimatedVisibility(
                    visible = showSATBTools,
                    enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                ) {
                    Row(
                        modifier = Modifier
                            .height(100.dp)
                            .widthIn(max = 250.dp)
                            .paint(
                                painter = painterResource(Res.drawable.mixer_bg),
                                contentScale = ContentScale.FillBounds
                            )
                            .padding(start = 0.dp, end = 0.dp)
                        ,
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (i in 0 until 4) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Slider(
                                    value = sliderVolumes[i].value,
                                    onValueChange = { newValue ->
                                        sliderVolumes[i].value = newValue
                                        mediaPlayer.updateVoiceVolume(i, newValue)
                                    },
                                    valueRange = 0f..126f,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .graphicsLayer {
                                            rotationZ = -90f
                                            transformOrigin = TransformOrigin.Center
                                        }
                                        .fillMaxWidth(),
                                    thumb = {
                                        Image(
                                            painter = painterResource(Res.drawable.mixer_fader),
                                            contentDescription = "Fader Thumb",
                                            modifier = Modifier
                                                .size(width = 20.dp, height = 20.dp)
                                                .graphicsLayer {
                                                    rotationZ = 90f
                                                },
                                            contentScale = ContentScale.Fit
                                        )
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.Transparent,
                                        activeTrackColor = Color.Transparent,
                                        inactiveTrackColor = Color.Transparent
                                    ),
                                )
                            }
                        }
                    }
                }
                AnimatedVisibility(
                    visible = !expandedCtl,
                    enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                ) {
                    Row {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(45.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFF2C3135))
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (tempo >= 40.0) { // limite 40BPM
                                    IconButton(
                                        modifier = Modifier.background(Color(0XFF2C3130)),
                                        onClick = { updateTempoByBpmStep(-10) }) {
                                        Icon(
                                            Icons.Default.KeyboardDoubleArrowLeft,
                                            "gauche",
                                            tint = Color.White.copy(0.7f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                val currentBpmInt = (tempo).toInt()

                                Row(
                                    modifier = Modifier.padding(horizontal = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val values = listOf(currentBpmInt - 1, currentBpmInt, currentBpmInt + 1)

                                    values.forEach { bpmValue ->
                                        AnimatedContent(
                                            targetState = bpmValue,
                                            transitionSpec = {
                                                if (targetState > initialState) {
                                                    slideInHorizontally { it } + fadeIn() togetherWith slideOutHorizontally { -it } + fadeOut()
                                                } else {
                                                    slideInHorizontally { -it } + fadeIn() togetherWith slideOutHorizontally { it } + fadeOut()
                                                }
                                            },
                                            modifier = Modifier.padding(horizontal = 2.dp)
                                        ) { displayedBpm ->
                                            val isCenter = displayedBpm == currentBpmInt
                                            // 1. On prépare le style de manière propre en dehors du Text
                                            val bpmTextStyle = if (isCenter) {
                                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                            } else {
                                                MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Normal)
                                            }
                                            Text(
                                                text = displayedBpm.toString(),
                                                color = if (isCenter) Color.White else Color.Gray.copy(alpha = 0.4f),
                                                style = bpmTextStyle,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable(enabled = !isCenter) { updateTempoToBpm(displayedBpm) }
                                                    .padding(horizontal = 2.dp)
                                            )
                                        }
                                    }
                                }

                                if (tempo <= 320) {
                                    IconButton(
                                        modifier = Modifier.background(Color(0XFF2C3130)),
                                        onClick = { updateTempoByBpmStep(10) }) {
                                        Icon(
                                            Icons.Default.KeyboardDoubleArrowRight,
                                            "droite",
                                            tint = Color.White.copy(0.7f),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "bpm",
                                    color = Color.White.copy(0.6f),
                                    fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                                    modifier = Modifier.padding(end = 8.dp)
                                )
                            }
                        }
                    }
                }

                if (!expandedCtl) {
                    Spacer(modifier = Modifier.height(10.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        val abModeState by sharedScreenModel.abModeState.collectAsState()
                        val isAtStart = loopState.first == -1L
                        val isWaitingForB = abModeState == ABModeState.WAITING_FOR_B
                        val isLooping = abModeState == ABModeState.LOOP_ACTIVE


                        val abButtonText = when (abModeState) {
                            ABModeState.WAITING_FOR_A -> "A ?"
                            ABModeState.WAITING_FOR_B -> "B ?"
                            ABModeState.IDLE, ABModeState.LOOP_ACTIVE -> "A B"
                        }
                        OutlinedButton(
                            onClick = {
                                sharedScreenModel.toggleABSelectionMode()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    (isWaitingForB || isLooping) -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onError
                                }
                            ),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
                            shape = RoundedCornerShape(5.dp),
                            modifier = Modifier
                                .height(34.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = abButtonText,
                                    color = if (isWaitingForB || isLooping) Color.White else Color.Black,
                                    fontSize = MaterialTheme.typography.titleLarge.fontSize
                                )

                                Icon(
                                    imageVector = Icons.Default.Loop,
                                    contentDescription = "AB Looping",
                                    tint = if (isLooping) Color.White else Color.Black,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))

                    Column {
                        IconButton(
                            onClick = {
                                showSATBTools = !showSATBTools
                            }, modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (showSATBTools) MaterialTheme.colorScheme.primary else Color.Transparent)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.ic_mixer_satb),
                                contentDescription = "SATB",
                                tint = if (showSATBTools) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(35.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))

                    val playPauseButton = @Composable {
                        IconButton(
                            onClick = onPlayPauseClick,
                            modifier = Modifier
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                        ) {
                            Icon(
                                imageVector = if (isPause) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                contentDescription = "Play/Pause",
                                tint = Color.White
                            )
                        }
                    }

                    val selectedInstru = prefs.getInt("voice_instrument", 1)
                    val instrumentButton = @Composable {
                        IconButton(
                            onClick = {
                                isPianoSelected = !isPianoSelected
                                mediaPlayer?.changeInstru(if (isPianoSelected) selectedInstru else 16)
                            }
                        ) {
                            if (isPianoSelected) {
                                Icon(
                                    imageVector = Icons.Default.Piano,
                                    contentDescription = "Piano",
                                    tint = MaterialTheme.colorScheme.onSecondary
                                )
                            } else {
                                Icon(
                                    painter = painterResource(Res.drawable.ic_organ),
                                    contentDescription = "Orgue",
                                    tint = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.size(25.dp)
                                )
                            }
                        }
                    }

                    if (platform.startsWith("Android")) {
                        playPauseButton()
                        Spacer(modifier = Modifier.weight(1f))
                        instrumentButton()
                    } else {
                        instrumentButton()
                        Spacer(modifier = Modifier.weight(1f))
                        playPauseButton()
                    }


                    Spacer(modifier = Modifier.weight(1f))

                    if (platform.startsWith("Java")) {
                        ModernVolumeSlider(
                            volume, onVolumeChange = onVolumeChange
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Row(
                        modifier = Modifier.wrapContentWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        IconButton(
                            onClick = { expandedCtl = !expandedCtl },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = if (expandedCtl) Icons.Default.MoreHoriz else Icons.Default.MoreVert,
                                contentDescription = "More",
                                tint = MaterialTheme.colorScheme.onSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}