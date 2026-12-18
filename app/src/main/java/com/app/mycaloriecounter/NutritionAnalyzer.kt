package com.app.mycaloriecounter

import android.graphics.Bitmap
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.ImagePart
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

data class NutritionResult(
    val dishName: String,
    val servingDescription: String,
    val calories: Int,
    val carbsG: Int,
    val proteinG: Int,
    val fatG: Int,
    val confidence: Int,
    val modelConfidence: Int,
    val consistency: Int,
    val notes: String,
)

data class FoodEstimate(val per100: Per100, val confidence: Int)

sealed interface ModelState {
    data object Ready : ModelState
    data class Downloading(val bytes: Long) : ModelState
    data class Unavailable(val reason: String) : ModelState
}

class NutritionAnalyzer {

    private val model = Generation.getClient()
    suspend fun prepare(onProgress: (ModelState) -> Unit): ModelState {
        val state: ModelState = try {
            when (model.checkStatus()) {
                FeatureStatus.AVAILABLE -> ModelState.Ready
                FeatureStatus.UNAVAILABLE -> ModelState.Unavailable(
                    "Gemini Nano is not supported on this device (needs a supported phone with AICore, locked bootloader)."
                )
                else -> {
                    var result: ModelState = ModelState.Ready
                    model.download().collect { s ->
                        when (s) {
                            is DownloadStatus.DownloadProgress ->
                                onProgress(ModelState.Downloading(s.totalBytesDownloaded))
                            is DownloadStatus.DownloadFailed ->
                                result = ModelState.Unavailable("Model download failed: ${s.e.message}")
                            else -> Unit
                        }
                    }
                    result
                }
            }
        } catch (e: Exception) {
            ModelState.Unavailable("Could not reach Gemini Nano: ${e.message}")
        }
        onProgress(state)
        return state
    }

    suspend fun analyze(bitmap: Bitmap): NutritionResult {
        val request = generateContentRequest(ImagePart(bitmap), TextPart(PROMPT)) {
            temperature = 0.2f
            topK = 10
            candidateCount = 1
            maxOutputTokens = 400
        }
        val response = model.generateContent(request)
        val text = response.candidates.firstOrNull()?.text
            ?: error("The model returned no answer.")
        return parse(text)
    }

    /** Text-only fallback for foods missing from [FoodDb]: asks Gemini Nano for per-100 g values. */
    suspend fun estimatePer100g(food: String): FoodEstimate {
        val request = generateContentRequest(TextPart(per100Prompt(food))) {
            temperature = 0.1f
            topK = 10
            candidateCount = 1
            maxOutputTokens = 150
        }
        val text = model.generateContent(request).candidates.firstOrNull()?.text
            ?: error("No answer for \"$food\".")
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        require(start >= 0 && end > start) { "Could not read the estimate for \"$food\"." }
        val o = JSONObject(text.substring(start, end + 1))
        val per = Per100(
            kcal = o.optDouble("calories", 0.0),
            carbs = o.optDouble("carbs_g", 0.0),
            protein = o.optDouble("protein_g", 0.0),
            fat = o.optDouble("fat_g", 0.0),
        )
        require(per.kcal in 1.0..900.0) { "Implausible estimate for \"$food\"." }
        val implied = 4 * per.carbs + 4 * per.protein + 9 * per.fat
        val consistency = (100.0 * (1.0 - abs(implied - per.kcal) / maxOf(implied, per.kcal, 1.0))).coerceIn(0.0, 100.0)
        val selfConf = o.optDouble("confidence", 50.0).coerceIn(0.0, 100.0)
        // Text-only guesses from a small model: never rate them above 75%.
        val conf = (0.6 * selfConf + 0.4 * consistency).coerceAtMost(75.0)
        return FoodEstimate(per, conf.roundToInt())
    }

    private fun per100Prompt(food: String) =
        """Give typical nutrition for 100 g of "$food" as normally eaten (cooked / ready to eat).
Reply with ONLY a JSON object: {"calories": number (kcal), "carbs_g": number, "protein_g": number, "fat_g": number, "confidence": integer 0-100}"""

    private fun parse(raw: String): NutritionResult {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        require(start >= 0 && end > start) { "Could not read the model's answer. Try another photo." }
        val o = JSONObject(raw.substring(start, end + 1))
        val carbs = o.optDouble("carbs_g", 0.0)
        val protein = o.optDouble("protein_g", 0.0)
        val fat = o.optDouble("fat_g", 0.0)
        val calories = o.optDouble("calories", 0.0)
        val selfConf = o.optDouble("confidence", 50.0).coerceIn(0.0, 100.0)
        val implied = 4 * carbs + 4 * protein + 9 * fat
        val consistency = if (calories <= 0.0 || implied <= 0.0) 0.0
        else (100.0 * (1.0 - abs(implied - calories) / maxOf(implied, calories))).coerceIn(0.0, 100.0)
        val blended = 0.7 * selfConf + 0.3 * consistency
        val notRealFood = calories <= 0.0
        return NutritionResult(
            dishName = o.optString("dish_name", "Unknown dish"),
            servingDescription = o.optString("serving", ""),
            calories = calories.roundToInt(),
            carbsG = carbs.roundToInt(),
            proteinG = protein.roundToInt(),
            fatG = fat.roundToInt(),
            confidence = if (notRealFood) 0 else blended.roundToInt(),
            modelConfidence = selfConf.roundToInt(),
            consistency = consistency.roundToInt(),
            notes = o.optString("notes", ""),
        )
    }
    private companion object {
        const val PROMPT = """You are a nutrition expert. Look at the photo of the dish and estimate the nutrition for the whole portion shown.
Reply with ONLY a JSON object, no other text, in exactly this shape:
{"dish_name": string, "serving": string (estimated portion, e.g. "1 plate, ~350 g"), "calories": number (kcal), "carbs_g": number, "protein_g": number, "fat_g": number, "confidence": integer 0-100, "notes": string (one short sentence on what is uncertain)}
"confidence" is how sure you are about the dish identity AND portion size: lower it if the dish is unclear, partly hidden, mixed, or the portion size is hard to judge.
If the photo does not show food, set calories, carbs_g, protein_g and fat_g to 0 and confidence to 0."""
    }
}
