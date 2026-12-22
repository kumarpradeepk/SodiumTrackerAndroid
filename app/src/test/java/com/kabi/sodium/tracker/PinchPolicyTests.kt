package com.kabi.sodium.tracker

import com.kabi.sodium.tracker.data.Meal
import com.kabi.sodium.tracker.data.Mood
import com.kabi.sodium.tracker.data.PremiumAccessPolicy
import com.kabi.sodium.tracker.data.PremiumFeature
import com.kabi.sodium.tracker.data.SodiumConverter
import com.kabi.sodium.tracker.data.SodiumInputUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PinchPolicyTests {
    @Test
    fun sodiumMilligramsRemainMilligrams() {
        assertEquals(470, SodiumConverter.sodiumMilligrams("470", SodiumInputUnit.SODIUM_MILLIGRAMS))
    }

    @Test
    fun saltGramsConvertUsingSameIOSConstant() {
        assertEquals(393, SodiumConverter.sodiumMilligrams("1", SodiumInputUnit.SALT_GRAMS))
        assertEquals(984, SodiumConverter.sodiumMilligrams("2,5", SodiumInputUnit.SALT_GRAMS))
    }

    @Test
    fun invalidSodiumInputsAreRejected() {
        assertNull(SodiumConverter.sodiumMilligrams("", SodiumInputUnit.SODIUM_MILLIGRAMS))
        assertNull(SodiumConverter.sodiumMilligrams("-2", SodiumInputUnit.SALT_GRAMS))
        assertNull(SodiumConverter.sodiumMilligrams("NaN", SodiumInputUnit.SODIUM_MILLIGRAMS))
    }

    @Test
    fun freeTierCannotUseMonthTrendsOrCsv() {
        assertFalse(PremiumAccessPolicy.allows(PremiumFeature.MONTH_TRENDS, false))
        assertFalse(PremiumAccessPolicy.allows(PremiumFeature.CSV_EXPORT, false))
        assertFalse(PremiumAccessPolicy.allows(PremiumFeature.REMOTE_FOOD_LOGGING, false))
        assertFalse(PremiumAccessPolicy.allows(PremiumFeature.BARCODE_SCANNER, false))
        assertFalse(PremiumAccessPolicy.allows(PremiumFeature.HISTORY_CALENDAR, false))
        assertTrue(PremiumAccessPolicy.allows(PremiumFeature.MONTH_TRENDS, true))
        assertTrue(PremiumAccessPolicy.allows(PremiumFeature.CSV_EXPORT, true))
        assertTrue(PremiumAccessPolicy.allows(PremiumFeature.REMOTE_FOOD_LOGGING, true))
    }

    @Test
    fun widgetsArePlusOnly() {
        assertFalse(PremiumAccessPolicy.allows(PremiumFeature.WIDGETS, false))
        assertTrue(PremiumAccessPolicy.allows(PremiumFeature.WIDGETS, true))
    }

    @Test
    fun freeCustomFoodLimitMatchesIOS() {
        assertTrue(PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, false, 0))
        assertFalse(PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, false, 1))
        assertFalse(PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, false, 3))
        assertTrue(PremiumAccessPolicy.allows(PremiumFeature.UNLIMITED_CUSTOM_FOODS, true, 500))
    }

    @Test
    fun moodThresholdsMatchIOS() {
        assertEquals(Mood.FRESH, Mood.fromPercent(39.99))
        assertEquals(Mood.OK, Mood.fromPercent(40.0))
        assertEquals(Mood.WARY, Mood.fromPercent(78.0))
        assertEquals(Mood.OVER, Mood.fromPercent(100.0))
    }

    @Test
    fun automaticMealBoundariesMatchIOS() {
        assertEquals(Meal.BREAKFAST, Meal.auto(10))
        assertEquals(Meal.LUNCH, Meal.auto(11))
        assertEquals(Meal.DINNER, Meal.auto(15))
        assertEquals(Meal.SNACKS, Meal.auto(21))
    }

    @Test fun dailyLimitNeverBlocksSubscribers() {
        assertTrue(PremiumAccessPolicy.allowsLog(false, false))
        assertFalse(PremiumAccessPolicy.allowsLog(false, true))
        assertTrue(PremiumAccessPolicy.allowsLog(true, true))
    }
}
