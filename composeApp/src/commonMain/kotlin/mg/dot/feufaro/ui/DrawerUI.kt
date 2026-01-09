package mg.dot.feufaro.ui

import SharedScreenModel
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.*
import mg.dot.feufaro.data.DrawerItem
import mg.dot.feufaro.data.getDrawerItems
import mg.dot.feufaro.getPlatform
import mg.dot.feufaro.solfa.Solfa
import mg.dot.feufaro.viewmodel.SolfaScreenModel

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

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            focusRequester.requestFocus()
        }
    }
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            SimpleDrawerContent(
                items, solfaScreenModel, sharedScreenModel, currentActivePath, drawerState, scope,
                onScannerButtonClick = {
                    scope.launch { drawerState.close() }
                    onScannerButtonClick()
                }
            )
        },
        content = {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    TopAppBar(
                        modifier = Modifier
                                    .height(55.dp)
                                    .windowInsetsPadding(WindowInsets.statusBars),
                        title = {
                            Column (
                                modifier= Modifier
                                                    .fillMaxSize()
                                                    .verticalScroll(scrollState)
                            ) {
                                AnimatedContent(
                                    targetState = isSearchActive,
                                    label = "Search Transition"
                                ) {
                                    targetIsActive ->
                                    if(targetIsActive) {
                                        TextField(
                                            value = textInput,
                                            onValueChange = { newValue ->
                                                textInput = newValue
                                                sharedScreenModel.updateSearchTxt(newValue)
                                            },
                                            placeholder = {
                                                Text("Rechercher...")
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Search,
                                                    contentDescription = "Icône de recherche",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            },
                                            textStyle = MaterialTheme.typography.titleLarge.copy(
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            modifier = Modifier
                                                .focusRequester(focusRequester)
                                                .fillMaxWidth()
                                        )
                                    } else {
                                        Text(songTitle,
                                            modifier = Modifier.weight(1f, fill = true),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = {
                                scope.launch { drawerState.open() }
                            }) {
                                Icon(Icons.Filled.Menu, contentDescription = "Ouvrir Menu")
                            }
                        },
                        actions = {
                            if (isSearchActive) {
                                IconButton(onClick = {
                                    textInput = ""
                                    isSearchActive = false
                                }) {
                                    Icon(Icons.Default.Close, contentDescription = "Annuler la recherche")
                                }
                            } else {
                                Text(
                                    text = measure,
                                    modifier = Modifier.weight(1f, fill = false),
                                    fontSize = 20.sp,
                                    maxLines = 2,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = songKey,
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(onClick = {
                                    isSearchActive = true
                                }) {
                                    Icon(Icons.Default.Search, contentDescription = "Rechercher")
                                }
                            }

                        },
                        colors = TopAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = MaterialTheme.colorScheme.onPrimary,
                            actionIconContentColor = MaterialTheme.colorScheme.onPrimary,
                            navigationIconContentColor = MaterialTheme.colorScheme.onPrimary,
                            scrolledContainerColor = MaterialTheme.colorScheme.onPrimary,
                        )
                    )
                },
                floatingActionButton = {
                    FloatingActionButton (
                        onClick = {
                            sharedScreenModel.toggleQRCodeVisibility()
                        },
                        modifier = Modifier.alpha(0.5f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Partager",
                            tint = Color.Blue
                        )
                    }
                }
            ) {
                paddingValues ->

                Box(modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .windowInsetsPadding(WindowInsets.ime)
                ){
                    content(PaddingValues(0.dp))
                if (sharedScreenModel.isQRCodeVisible.value) {
                    QRDisplay(sharedScreenModel = sharedScreenModel)
                } else {
                        if (filteredSongs.isNotEmpty()) {
                             Column(
                                modifier = Modifier
                                    .fillMaxWidth(0.65f)
                                    .heightIn(max = 350.dp)
                                    .align(Alignment.TopCenter)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape = MaterialTheme.shapes.medium)
                            ){
                                if (filteredSongs.isNotEmpty()) {
                                    LazyColumn(Modifier.fillMaxSize()) {
                                        itemsIndexed(filteredSongs){ index, item ->
                                            ListItem(
                                                headlineContent = { Text(item.title) },
                                                supportingContent = { Text(item.path, maxLines = 1) },
                                                modifier = Modifier.clickable {
                                                    sharedScreenModel.updateSearchTxt("")
                                                    sharedScreenModel.reset()
                                                    solfaScreenModel.loadFromFile(item.path)
                                                    isSearchActive = false
                                                }
                                            )
                                            HorizontalDivider()
                                        }
                                    }
                                } else if (songTitle.trim().isNotEmpty() && songTitle != sharedScreenModel.songTitle.value) {
                                    Text(
                                        text = "Aucune chanson trouvée pour \"$songTitle\"",
                                        modifier = Modifier.padding(16.dp)
                                    )
                                } else {
                                    content(paddingValues)
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun SimpleDrawerContent(
    items: List<DrawerItem>,
    solfaScreenModel: SolfaScreenModel,
    sharedScreenModel: SharedScreenModel,
    activePath: String = Solfa.currentFile,
    drawerState: DrawerState,
    scope: CoroutineScope,
    onScannerButtonClick: () -> Unit
) {
    var searchTxt by remember { mutableStateOf("") }

    val context = getPlatform()


    ModalDrawerSheet(
        modifier = Modifier.width(300.dp)
    ) {
        Box (
            modifier = Modifier.fillMaxSize()
        )
        {
            val lazyListState = rememberLazyListState()
            ScrollableDrawerContent(
                lazyListState = lazyListState,
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    state = lazyListState,
                ){
                    stickyHeader {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.fillParentMaxWidth()
                        ) {
                            Text(
                                "Liste des solfa disponibles",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                    itemsIndexed(items){ index, item ->
                        val isSelected = item.path == activePath
                        val title = item.title
                        var isFfpm = false
                        var isEws = false
                        var isFF = false

                        if (title.startsWith("ffpm")) {
                            isFfpm = true
                        } else if(title.startsWith("ews")) {
                            isEws = true
                        } else {
                            isFF = true
                        }
                        NavigationDrawerItem(
                            label = {
                                Text(item.title)
                            },
                                icon = {
                                    val isIcon = when {
                                        isFfpm -> Icons.Filled.MenuBook
                                        isEws -> Icons.Filled.MusicNote
                                        isFF -> Icons.Filled.Book
                                        else -> Icons.Filled.Menu
                                    }
                                    Icon(
                                        isIcon,
                                        contentDescription = "",
                                        tint = Color.Blue
                                    )
                                },
                            badge = {
                                Icon(
                                    Icons.Filled.Menu,
                                    contentDescription = ""
                                )
                            },
                            selected = if(isSelected){ true } else { false },
                            onClick = {
                                scope.launch {
                                    drawerState.close()
                                }
                                sharedScreenModel.reset()
                                solfaScreenModel.loadFromFile(item.path)
                            }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                                        .fillMaxWidth()
                                        .align(Alignment.BottomCenter)
                                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row (

                        ) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    onScannerButtonClick()
                                }
                            ) {
                                Text("Scanner")
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Button(
                                onClick = {
                                scope.launch {
                                    drawerState.close()
                                }
                                solfaScreenModel.loadCustomFile()
                                }
                            ) {
                                Text("Importer")
                            }
                        }
                    }
                }
            }
        }
    }
}