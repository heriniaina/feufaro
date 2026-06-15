package mg.dot.feufaro.ui

import SharedScreenModel
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mg.dot.feufaro.pdf.PrintSettings
import mg.dot.feufaro.pdf.defaultPrintSettings
import mg.dot.feufaro.pdf.rememberPdfExportAction
import mg.dot.feufaro.solfa.Solfa
import mg.dot.feufaro.solfa.Transpose
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenWithDrawer(
    solfaScreenModel: SolfaScreenModel,
    sharedScreenModel: SharedScreenModel,
    qrCodeResult: String,
    onScannerButtonClick: () -> Unit,
    solfaScrollState: ScrollState,
    content: @Composable (PaddingValues) -> Unit,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showSettingsDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val items by sharedScreenModel.drawerItems.collectAsState()

    val songTitle = sharedScreenModel.songTitle.collectAsState().value
    val filteredSongs by sharedScreenModel.filteredSongs.collectAsState()
    val songKey = sharedScreenModel.songKey.collectAsState().value
    val measure = sharedScreenModel.measure.collectAsState().value
    val stanza = sharedScreenModel.stanza.collectAsState().value
    val nbStanzas = sharedScreenModel.nbStanzas.collectAsState().value
    val songAuthor = sharedScreenModel.songAuthor.collectAsState().value
    val songComposer = sharedScreenModel.songComposer.collectAsState().value
    val songRhythm = sharedScreenModel.songRhythm.collectAsState().value

    val scrollState = rememberScrollState()
    val currentActivePath = Solfa.currentFile
    var textInput = sharedScreenModel.searchTitle.collectAsState().value

    val isSearchActive by sharedScreenModel.showSearchMenu.collectAsState()
    val focusRequester = remember { FocusRequester() }

    val isExpanded by sharedScreenModel.expandedFAB.collectAsState()
    val showMidiCtrl by sharedScreenModel.showMidiCtrl.collectAsState()

    val isPlay by sharedScreenModel.isPlay.collectAsState()
    val isPos by sharedScreenModel.isPos.collectAsState()
    var isDragging = sharedScreenModel.isDragging
    val currentPos by sharedScreenModel.currentPos.collectAsState()
    val duration by sharedScreenModel.duration.collectAsState()
    val midiFile = "whawyd3.mid" //What do we gain by all our hard work?
    var refreshTrigeer by remember { mutableStateOf(0)}

    val volumelevel by sharedScreenModel.volumeLevel.collectAsState()

    val player = sharedScreenModel.mediaPlayer
    LaunchedEffect(isPlay, isPos) {
        if (isPlay && !isPos) {
            while (true) {
                sharedScreenModel.updateProgress()
                delay(100)
            }
        }
    }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        }
    }
    val fileContent = sharedScreenModel.fileContent.value ?: ""
    LaunchedEffect(Unit) {
        if(fileContent == "") {
            sharedScreenModel.loadNewSong("$midiFile")
        }
    }
    val isEditMode by sharedScreenModel.modeEditor.collectAsState()
    LaunchedEffect(isEditMode) {
        if(isEditMode) {
            drawerState.close()
        }
    }
    val currentActiveFilePath = sharedScreenModel.activeFilePath.value
    val fileName = currentActiveFilePath.substringAfterLast('/')

    var sourceTitle = sharedScreenModel.songTitle.value
    val originalPath = remember(sourceTitle) {
        if (!currentActiveFilePath.contains("_tmp") && !currentActiveFilePath.contains("/tmp/")) {
            currentActiveFilePath
        } else {
            currentActiveFilePath
        }
    }

    var sourceContent = sharedScreenModel.fileContent.value ?: ""
    var codeContent by remember { mutableStateOf(sourceContent?: "") }
    LaunchedEffect(sourceContent) {
        codeContent = sourceContent
    }
    val saveLauncher = rememberFileSaveLauncher { chosenPath ->
        if (chosenPath != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    delay(500)
                    val tempDir = System.getProperty("java.io.tmpdir")

                    val sourceFileName = File(currentActiveFilePath).name
                    val sourceFile = File(tempDir, sourceFileName)

                    if (sourceFile.exists() && sourceFile.isFile) {
                        val data = sourceFile.readBytes()

                        if (data.isNotEmpty()) {
                            solfaScreenModel.fileRepository.saveLocalFile(chosenPath, data)

                            withContext(Dispatchers.Main) {
                                println("Succès : ${data.size} octets copiés vers $chosenPath")
                                solfaScreenModel.loadExternalFile(chosenPath)
                            }
                        } else {
                            println("Erreur : Le fichier source dans /tmp est vide.")
                        }
                    } else {
                        println("Erreur : Fichier source introuvable à l'adresse ${sourceFile.path} ${sourceFile.absolutePath}")
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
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
                sharedScreenModel.loadNewSong("$midiFile")
            },
            onSettingsCheck = {
                showSettingsDialog = true
            }
        )
    }, content = {
        val scope = rememberCoroutineScope()
        var showPrintSettings by remember { mutableStateOf(false) }
        var pendingPrintSettings by remember { mutableStateOf<PrintSettings?>(null) }

        val pdfExportAction: (PrintSettings) -> Unit = rememberPdfExportAction(
            scope = scope,
            fileRepository = solfaScreenModel.fileRepository,
            gridData = sharedScreenModel.currentGridData,
            songTitle = songTitle,
            measure = measure,
            stanza = stanza,
            nbStanza = nbStanzas,
            songKey = songKey,
            songAut = songAuthor,
            songComp = songComposer,
            songRythm = songRhythm
        )

        if (showPrintSettings) {
            PrintSettingsDialog(
                initialSettings = defaultPrintSettings(),
//                nbStanza = nbStanzas,
                onDismiss = { showPrintSettings = false },
                onConfirm = { settings ->
                    showPrintSettings = false
                    pdfExportAction(settings)
                }
            )
        }
        if (showSettingsDialog) {
            Settings(
                onDismissRequest = {
                    showSettingsDialog = false
                }
            )
        }
        val favoritePaths by sharedScreenModel.playlistItems.collectAsState()
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing, topBar = {
            TopAppBar(
                modifier = Modifier.height(55.dp).windowInsetsPadding(WindowInsets.safeDrawing),
                title = {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(scrollState),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row {
                            Text(
                                songTitle,
                                modifier = Modifier.weight(1f, fill = true),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }, navigationIcon = {
                    IconButton(onClick = {
                        scope.launch { drawerState.open() }
                    }) {
                        Icon(Icons.Filled.Menu, contentDescription = "Ouvrir Menu")
                    }
                }, actions = {
                    var tempInterval by remember(fileContent) { mutableStateOf(0) }
                    var isEyeVisible by remember { mutableStateOf(false) }
                    val keysOrder = Transpose.keyToNumber
                    val songKeyIndex = keysOrder.indexOf(songKey).takeIf { it != -1 } ?: 0
                    val rawKeyIndex = (songKeyIndex + tempInterval) % 12
                    val tempUiKey = keysOrder[if (rawKeyIndex < 0) rawKeyIndex + 12 else rawKeyIndex]
                    val appliedInterval by sharedScreenModel.transpositionInterval.collectAsState()
                    val isPendingChange = tempInterval != appliedInterval
                    val isCurrentlyTransposed = appliedInterval != 0

                    Box(
                        modifier = Modifier.padding(end = 16.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Row(
                            modifier = Modifier.fillMaxHeight(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tempUiKey,
                                fontSize = 25.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                color = if (isCurrentlyTransposed && !isPendingChange) Color(0xFFFFD700) else Color.White,
                                modifier = Modifier
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        isEyeVisible = !isEyeVisible
                                    }
                                    .width(45.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isEyeVisible,
                            onDismissRequest = { isEyeVisible = false },
                            containerColor = Color(0xFF2C3135).copy(alpha = 0.75f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                /* < = > */
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    /* < */
                                    val currentIndex = keysOrder.indexOf(tempUiKey).takeIf { it != -1 } ?: 0
                                    val targetKeyLeft = keysOrder[(currentIndex - 1 + 12) % 12]

                                    TooltipBox(
                                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                        tooltip = { PlainTooltip(containerColor = Color.DarkGray, contentColor = Color.White) { Text(targetKeyLeft, fontSize = 12.sp) } },
                                        state = rememberTooltipState()
                                    ) {
                                        IconButton(
                                            modifier = Modifier.size(36.dp),
                                            onClick = { tempInterval-- }
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        }
                                    }

                                    val centralIcon = if (isPendingChange) Icons.Filled.Check else Icons.Filled.SwapHoriz
                                    val centralTint = if (isPendingChange) Color(0xFFFFD700) else Color.White
                                    val tooltipText = if (isPendingChange) "Transposer en $tempUiKey" else if (isCurrentlyTransposed) "Revenir en $songKey" else "Transposer"

                                    TooltipBox(
                                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                        tooltip = {
                                            PlainTooltip(containerColor = Color.DarkGray, contentColor = Color.White) { Text(text = tooltipText, fontSize = 12.sp) }
                                        },
                                        state = rememberTooltipState()
                                    ) {
                                        IconButton(
                                            modifier = Modifier.size(36.dp),
                                            onClick = {
                                                if (!isPendingChange && isCurrentlyTransposed) {
                                                    tempInterval = 0
                                                    sharedScreenModel.setTranspositionInterval(0)
                                                } else {
                                                    sharedScreenModel.setTranspositionInterval(tempInterval)
                                                }
                                                solfaScreenModel.loadFromFile(sharedScreenModel.activeFilePath.value)
                                                isEyeVisible = false
                                            }
                                        ) {
                                            Icon(
                                                imageVector = centralIcon,
                                                contentDescription = null,
                                                tint = centralTint
                                            )
                                        }
                                    }

                                    /* > */
                                    val targetKeyRight = keysOrder[(currentIndex + 1) % 12]
                                    TooltipBox(
                                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                        tooltip = { PlainTooltip(containerColor = Color.DarkGray, contentColor = Color.White) { Text(targetKeyRight, fontSize = 12.sp) } },
                                        state = rememberTooltipState()
                                    ) {
                                        IconButton(
                                            modifier = Modifier.size(36.dp),
                                            onClick = { tempInterval++ }
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = null,
                                                tint = Color.White
                                            )
                                        }
                                    }
                                }

                                val cIndex = keysOrder.indexOf("C")
                                val intervalToC = if (cIndex != -1) cIndex - songKeyIndex else 0

                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                    tooltip = {
                                        PlainTooltip(containerColor = Color.DarkGray, contentColor = Color.White) { Text(text = "Transposer en Do (C)", fontSize = 12.sp) }
                                    },
                                    state = rememberTooltipState()
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            tempInterval = intervalToC
                                            sharedScreenModel.setTranspositionInterval(intervalToC)
                                            solfaScreenModel.loadFromFile(sharedScreenModel.activeFilePath.value)
                                            isEyeVisible = false
                                        },
                                        modifier = Modifier.fillMaxWidth().height(36.dp),
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFFD700).copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFFFD700))
                                    ) {
                                        Text(
                                            text = "Transposer en C",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                    if (isEditMode) {
                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                        ) {
                            FloatingActionButton(
                                onClick = {
                                    scope.launch {
                                        codeContent = sourceContent

                                        withContext(Dispatchers.Main) {
                                            solfaScreenModel.loadExternalFile(originalPath)
                                        }
                                    }
                                }, modifier = Modifier.alpha(0.45f)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Default.Undo,
                                    contentDescription = null,
                                    tint = Color.Blue
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                        ) {
                            FloatingActionButton(
                                onClick = {
                                    scope.launch {
                                        try {
                                            val initialDir = solfaScreenModel.fileRepository.getAppPublicFolder().absolutePath
                                            saveLauncher.launch(fileName, initialDir)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                }, modifier = Modifier.alpha(0.45f)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.SaveAs,
                                    contentDescription = null,
                                    tint = Color.Blue
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = true,
                            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                        ) {
                            FloatingActionButton(
                                onClick = {
                                    sharedScreenModel.toggleEditorMode(false)
                                }, modifier = Modifier.alpha(0.45f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                    tint = Color.Blue
                                )
                            }
                        }
                    } else {
                        AnimatedVisibility(
                            visible = isExpanded and !showMidiCtrl,
                            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                        ) {
                            Row {
                                Column {
                                    FloatingActionButton(
                                        onClick = {
                                            sharedScreenModel.descGridCount(1)
                                        }, modifier = Modifier.size(30.dp).alpha(0.45f)
                                    ) {
                                        Icon(
                                            Icons.Default.Remove,
                                            contentDescription = null,
                                            tint = Color.Blue
                                        )
                                    }
                                }
                                Column {
                                    FloatingActionButton(
                                        onClick = {
                                            sharedScreenModel.addGridCount(1)
                                        }, modifier = Modifier.size(30.dp).alpha(0.45f)
                                    ) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = null,
                                            tint = Color.Blue
                                        )
                                    }
                                }
                            }
                        }
                        AnimatedVisibility(
                            visible = isExpanded and !showMidiCtrl,
                            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                        ) {
                            FloatingActionButton(
                                onClick = {
                                    sharedScreenModel.toggleQRCodeVisibility()
                                    sharedScreenModel.setExpandedFAB(false)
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
                            visible = isExpanded and !showMidiCtrl,
                            enter = fadeIn() + scaleIn() + slideInVertically { it / 2 },
                            exit = fadeOut() + scaleOut() + slideOutVertically { it / 2 }
                        ) {
                            FloatingActionButton(
                                onClick = {
                                    showPrintSettings = !showPrintSettings
                                }, modifier = Modifier.alpha(0.45f)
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
                                    sharedScreenModel.setMidiCtrl(!showMidiCtrl)
                                }, modifier = Modifier.alpha(0.45f)
                            ) {
                                Icon(
                                    imageVector = if(showMidiCtrl) Icons.Filled.StopCircle else Icons.Filled.PlayCircle,
                                    contentDescription = "Jouer",
                                    tint = Color.Blue
                                )
                            }
                        }
                        if (!showMidiCtrl) {
                            FloatingActionButton(
                                onClick = {
                                    sharedScreenModel.setExpandedFAB(!isExpanded)
                                    refreshTrigeer++
                                    sharedScreenModel.loadNewSong("$midiFile")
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
                            visible = showMidiCtrl,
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
                                        solfaScrollState,
                                        onPlayPauseClick = {
                                            sharedScreenModel.togglePlayPause()
                                        },
                                        onSeek = { newPos ->
                                            sharedScreenModel.setDragging(true)
                                            sharedScreenModel.seekTo(newPos)
                                            scope.launch {
                                                delay(100)
                                                sharedScreenModel.setDragging(false)
                                            }
                                            //println("DrawerUI:335: mihetsika $newPos")
                                        },
                                        mediaPlayer = player,
                                        onVolumeChange = { newVolume ->
                                            sharedScreenModel.setVolume(newVolume)
//                                        println("Changement volume $newVolume -l $volumelevel")
                                        },
                                        onVoiceVolumeChange = { index, volume ->
                                            player?.updateVoiceVolume(index, volume)
                                        }
                                    )
                                } else {
                                    Text("Sélectionner un morceau")
                                }
                            }
                        }
                    }
                }
            }
        }) { paddingValues ->

            Box(
                modifier = Modifier.fillMaxSize().padding(paddingValues).consumeWindowInsets(paddingValues).windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))
            ) {
                content(PaddingValues(0.dp))
                if (sharedScreenModel.isQRCodeVisible.value) {
                    QRDisplay(
                        sharedScreenModel = sharedScreenModel,
                        fileRepository = solfaScreenModel.fileRepository
                    )
                } else {
                    if (filteredSongs.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(0.75f).align(Alignment.TopCenter)
                                .background(MaterialTheme.colorScheme.surface).border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant,
                                    shape = MaterialTheme.shapes.medium
                                )
                        ) {
                            if (filteredSongs.isNotEmpty()) {
                                val sortedSongs = remember(filteredSongs) {
                                    filteredSongs.sortedBy { item ->
                                        item.path.startsWith("assets://")
                                    }
                                }
                                LazyColumn(Modifier.fillMaxSize()) {
                                    itemsIndexed(sortedSongs, key = {_, item -> item.path}) { index, item ->
                                        val isFavorite = favoritePaths.contains(item)
                                        ListItem(
                                            leadingContent = {
                                                Icon(
                                                    imageVector = if(item.path.startsWith("assets://")) Icons.Default.ArrowDropDownCircle else Icons.Default.Folder,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            },
                                            headlineContent = { Text(item.title) },
                                            supportingContent = { Text(item.contentTitle, maxLines = 1) },
                                            trailingContent = {
                                                IconButton(
                                                    onClick = { sharedScreenModel.toggleFavorite(item.path) },
                                                    modifier = Modifier.size(25.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Star,
                                                        contentDescription = null,
                                                        tint = if (!isFavorite) Color.LightGray else Color(0xFFFFD700)
                                                    )
                                                }
                                            },
                                            modifier = Modifier.clickable {
                                                sharedScreenModel.updateSearchTxt("")
                                                sharedScreenModel.reset()
                                                solfaScreenModel.loadFromFile(item.path)
                                                sharedScreenModel.stopMidi()
                                                sharedScreenModel.seekTo(0f)
                                                sharedScreenModel.setTranspositionInterval(0)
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
                            .padding(paddingValues).windowInsetsPadding(WindowInsets.safeDrawing)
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
                            if(!isEditMode) {
                                Column {
                                    IconButton(
                                        onClick = {
                                            sharedScreenModel.showSearchMenu(!isSearchActive)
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
        }
    })
}