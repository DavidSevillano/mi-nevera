package com.burixer85.minevera.voice.domain

import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.StorageLocation
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class VoiceCommandParserTest {

    private val today = LocalDate.of(2026, 12, 18)

    private fun parse(text: String) = parseVoiceCommands(text, today).single()

    private fun parseAll(text: String) = parseVoiceCommands(text, today)

    @Test
    fun `adds with a number and a date in digits`() {
        assertEquals(
            VoiceCommand.Add("Yogures", 4, LocalDate.of(2027, 12, 12), null),
            parse("añade 4 yogures fecha 12-12-2027"),
        )
    }

    @Test
    fun `adds with the number and the date in words`() {
        assertEquals(
            VoiceCommand.Add("Yogures", 4, LocalDate.of(2027, 12, 12), null),
            parse("Añade cuatro yogures que caducan el 12 de diciembre de 2027"),
        )
    }

    @Test
    fun `reads dates written with slashes or spaces`() {
        assertEquals(LocalDate.of(2027, 3, 5), (parse("añade leche caduca el 5/3/2027") as VoiceCommand.Add).expiry)
        assertEquals(LocalDate.of(2027, 3, 5), (parse("añade leche 5 3 2027") as VoiceCommand.Add).expiry)
        assertEquals(LocalDate.of(2027, 3, 5), (parse("añade leche 05.03.27") as VoiceCommand.Add).expiry)
    }

    @Test
    fun `a date without a year is the next time that day comes`() {
        assertEquals(LocalDate.of(2027, 1, 12), (parse("añade queso caduca el 12 de enero") as VoiceCommand.Add).expiry)
        assertEquals(LocalDate.of(2026, 12, 24), (parse("añade queso caduca el 24 de diciembre") as VoiceCommand.Add).expiry)
    }

    @Test
    fun `a month and a year mean the end of that month`() {
        assertEquals(LocalDate.of(2027, 3, 31), (parse("añade atún caduca en marzo de 2027") as VoiceCommand.Add).expiry)
    }

    @Test
    fun `reads dates counted from today`() {
        assertEquals(today.plusDays(1), (parse("añade leche caduca mañana") as VoiceCommand.Add).expiry)
        assertEquals(today.plusDays(2), (parse("añade leche caduca pasado mañana") as VoiceCommand.Add).expiry)
        assertEquals(today.plusDays(7), (parse("añade seis huevos caducan en una semana") as VoiceCommand.Add).expiry)
        assertEquals(today.plusDays(3), (parse("añade pollo dentro de 3 días") as VoiceCommand.Add).expiry)
        assertEquals(today.plusMonths(2), (parse("añade jamón caduca en dos meses") as VoiceCommand.Add).expiry)
    }

    @Test
    fun `reads where to keep it`() {
        assertEquals(
            VoiceCommand.Add("Leche", 1, today.plusDays(1), StorageLocation.FRIDGE),
            parse("añade leche en la nevera caduca mañana"),
        )
        assertEquals(StorageLocation.FREEZER, (parse("mete dos pizzas en el congelador") as VoiceCommand.Add).location)
        assertEquals(StorageLocation.PANTRY, (parse("pon arroz en la despensa") as VoiceCommand.Add).location)
    }

    @Test
    fun `a dozen and half a dozen are numbers`() {
        assertEquals(VoiceCommand.Add("Huevos", 6, null, null), parse("he comprado media docena de huevos"))
        assertEquals(12, (parse("añade una docena de huevos") as VoiceCommand.Add).quantity)
    }

    @Test
    fun `adding without a date leaves it to choose`() {
        assertEquals(VoiceCommand.Add("Pan", 1, null, null), parse("añade pan"))
    }

    @Test
    fun `taking something out counts as eaten`() {
        assertEquals(VoiceCommand.Remove("yogur", 1, ConsumptionOutcome.EATEN), parse("quita un yogur de la nevera"))
        assertEquals(VoiceCommand.Remove("yogur de fresa", 1, ConsumptionOutcome.EATEN), parse("me he comido el yogur de fresa"))
        assertEquals(VoiceCommand.Remove("leches", 2, ConsumptionOutcome.EATEN), parse("Saca 2 leches."))
    }

    @Test
    fun `throwing something away counts as thrown`() {
        assertEquals(VoiceCommand.Remove("yogures", 2, ConsumptionOutcome.THROWN), parse("he tirado dos yogures"))
        assertEquals(VoiceCommand.Remove("pollo", 1, ConsumptionOutcome.THROWN), parse("quita el pollo que se ha puesto malo"))
    }

    @Test
    fun `a product and a date with no verb is an add`() {
        assertEquals(VoiceCommand.Add("Yogures", 4, LocalDate.of(2027, 12, 12), null), parse("4 yogures 12-12-2027"))
    }

    @Test
    fun `several products in one sentence are kept apart`() {
        assertEquals(
            listOf(
                VoiceCommand.Add("Leche", 1, today.plusDays(1), null),
                VoiceCommand.Add("Yogures", 2, today.plusDays(1), null),
            ),
            parseAll("añade leche y dos yogures caducan mañana"),
        )
        assertEquals(
            listOf(
                VoiceCommand.Add("Leche", 1, null, null),
                VoiceCommand.Add("Pan", 1, null, null),
                VoiceCommand.Add("Huevos", 6, null, null),
            ),
            parseAll("añade leche, pan y media docena de huevos"),
        )
    }

    @Test
    fun `a sentence heard on the phone`() {
        assertEquals(
            listOf(
                VoiceCommand.Add("Panettone", 1, LocalDate.of(2021, 12, 20), null),
                VoiceCommand.Add("Fanta", 1, LocalDate.of(2029, 12, 9), null),
            ),
            parseAll(
                "añade un panettone que caduca al 20 de diciembre 2021 y una Fanta de caduca el 9 de diciembre de 2029",
            ),
        )
    }

    @Test
    fun `one date or place said once is for all of them`() {
        val friday = LocalDate.of(2026, 12, 25)
        assertEquals(
            listOf(
                VoiceCommand.Add("Leche", 1, friday, null),
                VoiceCommand.Add("Yogures", 2, friday, null),
            ),
            parseAll("añade leche y dos yogures, caducan el viernes"),
        )
        assertEquals(
            listOf(StorageLocation.PANTRY, StorageLocation.PANTRY),
            parseAll("pon pan y arroz en la despensa").map { (it as VoiceCommand.Add).location },
        )
    }

    @Test
    fun `each product can have its own date`() {
        assertEquals(
            listOf(today.plusDays(1), LocalDate.of(2026, 12, 20)),
            parseAll("añade leche que caduca mañana y pan que caduca el 20 de diciembre")
                .map { (it as VoiceCommand.Add).expiry },
        )
        assertEquals(
            listOf(today.plusDays(1), null),
            parseAll("añade leche que caduca mañana y pan").map { (it as VoiceCommand.Add).expiry },
        )
    }

    @Test
    fun `several things can be taken out at once`() {
        assertEquals(
            listOf(
                VoiceCommand.Remove("yogur", 1, ConsumptionOutcome.EATEN),
                VoiceCommand.Remove("leche", 1, ConsumptionOutcome.EATEN),
            ),
            parseAll("quita un yogur y la leche"),
        )
    }

    @Test
    fun `a weekday is the next one to come`() {
        // 18 Dec 2026 is a Friday.
        assertEquals(LocalDate.of(2026, 12, 21), (parse("añade queso caduca el lunes") as VoiceCommand.Add).expiry)
        assertEquals(LocalDate.of(2026, 12, 25), (parse("añade queso caduca el viernes") as VoiceCommand.Add).expiry)
    }

    @Test
    fun `anything else is not understood`() {
        assertEquals(VoiceCommand.NotUnderstood, parse("hola qué tal"))
        assertEquals(VoiceCommand.NotUnderstood, parse("quita"))
        assertEquals(VoiceCommand.NotUnderstood, parse("añade 4"))
        assertEquals(VoiceCommand.NotUnderstood, parse(""))
    }
}
