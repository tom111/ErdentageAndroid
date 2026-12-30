// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.widget

import kotlin.math.floor

/**
 * Chooses the font size of the day count in a widget.
 *
 * Glance cannot measure text and a widget's `TextView` does not shrink its
 * content, so a count that is too wide ends in an ellipsis. The count is the
 * one text that must stay complete; its size therefore follows from the width
 * the layout offers.
 */
internal object WidgetCountSizing {
    /**
     * Advance widths in em. The bold system font draws "16.921" 3.15 em wide
     * (Pixel, API 36, at 25 to 37 sp); these values reserve 3.5 em for it,
     * which leaves room for a vendor font with wider digits.
     */
    private const val DIGIT_EM = 0.64f
    private const val SEPARATOR_EM = 0.3f

    /** Below this the count is no longer the dominant element; let it clip. */
    const val MIN_SP = 12f

    /**
     * The largest size up to [maxSp], in whole sp, at which [text] is at most
     * [availableWidthDp] wide. [fontScale] is the system font scale, because
     * the result is in sp and the width in dp.
     */
    fun fontSizeSp(
        text: String,
        availableWidthDp: Float,
        maxSp: Float,
        fontScale: Float,
    ): Float {
        val widthEm = text.fold(0f) { sum, char ->
            sum + if (char.isDigit()) DIGIT_EM else SEPARATOR_EM
        }
        if (widthEm <= 0f || fontScale <= 0f) return maxSp
        val fitting = floor(availableWidthDp / (widthEm * fontScale))
        return fitting.coerceAtLeast(MIN_SP).coerceAtMost(maxSp)
    }
}
