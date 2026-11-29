package az.ucetsmen.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

enum class Position(val rate: Double) {
    TRAINER(2.95),
    CREW(2.62),
    HELPER(2.32);

    companion object {
        fun of(name: String?): Position = entries.firstOrNull { it.name == name } ?: CREW
    }
}

data class Shift(
    val id: Long,
    val start: Long,
    val end: Long?,
    val note: String = "",
    val manual: Boolean = false,
    val rate: Double,
) {
    val running: Boolean get() = end == null
    fun durationMs(now: Long): Long = ((end ?: now) - start).coerceAtLeast(0)
    fun earned(now: Long): Double = durationMs(now) / 3_600_000.0 * rate
    /** A shift belongs to the day it started (night shifts included). */
    val day: LocalDate get() = start.toLocalDate()
    val endsNextDay: Boolean get() = end != null && end.toLocalDate() != day
}

data class Profile(
    val name: String = "",
    val surname: String = "",
    val position: Position = Position.CREW,
    /** Epoch day of the first working day; used for the helper -> crew transition. */
    val workStartDay: Long? = null,
) {
    val registered: Boolean get() = name.isNotBlank()
    val promotionDay: LocalDate?
        get() = workStartDay?.let { LocalDate.ofEpochDay(it).plusMonths(3) }
}

data class Settings(
    val lang: String = "",
    val goalHours: Int = 140,
    val normHours: Int = 8,
    val reminderHours: Int = 12,
    val updateSnoozeUntil: Long = 0,
    val skippedVersion: String = "",
    val batteryHintShown: Boolean = false,
    val promotionShown: Boolean = true,
)

data class AppData(
    val profile: Profile = Profile(),
    val settings: Settings = Settings(),
    val shifts: List<Shift> = emptyList(),
) {
    val current: Shift? get() = shifts.firstOrNull { it.running }
}

val zone: ZoneId get() = ZoneId.systemDefault()
fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
fun LocalDate.startMs(): Long = atStartOfDay(zone).toInstant().toEpochMilli()
