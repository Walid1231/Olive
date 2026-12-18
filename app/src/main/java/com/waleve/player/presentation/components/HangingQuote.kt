package com.waleve.player.presentation.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer

private const val OPENING = "“\"‘'«„‚「"
private const val CLOSING = "”\"’'»“」"

/**
 * Hanging punctuation: a line that opens with a quote mark is nudged left so the letters, not
 * the quote, line up. Centred text moves half the quote's width (a closing quote at the end
 * already balances it, so then nothing moves).
 */
@Composable
fun Modifier.hangQuote(text: String, style: TextStyle, centered: Boolean = false): Modifier {
    val first = text.firstOrNull()
    val hangs = first != null && first in OPENING &&
        !(centered && text.length > 1 && text.last() in CLOSING)
    val measurer = rememberTextMeasurer()
    val merged = LocalTextStyle.current.merge(style)
    val quoteW = remember(hangs, first, merged) {
        if (hangs) measurer.measure(first.toString(), merged).size.width else 0
    }
    if (quoteW == 0) return this
    val shift = if (centered) quoteW / 2 else quoteW
    return this.layout { measurable, constraints ->
        val p = measurable.measure(constraints)
        layout(p.width, p.height) { p.placeRelative(-shift, 0) }
    }
}
