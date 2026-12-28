package com.aihub.app

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * AI HUB's shared dark palette. Kept in the app package so the existing
 * Material 3 call sites use the branded palette without changing feature logic.
 */
fun darkColorScheme(): ColorScheme = androidx.compose.material3.darkColorScheme(
    primary = Color(0xFF27DDF5),
    onPrimary = Color(0xFF00131B),
    primaryContainer = Color(0xFF073C55),
    onPrimaryContainer = Color(0xFFB8F4FF),
    secondary = Color(0xFF7890FF),
    onSecondary = Color(0xFF07102E),
    secondaryContainer = Color(0xFF202F70),
    onSecondaryContainer = Color(0xFFDCE2FF),
    tertiary = Color(0xFFD18AF7),
    onTertiary = Color(0xFF2B0A3B),
    background = Color(0xFF050B1D),
    onBackground = Color(0xFFEAF2FF),
    surface = Color(0xFF0B1530),
    onSurface = Color(0xFFEAF2FF),
    surfaceVariant = Color(0xFF172545),
    onSurfaceVariant = Color(0xFFB8C7E3),
    outline = Color(0xFF536787),
    outlineVariant = Color(0xFF293B5D),
    error = Color(0xFFFF6B83)
)
