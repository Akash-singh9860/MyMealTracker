package com.app.mycaloriecounter

import android.content.Context
import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToInt

data class Goals(
    val calories: Int = 2000,
    val carbs: Int = 250,
    val protein: Int = 100,
    val fat: Int = 67,
) {
    companion object {
        /** 50% carbs / 20% protein / 30% fat split of a calorie budget. */
        fun balanced(calories: Int) = Goals(
            calories = calories,
            carbs = (calories * 0.5 / 4).roundToInt(),
            protein = (calories * 0.2 / 4).roundToInt(),
            fat = (calories * 0.3 / 9).roundToInt(),
        )
    }
}

data class MealEntry(
    val id: String,
    val date: String, // yyyy-MM-dd
    val timeMillis: Long,
    val name: String,
    val serving: String,
    val calories: Int,
    val carbsG: Int,
    val proteinG: Int,
    val fatG: Int,
    val confidence: Int,
    val photoPath: String?,
)

/** Small on-device store: goals and meal log in SharedPreferences, photos in app-private files. */
class MealStore(private val context: Context) {
    private val prefs = context.getSharedPreferences("calorie_tracker", Context.MODE_PRIVATE)

    fun loadGoals(): Goals {
        val d = Goals()
        return Goals(
            calories = prefs.getInt("g_cal", d.calories),
            carbs = prefs.getInt("g_carbs", d.carbs),
            protein = prefs.getInt("g_protein", d.protein),
            fat = prefs.getInt("g_fat", d.fat),
        )
    }

    fun saveGoals(g: Goals) {
        prefs.edit()
            .putInt("g_cal", g.calories).putInt("g_carbs", g.carbs)
            .putInt("g_protein", g.protein).putInt("g_fat", g.fat)
            .apply()
    }

    fun loadProfile(): Profile {
        val d = Profile()
        return Profile(
            name = prefs.getString("p_name", d.name) ?: d.name,
            sex = runCatching { Sex.valueOf(prefs.getString("p_sex", null) ?: "") }.getOrDefault(d.sex),
            age = prefs.getInt("p_age", d.age),
            heightCm = prefs.getInt("p_height", d.heightCm),
            weightKg = prefs.getFloat("p_weight", d.weightKg.toFloat()).toDouble(),
            activity = runCatching { Activity.valueOf(prefs.getString("p_activity", null) ?: "") }.getOrDefault(d.activity),
            goal = runCatching { Goal.valueOf(prefs.getString("p_goal", null) ?: "") }.getOrDefault(d.goal),
        )
    }

    fun saveProfile(p: Profile) {
        prefs.edit()
            .putString("p_name", p.name).putString("p_sex", p.sex.name)
            .putInt("p_age", p.age).putInt("p_height", p.heightCm)
            .putFloat("p_weight", p.weightKg.toFloat())
            .putString("p_activity", p.activity.name).putString("p_goal", p.goal.name)
            .apply()
    }

    fun loadMeals(): List<MealEntry> {
        val raw = prefs.getString("meals", null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                MealEntry(
                    id = o.getString("id"),
                    date = o.getString("date"),
                    timeMillis = o.getLong("time"),
                    name = o.getString("name"),
                    serving = o.optString("serving", ""),
                    calories = o.getInt("cal"),
                    carbsG = o.getInt("carbs"),
                    proteinG = o.getInt("protein"),
                    fatG = o.getInt("fat"),
                    confidence = o.optInt("conf", 0),
                    photoPath = if (o.has("photo")) o.getString("photo") else null,
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveMeals(meals: List<MealEntry>) {
        val arr = JSONArray()
        meals.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id); put("date", m.date); put("time", m.timeMillis)
                put("name", m.name); put("serving", m.serving)
                put("cal", m.calories); put("carbs", m.carbsG)
                put("protein", m.proteinG); put("fat", m.fatG)
                put("conf", m.confidence)
                m.photoPath?.let { put("photo", it) }
            })
        }
        prefs.edit().putString("meals", arr.toString()).apply()
    }

    /** Saves a small thumbnail and returns its absolute path. */
    fun savePhoto(id: String, bitmap: Bitmap, maxSide: Int = 480): String {
        val scale = maxSide.toFloat() / maxOf(bitmap.width, bitmap.height)
        val small = if (scale < 1f)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt(), (bitmap.height * scale).toInt(), true)
        else bitmap
        val dir = File(context.filesDir, "meals").apply { mkdirs() }
        val file = File(dir, "$id.jpg")
        file.outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        return file.absolutePath
    }

    fun deletePhoto(path: String?) {
        path?.let { runCatching { File(it).delete() } }
    }
}
