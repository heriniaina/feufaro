package mg.dot.feufaro

import SharedScreenModel
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.koinScreenModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import mg.dot.feufaro.data.GridTUOData
import mg.dot.feufaro.solfa.ColorPrefixB
import mg.dot.feufaro.solfa.EditSourceCompose
import mg.dot.feufaro.solfa.LazyVerticalGridTUO
import mg.dot.feufaro.ui.MainScreenWithDrawer
import mg.dot.feufaro.ui.MyVerticalScrollbar
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import java.io.ObjectStreamException
import kotlin.math.roundToInt

object ScreenSolfa : Screen {
    @Composable
    override fun Content() {
        val solfaScreenModel = koinScreenModel<SolfaScreenModel>()
        var menuPosition by remember { mutableStateOf(Offset.Zero) }
        var gridWidthPx by rememberSaveable { mutableStateOf(0) }
        val sharedScreenModel = koinScreenModel<SharedScreenModel>()
        val tuoList by sharedScreenModel.tuoList.collectAsState()
        val measure by sharedScreenModel.measure.collectAsState()
        val stanza by sharedScreenModel.stanza.collectAsState()
        val nbStanzas: Int by sharedScreenModel.nbStanzas.collectAsState()
        val gridTUOData = remember(tuoList, measure, stanza) { GridTUOData(measure, tuoList, stanza) }
        val coroutineScope = rememberCoroutineScope()
        val scrollState = rememberScrollState()
        var showContextualMenu = false
        var  viewportHeight by remember { mutableStateOf(0) }

        var qrCodeResult by remember { mutableStateOf("Aucun code scanné") }
        LaunchedEffect(Unit) {
            DeepLinkHandler.onSongReceived = { content, filePath ->
                println("2DeepLink: LaunchedEffect reçoit → $filePath")
                sharedScreenModel.reset()
                solfaScreenModel.loadFromFile(filePath)
            }
//            DeepLinkHandler.consumePending("")
        }

        val tuoEditState by sharedScreenModel.tuoEditState.collectAsState()
        val isFullScreenEnabled by sharedScreenModel.isFullScreen.collectAsState()

        LaunchedEffect(tuoEditState) {
            tuoEditState?.let { state ->
                coroutineScope.launch(Dispatchers.IO) {
                    solfaScreenModel.saveTUOEdit(state)
                }
                sharedScreenModel.closeTUOEditor()
            }
        }
        DisposableEffect(Unit) {
            onDispose {
                DeepLinkHandler.onSongReceived = null
            }
        }

        val activeFilePath = sharedScreenModel.activeFilePath.value
        val drawerItems by sharedScreenModel.drawerItems.collectAsState()
        val altFiles = remember(activeFilePath, drawerItems) {
            if (activeFilePath.isBlank()) {
                emptyList()
            } else {
                val currentFileName = activeFilePath.substringAfterLast('/').substringAfterLast('\\')
                val currentNameNoExt = currentFileName.substringBeforeLast('.')

                val regex = Regex("""^([a-zA-Z0-9]+)-(\d+)(?:-(\d+))?$""")

                fun parseFileInfo(fileNameWithoutExt: String): Pair<String, Int>? {
                    val match = regex.matchEntire(fileNameWithoutExt) ?: return null
                    val prefix = match.groupValues[1]
                    val songNum = match.groupValues[2]
                    val altNum = match.groupValues[3].toIntOrNull() ?: 0

                    val songId = "$prefix-$songNum"
                    return songId to altNum
                }

                val currentInfo = parseFileInfo(currentNameNoExt) ?: return@remember emptyList()

                drawerItems.mapNotNull { item ->
                    val fileName = item.path.substringAfterLast('/').substringAfterLast('\\').substringBeforeLast('.')
                    val info = parseFileInfo(fileName) ?: return@mapNotNull null

                    if (info.first.equals(currentInfo.first, ignoreCase = true)) {
                        item to info.second
                    } else null
                }
                .sortedBy { it.second }
                .map { it.first }
            }
        }
        MainScreenWithDrawer(
            solfaScreenModel,
            sharedScreenModel,
            qrCodeResult = qrCodeResult,
            solfaScrollState = scrollState
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    Modifier
                        .verticalScroll(scrollState)
                        .windowInsetsPadding(
                            if (isFullScreenEnabled) WindowInsets(0)
                            else WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
                        )
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { offset ->
                                    menuPosition = offset
                                    showContextualMenu = true
                                }
                            )
                        }
                        .pointerInput(stanza, nbStanzas) {
                            var totalDragX = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { totalDragX = 0f },
                                onDragEnd = {
                                    val currentStanza = stanza.toString().toIntOrNull() ?: 1
                                    val threshold = 70f

                                    if (totalDragX < -threshold) {
                                        // Droite -> Gauche
                                        if (currentStanza < nbStanzas) {
                                            sharedScreenModel.setStanza(currentStanza + 1)
                                            coroutineScope.launch {
                                                scrollState.animateScrollTo(0)
                                            }
                                        }
                                    } else if (totalDragX > threshold) {
                                        // Gauche -> Droite
                                        if (currentStanza > 1) {
                                            sharedScreenModel.setStanza(currentStanza - 1)
                                            coroutineScope.launch {
                                                scrollState.animateScrollTo(0)
                                            }
                                        }
                                    }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    totalDragX += dragAmount
                                }
                            )
                        }
                        .onGloballyPositioned { coordinates ->
                            viewportHeight = coordinates.size.height
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (showContextualMenu) {
                        Popup(
                            alignment = Alignment.TopStart,
                            offset = IntOffset(
                                menuPosition.x.roundToInt(),
                                menuPosition.y.roundToInt()
                            ),
                            onDismissRequest = {
                                showContextualMenu = false
                            }
                        ) {
                            ContextualMenu(onMenuItemClick = { item ->
                                println("Clicked: $item")
                                showContextualMenu = false
                            })
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth()
                                //.windowInsetsPadding(WindowInsets.safeDrawing)
                                .padding(start = 8.dp, end = 8.dp, top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val measureString: String by sharedScreenModel.measure.collectAsState()
                            val songTitle: String by sharedScreenModel.songTitle.collectAsState()
                            val songKey: String by sharedScreenModel.songKey.collectAsState()
                            Text(text = songTitle, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                            Text(
                                text = songKey,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f))
                                    .padding(horizontal = 4.dp)
                            )
                            Text(text = measureString, style = MaterialTheme.typography.bodyLarge)
                            Text(text = "Stanza: $stanza", style = MaterialTheme.typography.bodyLarge)
                            //ScreenTranspose.Content()
                        }
                        LazyVerticalGridTUO(
                            gridTUOData,
                            gridWidthPx = gridWidthPx,
                            sharedScreenModel = sharedScreenModel,
                            onGridWidthMeasured = { width -> gridWidthPx = width }
                        )
                        EditSourceCompose(sharedScreenModel, solfaScreenModel)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val isEditMode = sharedScreenModel.sourceModeState.value
                            IconToggleButton(
                                checked = isEditMode,
                                onCheckedChange = { sharedScreenModel.toggleSourceMode() },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = if (isEditMode) Icons.Filled.Check else Icons.Filled.Code,
                                    contentDescription = "Mode édition",
                                    tint = if (isEditMode) ColorPrefixB else Color.Gray
                                )
                            }
                            if (altFiles.size > 1) {
                                altFiles.forEachIndexed { index, item ->
                                    val isSelected = item.path == activeFilePath
                                    val label = "Feu ${index + 1}"

                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            if (!isSelected) {
                                                sharedScreenModel.reset()
                                                solfaScreenModel.loadFromFile(item.path)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    )
                                }
                            }
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(0.75f)
                                //.windowInsetsPadding(WindowInsets.safeDrawing)
                                .padding(start = 8.dp, end = 8.dp, top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val nbStanzas: Int by sharedScreenModel.nbStanzas.collectAsState()
                            for (i in 1..nbStanzas) {
                                MGButton(
                                    enabled = (i != stanza.toInt()),
                                    onClick = {
                                        sharedScreenModel.setStanza(i)
                                        coroutineScope.launch {
                                            scrollState.animateScrollTo(0)
                                        }
                                    },
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                ) {
                                    Text("$i")
                                }
                            }
                            val songAuthor: String by sharedScreenModel.songAuthor.collectAsState()
                            val songComposer: String by sharedScreenModel.songComposer.collectAsState()
                            val songRhythm: String by sharedScreenModel.songRhythm.collectAsState()
                            Text(text = songAuthor, fontStyle = FontStyle.Italic)
                            Text(text = songRhythm)
                            Text(text = songComposer)

                        }
                        Row (
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 32.dp, end = 65.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val nextLabel: String by sharedScreenModel.nextLabel.collectAsState()

                            if (nextLabel.isNotBlank()) {
                                MGButton(
                                    onClick = {
                                        solfaScreenModel.loadNextInPlaylist()
                                    },
                                    modifier = Modifier.height(40.dp)
                                ) {
                                    Text(nextLabel)
                                }
                            }
                        }
                    }
                }
                MyVerticalScrollbar(
                    scrollState = scrollState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {}
            }
        }
    }

    @Throws(ObjectStreamException::class) // C'est une méthode de sérialisation Java, donc l'exception est nécessaire
    private fun readResolve(): Any {
        return this // Toujours retourner l'instance unique de ce singleton
    }
}
