package com.waleve.player.presentation.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle

/**
 * The current text style with equal-width digits, so times like 2:41 → 2:42 and the sleep timer
 * don't jiggle sideways as they count. Keeps the app's font (a bare TextStyle() would drop it).
 */
val tabularNums: TextStyle
    @Composable @ReadOnlyComposable
    get() = LocalTextStyle.current.merge(TextStyle(fontFeatureSettings = "tnum"))
