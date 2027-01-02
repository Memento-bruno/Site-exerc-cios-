package br.com.rumoaos5km.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import br.com.rumoaos5km.shared.R

/** Inter Tight (Google Fonts, licença OFL; texto da licença em assets/licencas/inter-tight-OFL.txt). */
actual val InterTight: FontFamily = FontFamily(
    Font(R.font.inter_tight_light, FontWeight.Light),
    Font(R.font.inter_tight_regular, FontWeight.Normal),
    Font(R.font.inter_tight_medium, FontWeight.Medium),
    Font(R.font.inter_tight_semibold, FontWeight.SemiBold),
    Font(R.font.inter_tight_bold, FontWeight.Bold),
    Font(R.font.inter_tight_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_tight_extrabold, FontWeight.Black),
)
