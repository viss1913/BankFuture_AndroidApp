package com.example.ui.onboarding.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Displays integer digits grouped in threes with spaces (e.g. "1000000" -> "1 000 000")
 * while keeping the underlying state strictly digits-only.
 */
class ThousandSeparatorVisualTransformation(
    private val separator: Char = ' '
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty() || raw.any { !it.isDigit() }) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val n = raw.length
        val formattedBuilder = StringBuilder(n + n / 3)
        val origToTrans = IntArray(n + 1)
        val transToOrig = ArrayList<Int>(n + n / 3 + 1)

        for (i in 0 until n) {
            if (i > 0 && (n - i) % 3 == 0) {
                formattedBuilder.append(separator)
                transToOrig.add(i)
            }
            origToTrans[i] = formattedBuilder.length
            formattedBuilder.append(raw[i])
            transToOrig.add(i)
        }
        origToTrans[n] = formattedBuilder.length
        transToOrig.add(n)

        val formatted = formattedBuilder.toString()
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return origToTrans[offset.coerceIn(0, n)]
            }

            override fun transformedToOriginal(offset: Int): Int {
                return transToOrig[offset.coerceIn(0, formatted.length)]
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}
