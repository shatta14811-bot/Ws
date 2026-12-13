package com.wusool.alhay

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B6E5C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F0E9),
    onPrimaryContainer = Color(0xFF053D33),
    secondary = Color(0xFF4A635D),
    background = Color(0xFFFAFBFA),
    surface = Color(0xFFFAFBFA),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7CD9C3),
    onPrimary = Color(0xFF00382E),
    primaryContainer = Color(0xFF085041),
    onPrimaryContainer = Color(0xFFD7F0E9)
)

@Composable
fun WusoolTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors, content = content)
}

// ألوان دلالية بأزواج (خلفية، نص) متباينة في الوضعين
val RedBg = Color(0xFFFCE4E4)
val RedFg = Color(0xFF8A1C1C)
val AmberBg = Color(0xFFFFF0D2)
val AmberFg = Color(0xFF6B4300)
val GreenBg = Color(0xFFDDF3E4)
val GreenFg = Color(0xFF14532D)

fun povertyColors(p: Int): Pair<Color, Color> = when {
    p >= 70 -> RedBg to RedFg
    p >= 40 -> AmberBg to AmberFg
    else -> GreenBg to GreenFg
}

@Composable
fun Pill(text: String, bg: Color = MaterialTheme.colorScheme.surfaceVariant, fg: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
        Text(text, color = fg, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
    }
}
