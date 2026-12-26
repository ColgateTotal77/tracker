package com.colgateTotal77.tracker.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.colgateTotal77.tracker.R

private val NotoSans = FontFamily(
    Font(R.font.noto_sans_regular, FontWeight.Normal),
    Font(R.font.noto_sans_medium, FontWeight.Medium),
    Font(R.font.noto_sans_bold, FontWeight.Bold),
    Font(R.font.noto_sans_italic, FontWeight.Normal, FontStyle.Italic),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2F7A4B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F0DE),
    onPrimaryContainer = Color(0xFF0A2A17),
    secondaryContainer = Color(0xFFE3EEE6),
    onSecondaryContainer = Color(0xFF14261B),
    tertiary = Color(0xFF4F7F86),
    tertiaryContainer = Color(0xFFD5E8EB),
    onTertiaryContainer = Color(0xFF0F2F34),
    background = Color(0xFFF1F6F2),
    surface = Color.White,
    surfaceVariant = Color(0xFFE3EEE6),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainerHighest = Color(0xFFE3EEE6),
)

private val DarkColors = darkColorScheme()

data class ChartColors(val fill: Color, val gray: Color)

private val LightChartColors = ChartColors(
    fill = Color(0xFF74BD8D),
    gray = Color(0xFF9AA59E),
)

val LocalChartColors = staticCompositionLocalOf { LightChartColors }

enum class ThemeMode(val themeRes: Int) {
    Light(R.string.theme_light),
    Dark(R.string.theme_dark)
}

@Composable
fun Theme(
    theme: ThemeMode = ThemeMode.Light,
    content: @Composable () -> Unit,
) {
    val colorScheme = when (theme) {
        ThemeMode.Light -> LightColors
        ThemeMode.Dark -> DarkColors
    }

    val chartColors = when (theme) {
        ThemeMode.Light -> LightChartColors
        ThemeMode.Dark -> LightChartColors.copy(fill = colorScheme.primary)
    }

    val dimensions = Dimensions()
    val shape = RoundedCornerShape(dimensions.cornerRadius)
    val shapes = Shapes(
        extraSmall = shape,
        small = shape,
        medium = shape,
        large = shape,
        extraLarge = shape,
    )
    val typography = Typography().let { defaults ->
        Typography(
            displayLarge = defaults.displayLarge.copy(fontFamily = NotoSans),
            displayMedium = defaults.displayMedium.copy(fontFamily = NotoSans),
            displaySmall = defaults.displaySmall.copy(fontFamily = NotoSans),
            headlineLarge = defaults.headlineLarge.copy(fontFamily = NotoSans),
            headlineMedium = defaults.headlineMedium.copy(fontFamily = NotoSans),
            headlineSmall = defaults.headlineSmall.copy(fontFamily = NotoSans),
            titleLarge = defaults.titleLarge.copy(fontFamily = NotoSans),
            titleMedium = defaults.titleMedium.copy(fontFamily = NotoSans),
            titleSmall = defaults.titleSmall.copy(fontFamily = NotoSans),
            bodyLarge = defaults.bodyLarge.copy(fontFamily = NotoSans),
            bodyMedium = defaults.bodyMedium.copy(fontFamily = NotoSans),
            bodySmall = defaults.bodySmall.copy(fontFamily = NotoSans),
            labelLarge = defaults.labelLarge.copy(fontFamily = NotoSans),
            labelMedium = defaults.labelMedium.copy(fontFamily = NotoSans),
            labelSmall = defaults.labelSmall.copy(fontFamily = NotoSans),
        )
    }

    MaterialTheme(colorScheme, shapes = shapes, typography = typography) {
        CompositionLocalProvider(
            LocalDimensions provides dimensions,
            LocalChartColors provides chartColors,
        ) {
            content()
        }
    }
}
