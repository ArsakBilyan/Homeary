package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.DiaryCalendar
import com.example.data.DiaryDatabase
import com.example.data.DiaryRepository
import com.example.data.UiState
import com.example.ui.diary.DiarySpreadScreen
import com.example.ui.diary.DiaryTab
import com.example.ui.diary.DiaryViewModel
import com.example.ui.diary.EditingEntryTarget
import com.example.ui.diary.EditingScheduleTarget
import com.example.ui.diary.EntryEditorSheet
import com.example.ui.diary.GradesScreen
import com.example.ui.diary.NotesEditorDialog
import com.example.ui.diary.ScheduleScreen
import com.example.ui.diary.ScheduleSlotDialog
import com.example.ui.diary.SchoolProfileScreen
import com.example.ui.diary.SignatureDialog
import com.example.ui.diary.SignatureKind
import com.example.ui.diary.WeekMetaDialog
import com.example.ui.theme.DiaryHeaderFont
import com.example.ui.theme.LocalDiaryPalette
import com.example.ui.theme.SchoolDiaryTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var darkPaper by remember { mutableStateOf(false) }
            SchoolDiaryTheme(darkTheme = darkPaper) {
                DiaryMainHost(
                    darkPaper = darkPaper,
                    onToggleDarkPaper = { darkPaper = !darkPaper }
                )
            }
        }
    }
}

@Composable
private fun DiaryMainHost(
    darkPaper: Boolean,
    onToggleDarkPaper: () -> Unit
) {
    val viewModel: DiaryViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = DiaryDatabase.getInstance(app)
                DiaryViewModel(DiaryRepository(db.diaryDao()))
            }
        }
    )

    val palette = LocalDiaryPalette.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedSpreadPage by viewModel.selectedSpreadPage.collectAsStateWithLifecycle()
    val selectedWeekId by viewModel.selectedWeekId.collectAsStateWithLifecycle()
    val selectedScheduleDay by viewModel.selectedScheduleDay.collectAsStateWithLifecycle()
    val weekState by viewModel.weekState.collectAsStateWithLifecycle()
    val weekEntriesState by viewModel.weekEntriesState.collectAsStateWithLifecycle()
    val allEntriesState by viewModel.allEntriesState.collectAsStateWithLifecycle()
    val scheduleState by viewModel.scheduleState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val subjectSummaries by viewModel.subjectSummaries.collectAsStateWithLifecycle()

    var editingEntry by remember { mutableStateOf<EditingEntryTarget?>(null) }
    var editingSchedule by remember { mutableStateOf<EditingScheduleTarget?>(null) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var showWeekMetaDialog by remember { mutableStateOf(false) }
    var activeSignatureKind by remember { mutableStateOf<SignatureKind?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val suggestedSubjects = remember(scheduleState) {
        val fromSchedule = (scheduleState as? UiState.Success)?.data?.values
            ?.map { it.subject.trim() }
            ?.filter { it.isNotBlank() }
            ?.distinct()
            .orEmpty()
        (fromSchedule + DiaryCalendar.commonSubjects).distinct()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.paper)
    ) {
        val useRail = maxWidth >= 820.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = palette.coverBackdrop,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = palette.ink,
                        contentColor = palette.paperElevated,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            topBar = {
                Surface(
                    color = palette.paper,
                    border = BorderStroke(0.8.dp, palette.ruleLine),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_homeary_icon),
                                contentDescription = stringResource(R.string.app_name),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Text(
                                text = stringResource(R.string.app_name).uppercase(),
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = DiaryHeaderFont,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    color = palette.ink
                                )
                            )
                        }

                        IconButton(
                            onClick = onToggleDarkPaper,
                            modifier = Modifier.testTag("toggle_theme_button")
                        ) {
                            Icon(
                                imageVector = if (darkPaper) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                                contentDescription = if (darkPaper) "Switch to parchment mode" else "Switch to dark desk mode",
                                tint = palette.ink,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    DiaryBottomNavBar(
                        selectedTab = selectedTab,
                        onSelectTab = viewModel::selectTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = palette.paper,
                        contentColor = palette.ink,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        DiaryTab.entries.forEach { tab ->
                            val selected = selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab),
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = DiaryHeaderFont,
                                            letterSpacing = 0.6.sp
                                        )
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = palette.paperElevated,
                                    selectedTextColor = palette.ink,
                                    indicatorColor = palette.ink,
                                    unselectedIconColor = palette.inkMuted,
                                    unselectedTextColor = palette.inkMuted
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (selectedTab) {
                        DiaryTab.DIARY -> DiarySpreadScreen(
                            weekId = selectedWeekId,
                            selectedSpreadPage = selectedSpreadPage,
                            weekState = weekState,
                            entriesState = weekEntriesState,
                            onSelectSpreadPage = viewModel::selectSpreadPage,
                            onShiftWeek = viewModel::shiftWeek,
                            onJumpToday = viewModel::jumpToCurrentWeek,
                            onEditWeekMeta = { showWeekMetaDialog = true },
                            onEditEntry = { dayIdx, slotNum, existing ->
                                editingEntry = EditingEntryTarget(dayIdx, slotNum, existing)
                            },
                            onToggleCompleted = viewModel::toggleEntryCompleted,
                            onEditNotes = { showNotesDialog = true },
                            onEditSignature = { kind -> activeSignatureKind = kind }
                        )

                        DiaryTab.GRADES -> GradesScreen(
                            allEntriesState = allEntriesState,
                            subjectSummaries = subjectSummaries,
                            onJumpToEntry = viewModel::jumpToEntry
                        )

                        DiaryTab.SCHEDULE -> ScheduleScreen(
                            selectedDay = selectedScheduleDay,
                            scheduleState = scheduleState,
                            onSelectDay = viewModel::selectScheduleDay,
                            onEditSlot = { dayIdx, slotNum, existing ->
                                editingSchedule = EditingScheduleTarget(dayIdx, slotNum, existing)
                            },
                            onApplyToWeek = viewModel::applyScheduleToCurrentWeek
                        )

                        DiaryTab.SCHOOL -> SchoolProfileScreen(
                            profileState = profileState,
                            onSaveProfile = viewModel::saveProfile
                        )
                    }
                }
            }
        }

        // --- Dialogs & Sheets ---
        editingEntry?.let { target ->
            EntryEditorSheet(
                target = target,
                weekId = selectedWeekId,
                suggestedSubjects = suggestedSubjects,
                onDismiss = { editingEntry = null },
                onSave = { subject, time, hw, completed, grade, gradeNum, signed, initials ->
                    viewModel.saveEntry(
                        dayIndex = target.dayIndex,
                        slot = target.slot,
                        subject = subject,
                        time = time,
                        homework = hw,
                        completed = completed,
                        grade = grade,
                        gradeNumeric = gradeNum,
                        teacherSigned = signed,
                        teacherInitials = initials,
                        onDone = { editingEntry = null }
                    )
                },
                onClear = {
                    viewModel.clearEntry(target.existing) { editingEntry = null }
                }
            )
        }

        editingSchedule?.let { target ->
            ScheduleSlotDialog(
                target = target,
                onDismiss = { editingSchedule = null },
                onSave = { subject, time, room ->
                    viewModel.saveScheduleSlot(
                        dayIndex = target.dayIndex,
                        slot = target.slot,
                        subject = subject,
                        time = time,
                        room = room,
                        onDone = { editingSchedule = null }
                    )
                },
                onClear = {
                    viewModel.clearScheduleSlot(target.existing) { editingSchedule = null }
                }
            )
        }

        if (showNotesDialog) {
            val currentWeek = (weekState as? UiState.Success)?.data
            NotesEditorDialog(
                initialNotes = currentWeek?.notes.orEmpty(),
                onDismiss = { showNotesDialog = false },
                onSave = { newNotes ->
                    viewModel.saveNotes(newNotes) { showNotesDialog = false }
                }
            )
        }

        if (showWeekMetaDialog) {
            val currentWeek = (weekState as? UiState.Success)?.data
            WeekMetaDialog(
                initialMonth = currentWeek?.monthLabel?.takeIf { it.isNotBlank() }
                    ?: DiaryCalendar.defaultMonthLabel(selectedWeekId),
                initialYear = currentWeek?.yearLabel?.takeIf { it.isNotBlank() }
                    ?: DiaryCalendar.defaultYearLabel(selectedWeekId),
                onDismiss = { showWeekMetaDialog = false },
                onSave = { month, year ->
                    viewModel.saveWeekHeader(month, year) { showWeekMetaDialog = false }
                }
            )
        }

        activeSignatureKind?.let { kind ->
            val currentWeek = (weekState as? UiState.Success)?.data
            SignatureDialog(
                kind = kind,
                initialName = if (kind == SignatureKind.HOMEROOM) {
                    currentWeek?.homeroomSignature.orEmpty()
                } else {
                    currentWeek?.parentSignature.orEmpty()
                },
                initialDate = if (kind == SignatureKind.HOMEROOM) {
                    currentWeek?.homeroomSignedAt.orEmpty()
                } else {
                    currentWeek?.parentSignedAt.orEmpty()
                },
                initialInk = if (kind == SignatureKind.HOMEROOM) {
                    currentWeek?.homeroomInk.orEmpty()
                } else {
                    currentWeek?.parentInk.orEmpty()
                },
                onDismiss = { activeSignatureKind = null },
                onSave = { name, dateLabel, ink ->
                    viewModel.saveSignature(kind, name, dateLabel, ink) {
                        activeSignatureKind = null
                    }
                }
            )
        }
    }
}

@Composable
private fun DiaryBottomNavBar(
    selectedTab: DiaryTab,
    onSelectTab: (DiaryTab) -> Unit
) {
    val palette = LocalDiaryPalette.current
    Surface(
        color = palette.paper,
        border = BorderStroke(0.8.dp, palette.ruleLine),
        shadowElevation = 4.dp
    ) {
        NavigationBar(
            containerColor = palette.paper,
            contentColor = palette.ink,
            tonalElevation = 0.dp
        ) {
            DiaryTab.entries.forEach { tab ->
                val selected = selectedTab == tab
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    icon = {
                        Icon(
                            imageVector = tabIcon(tab, selected),
                            contentDescription = tabLabel(tab)
                        )
                    },
                    label = {
                        Text(
                            text = tabLabel(tab).uppercase(),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = DiaryHeaderFont,
                                letterSpacing = 0.7.sp
                            )
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = palette.paperElevated,
                        selectedTextColor = palette.ink,
                        indicatorColor = palette.ink,
                        unselectedIconColor = palette.inkMuted,
                        unselectedTextColor = palette.inkMuted
                    ),
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                )
            }
        }
    }
}

private fun tabIcon(tab: DiaryTab, selected: Boolean) = when (tab) {
    DiaryTab.DIARY -> if (selected) Icons.Filled.MenuBook else Icons.Outlined.MenuBook
    DiaryTab.GRADES -> if (selected) Icons.Filled.Grade else Icons.Outlined.Grade
    DiaryTab.SCHEDULE -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
    DiaryTab.SCHOOL -> if (selected) Icons.Filled.School else Icons.Outlined.School
}

@Composable
private fun tabLabel(tab: DiaryTab): String = when (tab) {
    DiaryTab.DIARY -> stringResource(R.string.nav_diary)
    DiaryTab.GRADES -> stringResource(R.string.nav_grades)
    DiaryTab.SCHEDULE -> stringResource(R.string.nav_schedule)
    DiaryTab.SCHOOL -> stringResource(R.string.nav_school)
}
