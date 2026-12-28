package az.ucetsmen.data

import az.ucetsmen.i18n.Strings
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.roundToInt

/** Everything shown in the monthly recap. Built from the shifts that started in [ym]. */
data class Recap(
    val ym: YearMonth,
    val totalMin: Long,
    val earned: Double,
    val shifts: Int,
    val avgMin: Long,
    val nightShifts: Int,
    val overMin: Long,
    val longShifts: Int,
    val normHours: Int,
    val goalHours: Int,
    val goalPct: Int,
    val prevEarned: Double,
    val prevShifts: Int,
    val longestDay: LocalDate?,
    val longestMin: Long,
    val busiestWeekStart: LocalDate?,
    val busiestWeekMin: Long,
    val planTotal: Int,
    val planKept: Int,
    val topStartMin: Int?,
    val topStartCount: Int,
    val forecastNext: Double,
) {
    val goalDiffMin: Long get() = totalMin - goalHours * 60L
    val hasData: Boolean get() = shifts > 0
}

fun AppData.recap(ym: YearMonth, now: Long = System.currentTimeMillis()): Recap {
    val norm = settings.normHours
    val inMonth = shifts.filter { YearMonth.from(it.day) == ym && !it.running }
    val prev = shifts.filter { YearMonth.from(it.day) == ym.minusMonths(1) && !it.running }
    val mins = inMonth.map { it.durationMs(now) / 60_000 }
    val total = mins.sum()
    val earned = inMonth.sumOf { it.earned(now) }
    val longest = inMonth.maxByOrNull { it.durationMs(now) }
    val weeks = inMonth.groupBy { it.day.minusDays((it.day.dayOfWeek.value - 1).toLong()) }
        .mapValues { (_, l) -> l.sumOf { it.durationMs(now) } / 60_000 }
    val busiest = weeks.maxByOrNull { it.value }
    val starts = inMonth.map {
        val z = Instant.ofEpochMilli(it.start).atZone(zone)
        ((z.hour * 60 + z.minute + 7) / 15 * 15) % 1440
    }.groupingBy { it }.eachCount().maxByOrNull { it.value }
    val today = LocalDate.now()
    val pastPlans = plans.filter { YearMonth.from(it.date) == ym && it.date.isBefore(today) }
    val kept = pastPlans.count { p -> inMonth.any { abs(it.start - p.startMs) < 3 * 3_600_000L } }
    val next = ym.plusMonths(1)
    return Recap(
        ym = ym, totalMin = total, earned = earned, shifts = inMonth.size,
        avgMin = if (inMonth.isEmpty()) 0 else total / inMonth.size,
        nightShifts = inMonth.count { it.endsNextDay },
        overMin = mins.sumOf { (it - norm * 60L).coerceAtLeast(0) },
        longShifts = mins.count { it > norm * 60L },
        normHours = norm, goalHours = settings.goalHours,
        goalPct = if (settings.goalHours > 0) (total * 100 / (settings.goalHours * 60L)).toInt() else 0,
        prevEarned = prev.sumOf { it.earned(now) }, prevShifts = prev.size,
        longestDay = longest?.day, longestMin = (longest?.durationMs(now) ?: 0) / 60_000,
        busiestWeekStart = busiest?.key, busiestWeekMin = busiest?.value ?: 0,
        planTotal = pastPlans.size, planKept = kept,
        topStartMin = starts?.key, topStartCount = starts?.value ?: 0,
        forecastNext = earned / ym.lengthOfMonth() * next.lengthOfMonth(),
    )
}

/** Short comments the app "writes" about the month: goal, comparison, wellbeing, forecast. */
fun Recap.comments(s: Strings): List<String> {
    val out = mutableListOf<String>()
    val diff = goalDiffMin
    out += if (diff >= 0) s.cGoalOver(s.dur(diff)) else s.cGoalShort(s.dur(-diff))
    when {
        prevShifts == 0 -> out += s.cFirst
        earned >= prevEarned -> out += s.cMore(s.money(earned - prevEarned))
        else -> out += s.cLess(s.money(prevEarned - earned))
    }
    when {
        longShifts >= 3 -> out += s.cLong(longShifts, normHours)
        nightShifts >= 3 -> out += s.cNight(nightShifts)
    }
    out += s.cForecast(s.money(((forecastNext / 10).roundToInt() * 10).toDouble()).substringBefore(','))
    return out.take(4)
}

/** "+44,77" and "+12,8%" style strings for the month-to-month comparison. */
fun Recap.vsPrevParts(s: Strings): Pair<String, String>? {
    if (prevShifts == 0 || prevEarned <= 0.0) return null
    val d = earned - prevEarned
    val pct = d / prevEarned * 100
    val sign = if (d >= 0) "+" else "−"
    return (sign + s.money(abs(d))) to (sign + String.format(java.util.Locale.US, "%.1f", abs(pct)).replace('.', ',') + "%")
}
