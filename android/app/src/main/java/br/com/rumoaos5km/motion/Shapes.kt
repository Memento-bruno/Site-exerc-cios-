package br.com.rumoaos5km.motion

/** Cores em ARGB. */
object Palette {
    const val BG = 0xFF121A21.toInt()
    const val BODY = 0xFF7D8B97.toInt()
    const val FACE = 0xFF2B3742.toInt()
    const val PRIMARY = 0xFFE41C24.toInt()
    const val SECONDARY = 0xFF6FB9DF.toInt()
    const val METAL = 0xFFC9D1D8.toInt()
    const val DARK_METAL = 0xFF56626D.toInt()
    const val FRAME = 0xFF3A4752.toInt()
    const val PAD = 0xFF1F2B35.toInt()
    const val PLATE = 0xFF1B2732.toInt()
    const val PLATE_RIM = 0xFF00466F.toInt()
    const val BELL = 0xFF2C3943.toInt()
    const val BALL = 0xFF5B3A2E.toInt()
    const val BAND = 0xFFB9E2F5.toInt()
    const val CABLE = 0xFF9AA6B1.toInt()
    const val WOOD = 0xFF8A6A4A.toInt()
    const val MAT = 0xFF1A2E3D.toInt()
    const val FLOOR = 0xFF18222B.toInt()
    const val FLOOR_LINE = 0xFF22303B.toInt()
}

/** Forma 3D que vira desenho 2D. Todas as posições no mundo. */
sealed interface Shape

/** Elipsoide (partes do corpo, anilhas, bolas). [axes] colunas = eixos; [radii] = semieixos. */
class Ellipsoid(
    val center: V3,
    val axes: Rot,
    val radii: V3,
    val color: Int,
    /** Usado para prender os músculos à parte do corpo certa. */
    val tag: String? = null,
    /** Fica translúcido quando visto de frente (anilhas não escondem o corpo na vista de lado). */
    val seeThrough: Boolean = false,
) : Shape

/** Caixa (bancos, estofados, colunas de máquinas). */
class Box(val center: V3, val axes: Rot, val half: V3, val color: Int) : Shape

/** Barra/tubo redondo: desenhado como traço grosso de pontas redondas. */
class Rod(val a: V3, val b: V3, val radius: Float, val color: Int) : Shape

/** Cabo/elástico fino (largura constante na tela, em dp). */
class Cable(val a: V3, val b: V3, val widthDp: Float = 1.6f, val color: Int = Palette.CABLE) : Shape

/** Polígono plano qualquer (ex.: colchonete, tampo). */
class Poly(val points: List<V3>, val color: Int) : Shape

// ---------------------------------------------------------------- Ajudantes de forma

fun sphere(c: V3, r: Float, color: Int, tag: String? = null) = Ellipsoid(c, Rot.I, v(r, r, r), color, tag)

/** Elipsoide alongado entre dois pontos (eixo y ao longo do segmento). */
fun capsule(a: V3, b: V3, r: Float, color: Int, frontHint: V3 = V3.FWD, rz: Float = r, extra: Float = 0.02f, tag: String? = null): Ellipsoid {
    val d = b - a
    val axes = Rot.fromUpFwd(d, frontHint)
    return Ellipsoid((a + b) * 0.5f, axes, v(r, d.len() / 2 + extra, rz), color, tag)
}

/** Disco (anilha, roda): [axis] = eixo de rotação. */
fun disc(c: V3, axis: V3, r: Float, thick: Float, color: Int, seeThrough: Boolean = r > 0.12f): Ellipsoid {
    val axes = Rot.fromUpFwd(axis, V3.UP)
    return Ellipsoid(c, axes, v(r, thick / 2, r), color, seeThrough = seeThrough)
}

/** Caixa alinhada ao mundo a partir dos cantos mínimo e máximo. */
fun box(min: V3, max: V3, color: Int) = Box((min + max) * 0.5f, Rot.I, (max - min) * 0.5f, color)

/** Caixa girada em torno do eixo lateral (x) — banco inclinado, encosto. */
fun tiltedBox(center: V3, half: V3, pitchDeg: Float, color: Int, yawDeg: Float = 0f) =
    Box(center, Rot.y(yawDeg) * Rot.x(pitchDeg), half, color)
