package com.burixer85.minevera.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.burixer85.minevera.MainActivity
import com.burixer85.minevera.R
import com.burixer85.minevera.core.domain.Urgency
import com.burixer85.minevera.core.domain.repository.FoodRepository
import com.burixer85.minevera.core.presentation.component.timeLeftText
import com.burixer85.minevera.core.presentation.theme.DarkPalette
import com.burixer85.minevera.core.presentation.theme.LightPalette
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.LocalDate

/** Home-screen widget: what expires first, with the time it has left in traffic-light colours. */
class ExpiryWidget : GlanceAppWidget() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WidgetEntryPoint {
        fun repository(): FoodRepository
        fun clock(): Clock
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val entryPoint = EntryPointAccessors.fromApplication(context, WidgetEntryPoint::class.java)
        val rows = widgetRows(entryPoint.repository().observeItems().first(), LocalDate.now(entryPoint.clock()))
            .map { LabelledRow(it.name, context.resources.timeLeftText(it.timeLeft), it.urgency) }
        provideContent {
            ExpiryWidgetContent(
                title = context.getString(R.string.home_title),
                emptyText = context.getString(R.string.home_empty_title),
                rows = rows,
            )
        }
    }
}

class ExpiryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ExpiryWidget()
}

/** A widget row with its text already in the phone's language. */
data class LabelledRow(val name: String, val timeLeft: String, val urgency: Urgency)

@Composable
fun ExpiryWidgetContent(title: String, emptyText: String, rows: List<LabelledRow>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(colour(LightPalette.surface, DarkPalette.surface))
            .cornerRadius(20.dp)
            .padding(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Text(title, style = TextStyle(color = INK, fontSize = 17.sp, fontWeight = FontWeight.Bold))
        Spacer(GlanceModifier.height(8.dp))
        if (rows.isEmpty()) {
            Text(emptyText, style = TextStyle(color = INK, fontSize = 14.sp))
        }
        rows.forEach { row ->
            Row(GlanceModifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.name,
                    style = TextStyle(color = INK, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(
                    row.timeLeft,
                    style = TextStyle(color = urgencyColour(row.urgency), fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    modifier = GlanceModifier.padding(start = 8.dp),
                )
            }
        }
    }
}

private fun colour(day: Color, night: Color): ColorProvider = ColorProvider(day = day, night = night)

private val INK = colour(LightPalette.ink, DarkPalette.ink)

private fun urgencyColour(urgency: Urgency): ColorProvider = when (urgency) {
    Urgency.EXPIRED, Urgency.TODAY, Urgency.TOMORROW -> colour(LightPalette.danger, DarkPalette.danger)
    Urgency.THIS_WEEK -> colour(LightPalette.warn, DarkPalette.warn)
    Urgency.LATER -> colour(LightPalette.ok, DarkPalette.ok)
}
