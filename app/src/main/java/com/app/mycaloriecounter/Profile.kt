package com.app.mycaloriecounter

import kotlin.math.roundToInt

enum class Sex(val label: String) { FEMALE("Female"), MALE("Male") }

enum class Activity(val label: String, val desc: String, val factor: Double) {
    SEDENTARY("Sedentary", "Desk job, little exercise", 1.2),
    LIGHT("Lightly active", "Exercise 1–3 days a week", 1.375),
    MODERATE("Moderately active", "Exercise 3–5 days a week", 1.55),
    VERY("Very active", "Hard exercise 6–7 days a week", 1.725),
}

enum class Goal(val label: String, val deltaKcal: Int) {
    LOSE("Lose weight", -500),
    MAINTAIN("Maintain", 0),
    GAIN("Build muscle", 300),
}

data class Profile(
    val name: String = "",
    val sex: Sex = Sex.MALE,
    val age: Int = 30,
    val heightCm: Int = 170,
    val weightKg: Double = 70.0,
    val activity: Activity = Activity.LIGHT,
    val goal: Goal = Goal.MAINTAIN,
) {
    /** Basal metabolic rate, Mifflin–St Jeor equation. */
    val bmr: Int
        get() = (10 * weightKg + 6.25 * heightCm - 5 * age + if (sex == Sex.MALE) 5 else -161).roundToInt()

    /** Total daily energy expenditure (maintenance calories). */
    val maintenance: Int get() = (bmr * activity.factor).roundToInt()

    val bmi: Double
        get() {
            val m = heightCm / 100.0
            return if (m > 0) weightKg / (m * m) else 0.0
        }

    val bmiLabel: String
        get() = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25 -> "Healthy"
            bmi < 30 -> "Overweight"
            else -> "Obese"
        }

    /** Calorie budget and macro split recommended for the chosen goal. */
    fun suggestedGoals(): Goals {
        val kcal = (maintenance + goal.deltaKcal).coerceAtLeast(1200)
        val protein = (weightKg * if (goal == Goal.LOSE) 2.0 else 1.6).roundToInt()
        val fat = (kcal * 0.25 / 9).roundToInt()
        val carbs = ((kcal - protein * 4 - fat * 9) / 4.0).roundToInt().coerceAtLeast(0)
        return Goals(kcal, carbs, protein, fat)
    }
}
