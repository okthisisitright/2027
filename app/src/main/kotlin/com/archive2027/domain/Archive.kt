package com.archive2027.domain

import com.archive2027.nexus.CollectibleGrant
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import kotlin.math.roundToInt

enum class Mood(val label: String, val tone: Long) {
    GREAT("Great", 0xFFFFB269), GOOD("Good", 0xFF75DEAE), CALM("Calm", 0xFF80DCEC),
    FOCUSED("Focused", 0xFF8FAAFF), TIRED("Tired", 0xFFC5A3EB),
    STRESSED("Stressed", 0xFFF4A2B9), SAD("Sad", 0xFFC8CC97), MIXED("Mixed", 0xFFEADB7E)
}

enum class Horizon(val label: String) {
    YEAR("Yearly"), QUARTER("Quarterly"), MONTH("Monthly"), WEEK("Weekly");
    fun starts(date: LocalDate): LocalDate = when (this) {
        YEAR -> date.withDayOfYear(1)
        QUARTER -> date.withMonth((date.monthValue - 1) / 3 * 3 + 1).withDayOfMonth(1)
        MONTH -> date.withDayOfMonth(1)
        WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    fun ends(start: LocalDate): LocalDate = when (this) {
        YEAR -> start.plusYears(1)
        QUARTER -> start.plusMonths(3)
        MONTH -> start.plusMonths(1)
        WEEK -> start.plusWeeks(1)
    }.minusDays(1)
}

data class Day(
    val date: LocalDate,
    val photo: String? = null,
    val caption: String = "",
    val favorite: Boolean = false,
    val mood: Mood? = null,
    val reflection: String = ""
)

data class Goal(
    val id: String,
    val title: String,
    val category: String,
    val horizon: Horizon,
    val starts: LocalDate,
    val ends: LocalDate,
    val outcome: String = "",
    val achieved: LocalDate? = null,
    val retired: LocalDate? = null
) {
    fun active(date: LocalDate) = date in starts..ends && (retired == null || date < retired)
}

data class Checkpoint(val id: String, val goal: String, val title: String, val since: LocalDate, val retired: LocalDate? = null) {
    fun active(date: LocalDate) = date >= since && (retired == null || date < retired)
}
data class Completion(val checkpoint: String, val day: LocalDate)
data class ShopItem(val id: String, val title: String, val detail: String, val price: Int, val archived: Boolean = false)
data class Voucher(val id: String, val title: String, val cost: Int, val redeemed: LocalDate, val used: LocalDate?)
data class Credit(val key: String, val date: LocalDate, val amount: Int, val label: String)
data class Transfer(val grant: CollectibleGrant, val attempts: Int, val confirmed: Boolean, val simulated: Boolean, val status: String)
data class Preferences(
    val creditName: String = "Credits",
    val reducedMotion: Boolean = false,
    val reminder: Boolean = false,
    val reminderMinute: Int = 20 * 60,
    val dailyPercent: Int = 100,
    val weeklyDays: Int = 5,
    val milestoneGrants: Boolean = true,
    val packPrice: Int = 40,
    val relisPackage: String = "",
    val relisCertificate: String = ""
)

data class Archive(
    val days: Map<LocalDate, Day> = emptyMap(),
    val goals: List<Goal> = emptyList(),
    val checkpoints: List<Checkpoint> = emptyList(),
    val completions: Set<Completion> = emptySet(),
    val rewards: List<ShopItem> = emptyList(),
    val vouchers: List<Voucher> = emptyList(),
    val credits: List<Credit> = emptyList(),
    val reflections: Map<YearMonth, String> = emptyMap(),
    val transfers: List<Transfer> = emptyList(),
    val preferences: Preferences = Preferences()
) {
    private val goalById = goals.associateBy(Goal::id)
    val balance get() = credits.sumOf(Credit::amount)
    fun day(date: LocalDate): Day = days[date] ?: Day(date)
    fun checkpoints(date: LocalDate): List<Checkpoint> = checkpoints.filter {
        it.active(date) && goalById[it.goal]?.active(date) == true
    }
    fun attendance(date: LocalDate, goal: String? = null): Attendance {
        val due = checkpoints(date).filter { goal == null || it.goal == goal }
        return Attendance(due.count { Completion(it.id, date) in completions }, due.size)
    }
    fun attendance(start: LocalDate, end: LocalDate, goal: String? = null): Attendance {
        if (end < start) return Attendance(0, 0)
        return generateSequence(start) { it.plusDays(1) }.takeWhile { it <= end }
            .map { attendance(it, goal) }.fold(Attendance(0, 0)) { total, day ->
                Attendance(total.completed + day.completed, total.due + day.due)
            }
    }
    fun month(month: YearMonth): List<Day> = days.values.filter { YearMonth.from(it.date) == month }.sortedBy(Day::date)
    fun streak(today: LocalDate): Int {
        val start = if (attendance(today).complete) today else today.minusDays(1)
        return generateSequence(start) { it.minusDays(1) }.takeWhile { attendance(it).complete }.count()
    }
}

data class Attendance(val completed: Int, val due: Int) {
    val share get() = if (due == 0) 0f else completed.toFloat() / due
    val percent get() = (share * 100).roundToInt()
    val complete get() = due > 0 && completed == due
    fun atLeast(threshold: Int) = due > 0 && completed.toLong() * 100 >= threshold.toLong() * due
}

fun monthGrid(month: YearMonth): List<LocalDate?> {
    val blank = month.atDay(1).dayOfWeek.value % 7
    val count = blank + month.lengthOfMonth()
    return List((count + 6) / 7 * 7) { index ->
        (index - blank + 1).takeIf { it in 1..month.lengthOfMonth() }?.let(month::atDay)
    }
}
