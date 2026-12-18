package com.app.mycaloriecounter

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.app.mycaloriecounter.ui.theme.CarbsColor
import com.app.mycaloriecounter.ui.theme.ConfHigh
import com.app.mycaloriecounter.ui.theme.ConfLow
import com.app.mycaloriecounter.ui.theme.ConfMedium
import com.app.mycaloriecounter.ui.theme.FatColor
import com.app.mycaloriecounter.ui.theme.MyCalorieCounterTheme
import com.app.mycaloriecounter.ui.theme.ProteinColor
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val vm: CalorieViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyCalorieCounterTheme {
                val state by vm.state.collectAsState()
                TrackerScreen(
                    state = state,
                    onPhoto = vm::onPhoto,
                    onPrev = vm::previousDay,
                    onNext = vm::nextDay,
                    onToday = vm::goToToday,
                    onSaveGoals = vm::saveGoals,
                    onDeleteMeal = vm::deleteMeal,
                    onDraftName = vm::setDraftName,
                    onDraftPortion = vm::setDraftPortion,
                    onDiscardDraft = vm::discardDraft,
                    onSaveDraft = vm::saveDraft,
                    onClearError = vm::clearError,
                    onOpenManual = vm::openManual,
                    onRefineDraft = vm::refineDraft,
                    onCloseManual = vm::closeManual,
                    onCalculateManual = vm::calculateManual,
                    onSelectDate = vm::selectDate,
                    onShiftWeek = vm::shiftWeek,
                    onSaveProfile = vm::saveProfile,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackerScreen(
    state: UiState,
    onPhoto: (Uri) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSaveGoals: (Goals) -> Unit,
    onDeleteMeal: (MealEntry) -> Unit,
    onDraftName: (String) -> Unit,
    onDraftPortion: (Float) -> Unit,
    onDiscardDraft: () -> Unit,
    onSaveDraft: () -> Unit,
    onClearError: () -> Unit,
    onOpenManual: () -> Unit,
    onRefineDraft: () -> Unit,
    onCloseManual: () -> Unit,
    onCalculateManual: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onShiftWeek: (Int) -> Unit,
    onSaveProfile: (Profile, Boolean) -> Unit,
) {
    val context = LocalContext.current
    var tab by rememberSaveable { mutableStateOf(0) } // 0 Today, 1 Calendar, 2 Profile
    val byDate = remember(state.meals) { state.dailyTotals() }
    val snackbar = remember { SnackbarHostState() }
    var showSource by rememberSaveable { mutableStateOf(false) }
    var showGoals by rememberSaveable { mutableStateOf(false) }
    var pendingUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) pendingUri?.let(onPhoto)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let(onPhoto)
    }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbar.showSnackbar(it)
            onClearError()
        }
    }

    val modelReady = state.model is ModelState.Ready
    val totals = state.totals

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = tab == 0, onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.Home, null) }, label = { Text("Today") },
                )
                NavigationBarItem(
                    selected = tab == 1, onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.DateRange, null) }, label = { Text("Calendar") },
                )
                NavigationBarItem(
                    selected = tab == 2, onClick = { tab = 2 },
                    icon = { Icon(Icons.Default.Person, null) }, label = { Text("Profile") },
                )
            }
        },
        floatingActionButton = {
            if (tab != 2) {
                ExtendedFloatingActionButton(
                    onClick = { if (!state.analyzing) showSource = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Add meal", fontWeight = FontWeight.SemiBold) },
                )
            }
        },
    ) { padding ->
        when (tab) {
            1 -> CalendarTab(state, byDate, onSelectDate, onDeleteMeal, Modifier.padding(padding))
            2 -> ProfileScreen(state.profile, state.goals, onSaveProfile, Modifier.padding(padding))
            else -> LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 20.dp, end = 20.dp, top = 8.dp, bottom = 110.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item { HomeHeader(state.profile.name, state.date, onAvatar = { tab = 2 }, onSettings = { showGoals = true }) }

            item { WeekStrip(state.date, byDate, state.goals.calories, onSelectDate, onShiftWeek, onToday) }

            item { ModelBanner(state.model) }

            item { CalorieHero(totals.calories, state.goals.calories) }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MacroTile("Carbs", totals.carbs, state.goals.carbs, CarbsColor, Modifier.weight(1f))
                    MacroTile("Protein", totals.protein, state.goals.protein, ProteinColor, Modifier.weight(1f))
                    MacroTile("Fat", totals.fat, state.goals.fat, FatColor, Modifier.weight(1f))
                }
            }

            item {
                Text(
                    if (state.date == LocalDate.now()) "Today's meals" else "Meals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (state.dayMeals.isEmpty()) {
                item { EmptyMeals() }
            } else {
                items(state.dayMeals, key = { it.id }) { meal -> MealRow(meal) { onDeleteMeal(meal) } }
            }
        }
        }
    }

    if (state.analyzing) AnalyzingDialog()

    if (showSource) {
        ModalBottomSheet(onDismissRequest = { showSource = false }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Add a meal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    if (modelReady) "Gemini Nano analyses the photo on your phone. Nothing is uploaded."
                    else "Photo scanning needs Gemini Nano (see the banner). You can still add meals by quantity.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    enabled = modelReady,
                    onClick = {
                        showSource = false
                        val dir = File(context.cacheDir, "photos").apply { mkdirs() }
                        val file = File.createTempFile("dish_", ".jpg", dir)
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                        pendingUri = uri
                        camera.launch(uri)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) { Text("Take a photo") }
                OutlinedButton(
                    enabled = modelReady,
                    onClick = {
                        showSource = false
                        gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) { Text("Choose from gallery") }
                OutlinedButton(
                    onClick = {
                        showSource = false
                        onOpenManual()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) { Text("Enter quantities (e.g. 100g rice)") }
            }
        }
    }

    state.draft?.let { draft ->
        ModalBottomSheet(onDismissRequest = onDiscardDraft) {
            DraftSheet(draft, state.date, onDraftName, onDraftPortion, onDiscardDraft, onSaveDraft, onRefineDraft)
        }
    }

    state.manual?.let { session ->
        ModalBottomSheet(onDismissRequest = onCloseManual) {
            ManualSheet(session, onCalculateManual, onCloseManual)
        }
    }

    if (showGoals) {
        GoalsDialog(
            current = state.goals,
            onDismiss = { showGoals = false },
            onSave = { onSaveGoals(it); showGoals = false },
        )
    }
}

@Composable
private fun Header(
    date: LocalDate,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToday: () -> Unit,
    onSettings: () -> Unit,
) {
    val today = LocalDate.now()
    val title = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault()))
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous day") }
        Column(
            Modifier
                .weight(1f)
                .clickable(onClick = onToday),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onNext, enabled = date.isBefore(today)) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next day")
        }
        IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Daily goals") }
    }
}

@Composable
private fun ModelBanner(model: ModelState?) {
    val (text, isError) = when (model) {
        null -> "Checking Gemini Nano…" to false
        is ModelState.Downloading -> "Downloading Gemini Nano… ${model.bytes / 1_000_000} MB" to false
        is ModelState.Unavailable -> model.reason to true
        ModelState.Ready -> return
    }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
            else MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            if (!isError) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            }
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
internal fun CalorieHero(consumed: Int, goal: Int) {
    val over = consumed > goal
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            CalorieRing(consumed, goal, Modifier.size(168.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.padding(start = 12.dp)) {
                HeroStat("Eaten", "$consumed kcal")
                HeroStat("Budget", "$goal kcal")
                HeroStat(
                    if (over) "Over by" else "Remaining",
                    "${abs(goal - consumed)} kcal",
                    highlight = over,
                )
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, highlight: Boolean = false) {
    Column {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
        )
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
private fun CalorieRing(consumed: Int, goal: Int, modifier: Modifier = Modifier) {
    val fraction = if (goal > 0) (consumed / goal.toFloat()).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(fraction, label = "ring")
    val over = consumed > goal
    val track = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
    val arc = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val remaining = goal - consumed

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 16.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(track, 0f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (animated > 0f) {
                drawArc(arc, -90f, 360f * animated, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "${abs(remaining)}",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                if (over) "kcal over" else "kcal left",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
internal fun MacroTile(name: String, value: Int, goal: Int, color: Color, modifier: Modifier = Modifier) {
    val fraction = if (goal > 0) (value / goal.toFloat()).coerceIn(0f, 1f) else 0f
    val animated by animateFloatAsState(fraction, label = "macro")
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(color)
                )
                Spacer(Modifier.width(6.dp))
                Text(name, style = MaterialTheme.typography.labelLarge)
            }
            Text("$value g", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            LinearProgressIndicator(
                progress = { animated },
                color = color,
                trackColor = color.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            Text(
                "of $goal g",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun EmptyMeals() {
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text("No meals logged yet", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                "Tap “Scan meal” and snap your plate to log calories and macros.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
internal fun MealRow(meal: MealEntry, onDelete: () -> Unit) {
    val timeFmt = remember { SimpleDateFormat("h:mm a", Locale.getDefault()) }
    Card(
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MealThumb(meal.photoPath)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    meal.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "${timeFmt.format(Date(meal.timeMillis))} · C ${meal.carbsG}  P ${meal.proteinG}  F ${meal.fatG} g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ConfidenceChip(meal.confidence)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${meal.calories}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, "Delete meal", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MealThumb(path: String?) {
    val bitmap = remember(path) { path?.let { BitmapFactory.decodeFile(it)?.asImageBitmap() } }
    Box(
        Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text("🍽", fontSize = 22.sp)
        }
    }
}

@Composable
private fun ConfidenceChip(confidence: Int) {
    val color = confidenceColor(confidence)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            "$confidence% · ${confidenceLabel(confidence)} confidence",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun confidenceColor(c: Int) = when {
    c >= 75 -> ConfHigh
    c >= 50 -> ConfMedium
    else -> ConfLow
}

private fun confidenceLabel(c: Int) = when {
    c >= 75 -> "high"
    c >= 50 -> "medium"
    else -> "low"
}

@Composable
private fun AnalyzingDialog() {
    Dialog(onDismissRequest = {}) {
        Card(shape = MaterialTheme.shapes.large) {
            Row(
                Modifier.padding(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
                Column {
                    Text("Analysing your meal…", fontWeight = FontWeight.SemiBold)
                    Text(
                        "Gemini Nano is running on-device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftSheet(
    draft: Draft,
    date: LocalDate,
    onName: (String) -> Unit,
    onPortion: (Float) -> Unit,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    onRefine: () -> Unit,
) {
    val r = draft.result
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        draft.photo?.let { photo ->
            Image(
                photo.asImageBitmap(), "Dish photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(MaterialTheme.shapes.medium),
            )
        }

        OutlinedTextField(
            value = draft.name,
            onValueChange = onName,
            label = { Text("Dish name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        if (r.servingDescription.isNotBlank()) {
            Text(
                "Detected portion: ${r.servingDescription}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0.5f to "½×", 1f to "1×", 1.5f to "1½×", 2f to "2×").forEach { (p, label) ->
                FilterChip(selected = draft.portion == p, onClick = { onPortion(p) }, label = { Text(label) })
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("${draft.calories}", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold)
                Text("kcal", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            SheetMacro("Carbs", draft.carbsG, CarbsColor)
            SheetMacro("Protein", draft.proteinG, ProteinColor)
            SheetMacro("Fat", draft.fatG, FatColor)
        }

        val cc = confidenceColor(r.confidence)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Confidence", fontWeight = FontWeight.SemiBold)
                Text("${r.confidence}% · ${confidenceLabel(r.confidence)}", color = cc, fontWeight = FontWeight.SemiBold)
            }
            LinearProgressIndicator(
                progress = { r.confidence / 100f },
                color = cc,
                trackColor = cc.copy(alpha = 0.18f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
            )
            Text(
                "Model self-estimate ${r.modelConfidence}% · macro/calorie consistency ${r.consistency}%." +
                    if (r.notes.isNotBlank()) " ${r.notes}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (draft.items.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Breakdown", fontWeight = FontWeight.SemiBold)
                draft.items.forEach { item ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            item.text.ifBlank { "${item.grams} g ${item.name}" },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${(item.calories * draft.portion).roundToInt()} kcal · ${item.source}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            // Photo-based estimate: offer an exact alternative, nudged harder when confidence is low.
            val low = r.confidence < 60
            if (low) {
                Text(
                    "Low confidence — the portion or dish may be off. Enter what you actually ate for an exact result.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ConfLow,
                )
            }
            if (low) {
                Button(onClick = onRefine, modifier = Modifier.fillMaxWidth()) { Text("Enter quantities (e.g. 100g rice)") }
            } else {
                OutlinedButton(onClick = onRefine, modifier = Modifier.fillMaxWidth()) { Text("Correct with quantities") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onDiscard, modifier = Modifier.height(52.dp)) { Text("Discard") }
            Button(onClick = onSave, modifier = Modifier
                .weight(1f)
                .height(52.dp)) {
                Text(if (date == LocalDate.now()) "Add to today" else "Add to ${date.format(DateTimeFormatter.ofPattern("d MMM"))}")
            }
        }
    }
}

// =================================================================================================
// Manual quantities sheet
// =================================================================================================

@Composable
private fun ManualSheet(session: ManualSession, onCalculate: (String) -> Unit, onCancel: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val parsed = remember(text) { QuantityParser.parse(text) }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 20.dp)
            .imePadding()
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("What did you eat?", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "List each food with its weight, separated by commas. Common foods use a built-in nutrition table " +
                "(high confidence); anything else is estimated by Gemini Nano.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Foods and quantities") },
            placeholder = { Text("100g rice, 150g paneer, 2 roti") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )

        if (parsed.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                parsed.forEach { p ->
                    Text(
                        "• ${p.describe()}" +
                            if (FoodDb.lookup(p.name) == null) "  (AI estimate)" else "",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        session.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onCancel, modifier = Modifier.height(52.dp)) { Text("Cancel") }
            Button(
                onClick = { onCalculate(text) },
                enabled = parsed.isNotEmpty(),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp),
            ) { Text("Calculate") }
        }
    }
}

@Composable
private fun SheetMacro(name: String, grams: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$grams g", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(Modifier.width(5.dp))
            Text(name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

// =================================================================================================
// Goals dialog
// =================================================================================================

@Composable
private fun GoalsDialog(current: Goals, onDismiss: () -> Unit, onSave: (Goals) -> Unit) {
    var cal by remember { mutableStateOf(current.calories.toString()) }
    var carbs by remember { mutableStateOf(current.carbs.toString()) }
    var protein by remember { mutableStateOf(current.protein.toString()) }
    var fat by remember { mutableStateOf(current.fat.toString()) }

    fun parsed(s: String) = s.toIntOrNull()?.takeIf { it >= 0 }
    val valid = (parsed(cal) ?: 0) > 0 && parsed(carbs) != null && parsed(protein) != null && parsed(fat) != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Daily goals", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GoalField("Calorie budget (kcal)", cal) { cal = it }
                GoalField("Carbs (g)", carbs) { carbs = it }
                GoalField("Protein (g)", protein) { protein = it }
                GoalField("Fat (g)", fat) { fat = it }
                TextButton(onClick = {
                    parsed(cal)?.takeIf { it > 0 }?.let { c ->
                        val g = Goals.balanced(c)
                        carbs = g.carbs.toString(); protein = g.protein.toString(); fat = g.fat.toString()
                    }
                }) { Text("Auto-balance macros (50 / 20 / 30)") }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                onSave(Goals(parsed(cal)!!, parsed(carbs)!!, parsed(protein)!!, parsed(fat)!!))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun GoalField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.filter(Char::isDigit).take(5)) },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
        modifier = Modifier.fillMaxWidth(),
    )
}
