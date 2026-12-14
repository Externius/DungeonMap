package externius.rdmg.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import externius.rdmg.helpers.ThemeHelper

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF009688),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF607D8B),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF607D8B),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF212121),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF212121),
    surfaceVariant = Color(0xFFF2F2F2),
    onSurfaceVariant = Color(0xFF757575),
    outline = Color(0xFFBDBDBD),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF1E1E1E),
    onPrimary = Color(0xFFE0E0E0),
    primaryContainer = Color(0xFF80CBC4),
    onPrimaryContainer = Color(0xFF121212),
    secondary = Color(0xFF80CBC4),
    onSecondary = Color(0xFF121212),
    background = Color(0xFF121212),
    onBackground = Color(0xFFE0E0E0),
    surface = Color(0xFF1E1E1E),
    onSurface = Color(0xFFE0E0E0),
    surfaceVariant = Color(0xFF2C2C2C),
    onSurfaceVariant = Color(0xFFB0BEC5),
    outline = Color(0xFF37474F),
)

val ColorScheme.primaryAccent: Color
    @Composable
    get() = primaryContainer

val ColorScheme.buttonTextColor: Color
    @Composable
    get() = onPrimaryContainer

val ColorScheme.striped: Color
    get() = if (surface == DarkColorScheme.surface) Color(0xFF2A3B32) else Color(0xFFC3DAC5)

val ColorScheme.primaryDivider: Color
    get() = if (surface == DarkColorScheme.surface) Color(0xFF37474F) else Color(0xFFBDBDBD)

@Composable
fun isAppInDarkTheme(): Boolean {
    val context = LocalContext.current
    val themeFlow = remember(context) { ThemeHelper.getSavedThemeModeFlow(context) }
    val themeMode by themeFlow.collectAsState(initial = ThemeHelper.MODE_SYSTEM)
    return when (themeMode) {
        ThemeHelper.MODE_NIGHT -> true
        ThemeHelper.MODE_LIGHT -> false
        else -> isSystemInDarkTheme()
    }
}

@Composable
fun DungeonMapTheme(
    darkTheme: Boolean = isAppInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
