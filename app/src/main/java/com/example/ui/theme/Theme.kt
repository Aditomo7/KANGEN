package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.AppBackdropStyle
import com.example.data.AppThemeMode

@Immutable
data class KangenColors(
    val isDark: Boolean,
    val canvas: Color,
    val card: Color,
    val softButter: Color,
    val softPeach: Color,
    val ink: Color,
    val mutedInk: Color,
    val subtleInk: Color,
    val border: Color,
    val shadow: Color,
    val tangerine: Color,
    val tangerinePressed: Color,
    val tangerineSoft: Color,
    val tangerineDeep: Color,
    val mint: Color,
    val mintSoft: Color,
    val mintDeep: Color,
    val sky: Color,
    val skySoft: Color,
    val skyDeep: Color,
    val sunny: Color,
    val sunnySoft: Color,
    val sunnyDeep: Color,
    val error: Color,
    val errorSoft: Color,
    val onAccent: Color
)

val LightKangenColors = KangenColors(
    isDark = false,
    canvas = WarmCream,
    card = CrispWhite,
    softButter = SoftButter,
    softPeach = SoftPeachCream,
    ink = EspressoInk,
    mutedInk = WarmCocoaMuted,
    subtleInk = WarmCocoaLight,
    border = WarmSandBorder,
    shadow = WarmSandShadow,
    tangerine = TangerineCoral,
    tangerinePressed = TangerinePressed,
    tangerineSoft = TangerineSoft,
    tangerineDeep = TangerineDeep,
    mint = FreshMint,
    mintSoft = FreshMintSoft,
    mintDeep = FreshMintDeep,
    sky = SkyCerulean,
    skySoft = SkySoft,
    skyDeep = SkyDeep,
    sunny = SunnyYellow,
    sunnySoft = SunnyYellowSoft,
    sunnyDeep = SunnyYellowDeep,
    error = CoralRedError,
    errorSoft = CoralRedSoft,
    onAccent = CrispWhite
)

val DarkKangenColors = KangenColors(
    isDark = true,
    canvas = NightEspressoCanvas,
    card = NightCardSurface,
    softButter = NightWarmButter,
    softPeach = NightPeachSurface,
    ink = NightIvoryInk,
    mutedInk = NightOatMuted,
    subtleInk = NightOatSubtle,
    border = NightSandBorder,
    shadow = NightSandShadow,
    tangerine = NightTangerine,
    tangerinePressed = NightTangerinePressed,
    tangerineSoft = NightTangerineSoft,
    tangerineDeep = NightTangerineOnSoft,
    mint = NightMint,
    mintSoft = NightMintSoft,
    mintDeep = NightMintOnSoft,
    sky = NightSky,
    skySoft = NightSkySoft,
    skyDeep = NightSkyOnSoft,
    sunny = NightSun,
    sunnySoft = NightSunSoft,
    sunnyDeep = NightSunOnSoft,
    error = NightCoralError,
    errorSoft = NightCoralSoft,
    onAccent = CrispWhite
)

val LocalKangenColors = staticCompositionLocalOf { LightKangenColors }
val LocalKangenBackdropStyle = staticCompositionLocalOf { AppBackdropStyle.SURAT_SENJA }

object KangenTheme {
    val colors: KangenColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKangenColors.current

    val backdropStyle: AppBackdropStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalKangenBackdropStyle.current
}

private val KangenSunnyColorScheme = lightColorScheme(
    primary = TangerineCoral,
    onPrimary = CrispWhite,
    primaryContainer = TangerineSoft,
    onPrimaryContainer = TangerineDeep,
    secondary = SkyCerulean,
    onSecondary = CrispWhite,
    secondaryContainer = SkySoft,
    onSecondaryContainer = SkyDeep,
    tertiary = FreshMint,
    onTertiary = CrispWhite,
    tertiaryContainer = FreshMintSoft,
    onTertiaryContainer = FreshMintDeep,
    background = WarmCream,
    onBackground = EspressoInk,
    surface = CrispWhite,
    onSurface = EspressoInk,
    surfaceVariant = SoftButter,
    onSurfaceVariant = WarmCocoaMuted,
    surfaceContainerLowest = CrispWhite,
    surfaceContainerLow = WarmCream,
    surfaceContainer = SoftButter,
    surfaceContainerHigh = SoftPeachCream,
    outline = WarmSandBorder,
    outlineVariant = WarmSandBorder.copy(alpha = 0.65f),
    error = CoralRedError,
    onError = CrispWhite,
    errorContainer = CoralRedSoft,
    onErrorContainer = CoralRedError
)

private val KangenNightColorScheme = darkColorScheme(
    primary = NightTangerine,
    onPrimary = CrispWhite,
    primaryContainer = NightTangerineSoft,
    onPrimaryContainer = NightTangerineOnSoft,
    secondary = NightSky,
    onSecondary = CrispWhite,
    secondaryContainer = NightSkySoft,
    onSecondaryContainer = NightSkyOnSoft,
    tertiary = NightMint,
    onTertiary = CrispWhite,
    tertiaryContainer = NightMintSoft,
    onTertiaryContainer = NightMintOnSoft,
    background = NightEspressoCanvas,
    onBackground = NightIvoryInk,
    surface = NightCardSurface,
    onSurface = NightIvoryInk,
    surfaceVariant = NightWarmButter,
    onSurfaceVariant = NightOatMuted,
    surfaceContainerLowest = NightEspressoCanvas,
    surfaceContainerLow = NightCardSurface,
    surfaceContainer = NightWarmButter,
    surfaceContainerHigh = NightPeachSurface,
    outline = NightSandBorder,
    outlineVariant = NightSandBorder.copy(alpha = 0.7f),
    error = NightCoralError,
    onError = CrispWhite,
    errorContainer = NightCoralSoft,
    onErrorContainer = NightCoralError
)

val KangenShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun KangenTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    backdropStyle: AppBackdropStyle = AppBackdropStyle.SURAT_SENJA,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val target = if (isDark) DarkKangenColors else LightKangenColors
    val animSpec = tween<Color>(durationMillis = 280)

    val animatedColors = KangenColors(
        isDark = isDark,
        canvas = animateColorAsState(target.canvas, animSpec, label = "k_canvas").value,
        card = animateColorAsState(target.card, animSpec, label = "k_card").value,
        softButter = animateColorAsState(target.softButter, animSpec, label = "k_butter").value,
        softPeach = animateColorAsState(target.softPeach, animSpec, label = "k_peach").value,
        ink = animateColorAsState(target.ink, animSpec, label = "k_ink").value,
        mutedInk = animateColorAsState(target.mutedInk, animSpec, label = "k_muted").value,
        subtleInk = animateColorAsState(target.subtleInk, animSpec, label = "k_subtle").value,
        border = animateColorAsState(target.border, animSpec, label = "k_border").value,
        shadow = animateColorAsState(target.shadow, animSpec, label = "k_shadow").value,
        tangerine = animateColorAsState(target.tangerine, animSpec, label = "k_tang").value,
        tangerinePressed = animateColorAsState(target.tangerinePressed, animSpec, label = "k_tang_p").value,
        tangerineSoft = animateColorAsState(target.tangerineSoft, animSpec, label = "k_tang_s").value,
        tangerineDeep = animateColorAsState(target.tangerineDeep, animSpec, label = "k_tang_d").value,
        mint = animateColorAsState(target.mint, animSpec, label = "k_mint").value,
        mintSoft = animateColorAsState(target.mintSoft, animSpec, label = "k_mint_s").value,
        mintDeep = animateColorAsState(target.mintDeep, animSpec, label = "k_mint_d").value,
        sky = animateColorAsState(target.sky, animSpec, label = "k_sky").value,
        skySoft = animateColorAsState(target.skySoft, animSpec, label = "k_sky_s").value,
        skyDeep = animateColorAsState(target.skyDeep, animSpec, label = "k_sky_d").value,
        sunny = animateColorAsState(target.sunny, animSpec, label = "k_sun").value,
        sunnySoft = animateColorAsState(target.sunnySoft, animSpec, label = "k_sun_s").value,
        sunnyDeep = animateColorAsState(target.sunnyDeep, animSpec, label = "k_sun_d").value,
        error = animateColorAsState(target.error, animSpec, label = "k_err").value,
        errorSoft = animateColorAsState(target.errorSoft, animSpec, label = "k_err_s").value,
        onAccent = target.onAccent
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(isDark) {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    CompositionLocalProvider(
        LocalKangenColors provides animatedColors,
        LocalKangenBackdropStyle provides backdropStyle
    ) {
        MaterialTheme(
            colorScheme = if (isDark) KangenNightColorScheme else KangenSunnyColorScheme,
            typography = KangenTypography,
            shapes = KangenShapes,
            content = content
        )
    }
}
