package com.kabi.sodium.tracker.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class PinchRepository(
    context: Context,
    private val preferenceName: String = "pinch",
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(preferenceName, Context.MODE_PRIVATE)

    val entries = mutableStateListOf<LogEntry>()
    val customFoods = mutableStateListOf<CustomFood>()
    val favoriteIds = mutableStateListOf<String>()

    var theme by mutableStateOf(prefs.getString("theme", "light") ?: "light")
        private set
    var palette by mutableStateOf(runCatching {
        PalettePick.valueOf(prefs.getString("palette", PalettePick.SALTY.name)!!)
    }.getOrDefault(PalettePick.SALTY))
        private set
    var goalChoice by mutableStateOf(runCatching {
        GoalChoice.valueOf(prefs.getString("goalChoice", GoalChoice.FDA.name)!!)
    }.getOrDefault(GoalChoice.FDA))
        private set
    var customGoal by mutableStateOf(prefs.getInt("customGoal", 2000))
        private set
    var chatty by mutableStateOf(prefs.getBoolean("chatty", true))
        private set
    var notificationsEnabled by mutableStateOf(prefs.getBoolean("notif", false))
        private set
    var breakfastReminder by mutableStateOf(prefs.getBoolean("mealRemBreakfast", true))
        private set
    var lunchReminder by mutableStateOf(prefs.getBoolean("mealRemLunch", false))
        private set
    var dinnerReminder by mutableStateOf(prefs.getBoolean("mealRemDinner", true))
        private set
    var hasOnboarded by mutableStateOf(prefs.getBoolean("hasOnboarded", false))
        private set
    var onboardingWhy by mutableStateOf(prefs.getString("obWhy", "") ?: "")
        private set
    var onboardingDiet by mutableStateOf(prefs.getString("obDiet", "") ?: "")
        private set
    var lookupCount by mutableStateOf(prefs.getInt("lookupCount", 0))
        private set
    var sleuthEarnedAt by mutableStateOf(prefs.getLong("sleuthEarnedAt", 0L).takeIf { it > 0 })
        private set

    val trackedStart: Long
        get() = prefs.getLong("seedStartDay", 0L).takeIf { it > 0 }
            ?: PinchFormat.startOfDay(System.currentTimeMillis()).also {
                prefs.edit().putLong("seedStartDay", it).apply()
            }

    val userId: String
        get() {
            prefs.getString("userID", null)?.let { return it }
            val alphabet = "23456789ABCDEFGHJKMNPQRSTUVWXYZ"
            val suffix = (1..5).map { alphabet.random() }.joinToString("")
            return "pinch-$suffix".also { prefs.edit().putString("userID", it).apply() }
        }

    val goal: Int
        get() = when (goalChoice) {
            GoalChoice.AHA -> 1500
            GoalChoice.FDA -> 2300
            GoalChoice.CUSTOM -> customGoal
        }

    init {
        loadEntries()
        loadCustomFoods()
        loadFavorites()
        trackedStart
    }

    fun updateTheme(value: String) { theme = value; prefs.edit().putString("theme", value).apply() }
    fun updatePalette(value: PalettePick) { palette = value; prefs.edit().putString("palette", value.name).apply() }
    fun updateGoalChoice(value: GoalChoice) { goalChoice = value; prefs.edit().putString("goalChoice", value.name).apply() }
    fun updateCustomGoal(value: Int) {
        customGoal = value.coerceIn(500, 4000) / 50 * 50
        prefs.edit().putInt("customGoal", customGoal).apply()
    }
    fun updateChatty(value: Boolean) { chatty = value; prefs.edit().putBoolean("chatty", value).apply() }
    fun updateNotificationsEnabled(value: Boolean) { notificationsEnabled = value; prefs.edit().putBoolean("notif", value).apply() }
    fun updateBreakfastReminder(value: Boolean) { breakfastReminder = value; prefs.edit().putBoolean("mealRemBreakfast", value).apply() }
    fun updateLunchReminder(value: Boolean) { lunchReminder = value; prefs.edit().putBoolean("mealRemLunch", value).apply() }
    fun updateDinnerReminder(value: Boolean) { dinnerReminder = value; prefs.edit().putBoolean("mealRemDinner", value).apply() }
    fun updateOnboardingWhy(value: String) {
        onboardingWhy = value
        prefs.edit().putString("obWhy", value).apply()
        updateGoalChoice(if (value == "doctor" || value == "bp") GoalChoice.AHA else GoalChoice.FDA)
    }
    fun updateOnboardingDiet(value: String) { onboardingDiet = value; prefs.edit().putString("obDiet", value).apply() }
    fun finishOnboarding() { hasOnboarded = true; prefs.edit().putBoolean("hasOnboarded", true).apply() }

    fun selectedDay(offset: Int): Long = PinchFormat.day(offset)

    fun resolve(entry: LogEntry): ResolvedEntry {
        entry.adhocName?.let { name ->
            return ResolvedEntry(entry, name, entry.adhocServing ?: "quick log", entry.adhocMg ?: 0, FoodCategory.CUSTOM)
        }
        val food = entry.foodId?.let { id -> FoodCatalog.builtIn(id) ?: customFoods.firstOrNull { it.id == id }?.asFoodItem() }
        return if (food != null) ResolvedEntry(entry, food.name, food.serving, food.mg, food.category)
        else ResolvedEntry(entry, "Unknown", "—", 0, FoodCategory.CUSTOM)
    }

    fun entriesOn(day: Long): List<ResolvedEntry> = entries
        .filter { PinchFormat.dayKey(it.loggedAt) == PinchFormat.dayKey(day) }
        .sortedBy { it.loggedAt }
        .map(::resolve)

    fun totalOn(day: Long): Int = entriesOn(day).sumOf { it.totalMg }

    fun canLog(day: Long, isPremium: Boolean): Boolean {
        if (isPremium) return true
        val key = PinchFormat.dayKey(day)
        return PremiumAccessPolicy.allowsLog(isPremium, entries.any { PinchFormat.dayKey(it.loggedAt) == key })
    }

    fun logFood(food: FoodItem, servings: Double, meal: Meal, day: Long, isPremium: Boolean = false): Boolean {
        if (food.id.startsWith(FatSecretService.ID_PREFIX) &&
            !PremiumAccessPolicy.allows(PremiumFeature.REMOTE_FOOD_LOGGING, isPremium)
        ) return false
        if (!canLog(day, isPremium)) return false
        val stamp = timestampFor(day)
        val entry = if (food.id.startsWith("fs-") && customFoods.none { it.id == food.id }) {
            LogEntry(foodId = food.id, adhocName = food.name, adhocMg = food.mg, adhocServing = food.serving, servings = servings, meal = meal, loggedAt = stamp)
        } else {
            LogEntry(foodId = food.id, servings = servings, meal = meal, loggedAt = stamp)
        }
        entries += entry
        saveEntries()
        return true
    }

    fun quickLog(name: String, mg: Int, meal: Meal, day: Long, pin: Boolean, isPremium: Boolean): Boolean {
        if (pin && !PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, isPremium, customFoods.size)) return false
        if (!canLog(day, isPremium)) return false
        val stamp = timestampFor(day)
        if (pin) {
            val food = CustomFood(name = name.trim(), serving = "1 serving", mg = mg)
            customFoods += food
            favoriteIds += food.id
            entries += LogEntry(foodId = food.id, meal = meal, loggedAt = stamp)
            saveCustomFoods(); saveFavorites()
        } else {
            entries += LogEntry(adhocName = name.trim(), adhocMg = mg, meal = meal, loggedAt = stamp)
        }
        saveEntries()
        return true
    }

    fun createFood(food: CustomFood, isPremium: Boolean): Boolean {
        if (!PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, isPremium, customFoods.size)) return false
        customFoods += food
        saveCustomFoods()
        return true
    }

    fun toggleFavorite(food: FoodItem, isPremium: Boolean): Boolean {
        if (favoriteIds.contains(food.id)) {
            favoriteIds.remove(food.id)
            saveFavorites()
            return true
        }
        if (food.id.startsWith("fs-") && customFoods.none { it.id == food.id }) {
            if (!PremiumAccessPolicy.allows(PremiumFeature.REMOTE_FOOD_LOGGING, isPremium)) return false
            if (!PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, isPremium, customFoods.size)) return false
            customFoods += CustomFood(food.id, food.name, food.serving, food.mg, food.calories)
            saveCustomFoods()
        }
        favoriteIds += food.id
        saveFavorites()
        return true
    }

    fun moveEntry(id: String, meal: Meal) {
        val index = entries.indexOfFirst { it.id == id }
        if (index < 0) return
        entries[index] = entries[index].copy(meal = meal)
        saveEntries()
    }

    fun moveShelfFood(index: Int, offset: Int) {
        val target = index + offset
        if (index !in customFoods.indices || target !in customFoods.indices) return
        customFoods.add(target, customFoods.removeAt(index))
        saveCustomFoods()
    }

    fun removeShelfFood(food: CustomFood) {
        entries.forEachIndexed { index, entry ->
            if (entry.foodId == food.id) {
                entries[index] = entry.copy(foodId = null, adhocName = entry.adhocName ?: food.name,
                    adhocMg = entry.adhocMg ?: food.mg, adhocServing = entry.adhocServing ?: food.serving)
            }
        }
        saveEntries()
        favoriteIds.remove(food.id)
        saveFavorites()
        customFoods.remove(food)
        saveCustomFoods()
    }

    fun saveFavoriteMeal(name: String, ingredients: List<FoodItem>, premium: Boolean): Boolean {
        val meal = CustomFood(name = name.trim(), serving = "1 meal", mg = ingredients.sumOf { it.mg })
        if (!createFood(meal, premium)) return false
        return toggleFavorite(meal.asFoodItem(), premium)
    }

    fun deleteEntry(id: String) {
        entries.removeAll { it.id == id }
        saveEntries()
    }

    fun logAgain(resolved: ResolvedEntry, isPremium: Boolean = false): Boolean {
        if (!canLog(System.currentTimeMillis(), isPremium)) return false
        val cameFromRemoteSearch = resolved.entry.foodId?.startsWith(FatSecretService.ID_PREFIX) == true ||
            resolved.entry.adhocServing != null
        if (cameFromRemoteSearch &&
            !PremiumAccessPolicy.allows(PremiumFeature.REMOTE_FOOD_LOGGING, isPremium)
        ) return false
        entries += resolved.entry.copy(id = UUID.randomUUID().toString(), meal = Meal.auto(), loggedAt = timestampFor(System.currentTimeMillis()))
        saveEntries()
        return true
    }

    fun recordLookup() {
        lookupCount++
        prefs.edit().putInt("lookupCount", lookupCount).apply()
        if (lookupCount >= 25 && sleuthEarnedAt == null) {
            sleuthEarnedAt = System.currentTimeMillis()
            prefs.edit().putLong("sleuthEarnedAt", sleuthEarnedAt!!).apply()
        }
    }

    fun search(query: String): List<FoodItem> {
        val q = query.trim().lowercase(Locale.US)
        if (q.isEmpty()) return emptyList()
        return (customFoods.map { it.asFoodItem() } + FoodCatalog.items)
            .filter { it.name.lowercase(Locale.US).contains(q) }
            .sortedWith(compareByDescending<FoodItem> { it.name.lowercase(Locale.US).startsWith(q) }.thenByDescending { it.mg })
    }

    fun shelfBands(): List<Pair<String, List<FoodItem>>> = listOf(
        "SALT BOMBS: 800 MG AND UP" to FoodCatalog.items.filter { it.mg >= 800 }.sortedByDescending { it.mg },
        "MIDDLE SHELF: 300 TO 799 MG" to FoodCatalog.items.filter { it.mg in 300..799 }.sortedByDescending { it.mg },
        "LIGHT TOUCH: UNDER 300 MG" to FoodCatalog.items.filter { it.mg < 300 }.sortedByDescending { it.mg },
    )

    fun favoriteFoods(): List<FoodItem> = favoriteIds.mapNotNull { id ->
        FoodCatalog.builtIn(id) ?: customFoods.firstOrNull { it.id == id }?.asFoodItem()
    }

    fun streak(today: Long = System.currentTimeMillis()): Int {
        val logged = entries.map { PinchFormat.dayKey(it.loggedAt) }.toSet()
        var cursor = PinchFormat.startOfDay(today)
        if (!logged.contains(PinchFormat.dayKey(cursor))) cursor = PinchFormat.day(-1, cursor)
        var count = 0
        while (logged.contains(PinchFormat.dayKey(cursor))) {
            count++
            cursor = PinchFormat.day(-1, cursor)
        }
        return count
    }

    fun weekStats(endOffset: Int = 0): WeekStats {
        val dates = ((endOffset - 6)..endOffset).map { PinchFormat.day(it) }
        val totals = dates.map(::totalOn)
        val logged = dates.zip(totals).filter { entriesOn(it.first).isNotEmpty() }
        val elapsed = logged.filterNot { PinchFormat.dayKey(it.first) == PinchFormat.dayKey(System.currentTimeMillis()) }
        return WeekStats(
            dayTotals = totals,
            dayDates = dates,
            average = totals.sum().toDouble() / logged.size.coerceAtLeast(1),
            loggedDayCount = logged.size,
            underCount = logged.count { it.second <= goal },
            lightestDate = elapsed.minByOrNull { it.second }?.first,
        )
    }

    fun weekDelta(): Int? {
        val current = weekStats(0).average
        val previous = weekStats(-7).average
        return if (previous <= 0) null else (((current - previous) / previous) * 100).toInt()
    }

    fun badges(): List<BadgeState> {
        val loggedDays = entries.map { PinchFormat.startOfDay(it.loggedAt) }.distinct().sorted()
        val streak = streak()
        fun streakReached(length: Int): Long? {
            if (streak < length) return null
            var cursor = PinchFormat.startOfDay(System.currentTimeMillis())
            val keys = loggedDays.map(PinchFormat::dayKey).toSet()
            if (!keys.contains(PinchFormat.dayKey(cursor))) cursor = PinchFormat.day(-1, cursor)
            var start = cursor
            while (keys.contains(PinchFormat.dayKey(PinchFormat.day(-1, start)))) start = PinchFormat.day(-1, start)
            return PinchFormat.day(length - 1, start)
        }
        val coolDays = loggedDays.filter { totalOn(it) in 1..1499 }
        return listOf(
            BadgeState("first", "First Pinch", "Logged your very first food", "✦", loggedDays.firstOrNull(), if (loggedDays.isEmpty()) "Log a food to earn" else null),
            BadgeState("hat", "Hat Trick", "A 3-day logging streak", "3", streakReached(3), if (streak < 3) "${3 - streak} day${if (3 - streak == 1) "" else "s"} to go" else null),
            BadgeState("sleuth", "Label Sleuth", "Looked up 25 foods", "⌕", sleuthEarnedAt, if (sleuthEarnedAt == null) "${lookupCount.coerceAtMost(25)} of 25 so far" else null),
            BadgeState("week", "Salt Week", "A 7-day logging streak", "7", streakReached(7), if (streak < 7) "${7 - streak} day${if (7 - streak == 1) "" else "s"} to go" else null),
            BadgeState("cool", "Cool Cucumber", "5 days under 1,500 mg", "⌁", coolDays.getOrNull(4), if (coolDays.size < 5) "${coolDays.size} of 5 so far" else null),
            BadgeState("steady", "Steady Shaker", "A 30-day logging streak", "30", streakReached(30), if (streak < 30) "${30 - streak} to go" else null),
        )
    }

    fun exportCsv(): File {
        val file = File(appContext.cacheDir, "pinch-sodium-log.csv")
        file.bufferedWriter().use { writer ->
            writer.appendLine("date,time,meal,food,serving,servings,sodium_mg")
            entries.sortedBy { it.loggedAt }.forEach { entry ->
                val resolved = resolve(entry)
                val date = java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(entry.loggedAt)
                val time = java.text.SimpleDateFormat("HH:mm", Locale.US).format(entry.loggedAt)
                val values = listOf(date, time, entry.meal.label, resolved.name, resolved.serving, PinchFormat.servings(entry.servings), resolved.totalMg.toString())
                writer.appendLine(values.joinToString(",") { csvEscape(it) })
            }
        }
        return file
    }

    private fun timestampFor(day: Long): Long {
        val now = Calendar.getInstance()
        return Calendar.getInstance().apply {
            timeInMillis = day
            set(Calendar.HOUR_OF_DAY, now.get(Calendar.HOUR_OF_DAY))
            set(Calendar.MINUTE, now.get(Calendar.MINUTE))
            set(Calendar.SECOND, now.get(Calendar.SECOND))
        }.timeInMillis
    }

    private fun csvEscape(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    private fun saveEntries() = prefs.edit().putString("entries", JSONArray().apply {
        entries.forEach { e -> put(JSONObject().apply {
            put("id", e.id); putNullable("foodId", e.foodId); putNullable("adhocName", e.adhocName)
            putNullable("adhocMg", e.adhocMg); putNullable("adhocServing", e.adhocServing)
            put("servings", e.servings); put("meal", e.meal.name); put("loggedAt", e.loggedAt)
        }) }
    }.toString()).apply()

    private fun saveCustomFoods() = prefs.edit().putString("customFoods", JSONArray().apply {
        customFoods.forEach { f -> put(JSONObject().apply {
            put("id", f.id); put("name", f.name); put("serving", f.serving); put("mg", f.mg)
            putNullable("calories", f.calories); putNullable("carbs", f.carbs); putNullable("protein", f.protein); putNullable("fat", f.fat)
            put("createdAt", f.createdAt)
        }) }
    }.toString()).apply()

    private fun saveFavorites() = prefs.edit().putString("favorites", JSONArray(favoriteIds).toString()).apply()

    private fun loadEntries() {
        val array = prefs.getString("entries", null)?.let(::safeArray) ?: return
        repeat(array.length()) { index ->
            runCatching {
                val o = array.getJSONObject(index)
                entries += LogEntry(
                    id = o.getString("id"), foodId = o.optNullableString("foodId"), adhocName = o.optNullableString("adhocName"),
                    adhocMg = o.optNullableInt("adhocMg"), adhocServing = o.optNullableString("adhocServing"),
                    servings = o.optDouble("servings", 1.0), meal = Meal.valueOf(o.getString("meal")), loggedAt = o.getLong("loggedAt")
                )
            }
        }
    }

    private fun loadCustomFoods() {
        val array = prefs.getString("customFoods", null)?.let(::safeArray) ?: return
        repeat(array.length()) { index ->
            runCatching {
                val o = array.getJSONObject(index)
                customFoods += CustomFood(
                    id = o.getString("id"), name = o.getString("name"), serving = o.getString("serving"), mg = o.getInt("mg"),
                    calories = o.optNullableInt("calories"), carbs = o.optNullableInt("carbs"), protein = o.optNullableInt("protein"), fat = o.optNullableInt("fat"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
        }
    }

    private fun loadFavorites() {
        val array = prefs.getString("favorites", null)?.let(::safeArray) ?: return
        repeat(array.length()) { index -> array.optString(index).takeIf { it.isNotEmpty() }?.let(favoriteIds::add) }
    }

    private fun safeArray(value: String): JSONArray? = runCatching { JSONArray(value) }.getOrNull()

    private fun JSONObject.putNullable(key: String, value: Any?) { if (value == null) put(key, JSONObject.NULL) else put(key, value) }
    private fun JSONObject.optNullableString(key: String): String? = if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
    private fun JSONObject.optNullableInt(key: String): Int? = if (isNull(key) || !has(key)) null else optInt(key)
}
