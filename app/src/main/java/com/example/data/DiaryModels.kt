package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DiaryWeek(
    val id: String = "",
    val monthLabel: String = "",
    val yearLabel: String = "",
    val notes: String = "",
    val homeroomSignature: String = "",
    val homeroomSignedAt: String = "",
    val homeroomInk: String = "",
    val parentSignature: String = "",
    val parentSignedAt: String = "",
    val parentInk: String = ""
)

data class DiaryEntry(
    val id: String = "",
    val weekId: String = "",
    val dayIndex: Long = 0L,
    val slot: Long = 1L,
    val subject: String = "",
    val time: String = "",
    val homework: String = "",
    val completed: Boolean = false,
    val grade: String = "",
    val gradeNumeric: Double? = null,
    val teacherSigned: Boolean = false,
    val teacherInitials: String = ""
) {
    val hasContent: Boolean
        get() = subject.isNotBlank() ||
            homework.isNotBlank() ||
            grade.isNotBlank() ||
            teacherSigned ||
            time.isNotBlank()
}

data class ScheduleSlot(
    val id: String = "",
    val dayIndex: Long = 0L,
    val slot: Long = 1L,
    val subject: String = "",
    val time: String = "",
    val room: String = ""
)

data class StudentProfile(
    val id: String = "info",
    val fullName: String = "",
    val schoolNumber: String = "",
    val classroom: String = "",
    val schoolPhone: String = "",
    val schoolAddress: String = "",
    val district: String = "",
    val clinic: String = "",
    val bloodType: String = "",
    val homeAddress: String = "",
    val homePhone: String = ""
)

data class SubjectGradeSummary(
    val subject: String,
    val average: Double,
    val count: Int,
    val latestGrade: String
)

enum class DiaryValidationLimits {
    ;
    companion object {
        const val MAX_MONTH_LEN = 32
        const val MAX_YEAR_LEN = 16
        const val MAX_NOTES_LEN = 1000
        const val MAX_SIGNATURE_NAME_LEN = 120
        const val MAX_SIGNATURE_DATE_LEN = 40
        const val MAX_SIGNATURE_INK_LEN = 12000
        const val MAX_SUBJECT_LEN = 80
        const val MAX_TIME_LEN = 24
        const val MAX_HOMEWORK_LEN = 500
        const val MAX_GRADE_LEN = 16
        const val MAX_INITIALS_LEN = 12
        const val MAX_ROOM_LEN = 32
        const val MAX_FULL_NAME_LEN = 120
        const val MAX_SCHOOL_NUMBER_LEN = 40
        const val MAX_CLASSROOM_LEN = 40
        const val MAX_PHONE_LEN = 40
        const val MAX_ADDRESS_LEN = 200
        const val MAX_DISTRICT_LEN = 80
        const val MAX_CLINIC_LEN = 120
        const val MAX_BLOOD_TYPE_LEN = 16
    }
}

object DiaryCalendar {
    val dayNames = listOf(
        "MONDAY",
        "TUESDAY",
        "WEDNESDAY",
        "THURSDAY",
        "FRIDAY",
        "SATURDAY"
    )

    val dayShortNames = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    val commonSubjects = listOf(
        "Math",
        "English",
        "History",
        "Physics",
        "Chemistry",
        "Biology",
        "Geography",
        "Literature",
        "Computer Science",
        "Art",
        "Music",
        "P.E."
    )

    fun entryId(weekId: String, dayIndex: Int, slot: Int): String = "${weekId}_${dayIndex}_${slot}"

    fun slotId(dayIndex: Int, slot: Int): String = "${dayIndex}_${slot}"

    fun mondayOfWeekId(calendar: Calendar = Calendar.getInstance()): String {
        val cal = (calendar.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val dow = get(Calendar.DAY_OF_WEEK)
            val diff = when (dow) {
                Calendar.SUNDAY -> -6
                else -> Calendar.MONDAY - dow
            }
            add(Calendar.DAY_OF_MONTH, diff)
        }
        return formatWeekId(cal)
    }

    fun formatWeekId(cal: Calendar): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return fmt.format(cal.time)
    }

    fun parseWeekId(weekId: String): Calendar {
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = try {
            fmt.parse(weekId)
        } catch (_: Exception) {
            null
        }
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun shiftWeek(weekId: String, deltaWeeks: Int): String {
        val cal = parseWeekId(weekId)
        cal.add(Calendar.DAY_OF_MONTH, deltaWeeks * 7)
        return formatWeekId(cal)
    }

    fun dayNumberLabel(weekId: String, dayIndex: Int): String {
        val cal = parseWeekId(weekId)
        cal.add(Calendar.DAY_OF_MONTH, dayIndex)
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun defaultMonthLabel(weekId: String): String {
        val cal = parseWeekId(weekId)
        return SimpleDateFormat("MMMM", Locale.US).format(cal.time).uppercase(Locale.US)
    }

    fun defaultYearLabel(weekId: String): String {
        val cal = parseWeekId(weekId)
        return cal.get(Calendar.YEAR).toString()
    }

    fun weekRangeLabel(weekId: String): String {
        val start = parseWeekId(weekId)
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 5) }
        val fmtSameMonth = SimpleDateFormat("MMM d", Locale.US)
        val fmtDayOnly = SimpleDateFormat("d", Locale.US)
        return if (start.get(Calendar.MONTH) == end.get(Calendar.MONTH)) {
            "${fmtSameMonth.format(start.time)}–${fmtDayOnly.format(end.time)}"
        } else {
            "${fmtSameMonth.format(start.time)} – ${fmtSameMonth.format(end.time)}"
        }
    }

    fun shortTodayLabel(): String {
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(Calendar.getInstance().time)
    }

    fun isToday(weekId: String, dayIndex: Int): Boolean {
        val target = parseWeekId(weekId).apply { add(Calendar.DAY_OF_MONTH, dayIndex) }
        val today = Calendar.getInstance()
        return target.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            target.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
    }
}

object GradeHelper {
    val quickGrades = listOf("A+", "A", "B", "C", "D", "F", "10", "9", "8", "5", "4", "3")

    /**
     * Converts common letter or numeric grades to a 0..100 scale for averaging.
     * Supports 10-point, 5-point, percentage, and US letter scales.
     */
    fun inferNumericScore(rawGrade: String): Double? {
        val g = rawGrade.trim().uppercase(Locale.US).removeSuffix("%")
        if (g.isEmpty()) return null
        return when (g) {
            "A+" -> 100.0
            "A" -> 95.0
            "A-" -> 91.0
            "B+" -> 88.0
            "B" -> 84.0
            "B-" -> 81.0
            "C+" -> 78.0
            "C" -> 74.0
            "C-" -> 71.0
            "D+" -> 68.0
            "D" -> 64.0
            "D-" -> 61.0
            "F" -> 50.0
            else -> {
                val value = g.toDoubleOrNull() ?: return null
                when {
                    value in 0.0..5.0 -> value * 20.0
                    value in 5.0..10.0 -> value * 10.0
                    value in 0.0..100.0 -> value
                    else -> null
                }
            }
        }
    }

    fun formatAverage(score: Double): String {
        val rounded = (score * 10.0).roundToInt() / 10.0
        return if (rounded % 1.0 == 0.0) "${rounded.toInt()}%" else "$rounded%"
    }
}

/**
 * Compact normalized polyline encoder for finger-drawn signatures.
 * Each stroke is separated by ';', points by ' ', coordinates formatted 0..1 to 3 decimals.
 */
object SignatureCodec {
    fun encode(strokes: List<List<Pair<Float, Float>>>): String {
        val builder = StringBuilder()
        var firstStroke = true
        for (stroke in strokes) {
            if (stroke.size < 2) continue
            // Downsample slightly to stay comfortably under Firestore rule size limit
            val sampled = if (stroke.size > 40) {
                val step = (stroke.size - 1).toFloat() / 39f
                (0 until 40).map { idx -> stroke[(idx * step).roundToInt().coerceIn(0, stroke.lastIndex)] }
            } else {
                stroke
            }
            val part = sampled.joinToString(" ") { (x, y) ->
                String.format(Locale.US, "%.3f,%.3f", x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
            }
            val needed = (if (firstStroke) 0 else 1) + part.length
            if (builder.length + needed >= DiaryValidationLimits.MAX_SIGNATURE_INK_LEN - 16) break
            if (!firstStroke) builder.append(';')
            builder.append(part)
            firstStroke = false
        }
        return builder.toString()
    }

    fun decode(encoded: String): List<List<Pair<Float, Float>>> {
        if (encoded.isBlank()) return emptyList()
        return encoded.split(';')
            .mapNotNull { strokeStr ->
                val pts = strokeStr.split(' ')
                    .mapNotNull { pt ->
                        val xy = pt.split(',')
                        if (xy.size != 2) return@mapNotNull null
                        val x = xy[0].toFloatOrNull() ?: return@mapNotNull null
                        val y = xy[1].toFloatOrNull() ?: return@mapNotNull null
                        x.coerceIn(0f, 1f) to y.coerceIn(0f, 1f)
                    }
                if (pts.size >= 2) pts else null
            }
    }
}
