    package mg.dot.feufaro.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AvTimer
import androidx.compose.material.icons.filled.Church
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Piano
import androidx.compose.material.icons.filled.PianoOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SettingsVoice
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tonality
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import mg.dot.feufaro.midi.MediaPlayer
import javax.swing.Icon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MidiControlPanel(
    isPause: Boolean,
    currentPos: Float,
    volume: Float,
    duration: Float,
    onPlayPauseClick: () -> Unit,
    onSeek: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    mediaPlayer: MediaPlayer,
    modifier: Modifier = Modifier
) {
    val momo = duration.toInt() - currentPos.toInt()

    val loopState by produceState(Triple(-1L, -1L, false), mediaPlayer) {
        while(true) {
            value = mediaPlayer.getLoopState()
            delay(200)
        }
    }

    val voiceStates = mediaPlayer.getVoiceStates()
    val labels = listOf("S","A","T","B")
    val fullLabels = listOf("Soprano","Alto","Ténor","Basse")

    var tempo by remember { mutableStateOf(1.0f) }
    var currentBpm by remember { mutableStateOf(mediaPlayer.getCurrentBPM()) }
    val basseBpm = 120f
    var bpmInput by remember { mutableStateOf((basseBpm * tempo).toInt().toString()) }

    var isPianoSelected by remember { mutableStateOf(true) }

    var showBPMTools by remember { mutableStateOf(false) }
    var showInstruTools by remember { mutableStateOf(false) }
    var showSATBTools by remember { mutableStateOf(false) }
    var showVolumeTools by remember { mutableStateOf(false) }

    LaunchedEffect(tempo) {
        currentBpm = mediaPlayer.getCurrentBPM()
    }
    Column (
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .background(color = Color.Gray.copy(alpha = 0.5f), shape = RoundedCornerShape(size = 5.dp)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row (
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("${currentPos.toInt() / 1000}s", color = Color.White)
            Slider(
                value = currentPos,
                onValueChange = onSeek,
                valueRange = 0f..(if (duration > 0) duration else 1f),
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(
                    thumbColor = Color.Red,
                    activeTrackColor = Color.Green,
                    inactiveTrackColor = Color.Gray,
                    inactiveTickColor = Color(0xffb0BEC5),
                    disabledThumbColor = Color(0xff78909C),
                    disabledActiveTickColor = Color(0xff757575),
                    disabledActiveTrackColor = Color(0xffBDBDBD),
                    disabledInactiveTickColor = Color(0xff616161),
                    disabledInactiveTrackColor = Color(0xffBCAAA4),
                ),
                thumb = {
                    Box (
                        modifier = Modifier
                            .size(15.dp)
                            .background(Color.Gray, CircleShape)
                    )
                },
                track = { sliderState ->
                    SliderDefaults.Track(
                        sliderState = sliderState,
                        modifier = Modifier.height(5.dp)
                    )
                }
            )
            Text("${momo / 1000}s", color = Color.White)
        }


        Row(
            verticalAlignment = Alignment.CenterVertically
        ){




            IconButton(
                onClick = onPlayPauseClick,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (isPause) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = "Pla",
                    tint = MaterialTheme.colorScheme.primary
                )
            }

        }
        AnimatedVisibility(
            visible = showSATBTools,
            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
        ) {
            Row {
                Column (
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement. spacedBy(4.dp)
                    ) {
                        labels.forEachIndexed { index, label ->
                            FilterChip(
                                selected = voiceStates[index],
                                onClick = { mediaPlayer.toggleVoice(index) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = showInstruTools,
            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
        ) {
            Row (
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledIconToggleButton(
                    checked = isPianoSelected,
                    onCheckedChange = {
                        isPianoSelected = true;
                        mediaPlayer.changeInstru(1)
                    }
                ){
                    Icon(imageVector =  Icons.Filled.Piano, contentDescription = "Piano")
                }
                FilledIconToggleButton(
                    checked = !isPianoSelected,
                    onCheckedChange = {
                        isPianoSelected = false;
                        mediaPlayer.changeInstru(20)
                    }){
                    Icon(imageVector =  Icons.Filled.PianoOff, contentDescription = "Church Organ")
                }
            }
        }
        AnimatedVisibility(
            visible = showBPMTools,
            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ){
                Column(
                    horizontalAlignment = Alignment.Start
                ) {
                    OutlinedTextField(
                        value = bpmInput, onValueChange = { newValue ->
                        if (newValue.all { it.isDigit() } && newValue.length <= 3) {
                            bpmInput = newValue
                        }
                    }, label = { Text("BPM") }, singleLine = true, keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number, imeAction = ImeAction.Done
                    ), keyboardActions = KeyboardActions(
                        onDone = {
                            val newBpm = bpmInput.toFloatOrNull() ?: 0f
                            val newFactor = newBpm / basseBpm
                            tempo = newFactor
                            mediaPlayer.setTempo(newFactor)
                            bpmInput = (basseBpm * newFactor).toInt().toString()
                        }), modifier = Modifier.width(65.dp))
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Slider(value = tempo, onValueChange = {
                        tempo = it
                        mediaPlayer?.setTempo(it)
                        currentBpm = mediaPlayer.getCurrentBPM()
                        bpmInput = (basseBpm * it).toInt().toString()
                    }, valueRange = 0.25f..1.5f, modifier = Modifier.width(200.dp), thumb = {
                        Box(
                            modifier = Modifier.size(15.dp).background(Color.Magenta, CircleShape)
                        )
                    }, track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState, modifier = Modifier.height(5.dp)
                        )
                    })
                }
                Column(
                    horizontalAlignment = Alignment.End
                ) {
                    IconButton(onClick = {
                        tempo = 1.0f
                        mediaPlayer?.setTempo(1.0f)
                        currentBpm = mediaPlayer.getCurrentBPM()
                    }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    }
                }
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically
        ){
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val isAtStart = loopState.first == -1L
                val isWaitingForB = loopState.first != -1L && !loopState.third
                val isLooping = loopState.third

                Button(
                    onClick = {
                        when {
                            isAtStart -> mediaPlayer.setPointA()
                            isWaitingForB -> mediaPlayer.setPointB()
                            isLooping -> {
                                mediaPlayer.clearLoop()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = when {
                            (isWaitingForB || isLooping) -> Color.Red
                            else -> Color.LightGray
                        }
                    ),
                    shape = RoundedCornerShape(5.dp) ,
                    modifier = Modifier.padding(2.dp)
                    ) {
                        Text(
                            text = "A",
                            color = if (isWaitingForB || isLooping) Color.White else Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )

                        Icon(
                            imageVector = Icons.Default.Loop,
                            contentDescription = null,
                            tint = if (isLooping) Color.White else Color.Black,
                            modifier = Modifier.size(18.dp)
                        )

                        Text(
                            text = "B",
                            color = if (isLooping) Color.White else Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        showBPMTools = !showBPMTools
                    }) {
                    Icon(imageVector = Icons.Default.AvTimer, contentDescription = "Tempo")
                }
                AnimatedVisibility(visible = showBPMTools){
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                    )}
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        showInstruTools = !showInstruTools
                    }) {
                    Icon(imageVector = Icons.Default.Tune, contentDescription = "Instru")
                }
                AnimatedVisibility(visible = showInstruTools){
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                )}
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        showSATBTools = !showSATBTools
                    }) {
                    Icon(imageVector = Icons.Default.SettingsVoice, contentDescription = "SATB")
                }
                AnimatedVisibility(visible = showSATBTools){
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(3.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                )}
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = if (volume > 0) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier.width(100.dp),
                    thumb = {
                        Box(
                            modifier = Modifier.size(15.dp).background(Color.Blue, CircleShape)
                        )
                    },
                    track = { sliderState ->
                        SliderDefaults.Track(
                            sliderState = sliderState, modifier = Modifier.height(5.dp)
                        )
                    })
            }
        }
    }
}