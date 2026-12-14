package br.com.rumoaos5km.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Cores do Fullsterkur (as mesmas do logo do site): preto, azul e branco. */
val Black = Color(0xFF0A0B0D)
val BrandBlue = Color(0xFF2F6BFF)
val BrandBlueDark = Color(0xFF1A3E9E)
val Card = Color(0xFF15171C)
val CardHigh = Color(0xFF1E2128)

// Cores de destaque de cada indicador, todas legíveis sobre o fundo escuro.
val Steps = Color(0xFF5B8CFF)
val Burned = Color(0xFFFF8A4C)
val Eaten = Color(0xFF34D399)
val Weight = Color(0xFFB794F6)
val Sleep = Color(0xFF818CF8)
val Heart = Color(0xFFFB7185)
val Oxygen = Color(0xFF38BDF8)

private val Scheme = darkColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = BrandBlueDark,
    onPrimaryContainer = Color.White,
    secondary = Color.White,
    background = Black,
    onBackground = Color.White,
    surface = Black,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFA3A9B6),
    surfaceContainer = Card,
    surfaceContainerHigh = CardHigh,
    outline = Color(0xFF2A2E37),
)

@Composable
fun RumoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
