package com.example.ui.diary

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DiaryCalendar
import com.example.data.DiaryValidationLimits
import com.example.data.GradeHelper
import com.example.data.SignatureCodec
import com.example.ui.theme.DiaryHandFont
import com.example.ui.theme.DiaryHeaderFont
import com.example.ui.theme.LocalDiaryPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EntryEditorSheet(
    target: EditingEntryTarget,
    weekId: String,
    suggestedSubjects: List<String>,
    onDismiss: () -> Unit,
    onSave: (
        subject: String,
        time: String,
        homework: String,
        completed: Boolean,
        grade: String,
        gradeNumeric: Double?,
        teacherSigned: Boolean,
        teacherInitials: String
    ) -> Unit,
    onClear: () -> Unit
) {
    val palette = LocalDiaryPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = target.existing

    var subject by remember(target) { mutableStateOf(existing?.subject.orEmpty()) }
    var time by remember(target) { mutableStateOf(existing?.time.orEmpty()) }
    var homework by remember(target) { mutableStateOf(existing?.homework.orEmpty()) }
    var completed by remember(target) { mutableStateOf(existing?.completed ?: false) }
    var grade by remember(target) { mutableStateOf(existing?.grade.orEmpty()) }
    var teacherSigned by remember(target) { mutableStateOf(existing?.teacherSigned ?: false) }
    var teacherInitials by remember(target) { mutableStateOf(existing?.teacherInitials.orEmpty()) }

    val dayName = DiaryCalendar.dayNames.getOrElse(target.dayIndex) { "DAY" }
    val dayDate = DiaryCalendar.dayNumberLabel(weekId, target.dayIndex)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.ink,
        unfocusedBorderColor = palette.ruleLine,
        focusedContainerColor = palette.paperElevated,
        unfocusedContainerColor = palette.paperElevated,
        focusedTextColor = palette.ink,
        unfocusedTextColor = palette.ink,
        focusedLabelColor = palette.ink,
        unfocusedLabelColor = palette.inkMuted,
        cursorColor = palette.ink
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.paper,
        contentColor = palette.ink,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.ink
                    ) {
                        Text(
                            text = "${target.slot}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = DiaryHeaderFont,
                                color = palette.paperElevated
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "$dayName • $dayDate",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = DiaryHeaderFont,
                                color = palette.ink,
                                letterSpacing = 0.8.sp
                            )
                        )
                        Text(
                            text = "Lesson #${target.slot} • Edit entry",
                            style = MaterialTheme.typography.bodySmall.copy(color = palette.inkMuted)
                        )
                    }
                }
                if (existing != null && existing.id.isNotBlank()) {
                    TextButton(
                        onClick = onClear,
                        modifier = Modifier.testTag("clear_entry_button"),
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.gradeLow)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Clear row",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear")
                    }
                }
            }

            HorizontalDivider(color = palette.ruleLight)

            // Subject + Time row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= DiaryValidationLimits.MAX_SUBJECT_LEN) subject = it },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g. Math") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.68f)
                        .testTag("entry_subject_input")
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { if (it.length <= DiaryValidationLimits.MAX_TIME_LEN) time = it },
                    label = { Text("Time") },
                    placeholder = { Text("08:30") },
                    singleLine = true,
                    colors = fieldColors,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(0.32f)
                        .testTag("entry_time_input")
                )
            }

            // Quick subject pills
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                suggestedSubjects.take(8).forEach { sug ->
                    val selected = subject.equals(sug, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) palette.ink else palette.paperElevated,
                        border = BorderStroke(1.dp, if (selected) palette.ink else palette.ruleLine),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { subject = sug }
                    ) {
                        Text(
                            text = sug,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                color = if (selected) palette.paperElevated else palette.ink
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Homework field
            OutlinedTextField(
                value = homework,
                onValueChange = { if (it.length <= DiaryValidationLimits.MAX_HOMEWORK_LEN) homework = it },
                label = { Text("Homework / Assignment") },
                placeholder = { Text("Exercises, reading pages, project notes...") },
                minLines = 2,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_homework_input")
            )

            // Homework Completed switch
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (completed) palette.signedGreenBg else palette.paperElevated,
                border = BorderStroke(1.dp, if (completed) palette.signedGreen else palette.ruleLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { completed = !completed }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = if (completed) palette.signedGreen else palette.inkMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Homework Completed",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium,
                                color = palette.ink
                            )
                        )
                    }
                    Switch(
                        checked = completed,
                        onCheckedChange = { completed = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.paperElevated,
                            checkedTrackColor = palette.signedGreen
                        )
                    )
                }
            }

            // Grade input + quick pills
            OutlinedTextField(
                value = grade,
                onValueChange = { if (it.length <= DiaryValidationLimits.MAX_GRADE_LEN) grade = it },
                label = { Text("Grade (e.g. A, 5, 10, 95%)") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_grade_input")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GradeHelper.quickGrades.forEach { qg ->
                    val selected = grade.equals(qg, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) palette.penBlue else palette.paperElevated,
                        border = BorderStroke(1.dp, if (selected) palette.penBlue else palette.ruleLine),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { grade = if (selected) "" else qg }
                    ) {
                        Text(
                            text = qg,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = DiaryHeaderFont,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.paperElevated else palette.ink
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Teacher's Signature toggle + initials
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (teacherSigned) palette.paperTint else palette.paperElevated,
                border = BorderStroke(1.dp, if (teacherSigned) palette.ink else palette.ruleLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { teacherSigned = !teacherSigned },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Verified,
                                contentDescription = null,
                                tint = if (teacherSigned) palette.penBlue else palette.inkMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Teacher's Signature",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                    color = palette.ink
                                )
                            )
                        }
                        Switch(
                            checked = teacherSigned,
                            onCheckedChange = { teacherSigned = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.paperElevated,
                                checkedTrackColor = palette.penBlue
                            )
                        )
                    }
                    if (teacherSigned) {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = teacherInitials,
                            onValueChange = {
                                if (it.length <= DiaryValidationLimits.MAX_INITIALS_LEN) teacherInitials = it
                            },
                            label = { Text("Initials (optional)") },
                            placeholder = { Text("e.g. M.K.") },
                            singleLine = true,
                            colors = fieldColors,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, palette.ink)
                ) {
                    Text("Cancel", color = palette.ink)
                }
                Button(
                    onClick = {
                        val inferred = GradeHelper.inferNumericScore(grade)
                        onSave(
                            subject,
                            time,
                            homework,
                            completed,
                            grade,
                            inferred,
                            teacherSigned,
                            teacherInitials
                        )
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_entry_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.ink,
                        contentColor = palette.paperElevated
                    )
                ) {
                    Text("Save Lesson")
                }
            }
        }
    }
}

@Composable
fun NotesEditorDialog(
    initialNotes: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val palette = LocalDiaryPalette.current
    var notes by remember(initialNotes) { mutableStateOf(initialNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.paper,
        titleContentColor = palette.ink,
        textContentColor = palette.ink,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = "NOTES",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DiaryHeaderFont,
                    letterSpacing = 1.sp
                )
            )
        },
        text = {
            OutlinedTextField(
                value = notes,
                onValueChange = { if (it.length <= DiaryValidationLimits.MAX_NOTES_LEN) notes = it },
                placeholder = { Text("Reminders, exam dates, parent messages...") },
                minLines = 4,
                maxLines = 8,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.ink,
                    unfocusedBorderColor = palette.ruleLine,
                    focusedContainerColor = palette.paperElevated,
                    unfocusedContainerColor = palette.paperElevated,
                    focusedTextColor = palette.ink,
                    unfocusedTextColor = palette.ink,
                    cursorColor = palette.ink
                ),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = DiaryHandFont,
                    fontSize = 18.sp
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_input")
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(notes) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.paperElevated
                ),
                modifier = Modifier.testTag("save_notes_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.inkMuted)
            }
        }
    )
}

@Composable
fun WeekMetaDialog(
    initialMonth: String,
    initialYear: String,
    onDismiss: () -> Unit,
    onSave: (month: String, year: String) -> Unit
) {
    val palette = LocalDiaryPalette.current
    var month by remember(initialMonth) { mutableStateOf(initialMonth) }
    var year by remember(initialYear) { mutableStateOf(initialYear) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.paper,
        titleContentColor = palette.ink,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = "WEEK HEADER",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DiaryHeaderFont,
                    letterSpacing = 1.sp
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = month,
                    onValueChange = { if (it.length <= DiaryValidationLimits.MAX_MONTH_LEN) month = it },
                    label = { Text("Month") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.ruleLine,
                        focusedContainerColor = palette.paperElevated,
                        unfocusedContainerColor = palette.paperElevated
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { if (it.length <= DiaryValidationLimits.MAX_YEAR_LEN) year = it },
                    label = { Text("Year") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.ruleLine,
                        focusedContainerColor = palette.paperElevated,
                        unfocusedContainerColor = palette.paperElevated
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(month, year) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.paperElevated
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.inkMuted)
            }
        }
    )
}

@Composable
fun SignatureDialog(
    kind: SignatureKind,
    initialName: String,
    initialDate: String,
    initialInk: String,
    onDismiss: () -> Unit,
    onSave: (name: String, dateLabel: String, inkEncoded: String) -> Unit
) {
    val palette = LocalDiaryPalette.current
    var name by remember(initialName) { mutableStateOf(initialName) }
    var dateLabel by remember(initialDate) {
        mutableStateOf(if (initialDate.isNotBlank()) initialDate else DiaryCalendar.shortTodayLabel())
    }
    val strokes = remember(initialInk) {
        mutableStateListOf<List<Pair<Float, Float>>>().apply {
            addAll(SignatureCodec.decode(initialInk))
        }
    }
    val currentStroke = remember { mutableStateListOf<Pair<Float, Float>>() }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }

    val title = if (kind == SignatureKind.HOMEROOM) {
        "HOMEROOM TEACHER'S SIGNATURE"
    } else {
        "PARENT'S SIGNATURE"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.paper,
        titleContentColor = palette.ink,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Draw,
                    contentDescription = null,
                    tint = palette.penBlue,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = DiaryHeaderFont,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Sign with your finger below or type a name.",
                    style = MaterialTheme.typography.bodySmall.copy(color = palette.inkMuted)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.paperElevated)
                        .border(1.2.dp, palette.ink, RoundedCornerShape(12.dp))
                        .onSizeChanged { canvasSize = it }
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentStroke.clear()
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    currentStroke.add((offset.x / w) to (offset.y / h))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                    val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                    currentStroke.add(
                                        (change.position.x / w).coerceIn(0f, 1f) to
                                            (change.position.y / h).coerceIn(0f, 1f)
                                    )
                                },
                                onDragEnd = {
                                    if (currentStroke.size >= 2) {
                                        strokes.add(currentStroke.toList())
                                    }
                                    currentStroke.clear()
                                },
                                onDragCancel = {
                                    currentStroke.clear()
                                }
                            )
                        }
                        .testTag("signature_canvas")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle baseline rule
                        val baseY = size.height * 0.74f
                        drawLine(
                            color = palette.ruleLight,
                            start = Offset(16f, baseY),
                            end = Offset(size.width - 16f, baseY),
                            strokeWidth = 1.5f
                        )
                        val all = strokes + listOfNotNull(
                            if (currentStroke.size >= 2) currentStroke.toList() else null
                        )
                        for (stroke in all) {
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
                                    width = 4.2f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }
                    if (strokes.isEmpty() && currentStroke.isEmpty()) {
                        Text(
                            text = "Draw signature here",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = DiaryHandFont,
                                color = palette.ruleLine
                            ),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = {
                            strokes.clear()
                            currentStroke.clear()
                        }
                    ) {
                        Text("Clear ink", color = palette.gradeLow)
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= DiaryValidationLimits.MAX_SIGNATURE_NAME_LEN) name = it },
                    label = { Text("Printed name (optional)") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.ruleLine,
                        focusedContainerColor = palette.paperElevated,
                        unfocusedContainerColor = palette.paperElevated
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { if (it.length <= DiaryValidationLimits.MAX_SIGNATURE_DATE_LEN) dateLabel = it },
                    label = { Text("Date") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.ruleLine,
                        focusedContainerColor = palette.paperElevated,
                        unfocusedContainerColor = palette.paperElevated
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val encoded = SignatureCodec.encode(strokes)
                    onSave(name, dateLabel, encoded)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.paperElevated
                ),
                modifier = Modifier.testTag("save_signature_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = palette.inkMuted)
            }
        }
    )
}

@Composable
fun ScheduleSlotDialog(
    target: EditingScheduleTarget,
    onDismiss: () -> Unit,
    onSave: (subject: String, time: String, room: String) -> Unit,
    onClear: () -> Unit
) {
    val palette = LocalDiaryPalette.current
    val existing = target.existing
    var subject by remember(target) { mutableStateOf(existing?.subject.orEmpty()) }
    var time by remember(target) { mutableStateOf(existing?.time.orEmpty()) }
    var room by remember(target) { mutableStateOf(existing?.room.orEmpty()) }
    val dayName = DiaryCalendar.dayNames.getOrElse(target.dayIndex) { "DAY" }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.paper,
        titleContentColor = palette.ink,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = "$dayName • LESSON ${target.slot}",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DiaryHeaderFont,
                    letterSpacing = 0.8.sp
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { if (it.length <= DiaryValidationLimits.MAX_SUBJECT_LEN) subject = it },
                    label = { Text("Subject") },
                    placeholder = { Text("e.g. Algebra") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.ink,
                        unfocusedBorderColor = palette.ruleLine,
                        focusedContainerColor = palette.paperElevated,
                        unfocusedContainerColor = palette.paperElevated
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = time,
                        onValueChange = { if (it.length <= DiaryValidationLimits.MAX_TIME_LEN) time = it },
                        label = { Text("Time") },
                        placeholder = { Text("08:30") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.ink,
                            unfocusedBorderColor = palette.ruleLine,
                            focusedContainerColor = palette.paperElevated,
                            unfocusedContainerColor = palette.paperElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = room,
                        onValueChange = { if (it.length <= DiaryValidationLimits.MAX_ROOM_LEN) room = it },
                        label = { Text("Room") },
                        placeholder = { Text("204") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.ink,
                            unfocusedBorderColor = palette.ruleLine,
                            focusedContainerColor = palette.paperElevated,
                            unfocusedContainerColor = palette.paperElevated
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(subject, time, room) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.ink,
                    contentColor = palette.paperElevated
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (existing != null && existing.id.isNotBlank()) {
                    TextButton(onClick = onClear) {
                        Text("Clear", color = palette.gradeLow)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = palette.inkMuted)
                }
            }
        }
    )
}
