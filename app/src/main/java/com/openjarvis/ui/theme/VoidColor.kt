package com.openjarvis.ui.theme

import androidx.compose.ui.graphics.Color

object VoidColor {
    // Compatibility aliases used by the original VOID settings and dashboard.
    val Void50 = Color(0xFFF8F7FF)
    val Void100 = Color(0xFFEFEDFF)
    val Void600 = Color(0xFF6B55E8)
    val Void950 = Color(0xFF1E124B)
    val VioletDim = Color(0x446B55E8)

    // ── Deep space palette ──
    val VoidBlack = Color(0xFF05060A)
    val VoidDeep = Color(0xFF0A0B12)
    val VoidSurface = Color(0xFF0F121A)
    val VoidSurface2 = Color(0xFF141828)
    val Void800 = Color(0xFF1A1E2E)
    val Void900 = Color(0xFF1A1E2E)

    // ── Neon accents ──
    val Cyan = Color(0xFF00F2FF)
    val CyanDim = Color(0xFF00F2FF).copy(alpha = 0.3f)
    val CyanSoft = Color(0xFF00F2FF).copy(alpha = 0.1f)
    val Violet = Color(0xFF7B2CBF)
    val Green = Color(0xFF00E096)
    val Red = Color(0xFFFF4757)
    val Amber = Color(0xFFFFB800)

    // ── Text ──
    val TextPrimary = Color(0xFFF0EFFF)
    val TextSecondary = Color(0xFFB8B5D0)
    val TextDisabled = Color(0xFF7A7699)

    // ── Borders ──
    val BorderSubtle = Color(0xFF2A2E42)
    val BorderGlow = Color(0xFF00F2FF).copy(alpha = 0.4f)
    val BorderGlowDim = Color(0xFF00F2FF).copy(alpha = 0.15f)
    val SurfaceGlow = Color(0xFF00F2FF).copy(alpha = 0.05f)
}
