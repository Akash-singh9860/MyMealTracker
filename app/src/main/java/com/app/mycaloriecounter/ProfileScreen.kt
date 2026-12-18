package com.app.mycaloriecounter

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.app.mycaloriecounter.ui.theme.CarbsColor
import com.app.mycaloriecounter.ui.theme.FatColor
import com.app.mycaloriecounter.ui.theme.ProteinColor
import java.util.Locale

private val CardPadding = 20.dp
private val ControlGap = 12.dp
private val ControlHeight = 52.dp

@Composable
internal fun ProfileScreen(
    profile: Profile,
    goals: Goals,
    onSave: (Profile, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable { mutableStateOf(profile.name) }
    var sex by rememberSaveable { mutableStateOf(profile.sex.name) }
    var age by rememberSaveable { mutableStateOf(profile.age.toString()) }
    var height by rememberSaveable { mutableStateOf(profile.heightCm.toString()) }
    var weight by rememberSaveable { mutableStateOf(fmtKg(profile.weightKg)) }
    var activity by rememberSaveable { mutableStateOf(profile.activity.name) }
    var goal by rememberSaveable { mutableStateOf(profile.goal.name) }

    val ageV = age.toIntOrNull()?.takeIf { it in 10..100 }
    val heightV = height.toIntOrNull()?.takeIf { it in 100..250 }
    val weightV = weight.toDoubleOrNull()?.takeIf { it in 25.0..300.0 }
    val valid = ageV != null && heightV != null && weightV != null

    val draft = Profile(
        name = name.trim(),
        sex = Sex.valueOf(sex),
        age = ageV ?: profile.age,
        heightCm = heightV ?: profile.heightCm,
        weightKg = weightV ?: profile.weightKg,
        activity = Activity.valueOf(activity),
        goal = Goal.valueOf(goal),
    )
    val plan = draft.suggestedGoals()

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(CardPadding),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(draft.name, 64.dp)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        draft.name.ifBlank { "Your name" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${draft.age} yrs · ${draft.heightCm} cm · ${fmtKg(draft.weightKg)} kg",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                    Text(
                        "Goal: ${draft.goal.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ControlGap)) {
            StatTile("BMI", String.format(Locale.getDefault(), "%.1f", draft.bmi), draft.bmiLabel, Modifier.weight(1f))
            StatTile("BMR", draft.bmr.pretty(), "kcal at rest", Modifier.weight(1f))
            StatTile("Daily burn", draft.maintenance.pretty(), "kcal / day", Modifier.weight(1f))
        }

        SectionCard("About you") {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(30) },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Segmented(
                options = Sex.entries.map { it.label },
                selected = Sex.entries.indexOfFirst { it.name == sex },
                onSelect = { sex = Sex.entries[it].name },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ControlGap)) {
                NumberField("Age", age, "yrs", ageV == null, Modifier.weight(1f)) {
                    age = it.filter(Char::isDigit).take(3)
                }
                NumberField("Height", height, "cm", heightV == null, Modifier.weight(1f)) {
                    height = it.filter(Char::isDigit).take(3)
                }
                NumberField("Weight", weight, "kg", weightV == null, Modifier.weight(1f), decimal = true) {
                    weight = it.filter { c -> c.isDigit() || c == '.' }.take(5)
                }
            }
        }

        SectionCard("Activity level") {
            Activity.entries.forEach { a ->
                ActivityOption(a, selected = activity == a.name) { activity = a.name }
            }
        }

        SectionCard("Your goal") {
            Segmented(
                options = Goal.entries.map { it.label },
                selected = Goal.entries.indexOfFirst { it.name == goal },
                onSelect = { goal = Goal.entries[it].name },
            )
        }

        SectionCard("Recommended daily plan") {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(plan.calories.pretty(), fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.width(8.dp))
                Text(
                    "kcal / day",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 7.dp),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ControlGap)) {
                PlanPill("Carbs", plan.carbs, CarbsColor, Modifier.weight(1f))
                PlanPill("Protein", plan.protein, ProteinColor, Modifier.weight(1f))
                PlanPill("Fat", plan.fat, FatColor, Modifier.weight(1f))
            }
            Text(
                "Based on the Mifflin–St Jeor equation: ${draft.maintenance.pretty()} kcal maintenance" +
                    when (draft.goal) {
                        Goal.LOSE -> " minus 500 for gradual weight loss."
                        Goal.GAIN -> " plus 300 to support muscle gain."
                        Goal.MAINTAIN -> "."
                    } + " A starting point, not medical advice.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CurrentGoalsRow(goals)
            if (!valid) {
                Text(
                    "Check age (10–100), height (100–250 cm) and weight (25–300 kg).",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(
                onClick = { onSave(draft, true) },
                enabled = valid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ControlHeight),
            ) { Text("Save & use as my daily goals", fontWeight = FontWeight.SemiBold) }
            OutlinedButton(
                onClick = { onSave(draft, false) },
                enabled = valid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ControlHeight),
            ) { Text("Save profile only") }
        }
    }
}

private fun Int.pretty(): String = String.format(Locale.getDefault(), "%,d", this)

private fun fmtKg(kg: Double): String =
    if (kg % 1.0 == 0.0) kg.toInt().toString() else String.format(Locale.US, "%.1f", kg)

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(ControlGap),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(
                sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .height(ControlHeight)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ActivityOption(a: Activity, selected: Boolean, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f) else Color.Transparent)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null, modifier = Modifier.padding(horizontal = 10.dp))
        Column(Modifier.weight(1f)) {
            Text(a.label, fontWeight = FontWeight.SemiBold)
            Text(
                a.desc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    unit: String,
    isError: Boolean,
    modifier: Modifier = Modifier,
    decimal: Boolean = false,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text("$label ($unit)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun PlanPill(name: String, grams: Int, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(MaterialTheme.shapes.medium)
            .background(color.copy(alpha = 0.14f))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text("$grams g", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CurrentGoalsRow(goals: Goals) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Current daily goals", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${goals.calories.pretty()} kcal",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            "C ${goals.carbs} · P ${goals.protein} · F ${goals.fat} g",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
