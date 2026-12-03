package com.tomessa.miff.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Gradient tokens of design/design-system.md section 5 (Figma fill styles).

// The design system keeps the end of the title gradient at #d1d52c until the mockups are retouched.
private val gradientBrandTitleEnd = Color(0xFFD1D52C)

/** gradient/brand-title: headline text, horizontal, action blue to yellow-green. */
val GradientBrandTitle: Brush = Brush.horizontalGradient(listOf(colorActionPrimary, gradientBrandTitleEnd))

/**
 * gradient/auth-background: vertical, canvas color (stop at 17 %) to colorBgGradientEnd.
 * Open point: design-system.md writes "a 17 %"; read here as the position of the first color stop (Figma style),
 * not as an opacity. To confirm with the design owner.
 */
val GradientAuthBackground: Brush =
    Brush.verticalGradient(
        0f to colorBgCanvas,
        0.17f to colorBgCanvas,
        1f to colorBgGradientEnd,
    )

/**
 * Background of the offer screen (Paywall) and of the Miff+ card at the top of the Settings (decision of the PM, 2026-12-02: "the same gradient as the paywall"): vertical, from the canvas
 * colour to [colorBgGradientEnd], two stops with no intermediate one. ONE definition so that the two never drift apart.
 */
val GradientPaywallBackground: Brush = Brush.verticalGradient(listOf(colorBgCanvas, colorBgGradientEnd))

/**
 * Header of the Profile tab (mockup "profil"): the brand yellow-green at 30 % fading into the canvas colour. NOT a token of
 * design/design-system.md (the mockup draws it as an organic blob): approximated here, to confirm with the design owner.
 */
val GradientProfileHeader: Brush =
    Brush.verticalGradient(
        0f to colorBrandPrimary.copy(alpha = 0.30f),
        0.45f to colorBgCanvas,
        1f to colorBgCanvas,
    )
