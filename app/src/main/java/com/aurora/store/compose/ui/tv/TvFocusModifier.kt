/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.tv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * TV focus indicator modifier: animates scale, adds a highlighted border, and a subtle
 * background tint when an element receives D-pad focus on TV.
 */
fun Modifier.tvFocusable(
    shape: Shape = RoundedCornerShape(12.dp),
    borderWidth: Dp = 2.dp,
    focusedBorderColor: Color = Color.Unspecified,
    focusedScale: Float = 1.06f,
    isAlreadyFocusable: Boolean = true
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isFocused) focusedScale else 1f,
        label = "tvFocusScale"
    )
    val borderColor = if (focusedBorderColor != Color.Unspecified) {
        focusedBorderColor
    } else {
        MaterialTheme.colorScheme.primary
    }

    this
        .onFocusChanged { isFocused = it.isFocused || it.hasFocus }
        .scale(scale)
        .then(
            if (isFocused) {
                Modifier
                    .background(borderColor.copy(alpha = 0.18f), shape)
                    .border(borderWidth, borderColor, shape)
            } else {
                Modifier
            }
        )
        .then(if (isAlreadyFocusable) Modifier else Modifier.focusable())
}
