package com.example.ui.diary

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DiaryCalendar
import com.example.data.DiaryEntry
import com.example.data.DiaryWeek
import com.example.data.SignatureCodec
import com.example.data.UiState
import com.example.ui.theme.DiaryHandFont
import com.example.ui.theme.DiaryHeaderFont
import com.example.ui.theme.LocalDiaryPalette

private val DayTabWidth = 36.dp
private val HeaderRowHeight = 46.dp
private val DayGridHeight = 360.dp // 8 lesson rows + hairline dividers
private const val SubjectWeight = 0.29f
private const val HomeworkWeight = 0.45f
private const val GradeWeight = 0.125f
private const val SignWeight = 0.135f

@Composable
fun DiarySpreadScreen(
    weekId: String,
    selectedSpreadPage: Int,
    weekState: UiState<DiaryWeek?>,
    entriesState: UiState<Map<String, DiaryEntry>>,
    onSelectSpreadPage: (Int) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onEditWeekMeta: () -> Unit,
    onEditEntry: (dayIndex: Int, slot: Int, existing: DiaryEntry?) -> Unit,
    onToggleCompleted: (DiaryEntry) -> Unit,
    onEditNotes: () -> Unit,
    onEditSignature: (SignatureKind) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    val week = (weekState as? UiState.Success)?.data
    val entries = (entriesState as? UiState.Success)?.data.orEmpty()
    val monthLabel = week?.monthLabel?.takeIf { it.isNotBlank() } ?: DiaryCalendar.defaultMonthLabel(weekId)
    val yearLabel = week?.yearLabel?.takeIf { it.isNotBlank() } ?: DiaryCalendar.defaultYearLabel(weekId)
    val isLoading = weekState is UiState.Loading || entriesState is UiState.Loading
    val errorMsg = (entriesState as? UiState.Error)?.message ?: (weekState as? UiState.Error)?.message

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.coverBackdrop)
    ) {
        // Authentic slate-periwinkle school-doodle stationery backdrop matching the photos
        Image(
            painter = painterResource(id = R.drawable.img_diary_doodle_bg_1797704936262),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = if (palette.isDark) 0.20f else 0.94f
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTwoPageSpread = maxWidth >= 820.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = if (isTwoPageSpread) 16.dp else 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top Month / Week Navigator / Year header matching the diary cover pills
                DiaryTopHeaderRow(
                    monthLabel = monthLabel,
                    yearLabel = yearLabel,
                    weekRange = DiaryCalendar.weekRangeLabel(weekId),
                    onEditMeta = onEditWeekMeta,
                    onPrevWeek = { onShiftWeek(-1) },
                    onNextWeek = { onShiftWeek(1) },
                    onJumpToday = onJumpToday
                )

                // Compact phone page switcher: Mon–Wed / Thu–Sat
                if (!isTwoPageSpread) {
                    SpreadPageToggleBar(
                        selectedPage = selectedSpreadPage,
                        onSelectPage = onSelectSpreadPage
                    )
                }

                if (errorMsg != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = palette.gradeLowBg,
                        border = BorderStroke(1.dp, palette.gradeLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg,
                            style = MaterialTheme.typography.bodySmall.copy(color = palette.gradeLow),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                if (isLoading && entries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = palette.paper,
                            border = BorderStroke(1.2.dp, palette.ink)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = palette.ink,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Opening diary page...",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = palette.ink)
                                )
                            }
                        }
                    }
                }

                if (isTwoPageSpread) {
                    // Open-book two-page side-by-side spread on tablets/foldables!
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        DiarySinglePage(
                            weekId = weekId,
                            pageIndex = 0,
                            week = week,
                            entries = entries,
                            onEditEntry = onEditEntry,
                            onToggleCompleted = onToggleCompleted,
                            onEditNotes = onEditNotes,
                            onEditSignature = onEditSignature,
                            modifier = Modifier.weight(1f)
                        )
                        DiarySinglePage(
                            weekId = weekId,
                            pageIndex = 1,
                            week = week,
                            entries = entries,
                            onEditEntry = onEditEntry,
                            onToggleCompleted = onToggleCompleted,
                            onEditNotes = onEditNotes,
                            onEditSignature = onEditSignature,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    AnimatedContent(
                        targetState = selectedSpreadPage,
                        transitionSpec = {
                            val forward = targetState > initialState
                            (slideInHorizontally { if (forward) it / 3 else -it / 3 } + fadeIn())
                                .togetherWith(
                                    slideOutHorizontally { if (forward) -it / 3 else it / 3 } + fadeOut()
                                )
                        },
                        contentAlignment = Alignment.TopCenter,
                        modifier = Modifier.fillMaxWidth(),
                        label = "DiaryPageFlip"
                    ) { page ->
                        DiarySinglePage(
                            weekId = weekId,
                            pageIndex = page,
                            week = week,
                            entries = entries,
                            onEditEntry = onEditEntry,
                            onToggleCompleted = onToggleCompleted,
                            onEditNotes = onEditNotes,
                            onEditSignature = onEditSignature,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun DiaryTopHeaderRow(
    monthLabel: String,
    yearLabel: String,
    weekRange: String,
    onEditMeta: () -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpToday: () -> Unit
) {
    val palette = LocalDiaryPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Left MONTH pill (from photo: ԱՄԻՍ / МЕСЯЦ)
        HeaderPillBadge(
            caption = stringResource(R.string.diary_month),
            value = monthLabel,
            onClick = onEditMeta,
            modifier = Modifier
                .weight(0.32f)
                .testTag("month_header_pill")
        )

        // Center week flipper
        Surface(
            shape = RoundedCornerShape(50),
            color = palette.paper,
            border = BorderStroke(1.2.dp, palette.ink),
            modifier = Modifier.weight(0.44f)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onPrevWeek,
                    modifier = Modifier.testTag("prev_week_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous week",
                        tint = palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = weekRange,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = DiaryHeaderFont,
                        fontSize = 13.sp,
                        color = palette.ink
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onJumpToday() }
                        .padding(vertical = 8.dp),
                    textAlign = TextAlign.Center
                )
                IconButton(
                    onClick = onNextWeek,
                    modifier = Modifier.testTag("next_week_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next week",
                        tint = palette.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Right YEAR pill (from photo: ՏԱՐԻ / ГОД)
        HeaderPillBadge(
            caption = stringResource(R.string.diary_year),
            value = yearLabel,
            onClick = onEditMeta,
            modifier = Modifier
                .weight(0.24f)
                .testTag("year_header_pill")
        )
    }
}

@Composable
private fun HeaderPillBadge(
    caption: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    Surface(
        shape = RoundedCornerShape(50),
        color = palette.paper,
        border = BorderStroke(1.2.dp, palette.ink),
        shadowElevation = 1.dp,
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = DiaryHandFont,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp,
                    color = palette.penBlue
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = DiaryHeaderFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    letterSpacing = 0.8.sp,
                    color = palette.inkMuted
                )
            )
        }
    }
}

@Composable
private fun SpreadPageToggleBar(
    selectedPage: Int,
    onSelectPage: (Int) -> Unit
) {
    val palette = LocalDiaryPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            0 to stringResource(R.string.spread_mon_wed),
            1 to stringResource(R.string.spread_thu_sat)
        ).forEach { (idx, label) ->
            val active = selectedPage == idx
            Surface(
                shape = RoundedCornerShape(50),
                color = if (active) palette.ink else palette.paper.copy(alpha = 0.88f),
                border = BorderStroke(1.2.dp, palette.ink),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable { onSelectPage(idx) }
                    .testTag("spread_page_tab_$idx")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DiaryHeaderFont,
                            fontSize = 14.sp,
                            letterSpacing = 0.8.sp,
                            color = if (active) palette.paperElevated else palette.ink
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun DiarySinglePage(
    weekId: String,
    pageIndex: Int,
    week: DiaryWeek?,
    entries: Map<String, DiaryEntry>,
    onEditEntry: (dayIndex: Int, slot: Int, existing: DiaryEntry?) -> Unit,
    onToggleCompleted: (DiaryEntry) -> Unit,
    onEditNotes: () -> Unit,
    onEditSignature: (SignatureKind) -> Unit,
    modifier: Modifier = Modifier
) {
    val dayIndices = if (pageIndex == 0) listOf(0, 1, 2) else listOf(3, 4, 5)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Column header row matching the photo: [DATE pill] + [SUBJECTS | HOMEWORK | GRADE | TEACHER'S SIGN.]
        DiaryColumnHeadersRow()

        // Three day blocks per page
        dayIndices.forEach { dayIndex ->
            DiaryDayBlock(
                weekId = weekId,
                dayIndex = dayIndex,
                entries = entries,
                onEditEntry = onEditEntry,
                onToggleCompleted = onToggleCompleted
            )
        }

        // Bottom strip matching the photos: NOTES on Page 1, Signatures on Page 2
        if (pageIndex == 0) {
            DiaryNotesFooter(
                notes = week?.notes.orEmpty(),
                onClick = onEditNotes
            )
        } else {
            DiarySignaturesFooter(
                homeroomName = week?.homeroomSignature.orEmpty(),
                homeroomDate = week?.homeroomSignedAt.orEmpty(),
                homeroomInk = week?.homeroomInk.orEmpty(),
                parentName = week?.parentSignature.orEmpty(),
                parentDate = week?.parentSignedAt.orEmpty(),
                parentInk = week?.parentInk.orEmpty(),
                onEditHomeroom = { onEditSignature(SignatureKind.HOMEROOM) },
                onEditParent = { onEditSignature(SignatureKind.PARENT) }
            )
        }
    }
}

@Composable
private fun DiaryColumnHeadersRow() {
    val palette = LocalDiaryPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(HeaderRowHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Narrow DATE pill above vertical day tabs (from photo: ԱՄՍԱԹԻՎ / ДАТА)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = palette.paper,
            border = BorderStroke(1.2.dp, palette.ink),
            modifier = Modifier
                .width(DayTabWidth)
                .fillMaxHeight()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                RotatedVerticalLabel(
                    text = stringResource(R.string.diary_date),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = DiaryHeaderFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        letterSpacing = 0.6.sp,
                        color = palette.ink
                    )
                )
            }
        }

        // Main rounded parchment column header bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.paper,
            border = BorderStroke(1.3.dp, palette.ink),
            shadowElevation = 1.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.diary_col_subjects),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = DiaryHeaderFont,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.6.sp,
                        color = palette.ink
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(SubjectWeight)
                        .padding(horizontal = 2.dp)
                )
                VerticalDivider(color = palette.ruleLine, thickness = 0.9.dp)
                Text(
                    text = stringResource(R.string.diary_col_homework),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = DiaryHeaderFont,
                        fontSize = 12.5.sp,
                        letterSpacing = 0.6.sp,
                        color = palette.ink
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(HomeworkWeight)
                        .padding(horizontal = 2.dp)
                )
                VerticalDivider(color = palette.ruleLine, thickness = 0.9.dp)
                Text(
                    text = stringResource(R.string.diary_col_grade),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = DiaryHeaderFont,
                        fontSize = 10.sp,
                        letterSpacing = 0.2.sp,
                        color = palette.ink
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier
                        .weight(GradeWeight)
                        .padding(horizontal = 1.dp)
                )
                VerticalDivider(color = palette.ruleLine, thickness = 0.9.dp)
                Text(
                    text = stringResource(R.string.diary_col_teacher_sign),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = DiaryHeaderFont,
                        fontSize = 8.5.sp,
                        lineHeight = 9.5.sp,
                        letterSpacing = 0.1.sp,
                        color = palette.ink
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier
                        .weight(SignWeight)
                        .padding(horizontal = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun DiaryDayBlock(
    weekId: String,
    dayIndex: Int,
    entries: Map<String, DiaryEntry>,
    onEditEntry: (dayIndex: Int, slot: Int, existing: DiaryEntry?) -> Unit,
    onToggleCompleted: (DiaryEntry) -> Unit
) {
    val palette = LocalDiaryPalette.current
    val dayName = DiaryCalendar.dayNames.getOrElse(dayIndex) { "DAY" }
    val dayNumber = DiaryCalendar.dayNumberLabel(weekId, dayIndex)
    val isToday = remember(weekId, dayIndex) { DiaryCalendar.isToday(weekId, dayIndex) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(DayGridHeight),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Vertical day pill tab (exact visual echo of the physical diary photos!)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isToday) palette.bookmarkSoft else palette.paper,
            border = BorderStroke(if (isToday) 1.6.dp else 1.25.dp, if (isToday) palette.bookmark else palette.ink),
            modifier = Modifier
                .width(DayTabWidth)
                .fillMaxHeight()
                .padding(vertical = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 6.dp, horizontal = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Rounded top DATE slot inside the day capsule
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.paperElevated)
                        .border(
                            1.dp,
                            if (isToday) palette.bookmark else palette.ruleLine,
                            RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dayNumber,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DiaryHandFont,
                            fontSize = 15.sp,
                            color = if (isToday) palette.bookmark else palette.ink
                        ),
                        maxLines = 1
                    )
                }

                // Vertical uppercase day name
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    RotatedVerticalLabel(
                        text = dayName,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DiaryHeaderFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            letterSpacing = 1.6.sp,
                            color = if (isToday) palette.bookmark else palette.ink
                        )
                    )
                }
            }
        }

        // Rounded parchment grid with 8 numbered lesson rows
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = palette.paper,
            border = BorderStroke(1.3.dp, palette.ink),
            shadowElevation = 1.dp,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                for (slot in 1..8) {
                    val key = DiaryCalendar.entryId(weekId, dayIndex, slot)
                    val entry = entries[key]
                    DiaryLessonRow(
                        dayIndex = dayIndex,
                        slot = slot,
                        entry = entry,
                        onClick = { onEditEntry(dayIndex, slot, entry) },
                        onToggleDone = {
                            if (entry != null) onToggleCompleted(entry)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    if (slot < 8) {
                        HorizontalDivider(color = palette.ruleLine, thickness = 0.75.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DiaryLessonRow(
    dayIndex: Int,
    slot: Int,
    entry: DiaryEntry?,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    val hasHomework = !entry?.homework.isNullOrBlank()
    val completed = entry?.completed == true

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("lesson_row_${dayIndex}_$slot"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // SUBJECTS column with printed slot number 1..8
        Row(
            modifier = Modifier
                .weight(SubjectWeight)
                .fillMaxHeight()
                .padding(start = 5.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$slot",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = DiaryHeaderFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.5.sp,
                    color = palette.inkMuted
                ),
                modifier = Modifier.width(12.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = entry?.subject.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = DiaryHandFont,
                        fontSize = 14.5.sp,
                        lineHeight = 16.sp,
                        color = palette.ink
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!entry?.time.isNullOrBlank()) {
                    Text(
                        text = entry?.time.orEmpty(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.sp,
                            color = palette.inkMuted
                        ),
                        maxLines = 1
                    )
                }
            }
        }

        VerticalDivider(color = palette.ruleLine, thickness = 0.75.dp)

        // HOMEWORK column
        Row(
            modifier = Modifier
                .weight(HomeworkWeight)
                .fillMaxHeight()
                .padding(horizontal = 5.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (hasHomework && entry != null) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (completed) palette.signedGreen else Color.Transparent)
                        .border(1.dp, if (completed) palette.signedGreen else palette.ruleLine, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (completed) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Completed",
                            tint = palette.paperElevated,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }
            Text(
                text = entry?.homework.orEmpty(),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = DiaryHandFont,
                    fontSize = 14.sp,
                    lineHeight = 15.5.sp,
                    color = if (completed) palette.inkMuted else palette.penBlue,
                    textDecoration = if (completed) TextDecoration.LineThrough else TextDecoration.None
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        VerticalDivider(color = palette.ruleLine, thickness = 0.75.dp)

        // GRADE column
        Box(
            modifier = Modifier
                .weight(GradeWeight)
                .fillMaxHeight()
                .padding(horizontal = 2.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val gradeText = entry?.grade.orEmpty()
            if (gradeText.isNotBlank()) {
                val score = entry?.gradeNumeric
                val (fg, bg) = when {
                    score == null -> palette.penBlue to palette.paperTint
                    score >= 80.0 -> palette.gradeGood to palette.gradeGoodBg
                    score >= 65.0 -> palette.gradeMid to palette.gradeMidBg
                    else -> palette.gradeLow to palette.gradeLowBg
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = bg,
                    border = BorderStroke(0.8.dp, fg.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = gradeText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = DiaryHandFont,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = fg
                        ),
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            }
        }

        VerticalDivider(color = palette.ruleLine, thickness = 0.75.dp)

        // TEACHER'S SIGNATURE column
        Box(
            modifier = Modifier
                .weight(SignWeight)
                .fillMaxHeight()
                .padding(horizontal = 2.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (entry?.teacherSigned == true) {
                val initials = entry.teacherInitials
                if (initials.isNotBlank()) {
                    Text(
                        text = initials,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = DiaryHandFont,
                            fontStyle = FontStyle.Italic,
                            fontSize = 12.sp,
                            color = palette.penBlue
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Teacher signed",
                        tint = palette.penBlue,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DiaryNotesFooter(
    notes: String,
    onClick: () -> Unit
) {
    val palette = LocalDiaryPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.paper,
        border = BorderStroke(1.3.dp, palette.ink),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("notes_footer_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(horizontalAlignment = Alignment.Start) {
                Text(
                    text = stringResource(R.string.diary_notes),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = DiaryHeaderFont,
                        fontSize = 18.sp,
                        letterSpacing = 1.sp,
                        color = palette.ink
                    )
                )
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = "Edit notes",
                    tint = palette.inkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (notes.isBlank()) {
                    Box(modifier = Modifier.fillMaxWidth().height(18.dp))
                    HorizontalDivider(color = palette.ruleLine, thickness = 0.8.dp)
                    Box(modifier = Modifier.fillMaxWidth().height(18.dp))
                    HorizontalDivider(color = palette.ruleLine, thickness = 0.8.dp)
                } else {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = DiaryHandFont,
                            fontSize = 17.sp,
                            lineHeight = 22.sp,
                            color = palette.penBlue
                        ),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    HorizontalDivider(color = palette.ruleLine, thickness = 0.8.dp)
                }
            }
        }
    }
}

@Composable
private fun DiarySignaturesFooter(
    homeroomName: String,
    homeroomDate: String,
    homeroomInk: String,
    parentName: String,
    parentDate: String,
    parentInk: String,
    onEditHomeroom: () -> Unit,
    onEditParent: () -> Unit
) {
    val palette = LocalDiaryPalette.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.paper,
        border = BorderStroke(1.3.dp, palette.ink),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            SignatureCell(
                label = stringResource(R.string.diary_homeroom_signature),
                name = homeroomName,
                dateLabel = homeroomDate,
                inkEncoded = homeroomInk,
                onClick = onEditHomeroom,
                modifier = Modifier
                    .weight(1f)
                    .testTag("homeroom_signature_cell")
            )
            VerticalDivider(color = palette.ink, thickness = 1.dp)
            SignatureCell(
                label = stringResource(R.string.diary_parent_signature),
                name = parentName,
                dateLabel = parentDate,
                inkEncoded = parentInk,
                onClick = onEditParent,
                modifier = Modifier
                    .weight(1f)
                    .testTag("parent_signature_cell")
            )
        }
    }
}

@Composable
private fun SignatureCell(
    label: String,
    name: String,
    dateLabel: String,
    inkEncoded: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    val strokes = remember(inkEncoded) { SignatureCodec.decode(inkEncoded) }
    val isSigned = strokes.isNotEmpty() || name.isNotBlank()

    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = DiaryHeaderFont,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                letterSpacing = 0.5.sp,
                color = palette.ink
            ),
            maxLines = 2
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (strokes.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (stroke in strokes) {
                        val path = Path()
                        stroke.forEachIndexed { idx, (nx, ny) ->
                            val px = nx * size.width
                            val py = ny * size.height
                            if (idx == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(
                            path = path,
                            color = palette.penBlue,
                            style = Stroke(
                                width = 2.8f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            } else if (name.isNotBlank()) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DiaryHandFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 18.sp,
                        color = palette.penBlue
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Draw,
                        contentDescription = null,
                        tint = palette.ruleLine,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Tap to sign",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = DiaryHandFont,
                            color = palette.ruleLine,
                            fontSize = 13.sp
                        )
                    )
                }
            }
        }

        HorizontalDivider(color = palette.ruleLine, thickness = 0.8.dp)
        if (isSigned && dateLabel.isNotBlank()) {
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = palette.inkMuted,
                    fontSize = 9.5.sp
                )
            )
        }
    }
}

/**
 * Renders a single-line label rotated -90 degrees (bottom-to-top) inside a bounded parent
 * without triggering IntrinsicSize.Infinity expansion inside scrollable layouts.
 */
@Composable
private fun RotatedVerticalLabel(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    modifier: Modifier = Modifier
) {
    Layout(
        content = {
            Text(
                text = text,
                style = style,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
        },
        modifier = modifier
    ) { measurables, constraints ->
        val safeWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else 100
        val safeHeight = if (constraints.hasBoundedHeight) constraints.maxHeight else 300
        val placeable = measurables.first().measure(
            constraints.copy(
                minWidth = 0,
                maxWidth = safeHeight,
                minHeight = 0,
                maxHeight = safeWidth
            )
        )
        layout(safeWidth, safeHeight) {
            placeable.placeWithLayer(
                x = (safeWidth - placeable.width) / 2,
                y = (safeHeight - placeable.height) / 2
            ) {
                rotationZ = -90f
            }
        }
    }
}
