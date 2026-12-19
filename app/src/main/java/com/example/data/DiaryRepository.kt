package com.example.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DiaryRepository(private val dao: DiaryDao) {

    fun observeWeek(weekId: String): Flow<DiaryWeek?> =
        dao.observeWeek(weekId).map { it?.toDomain() }

    fun observeWeekEntries(weekId: String): Flow<List<DiaryEntry>> =
        dao.observeWeekEntries(weekId).map { list -> list.map { it.toDomain() } }

    fun observeAllEntries(): Flow<List<DiaryEntry>> =
        dao.observeAllEntries().map { list -> list.map { it.toDomain() } }

    fun observeSchedule(): Flow<List<ScheduleSlot>> =
        dao.observeSchedule().map { list -> list.map { it.toDomain() } }

    fun observeProfile(): Flow<StudentProfile?> =
        dao.observeProfile().map { it?.toDomain() }

    suspend fun saveEntry(
        weekId: String,
        dayIndex: Int,
        slot: Int,
        subject: String,
        time: String,
        homework: String,
        completed: Boolean,
        grade: String,
        gradeNumeric: Double?,
        teacherSigned: Boolean,
        teacherInitials: String
    ): Result<Unit> = try {
        val entryId = DiaryCalendar.entryId(weekId, dayIndex, slot)
        dao.upsertEntry(
            DiaryEntryEntity(
                id = entryId,
                weekId = weekId,
                dayIndex = dayIndex.toLong(),
                slot = slot.toLong(),
                subject = subject.trim().take(DiaryValidationLimits.MAX_SUBJECT_LEN),
                time = time.trim().take(DiaryValidationLimits.MAX_TIME_LEN),
                homework = homework.trim().take(DiaryValidationLimits.MAX_HOMEWORK_LEN),
                completed = completed,
                grade = grade.trim().take(DiaryValidationLimits.MAX_GRADE_LEN),
                gradeNumeric = gradeNumeric?.coerceIn(0.0, 100.0),
                teacherSigned = teacherSigned,
                teacherInitials = teacherInitials.trim().take(DiaryValidationLimits.MAX_INITIALS_LEN),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun toggleEntryCompleted(entry: DiaryEntry, completed: Boolean): Result<Unit> = try {
        val entryId = entry.id.ifBlank {
            DiaryCalendar.entryId(entry.weekId, entry.dayIndex.toInt(), entry.slot.toInt())
        }
        dao.upsertEntry(
            DiaryEntryEntity(
                id = entryId,
                weekId = entry.weekId,
                dayIndex = entry.dayIndex,
                slot = entry.slot,
                subject = entry.subject,
                time = entry.time,
                homework = entry.homework,
                completed = completed,
                grade = entry.grade,
                gradeNumeric = entry.gradeNumeric,
                teacherSigned = entry.teacherSigned,
                teacherInitials = entry.teacherInitials,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteEntry(entryId: String): Result<Unit> = try {
        dao.deleteEntryById(entryId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveWeekFields(
        weekId: String,
        existingWeek: DiaryWeek?,
        monthLabel: String? = null,
        yearLabel: String? = null,
        notes: String? = null,
        homeroomSignature: String? = null,
        homeroomSignedAt: String? = null,
        homeroomInk: String? = null,
        parentSignature: String? = null,
        parentSignedAt: String? = null,
        parentInk: String? = null
    ): Result<Unit> = try {
        val entity = DiaryWeekEntity(
            id = weekId,
            monthLabel = (monthLabel ?: existingWeek?.monthLabel?.takeIf { it.isNotBlank() }
                ?: DiaryCalendar.defaultMonthLabel(weekId))
                .trim()
                .take(DiaryValidationLimits.MAX_MONTH_LEN),
            yearLabel = (yearLabel ?: existingWeek?.yearLabel?.takeIf { it.isNotBlank() }
                ?: DiaryCalendar.defaultYearLabel(weekId))
                .trim()
                .take(DiaryValidationLimits.MAX_YEAR_LEN),
            notes = (notes ?: existingWeek?.notes.orEmpty()).take(DiaryValidationLimits.MAX_NOTES_LEN),
            homeroomSignature = (homeroomSignature ?: existingWeek?.homeroomSignature.orEmpty())
                .trim()
                .take(DiaryValidationLimits.MAX_SIGNATURE_NAME_LEN),
            homeroomSignedAt = (homeroomSignedAt ?: existingWeek?.homeroomSignedAt.orEmpty())
                .trim()
                .take(DiaryValidationLimits.MAX_SIGNATURE_DATE_LEN),
            homeroomInk = (homeroomInk ?: existingWeek?.homeroomInk.orEmpty())
                .take(DiaryValidationLimits.MAX_SIGNATURE_INK_LEN),
            parentSignature = (parentSignature ?: existingWeek?.parentSignature.orEmpty())
                .trim()
                .take(DiaryValidationLimits.MAX_SIGNATURE_NAME_LEN),
            parentSignedAt = (parentSignedAt ?: existingWeek?.parentSignedAt.orEmpty())
                .trim()
                .take(DiaryValidationLimits.MAX_SIGNATURE_DATE_LEN),
            parentInk = (parentInk ?: existingWeek?.parentInk.orEmpty())
                .take(DiaryValidationLimits.MAX_SIGNATURE_INK_LEN),
            updatedAtMillis = System.currentTimeMillis()
        )
        dao.upsertWeek(entity)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveScheduleSlot(
        dayIndex: Int,
        slot: Int,
        subject: String,
        time: String,
        room: String
    ): Result<Unit> = try {
        dao.upsertScheduleSlot(
            ScheduleSlotEntity(
                id = DiaryCalendar.slotId(dayIndex, slot),
                dayIndex = dayIndex.toLong(),
                slot = slot.toLong(),
                subject = subject.trim().take(DiaryValidationLimits.MAX_SUBJECT_LEN),
                time = time.trim().take(DiaryValidationLimits.MAX_TIME_LEN),
                room = room.trim().take(DiaryValidationLimits.MAX_ROOM_LEN),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun deleteScheduleSlot(slotId: String): Result<Unit> = try {
        dao.deleteScheduleSlotById(slotId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun applyScheduleToWeek(
        weekId: String,
        scheduleSlots: List<ScheduleSlot>,
        existingEntries: Map<String, DiaryEntry>
    ): Result<Int> = try {
        val now = System.currentTimeMillis()
        val toWrite = mutableListOf<DiaryEntryEntity>()
        for (s in scheduleSlots) {
            if (s.subject.isBlank() && s.time.isBlank()) continue
            val day = s.dayIndex.toInt()
            val slotNum = s.slot.toInt()
            val entryId = DiaryCalendar.entryId(weekId, day, slotNum)
            val existing = existingEntries[entryId]
            if (existing == null) {
                toWrite.add(
                    DiaryEntryEntity(
                        id = entryId,
                        weekId = weekId,
                        dayIndex = day.toLong(),
                        slot = slotNum.toLong(),
                        subject = s.subject.trim().take(DiaryValidationLimits.MAX_SUBJECT_LEN),
                        time = s.time.trim().take(DiaryValidationLimits.MAX_TIME_LEN),
                        homework = "",
                        completed = false,
                        grade = "",
                        gradeNumeric = null,
                        teacherSigned = false,
                        teacherInitials = "",
                        updatedAtMillis = now
                    )
                )
            } else if (existing.subject.isBlank() && existing.time.isBlank()) {
                toWrite.add(
                    DiaryEntryEntity(
                        id = entryId,
                        weekId = weekId,
                        dayIndex = day.toLong(),
                        slot = slotNum.toLong(),
                        subject = s.subject.trim().take(DiaryValidationLimits.MAX_SUBJECT_LEN),
                        time = s.time.trim().take(DiaryValidationLimits.MAX_TIME_LEN),
                        homework = existing.homework,
                        completed = existing.completed,
                        grade = existing.grade,
                        gradeNumeric = existing.gradeNumeric,
                        teacherSigned = existing.teacherSigned,
                        teacherInitials = existing.teacherInitials,
                        updatedAtMillis = now
                    )
                )
            }
        }
        if (toWrite.isNotEmpty()) dao.upsertEntries(toWrite)
        Result.success(toWrite.size)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun saveProfile(
        fullName: String,
        schoolNumber: String,
        classroom: String,
        schoolPhone: String,
        schoolAddress: String,
        district: String,
        clinic: String,
        bloodType: String,
        homeAddress: String,
        homePhone: String
    ): Result<Unit> = try {
        dao.upsertProfile(
            StudentProfileEntity(
                id = "info",
                fullName = fullName.trim().take(DiaryValidationLimits.MAX_FULL_NAME_LEN),
                schoolNumber = schoolNumber.trim().take(DiaryValidationLimits.MAX_SCHOOL_NUMBER_LEN),
                classroom = classroom.trim().take(DiaryValidationLimits.MAX_CLASSROOM_LEN),
                schoolPhone = schoolPhone.trim().take(DiaryValidationLimits.MAX_PHONE_LEN),
                schoolAddress = schoolAddress.trim().take(DiaryValidationLimits.MAX_ADDRESS_LEN),
                district = district.trim().take(DiaryValidationLimits.MAX_DISTRICT_LEN),
                clinic = clinic.trim().take(DiaryValidationLimits.MAX_CLINIC_LEN),
                bloodType = bloodType.trim().take(DiaryValidationLimits.MAX_BLOOD_TYPE_LEN),
                homeAddress = homeAddress.trim().take(DiaryValidationLimits.MAX_ADDRESS_LEN),
                homePhone = homePhone.trim().take(DiaryValidationLimits.MAX_PHONE_LEN),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun DiaryWeekEntity.toDomain() = DiaryWeek(
        id = id,
        monthLabel = monthLabel,
        yearLabel = yearLabel,
        notes = notes,
        homeroomSignature = homeroomSignature,
        homeroomSignedAt = homeroomSignedAt,
        homeroomInk = homeroomInk,
        parentSignature = parentSignature,
        parentSignedAt = parentSignedAt,
        parentInk = parentInk
    )

    private fun DiaryEntryEntity.toDomain() = DiaryEntry(
        id = id,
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

    private fun ScheduleSlotEntity.toDomain() = ScheduleSlot(
        id = id,
        dayIndex = dayIndex,
        slot = slot,
        subject = subject,
        time = time,
        room = room
    )

    private fun StudentProfileEntity.toDomain() = StudentProfile(
        id = id,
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
}
