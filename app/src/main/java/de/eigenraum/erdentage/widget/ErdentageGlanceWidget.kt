// SPDX-FileCopyrightText: 2026 Thomas Kahle
// SPDX-License-Identifier: Apache-2.0

package de.eigenraum.erdentage.widget

import android.content.Context
import android.appwidget.AppWidgetManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import de.eigenraum.erdentage.ErdentageApplication
import de.eigenraum.erdentage.MainActivity
import de.eigenraum.erdentage.R
import de.eigenraum.erdentage.data.PersistedAppState
import de.eigenraum.erdentage.data.ignoringNewerSchema
import de.eigenraum.erdentage.domain.DayCountSnapshot
import de.eigenraum.erdentage.domain.MilestoneCandidate
import de.eigenraum.erdentage.domain.MilestoneKind
import de.eigenraum.erdentage.domain.PersonTint
import de.eigenraum.erdentage.ui.theme.InkSlateDark
import de.eigenraum.erdentage.ui.theme.InkSlateLight
import de.eigenraum.erdentage.ui.theme.surfaceColor
import de.eigenraum.erdentage.ui.person.captionResource
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

class ErdentageGlanceWidget : GlanceAppWidget() {
    // The narrow sizes exist for the day count: its font size follows from
    // the width (see WidgetCountSizing), and a two-cell widget is between
    // about 100 and 160 dp wide depending on screen and launcher grid.
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(100.dp, 100.dp),
            DpSize(120.dp, 100.dp),
            DpSize(140.dp, 100.dp),
            DpSize(280.dp, 120.dp),
            DpSize(280.dp, 280.dp),
        ),
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val repository = (context.applicationContext as ErdentageApplication)
            .container.peopleRepository
        val selections = WidgetSelectionStore(context)
        // A newer-schema file renders as the empty widget; the app explains
        // it. The composition below reads the same flow, so it needs the
        // same guard.
        val people = repository.state.ignoringNewerSchema()
        val initialState = ignoringNewerSchema { repository.state.first() } ?: PersistedAppState()
        val strings = WidgetStrings(
            erdentage = context.getString(R.string.app_name),
            empty = context.getString(R.string.widget_empty),
            captions = MilestoneKind.entries.associateWith { kind ->
                context.getString(kind.captionResource)
            },
        )
        provideContent {
            // Glance keeps this composition alive for a while after an update
            // and does not run provideGlance again during that time. Whatever
            // the widget shows must therefore be read here, from sources the
            // composition observes; a value captured above would stay as it
            // was when the session started.
            val state by people.collectAsState(initial = initialState)
            val refresh by WidgetRefresh.revisions.collectAsState()
            val snapshot = remember(state, refresh) {
                WidgetSnapshotFactory.create(
                    state = state,
                    selection = selections.read(appWidgetId),
                    at = Instant.now(),
                    zoneId = ZoneId.systemDefault(),
                )
            }
            // A new revision composes the content from scratch. The count
            // takes its size from the font scale, which is no state the
            // composition could observe; with equal parameters Compose would
            // skip the text and keep the size of the previous font scale.
            key(refresh) {
                ErdentageWidgetContent(snapshot, strings)
            }
        }
    }
}

/**
 * Requests widget updates. Every caller that knows of a change the people
 * state does not carry (the selection of a widget, a day rollover, a changed
 * clock or time zone, a changed font scale or night mode) goes through here:
 * the revision makes a composition that is still alive compose its content
 * again, and Glance's own update starts a composition where none is running.
 */
object WidgetRefresh {
    private val revision = MutableStateFlow(0L)
    val revisions: StateFlow<Long> = revision.asStateFlow()

    suspend fun updateAll(context: Context) {
        revision.update { it + 1 }
        ErdentageGlanceWidget().updateAll(context)
    }

    suspend fun update(context: Context, id: GlanceId) {
        revision.update { it + 1 }
        ErdentageGlanceWidget().update(context, id)
    }
}

class ErdentageWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ErdentageGlanceWidget()

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetUpdateScheduler.enqueueImmediate(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        WidgetSelectionStore(context).delete(appWidgetIds)
        super.onDeleted(context, appWidgetIds)
    }

    override fun onDisabled(context: Context) {
        WidgetUpdateScheduler.cancel(context)
        super.onDisabled(context)
    }
}

@Composable
private fun ErdentageWidgetContent(
    snapshot: DayCountSnapshot,
    strings: WidgetStrings,
) {
    val size = LocalSize.current
    val small = size.width < 220.dp
    val contentWidth = size.width - WidgetPadding * 2
    val tint = snapshot.tint ?: PersonTint.SAND
    val background = if (snapshot.hasBirthDate) {
        DayNightColorProvider(tint.surfaceColor(false), tint.surfaceColor(true))
    } else {
        DayNightColorProvider(Color(0xFFF2F2F2), Color(0xFF24262D))
    }
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(background)
            .clickable(actionStartActivity<MainActivity>())
            .padding(
                horizontal = if (small) SmallPadding else WidgetPadding,
                vertical = WidgetPadding,
            ),
        contentAlignment = Alignment.Center,
    ) {
        when {
            !snapshot.hasBirthDate -> EmptyWidget(strings)
            small -> SmallWidget(snapshot, strings, contentWidth = size.width - SmallPadding * 2)
            size.height < 220.dp -> MediumWidget(snapshot, strings, contentWidth)
            else -> LargeWidget(snapshot, strings, contentWidth)
        }
    }
}

@Composable
private fun SmallWidget(snapshot: DayCountSnapshot, strings: WidgetStrings, contentWidth: Dp) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = snapshot.personName,
            style = widgetTextStyle(12.sp, FontWeight.Normal),
            maxLines = 1,
        )
        CountText(snapshot.days, availableWidth = contentWidth, maxSp = 38f)
        Text(
            text = strings.erdentage,
            style = widgetTextStyle(12.sp, FontWeight.Normal),
            maxLines = 1,
        )
    }
}

@Composable
private fun MediumWidget(snapshot: DayCountSnapshot, strings: WidgetStrings, contentWidth: Dp) {
    val hasMilestones = snapshot.milestones.isNotEmpty()
    Row(modifier = GlanceModifier.fillMaxSize()) {
        CountBlock(
            snapshot = snapshot,
            strings = strings,
            // With milestones the count shares the row with an equally wide column.
            availableWidth = if (hasMilestones) (contentWidth - ColumnGap) / 2 else contentWidth,
            modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
        )
        if (hasMilestones) {
            Spacer(GlanceModifier.width(ColumnGap))
            Column(
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                verticalAlignment = Alignment.Vertical.CenterVertically,
            ) {
                snapshot.milestones.take(2).forEach { milestone ->
                    MilestoneBlock(milestone, strings)
                    Spacer(GlanceModifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun LargeWidget(snapshot: DayCountSnapshot, strings: WidgetStrings, contentWidth: Dp) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        CountBlock(snapshot, strings, contentWidth, modifier = GlanceModifier.fillMaxWidth())
        Spacer(GlanceModifier.height(14.dp))
        val milestones = snapshot.milestones.take(6)
        milestones.chunked(2).forEach { row ->
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                MilestoneBlock(row[0], strings, modifier = GlanceModifier.defaultWeight())
                Spacer(GlanceModifier.width(ColumnGap))
                if (row.size > 1) {
                    MilestoneBlock(row[1], strings, modifier = GlanceModifier.defaultWeight())
                } else {
                    Spacer(GlanceModifier.defaultWeight())
                }
            }
            Spacer(GlanceModifier.height(10.dp))
        }
    }
}

@Composable
private fun CountBlock(
    snapshot: DayCountSnapshot,
    strings: WidgetStrings,
    availableWidth: Dp,
    modifier: GlanceModifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = snapshot.personName,
            style = widgetTextStyle(12.sp, FontWeight.Normal),
            maxLines = 1,
        )
        CountText(snapshot.days, availableWidth = availableWidth, maxSp = 42f)
        Text(
            text = strings.erdentage,
            style = widgetTextStyle(12.sp, FontWeight.Normal),
            maxLines = 1,
        )
    }
}

@Composable
private fun CountText(days: Int, availableWidth: Dp, maxSp: Float) {
    val text = grouped(days)
    val size = WidgetCountSizing.fontSizeSp(
        text = text,
        availableWidthDp = availableWidth.value,
        maxSp = maxSp,
        fontScale = LocalContext.current.resources.configuration.fontScale,
    )
    Text(
        text = text,
        style = widgetTextStyle(size.sp, FontWeight.Bold),
        maxLines = 1,
    )
}

@Composable
private fun MilestoneBlock(
    milestone: MilestoneCandidate,
    strings: WidgetStrings,
    modifier: GlanceModifier = GlanceModifier,
) {
    Column(modifier = modifier) {
        milestone.kinds.forEach { kind ->
            Text(
                text = strings.captions.getValue(kind),
                style = widgetTextStyle(10.sp, FontWeight.Normal, TextAlign.Start),
                maxLines = 1,
            )
        }
        Text(
            text = grouped(milestone.target),
            style = widgetTextStyle(16.sp, FontWeight.Bold, TextAlign.Start),
            maxLines = 1,
        )
        Text(
            text = milestone.date.format(WidgetDateFormatter),
            style = widgetTextStyle(11.sp, FontWeight.Normal, TextAlign.Start),
            maxLines = 1,
        )
    }
}

@Composable
private fun EmptyWidget(strings: WidgetStrings) {
    Column(
        horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        Text(
            text = strings.empty,
            style = widgetTextStyle(14.sp, FontWeight.Bold),
            maxLines = 2,
        )
    }
}

private fun widgetTextStyle(
    size: androidx.compose.ui.unit.TextUnit,
    weight: FontWeight,
    align: TextAlign = TextAlign.Center,
): TextStyle = TextStyle(
    color = DayNightColorProvider(InkSlateLight, InkSlateDark),
    fontSize = size,
    fontWeight = weight,
    textAlign = align,
)

private val WidgetPadding = 14.dp
private val SmallPadding = 8.dp
private val ColumnGap = 12.dp

private fun grouped(value: Int): String =
    NumberFormat.getIntegerInstance(Locale.GERMANY).format(value)

private val WidgetDateFormatter = DateTimeFormatter
    .ofPattern("d. MMM uuuu", Locale.GERMANY)

private data class WidgetStrings(
    val erdentage: String,
    val empty: String,
    val captions: Map<MilestoneKind, String>,
)
