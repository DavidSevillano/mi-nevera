package com.burixer85.minevera.widget

import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.burixer85.minevera.core.domain.Urgency
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpiryWidgetContentTest {

    @Test
    fun `shows each product with the time it has left`() = runGlanceAppWidgetUnitTest {
        provideComposable {
            ExpiryWidgetContent(
                title = "Mi nevera",
                emptyText = "Tu nevera está vacía",
                rows = listOf(LabelledRow("Leche", "Caduca hoy", Urgency.TODAY)),
            )
        }

        onNode(hasText("Leche")).assertExists()
        onNode(hasText("Caduca hoy")).assertExists()
    }

    @Test
    fun `says so when the fridge is empty`() = runGlanceAppWidgetUnitTest {
        provideComposable {
            ExpiryWidgetContent(title = "Mi nevera", emptyText = "Tu nevera está vacía", rows = emptyList())
        }

        onNode(hasText("Tu nevera está vacía")).assertExists()
    }
}
