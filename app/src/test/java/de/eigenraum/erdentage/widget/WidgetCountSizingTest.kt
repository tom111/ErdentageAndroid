// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.widget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCountSizingTest {
    private fun size(
        text: String,
        width: Float,
        max: Float = 38f,
        fontScale: Float = 1f,
    ): Float = WidgetCountSizing.fontSizeSp(text, width, max, fontScale)

    @Test
    fun fiveDigitCountShrinksOnTwoCellWidgetOfNarrowPhone() {
        // 360 dp wide screen: the widget is about 124 dp wide, the 120 dp
        // layout applies and leaves 104 dp. At 38 sp the count was cut off.
        assertEquals(29f, size("16.921", width = 104f))
    }

    @Test
    fun countKeepsDesignSizeWhereItFits() {
        assertEquals(38f, size("16.921", width = 160f))
        assertEquals(38f, size("921", width = 104f))
    }

    @Test
    fun measuredCountFitsEveryNarrowLayoutWithRoomToSpare() {
        // Width of "16.921" in the bold system font, measured on the emulator.
        val measuredEm = 3.15f
        for (width in listOf(84f, 104f, 124f)) {
            for (scale in listOf(0.85f, 1f, 1.3f, 2f)) {
                val sp = size("16.921", width, fontScale = scale)
                assertTrue(
                    "$width dp at font scale $scale",
                    sp * scale * measuredEm <= width * 0.92f,
                )
            }
        }
    }

    @Test
    fun longerCountsGetSmaller() {
        val sizes = listOf("921", "9.999", "16.921", "123.456", "1.234.567")
            .map { size(it, width = 104f) }
        assertEquals(sizes.sortedDescending(), sizes)
        assertTrue(sizes.first() > sizes.last())
    }

    @Test
    fun largerFontScaleLowersTheSize() {
        assertEquals(29f, size("16.921", width = 104f, fontScale = 1f))
        assertEquals(22f, size("16.921", width = 104f, fontScale = 1.3f))
    }

    @Test
    fun sizeStaysWithinBounds() {
        assertEquals(WidgetCountSizing.MIN_SP, size("600.000.000", width = 40f))
        assertEquals(42f, size("", width = 104f, max = 42f))
    }
}
