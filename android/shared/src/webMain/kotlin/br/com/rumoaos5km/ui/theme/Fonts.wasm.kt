package br.com.rumoaos5km.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font

/** Bytes das fontes, baixados antes da primeira tela (ver main.kt). */
internal object WebFonts {
    var files: Map<String, ByteArray> = emptyMap()
}

/** Inter Tight (Google Fonts, licença OFL), a mesma do app Android. */
actual val InterTight: FontFamily by lazy {
    val f = WebFonts.files
    if (f.isEmpty()) FontFamily.SansSerif else FontFamily(
        listOfNotNull(
            f["inter_tight_light"]?.let { Font("InterTight-Light", it, FontWeight.Light) },
            f["inter_tight_regular"]?.let { Font("InterTight-Regular", it, FontWeight.Normal) },
            f["inter_tight_medium"]?.let { Font("InterTight-Medium", it, FontWeight.Medium) },
            f["inter_tight_semibold"]?.let { Font("InterTight-SemiBold", it, FontWeight.SemiBold) },
            f["inter_tight_bold"]?.let { Font("InterTight-Bold", it, FontWeight.Bold) },
            f["inter_tight_extrabold"]?.let { Font("InterTight-ExtraBold", it, FontWeight.ExtraBold) },
            f["inter_tight_extrabold"]?.let { Font("InterTight-Black", it, FontWeight.Black) },
        ),
    )
}
