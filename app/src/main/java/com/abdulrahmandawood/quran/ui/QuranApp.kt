package com.abdulrahmandawood.quran.ui

import android.Manifest
import android.app.Activity
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.abdulrahmandawood.quran.core.util.QuranFirebaseMessagingService
import kotlinx.coroutines.delay
import com.abdulrahmandawood.quran.ui.components.AudioPlayerBar
import com.abdulrahmandawood.quran.ui.components.SadaqahJariyahButton
import com.abdulrahmandawood.quran.ui.components.SadaqahJariyahDialog
import com.abdulrahmandawood.quran.ui.screens.AdhkarAudioHubScreen
import com.abdulrahmandawood.quran.ui.screens.BookmarksAndNotesScreen
import com.abdulrahmandawood.quran.ui.screens.DashboardScreen
import com.abdulrahmandawood.quran.ui.screens.HomeScreen
import com.abdulrahmandawood.quran.ui.screens.MushafReaderScreen
import com.abdulrahmandawood.quran.ui.screens.PrayerScreen
import com.abdulrahmandawood.quran.ui.screens.ProgressAndMoreScreen
import com.abdulrahmandawood.quran.ui.screens.SearchScreen
import com.abdulrahmandawood.quran.ui.theme.LocalQuranPalette
import com.abdulrahmandawood.quran.ui.viewmodel.MainViewModel
import kotlinx.coroutines.launch

private enum class AppDestination(val labelAr: String) {
    DASHBOARD("الرئيسية"),
    QURAN("المصحف"),
    PRAYER("الصلاة"),
    ADHKAR("الأذكار"),
    PROGRESS("إنجازاتي"),
    SEARCH("بحث"),
    BOOKMARKS("فواصل"),
    READER("القراءة")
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
    val userStats by viewModel.userStats.collectAsStateWithLifecycle()
    val prayerTimings by viewModel.prayerTimings.collectAsStateWithLifecycle()
    val prayerLoading by viewModel.prayerLoading.collectAsStateWithLifecycle()
    val prayerError by viewModel.prayerError.collectAsStateWithLifecycle()
    val previewingAdhanId by viewModel.previewingAdhanId.collectAsStateWithLifecycle()
    val adhanDownloadStates by viewModel.adhanDownloadStates.collectAsStateWithLifecycle()
    val loadedPages by viewModel.loadedPages.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val highlightedAyahKey by viewModel.highlightedAyahKey.collectAsStateWithLifecycle()
    val showAudioBar by viewModel.showAudioBar.collectAsStateWithLifecycle()
    val audioState by viewModel.audioState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(AppDestination.DASHBOARD) }
    var prayerInitialSubTab by remember { mutableIntStateOf(0) }
    var adhkarInitialSubTab by remember { mutableIntStateOf(0) }
    var readerPage by remember { mutableIntStateOf(settings.lastReadPage) }
    var showSadaqahDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current
    var fcmStatusText by remember { mutableStateOf("جاري التحقق من اتصال Firebase...") }
    var fcmToken by remember { mutableStateOf<String?>(null) }
    var firebaseReady by remember { mutableStateOf(QuranFirebaseMessagingService.isFirebaseInitialized(context)) }
    var systemNotificationsAllowed by remember {
        mutableStateOf(QuranFirebaseMessagingService.hasNotificationPermission(context))
    }

    LaunchedEffect(showNotificationsDialog, settings.pushNotificationsEnabled) {
        if (showNotificationsDialog) {
            val initError = QuranFirebaseMessagingService.diagnoseFirebaseReason(context)
            firebaseReady = initError == null
            systemNotificationsAllowed = QuranFirebaseMessagingService.hasNotificationPermission(context)
            if (!firebaseReady) {
                fcmStatusText = initError ?: "غير متصل بـ Firebase"
                fcmToken = null
            } else {
                fcmStatusText = if (settings.pushNotificationsEnabled) "جاري التحقق من قناة all_users..." else "تم إيقاف الإشعارات العامة"
                QuranFirebaseMessagingService.fetchFcmToken(context) { token ->
                    fcmToken = token
                }
                if (settings.pushNotificationsEnabled) {
                    QuranFirebaseMessagingService.setGeneralTopicSubscription(context, true) { ok, err ->
                        fcmStatusText = if (ok) {
                            "متصل ومشترك في قناة all_users ✓"
                        } else {
                            "تعذر الاشتراك: ${err ?: "خطأ غير معروف"}"
                        }
                    }
                }
            }
        }
    }
    var permanentlyDeniedNotification by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val allowed = granted && QuranFirebaseMessagingService.hasNotificationPermission(context)
        systemNotificationsAllowed = allowed
        if (allowed) {
            permanentlyDeniedNotification = false
            if (settings.pushNotificationsEnabled) {
                QuranFirebaseMessagingService.setGeneralTopicSubscription(context, true)
            }
            Toast.makeText(context, "تم تفعيل الإشعارات بنجاح", Toast.LENGTH_SHORT).show()
        } else {
            val activity = context as? Activity
            val canAskAgain = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null) {
                ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            } else {
                false
            }
            if (!canAskAgain) {
                permanentlyDeniedNotification = true
            }
        }
    }

    val requestNotificationPermission: () -> Unit = {
        val currentlyAllowed = QuranFirebaseMessagingService.hasNotificationPermission(context)
        systemNotificationsAllowed = currentlyAllowed
        if (currentlyAllowed) {
            Toast.makeText(context, "الإشعارات مفعّلة بالفعل على جهازك", Toast.LENGTH_SHORT).show()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permanentlyDeniedNotification) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            Toast.makeText(context, "فعّل الإشعارات من إعدادات الهاتف", Toast.LENGTH_SHORT).show()
            QuranFirebaseMessagingService.openNotificationSettings(context)
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                systemNotificationsAllowed = QuranFirebaseMessagingService.hasNotificationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !QuranFirebaseMessagingService.hasNotificationPermission(context)
        ) {
            delay(700)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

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
                        text = "الإصدار 1.2.0 · مجاني وخالٍ من الإعلانات",
                        style = MaterialTheme.typography.labelMedium.copy(color = palette.textMuted)
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = palette.divider)
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text("الرئيسية") },
                        selected = destination == AppDestination.DASHBOARD,
                        onClick = { destination = AppDestination.DASHBOARD; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("المصحف الشريف") },
                        selected = destination == AppDestination.QURAN,
                        onClick = { destination = AppDestination.QURAN; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("الصلاة والقبلة والتقويم الهجري") },
                        selected = destination == AppDestination.PRAYER,
                        onClick = {
                            prayerInitialSubTab = 0
                            destination = AppDestination.PRAYER
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("الأذكار الصوتية والمسبحة") },
                        selected = destination == AppDestination.ADHKAR,
                        onClick = {
                            adhkarInitialSubTab = 0
                            destination = AppDestination.ADHKAR
                            scope.launch { drawerState.close() }
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("البحث في القرآن") },
                        selected = destination == AppDestination.SEARCH,
                        onClick = { destination = AppDestination.SEARCH; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("الفواصل والملاحظات") },
                        selected = destination == AppDestination.BOOKMARKS,
                        onClick = { destination = AppDestination.BOOKMARKS; scope.launch { drawerState.close() } }
                    )
                    NavigationDrawerItem(
                        label = { Text("الإشعارات والتنبيهات") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showNotificationsDialog = true
                        }
                    )
                    NavigationDrawerItem(
                        label = { Text("إنجازاتي والختمة والإعدادات") },
                        selected = destination == AppDestination.PROGRESS,
                        onClick = { destination = AppDestination.PROGRESS; scope.launch { drawerState.close() } }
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
                                text = when (destination) {
                                    AppDestination.DASHBOARD -> "القرآن الكريم"
                                    AppDestination.QURAN -> "المصحف الشريف"
                                    AppDestination.PRAYER -> "الصلاة والقبلة"
                                    AppDestination.ADHKAR -> "الأذكار والمسبحة"
                                    AppDestination.PROGRESS -> "إنجازاتي والمزيد"
                                    AppDestination.SEARCH -> "البحث في الآيات"
                                    AppDestination.BOOKMARKS -> "الفواصل والملاحظات"
                                    AppDestination.READER -> ""
                                },
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = { scope.launch { drawerState.open() } }) {
                                Icon(Icons.Default.Menu, contentDescription = "القائمة الجانبية")
                            }
                        },
                        actions = {
                            IconButton(onClick = { showNotificationsDialog = true }) {
                                Icon(
                                    imageVector = if (systemNotificationsAllowed && settings.pushNotificationsEnabled) {
                                        Icons.Default.NotificationsActive
                                    } else {
                                        Icons.Default.NotificationsOff
                                    },
                                    contentDescription = "الإشعارات",
                                    tint = if (systemNotificationsAllowed && settings.pushNotificationsEnabled) {
                                        palette.accent
                                    } else {
                                        palette.gold
                                    }
                                )
                            }
                            IconButton(onClick = { destination = AppDestination.SEARCH }) {
                                Icon(Icons.Default.Search, contentDescription = "بحث")
                            }
                            IconButton(onClick = { destination = AppDestination.BOOKMARKS }) {
                                Icon(Icons.Default.Bookmark, contentDescription = "فواصل")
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
                                selected = destination == AppDestination.DASHBOARD,
                                onClick = { destination = AppDestination.DASHBOARD },
                                icon = { Icon(Icons.Default.Home, contentDescription = null) },
                                label = { Text("الرئيسية") }
                            )
                            NavigationBarItem(
                                selected = destination == AppDestination.QURAN || destination == AppDestination.SEARCH || destination == AppDestination.BOOKMARKS,
                                onClick = { destination = AppDestination.QURAN },
                                icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                                label = { Text("المصحف") }
                            )
                            NavigationBarItem(
                                selected = destination == AppDestination.PRAYER,
                                onClick = { destination = AppDestination.PRAYER },
                                icon = { Icon(Icons.Default.Mosque, contentDescription = null) },
                                label = { Text("الصلاة") }
                            )
                            NavigationBarItem(
                                selected = destination == AppDestination.ADHKAR,
                                onClick = { destination = AppDestination.ADHKAR },
                                icon = { Icon(Icons.Default.SelfImprovement, contentDescription = null) },
                                label = { Text("الأذكار") }
                            )
                            NavigationBarItem(
                                selected = destination == AppDestination.PROGRESS,
                                onClick = { destination = AppDestination.PROGRESS },
                                icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null) },
                                label = { Text("إنجازاتي") }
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
                    AppDestination.DASHBOARD -> DashboardScreen(
                        settings = settings,
                        timings = prayerTimings,
                        stats = userStats,
                        onContinueReading = { openReader(it) },
                        onOpenQuranTab = { destination = AppDestination.QURAN },
                        onOpenPrayerTab = { sub ->
                            prayerInitialSubTab = sub
                            destination = AppDestination.PRAYER
                        },
                        onOpenAdhkarTab = { sub ->
                            adhkarInitialSubTab = sub
                            destination = AppDestination.ADHKAR
                        },
                        onOpenProgressTab = { destination = AppDestination.PROGRESS },
                        onOpenSadaqahDialog = { showSadaqahDialog = true },
                        systemNotificationsAllowed = systemNotificationsAllowed,
                        onRequestNotificationPermission = requestNotificationPermission
                    )

                    AppDestination.QURAN -> HomeScreen(
                        surahs = surahs,
                        juzs = juzs,
                        khatmahBookmark = khatmahBookmark,
                        lastReadPage = if (settings.lastSavedAtMillis > 0L) settings.lastSavedPage else settings.lastReadPage,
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
                        onBack = { destination = AppDestination.DASHBOARD },
                        onPageVisible = { viewModel.onPageVisible(it) },
                        onSaveProgress = { page, surahName, ayah ->
                            viewModel.saveReadingProgress(page, surahName, ayah)
                        },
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

                    AppDestination.PRAYER -> PrayerScreen(
                        settings = settings,
                        timings = prayerTimings,
                        isLoading = prayerLoading,
                        errorText = prayerError,
                        previewingAdhanId = previewingAdhanId,
                        adhanDownloadStates = adhanDownloadStates,
                        initialSubTab = prayerInitialSubTab,
                        onRefresh = { viewModel.refreshPrayerTimings() },
                        onSelectCity = { viewModel.selectCityPreset(it) },
                        onUpdateGps = { lat, lon -> viewModel.updateGpsCoordinates(lat, lon) },
                        onUpdateAdhanPrefs = { en, pre, voice -> viewModel.updateAdhanPreferences(en, pre, voice) },
                        onPreviewAdhan = { viewModel.previewAdhan(it) },
                        onDownloadAdhan = { viewModel.downloadAdhanVoice(it) },
                        onDeleteAdhan = { viewModel.deleteCachedAdhanVoice(it) },
                        onUpdateOccasionAlerts = { w, m, d, r -> viewModel.updateOccasionAlerts(w, m, d, r) }
                    )

                    AppDestination.ADHKAR -> AdhkarAudioHubScreen(
                        selectedReciterId = settings.adhkarReciterId,
                        stats = userStats,
                        initialSubTab = adhkarInitialSubTab,
                        khatmahPlan = khatmahPlan,
                        khatmahHistory = khatmahHistory,
                        tasbeehSoundEnabled = settings.tasbeehSoundEnabled,
                        tasbeehSessions = tasbeehSessions,
                        onSelectReciter = { viewModel.setAdhkarReciter(it) },
                        onMarkAdhkarDone = { viewModel.markAdhkarCompleted(it) },
                        onToggleTasbeehSound = { viewModel.setTasbeehSound(it) },
                        onSaveTasbeehSession = { key, count, note -> viewModel.saveTasbeehSession(key, count, note) },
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

                    AppDestination.PROGRESS -> ProgressAndMoreScreen(
                        stats = userStats,
                        settings = settings,
                        cachedPageCount = cachedPageCount,
                        khatmahPlan = khatmahPlan,
                        khatmahHistory = khatmahHistory,
                        onUpdateKhatmah = { days, page, reminder, hour, minute ->
                            viewModel.updateKhatmahPlan(days, page, reminder, hour, minute)
                        },
                        onCompleteTodayWird = { viewModel.completeTodayWird() },
                        onDeleteKhatmahHistory = { viewModel.deleteKhatmahHistory(it) },
                        onOpenPage = { openReader(it) },
                        onSetTheme = { viewModel.setTheme(it) },
                        onSetKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                        onSelectReciter = { viewModel.selectReciter(it) },
                        onStartOfflineDownload = { viewModel.startFullOfflineDownload() },
                        onOpenSadaqahDialog = { showSadaqahDialog = true },
                        systemNotificationsAllowed = systemNotificationsAllowed,
                        onRequestNotificationPermission = requestNotificationPermission,
                        onOpenNotificationSettings = { QuranFirebaseMessagingService.openNotificationSettings(context) },
                        onSetPushNotificationsEnabled = { viewModel.setPushNotificationsEnabled(it) }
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
                }
            }
        }
    }

    if (showNotificationsDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationsDialog = false },
            containerColor = palette.surface,
            icon = {
                Icon(
                    imageVector = if (systemNotificationsAllowed) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                    contentDescription = null,
                    tint = if (systemNotificationsAllowed) palette.accent else palette.gold
                )
            },
            title = {
                Text(
                    text = "إعدادات الإشعارات",
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (systemNotificationsAllowed) {
                            "إذن الإشعارات مفعّل على جهازك."
                        } else {
                            "إذن الإشعارات غير مفعّل بعد على جهازك. اضغط الزر بالأسفل لتصلك إشعارات الأذان والتحديثات الجديدة."
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (systemNotificationsAllowed) palette.accent else palette.gold
                        )
                    )
                    Text(
                        text = fcmStatusText,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = if (firebaseReady && fcmStatusText.contains("✓")) palette.accent else palette.textMuted
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "إشعارات وتحديثات التطبيق العامة",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.pushNotificationsEnabled,
                            onCheckedChange = { viewModel.setPushNotificationsEnabled(it) }
                        )
                    }
                    if (!systemNotificationsAllowed) {
                        Button(
                            onClick = {
                                showNotificationsDialog = false
                                requestNotificationPermission()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تفعيل إذن الإشعارات الآن")
                        }
                    } else {
                        Button(
                            onClick = {
                                val sent = QuranFirebaseMessagingService.sendLocalTestNotification(context)
                                Toast.makeText(
                                    context,
                                    if (sent) "تم إرسال إشعار تجريبي محلي" else "تعذر الإظهار — تحقق من إذن الإشعارات",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("تجربة إشعار محلي الآن")
                        }
                    }
                    if (fcmToken != null) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(fcmToken.orEmpty()))
                                Toast.makeText(context, "تم نسخ رمز الجهاز للاختبار في Firebase", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("نسخ رمز الجهاز (FCM Token)")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showNotificationsDialog = false
                            QuranFirebaseMessagingService.openNotificationSettings(context)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("فتح إعدادات الإشعارات في الهاتف")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNotificationsDialog = false }) {
                    Text("إغلاق")
                }
            }
        )
    }

    if (showSadaqahDialog) {
        SadaqahJariyahDialog(onDismiss = { showSadaqahDialog = false })
    }
}
