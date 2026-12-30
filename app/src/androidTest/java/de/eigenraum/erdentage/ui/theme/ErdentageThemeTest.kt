// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.eigenraum.erdentage.domain.PersonTint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ErdentageThemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * The person pages draw on [PersonTintBackground], which is no Surface.
     * Text and icons without a colour of their own must still follow the
     * theme there; in dark mode they were black on black.
     */
    @Test
    fun contentOutsideSurfacesFollowsTheDarkTheme() = assertContentFollowsTheme(dark = true)

    @Test
    fun contentOutsideSurfacesFollowsTheLightTheme() = assertContentFollowsTheme(dark = false)

    private fun assertContentFollowsTheme(dark: Boolean) {
        var content = Color.Unspecified
        var onBackground = Color.Unspecified
        composeRule.setContent {
            ErdentageTheme(darkTheme = dark) {
                PersonTintBackground(tint = PersonTint.SKY) {
                    content = LocalContentColor.current
                    onBackground = MaterialTheme.colorScheme.onBackground
                }
            }
        }
        composeRule.waitForIdle()
        assertNotEquals(Color.Unspecified, onBackground)
        assertEquals(onBackground, content)
    }
}
