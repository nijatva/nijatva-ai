package ai.nijatva.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import ai.nijatva.app.data.Mode
import ai.nijatva.app.data.ThemeMode

val NijatvaDarkColors = darkColorScheme(
    primary = Color(0xFF22C55E),
    onPrimary = Color(0xFF06180D),
    primaryContainer = Color(0xFF143726),
    onPrimaryContainer = Color(0xFF9CF2BE),
    secondary = Color(0xFF3B82F6),
    onSecondary = Color(0xFF06152E),
    background = Color(0xFF0B0D13),
    surface = Color(0xFF14171F),
    surfaceVariant = Color(0xFF1A1E28),
    onSurface = Color(0xFFEEF1F7),
    onSurfaceVariant = Color(0xFFA8B0C2),
    outline = Color(0xFF2A2F3D),
    error = Color(0xFFF87171),
    onError = Color(0xFF2A0A0A),
)

val NijatvaLightColors = lightColorScheme(
    primary = Color(0xFF16A34A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF2563EB),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F7FB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF4F5FA),
    onSurface = Color(0xFF141826),
    onSurfaceVariant = Color(0xFF5B6479),
    outline = Color(0xFFCBD5E1),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
)

/** Accent colour of a mode. */
fun modeColor(mode: Mode): Color = when (mode) {
    Mode.AUTO -> Color(0xFF94A3B8)
    Mode.STUDY -> Color(0xFF22C55E)
    Mode.RESEARCH -> Color(0xFF3B82F6)
    Mode.THINKING -> Color(0xFF2DD4BF)
}

@Composable
fun NijatvaTheme(theme: ThemeMode, content: @Composable () -> Unit) {
    val colors = when (theme) {
        ThemeMode.DARK -> NijatvaDarkColors
        ThemeMode.LIGHT -> NijatvaLightColors
    }
    MaterialTheme(colorScheme = colors, typography = Typography(), content = content)
}
