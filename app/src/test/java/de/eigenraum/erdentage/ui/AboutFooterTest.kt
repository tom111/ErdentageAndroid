// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.ui

import androidx.compose.ui.platform.UriHandler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AboutFooterTest {
    @Test
    fun missingHandlerIsReportedInsteadOfThrown() {
        // What AndroidUriHandler does when no app takes the URI.
        val noMailApp = object : UriHandler {
            override fun openUri(uri: String) {
                throw IllegalArgumentException("Can't open $uri")
            }
        }

        assertFalse(noMailApp.tryOpenUri("mailto:someone@example.org"))
    }

    @Test
    fun openedUriIsPassedOn() {
        val opened = mutableListOf<String>()
        val handler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }

        assertTrue(handler.tryOpenUri("https://example.org"))
        assertEquals(listOf("https://example.org"), opened)
    }
}
