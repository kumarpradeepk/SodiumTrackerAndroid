package com.kabi.sodium.tracker

import com.kabi.sodium.tracker.ui.PinchLocalization
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class PinchLocalizationTests {
    @Test
    fun germanCatalogTranslatesCoreAndDynamicCopy() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.GERMANY)
            assertEquals("Heute", PinchLocalization.resolve("Today"))
            assertEquals("3-Tage-Serie", PinchLocalization.resolve("3-day streak"))
            assertEquals("Noch 250 mg im Budget. Du schaffst das.", PinchLocalization.resolve("250 mg still in the budget. You’ve got this."))
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun japaneseCatalogTranslatesCoreAndFallsBackForEnglishMarkets() {
        val original = Locale.getDefault()
        try {
            Locale.setDefault(Locale.JAPAN)
            assertEquals("今日", PinchLocalization.resolve("Today"))
            assertEquals("残り 500 mg", PinchLocalization.resolve("500 mg left"))
            Locale.setDefault(Locale.UK)
            assertEquals("Today", PinchLocalization.resolve("Today"))
        } finally {
            Locale.setDefault(original)
        }
    }
}
