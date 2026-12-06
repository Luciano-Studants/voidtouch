package com.voidtouch.launcher.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Test

class EventDaysTest {
    private val zone = ZoneId.of("America/Belem")
    private val nov = YearMonth.of(2026, 11)

    private fun ms(y: Int, m: Int, d: Int, h: Int = 0) =
        LocalDate.of(y, m, d).atTime(h, 0).atZone(zone).toInstant().toEpochMilli()

    @Test fun singleEvent() {
        val e = AgendaItem("x", ms(2026, 11, 25, 10), ms(2026, 11, 25, 11), false)
        assertEquals(setOf(25), EventDays.days(listOf(e), nov, zone))
    }

    @Test fun multiDayEvent() {
        val e = AgendaItem("x", ms(2026, 11, 10, 20), ms(2026, 11, 12, 8), false)
        assertEquals(setOf(10, 11, 12), EventDays.days(listOf(e), nov, zone))
    }

    @Test fun endAtMidnightDoesNotSpill() {
        val e = AgendaItem("x", ms(2026, 11, 10, 20), ms(2026, 11, 11, 0), false)
        assertEquals(setOf(10), EventDays.days(listOf(e), nov, zone))
    }

    @Test fun otherMonthIgnoredAndClipped() {
        val e = AgendaItem("x", ms(2026, 10, 30, 10), ms(2026, 11, 2, 10), false)
        assertEquals(setOf(1, 2), EventDays.days(listOf(e), nov, zone))
        assertEquals(setOf(30, 31), EventDays.days(listOf(e), YearMonth.of(2026, 10), zone))
    }

    @Test fun allDayUsesUtc() {
        val b = LocalDate.of(2026, 11, 20).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val e = AgendaItem("x", b, b + 24L * 3600_000L, true)
        assertEquals(setOf(20), EventDays.days(listOf(e), nov, zone))
    }
}

class EventDaysByDayTest {
    private val zone = ZoneId.of("America/Belem")
    private val dec = YearMonth.of(2026, 12)
    private fun ms(d: Int, h: Int) = LocalDate.of(2026, 12, d).atTime(h, 0).atZone(zone).toInstant().toEpochMilli()

    @Test fun sortsAllDayFirstThenByTime() {
        val late = AgendaItem("tarde", ms(7, 16), ms(7, 17), false)
        val early = AgendaItem("cedo", ms(7, 9), ms(7, 10), false)
        val b = LocalDate.of(2026, 12, 7).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()
        val all = AgendaItem("dia", b, b + 24L * 3600_000L, true)
        val list = EventDays.byDay(listOf(late, all, early), dec, zone).getValue(7)
        assertEquals(listOf("dia", "cedo", "tarde"), list.map { it.title })
    }

    @Test fun isNowOnlyInsideTimedEvent() {
        val e = AgendaItem("x", ms(7, 14), ms(7, 15), false)
        assertEquals(true, EventDays.isNow(e, ms(7, 14)))
        assertEquals(false, EventDays.isNow(e, ms(7, 15)))
        assertEquals(false, EventDays.isNow(e.copy(allDay = true), ms(7, 14)))
    }
}
