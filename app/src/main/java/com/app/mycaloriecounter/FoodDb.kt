package com.app.mycaloriecounter

/** Nutrition per 100 g (or 100 ml) of a food. */
data class Per100(val kcal: Double, val carbs: Double, val protein: Double, val fat: Double)

/** Built-in table of common foods (cooked / ready-to-eat values, approximate). Works fully offline. */
object FoodDb {
    private class Food(val aliases: List<String>, val per100: Per100)

    private fun f(kcal: Double, carbs: Double, protein: Double, fat: Double, vararg aliases: String) =
        Food(aliases.toList(), Per100(kcal, carbs, protein, fat))

    private val foods = listOf(
        // Rice, grains
        f(130.0, 28.0, 2.7, 0.3, "rice", "white rice", "steamed rice", "plain rice", "chawal"),
        f(123.0, 25.6, 2.7, 1.0, "brown rice"),
        f(150.0, 26.0, 3.0, 3.5, "jeera rice"),
        f(163.0, 24.0, 4.0, 5.5, "fried rice"),
        f(170.0, 20.0, 8.0, 6.0, "biryani", "pulao", "pulav"),
        f(120.0, 21.0, 4.4, 1.9, "quinoa"),
        f(71.0, 12.0, 2.5, 1.5, "oats", "porridge", "oatmeal"),
        f(389.0, 66.0, 17.0, 7.0, "dry oats", "rolled oats"),
        f(130.0, 25.0, 2.5, 2.5, "poha"),
        f(120.0, 18.0, 3.0, 4.0, "upma"),
        f(158.0, 31.0, 5.8, 0.9, "pasta", "spaghetti", "macaroni"),
        f(138.0, 25.0, 4.5, 2.0, "noodles", "maggi"),
        // Breads
        f(297.0, 46.0, 9.0, 7.5, "roti", "chapati", "chapatti", "phulka"),
        f(326.0, 45.0, 7.0, 13.0, "paratha"),
        f(290.0, 50.0, 9.0, 5.0, "naan"),
        f(265.0, 49.0, 9.0, 3.2, "bread", "toast"),
        f(250.0, 43.0, 10.0, 4.0, "brown bread"),
        f(130.0, 27.0, 4.0, 0.4, "idli"),
        f(168.0, 29.0, 4.0, 3.7, "dosa"),
        f(190.0, 28.0, 4.0, 7.0, "masala dosa"),
        // Protein
        f(265.0, 1.2, 18.0, 20.8, "paneer", "cottage cheese"),
        f(76.0, 1.9, 8.0, 4.8, "tofu"),
        f(345.0, 33.0, 52.0, 0.5, "soya chunks", "soy chunks", "nutrela"),
        f(165.0, 0.0, 31.0, 3.6, "chicken breast", "grilled chicken"),
        f(150.0, 5.0, 14.0, 8.0, "chicken curry"),
        f(190.0, 0.0, 28.0, 8.0, "chicken"),
        f(200.0, 3.0, 17.0, 14.0, "mutton", "lamb", "mutton curry"),
        f(140.0, 0.0, 24.0, 4.0, "fish"),
        f(99.0, 0.2, 24.0, 0.3, "prawn", "prawns", "shrimp"),
        f(143.0, 0.7, 12.6, 9.5, "egg", "boiled egg"),
        f(52.0, 0.7, 11.0, 0.2, "egg white"),
        f(154.0, 0.6, 11.0, 12.0, "omelette", "omelet", "fried egg"),
        f(400.0, 8.0, 80.0, 6.0, "whey", "protein powder"),
        // Lentils, legumes
        f(116.0, 20.0, 7.0, 1.5, "dal", "daal", "lentil", "lentils"),
        f(130.0, 16.0, 7.0, 5.0, "dal tadka", "dal fry"),
        f(105.0, 19.0, 7.0, 0.4, "moong dal", "moong"),
        f(127.0, 22.8, 8.7, 0.5, "rajma", "kidney beans"),
        f(164.0, 27.0, 8.9, 2.6, "chole", "chana", "chickpeas", "chickpea"),
        f(55.0, 8.0, 3.0, 1.5, "sambar"),
        // Dairy
        f(61.0, 4.8, 3.2, 3.3, "milk"),
        f(58.0, 4.9, 3.1, 3.0, "toned milk"),
        f(61.0, 4.7, 3.5, 3.3, "curd", "yogurt", "yoghurt", "dahi"),
        f(97.0, 4.0, 9.0, 5.0, "greek yogurt", "greek yoghurt"),
        f(40.0, 5.0, 3.3, 0.9, "buttermilk", "chaas", "lassi"),
        f(380.0, 1.5, 24.0, 30.0, "cheese"),
        f(717.0, 0.1, 0.9, 81.0, "butter"),
        f(900.0, 0.0, 0.0, 100.0, "ghee"),
        f(884.0, 0.0, 0.0, 100.0, "oil"),
        // Veg and curries
        f(87.0, 20.0, 1.9, 0.1, "potato", "aloo"),
        f(110.0, 14.0, 2.0, 5.0, "aloo sabzi", "aloo curry"),
        f(312.0, 41.0, 3.4, 15.0, "french fries", "fries"),
        f(86.0, 20.0, 1.6, 0.1, "sweet potato"),
        f(80.0, 8.0, 2.5, 4.5, "sabzi", "sabji", "vegetable curry", "veg curry"),
        f(40.0, 7.0, 2.0, 0.4, "salad", "vegetables", "veggies"),
        f(23.0, 3.6, 2.9, 0.4, "spinach", "palak"),
        f(140.0, 5.0, 7.0, 11.0, "palak paneer"),
        f(150.0, 6.0, 8.0, 11.0, "paneer butter masala", "paneer curry", "matar paneer", "kadai paneer"),
        f(34.0, 7.0, 2.8, 0.4, "broccoli"),
        f(41.0, 10.0, 0.9, 0.2, "carrot"),
        f(15.0, 3.6, 0.7, 0.1, "cucumber"),
        f(18.0, 3.9, 0.9, 0.2, "tomato"),
        f(40.0, 9.0, 1.1, 0.1, "onion"),
        // Fruit
        f(89.0, 23.0, 1.1, 0.3, "banana"),
        f(52.0, 14.0, 0.3, 0.2, "apple"),
        f(60.0, 15.0, 0.8, 0.4, "mango"),
        f(47.0, 12.0, 0.9, 0.1, "orange"),
        f(69.0, 18.0, 0.7, 0.2, "grapes"),
        f(30.0, 8.0, 0.6, 0.2, "watermelon"),
        f(43.0, 11.0, 0.5, 0.3, "papaya"),
        // Nuts, sweets, snacks
        f(579.0, 22.0, 21.0, 50.0, "almond", "almonds"),
        f(567.0, 16.0, 26.0, 49.0, "peanut", "peanuts"),
        f(553.0, 30.0, 18.0, 44.0, "cashew", "cashews"),
        f(588.0, 20.0, 25.0, 50.0, "peanut butter"),
        f(387.0, 100.0, 0.0, 0.0, "sugar"),
        f(304.0, 82.0, 0.3, 0.0, "honey"),
        f(383.0, 98.0, 0.4, 0.1, "jaggery", "gur"),
        f(546.0, 60.0, 5.0, 31.0, "chocolate"),
        f(207.0, 24.0, 3.5, 11.0, "ice cream"),
        f(450.0, 70.0, 6.0, 17.0, "biscuit", "biscuits", "cookie", "cookies"),
        f(350.0, 50.0, 5.0, 15.0, "cake"),
        f(262.0, 24.0, 4.0, 17.0, "samosa"),
        f(330.0, 45.0, 5.0, 15.0, "gulab jamun"),
        f(380.0, 60.0, 3.0, 15.0, "jalebi"),
        f(266.0, 33.0, 11.0, 10.0, "pizza"),
        f(295.0, 24.0, 17.0, 14.0, "burger"),
        f(250.0, 30.0, 10.0, 9.0, "sandwich"),
        // Drinks
        f(30.0, 5.0, 1.0, 1.0, "tea", "chai"),
        f(20.0, 3.0, 1.0, 0.7, "coffee"),
        f(45.0, 10.4, 0.5, 0.1, "juice"),
        f(42.0, 10.6, 0.0, 0.0, "cola", "soda", "soft drink"),
    )

    /** Longest alias contained in [name] wins, so "palak paneer" beats "paneer". */
    fun lookup(name: String): Per100? {
        val n = name.lowercase().trim()
        if (n.isEmpty()) return null
        var best: Food? = null
        var bestLen = 0
        for (food in foods) {
            for (a in food.aliases) {
                if (a.length > bestLen && n.contains(a)) {
                    best = food
                    bestLen = a.length
                }
            }
        }
        return best?.per100
    }

    /** Typical weight of one piece, for entries like "2 roti" or "1 banana". */
    private val pieceGrams = mapOf(
        "phulka" to 30.0, "roti" to 40.0, "chapati" to 40.0, "chapatti" to 40.0, "paratha" to 80.0,
        "naan" to 90.0, "egg" to 50.0, "egg white" to 33.0, "idli" to 40.0, "dosa" to 100.0, "samosa" to 60.0,
        "banana" to 120.0, "apple" to 180.0, "orange" to 130.0, "mango" to 200.0, "bread" to 30.0,
        "toast" to 30.0, "biscuit" to 10.0, "cookie" to 15.0, "gulab jamun" to 40.0, "almond" to 1.2,
        "cashew" to 1.5, "peanut" to 0.8, "slice" to 30.0,
    )

    fun pieceWeight(name: String): Double? {
        val n = name.lowercase()
        return pieceGrams.entries.filter { n.contains(it.key) }.maxByOrNull { it.key.length }?.value
    }
}

data class ParsedItem(val name: String, val grams: Double, val label: String, val pieces: Double? = null) {
    /** "4 × egg (≈ 200 g)" for counted foods, "150 g paneer" otherwise. */
    fun describe(): String {
        val g = Math.round(grams)
        return pieces?.let { "${formatQty(it)} × $name (≈ $g g)" } ?: "$g g $name"
    }

    private fun formatQty(q: Double) = if (q % 1.0 == 0.0) q.toInt().toString() else q.toString()
}

/** Parses text like "100g rice, 150 gm paneer, 2 roti, dal 1 katori". */
object QuantityParser {
    private const val UNITS = "kilograms|kilogram|kg|grams|gram|gms|gm|g|millilitres|ml|litre|l|" +
        "pieces|piece|pcs|pc|cups|cup|katori|katoris|bowls|bowl|tbsp|tsp|glasses|glass"

    private val leading = Regex("""^(\d+(?:[.,]\d+)?)\s*($UNITS)?\b\s*(?:of\s+)?(.+)$""", RegexOption.IGNORE_CASE)
    private val trailing = Regex("""^(.+?)\s*(\d+(?:[.,]\d+)?)\s*($UNITS)?$""", RegexOption.IGNORE_CASE)
    private val splitter = Regex("""[,;\n+&]|\band\b""", RegexOption.IGNORE_CASE)

    fun parse(text: String): List<ParsedItem> =
        text.split(splitter).mapNotNull { parseOne(it.trim()) }

    private fun parseOne(seg: String): ParsedItem? {
        if (seg.isBlank()) return null
        leading.matchEntire(seg)?.let { m ->
            return build(m.groupValues[3], m.groupValues[1], m.groupValues[2])
        }
        trailing.matchEntire(seg)?.let { m ->
            return build(m.groupValues[1], m.groupValues[2], m.groupValues[3])
        }
        return null
    }

    private fun build(rawName: String, rawQty: String, rawUnit: String): ParsedItem? {
        val name = rawName.trim().trim('-', ':', '.').lowercase()
            .replace(Regex("""\b(whole|large|medium|small|fresh|of)\b"""), " ")
            .replace(Regex("""\s+"""), " ").trim()
        val qty = rawQty.replace(',', '.').toDoubleOrNull() ?: return null
        if (name.isBlank() || qty <= 0.0) return null
        val unit = rawUnit.lowercase()
        var pieces: Double? = null
        val grams = when (unit) {
            "kg", "kilogram", "kilograms", "l", "litre" -> qty * 1000
            "g", "gm", "gms", "gram", "grams", "ml", "millilitres" -> qty
            "cup", "cups" -> qty * 200
            "katori", "katoris", "bowl", "bowls" -> qty * 150
            "glass", "glasses" -> qty * 250
            "tbsp" -> qty * 15
            "tsp" -> qty * 5
            "piece", "pieces", "pcs", "pc" -> {
                pieces = qty
                qty * (FoodDb.pieceWeight(name) ?: 50.0)
            }
            else -> {
                // Bare number: a count for piece foods ("4 eggs"), otherwise grams.
                val each = FoodDb.pieceWeight(name)
                if (each != null && qty <= 30) {
                    pieces = qty
                    qty * each
                } else qty
            }
        }
        val label = if (unit.isBlank()) rawQty else "$rawQty $unit"
        return ParsedItem(name, grams, label, pieces)
    }
}
