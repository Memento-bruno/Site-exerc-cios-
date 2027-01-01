package br.com.rumoaos5km.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import br.com.rumoaos5km.R
import br.com.rumoaos5km.data.catalog.Category

/*
 * Design system do Fullsterkur (Highlands). Guia completo: /mnt/project-files/empresa/design-system.md
 *
 * Paleta definida pelo Bruno (21/12/2026):
 * - Raven Black #0B0B0B (primária: fundo)
 * - Powder Blue #B9E2F5 (secundária: ação principal, seleção, timer; texto preto sobre ela)
 * - Branco #FFFFFF (texto principal e brancos; o creme não combina com fundos claros)
 * - Pale Pine #FDEFD6 (terciária: acento quente creme, ex. categoria calistenia; nunca texto corrido)
 * - Soft Blue #B6DFED (leve: texto/ícone azul, dados de apoio)
 * - Midnight Navy #002941 (pesada: recipientes, cartões em destaque)
 * - Poppy Red #E41C24 (destaques: recordes, calorias, ao vivo)
 * Espaçamento sempre pelo objeto Spacing (múltiplos de 4 dp).
 */

// ---------------------------------------------------------------- Paleta da marca
val RavenBlack = Color(0xFF0B0B0B)
val PowderBlue = Color(0xFFB9E2F5)
val PalePine = Color(0xFFFDEFD6)
/** Branco puro (pedido do Bruno em 21/12): texto principal e texto sobre fundos claros. */
val PureWhite = Color(0xFFFFFFFF)
val SoftBlue = Color(0xFFB6DFED)
val MidnightNavy = Color(0xFF002941)
val PoppyRed = Color(0xFFE41C24)

// ---------------------------------------------------------------- Papéis (nomes usados pelas telas)
/** Fundo do app. Usado também pela splash. */
val Black = RavenBlack
/** Preenchimento da ação principal, seleção e timer. Texto sobre ele: [Black]. */
val BrandBlue = PowderBlue
/** Recipientes pesados (primaryContainer), trilhas preenchidas. */
val BrandBlueDark = MidnightNavy
/** Texto/ícone azul sobre fundo escuro. */
val BrandBlueLight = SoftBlue
/** Acento de apoio (dados secundários). */
val Ice = SoftBlue
/**
 * Destaque: calorias, recordes, "ao vivo". Use com moderação.
 * Poppy Red puro dá só 4,2:1 sobre o preto (3,8:1 sobre Card): serve para preenchimentos, ícones
 * grandes e números ≥ 24 sp. Para TEXTO/ÍCONE pequeno use [EmberText] (ou [legibleAccent]).
 */
val Ember = PoppyRed
/** Poppy Red clareado para texto e ícones pequenos: 7,8:1 no preto, 7,0:1 em Card, 4,7:1 em pílula selecionada. */
val EmberText = Color(0xFFFF7A7F)
/** Série concluída / sucesso. */
val Success = Color(0xFF5FD39A)
/** Aviso (descanso acabando, série de aquecimento). */
val Warning = Color(0xFFF5C76B)
/** Erro e ações destrutivas. */
val Danger = Color(0xFFFF4B52)

/** Superfícies, do mais fundo ao mais alto (preto puxando para o Midnight Navy). */
val SurfaceLowest = Color(0xFF060606)
val SurfaceLow = Color(0xFF0F1418)
val CardBg = Color(0xFF121A21)
val CardHigh = Color(0xFF19242D)
val CardHighest = Color(0xFF22313C)

/** Texto. */
val TextPrimary = PureWhite
val TextSecondary = Color(0xFFB4BCC4)
val TextTertiary = Color(0xFF8A939C)

/** Linhas e bordas (decorativas, nunca texto). */
val OutlineColor = Color(0xFF2F3F4B)
val OutlineSoft = Color(0xFF1C272F)

private val Scheme = darkColorScheme(
    primary = PowderBlue,
    onPrimary = RavenBlack,
    primaryContainer = MidnightNavy,
    onPrimaryContainer = PowderBlue,
    inversePrimary = MidnightNavy,
    secondary = SoftBlue,
    onSecondary = RavenBlack,
    secondaryContainer = Color(0xFF0E3A55),
    onSecondaryContainer = SoftBlue,
    tertiary = PoppyRed,
    // Pale Pine sobre Poppy dá 4,1:1 (reprova AA em texto normal); branco puro dá 4,7:1.
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF4A0B0E),
    onTertiaryContainer = Color(0xFFFFD9D6),
    background = RavenBlack,
    onBackground = TextPrimary,
    surface = RavenBlack,
    onSurface = TextPrimary,
    surfaceVariant = CardHigh,
    onSurfaceVariant = TextSecondary,
    surfaceTint = PowderBlue,
    inverseSurface = PureWhite,
    inverseOnSurface = RavenBlack,
    error = Danger,
    onError = RavenBlack,
    errorContainer = Color(0xFF4A0B0E),
    onErrorContainer = Color(0xFFFFD9D6),
    outline = OutlineColor,
    outlineVariant = OutlineSoft,
    scrim = Color.Black,
    surfaceBright = CardHighest,
    surfaceDim = RavenBlack,
    surfaceContainerLowest = SurfaceLowest,
    surfaceContainerLow = SurfaceLow,
    surfaceContainer = CardBg,
    surfaceContainerHigh = CardHigh,
    surfaceContainerHighest = CardHighest,
)

// ---------------------------------------------------------------- Tipografia
/**
 * Inter Tight (Google Fonts, licença OFL; texto da licença em assets/licencas/inter-tight-OFL.txt).
 * Direção de jan/2027 ("noite de academia"): títulos em peso 500 bem apertados, números grandes
 * em peso 300 com a unidade num segundo tom, rótulos miúdos em caixa alta entre colchetes.
 */
val InterTight = FontFamily(
    Font(R.font.inter_tight_light, FontWeight.Light),
    Font(R.font.inter_tight_regular, FontWeight.Normal),
    Font(R.font.inter_tight_medium, FontWeight.Medium),
    Font(R.font.inter_tight_semibold, FontWeight.SemiBold),
    Font(R.font.inter_tight_bold, FontWeight.Bold),
    Font(R.font.inter_tight_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_tight_extrabold, FontWeight.Black),
)

private const val TABULAR = "tnum"

private fun style(
    size: Int,
    line: Int,
    weight: FontWeight,
    trackingEm: Double = 0.0,
    tabular: Boolean = false,
) = TextStyle(
    fontFamily = InterTight,
    fontSize = size.sp,
    lineHeight = line.sp,
    fontWeight = weight,
    letterSpacing = trackingEm.em,
    fontFeatureSettings = if (tabular) TABULAR else null,
)

/** Escala tipográfica M3. Display/headline com algarismos tabulares (números não "dançam"). */
val AppTypography = Typography(
    displayLarge = style(57, 58, FontWeight.Light, -0.04, tabular = true),
    displayMedium = style(45, 48, FontWeight.Light, -0.04, tabular = true),
    displaySmall = style(36, 40, FontWeight.Medium, -0.035, tabular = true),
    headlineLarge = style(32, 36, FontWeight.Medium, -0.035, tabular = true),
    headlineMedium = style(28, 32, FontWeight.Medium, -0.035, tabular = true),
    headlineSmall = style(24, 28, FontWeight.Medium, -0.03, tabular = true),
    titleLarge = style(21, 26, FontWeight.Medium, -0.02),
    titleMedium = style(17, 22, FontWeight.SemiBold, -0.01),
    titleSmall = style(15, 20, FontWeight.SemiBold, -0.005),
    bodyLarge = style(16, 24, FontWeight.Normal, 0.0),
    bodyMedium = style(14, 20, FontWeight.Normal, 0.005),
    bodySmall = style(12, 16, FontWeight.Normal, 0.01),
    labelLarge = style(15, 20, FontWeight.SemiBold, 0.0, tabular = true),
    labelMedium = style(13, 16, FontWeight.Medium, 0.01),
    labelSmall = style(11, 14, FontWeight.SemiBold, 0.12),
)

/** Rótulo miúdo de seção, em caixa alta e espaçado: use com [bracket] → "[ TREINO DE HOJE ]". */
val CapsLabel = TextStyle(
    fontFamily = InterTight,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.12.em,
)

/** "Treino de hoje" → "[ TREINO DE HOJE ]". */
fun bracket(text: String): String = "[ ${text.uppercase()} ]"

/**
 * Estilos de número para leitura "de relance" na academia. Todos tabulares.
 * Números grandes em peso leve (300); a unidade vai ao lado em [UnitLabel] com cor [UnitTone].
 * Ex.: `Text("1:30", style = NumberStyles.Timer)`.
 */
object NumberStyles {
    /** Timer de descanso e tempo do treino. */
    val Timer = numberStyle(88.sp, FontWeight.Light, -0.05)
    /** Número herói (calorias no relatório, carga da série atual). */
    val Hero = numberStyle(56.sp, FontWeight.Light, -0.045)
    /** Número de StatTile. */
    val Stat = numberStyle(32.sp, FontWeight.Light, -0.035)
    /** Número dentro de NumberStepper e linhas de série. */
    val Input = numberStyle(26.sp, FontWeight.Medium, -0.02)
    /** Número pequeno em listas (ex.: "4 × 10"). */
    val Inline = numberStyle(17.sp, FontWeight.Medium, 0.0)
    /** Unidade ao lado de um número (kg, kcal, min). */
    val UnitLabel = TextStyle(
        fontFamily = InterTight,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = 0.sp,
    )

    private fun numberStyle(size: TextUnit, weight: FontWeight, trackingEm: Double) = TextStyle(
        fontFamily = InterTight,
        fontSize = size,
        lineHeight = size * 1.02f,
        fontWeight = weight,
        letterSpacing = trackingEm.em,
        fontFeatureSettings = TABULAR,
    )
}

/** Segundo tom de texto (unidade do número, primeira palavra da saudação): branco a 50%. */
val UnitTone = Color(0x80FFFFFF)

// ---------------------------------------------------------------- Formas
/** Cantos: xs 8 (tags), s 12 (campos), m 22 (cards), l 28 (sheets, cards herói), xl 32. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Formato pílula (botões grandes, tags, abas segmentadas). */
val PillShape = RoundedCornerShape(percent = 50)

// ---------------------------------------------------------------- Espaçamento e medidas
/** Ritmo de 4/8 dp. Use sempre estes valores para padding e espaçamento. */
object Spacing {
    val xxs: Dp = 2.dp
    val xs: Dp = 4.dp
    val sm: Dp = 8.dp
    val md: Dp = 16.dp
    val lg: Dp = 24.dp
    val xl: Dp = 32.dp
    val xxl: Dp = 48.dp

    /** Margem lateral padrão das telas. */
    val screen: Dp = 20.dp
    /** Espaço entre cards de uma lista. */
    val list: Dp = 12.dp
}

/** Medidas de toque e de componentes. */
object Dimens {
    /** Alvo mínimo de toque (Material/WCAG). */
    val touch: Dp = 48.dp
    /** Botão principal/secundário padrão. */
    val button: Dp = 56.dp
    /** Botão herói (Iniciar treino, Concluir série). */
    val buttonHero: Dp = 64.dp
    /** Círculo preto com o ícone, dentro do botão principal. */
    val buttonOrb: Dp = 44.dp
    /** Altura do menu em pílula flutuante. */
    val navBar: Dp = 64.dp
    /** Botão do NumberStepper (− e +). */
    val stepper: Dp = 56.dp
    /** Ícone padrão e ícone grande. */
    val icon: Dp = 24.dp
    val iconLarge: Dp = 32.dp
    /** Borda fina de cards selecionados. */
    val stroke: Dp = 1.dp
    val strokeSelected: Dp = 2.dp
}

// ---------------------------------------------------------------- Cores de domínio
/** Cor de cada categoria de exercício (tag, ícone, filtro). Todas ≥ 6:1 sobre o fundo. */
fun categoryColor(category: Category): Color = when (category) {
    Category.MUSCULACAO -> PowderBlue
    Category.CALISTENIA -> PalePine
    Category.ALONGAMENTO -> Color(0xFFC9B6E4) // lavanda
    Category.MOBILIDADE -> Color(0xFF9AD1B8) // sálvia
    Category.CARDIO -> Color(0xFFF59AB8) // rosa (vermelho fica reservado para destaques)
    Category.PLIOMETRIA -> Color(0xFFE8C27A) // areia
    Category.FUNCIONAL -> Color(0xFFF28B66) // coral
    Category.DRILL -> DrillColor
}

/** Cor dos drills de esporte e luta (menta-água, entre o azul pó e a sálvia). */
val DrillColor = Color(0xFF7FD6D0)

/** Cor de cada esporte nos cartões e tags dos drills. */
fun sportColor(sport: br.com.rumoaos5km.data.catalog.Sport): Color = when (sport.kind) {
    br.com.rumoaos5km.data.catalog.SportKind.COLETIVO -> DrillColor
    br.com.rumoaos5km.data.catalog.SportKind.CORRIDA -> Color(0xFFF59AB8)
    br.com.rumoaos5km.data.catalog.SportKind.LUTA -> Color(0xFFE8C27A)
}

/** As 8 cores que o usuário escolhe para um treino (`Workout.colorIndex`). */
val WorkoutColors: List<Color> = listOf(
    PowderBlue,             // 0 azul pó
    PoppyRed,               // 1 vermelho papoula
    PalePine,               // 2 creme
    Color(0xFF6FA8C7),      // 3 azul aço
    Color(0xFFF28B66),      // 4 coral
    Color(0xFFE8C27A),      // 5 areia
    Color(0xFF9AD1B8),      // 6 sálvia
    Color(0xFFC9B6E4),      // 7 lavanda
)

/**
 * Cor legível para texto/ícone pequeno pintado com um acento: troca Poppy Red por [EmberText];
 * as outras cores da paleta já passam AA sobre o fundo e os cards.
 */
fun legibleAccent(color: Color): Color = if (color == PoppyRed) EmberText else color

/**
 * Cor do texto/ícone sobre um PREENCHIMENTO sólido (botão, dia do calendário, selo):
 * claro → Raven Black; Poppy Red e vermelhos médios → branco; escuro (Midnight Navy etc.) → branco.
 */
fun onFill(fill: Color): Color {
    val l = fill.luminance()
    return when {
        l >= 0.19f -> RavenBlack
        l >= 0.10f -> Color.White
        else -> PureWhite
    }
}

/** Cor do treino pelo índice salvo (qualquer Int é aceito; usa o resto da divisão). */
fun workoutColor(index: Int): Color = WorkoutColors[Math.floorMod(index, WorkoutColors.size)]

/** Cor de músculo não trabalhado no mapa muscular. */
val MuscleIdle = Color(0xFF24303A)

/**
 * Cor de intensidade no mapa muscular: 0 = não trabalhado, ~0,5 = secundário (azul),
 * 1 = principal/mais trabalhado (Poppy Red).
 */
fun muscleHeat(intensity: Float): Color {
    val t = intensity.coerceIn(0f, 1f)
    if (t <= 0f) return MuscleIdle
    return when {
        // Começa em azul aço #3A86B3 (3,4:1 contra MuscleIdle) para até o músculo pouco usado se destacar.
        t < 0.6f -> lerp(Color(0xFF3A86B3), PowderBlue, t / 0.6f)
        else -> lerp(PowderBlue, PoppyRed, (t - 0.6f) / 0.4f)
    }
}

// ---------------------------------------------------------------- Tema
@Composable
fun FullsterkurTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Scheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
