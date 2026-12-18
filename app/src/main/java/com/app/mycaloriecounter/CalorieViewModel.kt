package com.app.mycaloriecounter

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToInt

/** A freshly analysed photo waiting for the user to confirm before it is logged. */
data class ItemLine(
    val name: String,
    val grams: Int,
    val calories: Int,
    val source: String,
    val confidence: Int,
    /** Human-readable quantity, e.g. "4 × egg (≈ 200 g)". */
    val text: String = "",
)

/** Manual "100g rice, 150g paneer" entry in progress. [photo] is kept when refining a scanned dish. */
data class ManualSession(
    val photo: Bitmap? = null,
    val hint: String = "",
    val error: String? = null,
)

data class Draft(
    val photo: Bitmap?,
    val result: NutritionResult,
    val name: String,
    val portion: Float = 1f,
    val items: List<ItemLine> = emptyList(),
) {
    val calories get() = (result.calories * portion).roundToInt()
    val carbsG get() = (result.carbsG * portion).roundToInt()
    val proteinG get() = (result.proteinG * portion).roundToInt()
    val fatG get() = (result.fatG * portion).roundToInt()
}

data class Totals(val calories: Int = 0, val carbs: Int = 0, val protein: Int = 0, val fat: Int = 0)

data class UiState(
    val date: LocalDate = LocalDate.now(),
    val goals: Goals = Goals(),
    val meals: List<MealEntry> = emptyList(),
    val model: ModelState? = null,
    val analyzing: Boolean = false,
    val draft: Draft? = null,
    val manual: ManualSession? = null,
    val profile: Profile = Profile(),
    val error: String? = null,
) {
    /** Totals for every logged day, keyed by yyyy-MM-dd. Used by the calendar. */
    fun dailyTotals(): Map<String, Totals> =
        meals.groupBy { it.date }.mapValues { (_, d) ->
            Totals(d.sumOf { it.calories }, d.sumOf { it.carbsG }, d.sumOf { it.proteinG }, d.sumOf { it.fatG })
        }

    val dayMeals: List<MealEntry>
        get() = meals.filter { it.date == date.toString() }.sortedBy { it.timeMillis }

    val totals: Totals
        get() = dayMeals.let { d ->
            Totals(d.sumOf { it.calories }, d.sumOf { it.carbsG }, d.sumOf { it.proteinG }, d.sumOf { it.fatG })
        }
}

class CalorieViewModel(app: Application) : AndroidViewModel(app) {
    private val analyzer = NutritionAnalyzer()
    private val store = MealStore(app)
    private val _state = MutableStateFlow(
        UiState(goals = store.loadGoals(), meals = store.loadMeals(), profile = store.loadProfile())
    )
    val state: StateFlow<UiState> = _state

    init {
        viewModelScope.launch {
            analyzer.prepare { s -> _state.update { it.copy(model = s) } }
        }
    }

    // ---- Day navigation -------------------------------------------------------------------

    fun previousDay() = _state.update { it.copy(date = it.date.minusDays(1)) }

    fun nextDay() = _state.update {
        if (it.date.isBefore(LocalDate.now())) it.copy(date = it.date.plusDays(1)) else it
    }

    fun goToToday() = _state.update { it.copy(date = LocalDate.now()) }

    fun selectDate(date: LocalDate) = _state.update {
        if (date.isAfter(LocalDate.now())) it else it.copy(date = date)
    }

    fun shiftWeek(weeks: Int) = _state.update {
        val d = it.date.plusWeeks(weeks.toLong())
        it.copy(date = if (d.isAfter(LocalDate.now())) LocalDate.now() else d)
    }

    // ---- Profile --------------------------------------------------------------------------

    /** Saves the profile; with [applyGoals] the recommended calories and macros become the daily goals. */
    fun saveProfile(profile: Profile, applyGoals: Boolean) {
        store.saveProfile(profile)
        if (applyGoals) store.saveGoals(profile.suggestedGoals())
        _state.update {
            it.copy(profile = profile, goals = if (applyGoals) profile.suggestedGoals() else it.goals)
        }
    }

    // ---- Goals ----------------------------------------------------------------------------

    fun saveGoals(goals: Goals) {
        store.saveGoals(goals)
        _state.update { it.copy(goals = goals) }
    }

    // ---- Scan flow ------------------------------------------------------------------------

    fun onPhoto(uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(analyzing = true, draft = null, error = null) }
            try {
                val bmp = withContext(Dispatchers.IO) { loadScaled(getApplication(), uri) }
                val result = analyzer.analyze(bmp)
                if (result.calories <= 0) {
                    _state.update {
                        it.copy(analyzing = false, error = "That doesn't look like food. Try another photo.")
                    }
                } else {
                    _state.update {
                        it.copy(analyzing = false, draft = Draft(bmp, result, result.dishName))
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(analyzing = false, error = e.message ?: "Something went wrong analysing the photo.")
                }
            }
        }
    }

    fun setDraftName(name: String) = _state.update { s -> s.copy(draft = s.draft?.copy(name = name)) }

    fun setDraftPortion(p: Float) = _state.update { s -> s.copy(draft = s.draft?.copy(portion = p)) }

    fun discardDraft() = _state.update { it.copy(draft = null) }

    // ---- Manual quantities ----------------------------------------------------------------

    fun openManual() = _state.update { it.copy(manual = ManualSession()) }

    /** From a low-confidence photo result: keep the photo and let the user type the real quantities. */
    fun refineDraft() = _state.update { s ->
        val d = s.draft
        s.copy(draft = null, manual = ManualSession(photo = d?.photo, hint = d?.name.orEmpty()))
    }

    fun closeManual() = _state.update { it.copy(manual = null) }

    fun calculateManual(text: String) {
        val session = _state.value.manual ?: return
        val parsed = QuantityParser.parse(text)
        if (parsed.isEmpty()) {
            setManualError("Type quantities like “100g rice, 150g paneer, 2 roti”.")
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(analyzing = true, manual = it.manual?.copy(error = null)) }

            data class Row(val item: ParsedItem, val per: Per100, val conf: Int, val source: String)

            val rows = mutableListOf<Row>()
            val failed = mutableListOf<String>()
            for (p in parsed) {
                val known = FoodDb.lookup(p.name)
                if (known != null) {
                    rows += Row(p, known, 95, "Food table")
                    continue
                }
                try {
                    val est = analyzer.estimatePer100g(p.name)
                    rows += Row(p, est.per100, est.confidence, "AI estimate")
                } catch (e: Exception) {
                    failed += p.name
                }
            }
            if (failed.isNotEmpty()) {
                _state.update {
                    it.copy(
                        analyzing = false,
                        manual = it.manual?.copy(
                            error = "Couldn't find nutrition for: ${failed.joinToString()}. Try a simpler name like “rice” or “dal”.",
                        ),
                    )
                }
                return@launch
            }

            val lines = rows.map { r ->
                val k = r.item.grams / 100.0
                ItemLine(r.item.name, r.item.grams.roundToInt(), (r.per.kcal * k).roundToInt(), r.source, r.conf, r.item.describe())
            }
            val kcal = rows.sumOf { it.per.kcal * it.item.grams / 100.0 }
            val carbs = rows.sumOf { it.per.carbs * it.item.grams / 100.0 }
            val protein = rows.sumOf { it.per.protein * it.item.grams / 100.0 }
            val fat = rows.sumOf { it.per.fat * it.item.grams / 100.0 }
            val confidence = if (kcal > 0) rows.sumOf { it.conf * (it.per.kcal * it.item.grams / 100.0) } / kcal
            else rows.map { it.conf }.average()

            val serving = lines.joinToString(", ") { it.text.ifBlank { "${it.grams} g ${it.name}" } }
            val name = session.hint.ifBlank {
                lines.joinToString(" + ") { it.name.replaceFirstChar { c -> c.uppercase() } }.take(60)
            }
            val result = NutritionResult(
                dishName = name,
                servingDescription = serving,
                calories = kcal.roundToInt(),
                carbsG = carbs.roundToInt(),
                proteinG = protein.roundToInt(),
                fatG = fat.roundToInt(),
                confidence = confidence.roundToInt(),
                modelConfidence = confidence.roundToInt(),
                consistency = 100,
                notes = "Calculated from the quantities you entered.",
            )
            _state.update {
                it.copy(analyzing = false, manual = null, draft = Draft(session.photo, result, name, 1f, lines))
            }
        }
    }

    private fun setManualError(msg: String) =
        _state.update { it.copy(manual = it.manual?.copy(error = msg)) }

    fun saveDraft() {
        val s = _state.value
        val d = s.draft ?: return
        viewModelScope.launch {
            val id = UUID.randomUUID().toString()
            val path = d.photo?.let { photo -> withContext(Dispatchers.IO) { store.savePhoto(id, photo) } }
            val entry = MealEntry(
                id = id,
                date = s.date.toString(),
                timeMillis = System.currentTimeMillis(),
                name = d.name.ifBlank { d.result.dishName },
                serving = d.result.servingDescription,
                calories = d.calories,
                carbsG = d.carbsG,
                proteinG = d.proteinG,
                fatG = d.fatG,
                confidence = d.result.confidence,
                photoPath = path,
            )
            val updated = _state.value.meals + entry
            withContext(Dispatchers.IO) { store.saveMeals(updated) }
            _state.update { it.copy(meals = updated, draft = null) }
        }
    }

    fun deleteMeal(meal: MealEntry) {
        val updated = _state.value.meals.filterNot { it.id == meal.id }
        store.saveMeals(updated)
        store.deletePhoto(meal.photoPath)
        _state.update { it.copy(meals = updated) }
    }

    fun clearError() = _state.update { it.copy(error = null) }

    private fun loadScaled(ctx: Context, uri: Uri, maxSide: Int = 1024): Bitmap {
        return if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(ctx.contentResolver, uri)) { dec, info, _ ->
                dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val scale = maxSide.toFloat() / maxOf(info.size.width, info.size.height)
                if (scale < 1f) dec.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
        } else {
            ctx.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }!!
        }
    }
}
