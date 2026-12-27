package com.northfield.platemargin.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Light Palette: Prep Ticket & Stainless (>= 4.5:1 WCAG AA)
val TicketLightBackground = Color(0xFFF8F9FA)
val TicketLightSurfaceLow = Color(0xFFFFFFFF)
val TicketLightSurface = Color(0xFFF1F3F5)
val TicketLightSurfaceHigh = Color(0xFFE6E9EC)
val TicketLightOnSurface = Color(0xFF14171A)
val TicketLightOnSurfaceVariant = Color(0xFF495057)

val HerbPrimaryLight = Color(0xFF1F5E4B)
val HerbOnPrimaryLight = Color(0xFFFFFFFF)
val HerbPrimaryContainerLight = Color(0xFFD6EDE4)
val HerbOnPrimaryContainerLight = Color(0xFF0C3327)

val TerracottaSecondaryLight = Color(0xFFB23D1B)
val TerracottaOnSecondaryLight = Color(0xFFFFFFFF)
val TerracottaContainerLight = Color(0xFFFCE2D8)
val TerracottaOnContainerLight = Color(0xFF5C1906)
val BrandTerracottaStroke = Color(0xFFD95D39)

val SteelTertiaryLight = Color(0xFF3B4A59)
val SteelOnTertiaryLight = Color(0xFFFFFFFF)
val SteelContainerLight = Color(0xFFDDE5ED)
val SteelOnContainerLight = Color(0xFF16222E)

val ErrorLight = Color(0xFFBA1A1A)
val OnErrorLight = Color(0xFFFFFFFF)
val OutlineLight = Color(0xFF6C757D)
val OutlineVariantLight = Color(0xFFCED4DA)

// Dark Palette: Evening Pass & Cast Iron (>= 4.5:1 WCAG AA)
val CastDarkBackground = Color(0xFF14171A)
val CastDarkSurfaceLow = Color(0xFF1B2024)
val CastDarkSurface = Color(0xFF22282D)
val CastDarkSurfaceHigh = Color(0xFF2B3238)
val CastDarkOnSurface = Color(0xFFF1F3F5)
val CastDarkOnSurfaceVariant = Color(0xFFB8C0C8)

val HerbPrimaryDark = Color(0xFF6AD2AE)
val HerbOnPrimaryDark = Color(0xFF06291E)
val HerbPrimaryContainerDark = Color(0xFF154537)
val HerbOnPrimaryContainerDark = Color(0xFFBFEFE0)

val TerracottaSecondaryDark = Color(0xFFF28B6B)
val TerracottaOnSecondaryDark = Color(0xFF14171A)
val TerracottaContainerDark = Color(0xFF5F220F)
val TerracottaOnContainerDark = Color(0xFFFFDAD0)

val SteelTertiaryDark = Color(0xFFA8BACB)
val SteelOnTertiaryDark = Color(0xFF14171A)
val SteelContainerDark = Color(0xFF2A3642)
val SteelOnContainerDark = Color(0xFFD6E2EE)

val ErrorDark = Color(0xFFFFB4AB)
val OnErrorDark = Color(0xFF690005)
val OutlineDark = Color(0xFF8B949E)
val OutlineVariantDark = Color(0xFF363E46)

val PlateMarginLightColors = lightColorScheme(
    primary = HerbPrimaryLight,
    onPrimary = HerbOnPrimaryLight,
    primaryContainer = HerbPrimaryContainerLight,
    onPrimaryContainer = HerbOnPrimaryContainerLight,
    secondary = TerracottaSecondaryLight,
    onSecondary = TerracottaOnSecondaryLight,
    secondaryContainer = TerracottaContainerLight,
    onSecondaryContainer = TerracottaOnContainerLight,
    tertiary = SteelTertiaryLight,
    onTertiary = SteelOnTertiaryLight,
    tertiaryContainer = SteelContainerLight,
    onTertiaryContainer = SteelOnContainerLight,
    background = TicketLightBackground,
    onBackground = TicketLightOnSurface,
    surface = TicketLightBackground,
    onSurface = TicketLightOnSurface,
    surfaceVariant = TicketLightSurface,
    onSurfaceVariant = TicketLightOnSurfaceVariant,
    surfaceContainerLowest = TicketLightSurfaceLow,
    surfaceContainerLow = TicketLightSurfaceLow,
    surfaceContainer = TicketLightSurface,
    surfaceContainerHigh = TicketLightSurfaceHigh,
    surfaceContainerHighest = TicketLightSurfaceHigh,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = OnErrorLight,
)

val PlateMarginDarkColors = darkColorScheme(
    primary = HerbPrimaryDark,
    onPrimary = HerbOnPrimaryDark,
    primaryContainer = HerbPrimaryContainerDark,
    onPrimaryContainer = HerbOnPrimaryContainerDark,
    secondary = TerracottaSecondaryDark,
    onSecondary = TerracottaOnSecondaryDark,
    secondaryContainer = TerracottaContainerDark,
    onSecondaryContainer = TerracottaOnContainerDark,
    tertiary = SteelTertiaryDark,
    onTertiary = SteelOnTertiaryDark,
    tertiaryContainer = SteelContainerDark,
    onTertiaryContainer = SteelOnContainerDark,
    background = CastDarkBackground,
    onBackground = CastDarkOnSurface,
    surface = CastDarkBackground,
    onSurface = CastDarkOnSurface,
    surfaceVariant = CastDarkSurface,
    onSurfaceVariant = CastDarkOnSurfaceVariant,
    surfaceContainerLowest = CastDarkBackground,
    surfaceContainerLow = CastDarkSurfaceLow,
    surfaceContainer = CastDarkSurface,
    surfaceContainerHigh = CastDarkSurfaceHigh,
    surfaceContainerHighest = CastDarkSurfaceHigh,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = OnErrorDark,
)
