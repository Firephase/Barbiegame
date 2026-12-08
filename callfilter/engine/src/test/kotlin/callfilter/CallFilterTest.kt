package callfilter

import java.time.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CallFilterTest {
    private val mom = "+7 (999) 123-45-67"
    private val settings = Settings(allowedNumbers = setOf(mom))
    private fun t(h: Int, m: Int = 0) = LocalTime.of(h, m)

    @Test fun defaultWindowIs23to8() {
        val q = QuietHours()
        assertEquals(t(23), q.start); assertEquals(t(8), q.end)
    }

    @Test fun windowWrapsMidnight() {
        val q = QuietHours()
        assertTrue(q.contains(t(23))); assertTrue(q.contains(t(0)))
        assertTrue(q.contains(t(7, 59)))
        assertFalse(q.contains(t(8))); assertFalse(q.contains(t(12)))
        assertFalse(q.contains(t(22, 59)))
    }

    @Test fun windowWithinDay() {
        val q = QuietHours(t(13), t(15))
        assertTrue(q.contains(t(14))); assertFalse(q.contains(t(15))); assertFalse(q.contains(t(12)))
    }

    @Test fun equalStartEndMeansAllDay() {
        assertTrue(QuietHours(t(0), t(0)).contains(t(12)))
    }

    @Test fun daytimeEveryoneRings() {
        assertEquals(Decision.RING, CallFilter.decide("+79000000000", t(12), settings))
    }

    @Test fun nightAllowedRings() {
        assertEquals(Decision.RING, CallFilter.decide("89991234567", t(2), settings))
        assertEquals(Decision.RING, CallFilter.decide("9991234567", t(23, 30), settings))
    }

    @Test fun nightStrangerSilenced() {
        assertEquals(Decision.SILENCE, CallFilter.decide("+79000000000", t(2), settings))
    }

    @Test fun nightHiddenNumberSilenced() {
        assertEquals(Decision.SILENCE, CallFilter.decide(null, t(2), settings))
        assertEquals(Decision.SILENCE, CallFilter.decide("", t(2), settings))
    }

    @Test fun disabledAlwaysRings() {
        assertEquals(Decision.RING, CallFilter.decide("+79000000000", t(2), settings.copy(enabled = false)))
    }

    @Test fun emptyListSilencesEveryoneAtNight() {
        assertEquals(Decision.SILENCE, CallFilter.decide(mom, t(2), Settings()))
    }

    @Test fun customWindowRespected() {
        val s = settings.copy(quietHours = QuietHours(t(22), t(7)))
        assertEquals(Decision.SILENCE, CallFilter.decide("+79000000000", t(22, 30), s))
        assertEquals(Decision.RING, CallFilter.decide("+79000000000", t(7, 30), s))
    }
}
