// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import de.eigenraum.erdentage.app.AppContainer
import de.eigenraum.erdentage.platform.withGermanLocale
import de.eigenraum.erdentage.widget.WidgetStateObserver

class ErdentageApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.withGermanLocale())
    }

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        WidgetStateObserver.start(this, container.peopleRepository)
        widgetAppearance = WidgetAppearance.of(resources.configuration)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // The widget sizes its count for the font scale and picks its colours
        // for the night mode. Draw it again when one of them changes; a
        // rotation alone changes nothing it shows.
        val appearance = WidgetAppearance.of(newConfig)
        if (appearance != widgetAppearance) {
            widgetAppearance = appearance
            WidgetStateObserver.refresh(this)
        }
    }

    private var widgetAppearance: WidgetAppearance? = null

    private data class WidgetAppearance(
        val fontScale: Float,
        val densityDpi: Int,
        val night: Int,
    ) {
        companion object {
            fun of(configuration: Configuration) = WidgetAppearance(
                fontScale = configuration.fontScale,
                densityDpi = configuration.densityDpi,
                night = configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK,
            )
        }
    }
}
