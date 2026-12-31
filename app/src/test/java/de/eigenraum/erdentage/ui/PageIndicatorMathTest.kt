// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.ui

import de.eigenraum.erdentage.domain.ErdentageLimits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PageIndicatorMathTest {
    @Test
    fun aFullFamilyFitsTheNarrowestScreen() {
        // Twenty people, "Demnächst" and "Zusammen".
        val pages = ErdentageLimits.MAX_PEOPLE + 2
        val width = PageIndicatorMath.widthDp(pages)

        assertEquals(281, width)
        assertTrue("the dots need $width dp", width <= 320 - 2 * 16)
    }

    @Test
    fun fewPagesKeepTheWiderSpacing() {
        assertEquals(8, PageIndicatorMath.spacingDp(12))
        assertEquals(5, PageIndicatorMath.spacingDp(13))
        assertEquals(8, PageIndicatorMath.widthDp(1))
        assertEquals(0, PageIndicatorMath.widthDp(0))
    }
}
