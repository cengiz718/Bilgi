package com.bilgebahce.core.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * Unified touch (>= 48dp) and TV D-pad modifier with a visible focus ring.
 *
 * Enter / DPad-center activation is handled by [clickable] itself, so the click
 * is delivered exactly once (no manual key handler that could double-fire).
 */
fun Modifier.adaptiveClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (isFocused) 1.05f else 1.0f, label = "focusScale")
    val borderStroke = if (isFocused) BorderStroke(4.dp, BilgeColors.FocusGold) else BorderStroke(1.dp, Color.Transparent)

    this
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .scale(scale)
        .border(borderStroke, RoundedCornerShape(18.dp))
        .onFocusChanged { isFocused = it.isFocused }
        .focusable(enabled = enabled)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
}
