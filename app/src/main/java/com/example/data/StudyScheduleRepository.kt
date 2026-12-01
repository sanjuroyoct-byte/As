package com.example.data

import android.content.Context
import com.example.data.local.MoshiProvider
import com.example.model.StudyDay
import com.example.model.StudySchedule
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

object StudyScheduleRepository {

    @Volatile
    private var cachedSchedule: StudySchedule? = null

    fun loadFromAssets(context: Context): StudySchedule {
        cachedSchedule?.let { return it }
        val json = context.assets.open("study_schedule.json").bufferedReader().use { it.readText() }
        val parsed = parseJson(json)
        cachedSchedule = parsed
        return parsed
    }

    fun parseJson(json: String): StudySchedule {
        return runCatching {
            MoshiProvider.studyScheduleAdapter.fromJson(json)
        }.getOrNull() ?: StudySchedule()
    }

    fun todayIso(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    fun daysBetweenIso(fromIso: String, toIso: String): Long? {
        if (fromIso.isBlank() || toIso.isBlank()) return null
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                isLenient = false
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val start = sdf.parse(fromIso)?.time ?: return null
            val end = sdf.parse(toIso)?.time ?: return null
            TimeUnit.MILLISECONDS.toDays(end - start)
        }.getOrNull()
    }

    fun findTodayOrNextStudyDay(
        schedule: StudySchedule,
        referenceIso: String = todayIso()
    ): StudyDay? {
        val allDays = schedule.weeks.flatMap { it.days }
        return allDays.firstOrNull { it.dateIso == referenceIso }
            ?: allDays.firstOrNull { it.dateIso >= referenceIso }
            ?: allDays.lastOrNull()
    }

    fun findNextTestDay(
        schedule: StudySchedule,
        referenceIso: String = todayIso()
    ): StudyDay? {
        val testDays = schedule.weeks.flatMap { it.days }.filter { it.isTestDay }
        return testDays.firstOrNull { it.dateIso >= referenceIso }
            ?: testDays.lastOrNull()
    }

    fun checklistItemKey(dateIso: String, subtopicIndex: Int): String = "${dateIso}_$subtopicIndex"
}
