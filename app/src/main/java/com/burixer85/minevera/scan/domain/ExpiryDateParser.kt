package com.burixer85.minevera.scan.domain

import java.time.DateTimeException
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

/**
 * Picks the expiry date out of the text lines OCR read from a label.
 *
 * Labels usually carry several dates (lot, production, expiry), so every date-like token is
 * collected first and then classified by the keywords around it. Day always comes before
 * month, as on Spanish packaging.
 */
class ExpiryDateParser @Inject constructor() {

    fun parse(lines: List<String>, today: LocalDate): ParsedDate? {
        val tokensByLine = lines.map(::findTokens)

        val allCandidates = lines.indices.flatMap { index ->
            val line = lines[index]
            tokensByLine[index].mapNotNull { token ->
                val date = token.date ?: return@mapNotNull null
                if (!isPlausible(date, today)) return@mapNotNull null
                when (classify(line, token.start, previousLine(lines, tokensByLine, index))) {
                    Role.DISCARDED -> null
                    Role.EXPIRY -> Candidate(date, hinted = true, fullDate = token.fullDate)
                    Role.UNKNOWN -> Candidate(date, hinted = false, fullDate = token.fullDate)
                }
            }
        }
        if (allCandidates.isEmpty()) return null
        // A day-precise date beats a month/year reading: "12.30" or "10.27 g" are times and decimals far more often.
        val candidates = allCandidates.filter { it.fullDate }.ifEmpty { allCandidates }

        val hinted = candidates.filter { it.hinted }
        if (hinted.isNotEmpty()) return ParsedDate(hinted.maxOf { it.date }, Confidence.HIGH)

        val distinct = candidates.map { it.date }.distinct()
        val confidence = if (distinct.size == 1) Confidence.HIGH else Confidence.LOW
        return ParsedDate(distinct.max(), confidence)
    }

    private data class Token(val start: Int, val end: Int, val date: LocalDate?, val fullDate: Boolean)

    private data class Candidate(val date: LocalDate, val hinted: Boolean, val fullDate: Boolean)

    private enum class Role { EXPIRY, DISCARDED, UNKNOWN }

    /** A keyword on the previous line only applies when that line holds no date of its own. */
    private fun previousLine(lines: List<String>, tokens: List<List<Token>>, index: Int): String? =
        if (index > 0 && tokens[index - 1].isEmpty()) lines[index - 1] else null

    private fun classify(line: String, tokenStart: Int, previousLine: String?): Role {
        val before = line.substring(0, tokenStart)
        if (LOT_BEFORE.containsMatchIn(before)) return Role.DISCARDED

        val lastExpiry = EXPIRY_HINT.findAll(before).lastOrNull()?.range?.last ?: -1
        val lastProduction = PRODUCTION_HINT.findAll(before).lastOrNull()?.range?.last ?: -1
        return when {
            lastProduction > lastExpiry -> Role.DISCARDED
            lastExpiry >= 0 -> Role.EXPIRY
            previousLine != null && PRODUCTION_HINT.containsMatchIn(previousLine) -> Role.DISCARDED
            previousLine != null && EXPIRY_HINT.containsMatchIn(previousLine) -> Role.EXPIRY
            else -> Role.UNKNOWN
        }
    }

    private fun isPlausible(date: LocalDate, today: LocalDate): Boolean =
        !date.isBefore(today.minusDays(365)) && !date.isAfter(today.plusYears(5))

    private fun findTokens(line: String): List<Token> {
        val tokens = mutableListOf<Token>()
        fun overlaps(range: IntRange) = tokens.any { range.first <= it.end && it.start <= range.last }

        for (match in FULL_NUMERIC.findAll(line)) {
            val (day, _, month, year) = match.destructured
            tokens += Token(match.range.first, match.range.last, dateOf(digits(year), digits(month), digits(day)), fullDate = true)
        }
        for (match in FULL_NAMED.findAll(line)) {
            if (overlaps(match.range)) continue
            val (day, month, year) = match.destructured
            tokens += Token(match.range.first, match.range.last, dateOf(year.toInt(), monthNumber(month), day.toInt()), fullDate = true)
        }
        for (match in MONTH_YEAR_NUMERIC.findAll(line)) {
            if (overlaps(match.range)) continue
            val (month, year) = match.destructured
            tokens += Token(match.range.first, match.range.last, endOfMonth(digits(year), digits(month)), fullDate = false)
        }
        for (match in MONTH_YEAR_NAMED.findAll(line)) {
            if (overlaps(match.range)) continue
            val (month, year) = match.destructured
            tokens += Token(match.range.first, match.range.last, endOfMonth(year.toInt(), monthNumber(month)), fullDate = false)
        }
        return tokens.sortedBy { it.start }
    }

    private fun dateOf(year: Int, month: Int, day: Int): LocalDate? = try {
        LocalDate.of(fullYear(year), month, day)
    } catch (_: DateTimeException) {
        null
    }

    private fun endOfMonth(year: Int, month: Int): LocalDate? = try {
        YearMonth.of(fullYear(year), month).atEndOfMonth()
    } catch (_: DateTimeException) {
        null
    }

    private fun fullYear(year: Int) = if (year < 100) 2000 + year else year

    /** Undo the usual OCR mix-ups between digits and look-alike letters. */
    private fun digits(text: String): Int = text
        .replace('O', '0').replace('o', '0')
        .replace('I', '1').replace('l', '1')
        .replace('S', '5').replace('B', '8')
        .toInt()

    private fun monthNumber(name: String): Int = MONTHS.getValue(name.uppercase())

    private companion object {
        /** A digit, or a letter OCR often reads in place of one. */
        const val D = "[0-9OoIlSB]"
        const val EDGE_BEFORE = "(?<![0-9A-Za-z])"
        const val EDGE_AFTER = "(?![0-9A-Za-z])"

        val MONTHS = mapOf(
            "ENE" to 1, "JAN" to 1, "FEB" to 2, "MAR" to 3, "ABR" to 4, "APR" to 4,
            "MAY" to 5, "JUN" to 6, "JUL" to 7, "AGO" to 8, "AUG" to 8,
            "SEP" to 9, "SEPT" to 9, "OCT" to 10, "NOV" to 11, "DIC" to 12, "DEC" to 12,
        )
        val MONTH_NAMES = MONTHS.keys.sortedByDescending { it.length }.joinToString("|")

        /** 12/01/27, 05-08-2027, 12.01.2027, 12 01 27 — the same separator twice. */
        val FULL_NUMERIC = Regex(
            "$EDGE_BEFORE($D{1,2})\\s*([/.\\-]|\\s)\\s*($D{1,2})\\s*\\2\\s*($D{4}|$D{2})$EDGE_AFTER"
        )

        /** 12 JAN 2027, 15ABR27, 03-MAR-27. */
        val FULL_NAMED = Regex(
            "$EDGE_BEFORE(\\d{1,2})\\s*[-./ ]?\\s*($MONTH_NAMES)\\s*[-./ ]?\\s*(\\d{4}|\\d{2})$EDGE_AFTER",
            RegexOption.IGNORE_CASE,
        )

        /** 03.2027, 12/26 — read as the last day of that month. */
        val MONTH_YEAR_NUMERIC = Regex(
            "(?<![0-9A-Za-z/.\\-])($D{1,2})\\s*[/.\\-]\\s*($D{4}|$D{2})(?![0-9A-Za-z/.\\-])"
        )

        /** MAR 2027, DIC-27. */
        val MONTH_YEAR_NAMED = Regex(
            "$EDGE_BEFORE($MONTH_NAMES)\\s*[-./ ]?\\s*(\\d{4}|\\d{2})$EDGE_AFTER",
            RegexOption.IGNORE_CASE,
        )

        val EXPIRY_HINT = Regex(
            "\\b(CAD|CADUCIDAD|CONSUMIR(\\s+PREFERENTEMENTE)?\\s+ANTES\\s+DEL?|EXP|BB|BEST\\s+BEFORE|USE\\s+BY)\\b",
            RegexOption.IGNORE_CASE,
        )
        val PRODUCTION_HINT = Regex(
            "\\b(FAB|FABRICACI[OÓ]N|ENV|ENVASADO|PROD|MFG|PKD|ELAB)\\b",
            RegexOption.IGNORE_CASE,
        )
        val LOT_BEFORE = Regex("\\b(L|LOT|LOTE)\\s*[:.]?\\s*$", RegexOption.IGNORE_CASE)
    }
}
