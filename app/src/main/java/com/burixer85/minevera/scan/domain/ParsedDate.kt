package com.burixer85.minevera.scan.domain

import java.time.LocalDate

/** LOW means the app should ask the user to double-check the date before saving. */
enum class Confidence { HIGH, LOW }

data class ParsedDate(val date: LocalDate, val confidence: Confidence)
