package com.example.deepfocus.ui.today

import androidx.annotation.StringRes
import com.example.deepfocus.R

const val MAX_TITLE_LENGTH = 40
val MINUTES_RANGE = 1..600

// What can be wrong with a target the user typed. Each error points at its text in strings.xml.
enum class TaskInputError(@StringRes val messageRes: Int) {
    TITLE_BLANK(R.string.error_title_blank),
    TITLE_TOO_LONG(R.string.error_title_too_long),
    MINUTES_INVALID(R.string.error_minutes_invalid),
}

// Returns null when the input is fine, otherwise the first problem found.
// minutes is null when the text was not a number (toIntOrNull() gave null).
fun validateTask(title: String, minutes: Int?): TaskInputError? {
    val cleanTitle = title.trim()
    return when {
        cleanTitle.isEmpty() -> TaskInputError.TITLE_BLANK
        cleanTitle.length > MAX_TITLE_LENGTH -> TaskInputError.TITLE_TOO_LONG
        minutes == null || minutes !in MINUTES_RANGE -> TaskInputError.MINUTES_INVALID
        else -> null
    }
}
