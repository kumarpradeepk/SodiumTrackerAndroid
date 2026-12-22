package com.kabi.sodium.tracker

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.kabi.sodium.tracker", appContext.packageName)
    }

    @Test
    fun shelfChangesPreserveLogsAndFavoriteMeals() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "shelf-test-" + java.util.UUID.randomUUID()
        val prefs = context.getSharedPreferences(name, 0)
        assertTrue(prefs.all.isEmpty())
        try {
            val repository = com.kabi.sodium.tracker.data.PinchRepository(context, name)
            val first = com.kabi.sodium.tracker.data.CustomFood(name = "Bread", serving = "1 slice", mg = 160)
            val second = com.kabi.sodium.tracker.data.CustomFood(name = "Cheese", serving = "1 slice", mg = 250)
            assertTrue(repository.createFood(first, true))
            assertTrue(repository.createFood(second, true))
            repository.moveShelfFood(1, -1)
            assertEquals(listOf(second.id, first.id), com.kabi.sodium.tracker.data.PinchRepository(context, name).customFoods.map { it.id })
            assertTrue(repository.saveFavoriteMeal("Sandwich", listOf(first.asFoodItem(), second.asFoodItem()), true))
            val meal = repository.favoriteFoods().single()
            assertEquals(410, meal.mg)
            val now = System.currentTimeMillis()
            assertTrue(repository.logFood(meal, 1.5, com.kabi.sodium.tracker.data.Meal.LUNCH, now, true))
            val original = repository.entries.single()
            repository.moveEntry(original.id, com.kabi.sodium.tracker.data.Meal.DINNER)
            repository.removeShelfFood(repository.customFoods.single { it.id == meal.id })
            val reloaded = com.kabi.sodium.tracker.data.PinchRepository(context, name)
            val updated = reloaded.entries.single()
            assertEquals(original.loggedAt, updated.loggedAt)
            assertEquals(com.kabi.sodium.tracker.data.Meal.DINNER, updated.meal)
            assertEquals(615, reloaded.resolve(updated).totalMg)
            assertTrue(reloaded.favoriteFoods().isEmpty())
        } finally {
            context.deleteSharedPreferences(name)
        }
    }
}
