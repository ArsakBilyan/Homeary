package com.example.ui.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DiaryCalendar
import com.example.data.DiaryEntry
import com.example.data.DiaryRepository
import com.example.data.DiaryWeek
import com.example.data.ScheduleSlot
import com.example.data.StudentProfile
import com.example.data.SubjectGradeSummary
import com.example.data.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

enum class DiaryTab {
    DIARY,
    GRADES,
    SCHEDULE,
    SCHOOL
}

enum class SignatureKind {
    HOMEROOM,
    PARENT
}

data class EditingEntryTarget(
    val dayIndex: Int,
    val slot: Int,
    val existing: DiaryEntry?
)

data class EditingScheduleTarget(
    val dayIndex: Int,
    val slot: Int,
    val existing: ScheduleSlot?
)

@OptIn(ExperimentalCoroutinesApi::class)
class DiaryViewModel(
    private val repository: DiaryRepository
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(DiaryTab.DIARY)
    val selectedTab: StateFlow<DiaryTab> = _selectedTab.asStateFlow()

    // 0 = Mon-Wed (Left Page), 1 = Thu-Sat (Right Page)
    private val _selectedSpreadPage = MutableStateFlow(defaultSpreadPage())
    val selectedSpreadPage: StateFlow<Int> = _selectedSpreadPage.asStateFlow()

    private val _selectedWeekId = MutableStateFlow(DiaryCalendar.mondayOfWeekId())
    val selectedWeekId: StateFlow<String> = _selectedWeekId.asStateFlow()

    private val _selectedScheduleDay = MutableStateFlow(0)
    val selectedScheduleDay: StateFlow<Int> = _selectedScheduleDay.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val weekState: StateFlow<UiState<DiaryWeek?>> = _selectedWeekId
        .flatMapLatest { weekId ->
            repository.observeWeek(weekId)
                .map<DiaryWeek?, UiState<DiaryWeek?>> { UiState.Success(it) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(UiState.Error(error.message ?: "Failed to load diary week"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val weekEntriesState: StateFlow<UiState<Map<String, DiaryEntry>>> = _selectedWeekId
        .flatMapLatest { weekId ->
            repository.observeWeekEntries(weekId)
                .map<List<DiaryEntry>, UiState<Map<String, DiaryEntry>>> { list ->
                    UiState.Success(
                        list.associateBy { entry ->
                            entry.id.ifBlank {
                                DiaryCalendar.entryId(entry.weekId, entry.dayIndex.toInt(), entry.slot.toInt())
                            }
                        }
                    )
                }
                .catch { error ->
                    if (error is CancellationException) throw error
                    emit(UiState.Error(error.message ?: "Failed to load lessons"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val allEntriesState: StateFlow<UiState<List<DiaryEntry>>> =
        repository.observeAllEntries()
            .map<List<DiaryEntry>, UiState<List<DiaryEntry>>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(error.message ?: "Failed to load grades & history"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val scheduleState: StateFlow<UiState<Map<String, ScheduleSlot>>> =
        repository.observeSchedule()
            .map<List<ScheduleSlot>, UiState<Map<String, ScheduleSlot>>> { list ->
                UiState.Success(
                    list.associateBy { s ->
                        s.id.ifBlank { DiaryCalendar.slotId(s.dayIndex.toInt(), s.slot.toInt()) }
                    }
                )
            }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(error.message ?: "Failed to load timetable"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<StudentProfile?>> =
        repository.observeProfile()
            .map<StudentProfile?, UiState<StudentProfile?>> { UiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(UiState.Error(error.message ?: "Failed to load school info"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val subjectSummaries: StateFlow<List<SubjectGradeSummary>> = allEntriesState
        .map { state ->
            val entries = (state as? UiState.Success)?.data ?: return@map emptyList()
            entries
                .filter { it.subject.isNotBlank() && it.gradeNumeric != null }
                .groupBy { it.subject.trim() }
                .map { (subject, items) ->
                    val sorted = items.sortedWith(
                        compareByDescending<DiaryEntry> { it.weekId }
                            .thenByDescending { it.dayIndex }
                            .thenByDescending { it.slot }
                    )
                    val scores = items.mapNotNull { it.gradeNumeric }
                    SubjectGradeSummary(
                        subject = subject,
                        average = if (scores.isNotEmpty()) scores.average() else 0.0,
                        count = scores.size,
                        latestGrade = sorted.firstOrNull()?.grade.orEmpty()
                    )
                }
                .sortedByDescending { it.average }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    fun selectTab(tab: DiaryTab) {
        _selectedTab.value = tab
    }

    fun selectSpreadPage(page: Int) {
        _selectedSpreadPage.value = page.coerceIn(0, 1)
    }

    fun shiftWeek(deltaWeeks: Int) {
        _selectedWeekId.value = DiaryCalendar.shiftWeek(_selectedWeekId.value, deltaWeeks)
    }

    fun jumpToCurrentWeek() {
        _selectedWeekId.value = DiaryCalendar.mondayOfWeekId()
        _selectedSpreadPage.value = defaultSpreadPage()
    }

    fun jumpToEntry(entry: DiaryEntry) {
        _selectedWeekId.value = entry.weekId
        _selectedSpreadPage.value = if (entry.dayIndex >= 3L) 1 else 0
        _selectedTab.value = DiaryTab.DIARY
    }

    fun selectScheduleDay(dayIndex: Int) {
        _selectedScheduleDay.value = dayIndex.coerceIn(0, 5)
    }

    fun saveEntry(
        dayIndex: Int,
        slot: Int,
        subject: String,
        time: String,
        homework: String,
        completed: Boolean,
        grade: String,
        gradeNumeric: Double?,
        teacherSigned: Boolean,
        teacherInitials: String,
        onDone: () -> Unit
    ) {
        val weekId = _selectedWeekId.value
        viewModelScope.launch {
            val result = repository.saveEntry(
                weekId = weekId,
                dayIndex = dayIndex,
                slot = slot,
                subject = subject,
                time = time,
                homework = homework,
                completed = completed,
                grade = grade,
                gradeNumeric = gradeNumeric,
                teacherSigned = teacherSigned,
                teacherInitials = teacherInitials
            )
            if (result.isSuccess) onDone()
            else _snackbarEvents.tryEmit("Could not save lesson entry.")
        }
    }

    fun toggleEntryCompleted(entry: DiaryEntry) {
        viewModelScope.launch {
            val result = repository.toggleEntryCompleted(entry, !entry.completed)
            if (result.isFailure) _snackbarEvents.tryEmit("Could not update homework status.")
        }
    }

    fun clearEntry(existing: DiaryEntry?, onDone: () -> Unit) {
        if (existing == null || existing.id.isBlank()) {
            onDone()
            return
        }
        viewModelScope.launch {
            val result = repository.deleteEntry(existing.id)
            if (result.isSuccess) onDone()
            else _snackbarEvents.tryEmit("Could not clear lesson row.")
        }
    }

    fun saveWeekHeader(monthLabel: String, yearLabel: String, onDone: () -> Unit) {
        val weekId = _selectedWeekId.value
        val existing = (weekState.value as? UiState.Success)?.data
        viewModelScope.launch {
            val result = repository.saveWeekFields(
                weekId = weekId,
                existingWeek = existing,
                monthLabel = monthLabel.ifBlank { DiaryCalendar.defaultMonthLabel(weekId) }.uppercase(),
                yearLabel = yearLabel.ifBlank { DiaryCalendar.defaultYearLabel(weekId) }
            )
            if (result.isSuccess) onDone()
            else _snackbarEvents.tryEmit("Could not update header.")
        }
    }

    fun saveNotes(notes: String, onDone: () -> Unit) {
        val weekId = _selectedWeekId.value
        val existing = (weekState.value as? UiState.Success)?.data
        viewModelScope.launch {
            val result = repository.saveWeekFields(
                weekId = weekId,
                existingWeek = existing,
                notes = notes
            )
            if (result.isSuccess) onDone()
            else _snackbarEvents.tryEmit("Could not save notes.")
        }
    }

    fun saveSignature(
        kind: SignatureKind,
        name: String,
        dateLabel: String,
        inkEncoded: String,
        onDone: () -> Unit
    ) {
        val weekId = _selectedWeekId.value
        val existing = (weekState.value as? UiState.Success)?.data
        viewModelScope.launch {
            val result = when (kind) {
                SignatureKind.HOMEROOM -> repository.saveWeekFields(
                    weekId = weekId,
                    existingWeek = existing,
                    homeroomSignature = name,
                    homeroomSignedAt = dateLabel,
                    homeroomInk = inkEncoded
                )
                SignatureKind.PARENT -> repository.saveWeekFields(
                    weekId = weekId,
                    existingWeek = existing,
                    parentSignature = name,
                    parentSignedAt = dateLabel,
                    parentInk = inkEncoded
                )
            }
            if (result.isSuccess) onDone()
            else _snackbarEvents.tryEmit("Could not save signature.")
        }
    }

    fun saveScheduleSlot(
        dayIndex: Int,
        slot: Int,
        subject: String,
        time: String,
        room: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.saveScheduleSlot(
                dayIndex = dayIndex,
                slot = slot,
                subject = subject,
                time = time,
                room = room
            )
            if (result.isSuccess) onDone()
            else _snackbarEvents.tryEmit("Could not save timetable slot.")
        }
    }

    fun clearScheduleSlot(existing: ScheduleSlot?, onDone: () -> Unit) {
        if (existing == null || existing.id.isBlank()) {
            onDone()
            return
        }
        viewModelScope.launch {
            val result = repository.deleteScheduleSlot(existing.id)
            if (result.isSuccess) onDone()
            else _snackbarEvents.tryEmit("Could not clear timetable slot.")
        }
    }

    fun applyScheduleToCurrentWeek() {
        val schedule = (scheduleState.value as? UiState.Success)?.data?.values?.toList().orEmpty()
        if (schedule.isEmpty()) {
            _snackbarEvents.tryEmit("Add subjects to your schedule template first.")
            return
        }
        val existingEntries = (weekEntriesState.value as? UiState.Success)?.data.orEmpty()
        val weekId = _selectedWeekId.value
        viewModelScope.launch {
            val result = repository.applyScheduleToWeek(
                weekId = weekId,
                scheduleSlots = schedule,
                existingEntries = existingEntries
            )
            if (result.isSuccess) {
                val count = result.getOrDefault(0)
                if (count > 0) {
                    _snackbarEvents.tryEmit("Filled $count empty lesson slot(s) for this week.")
                    _selectedTab.value = DiaryTab.DIARY
                } else {
                    _snackbarEvents.tryEmit("All matching slots already have subjects.")
                }
            } else {
                _snackbarEvents.tryEmit("Could not apply timetable.")
            }
        }
    }

    fun saveProfile(
        fullName: String,
        schoolNumber: String,
        classroom: String,
        schoolPhone: String,
        schoolAddress: String,
        district: String,
        clinic: String,
        bloodType: String,
        homeAddress: String,
        homePhone: String,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            val result = repository.saveProfile(
                fullName = fullName,
                schoolNumber = schoolNumber,
                classroom = classroom,
                schoolPhone = schoolPhone,
                schoolAddress = schoolAddress,
                district = district,
                clinic = clinic,
                bloodType = bloodType,
                homeAddress = homeAddress,
                homePhone = homePhone
            )
            if (result.isSuccess) {
                _snackbarEvents.tryEmit("School info saved.")
                onDone()
            } else {
                _snackbarEvents.tryEmit("Could not save school info.")
            }
        }
    }

    private fun defaultSpreadPage(): Int {
        val cal = Calendar.getInstance()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY -> 1
            else -> 0
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5000L
    }
}
