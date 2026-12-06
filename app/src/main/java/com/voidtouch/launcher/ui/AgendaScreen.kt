package com.voidtouch.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voidtouch.launcher.data.Agenda
import com.voidtouch.launcher.data.AgendaItem
import com.voidtouch.launcher.data.EventDays
import com.voidtouch.launcher.data.MonthGrid
import com.voidtouch.launcher.ui.theme.VoidColors
import com.voidtouch.launcher.ui.theme.VoidType
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PtBr: Locale = Locale.forLanguageTag("pt-BR")
private val HourFmt: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/**
 * Agenda do mês em tela cheia: grade com uma barra por compromisso em cada dia, o dia de hoje
 * marcado, o dia escolhido com moldura e, embaixo, a lista dos compromissos desse dia.
 */
@Composable
fun AgendaScreen(
    nowMillis: Long,
    onOpenCalendar: (Long) -> Unit,
    onClose: () -> Unit,
    load: ((YearMonth, ZoneId) -> List<AgendaItem>)? = null,
) {
    val context = LocalContext.current.applicationContext
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    var selected by remember { mutableStateOf(today) }

    val items by produceState<List<AgendaItem>>(emptyList(), month) {
        value = withContext(Dispatchers.IO) { load?.invoke(month, zone) ?: Agenda.readMonth(context, month, zone) }
    }
    val byDay = remember(items, month) { EventDays.byDay(items, month, zone) }
    val weeks = remember(month) { MonthGrid.weeks(month) }
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onVerticalSwipe(up = false, threshold = 96.dp, enabled = { !scroll.canScrollBackward }, onSwipe = onClose)
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp),
    ) {
        // Mês e setas para navegar.
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Arrow("‹", "mês anterior") { month = month.minusMonths(1); selected = month.atDay(1) }
            Text(
                text = month.month.getDisplayName(TextStyle.FULL, PtBr) + if (month.year != today.year) " ${month.year}" else "",
                style = VoidType.App,
                color = VoidColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Arrow("›", "próximo mês") { month = month.plusMonths(1); selected = month.atDay(1) }
        }
        Row(Modifier.fillMaxWidth()) {
            MonthGrid.WEEKDAYS.forEach { d ->
                Box(Modifier.weight(1f).height(24.dp), contentAlignment = Alignment.Center) {
                    Text(d, style = VoidType.Caption.copy(fontSize = 11.sp), color = VoidColors.TextDim)
                }
            }
        }
        weeks.forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    DayCell(
                        day = day,
                        date = day?.let { month.atDay(it) },
                        today = today,
                        selected = selected,
                        events = day?.let { byDay[it] }.orEmpty(),
                        onSelect = { selected = it },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Dia escolhido e a lista dele.
        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(selected.dayOfMonth.toString(), style = VoidType.Day, color = VoidColors.Text)
            Spacer(Modifier.width(8.dp))
            Text(
                selected.dayOfWeek.getDisplayName(TextStyle.FULL, PtBr),
                style = VoidType.Caption,
                color = VoidColors.TextDim,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        val dayEvents = if (YearMonth.from(selected) == month) byDay[selected.dayOfMonth].orEmpty() else emptyList()
        if (dayEvents.isEmpty()) {
            Text("nada neste dia", style = VoidType.Small, color = VoidColors.TextDim, modifier = Modifier.padding(vertical = 12.dp))
        } else {
            dayEvents.forEach { item ->
                EventRow(item, nowMillis, zone) { onOpenCalendar(item.begin) }
            }
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Arrow(label: String, description: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick),
    ) {
        Text(label, style = VoidType.App, color = VoidColors.Text)
    }
}

@Composable
private fun DayCell(
    day: Int?,
    date: LocalDate?,
    today: LocalDate,
    selected: LocalDate,
    events: List<AgendaItem>,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (day == null || date == null) {
        Spacer(modifier.height(64.dp))
        return
    }
    val isToday = date == today
    val isSelected = date == selected
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .height(64.dp)
            .padding(horizontal = 1.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(10.dp))
            .then(if (isSelected) Modifier.border(VoidColors.Stroke, VoidColors.TextDim, RoundedCornerShape(10.dp)) else Modifier)
            .clickable(role = androidx.compose.ui.semantics.Role.Button) { onSelect(date) }
            .padding(top = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(26.dp)
                .then(if (isToday) Modifier.clip(CircleShape).background(VoidColors.Selected) else Modifier),
        ) {
            Text(
                day.toString(),
                style = VoidType.Small.copy(fontSize = 13.sp, lineHeight = 15.sp),
                color = when {
                    isToday -> VoidColors.OnSelected
                    date.isBefore(today) -> VoidColors.TextDim
                    else -> VoidColors.Text
                },
            )
        }
        Spacer(Modifier.height(4.dp))
        // Uma barra por compromisso (até três); a primeira mais forte, as outras mais discretas.
        events.take(3).forEachIndexed { i, _ ->
            Box(
                Modifier
                    .padding(horizontal = 4.dp, vertical = 1.dp)
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i == 0) VoidColors.Text else VoidColors.TextDim),
            )
        }
    }
}

@Composable
private fun EventRow(item: AgendaItem, nowMillis: Long, zone: ZoneId, onClick: () -> Unit) {
    val now = EventDays.isNow(item, nowMillis)
    val z = if (item.allDay) ZoneOffset.UTC else zone
    val start = Instant.ofEpochMilli(item.begin).atZone(z)
    val end = Instant.ofEpochMilli(item.end).atZone(z)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
    ) {
        Text(
            text = if (item.allDay) "dia todo" else start.format(HourFmt),
            style = VoidType.Small,
            color = VoidColors.Text,
            modifier = Modifier.width(72.dp),
            maxLines = 1,
        )
        Box(
            Modifier
                .width(4.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (now) VoidColors.Text else VoidColors.TextDim),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, style = VoidType.App, color = VoidColors.Text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = when {
                    now -> "agora · até ${end.format(HourFmt)}"
                    item.allDay -> "o dia inteiro"
                    else -> "${start.format(HourFmt)} - ${end.format(HourFmt)}"
                },
                style = VoidType.Caption,
                color = if (now) VoidColors.Text else VoidColors.TextDim,
            )
        }
    }
}
