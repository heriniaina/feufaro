package mg.dot.feufaro

import SharedScreenModel
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.koin.koinScreenModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
        val missingMetadataModalMessage by sharedScreenModel.missingMetadataModalMessage.collectAsState()
        val gridTUOData = remember(tuoList, measure, stanza) { GridTUOData(measure, tuoList, stanza) }
        val coroutineScope = rememberCoroutineScope()
        val scrollState = rememberScrollState()
        var showContextualMenu = false
        var  viewportHeight by remember { mutableStateOf(0) }

        var trailPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
        val trailAlpha = remember { androidx.compose.animation.core.Animatable(1f) }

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
        val allowedStanzas by sharedScreenModel.allowedStanzas.collectAsState()
        val playlistStanzas by sharedScreenModel.playlistStanzas.collectAsState()

        val songBorderColor by sharedScreenModel.songBorderColor.collectAsState()
        val hasSongBorder by sharedScreenModel.hasSongBorder.collectAsState()
        val playlistActive by sharedScreenModel.playlistActive.collectAsState()

        val nbStanzas by sharedScreenModel.nbStanzas.collectAsState()
        val isParsing by sharedScreenModel.isParsing.collectAsState()

        LaunchedEffect(activeFilePath, nbStanzas, playlistStanzas, isParsing, stanza) {
            if (isParsing || activeFilePath.isBlank() || nbStanzas <= 0) return@LaunchedEffect

            val effectiveAllowed = if (playlistStanzas.isEmpty()) {
                (1..nbStanzas).toList()
            } else {
                playlistStanzas.filter { it in 1..nbStanzas }
            }

            if (effectiveAllowed.isNotEmpty() && stanza !in effectiveAllowed) {
                sharedScreenModel.setStanza(effectiveAllowed.first())
                scrollState.scrollTo(0)
            }
        }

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
            var screenWidthPx by remember { mutableStateOf(0) }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(horizontal = 16.dp)
                    .drawBehind {
                        if (hasSongBorder) {
                            val strokeWidth = 4.dp.toPx()
                            val cornerLength = 150.dp.toPx()
                            val colorToDraw = songBorderColor

                            drawLine(
                                color = colorToDraw,
                                start = Offset(0f, 0f),
                                end = Offset(cornerLength, 0f),
                                strokeWidth = strokeWidth
                            )

                            drawLine(
                                color = colorToDraw,
                                start = Offset(0f, 0f),
                                end = Offset(0f, size.height),
                                strokeWidth = strokeWidth
                            )

                            drawLine(
                                color = colorToDraw,
                                start = Offset(0f, size.height),
                                end = Offset(cornerLength, size.height),
                                strokeWidth = strokeWidth
                            )
                        }
                    }
                    .onGloballyPositioned { coordinates ->
                        screenWidthPx = coordinates.size.width
                    }
            ) {
                Column(
                    Modifier
                        .verticalScroll(scrollState)
                        .windowInsetsPadding(
                            if (isFullScreenEnabled) WindowInsets(0)
                            else WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
                        )
                        .drawBehind {
                            if (playlistActive != null && trailPoints.size > 1 && trailAlpha.value > 0f) {
                                val baseColor = if (hasSongBorder) songBorderColor else Color.Blue
                                for (i in 0 until trailPoints.size - 1) {
                                    drawLine(
                                        color = baseColor.copy(alpha = 0.5f * trailAlpha.value),
                                        start = trailPoints[i],
                                        end = trailPoints[i + 1],
                                        strokeWidth = 6.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f)
                                    )
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onDoubleTap = { offset ->
                                    menuPosition = offset
                                    showContextualMenu = true
                                }
                            )
                        }
                        .pointerInput(stanza, allowedStanzas, activeFilePath, screenWidthPx) {
                            awaitPointerEventScope {
                                while (true) {
                                    val initialEvent = awaitPointerEvent()
                                    val pressedChanges = initialEvent.changes.filter { it.pressed }
                                    if (pressedChanges.isEmpty()) continue

                                    val initialFingerCount = pressedChanges.size
                                    val primaryChange = pressedChanges.first()
                                    val startPos = primaryChange.position

                                    if (startPos.x < 60f) {
                                        continue
                                    }

                                    var currentX = startPos.x
                                    var currentY = startPos.y

                                    var dragging = false
                                    var isHorizontalDrag = false
                                    var isVerticalDrag = false

                                    coroutineScope.launch { trailAlpha.snapTo(1f) }
                                    val gesturePoints = mutableListOf(startPos)
                                    trailPoints = gesturePoints.toList()

                                    try {
                                        while (true) {
                                            val moveEvent = awaitPointerEvent()
                                            val movePressed = moveEvent.changes.filter { it.pressed }
                                            if (movePressed.isEmpty()) break

                                            val primaryMove = movePressed.firstOrNull { it.id == primaryChange.id } ?: movePressed.first()
                                            currentX = primaryMove.position.x
                                            currentY = primaryMove.position.y

                                            gesturePoints.add(Offset(currentX, currentY))
                                            trailPoints = gesturePoints.toList()

                                            val diffX = kotlin.math.abs(currentX - startPos.x)
                                            val diffY = kotlin.math.abs(currentY - startPos.y)

                                            if (diffX > 25f || diffY > 25f) {
                                                dragging = true
                                                if (diffX > diffY * 5.0f) {
                                                    isHorizontalDrag = true
//                                                    println("DEBUG GESTURE -> HORIZONTAL dragging détecté (diffX: $diffX, diffY: $diffY)")
                                                } else {
                                                    isVerticalDrag = true
//                                                    println("DEBUG GESTURE -> VERTICAL dragging : libération totale pour le scroll")
                                                }
                                                break
                                            }
                                        }

                                        if (dragging && isVerticalDrag) {
//                                            println("DEBUG GESTURE -> VERTICAL dragging : libération totale, attente de la levée du doigt...")
                                            while (true) {
                                                val releaseEvent = awaitPointerEvent()
                                                val releasePressed = releaseEvent.changes.filter { it.pressed }
                                                if (releasePressed.isEmpty()) {
                                                    break
                                                }
                                                releaseEvent.changes.firstOrNull { it.id == primaryChange.id }?.let { p ->
                                                    gesturePoints.add(p.position)
                                                    trailPoints = gesturePoints.toList()
                                                }
                                            }

                                            coroutineScope.launch {
                                                trailAlpha.animateTo(0f, animationSpec = tween(1500))
                                                trailPoints = emptyList()
                                            }
                                            continue
                                        }

                                        if (dragging && isHorizontalDrag) {
//                                            println("DEBUG GESTURE -> HORIZONTAL dragging détecté")
                                            primaryChange.consume()

                                            while (true) {
                                                val dragEvent = awaitPointerEvent()
                                                val dragPressed = dragEvent.changes.filter { it.pressed }

                                                dragPressed.firstOrNull { it.id == primaryChange.id }?.let { p ->
                                                    currentX = p.position.x
                                                    currentY = p.position.y
                                                    gesturePoints.add(Offset(currentX, currentY))
                                                    trailPoints = gesturePoints.toList()
                                                }

                                                if (dragPressed.isEmpty()) {
                                                    val totalDragX = currentX - startPos.x
                                                    val threshold = screenWidthPx * 0.10f

//                                                    println("DEBUG END DRAG -> totalDragX: ${totalDragX}f, threshold requis: ${threshold}f")

                                                    if (screenWidthPx > 0 && kotlin.math.abs(totalDragX) >= threshold) {
                                                        if (initialFingerCount >= 2) {
//                                                            println("ACTION -> Changement de playlist (2 doigts)")
                                                            val path = if (totalDragX < 0) {
                                                                sharedScreenModel.getNextPlaylistItemPath()
                                                            } else {
                                                                sharedScreenModel.getPrevPlaylistItemPath()
                                                            }
                                                            if (!path.isNullOrBlank()) {
                                                                sharedScreenModel.reset()
                                                                solfaScreenModel.loadFromFile(path)
                                                            }
                                                        } else {
                                                            if (totalDragX < 0) {
                                                                sharedScreenModel.nextStanzaOrSong(solfaScreenModel, coroutineScope, scrollState)
                                                            } else {
                                                                sharedScreenModel.prevStanzaOrSong(solfaScreenModel, coroutineScope, scrollState)
                                                            }
                                                        }
                                                    }
                                                    break
                                                }

                                                val primaryDrag = dragPressed.firstOrNull { it.id == primaryChange.id } ?: dragPressed.first()
                                                currentX = primaryDrag.position.x
                                                primaryDrag.consume()
                                            }

                                            coroutineScope.launch {
                                                trailAlpha.animateTo(0f, animationSpec = tween(1500))
                                                trailPoints = emptyList()
                                            }
                                        } else {
                                            coroutineScope.launch {
                                                trailAlpha.animateTo(0f, animationSpec = tween(300))
                                                trailPoints = emptyList()
                                            }
                                        }
                                    } catch (e: Exception) {
//                                        println("DEBUG EXCEPTION -> ${e.message}")
                                    }
                                }
                            }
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
                    val measureString: String by sharedScreenModel.measure.collectAsState()
                    val songTitle: String by sharedScreenModel.songTitle.collectAsState()
                    val songKey: String by sharedScreenModel.songKey.collectAsState()
                    val favItems by sharedScreenModel.favItems.collectAsState()
                    val isFavorite = favItems.any { it.path == activeFilePath }
                    val isAndroid = remember { getPlatform().name.startsWith("Android") }

                    var playlistMessage by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(playlistMessage) {
                        if (playlistMessage != null) {
                            delay(2500)
                            playlistMessage = null
                        }
                    }
                        val selectedPlaylist by sharedScreenModel.selectedPlaylist.collectAsState()
                        val playlistsUi by sharedScreenModel.playlistsUi.collectAsState()
                        val isInPlaylist = remember(activeFilePath, selectedPlaylist, playlistsUi) {
                            sharedScreenModel.isSongInSelectedPlaylist(activeFilePath)
                        }

                        val onFavorite = { sharedScreenModel.toFavorite(activeFilePath) }
                        val onTogglePlaylist: () -> Unit = {
                            coroutineScope.launch {
                                if (isInPlaylist) {
                                    sharedScreenModel.removeSongFromPlaylist(selectedPlaylist, activeFilePath)
                                    playlistMessage = "Retiré de « $selectedPlaylist »"
                                } else {
                                    val r = sharedScreenModel.addSongToPlaylist(
                                        songTitle = songTitle,
                                        path = activeFilePath,
                                    )
                                    playlistMessage = when {
                                        r == null -> "Erreur : ajout impossible"
                                        r.alreadyPresent -> "Déjà dans « ${r.playlistName} »"
                                        else -> "Ajouté à « ${r.playlistName} »"
                                    }
                                }
                            }
                        }

                    if (isAndroid) {
                        // ANDROID
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 8.dp, top = 8.dp)
                        ) {
                            val sTitlewStz = if(playlistStanzas.isNotEmpty()) "$songTitle: ${playlistStanzas.joinToString(", ")}" else songTitle
                            Text(
                                text = sTitlewStz,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = songKey,
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f))
                                        .padding(horizontal = 4.dp)
                                )
                                Text(text = measureString, style = MaterialTheme.typography.bodyLarge)
                                Text(text = "Stanza: $stanza", style = MaterialTheme.typography.bodyLarge)
                                Spacer(Modifier.weight(1f))
                                SongActionButtons(
                                    isFavorite = isFavorite,
                                    isInPlaylist = isInPlaylist,
                                    enabled = activeFilePath.isNotBlank(),
                                    onFavorite = onFavorite,
                                    onTogglePlaylist = onTogglePlaylist,
                                    modifier = Modifier.padding(end = 44.dp)
                                )
                            }
                        }
                    } else {
                        // DESKTOP
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 8.dp, end = 8.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            val sTitlewStz = if(playlistStanzas.isNotEmpty()) "$songTitle: ${playlistStanzas.joinToString(", ")}" else songTitle
                            Text(
                                text = sTitlewStz,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text(
                                text = songKey,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f))
                                    .padding(horizontal = 4.dp)
                            )
                            Text(text = measureString, style = MaterialTheme.typography.bodyLarge)
                            Text(text = "Stanza: $stanza", style = MaterialTheme.typography.bodyLarge)
                            Spacer(Modifier.weight(1f))
                            SongActionButtons(
                                isFavorite = isFavorite,
                                isInPlaylist = isInPlaylist,
                                enabled = activeFilePath.isNotBlank(),
                                onFavorite = onFavorite,
                                onTogglePlaylist = onTogglePlaylist,
                                modifier = Modifier.padding(end = 44.dp)
                            )
                        }
                    }

                    playlistMessage?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 8.dp, top = 2.dp)
                        )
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
                            val prevLabel: String by sharedScreenModel.prevLabel.collectAsState()

                            MGButton(
                                onClick = {
                                    val prevPath = sharedScreenModel.getPrevPlaylistItemPath()
                                    if (!prevPath.isNullOrBlank()) {
                                        sharedScreenModel.reset()
                                        solfaScreenModel.loadFromFile(prevPath)
                                    }
                                },
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text(prevLabel)
                            }

                            MGButton(
                                onClick = {
                                    val nextPath = sharedScreenModel.getNextPlaylistItemPath()
                                    if (!nextPath.isNullOrBlank()) {
                                        sharedScreenModel.reset()
                                        solfaScreenModel.loadFromFile(nextPath)
                                    }
                                },
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text(nextLabel)
                            }
                        }
                    }
                }
                MyVerticalScrollbar(
                    scrollState = scrollState,
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {}

                missingMetadataModalMessage?.let { modalMessage ->
                    AlertDialog(
                        onDismissRequest = { sharedScreenModel.dismissMissingMetadataModal() },
                        text = {
                            Text(
                                text = modalMessage,
                                style = MaterialTheme.typography.bodyLarge
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = { sharedScreenModel.dismissMissingMetadataModal() }
                            ) {
                                Text("OK")
                            }
                        }
                    )
                }
            }
        }
    }

    @Composable
    private fun SongActionButtons(
        isFavorite: Boolean,
        isInPlaylist: Boolean,
        enabled: Boolean,
        onFavorite: () -> Unit,
        onTogglePlaylist: () -> Unit,
        modifier: Modifier = Modifier,
    ) {
        Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedIconButton(
                onClick = onFavorite,
                enabled = enabled,
                modifier = Modifier.size(36.dp),
                border = BorderStroke(
                    1.dp,
                    if (isFavorite) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = if (isFavorite) "Retirer des favoris" else "Ajouter aux favoris",
                    tint = if (isFavorite) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            OutlinedIconButton(
                onClick = onTogglePlaylist,
                enabled = enabled,
                modifier = Modifier.size(36.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = if (isInPlaylist) Icons.Default.PlaylistRemove else Icons.AutoMirrored.Filled.PlaylistAdd,
                    contentDescription = if (isInPlaylist) "Retirer de la playlist" else "Ajouter à la playlist",
                    tint = if (isInPlaylist) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }

    @Throws(ObjectStreamException::class) // C'est une méthode de sérialisation Java, donc l'exception est nécessaire
    private fun readResolve(): Any {
        return this // Toujours retourner l'instance unique de ce singleton
    }
}
