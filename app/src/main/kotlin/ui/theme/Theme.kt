package ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Светлая тема (молочная палитра). */
private val LightColors = lightColorScheme(
    primary = Color(0xFF2E7D32),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB7E4B9),
    onPrimaryContainer = Color(0xFF0B2E10),
    secondary = Color(0xFF0277BD),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCDE6F7),
    onSecondaryContainer = Color(0xFF00263B),
    background = Color(0xFFF6FBF4),
    onBackground = Color(0xFF1A1C1A),
    surface = Color(0xFFFBFDF9),
    onSurface = Color(0xFF1A1C1A),
    surfaceVariant = Color(0xFFE0E5DC),
    onSurfaceVariant = Color(0xFF44483F),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

/** Тёмная тема. */
private val DarkColors = darkColorScheme(
    primary = Color(0xFF9BD69F),
    onPrimary = Color(0xFF0B3A12),
    primaryContainer = Color(0xFF21522A),
    onPrimaryContainer = Color(0xFFB7E4B9),
    secondary = Color(0xFF90CAF7),
    onSecondary = Color(0xFF00344F),
    secondaryContainer = Color(0xFF004B6F),
    onSecondaryContainer = Color(0xFFCDE6F7),
    background = Color(0xFF121611),
    onBackground = Color(0xFFE2E4DE),
    surface = Color(0xFF121611),
    onSurface = Color(0xFFE2E4DE),
    surfaceVariant = Color(0xFF44483F),
    onSurfaceVariant = Color(0xFFC5C8BD),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

/** Тема приложения: переключение светлой/тёмной темы. */
@Composable
fun AppTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography(),
        content = content
    )
}
