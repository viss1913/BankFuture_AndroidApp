package com.example.ui.onboarding.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Formats an up-to-8-digit input ("DDMMYYYY") into "DD.MM.YYYY" with automatic dots.
 * Dots appear right after the 2nd (day) and 4th (month) digits so users never need to type dots manually.
 */
class DateDotsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.filter { it.isDigit() }.take(8)
        val formatted = buildString {
            for (i in digits.indices) {
                append(digits[i])
                if (i == 1 || i == 3) {
                    append('.')
                }
            }
        }

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clamped = offset.coerceIn(0, digits.length)
                return when {
                    clamped <= 1 -> clamped
                    clamped <= 3 -> clamped + 1
                    else -> clamped + 2
                }.coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clamped = offset.coerceIn(0, formatted.length)
                return when {
                    clamped <= 1 -> clamped
                    clamped <= 2 -> 2
                    clamped <= 4 -> clamped - 1
                    clamped <= 5 -> 4
                    else -> clamped - 2
                }.coerceIn(0, digits.length)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
