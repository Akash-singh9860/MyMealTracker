package com.app.mycaloriecounter

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mycaloriecounter.ui.theme.CarbsColor
import com.app.mycaloriecounter.ui.theme.ConfHigh
import com.app.mycaloriecounter.ui.theme.ConfLow
import com.app.mycaloriecounter.ui.theme.FatColor
import com.app.mycaloriecounter.ui.theme.ProteinColor
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

// =================================================================================================
// Home header
// =================================================================================================

@Composable
internal fun HomeHeader(name: String, date: LocalDate, onAvatar: () -> Unit, onSettings: () -> Unit) {
    val today = LocalDate.now()
    val hour = LocalTime.now().hour
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val first = name.trim().substringBefore(' ')
    val title = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                if (first.isBlank()) greeting else "$greeting, $first",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        }
        IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Daily goals") }
        Avatar(name, 44.dp, onClick = onAvatar)
    }
}

@Composable
internal fun Avatar(name: String, size: Dp, onClick: (() -> Unit)? = null) {
    val initial = name.trim().firstOrNull()?.uppercase() ?: "?"
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            initial,
            color = MaterialTheme.colorScheme.onPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.42f).sp,
        )
    }
}

// =================================================================================================
// Day cell, week strip
// =================================================================================================

/** A day number inside a progress ring: green up to the budget, red when clearly over. */
@Composable
internal fun DayCell(
    day: LocalDate,
    kcal: Int,
    goal: Int,
    selected: Boolean,
    enabled: Boolean,
    cell: Dp = 40.dp,
    onClick: () -> Unit,
) {
    val isToday = day == LocalDate.now()
    val frac = if (goal > 0) (kcal / goal.toFloat()).coerceIn(0f, 1f) else 0f
    val over = goal > 0 && kcal > goal * 1.05f
    val ring = if (over) ConfLow else ConfHigh
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    Box(
        Modifier
            .size(cell)
            .clip(CircleShape)
            .background(if (selected) primary.copy(alpha = 0.14f) else Color.Transparent)
            .then(if (selected) Modifier.border(2.dp, primary, CircleShape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(3.dp)
        ) {
            val stroke = 3.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke))
            if (kcal > 0) {
                drawArc(ring, -90f, 360f * frac, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Text(
            "${day.dayOfMonth}",
            fontSize = 14.sp,
            fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Medium,
            color = when {
                !enabled -> onSurface.copy(alpha = 0.3f)
                selected || isToday -> primary
                else -> onSurface
            },
        )
    }
}

@Composable
internal fun WeekStrip(
    selected: LocalDate,
    byDate: Map<String, Totals>,
    goal: Int,
    onSelect: (LocalDate) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onToday: () -> Unit,
) {
    val today = LocalDate.now()
    val start = selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val end = start.plusDays(6)
    val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        selected.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "${start.format(fmt)} – ${end.format(fmt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected != today) TextButton(onClick = onToday) { Text("Today") }
                IconButton(onClick = { onShiftWeek(-1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous week")
                }
                IconButton(onClick = { onShiftWeek(1) }, enabled = end.isBefore(today)) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next week")
                }
            }
            Row(Modifier.fillMaxWidth()) {
                for (i in 0..6) {
                    val day = start.plusDays(i.toLong())
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        DayCell(
                            day = day,
                            kcal = byDate[day.toString()]?.calories ?: 0,
                            goal = goal,
                            selected = day == selected,
                            enabled = !day.isAfter(today),
                            onClick = { onSelect(day) },
                        )
                    }
                }
            }
        }
    }
}

// =================================================================================================
// Calendar tab (month view + selected day)
// =================================================================================================

@Composable
internal fun CalendarTab(
    state: UiState,
    byDate: Map<String, Totals>,
    onSelect: (LocalDate) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totals = state.totals
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text("Calendar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold) }

        item { MonthCalendar(state.date, byDate, state.goals.calories, onSelect) }

        item {
            Text(
                state.date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        item { CalorieHero(totals.calories, state.goals.calories) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MacroTile("Carbs", totals.carbs, state.goals.carbs, CarbsColor, Modifier.weight(1f))
                MacroTile("Protein", totals.protein, state.goals.protein, ProteinColor, Modifier.weight(1f))
                MacroTile("Fat", totals.fat, state.goals.fat, FatColor, Modifier.weight(1f))
            }
        }

        if (state.dayMeals.isEmpty()) {
            item { EmptyMeals() }
        } else {
            items(state.dayMeals, key = { it.id }) { meal -> MealRow(meal) { onDeleteMeal(meal) } }
        }
    }
}

@Composable
private fun MonthCalendar(
    selected: LocalDate,
    byDate: Map<String, Totals>,
    goal: Int,
    onSelect: (LocalDate) -> Unit,
) {
    var shownIso by rememberSaveable { mutableStateOf(selected.withDayOfMonth(1).toString()) }
    val shown = YearMonth.from(LocalDate.parse(shownIso))
    val today = LocalDate.now()
    val canGoNext = shown.isBefore(YearMonth.from(today))

    val first = shown.atDay(1)
    val blanks = first.dayOfWeek.value - 1 // Monday = 0
    val cells = blanks + shown.lengthOfMonth()
    val rows = (cells + 6) / 7

    // Stats for the shown month
    val logged = (1..shown.lengthOfMonth()).map { byDate[shown.atDay(it).toString()]?.calories ?: 0 }.filter { it > 0 }
    val avg = if (logged.isEmpty()) 0 else logged.average().roundToInt()
    val onBudget = logged.count { it <= goal * 1.05 }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { shownIso = shown.minusMonths(1).atDay(1).toString() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous month")
                }
                Text(
                    shown.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = { shownIso = shown.plusMonths(1).atDay(1).toString() }, enabled = canGoNext) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next month")
                }
            }

            Row(Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { d ->
                    Text(
                        d.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0..6) {
                        val dayNum = r * 7 + c - blanks + 1
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            if (dayNum in 1..shown.lengthOfMonth()) {
                                val day = shown.atDay(dayNum)
                                DayCell(
                                    day = day,
                                    kcal = byDate[day.toString()]?.calories ?: 0,
                                    goal = goal,
                                    selected = day == selected,
                                    enabled = !day.isAfter(today),
                                    onClick = { onSelect(day) },
                                )
                            } else {
                                Spacer(Modifier.size(40.dp))
                            }
                        }
                    }
                }
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MonthStat("Days logged", "${logged.size}", Modifier.weight(1f))
                MonthStat("Avg / day", if (avg > 0) "$avg kcal" else "–", Modifier.weight(1f))
                MonthStat("On budget", if (logged.isEmpty()) "–" else "$onBudget / ${logged.size}", Modifier.weight(1f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Legend(ConfHigh, "Within budget")
                Legend(ConfLow, "Over budget")
            }
        }
    }
}

@Composable
private fun MonthStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(vertical = 10.dp, horizontal = 12.dp),
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
