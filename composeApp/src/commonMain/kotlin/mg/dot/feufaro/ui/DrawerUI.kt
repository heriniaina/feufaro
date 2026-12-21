package mg.dot.feufaro.ui

import SharedScreenModel
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.annotation.InternalVoyagerApi
import cafe.adriel.voyager.navigator.internal.BackHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mg.dot.feufaro.data.ActivePlaylistSong
import mg.dot.feufaro.data.DrawerItem
import mg.dot.feufaro.getPlatform
import mg.dot.feufaro.midi.FMediaPlayer
import mg.dot.feufaro.pdf.PrintSettings
import mg.dot.feufaro.pdf.defaultPrintSettings
import mg.dot.feufaro.pdf.rememberPdfExportAction
import mg.dot.feufaro.provideSettings
import mg.dot.feufaro.solfa.Solfa
import mg.dot.feufaro.solfa.Transpose
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import java.io.File


@OptIn(ExperimentalMaterial3Api::class, InternalVoyagerApi::class)
@Composable
fun MainScreenWithDrawer(
    solfaScreenModel: SolfaScreenModel,
    sharedScreenModel: SharedScreenModel,
    qrCodeResult: String,
    solfaScrollState: ScrollState,
    content: @Composable (PaddingValues) -> Unit,
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showPlaylistDialog by remember { mutableStateOf(false) }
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
    val isSearchActive by sharedScreenModel.showSearchMenu.collectAsState()
    val focusRequester = remember { FocusRequester() }

    val isExpanded by sharedScreenModel.expandedFAB.collectAsState()
    val showMidiCtrl by sharedScreenModel.showMidiCtrl.collectAsState()
    var isShareExpanded by remember { mutableStateOf(false) }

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

    val isFullScreenEnabled by sharedScreenModel.isFullScreen.collectAsState()
    val fullscreenController = LocalFullscreenController.current
    val isImeVisible = WindowInsets.ime.asPaddingValues().calculateBottomPadding() > 0.dp

    LaunchedEffect(isFullScreenEnabled, isSearchActive, isImeVisible) {
        if (!isImeVisible) {
            fullscreenController(isFullScreenEnabled)
        }
    }

    val fileContent = sharedScreenModel.fileContent.value ?: ""
    LaunchedEffect(Unit) {
        if(fileContent == "") {
            sharedScreenModel.loadNewSong(midiFile)
        }
    }
    val isEditMode by sharedScreenModel.modeEditor.collectAsState()
    val createMode by sharedScreenModel.createMode.collectAsState()
    LaunchedEffect(isEditMode || createMode) {
        if(isEditMode || createMode) {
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

    val isQrVisible = sharedScreenModel.isQRCodeVisible.value
    val qrData = sharedScreenModel.qrData.value

    val sharedInteractionSource = remember { MutableInteractionSource() }

    LaunchedEffect(drawerState.isOpen) {
        if (drawerState.isOpen) {
            sharedScreenModel.loadItems()
        }
    }
    val density = LocalDensity.current
    var keyboardHeightDp by remember { mutableStateOf(0.dp) }

    BackHandler(enabled = isSearchActive) {
        sharedScreenModel.showSearchMenu(false)
    }
    BackHandler(enabled = showMidiCtrl) {
        sharedScreenModel.setMidiCtrl(false)
    }
    BackHandler(enabled = isQrVisible) {
        sharedScreenModel.toggleQRCodeVisibility()
        sharedScreenModel.hideQRCode()
    }
    BackHandler(enabled = (!showMidiCtrl && isExpanded)) {
        sharedScreenModel.setExpandedFAB(!isExpanded)
    }
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val playlistActive by sharedScreenModel.playlistActive.collectAsState()
    ModalNavigationDrawer(drawerState = drawerState, gesturesEnabled = playlistActive == null, drawerContent = {
        SimpleDrawerContent(
            items,
            solfaScreenModel,
            sharedScreenModel,
            currentActivePath,
            drawerState,
            scope,
            onSongSelected = { newSong ->
                sharedScreenModel.loadNewSong("$midiFile")
            },
            onPlaylistSreen = {
                showPlaylistDialog = true
            },
            onSettingsCheck = {
                showSettingsDialog = true
            },
            onAboutCheck = {
                showAboutDialog = true
            }
        )
    }, content = {
        var showPrintSettings by remember { mutableStateOf(false) }
        //var pendingPrintSettings by remember { mutableStateOf<PrintSettings?>(null) }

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
        val platform = getPlatform()
        val isAndroid = platform.name.startsWith("Android")

        if (showPrintSettings) {
            PrintSettingsDialog(
                initialSettings = defaultPrintSettings(),
                totalStanzas = nbStanzas,
                onDismiss = { showPrintSettings = false },
                onConfirm = { settings ->
                    showPrintSettings = false
                    pdfExportAction(settings)
                }
            )
        }

        var expandedDropdown by remember { mutableStateOf(false) }
        if (showSettingsDialog) {
            Settings(
                sharedScreenModel = sharedScreenModel,
                onDismissRequest = {
                    showSettingsDialog = false
                },
                expandedDropdown,
                isAndroid
            )
        }
        if (showAboutDialog) {
            AboutDialog(onDismiss = { showAboutDialog = false })
        }

        LaunchedEffect(Unit) {
            sharedScreenModel.loadPlaylists()
        }

        val playlistNames by sharedScreenModel.playlistNames.collectAsState()
        val selectedPlaylist by sharedScreenModel.selectedPlaylist.collectAsState()
        val currentPlaylistRawText by sharedScreenModel.currentPlaylistRawText.collectAsState()

        if (showPlaylistDialog) {
            PlaylistDialog(
                playlistNames = playlistNames,
                selectedPlaylist = selectedPlaylist,
                onSelectPlaylist = { selected ->
                    scope.launch { sharedScreenModel.selectPlaylist(selected) }
                },
                onNewPlaylist = { newName ->
                    scope.launch { sharedScreenModel.createPlaylist(newName) }
                },
                onRenamePlaylist = { oldName, newName ->
                    scope.launch { sharedScreenModel.renamePlaylist(oldName, newName) }
                },
                onDeletePlaylist = { playlistName ->
                    scope.launch {
                        sharedScreenModel.deletePlaylist(playlistName)
                    }
                },
                initialRawText = currentPlaylistRawText,
                drawerItems = items,
                onAddFromLibrary = { },
                onSave = { updatedRawText ->
                    scope.launch {
                        sharedScreenModel.savePlaylist(selectedPlaylist, updatedRawText)
                        showPlaylistDialog = false
                    }
                },
                onPlay = { updatedRawText ->
                    scope.launch {
                        sharedScreenModel.savePlaylist(selectedPlaylist, updatedRawText)
                        sharedScreenModel.selectPlaylist(selectedPlaylist)

                        val songs = parseRawTextToEntries(updatedRawText).mapNotNull { entry ->
                            val song = findMatchingSong(entry.query, items) ?: return@mapNotNull null
                            ActivePlaylistSong(
                                path = song.path,
                                stanzas = parseVerses(entry.verseStr)?.sorted() ?: emptyList()
                            )
                        }
                        val firstPath = sharedScreenModel.startPlaylist(songs)

                        showPlaylistDialog = false

                        if (firstPath != null) {
                            sharedScreenModel.reset()
                            solfaScreenModel.loadFromFile(firstPath)
                            sharedScreenModel.loadNewSong(midiFile)
                        }
                    }
                },
                onShare = {
                    scope.launch {
                        sharedScreenModel.selectPlaylist(selectedPlaylist)
                        val rawText = sharedScreenModel.currentPlaylistRawText.value
                        sharedScreenModel.showPlaylistQRCode(selectedPlaylist, rawText)
                        drawerState.close()
                    }
                },
                onDismiss = { showPlaylistDialog = false }
            )
        }

        val playlists by sharedScreenModel.playlistsUi.collectAsState()
        val lastPlaylistPaths = remember(playlists) {
            playlists.lastOrNull()
                ?.songs
                ?.flatMap { listOfNotNull(it.entry.path, it.item?.path) }
                ?.toSet()
                ?: emptySet()
        }
        val favoritePaths by sharedScreenModel.favItems.collectAsState()

        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        var isNumericKeyboard by remember { mutableStateOf(true) }
        var isCustomKeyboardVisible by remember { mutableStateOf(true) }
        var isScrollKeyboardGuard by remember { mutableStateOf(false) }
        var scrollGuardToken by remember { mutableStateOf(0) }

        val hideSearchKeyboards: () -> Unit = {
            isCustomKeyboardVisible = false
            keyboardController?.hide()
            scrollGuardToken++
            val token = scrollGuardToken
            isScrollKeyboardGuard = true
            scope.launch {
                delay(60)
                keyboardController?.hide()
                delay(740)
                if (scrollGuardToken == token) isScrollKeyboardGuard = false
            }
        }

        val toggleNumericKeyboard: () -> Unit = {
            isNumericKeyboard = !isNumericKeyboard
            isCustomKeyboardVisible = true
            if (!isNumericKeyboard) {
                scope.launch {
                    delay(50)
                    focusRequester.requestFocus()
                    keyboardController?.show()
                }
            }
        }

        LaunchedEffect(isNumericKeyboard, isCustomKeyboardVisible, isSearchActive) {
            if (isSearchActive && isCustomKeyboardVisible) {
                if (isAndroid && isNumericKeyboard) keyboardController?.hide() else keyboardController?.show()
            } else {
                keyboardController?.hide()
            }
        }

        val solfaKeyboardState = remember { SolfaKeyboardState() }
        val searchTitleFlow by sharedScreenModel.searchTitle.collectAsState()
        var textInput by remember { mutableStateOf(TextFieldValue(searchTitleFlow, TextRange(searchTitleFlow.length))) }

        LaunchedEffect(searchTitleFlow) {
            if (searchTitleFlow != textInput.text) {
                textInput = TextFieldValue(searchTitleFlow, TextRange(searchTitleFlow.length))
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val totalScreenWidth = maxWidth
            val totalScreenHeight = maxHeight
            val prefs = remember { provideSettings() }
            val rotationMode = prefs.getString("screen_rotation_mode", "LANDSCAPE")
            val isLandscape = when (rotationMode) {
                "LANDSCAPE" -> true
                "PORTRAIT" -> false
                "AUTO" -> maxWidth > maxHeight
                else -> true
            }
            val isAndroidLandscape = isAndroid && isLandscape

            val isCustomKeyboardShown = isSearchActive && isAndroid && isNumericKeyboard && isCustomKeyboardVisible
            val searchOverlayBottomPadding by animateDpAsState(
                targetValue = /*if (isCustomKeyboardShown) keyboardHeightDp else*/ 0.dp,
                label = "searchOverlayBottomPadding"
            )

            LaunchedEffect(isAndroidLandscape) {
                if (isAndroidLandscape) fullscreenController(true)
            }

            val layoutDirection = LocalLayoutDirection.current
            val displayCutoutInsets = WindowInsets.displayCutout
            val leftCutoutWidth = displayCutoutInsets.asPaddingValues().calculateLeftPadding(layoutDirection)
            val navigationBarsInsets = WindowInsets.navigationBars
            val rightNavBarWidth = navigationBarsInsets.asPaddingValues().calculateEndPadding(layoutDirection)

            val topAppBarHeight = if (isAndroid) {
                if(isLandscape) {
                    55.dp
                } else {
                    if (isFullScreenEnabled) 70.dp else 80.dp
                }
            } else {
                50.dp
            }

            CompositionLocalProvider(LocalSolfaKeyboardState provides solfaKeyboardState) {
                Scaffold(
                    contentWindowInsets = if (isFullScreenEnabled) {
                        WindowInsets(0, 0, 0, 0)
                    } else {
                        if (!isLandscape) {
                            WindowInsets.safeDrawing
                        } else {
                            WindowInsets(0, 0, 0, 0)
                        }
                    },
                    topBar = {
                        if (!isAndroidLandscape || isSearchActive) {
                            MainTopBar(
                                modifier = Modifier.height(topAppBarHeight),
                                isSearchActive = isSearchActive,
                                isLandscape = isLandscape,
                                textInput = textInput,
                                onTextChanged = { newValue ->
                                    textInput = newValue
                                    sharedScreenModel.updateSearchTxt(newValue.text)
                                },
                                isAndroid = isAndroid,
                                isNumericKeyboard = isNumericKeyboard,
                                onToggleNumericKeyboard = toggleNumericKeyboard,
                                onClearSearch = {
                                    textInput = TextFieldValue("", TextRange.Zero)
                                    sharedScreenModel.updateSearchTxt("")
                                },
                                onEnableNumericClick = {
                                    isCustomKeyboardVisible = true
                                },
                                songTitle = songTitle,
                                scrollState = scrollState,
                                focusRequester = focusRequester,
                                onFieldFocused = {
                                    if (isScrollKeyboardGuard) {
                                        scope.launch {
                                            delay(30)
                                            keyboardController?.hide()
                                        }
                                    }
                                },
                                sharedInteractionSource = sharedInteractionSource,
                                onOpenDrawer = { scope.launch { drawerState.open() } },
                                isQrVisible = isQrVisible,
                                isAndroidLandscape = isAndroidLandscape,
                                songKey = songKey,
                                fileContent = fileContent,
                                sharedScreenModel = sharedScreenModel,
                                solfaScreenModel = solfaScreenModel
                            )
                        }
                    },
                    floatingActionButton = {
                        if (!isAndroidLandscape) {
                            MainFloatingActionButtons(
                                isEditMode = isEditMode,
                                isQrVisible = isQrVisible,
                                showMidiCtrl = showMidiCtrl,
                                isExpanded = isExpanded,
                                isSearchActive = isSearchActive,
                                isShareExpanded = isShareExpanded,
                                onToggleShareExpanded = { isShareExpanded = !isShareExpanded },
                                onUndoEdit = {
                                    scope.launch {
                                        codeContent = sourceContent
                                        withContext(Dispatchers.Main) { solfaScreenModel.loadExternalFile(originalPath) }
                                    }
                                },
                                onSaveEdit = {
                                    scope.launch {
                                        try {
                                            val initialDir = solfaScreenModel.fileRepository.getAppPublicFolder().absolutePath
                                            saveLauncher.launch(fileName, initialDir)
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }
                                    }
                                },
                                onCloseEdit = { sharedScreenModel.toggleEditorMode(false) },
                                onDescGrid = { sharedScreenModel.descGridCount(1) },
                                onAddGrid = { sharedScreenModel.addGridCount(1) },
                                onToggleSearch = {
                                    sharedScreenModel.showSearchMenu(true)
                                    isCustomKeyboardVisible = true
                                    scope.launch {
                                        delay(100)
                                        focusRequester.requestFocus()
                                    }
                                    sharedScreenModel.setExpandedFAB(!isExpanded)
                                },
                                onToggleQRCode = {
                                    sharedScreenModel.toggleQRCodeVisibility()
                                    sharedScreenModel.setExpandedFAB(false)
                                    isShareExpanded = false
                                },
                                onTogglePrint = { showPrintSettings = !showPrintSettings; isShareExpanded = false },
                                onExportMidi = {
                                    isShareExpanded = false
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            try {
                                                val cleanS = songTitle.replace(' ', '_')
                                                val exportName = "${cleanS.ifEmpty { "partition" }}.mid"
                                                val savedPath = solfaScreenModel.fileRepository.pickSavePath(defaultName = exportName, title = "Enregistrer le fichier MIDI")
                                                if (!savedPath.isNullOrEmpty()) {
                                                    val transpositionInterval = sharedScreenModel.transpositionInterval.value
                                                    val bpm = sharedScreenModel.getBpmFlow().value ?: 120f
                                                    solfaScreenModel.generateMidiFile(bpm, savedPath, transpositionInterval)
                                                }
                                            } catch (e: Exception) { e.printStackTrace() }
                                        }
                                    }
                                },
                                onToggleMidiCtrl = { sharedScreenModel.setMidiCtrl(!showMidiCtrl) },
                                onToggleExpandedFAB = {
                                    sharedScreenModel.setExpandedFAB(!isExpanded)
                                    refreshTrigeer++
                                    sharedScreenModel.loadNewSong(midiFile)
                                },
                                player = player,
                                isPos = isPos,
                                currentPos = currentPos,
                                volumelevel = volumelevel,
                                duration = duration,
                                solfaScrollState = solfaScrollState,
                                sharedScreenModel = sharedScreenModel,
                                scope = scope
                            )
                        } else {
                            LandscapeFloatingActionButtons(
                                isEditMode = isEditMode,
                                isQrVisible = isQrVisible,
                                showMidiCtrl = showMidiCtrl,
                                isExpanded = isExpanded,
                                isSearchActive = isSearchActive,
                                isShareExpanded = isShareExpanded,
                                leftCutoutWidth = leftCutoutWidth,
                                onToggleShareExpanded = { isShareExpanded = !isShareExpanded },
                                onUndoEdit = {
                                    scope.launch {
                                        codeContent = sourceContent
                                        withContext(Dispatchers.Main) { solfaScreenModel.loadExternalFile(originalPath) }
                                    }
                                },
                                onSaveEdit = {
                                    scope.launch {
                                        try {
                                            val initialDir = solfaScreenModel.fileRepository.getAppPublicFolder().absolutePath
                                            saveLauncher.launch(fileName, initialDir)
                                        } catch (e: Exception) { e.printStackTrace() }
                                    }
                                },
                                onCloseEdit = { sharedScreenModel.toggleEditorMode(false) },
                                onDescGrid = { sharedScreenModel.descGridCount(1) },
                                onAddGrid = { sharedScreenModel.addGridCount(1) },
                                onToggleQRCode = {
                                    sharedScreenModel.toggleQRCodeVisibility()
                                    sharedScreenModel.setExpandedFAB(false)
                                    isShareExpanded = false
                                },
                                onTogglePrint = { showPrintSettings = !showPrintSettings; isShareExpanded = false },
                                onExportMidi = {
                                    isShareExpanded = false
                                    scope.launch {
                                        withContext(Dispatchers.IO) {
                                            try {
                                                val cleanS = songTitle.replace(' ', '_')
                                                val exportName = "${cleanS.ifEmpty { "partition" }}.mid"
                                                val savedPath = solfaScreenModel.fileRepository.pickSavePath(defaultName = exportName, title = "Enregistrer le fichier MIDI")
                                                if (!savedPath.isNullOrEmpty()) {
                                                    val transpositionInterval = sharedScreenModel.transpositionInterval.value
                                                    val bpm = sharedScreenModel.getBpmFlow().value ?: 120f
                                                    solfaScreenModel.generateMidiFile(bpm, savedPath, transpositionInterval)
                                                }
                                            } catch (e: Exception) { e.printStackTrace() }
                                        }
                                    }
                                },
                                onToggleMidiCtrl = { sharedScreenModel.setMidiCtrl(!showMidiCtrl) },
                                onToggleExpandedFAB = { sharedScreenModel.setExpandedFAB(false) },
                                player = player,
                                isPos = isPos,
                                currentPos = currentPos,
                                volumelevel = volumelevel,
                                duration = duration,
                                solfaScrollState = solfaScrollState,
                                sharedScreenModel = sharedScreenModel,
                                scope = scope
                            )
                        }
                    }
                ) { paddingValues ->
                    if (isAndroidLandscape) {
                        Row(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
                            // Colonne Gauche Paysage
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(maxOf(leftCutoutWidth, 48.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                                    .padding(top = if(isFullScreenEnabled) 0.dp else 20.dp ,bottom = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                IconButton(onClick = { scope.launch { drawerState.open() } }, modifier = Modifier.size(50.dp)) {
                                    Icon(imageVector = Icons.Filled.Menu, contentDescription = "Ouvrir Menu Latéral", tint = MaterialTheme.colorScheme.onPrimary)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                TranspositionDropdown(
                                    songKey = songKey,
                                    fileContent = fileContent,
                                    sharedScreenModel = sharedScreenModel,
                                    solfaScreenModel = solfaScreenModel,
                                    sharedInteractionSource = sharedInteractionSource,
                                    isLandscapeMode = true
                                )
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        if (isSearchActive) {
                                            sharedScreenModel.showSearchMenu(false)
                                            sharedScreenModel.updateSearchTxt("")
                                            textInput = TextFieldValue("", TextRange.Zero)
                                        } else {
                                            sharedScreenModel.showSearchMenu(true)
                                            isCustomKeyboardVisible = true
                                            scope.launch {
                                                delay(100)
                                                focusRequester.requestFocus()
                                            }
                                        }
                                    },
                                    modifier = Modifier.size(50.dp).background(color = MaterialTheme.colorScheme.tertiary, shape = CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                                        contentDescription = "Btn search",
                                        tint = MaterialTheme.colorScheme.onTertiary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                if(!isEditMode) {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    MyFAB(
                                        onClick = {
                                            sharedScreenModel.setExpandedFAB(!isExpanded)
                                            refreshTrigeer++
                                            sharedScreenModel.loadNewSong(midiFile)
                                        },
                                        size = 50.dp,
                                        icon = if (isExpanded) Icons.Filled.Close else Icons.AutoMirrored.Default.MenuOpen,
                                        isOpaque = true
                                    )
                                }
                            }

                            // Centre Paysage
                            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                ) {
                                    content(PaddingValues(0.dp))

                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = isQrVisible,
                                        enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
                                        exit = slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut()
                                    ) {
                                        QRDisplay(
                                            sharedScreenModel = sharedScreenModel,
                                            fileRepository = solfaScreenModel.fileRepository,
                                            playlistName = qrData?.playlistName,
                                            playlistRawText = qrData?.rawText,
                                            isAndroidLandscape = isAndroidLandscape,
                                            onClose = { sharedScreenModel.hideQRCode() }
                                        )
                                    }

                                    if (createMode) {
                                        NewPartition(
                                            onCreate = { partMtdata ->
                                                solfaScreenModel.newSolfa(partMtdata)
                                                sharedScreenModel.toggleCreateMode(!createMode)
                                                sharedScreenModel.toggleEditorMode(createMode)
                                                if (!isAndroid) sharedScreenModel.toggleSourceMode()
                                            },
                                            onDismissRequest = { sharedScreenModel.toggleCreateMode(false) },
                                            isAndroid
                                        )
                                    }

                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = isSearchActive && textInput.text.isNotEmpty(),
                                        enter = fadeIn() + expandVertically(),
                                        exit = fadeOut() + shrinkVertically(),
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth(0.85f)
                                            .fillMaxHeight()
                                            .padding(top = 8.dp)
                                            .padding(bottom = searchOverlayBottomPadding)
                                    ) {
                                        SearchOverlayCard(
                                            isSearchActive = isSearchActive,
                                            textInput = textInput,
                                            filteredSongs = filteredSongs,
                                            favoritePaths = favoritePaths.toSet(),
                                            lastPlaylistPaths = lastPlaylistPaths,
                                            keyboardHeightDp = keyboardHeightDp,
                                            isAndroid = isAndroid,
                                            isAndroidLandscape = isAndroidLandscape,
                                            isNumericKeyboard = isNumericKeyboard,
                                            isCustomKeyboardVisible = isCustomKeyboardVisible,
                                            sharedScreenModel = sharedScreenModel,
                                            solfaScreenModel = solfaScreenModel,
                                            midiFile = midiFile,
                                            scope = scope,
                                            onScrollAction = hideSearchKeyboards
                                        )
                                    }

                                    CustomKeyboardSection(
                                        isSearchActive = isSearchActive,
                                        isAndroid = isAndroid,
                                        isAndroidLandscape = isAndroidLandscape,
                                        isCustomKeyboardVisible = isCustomKeyboardVisible,
                                        isNumericKeyboard = isNumericKeyboard,
                                        textInput = textInput,
                                        onTextChanged = { textInput = it },
                                        sharedScreenModel = sharedScreenModel,
                                        solfaScreenModel = solfaScreenModel,
                                        isFullScreenEnabled = isFullScreenEnabled,
                                        density = density,
                                        onKeyboardHeightMeasured = { keyboardHeightDp = it },
                                        onToggleKeyboard = toggleNumericKeyboard,
                                        onHideKeyboard = {
                                            isCustomKeyboardVisible = false
                                            focusManager.clearFocus(force = true)
                                            keyboardController?.hide()
                                        },
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .width(totalScreenWidth * 0.4f)
                                            .padding(bottom = 15.dp)
                                    )
                                    SolfaKeyboardSection(
                                        solfaKeyboardState = solfaKeyboardState,
                                        isAndroid = isAndroid,
                                        isAndroidLandscape = isAndroidLandscape,
                                        isEditMode = isEditMode
                                    )
                                }

                            }

                            // Colonne Droite Paysage
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(maxOf(rightNavBarWidth, 36.dp))
                                    .background(color = MaterialTheme.colorScheme.primary)
                                    .padding(vertical = 25.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                val screenHeight = maxHeight
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = songTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.requiredWidth(screenHeight).graphicsLayer(rotationZ = 90f),
                                        textAlign = TextAlign.Start
                                    )
                                }
                            }
                        }
                    } else {
                        // Portrait / Desktop
                        Column(
                            modifier = Modifier.fillMaxSize()
                                .padding(paddingValues)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxWidth().weight(1f)
                            ) {
                                content(PaddingValues(0.dp))

                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isQrVisible,
                                    enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
                                    exit = slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut()
                                ) {
                                    QRDisplay(
                                        sharedScreenModel = sharedScreenModel,
                                        fileRepository = solfaScreenModel.fileRepository,
                                        playlistName = qrData?.playlistName,
                                        playlistRawText = qrData?.rawText,
                                        isAndroidLandscape = isAndroidLandscape,
                                        onClose = { sharedScreenModel.hideQRCode() }
                                    )
                                }

                                if (createMode) {
                                    NewPartition(
                                        onCreate = { partMtdata ->
                                            solfaScreenModel.newSolfa(partMtdata)
                                            sharedScreenModel.toggleCreateMode(!createMode)
                                            sharedScreenModel.toggleEditorMode(createMode)
                                            if (!isAndroid) sharedScreenModel.toggleSourceMode()
                                        },
                                        onDismissRequest = { sharedScreenModel.toggleCreateMode(false) },
                                        isAndroid
                                    )
                                }
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isSearchActive && textInput.text.isNotEmpty(),
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically(),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth(0.85f)
                                        .fillMaxHeight()
                                        .padding(top = 8.dp)
                                        .padding(bottom = searchOverlayBottomPadding)
                                ) {
                                    SearchOverlayCard(
                                        isSearchActive = isSearchActive,
                                        textInput = textInput,
                                        filteredSongs = filteredSongs,
                                        favoritePaths = favoritePaths.toSet(),
                                        lastPlaylistPaths = lastPlaylistPaths,
                                        keyboardHeightDp = keyboardHeightDp,
                                        isAndroid = isAndroid,
                                        isAndroidLandscape = isAndroidLandscape,
                                        isNumericKeyboard = isNumericKeyboard,
                                        isCustomKeyboardVisible = isCustomKeyboardVisible,
                                        sharedScreenModel = sharedScreenModel,
                                        solfaScreenModel = solfaScreenModel,
                                        midiFile = midiFile,
                                        scope = scope,
                                        onScrollAction = hideSearchKeyboards
                                    )
                                }

                                HoverSearchButton(
                                    isEditMode = isEditMode,
                                    isQrVisible = isQrVisible,
                                    createMode = createMode,
                                    isExpanded = isExpanded,
                                    isSearchActive = isSearchActive,
                                    textInput = textInput,
                                    sharedScreenModel = sharedScreenModel,
                                    focusRequester = focusRequester,
                                    scope = scope,
                                    onSearchOpened = { isCustomKeyboardVisible = true },
                                    modifier = Modifier.align(Alignment.TopEnd)
                                )
                                CustomKeyboardSection(
                                    isSearchActive = isSearchActive,
                                    isAndroid = isAndroid,
                                    isAndroidLandscape = isAndroidLandscape,
                                    isCustomKeyboardVisible = isCustomKeyboardVisible,
                                    isNumericKeyboard = isNumericKeyboard,
                                    textInput = textInput,
                                    onTextChanged = { textInput = it },
                                    sharedScreenModel = sharedScreenModel,
                                    solfaScreenModel = solfaScreenModel,
                                    isFullScreenEnabled = isFullScreenEnabled,
                                    density = density,
                                    onKeyboardHeightMeasured = { keyboardHeightDp = it },
                                    onToggleKeyboard = toggleNumericKeyboard,
                                    onHideKeyboard = {
                                        isCustomKeyboardVisible = false
                                        focusManager.clearFocus(force = true)
                                        keyboardController?.hide()
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .height(totalScreenHeight * 0.35f)
                                        .padding(bottom = 5.dp)
                                )
                                SolfaKeyboardSection(
                                    solfaKeyboardState = solfaKeyboardState,
                                    isAndroid = isAndroid,
                                    isAndroidLandscape = isAndroidLandscape,
                                    isEditMode = isEditMode
                                )
                            }
                        }
                    }
                }
            }
        }
    })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTopBar(
    modifier: Modifier,
    isSearchActive: Boolean,
    isLandscape: Boolean,
    textInput: TextFieldValue,
    onTextChanged: (TextFieldValue) -> Unit,
    isAndroid: Boolean,
    isNumericKeyboard: Boolean,
    onToggleNumericKeyboard: () -> Unit,
    onClearSearch: () -> Unit,
    onEnableNumericClick: () -> Unit,
    onFieldFocused: () -> Unit = {},
    songTitle: String,
    scrollState: ScrollState,
    focusRequester: FocusRequester,
    sharedInteractionSource: MutableInteractionSource,
    onOpenDrawer: () -> Unit,
    isQrVisible: Boolean,
    isAndroidLandscape: Boolean,
    songKey: String,
    fileContent: String,
    sharedScreenModel: SharedScreenModel,
    solfaScreenModel: SolfaScreenModel
) {
    TopAppBar(
        modifier = modifier,
        windowInsets = if (!isLandscape) WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top) else WindowInsets(0, 0, 0, 0),
        title = {
            AnimatedContent(targetState = isSearchActive, label = "SearchTransition") { searchActive ->
                if (searchActive) {
                    Box(modifier = Modifier.fillMaxHeight(), contentAlignment = Alignment.Center) {
                        BasicTextField(
                            value = textInput,
                            onValueChange = onTextChanged,
                            readOnly = isAndroid && isNumericKeyboard,
                            textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 16.sp),
                            singleLine = true,
                            cursorBrush = SolidColor(Color.White),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                                .focusRequester(focusRequester)
                                .onFocusChanged { if (it.isFocused) onFieldFocused() }
                                .background(color = Color.White.copy(alpha = 0.15f), shape = RoundedCornerShape(20.dp)),
                            decorationBox = { innerTextField ->
                                TextFieldDefaults.DecorationBox(
                                    value = textInput.text,
                                    innerTextField = innerTextField,
                                    enabled = true,
                                    singleLine = true,
                                    visualTransformation = VisualTransformation.None,
                                    interactionSource = sharedInteractionSource,
                                    placeholder = { Text(text = "FFPM 1 Andriananahary ...", color = Color.White.copy(alpha = 0.5f), fontSize = 16.sp) },
                                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = "Search textfield", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp)) },
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            if (isAndroid) {
                                                IconButton(onClick = onToggleNumericKeyboard, modifier = Modifier.size(32.dp)) {
                                                    Icon(
                                                        imageVector = if (isNumericKeyboard) Icons.Default.Abc else Icons.Filled._123,
                                                        contentDescription = "Icon to change ABC 123",
                                                        tint = MaterialTheme.colorScheme.tertiary,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                            IconButton(onClick = onClearSearch, modifier = Modifier.size(32.dp)) {
                                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    )
                                )
                            }
                        )
                        if (isAndroid && isNumericKeyboard) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .fillMaxWidth()
                                    .padding(end = 80.dp)
                                    .height(38.dp)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onEnableNumericClick)
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState), verticalArrangement = Arrangement.Center) {
                        Row {
                            Text(
                                songTitle,
                                modifier = Modifier.weight(1f, fill = true),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.headlineLarge
                            )
                        }
                    }
                }
            }
        },
        navigationIcon = {
            if (!isQrVisible && !isAndroidLandscape) {
                IconButton(onClick = onOpenDrawer) {
                    Icon(Icons.Filled.Menu, contentDescription = "Ouvrir Menu Latéral")
                }
            }
        },
        actions = {
            TranspositionDropdown(
                songKey = songKey,
                fileContent = fileContent,
                sharedScreenModel = sharedScreenModel,
                solfaScreenModel = solfaScreenModel,
                sharedInteractionSource = sharedInteractionSource,
                isLandscapeMode = false
            )
        },
        colors = TopAppBarColors(
            containerColor = MaterialTheme.colorScheme.primary,
            titleContentColor = MaterialTheme.colorScheme.onPrimary,
            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
            scrolledContainerColor = MaterialTheme.colorScheme.onPrimary
        )
    )
}

@Composable
private fun TranspositionDropdown(
    songKey: String,
    fileContent: String,
    sharedScreenModel: SharedScreenModel,
    solfaScreenModel: SolfaScreenModel,
    sharedInteractionSource: MutableInteractionSource,
    isLandscapeMode: Boolean
) {
    val appliedInterval by sharedScreenModel.transpositionInterval.collectAsState()
    var displayInterval by remember(fileContent) { mutableStateOf(appliedInterval) }
    var tempInterval by remember(fileContent, appliedInterval) { mutableStateOf(appliedInterval) }
    var transposedFromKey by remember(fileContent) { mutableStateOf<String?>(null) }
    var isEyeVisible by remember { mutableStateOf(false) }

    val isMinor = songKey.endsWith("m", ignoreCase = true)
    val cleanSongKey = if (isMinor) songKey.dropLast(1) else songKey
    val keysOrder = Transpose.keyToNumber
    val songKeyIndex = keysOrder.indexOf(cleanSongKey).takeIf { it != -1 } ?: 0

    val rawKeyIndex = (songKeyIndex + displayInterval) % 12
    val tempUiKey = keysOrder[if (rawKeyIndex < 0) rawKeyIndex + 12 else rawKeyIndex]
    val formattedKey = if (isMinor) "${tempUiKey}m" else tempUiKey

    val targetCKey = if (isMinor) "Cm" else "C"
    val isTransposedToC = transposedFromKey != null && appliedInterval != 0
    val isPendingChange = tempInterval != appliedInterval && !isTransposedToC
    val isCurrentlyTransposed = appliedInterval != 0

    LaunchedEffect(appliedInterval) {
        if (appliedInterval == 0) {
            transposedFromKey = null
            displayInterval = 0
        }
    }

    Box(
        modifier = if (isLandscapeMode) Modifier.padding(vertical = 4.dp) else Modifier.padding(end = 16.dp),
        contentAlignment = if (isLandscapeMode) Alignment.Center else Alignment.TopCenter
    ) {
        Row(
            modifier = if (isLandscapeMode) Modifier.wrapContentSize() else Modifier.fillMaxHeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formattedKey,
                style = if (isLandscapeMode) MaterialTheme.typography.titleMedium else MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                color = if (isCurrentlyTransposed || isPendingChange || isTransposedToC) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    Color.White
                },
                modifier = Modifier
                    .clickable(interactionSource = sharedInteractionSource, indication = null) { isEyeVisible = !isEyeVisible }
                    .then(if (isLandscapeMode) Modifier.padding(vertical = 4.dp) else Modifier.width(65.dp))
            )
        }

        DropdownMenu(
            expanded = isEyeVisible,
            onDismissRequest = {
                tempInterval = appliedInterval
                if (!isTransposedToC) {
                    displayInterval = appliedInterval
                }
                isEyeVisible = false
            },
            containerColor = Color(0xFF2C3135).copy(alpha = 0.75f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.padding(12.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    IconButton(
                        modifier = Modifier.size(if (isLandscapeMode) 32.dp else 36.dp),
                        onClick = {
                            if (isTransposedToC) {
                                transposedFromKey = null
                            }
                            displayInterval--
                            tempInterval = displayInterval
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Transposer de moins",
                            tint = Color.White
                        )
                    }

                    val centralIcon = if (isPendingChange) Icons.Filled.Check else Icons.Filled.SwapHoriz
                    val centralTint = if (isPendingChange) MaterialTheme.colorScheme.tertiary else Color.White

                    Box(
                        modifier = Modifier.size(if (isLandscapeMode) 32.dp else 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = centralIcon,
                            contentDescription = "Transposer",
                            tint = centralTint,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }


                    IconButton(
                        modifier = Modifier.size(if (isLandscapeMode) 32.dp else 36.dp),
                        onClick = {
                            if (isTransposedToC) {
                                transposedFromKey = null
                            }
                            displayInterval++
                            tempInterval = displayInterval
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Transposer de plus",
                            tint = Color.White
                        )
                    }
                }

                val buttonText = if (isTransposedToC) "Revenir en $songKey" else "Transposer en $targetCKey"
                OutlinedButton(
                    onClick = {
                        if (isTransposedToC) {
                            transposedFromKey = null
                            displayInterval = 0
                            tempInterval = 0
                            sharedScreenModel.setTranspositionInterval(0)
                            sharedScreenModel.setTranspToC(0)
                            sharedScreenModel.stopMidi()
                            sharedScreenModel.seekTo(0f)
                        } else {
                            val intervalFromUiToC = getIntervalToC(tempUiKey)

                            transposedFromKey = songKey
                            sharedScreenModel.setTranspositionInterval(intervalFromUiToC)
                            sharedScreenModel.setTranspToC(intervalFromUiToC)
                            sharedScreenModel.stopMidi()
                            sharedScreenModel.seekTo(0f)
                        }
                        isEyeVisible = false
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isLandscapeMode) 32.dp else 36.dp),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.tertiary)
                ) {
                    Text(
                        text = buttonText,
                        fontSize = if (isLandscapeMode) 10.sp else 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun MainFloatingActionButtons(
    isEditMode: Boolean,
    isQrVisible: Boolean,
    showMidiCtrl: Boolean,
    isExpanded: Boolean,
    isSearchActive: Boolean,
    isShareExpanded: Boolean,
    onToggleShareExpanded: () -> Unit,
    onUndoEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onCloseEdit: () -> Unit,
    onDescGrid: () -> Unit,
    onAddGrid: () -> Unit,
    onToggleSearch: () -> Unit,
    onToggleQRCode: () -> Unit,
    onTogglePrint: () -> Unit,
    onExportMidi: () -> Unit,
    onToggleMidiCtrl: () -> Unit,
    onToggleExpandedFAB: () -> Unit,
    player: FMediaPlayer?,
    isPos: Boolean,
    currentPos: Float,
    volumelevel: Float,
    duration: Float,
    solfaScrollState: ScrollState,
    sharedScreenModel: SharedScreenModel,
    scope: kotlinx.coroutines.CoroutineScope
) {
    val solfaKeyboardState = LocalSolfaKeyboardState.current
    val isSolfaKeyboardVisible = solfaKeyboardState.isVisible && solfaKeyboardState.isDialogActive
    Row(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.End),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isEditMode) {
                if (!isSolfaKeyboardVisible) {
                    AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                        MyFAB(onClick = onUndoEdit, icon = Icons.AutoMirrored.Default.Undo)
                    }
                    AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                        MyFAB(onClick = onSaveEdit, icon = Icons.Filled.SaveAs)
                    }
                    AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                        MyFAB(onClick = onCloseEdit, icon = Icons.Default.Close)
                    }
                }
            } else if (!isQrVisible) {
                if (!showMidiCtrl) {
                    AnimatedVisibility(visible = isExpanded, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            MyFAB(onClick = onDescGrid, size = 30.dp, icon = Icons.Default.Remove)
                            MyFAB(onClick = onAddGrid, size = 30.dp, icon = Icons.Default.Add)
                        }
                    }
                    AnimatedVisibility(visible = isExpanded, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                        MyFAB(onClick = onToggleSearch, icon = if (isSearchActive) Icons.Default.Close else Icons.Default.Search)
                    }
                    AnimatedVisibility(visible = isExpanded, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                        Box(modifier = Modifier.size(55.dp), contentAlignment = Alignment.BottomEnd) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = isShareExpanded,
                                enter = fadeIn() + slideInHorizontally { it / 2 } + scaleIn(),
                                exit = fadeOut() + slideOutHorizontally { it / 2 } + scaleOut(),
                                modifier = Modifier.align(Alignment.BottomEnd).offset(y = (-65).dp).wrapContentWidth(unbounded = true)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    MyFAB(onClick = onToggleQRCode, icon = Icons.Filled.QrCode2)
                                    MyFAB(onClick = onTogglePrint, icon = Icons.Filled.Print)
                                    MyFAB(onClick = onExportMidi, icon = Icons.Filled.AudioFile)
                                }
                            }
                            MyFAB(onClick = onToggleShareExpanded, icon = Icons.Filled.Share)
                        }
                    }
                }
                if (!showMidiCtrl && !isSearchActive) {
                    AnimatedVisibility(visible = isExpanded, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                        MyFAB(onClick = onToggleMidiCtrl, icon = Icons.Filled.PlayCircle)
                    }
                    if(!isSolfaKeyboardVisible) {
                        MyFAB(
                            onClick = onToggleExpandedFAB,
                            icon = if (isExpanded) Icons.Filled.Close else Icons.Filled.Menu,
                            isOpaque = false
                        )
                    }
                }
            }
            AnimatedVisibility(visible = showMidiCtrl, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.fillMaxWidth().padding(top = 15.dp)) {
                        if (player != null) {
                            MidiControlPanel(
                                isPause = isPos,
                                currentPos = currentPos,
                                volume = volumelevel,
                                duration = duration,
                                solfaScrollState,
                                onPlayPauseClick = { sharedScreenModel.togglePlayPause() },
                                onSeek = { newPos ->
                                    sharedScreenModel.setDragging(true)
                                    sharedScreenModel.seekTo(newPos)
                                    scope.launch { delay(100); sharedScreenModel.setDragging(false) }
                                },
                                mediaPlayer = player,
                                onVolumeChange = { newVolume -> sharedScreenModel.setVolume(newVolume) },
                                onVoiceVolumeChange = { index, volume -> player.updateVoiceVolume(index, volume) },
                                sharedScreenModel = sharedScreenModel
                            )
                        } else {
                            Text("Sélectionner un morceau")
                        }
                        Box(modifier = Modifier.align(Alignment.TopEnd).offset(y = (-30).dp, x = (-10).dp)) {
                            MyFAB(onClick = { sharedScreenModel.setMidiCtrl(false) }, icon = Icons.Filled.StopCircle)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LandscapeFloatingActionButtons(
    isEditMode: Boolean,
    isQrVisible: Boolean,
    showMidiCtrl: Boolean,
    isExpanded: Boolean,
    isSearchActive: Boolean,
    isShareExpanded: Boolean,
    leftCutoutWidth: Dp,
    onToggleShareExpanded: () -> Unit,
    onUndoEdit: () -> Unit,
    onSaveEdit: () -> Unit,
    onCloseEdit: () -> Unit,
    onDescGrid: () -> Unit,
    onAddGrid: () -> Unit,
    onToggleQRCode: () -> Unit,
    onTogglePrint: () -> Unit,
    onExportMidi: () -> Unit,
    onToggleMidiCtrl: () -> Unit,
    onToggleExpandedFAB: () -> Unit,
    player: FMediaPlayer?,
    isPos: Boolean,
    currentPos: Float,
    volumelevel: Float,
    duration: Float,
    solfaScrollState: ScrollState,
    sharedScreenModel: SharedScreenModel,
    scope: kotlinx.coroutines.CoroutineScope
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = leftCutoutWidth + 70.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isEditMode) {
            AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                MyFAB(onClick = onUndoEdit, icon = Icons.AutoMirrored.Default.Undo)
            }
            AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                MyFAB(onClick = onSaveEdit, icon = Icons.Filled.SaveAs)
            }
            AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn() + slideInHorizontally { it / 2 }, exit = fadeOut() + scaleOut() + slideOutHorizontally { it / 2 }) {
                MyFAB(onClick = onCloseEdit, icon = Icons.Default.Close)
            }
        } else if (!isQrVisible) {
            if (!showMidiCtrl && !isSearchActive) {
                AnimatedVisibility(visible = isExpanded, enter = fadeIn() + slideInHorizontally { it / 2 } + scaleIn(), exit = fadeOut() + slideOutHorizontally { it / 2 } + scaleOut()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MyFAB(onClick = onDescGrid, size = 35.dp, icon = Icons.Default.Remove)
                        MyFAB(onClick = onAddGrid, size = 35.dp, icon = Icons.Default.Add)
                    }
                }
                AnimatedVisibility(visible = isExpanded, enter = fadeIn() + slideInHorizontally { it / 2 } + scaleIn(), exit = fadeOut() + slideOutHorizontally { it / 2 } + scaleOut()) {
                    Box(modifier = Modifier.size(55.dp), contentAlignment = Alignment.BottomStart) {
                        androidx.compose.animation.AnimatedVisibility(
                            visible = isShareExpanded,
                            enter = fadeIn() + slideInHorizontally { it / 2 } + scaleIn(),
                            exit = fadeOut() + slideOutHorizontally { it / 2 } + scaleOut(),
                            modifier = Modifier.align(Alignment.BottomStart).offset(y = (-60).dp).wrapContentWidth(unbounded = true)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                MyFAB(onClick = onToggleQRCode, size = 55.dp, icon = Icons.Filled.QrCode2)
                                MyFAB(onClick = onTogglePrint, size = 55.dp, icon = Icons.Filled.Print)
                                MyFAB(onClick = onExportMidi, size = 55.dp, icon = Icons.Filled.AudioFile)
                            }
                        }
                        MyFAB(onClick = onToggleShareExpanded, size = 55.dp, icon = Icons.Filled.Share)
                    }
                }
                AnimatedVisibility(visible = isExpanded, enter = fadeIn() + slideInHorizontally { it / 2 } + scaleIn(), exit = fadeOut() + slideOutHorizontally { it / 2 } + scaleOut()) {
                    MyFAB(onClick = onToggleMidiCtrl, icon = Icons.Filled.PlayCircle)
                }
                AnimatedVisibility(visible = isExpanded, enter = fadeIn() + slideInHorizontally { it / 2 } + scaleIn(), exit = fadeOut() + slideOutHorizontally { it / 2 } + scaleOut()) {
                    MyFAB(onClick = onToggleExpandedFAB, icon = Icons.Filled.Close, isOpaque = false)
                }
            }
        }
    }
    AnimatedVisibility(visible = showMidiCtrl, enter = fadeIn() + slideInHorizontally { it / 2 } + scaleIn(), exit = fadeOut() + slideOutHorizontally { it / 2 } + scaleOut()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start, verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 15.dp)) {
                if (player != null) {
                    MidiControlPanel(
                        isPause = isPos,
                        currentPos = currentPos,
                        volume = volumelevel,
                        duration = duration,
                        solfaScrollState,
                        onPlayPauseClick = { sharedScreenModel.togglePlayPause() },
                        onSeek = { newPos ->
                            sharedScreenModel.setDragging(true)
                            sharedScreenModel.seekTo(newPos)
                            scope.launch { delay(100); sharedScreenModel.setDragging(false) }
                        },
                        mediaPlayer = player,
                        onVolumeChange = { newVolume -> sharedScreenModel.setVolume(newVolume) },
                        onVoiceVolumeChange = { index, volume -> player.updateVoiceVolume(index, volume) },
                        sharedScreenModel = sharedScreenModel
                    )
                } else {
                    Text("Sélectionner un morceau")
                }
                Box(modifier = Modifier.align(Alignment.TopEnd).offset(y = (-30).dp, x = (-10).dp)) {
                    MyFAB(onClick = { sharedScreenModel.setMidiCtrl(false) }, icon = Icons.Filled.StopCircle)
                }
            }
        }
    }
}

private val NATURAL_SPLIT_REGEX = Regex("(?<=\\D)(?=\\d)|(?<=\\d)(?=\\D)")

@Composable
private fun SearchOverlayCard(
    isSearchActive: Boolean,
    textInput: TextFieldValue,
    filteredSongs: List<DrawerItem>,
    favoritePaths: Set<DrawerItem>,
    lastPlaylistPaths: Set<String>,
    keyboardHeightDp: Dp,
    isAndroid: Boolean,
    isAndroidLandscape: Boolean,
    isNumericKeyboard: Boolean,
    isCustomKeyboardVisible: Boolean,
    sharedScreenModel: SharedScreenModel,
    solfaScreenModel: SolfaScreenModel,
    midiFile: String,
    scope: kotlinx.coroutines.CoroutineScope,
    onScrollAction: () -> Unit
) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxHeight()
    ) {
        var sortedSongs by remember { mutableStateOf(emptyList<DrawerItem>()) }
        var isSearching by remember { mutableStateOf(true) }

        val tokenizedSongs = remember(filteredSongs) {
            filteredSongs.map { item ->
                val tokens = NATURAL_SPLIT_REGEX.split(item.title.lowercase())
                    .filter { it.isNotEmpty() }
                    .map { part -> part.toLongOrNull() ?: part }
                item to tokens
            }
        }

        LaunchedEffect(tokenizedSongs, textInput.text) {
            isSearching = true
            val query = textInput.text
            if (query.isNotEmpty()) {
                kotlinx.coroutines.delay(60L)
            }
            val result = withContext(Dispatchers.Default) {
                val tokenComparator = Comparator<Pair<DrawerItem, List<Comparable<*>>>> { (_, tokensA), (_, tokensB) ->
                    var cmp = 0
                    val size = minOf(tokensA.size, tokensB.size)
                    for (i in 0 until size) {
                        val aPart = tokensA[i]
                        val bPart = tokensB[i]
                        cmp = if (aPart is Long && bPart is Long) {
                            aPart.compareTo(bPart)
                        } else {
                            aPart.toString().compareTo(bPart.toString())
                        }
                        if (cmp != 0) break
                    }
                    if (cmp == 0) tokensA.size.compareTo(tokensB.size) else cmp
                }

                if (query.isBlank()) {
                    tokenizedSongs
                        .sortedWith(
                            compareBy<Pair<DrawerItem, List<Comparable<*>>>> { (item, _) -> !item.path.startsWith("assets://") }
                                .thenComparing(tokenComparator)
                        )
                        .map { it.first }
                } else {
                    val scores = HashMap<String, Int>(tokenizedSongs.size).also { m ->
                        tokenizedSongs.forEach { (item, _) -> m[item.path] = item.getSearchScore(query) }
                    }
                    tokenizedSongs
                        .sortedWith(
                            compareByDescending<Pair<DrawerItem, List<Comparable<*>>>> { (item, _) -> scores[item.path] ?: 0 }
                                .thenBy { (item, _) -> !item.path.startsWith("assets://") }
                                .thenComparing(tokenComparator)
                        )
                        .map { it.first }
                }
            }
            sortedSongs = result
            isSearching = false
        }

        Box(modifier = Modifier.fillMaxSize()) {
            if (isSearching) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            } else {
                val searchListState = rememberLazyListState()
                val currentOnScrollAction by rememberUpdatedState(onScrollAction)
                // masquer le clavier whn scroll
                LaunchedEffect(searchListState) {
                    searchListState.interactionSource.interactions.collect { interaction ->
                        if (interaction is DragInteraction.Start) currentOnScrollAction()
                    }
                }
                LaunchedEffect(textInput.text) {
                    if (sortedSongs.isNotEmpty()) searchListState.scrollToItem(0)
                }

                LazyColumn(
                    state = searchListState,
                    modifier = Modifier.fillMaxSize()
                        .pointerInput(Unit) {
                            val touchSlop = viewConfiguration.touchSlop
                            awaitPointerEventScope {
                                var movedY = 0f
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    val change = event.changes.firstOrNull() ?: continue
                                    if (!change.pressed || !change.previousPressed) {
                                        movedY = 0f
                                    } else {
                                        movedY += kotlin.math.abs(change.position.y - change.previousPosition.y)
                                        if (movedY > touchSlop) {
                                            onScrollAction()
                                            movedY = 0f
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    if (!isSearching && sortedSongs.isEmpty() && textInput.text.isNotEmpty()) {
                        item {
                            ListItem(
                                headlineContent = {
                                    Text(
                                        text = "Partition non trouvée pour \"${textInput.text}\"",
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = "Essayez un autre.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                leadingContent = {
                                    Icon(
                                        imageVector = Icons.Default.SearchOff,
                                        contentDescription = "Not result search",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            )
                        }
                    }
                    itemsIndexed(sortedSongs, key = { _, item -> item.path }) { index, item ->
                        val isFavorite = favoritePaths.contains(item)
                        val onPlaylist = item.path in lastPlaylistPaths
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { dismissValue ->
                                if (dismissValue == SwipeToDismissBoxValue.StartToEnd || dismissValue == SwipeToDismissBoxValue.EndToStart) {
                                    sharedScreenModel.toFavorite(item.path)
                                    sharedScreenModel.updateSearchTxt("")
                                    sharedScreenModel.reset()
                                    solfaScreenModel.loadFromFile(item.path)
                                    sharedScreenModel.stopMidi()
                                    sharedScreenModel.seekTo(0f)
                                    sharedScreenModel.setTranspositionInterval(0)
                                    false
                                } else {
                                    false
                                }
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {
                                val color = if (isFavorite) Color.Gray else MaterialTheme.colorScheme.tertiary
                                val scale by animateFloatAsState(targetValue = if (dismissState.progress > 0.1f) 1.2f else 0.8f, label = "iconScale")
                                Box(
                                    modifier = Modifier.fillMaxSize().background(color).padding(horizontal = 20.dp),
                                    contentAlignment = if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
                                ) {
                                    Icon(
                                        imageVector = if (isFavorite) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                                        contentDescription = "favoris",
                                        modifier = Modifier.scale(scale),
                                        tint = MaterialTheme.colorScheme.onSecondary
                                    )
                                }
                            }
                        ) {
                            ListItem(
                                leadingContent = { Icon(imageVector = if (item.path.startsWith("assets://")) Icons.Default.ArrowDropDownCircle else Icons.Default.Folder, contentDescription = "Prefixe icon resultats search", modifier = Modifier.size(24.dp)) },
                                headlineContent = { Text(item.title) },
                                supportingContent = { Text(item.contentTitle, maxLines = 1) },
                                trailingContent = {
                                    IconButton(
                                        onClick = { scope.launch { sharedScreenModel.addSongToPlaylist(songTitle = item.title, path = item.path) } },
                                        modifier = Modifier.size(35.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Default.PlaylistAdd,
                                            contentDescription = "Ajouter à la playlist",
                                            tint = if (!onPlaylist) Color.LightGray else Color(0xFFFFD700)
                                        )
                                    }
                                },
                                modifier = Modifier.clickable {
                                    sharedScreenModel.updateSearchTxt("")
                                    sharedScreenModel.reset()
                                    solfaScreenModel.loadFromFile(item.path)
                                    sharedScreenModel.loadNewSong(midiFile)
                                }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomKeyboardSection(
    isSearchActive: Boolean,
    isAndroid: Boolean,
    isAndroidLandscape: Boolean = false,
    isCustomKeyboardVisible: Boolean,
    isNumericKeyboard: Boolean,
    textInput: TextFieldValue,
    onTextChanged: (TextFieldValue) -> Unit,
    sharedScreenModel: SharedScreenModel,
    solfaScreenModel: SolfaScreenModel,
    isFullScreenEnabled: Boolean,
    density: androidx.compose.ui.unit.Density,
    onKeyboardHeightMeasured: (Dp) -> Unit,
    onHideKeyboard: () -> Unit,
    onToggleKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = isSearchActive && isAndroid && isCustomKeyboardVisible && isNumericKeyboard,
        enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut(),
        modifier = modifier
    ) {
        CustomKeyboard(
            modifier = Modifier
                //.fillMaxWidth()
                //.fillMaxHeight(if (isAndroidLandscape) 0.6f else 0.38f)
                .onGloballyPositioned { coordinates ->
                    onKeyboardHeightMeasured(with(density) { coordinates.size.height.toDp() })
                },
            isAndroidLandscape = isAndroidLandscape,
            onDigitClick = { digit ->
                val newText = textInput.text + digit
                onTextChanged(TextFieldValue(newText, TextRange(newText.length)))
                sharedScreenModel.updateSearchTxt(newText)
            },
            onDeleteClick = {
                if (textInput.text.isNotEmpty()) {
                    val newText = textInput.text.dropLast(1)
                    onTextChanged(TextFieldValue(newText, TextRange(newText.length)))
                    sharedScreenModel.updateSearchTxt(newText)
                }
            },
            onClearClick = onHideKeyboard,
            onToggleKeyboardClick = onToggleKeyboard,
            onPrefixClick = { prefix ->
                val digits = textInput.text.trim()
                val cleanPrefix = prefix.trim().lowercase()
                if (digits.isNotEmpty() && digits.all { it.isDigit() }) {
                    val candidateSuffixes = listOf("", "-1", "-2")
                    val matchingItem = candidateSuffixes.firstNotNullOfOrNull { suffix ->
                        val targetFileName = "$cleanPrefix-$digits$suffix.txt"
                        sharedScreenModel.drawerItems.value.find { item -> item.path.endsWith(targetFileName, ignoreCase = true) }
                    }
                    if (matchingItem != null) {
                        onTextChanged(TextFieldValue("", TextRange.Zero))
                        sharedScreenModel.updateSearchTxt("")
                        sharedScreenModel.reset()
                        solfaScreenModel.loadFromFile(matchingItem.path)
                    } else {
                        onTextChanged(TextFieldValue(prefix, TextRange(prefix.length)))
                        sharedScreenModel.updateSearchTxt(prefix)
                    }
                } else {
                    onTextChanged(TextFieldValue(prefix, TextRange(prefix.length)))
                    sharedScreenModel.updateSearchTxt(prefix)
                }
            },
            isFullScreen = isFullScreenEnabled
        )
    }
}

@Composable
private fun SolfaKeyboardSection(
    solfaKeyboardState: SolfaKeyboardState,
    isAndroid: Boolean,
    isAndroidLandscape: Boolean,
    isEditMode: Boolean
) {
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopStart
    ) {
        val screenWidth = maxWidth
        val screenHeight = maxHeight

        AnimatedVisibility(
            visible = solfaKeyboardState.isVisible && solfaKeyboardState.isDialogActive && isAndroid && isEditMode,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = if (isAndroidLandscape) {
                val keyboardWidth = 360.dp
                val keyboardHeight = screenHeight * 0.35f

                val currentOffset = solfaKeyboardState.customOffset ?: run {
                    val dialogX = solfaKeyboardState.dialogPosition.x.toFloat()
                    val dialogY = solfaKeyboardState.dialogPosition.y.toFloat()

                    with(density) {
                        val dialogXDp = dialogX.toDp()
                        val dialogYDp = dialogY.toDp()

                        val spaceOnRight = screenWidth - dialogXDp - 150.dp
                        val targetX = if (spaceOnRight >= keyboardWidth) {
                            dialogXDp + 140.dp
                        } else {
                            (dialogXDp - keyboardWidth - 10.dp).coerceAtLeast(10.dp)
                        }

                        val spaceBelow = screenHeight - dialogYDp - 50.dp
                        val targetY = if (spaceBelow >= keyboardHeight) {
                            dialogYDp.coerceAtMost(screenHeight - keyboardHeight - 10.dp)
                        } else {
                            (screenHeight - keyboardHeight - 10.dp).coerceAtLeast(10.dp)
                        }
                        androidx.compose.ui.unit.DpOffset(targetX, targetY)
                    }
                }

                Modifier
                    .padding(start = currentOffset.x, top = currentOffset.y)
                    .width(keyboardWidth)
                    .height(keyboardHeight)
            } else {
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.3f)
                    .align(Alignment.BottomCenter)
            }
        ) {
            SolfaKeyboard(
                isAndroidLandscape = isAndroidLandscape,
                currentVoiceIndex = solfaKeyboardState.activeVoiceIndex,
                currentValue = solfaKeyboardState.currentText,
                onNoteClick = { note -> solfaKeyboardState.onNoteInput?.invoke(note) },
                onTabClick = { solfaKeyboardState.onTabNextVoice?.invoke() },
                onBackspaceClick = { solfaKeyboardState.onBackspace?.invoke() },
                onCloseClick = { solfaKeyboardState.onCloseDialog?.invoke() },
                onBuildClick = { solfaKeyboardState.onBuildEdit?.invoke() },
                onCustomSymbolClick = { symbol -> solfaKeyboardState.onCustomSymbol?.invoke(symbol) },
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            with(density) {
                                val current = solfaKeyboardState.customOffset ?: androidx.compose.ui.unit.DpOffset(0.dp, 0.dp)
                                val newX = (current.x + dragAmount.x.toDp()).coerceIn(0.dp, screenWidth - 100.dp)
                                val newY = (current.y + dragAmount.y.toDp()).coerceIn(0.dp, screenHeight - 50.dp)
                                solfaKeyboardState.updateCustomOffset(androidx.compose.ui.unit.DpOffset(newX, newY))
                            }
                        }
                    }
            )
        }
    }
}

@Composable
private fun HoverSearchButton(
    isEditMode: Boolean,
    isQrVisible: Boolean,
    createMode: Boolean,
    isExpanded: Boolean,
    isSearchActive: Boolean,
    textInput: TextFieldValue,
    sharedScreenModel: SharedScreenModel,
    focusRequester: FocusRequester,
    scope: kotlinx.coroutines.CoroutineScope,
    onSearchOpened: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isHovered by remember { mutableStateOf(false) }
    val offsetX by animateDpAsState(targetValue = if (isHovered || isSearchActive) 0.dp else 15.dp)

    AnimatedVisibility(
        visible = !isEditMode && !isQrVisible && !createMode && !isExpanded,
        modifier = modifier
            .padding(top = 15.dp)
            .offset(x = offsetX)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter -> isHovered = true
                            PointerEventType.Exit -> isHovered = false
                        }
                    }
                }
            }
    ) {
        IconButton(
            onClick = {
                if (isSearchActive) {
                    sharedScreenModel.showSearchMenu(false)
                    sharedScreenModel.updateSearchTxt("")
                } else {
                    sharedScreenModel.showSearchMenu(true)
                    onSearchOpened()
                    scope.launch {
                        delay(100)
                        focusRequester.requestFocus()
                    }
                }
            },
            modifier = Modifier
                .size(55.dp)
                .alpha(0.6f)
                .background(color = MaterialTheme.colorScheme.tertiary, shape = CircleShape)
        ) {
            Icon(
                imageVector = if (isSearchActive) Icons.Default.Close else Icons.Default.Search,
                contentDescription = "Search button",
                tint = MaterialTheme.colorScheme.onTertiary

            )
        }
    }
}
private fun getIntervalToC(key: String): Int {
    val cleanKey = key.removeSuffix("m").trim().uppercase()
    return when (cleanKey) {
        "C" -> 0
        "DB" -> 1
        "D" -> 2
        "EB" -> 3
        "E" -> 4
        "F" -> 5
        "GB" -> 6
        "G" -> 7
        "AB" -> 8
        "A" -> 9
        "BB" -> 10
        "B" -> 11
        else -> 0
    }
}

@Composable
private fun MyFAB(
    onClick: () -> Unit,
    size: Dp = 55.dp,
    icon: ImageVector,
    isOpaque: Boolean = true
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = Modifier.size(size!!),
        containerColor = MaterialTheme.colorScheme.onSecondary.copy(alpha = if(isOpaque) 0.95f else 0.2f),
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = "FAB ${icon.name}",
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
        )
    }
}

val LocalFullscreenController = staticCompositionLocalOf<(Boolean) -> Unit> {
    { _ -> }
}