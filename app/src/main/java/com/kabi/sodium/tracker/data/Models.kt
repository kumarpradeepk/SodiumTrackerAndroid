package com.kabi.sodium.tracker.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

enum class Meal(val label: String) {
    BREAKFAST("Breakfast"), LUNCH("Lunch"), DINNER("Dinner"), SNACKS("Snacks");

    companion object {
        fun auto(hour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): Meal = when {
            hour < 11 -> BREAKFAST
            hour < 15 -> LUNCH
            hour < 21 -> DINNER
            else -> SNACKS
        }
    }
}

enum class GoalChoice { AHA, FDA, CUSTOM }
enum class SodiumInputUnit { SODIUM_MILLIGRAMS, SALT_GRAMS }
enum class FoodCategory { BREAKFAST, MEAL, SNACK, PANTRY, DRINK, FRESH, CUSTOM }
enum class PinchTab { TODAY, TRENDS, AWARDS, SETTINGS }
enum class TrendsMode { WEEK, MONTH }
enum class PlusPlan { YEARLY, WEEKLY }
enum class PalettePick { SALTY, OCEAN, SAGE, IRIS }

data class FoodItem(
    val id: String,
    val name: String,
    val serving: String,
    val mg: Int,
    val category: FoodCategory,
    val calories: Int? = null,
)

data class CustomFood(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val serving: String,
    val mg: Int,
    val calories: Int? = null,
    val carbs: Int? = null,
    val protein: Int? = null,
    val fat: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
) {
    fun asFoodItem() = FoodItem(id, name, serving, mg, FoodCategory.CUSTOM, calories)
}

data class LogEntry(
    val id: String = UUID.randomUUID().toString(),
    val foodId: String? = null,
    val adhocName: String? = null,
    val adhocMg: Int? = null,
    val adhocServing: String? = null,
    val servings: Double = 1.0,
    val meal: Meal,
    val loggedAt: Long = System.currentTimeMillis(),
)

data class ResolvedEntry(
    val entry: LogEntry,
    val name: String,
    val serving: String,
    val baseMg: Int,
    val category: FoodCategory,
) {
    val totalMg: Int get() = (baseMg * entry.servings).roundToInt()
}

enum class Mood {
    FRESH, OK, WARY, OVER;

    val line: String
        get() = when (this) {
            FRESH -> "Fresh page — plenty of room today."
            OK -> "Nice pace. Steady shakes."
            WARY -> "Careful — the shaker is getting warm."
            OVER -> "Over budget. Tomorrow is a clean slate — I kept notes."
        }

    companion object {
        fun fromPercent(percent: Double): Mood = when {
            percent < 40 -> FRESH
            percent < 78 -> OK
            percent < 100 -> WARY
            else -> OVER
        }

        fun pastLine(empty: Boolean, over: Boolean): String = when {
            empty -> "A quiet page in the log book."
            over -> "That day ran salty — all data, no judgment."
            else -> "A good day on the books."
        }
    }
}

enum class PremiumFeature {
    MONTH_TRENDS,
    HISTORY_CALENDAR,
    CSV_EXPORT,
    REMOTE_FOOD_LOGGING,
    BARCODE_SCANNER,
    UNLIMITED_CUSTOM_FOODS,
    WIDGETS,
}

object PremiumAccessPolicy {
    const val FREE_CUSTOM_FOOD_LIMIT = 1

    fun allowsLog(isPremium: Boolean, alreadyLogged: Boolean) = isPremium || !alreadyLogged

    fun allows(feature: PremiumFeature, isPremium: Boolean, customFoodCount: Int = 0): Boolean {
        if (isPremium) return true
        return when (feature) {
            PremiumFeature.MONTH_TRENDS,
            PremiumFeature.HISTORY_CALENDAR,
            PremiumFeature.CSV_EXPORT,
            PremiumFeature.REMOTE_FOOD_LOGGING,
            PremiumFeature.BARCODE_SCANNER,
            PremiumFeature.WIDGETS -> false
            PremiumFeature.UNLIMITED_CUSTOM_FOODS -> customFoodCount < FREE_CUSTOM_FOOD_LIMIT
        }
    }
}

object SodiumConverter {
    const val SODIUM_MILLIGRAMS_PER_SALT_GRAM = 393.4

    fun sodiumMilligrams(text: String, unit: SodiumInputUnit): Int? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        if (!value.isFinite() || value <= 0) return null
        val milligrams = when (unit) {
            SodiumInputUnit.SODIUM_MILLIGRAMS -> value
            SodiumInputUnit.SALT_GRAMS -> value * SODIUM_MILLIGRAMS_PER_SALT_GRAM
        }
        return if (milligrams > Int.MAX_VALUE) null else milligrams.roundToInt()
    }

    fun saltGrams(milligrams: Int): Double = milligrams / SODIUM_MILLIGRAMS_PER_SALT_GRAM
}

data class WeekStats(
    val dayTotals: List<Int>,
    val dayDates: List<Long>,
    val average: Double,
    val loggedDayCount: Int,
    val underCount: Int,
    val lightestDate: Long?,
)

data class BadgeState(
    val id: String,
    val name: String,
    val detail: String,
    val iconText: String,
    val earnedDate: Long?,
    val progressNote: String?,
)

object FoodCatalog {
    val items = listOf(
        FoodItem("yog", "Greek yogurt", "¾ cup", 65, FoodCategory.BREAKFAST),
        FoodItem("sour", "Sourdough toast", "1 slice", 220, FoodCategory.BREAKFAST),
        FoodItem("bagel", "Plain bagel", "1 whole", 430, FoodCategory.BREAKFAST),
        FoodItem("bac", "Bacon", "2 slices", 376, FoodCategory.BREAKFAST),
        FoodItem("egg", "Eggs", "2 large", 142, FoodCategory.BREAKFAST),
        FoodItem("oat", "Instant oatmeal", "1 packet", 260, FoodCategory.BREAKFAST),
        FoodItem("cot", "Cottage cheese", "½ cup", 350, FoodCategory.BREAKFAST),
        FoodItem("wrap", "Chicken salad wrap", "1 wrap", 610, FoodCategory.MEAL),
        FoodItem("ram", "Instant ramen", "1 pack", 1560, FoodCategory.MEAL),
        FoodItem("piz", "Pepperoni pizza", "1 slice", 683, FoodCategory.MEAL),
        FoodItem("soup", "Canned chicken soup", "1 cup", 870, FoodCategory.MEAL),
        FoodItem("burg", "Cheeseburger", "1 burger", 1050, FoodCategory.MEAL),
        FoodItem("burr", "Burrito bowl", "1 bowl", 1350, FoodCategory.MEAL),
        FoodItem("sushi", "Sushi with soy", "6 pieces", 920, FoodCategory.MEAL),
        FoodItem("caes", "Caesar salad", "1 bowl", 470, FoodCategory.MEAL),
        FoodItem("miso", "Miso soup", "1 cup", 630, FoodCategory.MEAL),
        FoodItem("del", "Deli turkey", "2 oz", 440, FoodCategory.MEAL),
        FoodItem("chick", "Grilled chicken", "4 oz", 74, FoodCategory.MEAL),
        FoodItem("fries", "French fries", "medium", 260, FoodCategory.MEAL),
        FoodItem("pick", "Dill pickle", "1 spear", 283, FoodCategory.SNACK),
        FoodItem("alm", "Salted almonds", "28 g", 96, FoodCategory.SNACK),
        FoodItem("chip", "Potato chips", "28 g", 148, FoodCategory.SNACK),
        FoodItem("pret", "Pretzels", "28 g", 352, FoodCategory.SNACK),
        FoodItem("ched", "Cheddar", "1 oz", 180, FoodCategory.SNACK),
        FoodItem("eda", "Salted edamame", "1 cup", 220, FoodCategory.SNACK),
        FoodItem("soy", "Soy sauce", "1 tbsp", 879, FoodCategory.PANTRY),
        FoodItem("ket", "Ketchup", "1 tbsp", 160, FoodCategory.PANTRY),
        FoodItem("ranch", "Ranch dressing", "2 tbsp", 260, FoodCategory.PANTRY),
        FoodItem("milk", "2% milk", "1 cup", 105, FoodCategory.DRINK),
        FoodItem("tea", "Unsweet iced tea", "16 oz", 15, FoodCategory.DRINK),
        FoodItem("ban", "Banana", "1 medium", 1, FoodCategory.FRESH),
        FoodItem("appl", "Apple", "1 medium", 2, FoodCategory.FRESH),
    )

    val usualSuspects = listOf("wrap", "ram", "pick", "yog")
    fun builtIn(id: String): FoodItem? = items.firstOrNull { it.id == id }
}

object PinchFormat {
    private val number = java.text.NumberFormat.getIntegerInstance(Locale.getDefault())
    fun mg(value: Int): String = number.format(value)
    fun servings(value: Double): String = if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)
    fun dayKey(time: Long): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(time))
    fun dayTitle(time: Long): String {
        val today = startOfDay(System.currentTimeMillis())
        return when (dayDifference(time, today)) {
            0 -> "Today"
            -1 -> "Yesterday"
            else -> SimpleDateFormat("EEEE", Locale.getDefault()).format(Date(time))
        }
    }
    fun kicker(time: Long): String = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(time)).uppercase(Locale.getDefault())
    fun shortDate(time: Long): String = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(time))
    fun longDate(time: Long): String = SimpleDateFormat("MMMM d, yyyy", Locale.getDefault()).format(Date(time))
    fun weekday(time: Long): String = SimpleDateFormat("EEE", Locale.getDefault()).format(Date(time))

    fun startOfDay(time: Long): Long = Calendar.getInstance().apply {
        timeInMillis = time
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    fun day(offset: Int, from: Long = System.currentTimeMillis()): Long = Calendar.getInstance().apply {
        timeInMillis = startOfDay(from)
        add(Calendar.DAY_OF_YEAR, offset)
    }.timeInMillis

    fun dayDifference(a: Long, b: Long): Int {
        val calA = Calendar.getInstance().apply { timeInMillis = startOfDay(a) }
        val calB = Calendar.getInstance().apply { timeInMillis = startOfDay(b) }
        var diff = 0
        while (calA.before(calB)) { calA.add(Calendar.DAY_OF_YEAR, 1); diff-- }
        while (calA.after(calB)) { calA.add(Calendar.DAY_OF_YEAR, -1); diff++ }
        return diff
    }
}

fun toastLine(mg: Int): String = when {
    mg >= 700 -> "Whew — a salty one. Pace the rest."
    mg >= 300 -> "Noted. Keeping count together."
    else -> "Light touch. Nice pick."
}
