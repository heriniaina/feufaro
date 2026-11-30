package mg.dot.feufaro.ui

import SharedScreenModel
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FeaturedPlayList
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import feufaro.composeapp.generated.resources.Res
import feufaro.composeapp.generated.resources.icon
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import mg.dot.feufaro.DeepLinkHandler
import mg.dot.feufaro.data.ActivePlaylistSong
import mg.dot.feufaro.data.DrawerItem
import mg.dot.feufaro.data.openQRCodeScanner
import mg.dot.feufaro.getPlatform
import mg.dot.feufaro.solfa.Solfa
import mg.dot.feufaro.viewmodel.SolfaScreenModel
import org.jetbrains.compose.resources.painterResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleDrawerContent(
    items: List<DrawerItem>,
    solfaScreenModel: SolfaScreenModel,
    sharedScreenModel: SharedScreenModel,
    activePath: String = Solfa.currentFile,
    drawerState: DrawerState,
    scope: CoroutineScope,
    onSongSelected: (String) -> Unit,
    onSettingsCheck: () -> Unit,
    onPlaylistSreen: () -> Unit,
    onAboutCheck: () -> Unit,
) {
    var searchTxt by remember { mutableStateOf("") }

    val context = getPlatform()

    val midi = "whawyd3.mid"

    val internalList by sharedScreenModel.internalItems.collectAsState()
    val externalList by sharedScreenModel.externalItems.collectAsState()
    val playList by sharedScreenModel.playlistItems.collectAsState()
    val playlists by sharedScreenModel.playlistsUi.collectAsState()
    val favoList by sharedScreenModel.favItems.collectAsState()
    val listState = rememberLazyListState()

    var internalExpanded by remember { mutableStateOf(false) }
    var externalExpanded by remember { mutableStateOf(false) }
    var favoriteExpanded by remember { mutableStateOf(false) }
    val playListExpanded by sharedScreenModel.playlistSectionExpanded.collectAsState()
    val expandedPlaylists by sharedScreenModel.expandedPlaylistNames.collectAsState()
    var playlistToDelete by remember { mutableStateOf<String?>(null) }
    val editMode by sharedScreenModel.modeEditor.collectAsState()
    val chordView by sharedScreenModel.harmonyView.collectAsState()
    playlistToDelete?.let { name ->
        AlertDialog(
            onDismissRequest = { playlistToDelete = null },
            title = {
                Text("Supprimer la playlist \"$name\" ?", fontWeight = FontWeight.Bold)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        sharedScreenModel.deletePlaylist(name)
                        playlistToDelete = null
                    }
                ) {
                    Text("Supprimer", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistToDelete = null }) { Text("Annuler") }
            }
        )
    }

    ModalDrawerSheet(
        modifier = Modifier.width(300.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // SWITCHES
            Column(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CustomSwitchItem(
                        checked = editMode,
                        onCheckedChange = { newState ->
                            sharedScreenModel.toggleEditorMode(newState)
                        },
                        thumbIcon = Icons.Default.Edit,
                        label = "Edition"
                    )

                    CustomSwitchItem(
                        checked = chordView,
                        onCheckedChange = { newStateMod ->
                            sharedScreenModel.toggleHarmonyMode(newStateMod)
                        },
                        thumbIcon = Icons.Default.MusicNote,
                        label = "Analyse d\'accords"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        OutlinedButton(
                            onClick = { sharedScreenModel.toggleCreateMode(true) },
                            shape = IconButtonDefaults.filledShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = MaterialTheme.colorScheme.onBackground
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Default.NoteAdd, contentDescription = "Btn create partition", tint = MaterialTheme.colorScheme.error
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "Créer une partition",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).padding(0.dp, 10.dp)) {

                MyVerticalScrollbar(
                    lazyListState = listState,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .padding(end = 2.dp)
                ){
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        stickyHeader {
                            DrawerHeaderSticky(
                                title = "Solfa disponibles",
                                icon = Icons.AutoMirrored.Filled.ListAlt,
                                isExpanded = internalExpanded,
                                onToggle = { internalExpanded = !internalExpanded },
                                count = internalList.size
                            )
                        }

                        if (internalExpanded) {
                            items(internalList) { item ->
                                val isSelected = item.path == activePath
                                val onPlaylist = playlists.any { pl -> pl.songs.any { it.entry.path == item.path } }
                                val isCurrentFavorite = favoList.contains(item)

                                NavigationDrawerItem(
                                    icon = {
                                        Text("\uD834\uDD1E", fontSize = 22.sp)
                                    },
                                    label = { DrawerItemLabel(item) },
                                    badge = {
                                        IconButton(
                                            onClick = {
                                                scope.launch {
                                                    sharedScreenModel.addSongToPlaylist(songTitle = item.title, path = item.path)
                                                }
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlaylistAddCircle,
                                                contentDescription = "Btn add playlist drawer intern",
                                                tint = if (!onPlaylist) Color.LightGray else Color(0xFFFFD700),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    },
                                    selected = isSelected,
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        sharedScreenModel.reset()
                                        sharedScreenModel.setPlaylistActive(null)
                                        solfaScreenModel.loadFromFile(item.path)
                                        onSongSelected(midi)
                                    },
                                    shape = RoundedCornerShape(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                    colors = NavigationDrawerItemDefaults.colors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                        selectedTextColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                            }
                        }

                        stickyHeader {
                            DrawerHeaderSticky(
                                title = "Fichiers locaux",
                                icon = Icons.Default.LibraryMusic,
                                isExpanded = externalExpanded,
                                onToggle = { externalExpanded = !externalExpanded },
                                count = externalList.size
                            )
                        }

                        if (externalExpanded) {
                            items(externalList) { item ->
                                val isSelected = item.path == activePath
                                val onPlaylist = playlists.any { pl -> pl.songs.any { it.entry.path == item.path } }

                                if (item.path != "") {
                                    NavigationDrawerItem(
                                        icon = {
                                            Text("♬", fontSize = 20.sp)
                                        },
                                        label = { DrawerItemLabel(item) },
                                        badge = {
                                            IconButton(
                                                onClick = {
                                                    scope.launch {
                                                        sharedScreenModel.addSongToPlaylist(songTitle = item.title, path = item.path)
                                                    }
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlaylistAddCircle,
                                                    contentDescription = "Btn add playlist drawer perso",
                                                    tint = if (!onPlaylist) Color.LightGray else Color(0xFFFFD700),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        },
                                        selected = isSelected,
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            sharedScreenModel.reset()
                                            sharedScreenModel.setPlaylistActive(null)
                                            solfaScreenModel.loadFromFile(item.path)
                                            onSongSelected(midi)
                                        },
                                        shape = RoundedCornerShape(5.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                        colors = NavigationDrawerItemDefaults.colors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                                            selectedTextColor = MaterialTheme.colorScheme.onSecondary
                                        )
                                    )
                                }
                            }
                        }

                        stickyHeader {
                            DrawerHeaderSticky(
                                title = "Playlist",
                                icon = Icons.AutoMirrored.Filled.PlaylistPlay,
                                isExpanded = playListExpanded,
                                onToggle = { sharedScreenModel.togglePlaylistSection() },
                                count = playlists.size
                            )
                        }

                        if (playListExpanded) {
                            playlists.forEach { pl ->
                                val isOpen = pl.name in expandedPlaylists
                                val activeSongs = pl.songs.mapNotNull { s ->
                                    s.item?.let { ActivePlaylistSong(path = it.path, stanzas = s.entry.stanzas) }
                                }

                                item(key = "pl_${pl.name}") {
                                    DrawerPlaylistRow(
                                        name = pl.name,
                                        songCount = pl.songs.size,
                                        expanded = isOpen,
                                        onToggle = {
                                            sharedScreenModel.togglePlaylistExpanded(pl.name)
                                            scope.launch {
                                                sharedScreenModel.selectPlaylist(pl.name)
                                            }
                                       },
                                        onDelete = { playlistToDelete = pl.name },
                                        // --- Dans DrawerPlaylistRow (lors du clic sur le bouton Play de la playlist) ---
                                        onPlay = {
                                            scope.launch {
                                                sharedScreenModel.selectPlaylist(pl.name)
                                                val firstPath = sharedScreenModel.startPlaylist(activeSongs)
                                                sharedScreenModel.setPlaylistActive(pl.name) // Activation explicite ici uniquement
                                                if (firstPath != null) {
                                                    scope.launch { drawerState.close() }
                                                    sharedScreenModel.reset()
                                                    solfaScreenModel.loadFromFile(firstPath)
                                                    onSongSelected(midi)
                                                }
                                            }
                                        },
                                        onShare = {
                                            scope.launch {
                                                sharedScreenModel.selectPlaylist(pl.name)
                                                val rawText = sharedScreenModel.currentPlaylistRawText.value
                                                sharedScreenModel.showPlaylistQRCode(pl.name, rawText)
                                                drawerState.close()
                                            }
                                        },
                                    )
                                }

                                if (isOpen) {
                                    itemsIndexed(pl.songs, key = { index, _ -> "pls_${pl.name}_$index" }) { _, song ->
                                        val di = song.item
                                        DrawerPlaylistSongRow(
                                            title = di?.title ?: song.entry.chant,
                                            contentTitle = di?.contentTitle ?: "chant introuvable",
                                            selected = di != null && di.path == activePath,
                                            enabled = di != null,
                                            stzS = song.entry.stanzas.toSet(),
                                            // --- Dans DrawerPlaylistSongRow (lors du clic sur un chant spécifique de la playlist) ---
                                            onClick = {
                                                if (di != null) {
                                                    scope.launch {
                                                        sharedScreenModel.selectPlaylist(pl.name)
                                                        sharedScreenModel.startPlaylist(activeSongs)
                                                        sharedScreenModel.setPlaylistActive(pl.name) // Activation explicite ici uniquement
                                                        scope.launch { drawerState.close() }
                                                        sharedScreenModel.reset()
                                                        solfaScreenModel.loadFromFile(di.path)
                                                        onSongSelected(midi)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }



                        stickyHeader {
                            DrawerHeaderSticky(
                                title = "Favoris",
                                icon = Icons.Default.FavoriteBorder,
                                isExpanded = favoriteExpanded,
                                onToggle = { favoriteExpanded = !favoriteExpanded },
                                count = favoList.size
                            )
                        }
                        if(favoriteExpanded) {
                            itemsIndexed(favoList) { index, item ->
                                if (item.path.isNotBlank()) {
                                    val isSelected = item.path == activePath
                                    NavigationDrawerItem(
                                        icon = {
                                            Text("\uD83D\uDDA4", fontSize = 22.sp)
                                        },
                                        label = {
                                            DrawerItemLabel(item)
                                        },
                                        badge = {
                                            IconButton(
                                                onClick = { sharedScreenModel.toFavorite(item.path) },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.StarRate,
                                                    contentDescription = "Btn add favorite",
                                                    tint = if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        },
                                        selected = isSelected,
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            sharedScreenModel.reset()
                                            sharedScreenModel.setPlaylistActive(null)
                                            solfaScreenModel.loadFromFile(item.path)
                                            onSongSelected(midi)
                                        },
                                        shape = RoundedCornerShape(5.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                                        colors = NavigationDrawerItemDefaults.colors(
                                            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
                                            selectedTextColor = MaterialTheme.colorScheme.onSecondary,
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp, horizontal =  16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Feufar.ooo") } },
                    state = rememberTooltipState()
                ) {
                    Image(
                        painter = painterResource(Res.drawable.icon),
                        contentDescription = "Icon feufarooo",
                        modifier = Modifier.size(45.dp)
                    )
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Importer un fichier") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {
                        solfaScreenModel.loadCustomFile()
                        scope.launch { drawerState.close() }
                    }) {
                        Icon(Icons.Default.FolderOpen, contentDescription = "Btn to load custom file", tint = MaterialTheme.colorScheme.onSecondary)
                    }
                }

                if (getPlatform().name.contains("Android", ignoreCase = true)) {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("Scanner un QR Code") } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = {
                            scope.launch {
                                drawerState.close()
                                openQRCodeScanner { scannedUri ->
                                    if (scannedUri.startsWith("feufaro://")) {
                                        scope.launch {
                                            DeepLinkHandler.processDeeplinkData(
                                                uriString = scannedUri,
                                                sharedScreenModel = sharedScreenModel,
                                                solfaScreenModel = solfaScreenModel
                                            )
                                        }
                                    }
                                }
                            }
                        }) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Btn to scan QR code", tint = MaterialTheme.colorScheme.onSecondary)
                        }
                    }
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Gèrer la playlist") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {
                        onPlaylistSreen()
                        scope.launch { drawerState.close() }
                    }) {
                        Icon(Icons.AutoMirrored.Default.FeaturedPlayList, contentDescription = "Btn to manage playlist", tint = MaterialTheme.colorScheme.onSecondary)
                    }
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Paramètres") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {
                        onSettingsCheck()
                        scope.launch { drawerState.close() }
                    }) {
                        Icon(Icons.Default.Settings, contentDescription = "Btn to settings", tint = MaterialTheme.colorScheme.onSecondary)
                    }
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("À propos") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {
                        onAboutCheck()
                        scope.launch { drawerState.close() }
                    }) {
                        Icon(Icons.Default.Info, contentDescription = "Btn to about", tint = MaterialTheme.colorScheme.onSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerHeaderSticky(
    title: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    count: Int
) {
    val rotation by animateFloatAsState(if (isExpanded) 180f else 0f)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().clickable { onToggle() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = "Title $title", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                text = title.uppercase(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.1f),
                shape = MaterialTheme.shapes.extraSmall
            ) {
                Text(
                    text = count.toString() ,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Title $title arrow",
                modifier = Modifier.rotate(rotation)
            )
        }
    }
}

@Composable
fun DrawerItemLabel(item: DrawerItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val hasAlt = item.firstNotes.isNotBlank()
        Column(modifier = Modifier.weight(1f)) {
            if(!hasAlt) {
                Text(text = item.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall)
                Text(text = item.contentTitle, style = MaterialTheme.typography.labelSmall, maxLines = 1)
            } else {
                Text(text = item.contentTitle, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(text = item.firstNotes, maxLines = 1,
                    fontStyle = FontStyle.Italic, style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 4.sp,
                        fontWeight = FontWeight.ExtraLight
                    )
                )
            }
        }
    }
}

@Composable
fun CustomSwitchItem(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    thumbIcon: ImageVector
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.error,
                checkedTrackColor = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                uncheckedThumbColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.4f),
                uncheckedTrackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
                uncheckedBorderColor =  MaterialTheme.colorScheme.error.copy(alpha = 0.2f),
            ),
            modifier = Modifier.scale(0.8f),
            thumbContent = {
                Icon(
                    imageVector = if (checked) thumbIcon else Icons.Default.Visibility,
                    contentDescription = "Toggle $label",
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
@Composable
fun DrawerPlaylistRow(
    name: String,
    songCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    onDelete: () -> Unit,
    onShare: () -> Unit,
) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f)

    Surface(
        shape = RoundedCornerShape(5.dp),
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 48.dp)
                .padding(start = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (expanded) "Replier $name" else "Déplier $name",
                modifier = Modifier.rotate(rotation).size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (songCount <= 1) "$songCount partition" else "$songCount partitions",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.QrCode2,
                    contentDescription = "Partager la playlist $name",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onPlay,
                enabled = songCount > 0,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Lancer la playlist $name",
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Supprimer la playlist $name",
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun DrawerPlaylistSongRow(
    title: String,
    contentTitle: String,
    selected: Boolean,
    enabled: Boolean,
    stzS: Set<Int>,
    onClick: () -> Unit,
) {
    val stz = summarizeVerses(stzS)
    val verses = if(stzS.isEmpty()) "" else ": ${stz}"
    NavigationDrawerItem(
        icon = {
            Text("♪", fontSize = 20.sp)
        },
        label = {
            Column {
                Text(
                    text = "$title$verses",
                    fontWeight = FontWeight.SemiBold,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = contentTitle,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        selected = selected,
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(5.dp),
        modifier = Modifier.padding(start = 28.dp, end = 12.dp, top = 2.dp, bottom = 2.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f),
            selectedTextColor = MaterialTheme.colorScheme.onSecondary
        )
    )
}