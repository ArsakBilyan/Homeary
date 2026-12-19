package com.example.ui.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DiaryCalendar
import com.example.data.DiaryEntry
import com.example.data.GradeHelper
import com.example.data.ScheduleSlot
import com.example.data.SubjectGradeSummary
import com.example.data.UiState
import com.example.ui.theme.DiaryHandFont
import com.example.ui.theme.DiaryHeaderFont
import com.example.ui.theme.LocalDiaryPalette

@Composable
fun GradesScreen(
    allEntriesState: UiState<List<DiaryEntry>>,
    subjectSummaries: List<SubjectGradeSummary>,
    onJumpToEntry: (DiaryEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    val entries = (allEntriesState as? UiState.Success)?.data.orEmpty()
    val gradedEntries = entries
        .filter { it.grade.isNotBlank() }
        .sortedWith(
            compareByDescending<DiaryEntry> { it.weekId }
                .thenByDescending { it.dayIndex }
                .thenByDescending { it.slot }
        )
    val numericScores = entries.mapNotNull { it.gradeNumeric }
    val overallAvg = if (numericScores.isNotEmpty()) numericScores.average() else null
    val homeworkTotal = entries.count { it.homework.isNotBlank() }
    val homeworkDone = entries.count { it.homework.isNotBlank() && it.completed }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.coverBackdrop)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_diary_doodle_bg_1797704936262),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = if (palette.isDark) 0.20f else 0.94f
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                // Header card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.paper,
                    border = BorderStroke(1.4.dp, palette.ink),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "GRADES & PROGRESS",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = DiaryHeaderFont,
                                    letterSpacing = 1.sp,
                                    color = palette.ink
                                )
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.paperElevated,
                                border = BorderStroke(1.dp, palette.ink)
                            ) {
                                Text(
                                    text = "${gradedEntries.size} graded",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.ink
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Overall average tile
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.paperElevated,
                                border = BorderStroke(1.dp, palette.ruleLine),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (overallAvg != null) GradeHelper.formatAverage(overallAvg) else "—",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = DiaryHandFont,
                                            fontSize = 30.sp,
                                            color = palette.penBlue
                                        )
                                    )
                                    Text(
                                        text = "AVERAGE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = DiaryHeaderFont,
                                            letterSpacing = 0.8.sp,
                                            color = palette.inkMuted
                                        )
                                    )
                                }
                            }

                            // Homework completion tile
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.paperElevated,
                                border = BorderStroke(1.dp, palette.ruleLine),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$homeworkDone / $homeworkTotal",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = DiaryHandFont,
                                            fontSize = 30.sp,
                                            color = palette.signedGreen
                                        )
                                    )
                                    Text(
                                        text = "HOMEWORK DONE",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = DiaryHeaderFont,
                                            letterSpacing = 0.8.sp,
                                            color = palette.inkMuted
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (subjectSummaries.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.paper,
                        border = BorderStroke(1.3.dp, palette.ink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "SUBJECT AVERAGES",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = DiaryHeaderFont,
                                    letterSpacing = 0.9.sp,
                                    color = palette.ink
                                )
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            subjectSummaries.forEachIndexed { idx, summary ->
                                val barColor = when {
                                    summary.average >= 80.0 -> palette.gradeGood
                                    summary.average >= 65.0 -> palette.gradeMid
                                    else -> palette.gradeLow
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = summary.subject,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = DiaryHandFont,
                                                fontSize = 18.sp,
                                                color = palette.ink
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${GradeHelper.formatAverage(summary.average)}  (${summary.count})",
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = barColor
                                            )
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(palette.paperTint)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((summary.average / 100.0).toFloat().coerceIn(0.04f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(50))
                                                .background(barColor)
                                        )
                                    }
                                }
                                if (idx < subjectSummaries.lastIndex) {
                                    HorizontalDivider(color = palette.ruleLight, thickness = 0.7.dp)
                                }
                            }
                        }
                    }
                }
            }

            if (gradedEntries.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.paper,
                        border = BorderStroke(1.3.dp, palette.ink),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Grade,
                                contentDescription = null,
                                tint = palette.inkMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "No grades recorded yet",
                                style = MaterialTheme.typography.titleMedium.copy(color = palette.ink)
                            )
                            Text(
                                text = "Tap any lesson row in your Diary tab to enter a grade. Averages calculate automatically.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = DiaryHandFont,
                                    fontSize = 16.sp,
                                    color = palette.inkMuted
                                ),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = "RECENT GRADES",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = DiaryHeaderFont,
                            letterSpacing = 1.sp,
                            color = palette.paperElevated
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }

                items(gradedEntries, key = { it.id.ifBlank { "${it.weekId}_${it.dayIndex}_${it.slot}" } }) { entry ->
                    val score = entry.gradeNumeric
                    val (fg, bg) = when {
                        score == null -> palette.penBlue to palette.paperTint
                        score >= 80.0 -> palette.gradeGood to palette.gradeGoodBg
                        score >= 65.0 -> palette.gradeMid to palette.gradeMidBg
                        else -> palette.gradeLow to palette.gradeLowBg
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.paper,
                        border = BorderStroke(1.2.dp, palette.ink),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onJumpToEntry(entry) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = bg,
                                border = BorderStroke(1.dp, fg.copy(alpha = 0.55f)),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = entry.grade,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = DiaryHandFont,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = fg
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.subject.ifBlank { "Lesson #${entry.slot}" },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = DiaryHandFont,
                                        fontSize = 18.sp,
                                        color = palette.ink
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val dayShort = DiaryCalendar.dayShortNames.getOrElse(entry.dayIndex.toInt()) { "" }
                                val dayNum = DiaryCalendar.dayNumberLabel(entry.weekId, entry.dayIndex.toInt())
                                val monthShort = DiaryCalendar.defaultMonthLabel(entry.weekId).take(3)
                                Text(
                                    text = "$dayShort, $monthShort $dayNum • Lesson ${entry.slot}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = palette.inkMuted)
                                )
                            }
                            if (entry.completed) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Homework done",
                                    tint = palette.signedGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
fun ScheduleScreen(
    selectedDay: Int,
    scheduleState: UiState<Map<String, ScheduleSlot>>,
    onSelectDay: (Int) -> Unit,
    onEditSlot: (dayIndex: Int, slot: Int, existing: ScheduleSlot?) -> Unit,
    onApplyToWeek: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDiaryPalette.current
    val slots = (scheduleState as? UiState.Success)?.data.orEmpty()
    val dayName = DiaryCalendar.dayNames.getOrElse(selectedDay) { "MONDAY" }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.coverBackdrop)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_diary_doodle_bg_1797704936262),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            alpha = if (palette.isDark) 0.20f else 0.94f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Schedule header card with Fill Current Week action
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.paper,
                border = BorderStroke(1.4.dp, palette.ink),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = palette.ink,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "WEEKLY TIMETABLE",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = DiaryHeaderFont,
                                letterSpacing = 1.sp,
                                color = palette.ink
                            )
                        )
                    }
                    Text(
                        text = "Set your repeating Mon–Sat classes once, then pre-fill any open diary week in a tap without erasing homework or grades.",
                        style = MaterialTheme.typography.bodySmall.copy(color = palette.inkMuted)
                    )
                    Button(
                        onClick = onApplyToWeek,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.ink,
                            contentColor = palette.paperElevated
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("fill_current_week_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.action_fill_week))
                    }
                }
            }

            // Day pills strip Mon..Sat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DiaryCalendar.dayShortNames.forEachIndexed { idx, shortName ->
                    val active = idx == selectedDay
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) palette.ink else palette.paper,
                        border = BorderStroke(1.2.dp, palette.ink),
                        modifier = Modifier
                            .height(48.dp)
                            .clickable { onSelectDay(idx) }
                            .testTag("schedule_day_tab_$idx")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = shortName.uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = DiaryHeaderFont,
                                    letterSpacing = 0.8.sp,
                                    color = if (active) palette.paperElevated else palette.ink
                                )
                            )
                        }
                    }
                }
            }

            // 8-slot ruled timetable sheet for selected day
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.paper,
                border = BorderStroke(1.4.dp, palette.ink),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(palette.paperTint)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DiaryHeaderFont,
                                letterSpacing = 1.sp,
                                color = palette.ink
                            )
                        )
                        Text(
                            text = "SUBJECT • TIME • ROOM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = DiaryHeaderFont,
                                letterSpacing = 0.6.sp,
                                color = palette.inkMuted
                            )
                        )
                    }
                    HorizontalDivider(color = palette.ink, thickness = 1.dp)

                    for (slot in 1..8) {
                        val slotData = slots[DiaryCalendar.slotId(selectedDay, slot)]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clickable { onEditSlot(selectedDay, slot, slotData) }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$slot",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = DiaryHeaderFont,
                                    color = palette.inkMuted
                                ),
                                modifier = Modifier.width(24.dp),
                                textAlign = TextAlign.Center
                            )
                            VerticalDivider(
                                color = palette.ruleLine,
                                thickness = 0.8.dp,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = slotData?.subject?.takeIf { it.isNotBlank() } ?: "Tap to assign subject",
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = DiaryHandFont,
                                        fontSize = 18.sp,
                                        color = if (!slotData?.subject.isNullOrBlank()) palette.ink else palette.ruleLine
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val subMeta = listOfNotNull(
                                    slotData?.time?.takeIf { it.isNotBlank() },
                                    slotData?.room?.takeIf { it.isNotBlank() }?.let { "Room $it" }
                                ).joinToString(" • ")
                                if (subMeta.isNotBlank()) {
                                    Text(
                                        text = subMeta,
                                        style = MaterialTheme.typography.bodySmall.copy(color = palette.penBlue),
                                        maxLines = 1
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit slot $slot",
                                tint = palette.inkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (slot < 8) {
                            HorizontalDivider(color = palette.ruleLine, thickness = 0.75.dp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
