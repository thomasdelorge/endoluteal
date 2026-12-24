package fr.luteal.app.navigation.entry

import fr.luteal.core.model.PainMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PainEntryTest {

    @Test
    fun editedSliderReplacesStoredValue() {
        val stored = marksWith(8, emptyList())
        val edited = marksWith(3, stored.placed())
        assertEquals(listOf(3), edited.map { it.intensity })
    }

    @Test
    fun placedMarksAreNeverOverwrittenByTheSlider() {
        val placed = listOf(PainMark("m", "f12", 7, emptyList(), "front", 0.5f, 0.5f))
        assertEquals(placed, marksWith(2, placed))
    }

    @Test
    fun nothingEnteredStoresNothing() {
        assertTrue(marksWith(null, emptyList()).isEmpty())
    }
}
