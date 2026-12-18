package com.burixer85.minevera.voice.domain

import com.burixer85.minevera.core.domain.model.ConsumptionOutcome
import com.burixer85.minevera.core.domain.model.StorageLocation
import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

/** What a spoken sentence asks for. */
sealed interface VoiceCommand {
    /** [expiry] and [location] are null when the sentence did not say them. */
    data class Add(val name: String, val quantity: Int, val expiry: LocalDate?, val location: StorageLocation?) : VoiceCommand
    data class Remove(val name: String, val quantity: Int, val outcome: ConsumptionOutcome) : VoiceCommand
    data object NotUnderstood : VoiceCommand
}

/**
 * Reads sentences like "añade 4 yogures, caducan el 12 de diciembre de 2027" or "quita un yogur
 * de la nevera". Each part that is understood (what to do, the date, the place, how many) is
 * taken out of the sentence; what is left is the product's name.
 */
fun parseVoiceCommand(text: String, today: LocalDate): VoiceCommand {
    var rest = text.lowercase(SPANISH)
        .replace(Regex("[,;:!?¿¡\"]"), " ")
        .replace(Regex("\\.(?=\\s|$)"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    val intent = INTENTS.firstNotNullOfOrNull { (regex, intent) ->
        regex.find(rest)?.let { rest = rest.substring(it.range.last + 1).trim(); intent }
    }

    var thrown = intent == Intent.THROW
    THROWN_HINT.find(rest)?.let { rest = rest.cut(it.range); thrown = true }

    var expiry: LocalDate? = null
    for (reader in DATE_READERS) {
        val match = reader.regex.find(rest) ?: continue
        expiry = reader.read(match, today) ?: continue
        rest = rest.cut(match.range)
        break
    }

    var location: StorageLocation? = null
    LOCATION.find(rest)?.let { location = PLACES.getValue(it.groupValues[1]); rest = rest.cut(it.range) }

    rest = rest.replace(DATE_WORDS, " ").squeeze()

    var quantity = 1
    QUANTITY.find(rest)?.let { match ->
        quantity = match.groupValues[1].let { it.toIntOrNull() ?: NUMBERS.getValue(it) }
        rest = rest.substring(match.range.last + 1).trim()
    }
    val name = rest.replace(LEADING_ARTICLE, "").replace(TRAILING_LINKS, "").trim()

    if (name.isEmpty() || quantity !in 1..MAX_QUANTITY) return VoiceCommand.NotUnderstood
    return when {
        intent == Intent.ADD || (intent == null && expiry != null) ->
            VoiceCommand.Add(name.replaceFirstChar { it.titlecase(SPANISH) }, quantity, expiry, location)
        intent == Intent.REMOVE || intent == Intent.THROW ->
            VoiceCommand.Remove(name, quantity, if (thrown) ConsumptionOutcome.THROWN else ConsumptionOutcome.EATEN)
        else -> VoiceCommand.NotUnderstood
    }
}

private enum class Intent { ADD, REMOVE, THROW }

private class DateReader(val regex: Regex, val read: (MatchResult, LocalDate) -> LocalDate?)

private val SPANISH = Locale.forLanguageTag("es-ES")
private const val MAX_QUANTITY = 99

/** Word edges that also work for accented letters, where `\b` does not. */
private const val START = "(?<![\\p{L}\\d])"
private const val END = "(?![\\p{L}\\d])"

private val NUMBERS = mapOf(
    "un" to 1, "uno" to 1, "una" to 1, "primero" to 1, "dos" to 2, "un par de" to 2, "tres" to 3, "cuatro" to 4,
    "cinco" to 5, "seis" to 6, "media docena de" to 6, "media docena" to 6, "siete" to 7, "ocho" to 8,
    "nueve" to 9, "diez" to 10, "once" to 11, "doce" to 12, "una docena de" to 12, "una docena" to 12,
    "docena de" to 12, "trece" to 13, "catorce" to 14, "quince" to 15, "veinte" to 20, "treinta" to 30,
)

private val MONTHS = mapOf(
    "enero" to 1, "febrero" to 2, "marzo" to 3, "abril" to 4, "mayo" to 5, "junio" to 6, "julio" to 7,
    "agosto" to 8, "septiembre" to 9, "setiembre" to 9, "octubre" to 10, "noviembre" to 11, "diciembre" to 12,
)

private val PLACES = mapOf(
    "nevera" to StorageLocation.FRIDGE, "frigo" to StorageLocation.FRIDGE,
    "frigorífico" to StorageLocation.FRIDGE, "frigorifico" to StorageLocation.FRIDGE,
    "congelador" to StorageLocation.FREEZER, "despensa" to StorageLocation.PANTRY,
    "armario" to StorageLocation.PANTRY,
)

private fun alternatives(words: Collection<String>) =
    words.sortedByDescending { it.length }.joinToString("|") { Regex.escape(it) }

private val NUMBER = "\\d{1,2}|${alternatives(NUMBERS.keys)}"
private val MONTH = alternatives(MONTHS.keys)

private fun verbs(vararg words: String) = Regex("^(?:por favor |oye )?(?:${alternatives(words.toList())})$END")

private val INTENTS = listOf(
    verbs("tira", "tirar", "he tirado", "hemos tirado", "tiré", "tiramos") to Intent.THROW,
    verbs(
        "añade", "añádeme", "añadir", "agrega", "agregar", "mete", "meter", "pon", "apunta", "guarda",
        "he comprado", "hemos comprado", "compré", "he traído",
    ) to Intent.ADD,
    verbs(
        "quita", "quítame", "quitar", "saca", "sacar", "elimina", "borra", "me he comido", "he comido",
        "nos hemos comido", "me comí", "comí", "me he bebido", "he bebido", "gasta", "he gastado", "gasté",
        "he usado", "usé", "se ha acabado", "se han acabado", "se acabó",
    ) to Intent.REMOVE,
)

private val THROWN_HINT = Regex(
    "$START(?:(?:que |porque )?(?:se (?:ha|han) puesto|está|están|estaba|estaban) " +
        "(?:malo|mala|malos|malas|pocho|pocha|pochos|pochas|podrido|podrida)|a la basura|" +
        "caducado|caducada|caducados|caducadas)$END",
)

private val DATE_READERS = listOf(
    DateReader(Regex("$START(\\d{1,2}) ?([-/.]) ?(\\d{1,2}) ?\\2 ?(\\d{2}|\\d{4})$END")) { m, _ ->
        dateOf(fullYear(m.groupValues[4].toInt()), m.groupValues[3].toInt(), m.groupValues[1].toInt())
    },
    DateReader(Regex("$START(\\d{1,2}) (\\d{1,2}) (\\d{4})$END")) { m, _ ->
        dateOf(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt())
    },
    DateReader(Regex("$START($NUMBER) de ($MONTH)(?: (?:de |del )?(\\d{4}))?$END")) { m, today ->
        val day = m.groupValues[1].let { it.toIntOrNull() ?: NUMBERS.getValue(it) }
        val month = MONTHS.getValue(m.groupValues[2])
        val year = m.groupValues[3].toIntOrNull()
        if (year != null) dateOf(year, month, day)
        else dateOf(today.year, month, day)?.let { if (it < today) dateOf(today.year + 1, month, day) else it }
    },
    DateReader(Regex("$START($MONTH) (?:de |del )?(\\d{4})$END")) { m, _ ->
        YearMonth.of(m.groupValues[2].toInt(), MONTHS.getValue(m.groupValues[1])).atEndOfMonth()
    },
    DateReader(Regex("$START(?:en|dentro de) ($NUMBER) (días?|semanas?|mes|meses|años?)$END")) { m, today ->
        val amount = m.groupValues[1].let { it.toIntOrNull() ?: NUMBERS.getValue(it) }.toLong()
        when (m.groupValues[2].first()) {
            'd' -> today.plusDays(amount)
            's' -> today.plusWeeks(amount)
            'm' -> today.plusMonths(amount)
            else -> today.plusYears(amount)
        }
    },
    DateReader(Regex("${START}pasado mañana$END")) { _, today -> today.plusDays(2) },
    DateReader(Regex("${START}mañana$END")) { _, today -> today.plusDays(1) },
    DateReader(Regex("${START}hoy$END")) { _, today -> today },
)

private val LOCATION = Regex("$START(?:en|a|al|de|del) (?:la |el )?(${alternatives(PLACES.keys)})$END")

/** Words that only introduce the date: "que caducan el", "con fecha", "fecha de caducidad"... */
private val DATE_WORDS = Regex(
    "$START(?:(?:que )?(?:caducan|caduca|vencen|vence)|(?:con )?fecha(?: de caducidad)?|" +
        "(?:con )?caducidad)(?: (?:el|en|a|para|del|de))?$END",
)

private val QUANTITY = Regex("^($NUMBER|\\d+)$END")
private val LEADING_ARTICLE = Regex("^(?:el|la|los|las|lo|unos|unas) ")
private val TRAILING_LINKS = Regex("(?: (?:el|la|los|las|en|a|de|del|para|hasta|y|que))+$")

private fun String.cut(range: IntRange) = (substring(0, range.first) + " " + substring(range.last + 1)).squeeze()

private fun String.squeeze() = replace(Regex("\\s+"), " ").trim()

private fun fullYear(year: Int) = if (year < 100) 2000 + year else year

private fun dateOf(year: Int, month: Int, day: Int): LocalDate? =
    try { LocalDate.of(year, month, day) } catch (_: DateTimeException) { null }
