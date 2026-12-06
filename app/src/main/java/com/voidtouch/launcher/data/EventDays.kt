package com.voidtouch.launcher.data

import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset

/** Compromissos de um mês separados por dia, para as marcas da grade e a lista do dia. */
object EventDays {
    /** Dia do mês -> compromissos desse dia (dia inteiro primeiro, depois por horário). */
    fun byDay(items: List<AgendaItem>, month: YearMonth, zone: ZoneId): Map<Int, List<AgendaItem>> {
        val out = HashMap<Int, MutableList<AgendaItem>>()
        for (item in items) {
            // Eventos de dia inteiro vêm em UTC; os outros, no fuso do aparelho.
            val z = if (item.allDay) ZoneOffset.UTC else zone
            val first = Instant.ofEpochMilli(item.begin).atZone(z).toLocalDate()
            // O fim é exclusivo: um evento até 00:00 não ocupa o dia seguinte.
            val last = Instant.ofEpochMilli(maxOf(item.begin, item.end - 1)).atZone(z).toLocalDate()
            var d = first
            while (!d.isAfter(last)) {
                if (YearMonth.from(d) == month) out.getOrPut(d.dayOfMonth) { mutableListOf() } += item
                d = d.plusDays(1)
            }
        }
        return out.mapValues { (_, list) -> list.sortedWith(compareByDescending<AgendaItem> { it.allDay }.thenBy { it.begin }) }
    }

    fun days(items: List<AgendaItem>, month: YearMonth, zone: ZoneId): Set<Int> = byDay(items, month, zone).keys

    /** O compromisso está acontecendo neste instante (dia inteiro não conta). */
    fun isNow(item: AgendaItem, nowMillis: Long): Boolean = !item.allDay && nowMillis >= item.begin && nowMillis < item.end
}
