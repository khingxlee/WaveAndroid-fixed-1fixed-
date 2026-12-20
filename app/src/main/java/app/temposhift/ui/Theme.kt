package app.temposhift.ui

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.temposhift.R
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.CompositionLocalProvider
import app.temposhift.player.PlayerState

/** Creato Display, the same typeface as the desktop app: the weights the app uses, plus the italic for artist names. */
val CreatoDisplay = FontFamily(
    Font(R.font.creato_display_regular, FontWeight.Normal),
    Font(R.font.creato_display_regular_italic, FontWeight.Normal, FontStyle.Italic),
    Font(R.font.creato_display_medium, FontWeight.Medium),
    // the desktop app uses the bold file for both semi-bold (600) and bold (700)
    Font(R.font.creato_display_bold, FontWeight.SemiBold),
    Font(R.font.creato_display_bold, FontWeight.Bold),
    Font(R.font.creato_display_extra_bold, FontWeight.ExtraBold)
)

private fun TextStyle.creato() = copy(fontFamily = CreatoDisplay)

/** Every text style of the app uses Creato Display (sizes and weights stay as Material defines them). */
private val AppTypography: Typography = Typography().let { t ->
    Typography(
        displayLarge = t.displayLarge.creato(), displayMedium = t.displayMedium.creato(), displaySmall = t.displaySmall.creato(),
        headlineLarge = t.headlineLarge.creato(), headlineMedium = t.headlineMedium.creato(), headlineSmall = t.headlineSmall.creato(),
        titleLarge = t.titleLarge.creato(), titleMedium = t.titleMedium.creato(), titleSmall = t.titleSmall.creato(),
        bodyLarge = t.bodyLarge.creato(), bodyMedium = t.bodyMedium.creato(), bodySmall = t.bodySmall.creato(),
        labelLarge = t.labelLarge.creato(), labelMedium = t.labelMedium.creato(), labelSmall = t.labelSmall.creato()
    )
}

/** The 8 accent colours offered for the dark and light themes. */
val PAL_DARK = listOf(
    Color(0xFF6FDC9C), Color(0xFF22C55E), Color(0xFF7FBFFF), Color(0xFF3B82F6),
    Color(0xFFA78BFA), Color(0xFFF472B6), Color(0xFFFB923C), Color(0xFFFACC15)
)
val PAL_LIGHT = listOf(
    Color(0xFF2E7D52), Color(0xFF16A34A), Color(0xFF2F80ED), Color(0xFF1D4ED8),
    Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFFEA580C), Color(0xFFCA8A04)
)

var BG by mutableStateOf(Color(0xFF0F1A15))
var PANEL by mutableStateOf(Color(0xFF16251E))
var ACCENT by mutableStateOf(PAL_DARK[0])
var TEXT by mutableStateOf(Color(0xFFE6F0EA))
var DIM by mutableStateOf(Color(0xFF86A394))
var IS_DARK by mutableStateOf(true)

/** Reduced visual effects: no live blur behind panels or on lyric lines. Switched on by the setting, or by Automatic on a weak phone / in battery saver. */
var LITE_FX by mutableStateOf(false)

private fun deviceStruggles(ctx: Context): Boolean {
    val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return (am?.isLowRamDevice == true) || (pm?.isPowerSaveMode == true)
}

/** Colour for icons drawn on top of the accent colour. */
val ON_ACCENT: Color get() = if (IS_DARK) BG else Color.White

/** Works out the colours for the chosen theme and applies them app-wide. Only changes what is different. */
fun applyTheme(mode: Int, systemDark: Boolean, darkGreen: Boolean, amoled: Boolean, accentDark: Int, accentLight: Int) {
    val dark = mode == 0 || (mode == 2 && systemDark)
    val bg: Color
    val panel: Color
    val text: Color
    val dim: Color
    val accent: Color
    if (!dark) {
        bg = Color(0xFFF3F7F4); panel = Color(0xFFFFFFFF); text = Color(0xFF16231B); dim = Color(0xFF5B6B62)
        accent = PAL_LIGHT[accentLight.coerceIn(0, PAL_LIGHT.lastIndex)]
    } else {
        accent = PAL_DARK[accentDark.coerceIn(0, PAL_DARK.lastIndex)]
        text = if (darkGreen) Color(0xFFE6F0EA) else Color(0xFFEDEEFA)
        dim = if (darkGreen) Color(0xFF86A394) else Color(0xFF9EA0C8)
        if (amoled) { bg = Color(0xFF000000); panel = Color(0xFF0C0C0C) }
        else if (darkGreen) { bg = Color(0xFF0F1A15); panel = Color(0xFF16251E) }
        else { bg = Color(0xFF0E0F26); panel = Color(0xFF181B44) }
    }
    if (BG != bg) BG = bg
    if (PANEL != panel) PANEL = panel
    if (TEXT != text) TEXT = text
    if (DIM != dim) DIM = dim
    if (ACCENT != accent) ACCENT = accent
    if (IS_DARK != dark) IS_DARK = dark
}

@Composable
fun AppTheme(state: PlayerState, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    applyTheme(state.themeMode, systemDark, state.darkGreen, state.amoled, state.accentDarkIdx, state.accentLightIdx)
    val appCtx = LocalContext.current
    val lite = state.effects == 2 || (state.effects == 0 && deviceStruggles(appCtx))
    if (LITE_FX != lite) LITE_FX = lite

    // status / navigation bar icons follow the theme
    val activity = LocalContext.current as? ComponentActivity
    val dark = IS_DARK
    LaunchedEffect(dark) {
        val transparent = android.graphics.Color.TRANSPARENT
        activity?.enableEdgeToEdge(
            statusBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent),
            navigationBarStyle = if (dark) SystemBarStyle.dark(transparent) else SystemBarStyle.light(transparent, transparent)
        )
    }

    val scheme = if (dark) {
        darkColorScheme(
            primary = ACCENT, onPrimary = Color(0xFF062014),
            background = BG, onBackground = TEXT,
            surface = BG, onSurface = TEXT, onSurfaceVariant = DIM,
            surfaceVariant = PANEL, secondaryContainer = PANEL
        )
    } else {
        lightColorScheme(
            primary = ACCENT, onPrimary = Color.White,
            background = BG, onBackground = TEXT,
            surface = BG, onSurface = TEXT, onSurfaceVariant = DIM,
            surfaceVariant = PANEL, secondaryContainer = PANEL
        )
    }
    // follow the phone's font-size setting, but only up to 150%: beyond that, fixed-size controls would be crushed
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(1.5f))) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            shapes = Shapes(extraSmall = RoundedCornerShape(18.dp)),
            content = content
        )
    }
}
