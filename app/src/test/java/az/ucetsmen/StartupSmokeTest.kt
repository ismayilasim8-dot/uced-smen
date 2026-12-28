package az.ucetsmen

import az.ucetsmen.data.AppData
import az.ucetsmen.data.Position
import az.ucetsmen.data.Profile
import az.ucetsmen.data.Shift
import az.ucetsmen.data.comments
import az.ucetsmen.data.recap
import az.ucetsmen.i18n.AZ
import az.ucetsmen.i18n.RU
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Runs on every build. Loads everything the app touches at startup, so a crash like
 * "too many constructor parameters" in 1.3.0 fails the build instead of the phone.
 */
class StartupSmokeTest {
    @Test
    fun stringsLoadInBothLanguages() {
        for (s in listOf(RU, AZ)) {
            assertTrue(s.appName.isNotBlank())
            assertTrue(s.recapReady("x").isNotBlank())
            assertTrue(s.calcModes.size == 3)
            assertTrue(s.tut.size == 6)
            assertTrue(s.shiftsWord(3).isNotBlank())
        }
        assertEquals("21 смена", RU.shiftsWord(21))
        assertEquals("3 смены", RU.shiftsWord(3))
        assertEquals("11 смен", RU.shiftsWord(11))
    }

    @Test
    fun recapComputesAndComments() {
        val z = ZoneId.systemDefault()
        val ym = YearMonth.of(2026, 12)
        val shifts = (1..20).map { d ->
            val st = LocalDate.of(2026, 12, d).atTime(10, 0).atZone(z).toInstant().toEpochMilli()
            Shift(id = d.toLong(), start = st, end = st + (8 * 60 + d) * 60_000L, rate = Position.CREW.rate)
        }
        val data = AppData(profile = Profile(name = "Test"), shifts = shifts)
        val r = data.recap(ym)
        assertEquals(20, r.shifts)
        assertTrue(r.earned > 0)
        assertTrue(r.comments(RU).isNotEmpty())
        assertTrue(r.comments(AZ).isNotEmpty())
    }
}
