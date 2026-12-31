// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.platform

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * The app is German on every device.
 *
 * The override carries the locale and nothing else. A copy of the whole
 * current configuration would also fix the font scale, the density and the
 * night mode at their present values. For the application context "present"
 * is the start of the process, and the widget, which is drawn from that
 * context, would go on sizing its text for a font scale the user has changed
 * since.
 */
fun Context.withGermanLocale(): Context {
    // setLocale also sets the layout direction that belongs to the locale.
    val configuration = Configuration().apply { setLocale(Locale.forLanguageTag("de-DE")) }
    return createConfigurationContext(configuration)
}
