package com.abdulrahmandawood.quran.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abdulrahmandawood.quran.ui.components.AudioPlayerBar
import com.abdulrahmandawood.quran.ui.components.SadaqahJariyahButton
import com.abdulrahmandawood.quran.ui.components.SadaqahJariyahDialog
import com.abdulrahmandawood.quran.ui.screens.BookmarksAndNotesScreen
import com.abdulrahmandawood.quran.ui.screens.HomeScreen
import com.abdulrahmandawood.quran.ui.screens.MushafReaderScreen
import com.abdulrahmandawood.quran.ui.screens.SearchScreen
import com.abdulrahmandawood.quran.ui.screens.SettingsScreen
import com.abdulrahmandawood.quran.ui.screens.ToolsScreen
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette
import com.abdulrahmandawood.quran.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private enum class AppDestination(val labelAr: String) {
    HOME("الرئيسية"),
    SEARCH("البحث"),
    BOOKMARKS("الفواصل"),
    TOOLS("الأدوات"),
    SETTINGS("الإعدادات"),
    READER("المصحف")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val palette = LocalQuranPalette.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val juzs by viewModel.juzs.collectAsStateWithLifecycle()
    val cachedPageCount by viewModel.cachedPageCount.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val khatmahBookmark by viewModel.khatmahBookmark.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val khatmahPlan by viewModel.khatmahPlan.collectAsStateWithLifecycle()
    val khatmahHistory by viewModel.khatmahHistory.collectAsStateWithLifecycle()
    val tasbeehSessions by viewModel.tasbeehSessions.collectAsStateWithLifecycle()
    val loadedPages by viewModel.loadedPages.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val highlightedAyahKey by viewModel.highlightedAyahKey.collectAsStateWithLifecycle()
    val showAudioBar by viewModel.showAudioBar.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(AppDestination.HOME) }
    var readerPage by remember { mutableIntStateOf(settings.lastReadPage) }
    var showSadaqahDialog by remember { mutableStateOf(false) }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    fun openReader(page: Int, highlightKey: String? = null) {
        readerPage = page.coerceIn(1, 604)
        viewModel.setHighlightedAyah(highlightKey)
        destination = AppDestination.READER
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = palette.surface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "القرآن الكريم",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "الإصدار 1.0.0 · يعمل بدون إنترنت",
                        style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.divider)
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text("الفهرس والرئيسية") },
                        selected = destination == AppDestination.HOME,
                        onClick = { destination = AppDestination.HOME; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("البحث الذكي") },
                        selected = destination == AppDestination.SEARCH,
                        onClick = { destination = AppDestination.SEARCH; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("الفواصل والملاحظات") },
                        selected = destination == AppDestination.BOOKMARKS,
                        onClick = { destination = AppDestination.BOOKMARKS; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("الختمة والمسبحة والأذكار") },
                        selected = destination == AppDestination.TOOLS,
                        onClick = { destination = AppDestination.TOOLS; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("الإعدادات وحول التطبيق") },
                        selected = destination == AppDestination.SETTINGS,
                        onClick = { destination = AppDestination.SETTINGS; scope.launch { drawerState.close() } }
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    SadaqahJariyahButton(onClick = {
                        scope.launch { drawerState.close() }
                        showSadaqahDialog = true
                    })
                }
            }
        }
    ) {
        Scaffold(
            containerColor = palette.background,
            topBar = {
                if (destination != AppDestination.READER) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = palette.surface,
                            titleContentColor = palette.textPrimary
                        ),
                        title = {
                            Text(
                                text = "القرآن الكريم",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "القائمة الجانبية")
                            }
                        }
                    )
                }
            },
            bottomBar = {
                Column {
                    if (showAudioBar) {
                        AudioPlayerBar(
                            state = audioState,
                            onTogglePlayPause = { viewModel.audioPlayer.togglePlayPause() },
                            onStop = { viewModel.hideAudioBar() },
                            onSelectReciter = { viewModel.selectReciter(it) },
                            onCycleRepeat = { viewModel.cycleRepeatCount() },
                            onDownloadSurah = { viewModel.downloadSurahAudio(it) }
                        )
                    }
                    if (destination != AppDestination.READER) {
                        NavigationBar(containerColor = palette.surface) {
                            NavigationBarItem(
                                selected = destination == AppDestination.HOME,
                                onClick = { destination = AppDestination.HOME },
                                icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                label = { Text("الرئيسية") }
                            )
                            NavigationBarItem(
                                selected = destination == AppDestination.SEARCH,
                                onClick = { destination = AppDestination.SEARCH },
                                icon = { Icon(Icons.Default.Search, contentDescription = null) },
                                label = { Text("بحث") }
                            )
                            NavigationBarItem(
                                selected = destination == AppDestination.BOOKMARKS,
                                onClick = { destination = AppDestination.BOOKMARKS },
                                icon = { Icon(Icons.Default.Bookmark, contentDescription = null) },
                                label = { Text("فواصل") }
                            )
                            NavigationBarItem(
                                selected = destination == AppDestination.TOOLS,
                                onClick = { destination = AppDestination.TOOLS },
                                icon = { Icon(Icons.Default.Mosque, contentDescription = null) },
                                label = { Text("أدوات") }
                            )
                            NavigationBarItem(
                                selected = destination == AppDestination.SETTINGS,
                                onClick = { destination = AppDestination.SETTINGS },
                                icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                                label = { Text("المزيد") }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (destination) {
                    AppDestination.HOME -> HomeScreen(
                        surahs = surahs,
                        juzs = juzs,
                        khatmahBookmark = khatmahBookmark,
                        lastReadPage = settings.lastReadPage,
                        cachedPageCount = cachedPageCount,
                        downloadProgress = downloadProgress,
                        onOpenPage = { openReader(it) },
                        onStartOfflineDownload = { viewModel.startFullOfflineDownload() },
                        onOpenSadaqahDialog = { showSadaqahDialog = true }
                    )

                    AppDestination.READER -> MushafReaderScreen(
                        initialPage = readerPage,
                        loadedPages = loadedPages,
                        settings = settings,
                        highlightedAyahKey = highlightedAyahKey,
                        onBack = { destination = AppDestination.HOME },
                        onPageVisible = { viewModel.onPageVisible(it) },
                        onRetryPage = { viewModel.loadPage(it, forceRefresh = true) },
                        onBookmark = { ayah, category -> viewModel.saveBookmark(ayah, category) },
                        onLoadNote = { surah, ayah -> viewModel.getNoteForAyah(surah, ayah)?.noteText.orEmpty() },
                        onSaveNote = { ayah, text -> viewModel.saveNote(ayah, text) },
                        onPlayAyah = { viewModel.playAyah(it) },
                        onPlayPage = { viewModel.playPage(it) },
                        onPlayAyahRange = { surah, start, end, repeat -> viewModel.playAyahRange(surah, start, end, repeat) },
                        onSetTheme = { viewModel.setTheme(it) },
                        onSetFontSize = { viewModel.setFontSize(it) },
                        onSetLineSpacing = { viewModel.setLineSpacing(it) },
                        onSetFontStyle = { viewModel.setFontStyle(it) },
                        onSetKeepScreenOn = { viewModel.setKeepScreenOn(it) }
                    )

                    AppDestination.SEARCH -> SearchScreen(
                        query = searchQuery,
                        results = searchResults,
                        cachedPageCount = cachedPageCount,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onOpenAyah = { ayah -> openReader(ayah.page, ayah.key) }
                    )

                    AppDestination.BOOKMARKS -> BookmarksAndNotesScreen(
                        bookmarks = bookmarks,
                        notes = notes,
                        onOpenPageAndAyah = { page, key -> openReader(page, key) },
                        onDeleteBookmark = { viewModel.deleteBookmark(it) },
                        onDeleteNote = { viewModel.deleteNote(it) }
                    )

                    AppDestination.TOOLS -> ToolsScreen(
                        khatmahPlan = khatmahPlan,
                        khatmahHistory = khatmahHistory,
                        tasbeehSoundEnabled = settings.tasbeehSoundEnabled,
                        tasbeehSessions = tasbeehSessions,
                        onToggleTasbeehSound = { viewModel.setTasbeehSound(it) },
                        onSaveTasbeehSession = { key, count, note ->
                            viewModel.saveTasbeehSession(key, count, note)
                        },
                        onDeleteTasbeehSession = { viewModel.deleteTasbeehSession(it) },
                        onUpdateKhatmah = { days, page, reminder, hour, minute ->
                            viewModel.updateKhatmahPlan(days, page, reminder, hour, minute)
                        },
                        onCompleteTodayWird = { viewModel.completeTodayWird() },
                        onDeleteKhatmahHistory = { viewModel.deleteKhatmahHistory(it) },
                        onOpenPage = { openReader(it) },
                        observeTasbeeh = { viewModel.observeTasbeeh(it) },
                        onSaveTasbeeh = { key, count -> viewModel.saveTasbeeh(key, count) }
                    )

                    AppDestination.SETTINGS -> SettingsScreen(
                        settings = settings,
                        cachedPageCount = cachedPageCount,
                        onSetTheme = { viewModel.setTheme(it) },
                        onSetKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                        onSelectReciter = { viewModel.selectReciter(it) },
                        onStartOfflineDownload = { viewModel.startFullOfflineDownload() },
                        onOpenSadaqahDialog = { showSadaqahDialog = true }
                    )
                }
            }
        }
    }

    if (showSadaqahDialog) {
        SadaqahJariyahDialog(onDismiss = { showSadaqahDialog = false })
    }
}
