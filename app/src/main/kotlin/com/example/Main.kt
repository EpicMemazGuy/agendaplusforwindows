package com.example

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowDecoration
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowScope
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.example.desktop.DeepLinkRegistration
import com.example.desktop.DesktopPlatform
import com.example.desktop.DesktopSnackbar
import com.example.desktop.SingleInstance
import com.example.model.*
import com.example.ui.AgendaViewModel
import com.example.ui.AppTab
import com.example.ui.MeerSection
import com.example.ui.components.AgendaWindowTitleBar
import com.example.ui.components.AppDesktopSidebar
import com.example.ui.components.DesktopWindowChromeState
import com.example.ui.components.DesktopWindowMode
import com.example.ui.components.WindowResizeOverlay
import com.example.ui.components.rememberDesktopWindowChromeState
import com.example.ui.dialogs.AddTaskDialog
import com.example.ui.dialogs.ClassmateGapFinderSheet
import com.example.ui.dialogs.CustomScheduleItemDialog
import com.example.ui.dialogs.GradeExportSheet
import com.example.ui.dialogs.GradeUnboxingDialog
import com.example.ui.dialogs.InAppBrowserScreen
import com.example.ui.dialogs.LoginDialog
import com.example.ui.dialogs.MagisterOAuthBrowserScreen
import com.example.ui.dialogs.OvergangsnormSimulatorSheet
import com.example.ui.dialogs.PomodoroTimerDialog
import com.example.ui.dialogs.RawConsoleDialog
import com.example.ui.dialogs.TestPrepChecklistSheet
import com.example.ui.dialogs.TodayModifySheet
import com.example.ui.dialogs.TutorialDialog
import com.example.ui.dialogs.UpdateDialog
import com.example.ui.dialogs.VakBewerkenBottomSheet
import com.example.ui.screens.CijfersScreen
import com.example.ui.screens.HuiswerkScreen
import com.example.ui.screens.KwtPickerBottomSheet
import com.example.ui.screens.MeerScreen
import com.example.ui.screens.RoosterScreen
import com.example.ui.screens.SetupWizardScreen
import com.example.ui.screens.TodayFeedScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.WhatIfBottomSheet
import com.example.ui.theme.AgendaPlusTheme
import kotlinx.coroutines.flow.collectLatest
import java.awt.Dimension
import java.time.LocalDate
import kotlin.math.round
import kotlin.math.roundToInt

private fun todayIsoLocal(): String = runCatching { LocalDate.now().toString() }.getOrDefault("")

private fun todayDayOfWeekLocal(): Int = runCatching { LocalDate.now().dayOfWeek.value }.getOrDefault(1)

/**
 * Windows desktop entry point (Compose Multiplatform / JVM).
 *
 * - Accepts agendaplus:// and m6loapp:// URLs as command line arguments (file associations).
 * - Keeps one single instance via a loopback socket; later launches forward the URL and focus the window.
 * - Registers HKCU\Software\Classes\agendaplus for the current user when packaged.
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main(args: Array<String>) {
    val initialDeepLink = args.firstOrNull { raw ->
        val value = raw.trim()
        value.startsWith("agendaplus://", ignoreCase = true) ||
            value.startsWith("m6loapp://", ignoreCase = true)
    }

    // startOrForward returns false when another instance is running and this launch was forwarded.
    if (!SingleInstance.startOrForward(initialDeepLink)) {
        return
    }
    DeepLinkRegistration.registerIfPackaged()

    application {
        val vm = remember { AgendaViewModel() }
        val windowState = rememberWindowState(
            size = DpSize(1280.dp, 760.dp),
            position = WindowPosition(Alignment.Center)
        )
        val chromeState = rememberDesktopWindowChromeState(windowState)

        Window(
            onCloseRequest = ::exitApplication,
            title = "Agenda+",
            state = windowState,
            icon = painterResource("icons/agendaplus.png"),
            decoration = WindowDecoration.Undecorated(0.dp),
            transparent = true,
            onKeyEvent = { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.key) {
                        Key.F5 -> {
                            vm.refreshAll()
                            true
                        }
                        Key.F11 -> {
                            chromeState.toggleFullscreen()
                            true
                        }
                        Key.Escape -> if (chromeState.isFullscreen) {
                            chromeState.exitFullscreen()
                            true
                        } else {
                            false
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
        ) {
            DisposableEffect(window) {
                chromeState.attach(window)
                onDispose { chromeState.detach() }
            }

            LaunchedEffect(Unit) {
                window.minimumSize = Dimension(960, 600)
            }

            LaunchedEffect(Unit) {
                SingleInstance.incoming.collectLatest { link ->
                    vm.handleDeepLink(link)
                    if (link != SingleInstance.FOCUS) {
                        DesktopPlatform.focusWindow(window)
                    }
                }
            }

            AgendaDesktopApp(
                vm = vm,
                chromeState = chromeState,
                onCloseRequest = ::exitApplication
            )
        }
    }
}

@Composable
private fun WindowScope.AgendaDesktopApp(
    vm: AgendaViewModel,
    chromeState: DesktopWindowChromeState,
    onCloseRequest: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        DesktopSnackbar.messages.collectLatest { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    // ---- ViewModel state ----
    val currentTab by vm.currentTab.collectAsState()
    val currentMeerSection by vm.currentMeerSection.collectAsState()
    val session by vm.currentSession.collectAsState()
    val appointments by vm.appointments.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val gradeSummaries by vm.gradeSummaries.collectAsState()
    val messages by vm.messages.collectAsState()
    val messageFolders by vm.messageFolders.collectAsState()
    val studyGuides by vm.studyGuides.collectAsState()
    val kwtSlots by vm.kwtSlots.collectAsState()
    val absences by vm.absences.collectAsState()
    val customScheduleItems by vm.customScheduleItems.collectAsState()
    val testPrepChecklists by vm.testPrepChecklists.collectAsState()
    val quietHoursConfig by vm.quietHoursConfig.collectAsState()
    val mutedSubjects by vm.mutedSubjects.collectAsState()
    val smartBusAlertsEnabled by vm.smartBusAlertsEnabled.collectAsState()
    val busWalkMinutes by vm.busWalkMinutes.collectAsState()
    val busArrivalBufferMinutes by vm.busArrivalBufferMinutes.collectAsState()
    val commuteModes by vm.commuteModes.collectAsState()
    val activeCommuteModeId by vm.activeCommuteModeId.collectAsState()
    val morningLockNotificationEnabled by vm.morningLockNotificationEnabled.collectAsState()
    val morningNotificationLeadMinutes by vm.morningNotificationLeadMinutes.collectAsState()
    val subjectTargetGrades by vm.subjectTargetGrades.collectAsState()
    val lessonNotes by vm.lessonNotes.collectAsState()
    val weeklyFocusMinutes by vm.weeklyFocusMinutes.collectAsState()
    val changedLessonDiffs by vm.changedLessonDiffs.collectAsState()
    val smartBusAdvice by vm.smartBusAdvice.collectAsState()
    val isRefreshing by vm.isRefreshing.collectAsState()
    val lastSyncTime by vm.lastSyncTime.collectAsState()
    val hasCompletedOnboarding by vm.hasCompletedOnboarding.collectAsState()
    val hasSkippedLogin by vm.hasSkippedLogin.collectAsState()
    val navPromptDismissed by vm.navPromptDismissed.collectAsState()
    val offlineModeEnabled by vm.offlineModeEnabled.collectAsState()
    val isDeviceOnline by vm.isDeviceOnline.collectAsState()
    val todayBlocks by vm.todayBlocks.collectAsState()
    val schoolAddress by vm.schoolAddress.collectAsState()
    val savedBusLine by vm.savedBusLine.collectAsState()
    val busTrackingState by vm.busTrackingState.collectAsState()
    val agendaStyle by vm.agendaStyle.collectAsState()
    val uiScale by vm.uiScale.collectAsState()
    val appThemeStyle by vm.appThemeStyle.collectAsState()
    val darkModePreference by vm.darkModePreference.collectAsState()
    val metroAccent by vm.metroAccent.collectAsState()
    val subjectCustomizations by vm.subjectCustomizations.collectAsState()
    val smartDefaultNamesEnabled by vm.smartDefaultNamesEnabled.collectAsState()
    val useSubjectColorsForMetroTiles by vm.useSubjectColorsForMetroTiles.collectAsState()
    val axolaCustomTheme by vm.axolaCustomTheme.collectAsState()
    val eloUrl by vm.eloUrl.collectAsState()
    val studySites by vm.studySites.collectAsState()
    val quickShortcutIds by vm.quickShortcutIds.collectAsState()
    val weatherInfo by vm.weatherInfo.collectAsState()
    val isWeatherLoading by vm.isWeatherLoading.collectAsState()
    val uitvalNotificationsEnabled by vm.uitvalNotificationsEnabled.collectAsState()
    val gradeNotificationsEnabled by vm.gradeNotificationsEnabled.collectAsState()
    val testNotificationsEnabled by vm.testNotificationsEnabled.collectAsState()
    val gradeUnboxingEnabled by vm.gradeUnboxingEnabled.collectAsState()
    val gradeUnboxingMode by vm.gradeUnboxingMode.collectAsState()
    val unboxedGradeIds by vm.unboxedGradeIds.collectAsState()
    val updateInfo by vm.updateInfo.collectAsState()
    val isCheckingUpdate by vm.isCheckingUpdate.collectAsState()
    val manualUpdateMessage by vm.manualUpdateMessage.collectAsState()
    val showTutorialDialog by vm.showTutorialDialog.collectAsState()
    val showTodayModifySheet by vm.showTodayModifySheet.collectAsState()
    val activeKwtSlotForSheet by vm.activeKwtSlotForSheet.collectAsState()
    val isKwtSheetLoading by vm.isKwtSheetLoading.collectAsState()
    val activeChecklistKey by vm.activeChecklistKey.collectAsState()
    val showCustomScheduleDialog by vm.showCustomScheduleDialog.collectAsState()
    val editingCustomScheduleItem by vm.editingCustomScheduleItem.collectAsState()
    val selectedDay by vm.selectedDay.collectAsState()
    val roosterViewMode by vm.roosterViewMode.collectAsState()
    val taskFilter by vm.taskFilter.collectAsState()
    val selectedProviderForLogin by vm.selectedProviderForLogin.collectAsState()
    val showLoginDialog by vm.showLoginDialog.collectAsState()
    val showOAuthWebView by vm.showOAuthWebView.collectAsState()
    val oAuthTargetTenant by vm.oAuthTargetTenant.collectAsState()
    val oAuthUrl by vm.oAuthUrl.collectAsState()
    val inAppBrowserTarget by vm.inAppBrowserTarget.collectAsState()
    val showAddTaskDialog by vm.showAddTaskDialog.collectAsState()
    val selectedSubjectForWhatIf by vm.selectedSubjectForWhatIf.collectAsState()
    val showGradeExportSheet by vm.showGradeExportSheet.collectAsState()
    val unboxingTargetGrade by vm.unboxingTargetGrade.collectAsState()
    val editingSubjectTarget by vm.editingSubjectTarget.collectAsState()
    val isAuthenticating by vm.isAuthenticating.collectAsState()
    val authError by vm.authError.collectAsState()
    val showRawConsole by vm.showRawConsole.collectAsState()
    val gapShareUri by vm.gapShareUri.collectAsState()

    // ---- Local desktop UI state ----
    var sidebarCompact by remember { mutableStateOf(false) }
    var showOvergangs by remember { mutableStateOf(false) }
    var showGapFinder by remember { mutableStateOf(false) }
    var focusTask by remember { mutableStateOf<HomeworkTask?>(null) }
    var customDialogDateIso by remember { mutableStateOf(todayIsoLocal()) }
    var customDialogDay by remember { mutableIntStateOf(todayDayOfWeekLocal()) }

    val isOffline = offlineModeEnabled || !isDeviceOnline
    val detectedSubjects = remember(appointments, gradeSummaries, tasks, subjectCustomizations) {
        SubjectCustomizationCatalog.collectDetectedSubjects(
            appointments = appointments,
            gradeSummaries = gradeSummaries,
            tasks = tasks,
            customizations = subjectCustomizations
        )
    }
    val availableSubjects = remember(appointments, gradeSummaries) {
        (gradeSummaries.map { it.subjectName } + appointments.map { it.subjectName })
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
    }
    val overallAverage = remember(gradeSummaries) {
        if (gradeSummaries.isNotEmpty()) {
            val total = gradeSummaries.sumOf { it.weightedAverage }
            round((total / gradeSummaries.size) * 10) / 10.0
        } else {
            0.0
        }
    }

    AgendaPlusTheme(
        appThemeStyle = appThemeStyle,
        darkModePreference = darkModePreference,
        metroAccent = metroAccent,
        axolaCustomTheme = axolaCustomTheme,
        dynamicColor = true
    ) {
        val cornerRadius by animateDpAsState(
            targetValue = if (chromeState.mode == DesktopWindowMode.WINDOWED) 14.dp else 0.dp,
            animationSpec = tween(durationMillis = 240),
            label = "window_corner_radius"
        )
        val windowShape = RoundedCornerShape(cornerRadius)
        val borderAlpha by animateFloatAsState(
            targetValue = if (chromeState.mode == DesktopWindowMode.WINDOWED) 1f else 0f,
            animationSpec = tween(durationMillis = 240),
            label = "window_border_alpha"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(windowShape)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(
                    visible = !chromeState.isFullscreen,
                    enter = expandVertically(animationSpec = tween(durationMillis = 220)) +
                        fadeIn(animationSpec = tween(durationMillis = 180)),
                    exit = shrinkVertically(animationSpec = tween(durationMillis = 200)) +
                        fadeOut(animationSpec = tween(durationMillis = 120))
                ) {
                    AgendaWindowTitleBar(
                        chromeState = chromeState,
                        onCloseRequest = onCloseRequest
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.background)
                ) {
                when {
                !hasCompletedOnboarding -> {
                    SetupWizardScreen(
                        initialStyle = agendaStyle,
                        initialScale = uiScale,
                        initialThemeStyle = appThemeStyle,
                        initialDarkModePref = darkModePreference,
                        onPreviewTheme = { style, pref ->
                            vm.setAppThemeStyle(style)
                            vm.setDarkModePreference(pref)
                        },
                        onComplete = { style, scale, themeStyle, darkModePref ->
                            vm.completeOnboarding(
                                style = style,
                                scale = scale,
                                themeStyle = themeStyle,
                                darkModePref = darkModePref
                            )
                        }
                    )
                }

                !session.isAuthenticated && !hasSkippedLogin -> {
                    WelcomeScreen(
                        onSelectProvider = { vm.selectProviderAndOpenLogin() },
                        onSkipLogin = { vm.skipMagisterLogin() },
                        onOpenRawConsole = { vm.openRawConsole() }
                    )
                }

                else -> {
                    Row(modifier = Modifier.fillMaxSize()) {
                        AppDesktopSidebar(
                            currentTab = currentTab,
                            onTabSelected = { vm.selectTab(it) },
                            compact = sidebarCompact,
                            onToggleCompact = { sidebarCompact = !sidebarCompact },
                            weatherText = weatherInfo?.let { "${it.temperatureC.roundToInt()}°C • ${it.cityName}" },
                            syncStatusText = lastSyncTime.ifBlank { "Lokaal opgeslagen" },
                            isSyncing = isRefreshing,
                            themeLabel = appThemeStyle.labelDutch,
                            onSyncNow = { vm.refreshAll() },
                            onCycleTheme = {
                                val styles = AppThemeStyle.entries
                                val next = styles[(styles.indexOf(appThemeStyle) + 1) % styles.size]
                                vm.setAppThemeStyle(next)
                            },
                            onOpenSettings = {
                                vm.selectTab(AppTab.MEER)
                                vm.selectMeerSection(MeerSection.INSTELLINGEN)
                            },
                            onOpenProfile = {
                                if (session.isAuthenticated) {
                                    vm.selectTab(AppTab.MEER)
                                    vm.selectMeerSection(MeerSection.INSTELLINGEN)
                                } else {
                                    vm.selectProviderAndOpenLogin()
                                }
                            }
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                                label = "desktop_tab_content"
                            ) { tab ->
                                when (tab) {
                                    AppTab.TODAY -> TodayFeedScreen(
                                        appointments = appointments,
                                        tasks = tasks,
                                        kwtSlots = kwtSlots,
                                        weatherInfo = weatherInfo,
                                        isWeatherLoading = isWeatherLoading,
                                        agendaStyle = agendaStyle,
                                        isRefreshing = isRefreshing,
                                        isOffline = isOffline,
                                        navPromptDismissed = navPromptDismissed,
                                        todayBlocks = todayBlocks,
                                        schoolAddress = schoolAddress,
                                        savedBusLine = savedBusLine,
                                        busTrackingState = busTrackingState,
                                        smartBusAdvice = smartBusAdvice,
                                        commuteModes = commuteModes,
                                        activeCommuteModeId = activeCommuteModeId,
                                        changedLessonDiffs = changedLessonDiffs,
                                        customScheduleItems = customScheduleItems,
                                        onNavigateToRooster = { vm.selectTab(AppTab.ROOSTER) },
                                        onNavigateToTasks = { vm.selectTab(AppTab.HUISWERK) },
                                        onNavigateToKwt = {
                                            vm.selectMeerSection(MeerSection.KWT)
                                            vm.selectTab(AppTab.MEER)
                                        },
                                        onOpenElo = { vm.openEloInApp() },
                                        quickShortcutIds = quickShortcutIds,
                                        studySites = studySites,
                                        onOpenStudySite = { title, url -> vm.openInAppBrowser(title, url) },
                                        onRefreshWeather = { vm.refreshWeather() },
                                        onSearchCities = { query -> vm.searchCities(query) },
                                        onSelectWeatherCity = { city, lat, lon -> vm.selectWeatherCity(city, lat, lon) },
                                        onToggleTask = { id -> vm.toggleTask(id) },
                                        onDismissNavPrompt = { vm.dismissNavPrompt() },
                                        onOpenTodayModifySheet = { vm.openTodayModifySheet() },
                                        onMoveTodayBlockTo = { type, targetType, placeAfter ->
                                            vm.moveTodayBlockTo(type, targetType, placeAfter)
                                        },
                                        onMoveQuickShortcutTo = { shortcutId, targetId, placeAfter ->
                                            vm.moveQuickShortcutTo(shortcutId, targetId, placeAfter)
                                        },
                                        onSetBusLine = { line, lat, lon -> vm.setBusLineAndTrack(line, lat, lon) },
                                        onRefreshBusTracking = { lat, lon -> vm.refreshBusTracking(lat, lon) },
                                        onSelectCommuteMode = { modeId, lat, lon -> vm.selectCommuteMode(modeId, lat, lon) },
                                        onSaveCommuteModes = { modes -> vm.saveCommuteModes(modes) },
                                        onAddCustomScheduleItem = {
                                            customDialogDateIso = todayIsoLocal()
                                            customDialogDay = todayDayOfWeekLocal()
                                            vm.openCustomScheduleDialog(null)
                                        },
                                        onEditCustomScheduleItem = { item -> vm.openCustomScheduleDialog(item) },
                                        onToggleCustomScheduleItem = { id, done -> vm.toggleCustomScheduleItem(id, done) },
                                        onDeleteCustomScheduleItem = { id -> vm.deleteCustomScheduleItem(id) },
                                        onOpenKwtSlot = { appointment -> vm.openKwtSlotSheet(appointment) },
                                        onOpenTestPrep = { key, subject, title, toetsstof, _ ->
                                            vm.openTestPrepChecklist(key, subject, title, toetsstof)
                                        },
                                        onEditSubject = { code, name -> vm.openSubjectEditor(code, name) },
                                        onPlanStudyBlockForDate = { dateIso, dayOfWeek ->
                                            customDialogDateIso = dateIso
                                            customDialogDay = dayOfWeek
                                            vm.openCustomScheduleDialog(null)
                                        },
                                        onHeaderCollapsedChange = {},
                                        studentName = session.studentName,
                                        lessonNotes = lessonNotes,
                                        onAddLessonTextNote = { appointment, text -> vm.addLessonTextNote(appointment, text) },
                                        onAddLessonPhotoNote = { appointment, uri, caption -> vm.addLessonPhotoNote(appointment, uri, caption) },
                                        onDeleteLessonNote = { noteId -> vm.deleteLessonNote(noteId) }
                                    )

                                    AppTab.ROOSTER -> RoosterScreen(
                                        appointments = appointments,
                                        tasks = tasks,
                                        selectedDay = selectedDay,
                                        viewMode = roosterViewMode,
                                        agendaStyle = agendaStyle,
                                        isRefreshing = isRefreshing,
                                        kwtSlots = kwtSlots,
                                        customScheduleItems = customScheduleItems,
                                        testPrepChecklists = testPrepChecklists,
                                        changedLessonDiffs = changedLessonDiffs,
                                        onSelectDay = { day -> vm.selectDay(day) },
                                        onSelectViewMode = { mode -> vm.setRoosterViewMode(mode) },
                                        onOpenKwtSlot = { appointment -> vm.openKwtSlotSheet(appointment) },
                                        onAddCustomScheduleItem = { dateIso, dayOfWeek ->
                                            customDialogDateIso = dateIso
                                            customDialogDay = dayOfWeek
                                            vm.openCustomScheduleDialog(null)
                                        },
                                        onEditCustomScheduleItem = { item -> vm.openCustomScheduleDialog(item) },
                                        onToggleCustomScheduleItem = { id, done -> vm.toggleCustomScheduleItem(id, done) },
                                        onDeleteCustomScheduleItem = { id -> vm.deleteCustomScheduleItem(id) },
                                        onOpenTestPrep = { key, subject, title, toetsstof, _ ->
                                            vm.openTestPrepChecklist(key, subject, title, toetsstof)
                                        },
                                        onEditSubject = { code, name -> vm.openSubjectEditor(code, name) },
                                        onHeaderCollapsedChange = {},
                                        studentName = session.studentName,
                                        onExportIcs = { scope, dateIso -> vm.exportIcsFile(scope, dateIso) },
                                        lessonNotes = lessonNotes,
                                        onAddLessonTextNote = { appointment, text -> vm.addLessonTextNote(appointment, text) },
                                        onAddLessonPhotoNote = { appointment, uri, caption -> vm.addLessonPhotoNote(appointment, uri, caption) },
                                        onDeleteLessonNote = { noteId -> vm.deleteLessonNote(noteId) }
                                    )

                                    AppTab.HUISWERK -> HuiswerkScreen(
                                        tasks = tasks,
                                        appointments = appointments,
                                        isRefreshing = isRefreshing,
                                        selectedCategory = taskFilter,
                                        testPrepChecklists = testPrepChecklists,
                                        studyGuides = studyGuides,
                                        eloUrl = eloUrl,
                                        onSelectCategory = { category -> vm.setTaskFilter(category) },
                                        onToggleTask = { id -> vm.toggleTask(id) },
                                        onAddTaskClick = { vm.openAddTaskDialog() },
                                        onOpenTestPrep = { key, subject, title, toetsstof, _ ->
                                            vm.openTestPrepChecklist(key, subject, title, toetsstof)
                                        },
                                        onOpenResourceUrl = { title, url -> vm.openInAppBrowser(title, url) },
                                        onStartFocusSession = { task -> focusTask = task },
                                        onHeaderCollapsedChange = {}
                                    )

                                    AppTab.CIJFERS -> CijfersScreen(
                                        summaries = gradeSummaries,
                                        isRefreshing = isRefreshing,
                                        gradeUnboxingEnabled = gradeUnboxingEnabled,
                                        unboxedGradeIds = unboxedGradeIds,
                                        subjectTargetGrades = subjectTargetGrades,
                                        onSetSubjectTargetGrade = { key, target -> vm.setSubjectTargetGrade(key, target) },
                                        onOpenWhatIf = { summary -> vm.openWhatIf(summary) },
                                        onOpenExportSheet = { vm.openGradeExportSheet() },
                                        onOpenOvergangsSimulator = { showOvergangs = true },
                                        onPlayGradeUnboxing = { grade -> vm.openGradeUnboxing(grade) },
                                        onEditSubject = { code, name -> vm.openSubjectEditor(code, name) },
                                        onHeaderCollapsedChange = {}
                                    )

                                    AppTab.MEER -> MeerScreen(
                                        currentSection = currentMeerSection,
                                        session = session,
                                        offlineModeEnabled = offlineModeEnabled,
                                        isEffectivelyOffline = isOffline,
                                        appointmentsCount = appointments.size,
                                        gradesCount = gradeSummaries.sumOf { it.grades.size },
                                        messages = messages,
                                        messageFolders = messageFolders,
                                        studyGuides = studyGuides,
                                        kwtSlots = kwtSlots,
                                        absences = absences,
                                        eloUrl = eloUrl,
                                        studySites = studySites,
                                        agendaStyle = agendaStyle,
                                        uiScale = uiScale,
                                        appThemeStyle = appThemeStyle,
                                        darkModePreference = darkModePreference,
                                        metroAccent = metroAccent,
                                        subjectCustomizations = subjectCustomizations,
                                        detectedSubjects = detectedSubjects,
                                        smartDefaultNamesEnabled = smartDefaultNamesEnabled,
                                        useSubjectColorsForMetroTiles = useSubjectColorsForMetroTiles,
                                        uitvalNotificationsEnabled = uitvalNotificationsEnabled,
                                        gradeNotificationsEnabled = gradeNotificationsEnabled,
                                        testNotificationsEnabled = testNotificationsEnabled,
                                        quietHoursConfig = quietHoursConfig,
                                        mutedSubjects = mutedSubjects,
                                        availableSubjects = availableSubjects,
                                        smartBusAlertsEnabled = smartBusAlertsEnabled,
                                        busWalkMinutes = busWalkMinutes,
                                        busArrivalBufferMinutes = busArrivalBufferMinutes,
                                        morningLockNotificationEnabled = morningLockNotificationEnabled,
                                        morningNotificationLeadMinutes = morningNotificationLeadMinutes,
                                        gradeUnboxingEnabled = gradeUnboxingEnabled,
                                        gradeUnboxingMode = gradeUnboxingMode,
                                        onSelectSection = { section -> vm.selectMeerSection(section) },
                                        onSetOfflineMode = { enabled -> vm.setOfflineModeEnabled(enabled) },
                                        onOpenTodayModifySheet = { vm.openTodayModifySheet() },
                                        onOpenTutorial = { vm.openTutorial() },
                                        onOpenRawConsole = { vm.openRawConsole() },
                                        onOpenSetupWizard = { vm.reopenOnboarding() },
                                        onSetAgendaStyle = { style -> vm.setAgendaStyle(style) },
                                        onSetUiScale = { scale -> vm.setUiScale(scale) },
                                        onSetAppThemeStyle = { style -> vm.setAppThemeStyle(style) },
                                        onSetDarkModePreference = { pref -> vm.setDarkModePreference(pref) },
                                        onSetMetroAccent = { accent -> vm.setMetroAccent(accent) },
                                        onSetSmartDefaultNamesEnabled = { enabled -> vm.setSmartDefaultNamesEnabled(enabled) },
                                        onSetUseSubjectColorsForMetroTiles = { enabled -> vm.setUseSubjectColorsForMetroTiles(enabled) },
                                        onOpenSubjectEditor = { code, name -> vm.openSubjectEditor(code, name) },
                                        onResetAllSubjectCustomizations = { vm.resetAllSubjectCustomizations() },
                                        onSetUitvalNotifications = { enabled -> vm.setUitvalNotificationsEnabled(enabled) },
                                        onSetGradeNotifications = { enabled -> vm.setGradeNotificationsEnabled(enabled) },
                                        onSetTestNotifications = { enabled -> vm.setTestNotificationsEnabled(enabled) },
                                        onSetQuietHoursEnabled = { enabled -> vm.setQuietHoursEnabled(enabled) },
                                        onSetQuietHoursStartMinutes = { minutes -> vm.setQuietHoursStartMinutes(minutes) },
                                        onSetQuietHoursEndMinutes = { minutes -> vm.setQuietHoursEndMinutes(minutes) },
                                        onToggleMutedSubject = { subjectName -> vm.toggleMutedSubject(subjectName) },
                                        onSetSmartBusAlertsEnabled = { enabled -> vm.setSmartBusAlertsEnabled(enabled) },
                                        onSetBusWalkMinutes = { minutes -> vm.setBusWalkMinutes(minutes) },
                                        onSetBusArrivalBufferMinutes = { minutes -> vm.setBusArrivalBufferMinutes(minutes) },
                                        onSetMorningLockNotificationEnabled = { enabled -> vm.setMorningLockNotificationEnabled(enabled) },
                                        onSetMorningNotificationLeadMinutes = { minutes -> vm.setMorningNotificationLeadMinutes(minutes) },
                                        onPreviewMorningNotification = { vm.previewMorningNotificationNow() },
                                        onSetGradeUnboxingEnabled = { enabled -> vm.setGradeUnboxingEnabled(enabled) },
                                        onSetGradeUnboxingMode = { mode -> vm.setGradeUnboxingMode(mode) },
                                        onTestUitvalNotification = { vm.sendTestUitvalNotification() },
                                        onResetAndLogout = { vm.resetAppAndLogout() },
                                        onLoadMessageDetail = { messageId -> vm.loadMessageDetail(messageId) },
                                        onMarkMessageRead = { messageId -> vm.markMessageRead(messageId) },
                                        onOpenInAppBrowser = { title, url -> vm.openInAppBrowser(title, url) },
                                        onUpdateEloUrl = { url -> vm.setEloUrl(url) },
                                        onAddStudySite = { name, url, category -> vm.addStudySite(name, url, category) },
                                        onRemoveStudySite = { siteId -> vm.removeStudySite(siteId) },
                                        onEnrollKwtOption = { appointmentId, optionId -> vm.enrollKwtOption(appointmentId, optionId) },
                                        isCheckingUpdate = isCheckingUpdate,
                                        manualUpdateMessage = manualUpdateMessage,
                                        onCheckForUpdate = { vm.checkForUpdateManually() },
                                        onExportBackupJson = { vm.exportChoicesBackupJson() },
                                        onImportBackupJson = { raw -> vm.importChoicesBackupJson(raw) },
                                        weeklyFocusMinutes = weeklyFocusMinutes,
                                        onOpenClassmateGapFinder = { showGapFinder = true },
                                        axolaCustomTheme = axolaCustomTheme,
                                        onApplyAxolaCustomTheme = { theme -> vm.setAxolaCustomTheme(theme) },
                                        onImportAxolaThemeCode = { raw -> vm.importAxolaThemeCode(raw) },
                                        onLoginRequested = { vm.selectProviderAndOpenLogin() },
                                        onHeaderCollapsedChange = {}
                                    )
                                }
                            }
                        }
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )

            // ---- Dialogs & sheets ----
            if (showTutorialDialog) {
                TutorialDialog(onDismissAndComplete = { vm.closeAndMarkTutorialSeen() })
            }

            if (showTodayModifySheet) {
                TodayModifySheet(
                    todayBlocks = todayBlocks,
                    studySites = studySites,
                    quickShortcutIds = quickShortcutIds,
                    schoolAddress = schoolAddress,
                    savedBusLine = savedBusLine,
                    isOffline = isOffline,
                    commuteModes = commuteModes,
                    morningLockNotificationEnabled = morningLockNotificationEnabled,
                    morningNotificationLeadMinutes = morningNotificationLeadMinutes,
                    onToggleBlock = { type, enabled -> vm.toggleTodayBlock(type, enabled) },
                    onMoveBlock = { type, delta -> vm.moveTodayBlock(type, delta) },
                    onSetQuickShortcutEnabled = { id, enabled -> vm.setQuickShortcutEnabled(id, enabled) },
                    onSearchSchoolAddress = { query -> vm.searchSchoolAddresses(query) },
                    onSaveSchoolAddress = { address -> vm.saveSchoolAddress(address) },
                    onSetBusLine = { line -> vm.setBusLineAndTrack(line) },
                    onSaveCommuteModes = { modes -> vm.saveCommuteModes(modes) },
                    onSetMorningLockNotificationEnabled = { enabled -> vm.setMorningLockNotificationEnabled(enabled) },
                    onSetMorningNotificationLeadMinutes = { minutes -> vm.setMorningNotificationLeadMinutes(minutes) },
                    onPreviewMorningNotification = { vm.previewMorningNotificationNow() },
                    onDismiss = { vm.closeTodayModifySheet() }
                )
            }

            activeKwtSlotForSheet?.let { slot ->
                KwtPickerBottomSheet(
                    slot = slot,
                    isOffline = isOffline,
                    isLoading = isKwtSheetLoading,
                    onEnrollOption = { appointmentId, optionId -> vm.enrollKwtOption(appointmentId, optionId) },
                    onDismiss = { vm.closeKwtSlotSheet() }
                )
            }

            val checklistKey = activeChecklistKey
            val activeChecklist = checklistKey?.let { testPrepChecklists[it] }
            if (checklistKey != null && activeChecklist != null) {
                TestPrepChecklistSheet(
                    checklist = activeChecklist,
                    onToggleTopic = { topicId -> vm.toggleTestPrepTopic(checklistKey, topicId) },
                    onAddTopic = { label -> vm.addTestPrepTopic(checklistKey, label) },
                    onRemoveTopic = { topicId -> vm.removeTestPrepTopic(checklistKey, topicId) },
                    onAutoSplitToDate = { dateIso -> vm.autoSplitTestPrepChecklist(checklistKey, dateIso) },
                    onDismiss = { vm.closeTestPrepChecklist() }
                )
            }

            if (showCustomScheduleDialog) {
                CustomScheduleItemDialog(
                    existingItem = editingCustomScheduleItem,
                    initialDateIso = customDialogDateIso,
                    initialDayOfWeek = customDialogDay,
                    onSave = { item -> vm.saveCustomScheduleItem(item) },
                    onDelete = editingCustomScheduleItem?.let {
                        { id: Long ->
                            vm.deleteCustomScheduleItem(id)
                            vm.closeCustomScheduleDialog()
                        }
                    },
                    onDismiss = { vm.closeCustomScheduleDialog() }
                )
            }

            inAppBrowserTarget?.let { target ->
                InAppBrowserScreen(
                    title = target.title,
                    initialUrl = target.url,
                    onDismiss = { vm.closeInAppBrowser() }
                )
            }

            if (showLoginDialog && !showOAuthWebView) {
                LoginDialog(
                    provider = selectedProviderForLogin,
                    availableTenants = vm.getTenantsForProvider(selectedProviderForLogin),
                    currentTenant = oAuthTargetTenant,
                    activeVerifier = vm.activeVerifier,
                    isAuthenticating = isAuthenticating,
                    authError = authError,
                    onDismiss = { vm.closeLoginDialog() },
                    onLogin = { tenant, code -> vm.performSchoolAuth(tenant, code) },
                    onOpenWebViewLogin = { tenant -> vm.openOAuthWebView(tenant) },
                    onClearError = { vm.clearAuthError() }
                )
            }

            if (showOAuthWebView) {
                MagisterOAuthBrowserScreen(
                    authUrl = oAuthUrl,
                    tenant = oAuthTargetTenant,
                    onCodeReceived = { code, idToken -> vm.onOAuthCodeCaptured(code, idToken) },
                    onOpenRawConsole = { vm.openRawConsole() },
                    onDismiss = { vm.closeOAuthWebView() }
                )
            }

            if (showAddTaskDialog) {
                AddTaskDialog(
                    onDismiss = { vm.closeAddTaskDialog() },
                    onAdd = { subject, title, description, dueDate, category, priority ->
                        vm.addTask(subject, title, description, dueDate, category, priority)
                    }
                )
            }

            selectedSubjectForWhatIf?.let { summary ->
                WhatIfBottomSheet(
                    subjectSummary = summary,
                    allSubjects = gradeSummaries,
                    subjectTargetGrades = subjectTargetGrades,
                    onSaveSubjectTargetGrade = { key, target -> vm.setSubjectTargetGrade(key, target) },
                    onDismiss = { vm.closeWhatIf() }
                )
            }

            if (showGradeExportSheet) {
                GradeExportSheet(
                    summaries = gradeSummaries,
                    overallAverage = overallAverage,
                    studentName = session.studentName,
                    appThemeStyle = appThemeStyle,
                    axolaCustomTheme = axolaCustomTheme,
                    metroAccent = metroAccent,
                    onDismiss = { vm.closeGradeExportSheet() }
                )
            }

            unboxingTargetGrade?.let { grade ->
                GradeUnboxingDialog(
                    grade = grade,
                    initialMode = gradeUnboxingMode,
                    appThemeStyle = appThemeStyle,
                    studentName = session.studentName,
                    onChangeMode = { mode -> vm.setGradeUnboxingMode(mode) },
                    onRevealComplete = { vm.closeGradeUnboxing(true) },
                    onDismiss = { vm.closeGradeUnboxing(false) }
                )
            }

            editingSubjectTarget?.let { target ->
                VakBewerkenBottomSheet(
                    subjectCode = target.code,
                    detectedLabel = target.detectedName,
                    existingCustomization = subjectCustomizations[target.code],
                    smartDefaultNamesEnabled = smartDefaultNamesEnabled,
                    onSave = { customization ->
                        vm.saveSubjectCustomization(customization)
                        vm.closeSubjectEditor()
                    },
                    onReset = { code ->
                        vm.resetSubjectCustomization(code)
                        vm.closeSubjectEditor()
                    },
                    onDismiss = { vm.closeSubjectEditor() }
                )
            }

            if (showOvergangs) {
                OvergangsnormSimulatorSheet(
                    summaries = gradeSummaries,
                    onDismiss = { showOvergangs = false }
                )
            }

            if (showGapFinder || gapShareUri != null) {
                ClassmateGapFinderSheet(
                    appointments = appointments,
                    initialClassmateUri = gapShareUri,
                    onDismiss = {
                        showGapFinder = false
                        vm.consumeGapShareUri()
                    }
                )
            }

            focusTask?.let { task ->
                PomodoroTimerDialog(
                    task = task,
                    onCompleteSession = { minutesFocused, markTaskDone ->
                        vm.recordFocusMinutesCompleted(
                            minutes = minutesFocused,
                            completedTaskId = if (markTaskDone) task.id else null
                        )
                        focusTask = null
                    },
                    onDismiss = { focusTask = null }
                )
            }

            if (showRawConsole) {
                RawConsoleDialog(onDismiss = { vm.closeRawConsole() })
            }

            updateInfo?.let { info ->
                UpdateDialog(
                    updateInfo = info,
                    appThemeStyle = appThemeStyle,
                    onDismiss = { vm.dismissUpdateDialog() }
                )
            }
                }
            }
            if (borderAlpha > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f * borderAlpha),
                            shape = windowShape
                        )
                )
            }
            WindowResizeOverlay(
                window = window,
                enabled = chromeState.mode == DesktopWindowMode.WINDOWED && !chromeState.isAnimating,
                modifier = Modifier.matchParentSize()
            )
        }
    }
}
