package mg.dot.feufaro.ui

import SharedScreenModel
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.*
import kotlinx.coroutines.*
import mg.dot.feufaro.data.DrawerItem
import mg.dot.feufaro.data.getDrawerItems
import mg.dot.feufaro.getPlatform
import mg.dot.feufaro.midi.MediaPlayer
//import mg.dot.feufaro.midi.MidiPlayer
//import mg.dot.feufaro.midi.StopMidi
import mg.dot.feufaro.solfa.Solfa
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenWithDrawer(
    solfaScreenModel: SolfaScreenModel,
    sharedScreenModel: SharedScreenModel,
    qrCodeResult: String,
    onScannerButtonClick: () -> Unit,
    content: @Composable (PaddingValues) -> Unit,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val items = getDrawerItems()

    val songTitle = sharedScreenModel.songTitle.collectAsState().value
    val filteredSongs by sharedScreenModel.filteredSongs.collectAsState()
    val songKey = sharedScreenModel.songKey.collectAsState().value
    val measure = sharedScreenModel.measure.collectAsState().value

    val scrollState = rememberScrollState()
    val currentActivePath = Solfa.currentFile
    var textInput = sharedScreenModel.searchTitle.collectAsState().value

    var isSearchActive by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    var isExpanded by remember { mutableStateOf(false) }



//var isDragging by remember { mutableStateOf(false) }
//var isPlay by remember { mutableStateOf(false) }
//var isPos by remember { mutableStateOf(true) }
var isPlayMid by remember { mutableStateOf(false) }
//var currentPos by remember { mutableStateOf(0f) }
val isPlay by sharedScreenModel.isPlay.collectAsState()
val isPos by sharedScreenModel.isPos.collectAsState()
var isDragging = sharedScreenModel.isDragging
val currentPos by sharedScreenModel.currentPos.collectAsState()
val duration by sharedScreenModel.duration.collectAsState()
var midiFile = "whawyd3.mid"
var refreshTrigeer by remember { mutableStateOf(0)}

val volumelevel by sharedScreenModel.volumeLevel.collectAsState()

val player = sharedScreenModel.mediaPlayer
/*val mediaPlayer = remember(refreshTrigeer) {
    MediaPlayer(filename = midiFile, onFinished = {
        isPos = true
        isPlay = false
        currentPos = 0f
//        isPlayMid = true
        println("fin de lecture du whawyd3.mid")

    }).apply { setVolume(volumelevel) }
}*/
LaunchedEffect(isPlay, isPos) {
    if (isPlay && !isPos) {
//        while (isPlay && !isPos) {
        while (true) {
            sharedScreenModel.updateProgress()
            delay(100)
        }
    }
}

/*LaunchedEffect(isPlay, isPos, mediaPlayer) {
    if (isPlay && !isPos) {
        val d = mediaPlayer.getDuration().toFloat()
        if (d > 0) duration = d
        while (isPlay && !isPos) {
            if(!isDragging) {
                val p = mediaPlayer.getCurrentPosition().toFloat()
                if (p >= 0) currentPos = p
            }
            delay(100)
        }
    }
}*/

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        }
    }
    LaunchedEffect(Unit) {
        sharedScreenModel.loadNewSong("whawyd3.mid")
    }
    ModalNavigationDrawer(drawerState = drawerState, drawerContent = {
        SimpleDrawerContent(
            items,
            solfaScreenModel,
            sharedScreenModel,
            currentActivePath,
            drawerState,
            scope,
            onScannerButtonClick = {
                scope.launch { drawerState.close() }
                onScannerButtonClick()
            },
            onSongSelected = { newSong ->
//                mediaPlayer?.stop()
//                isPos = true
//                isPlay = false
//                currentPos = 0f
                sharedScreenModel.loadNewSong("whawyd3.mid")
//                refreshTrigeer++
            }
            )
    }, content = {
        Scaffold(contentWindowInsets = WindowInsets(0, 0, 0, 0), topBar = {
            TopAppBar(
                modifier = Modifier.height(55.dp).windowInsetsPadding(WindowInsets.statusBars), title = {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(scrollState)
                ) {
                    Text(
                        songTitle,
                        modifier = Modifier.weight(1f, fill = true),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }, navigationIcon = {
                IconButton(onClick = {
                    scope.launch { drawerState.open() }
                }) {
                    Icon(Icons.Filled.Menu, contentDescription = "Ouvrir Menu")
                }
            }, actions = {/* Text(
                                text = measure,
                                modifier = Modifier.weight(1f, fill = false),
                                fontSize = 20.sp,
                                maxLines = 2,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))*/
                Text(
                    text = songKey,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.Black,
                )
                Spacer(Modifier.width(8.dp))

            }, colors = TopAppBarColors(
                containerColor = MaterialTheme.colorScheme.primary,
                titleContentColor = MaterialTheme.colorScheme.onPrimary,
                actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                scrolledContainerColor = MaterialTheme.colorScheme.onPrimary,
            )
            )
        }, floatingActionButton = {
            Row(
                modifier = Modifier.fillMaxWidth() //horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(5.dp), horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AnimatedVisibility(
                        visible = isExpanded and !isPlayMid,
                        enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                    ) {
                        FloatingActionButton(
                            onClick = {
                                sharedScreenModel.toggleQRCodeVisibility()
                                isExpanded = false
                            }, modifier = Modifier.alpha(0.45f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode,
                                contentDescription = "share qr",
                                tint = Color.Blue
                            )
                        }
                    }


                    AnimatedVisibility(
                        visible = isExpanded and !isPlayMid,
                        enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                    ) {
                        FloatingActionButton(
                            onClick = {}, modifier = Modifier.alpha(0.45f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Print,
                                contentDescription = "Imprimer",
                                tint = Color.Blue
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                    ) {
                        FloatingActionButton(
                            onClick = {
                                isPlayMid = !isPlayMid
//                                if(isPlayMid) sharedScreenModel.stopMidi()
//                                    if(mediaPlayer.getCurrentPosition() != 0L) {
//                                        mediaPlayer?.seekTo(0)
//                                        mediaPlayer?.stop()
//                                    }
                            }, modifier = Modifier.alpha(0.45f)
                        ) {
                            Icon(
                                imageVector = if(isPlayMid) Icons.Filled.StopCircle else Icons.Filled.PlayCircle,
                                contentDescription = "Jouer",
                                tint = Color.Blue
                            )
                        }
                    }
                    if (!isPlayMid) {
                        FloatingActionButton(
                            onClick = {
                                isExpanded = !isExpanded
                                refreshTrigeer++
                                sharedScreenModel.loadNewSong("whawyd3.mid")
                            }, modifier = Modifier.alpha(0.45f)
                        ) {
                            Icon(
                                imageVector = if (isExpanded) Icons.Filled.Close else Icons.Filled.Menu,
                                contentDescription = "MenuFermer",
                                tint = Color.Blue
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = isPlayMid,
                        enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                        exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth(0.9f)
                        ) {
                            if(player != null) {
                                MidiControlPanel(
                                    isPause = isPos,
                                    currentPos = currentPos,
                                    volume = volumelevel,
                                    duration = duration,
                                    onPlayPauseClick = {
                                        sharedScreenModel.togglePlayPause()/*if(isPlay){
                                        mediaPlayer?.pause()
                                        isPlay = false
                                        isPos = true
                                    } else {
                                        if(currentPos == 0f) {
                                            mediaPlayer?.seekTo(0)
                                        }
                                        mediaPlayer?.play()
                                        mediaPlayer?.setVolume(volumelevel)
                                        isPlay = true
                                        isPos = false*/
                                    },
                                    /* if(!isPlay) {
                                         if (currentPos == 0f) mediaPlayer.seekTo(0)
                                         mediaPlayer?.play()
                                         isPlay = true
                                         isPos = false
                                     } else {
                                         mediaPlayer?.stop()
                                         isPlay = false
                                         isPos = true
                                     }*/

                                    //                                    println("je clique pause = ${sharedScreenModel.isPlay} play = ${sharedScreenModel.isPos}")
                                    //                                    if(isPos) {
                                    //                                        mediaPlayer.play()
                                    //                                        isPos = false
                                    //                                    } else {
                                    //                                        mediaPlayer.pause()
                                    //                                        isPos = true
                                    //                                    }
                                    /*if (isPlayMid) {
//                                        mediaPlayer.seekTo(0f.toLong())
                                        mediaPlayer.play()
                                        isPlayMid = false
                                    }
                                }*/
                                    onSeek = { newPos -> //                                    currentPos = newPos
                                        sharedScreenModel.setDragging(true)
                                        sharedScreenModel.seekTo(newPos)
                                        scope.launch {
                                            delay(100)
                                            sharedScreenModel.setDragging(false)
                                        }
                                        println("DrawerUI:335: mihetsika $newPos")
                                    },
                                    mediaPlayer = player,
                                    onVolumeChange = { newVolume -> //                                    volumelevel = newVolume
                                        sharedScreenModel.setVolume(newVolume)
                                        println("Changement volume $newVolume -l $volumelevel")
                                    },
                                )
                            } else {
                                Text("Sélectionner un morceau")
                            }
                            /*Row(
                                modifier = Modifier.align(Alignment.Center).padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Slider(
                                    value = currentPos,
                                    onValueChange = { newPos ->
                                        currentPos = newPos
                                        mediaPlayer?.seekTo(newPos.toLong())
                                    },
                                    valueRange = 0f..duration
                                )
                            }
                            Button(
                                onClick = {
                                    isPos = !isPos
                                    if(isPlay) mediaPlayer?.pause() else mediaPlayer?.play()
                                    if(isPos) mediaPlayer?.pause() else mediaPlayer?.play()
                                }
                            ) {
                                Text(if (isPos) "Pause" else "play Midi")
                            }*/
                        }
                    }
                }
            }

        }) { paddingValues ->

            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues).windowInsetsPadding(WindowInsets.ime)
            ) {
                content(PaddingValues(0.dp))
                if (sharedScreenModel.isQRCodeVisible.value) {
                    QRDisplay(sharedScreenModel = sharedScreenModel)
                } else {
                    if (filteredSongs.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().fillMaxHeight().align(Alignment.TopCenter)
                                .background(MaterialTheme.colorScheme.surface).border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    shape = MaterialTheme.shapes.medium
                                )
                        ) {
                            if (filteredSongs.isNotEmpty()) {
                                LazyColumn(Modifier.fillMaxSize()) {
                                    itemsIndexed(filteredSongs) { index, item ->
                                        ListItem(
                                            headlineContent = { Text(item.title) },
                                            supportingContent = { Text(item.contentTitle, maxLines = 1) },
                                            modifier = Modifier.clickable {
                                                sharedScreenModel.updateSearchTxt("")
                                                sharedScreenModel.reset()
                                                solfaScreenModel.loadFromFile(item.path)
                                                isSearchActive = false
                                            })
                                        HorizontalDivider()
                                    }
                                }
                            } else {
                                content(paddingValues)
                            }
                        }
                    }


                    Box(
                        modifier = Modifier.fillMaxSize().fillMaxWidth(0.75f).align(Alignment.Center)
                            .padding(paddingValues)
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.TopEnd).padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(

                            ) {

                                AnimatedContent(
                                    targetState = isSearchActive, label = "Search Transition"
                                ) { targetIsActive ->
                                    if (targetIsActive) {
                                        TextField(
                                            value = textInput,
                                            onValueChange = { newValue ->
                                                textInput = newValue
                                                sharedScreenModel.updateSearchTxt(newValue)
                                            },
                                            placeholder = {
                                                Text("... ...")
                                            },
                                            /*leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Search,
                                                    contentDescription = "Icône de recherche",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            },*/
                                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier.focusRequester(focusRequester).fillMaxWidth(0.45f)
                                                .border(
                                                    width = 2.dp,
                                                    color = Color.Gray,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .alpha(0.6f)
                                        )
                                    }
                                }
                            }
                            Column(

                            ) {
                                IconButton(
                                    onClick = {
                                        isSearchActive = !isSearchActive
                                        sharedScreenModel.updateSearchTxt("")
                                        textInput = ""
                                    }, modifier = Modifier.size(56.dp).alpha(0.45f).background(
                                            color = Color.Blue, shape = CircleShape
                                        )
                                ) {
                                    Icon(
                                        if(isSearchActive) Icons.Default.Close else Icons.Default.Search,
                                        contentDescription = "la recherche",
                                        tint = Color.White
                                    )
                                }
                            }

                        }
                    }


                }
            }
        }
    })
}
/*

var isPlay by mutableStateOf(false)
    private set

fun playMidi() {
    if(!isPlay) {
        isPlay = true
        MidiPlayer("whawyd3.mid") {
            isPlay = false
        }
    }
}
fun stopMidi() {
    if(isPlay) {
        StopMidi()
        isPlay = false
    }
}*/
