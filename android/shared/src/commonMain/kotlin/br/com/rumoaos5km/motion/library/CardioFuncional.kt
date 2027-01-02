package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Limb
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.Skeleton
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.tiltedBox
import br.com.rumoaos5km.motion.v
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Animações do grupo CardioFuncional. Lista de ids: android/tools/motion-preview/grupos/CardioFuncional.txt */
object CardioFuncional : MotionGroup {
    override val name = "CardioFuncional"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Esteira
        "caminhada-na-esteira" to ::caminhadaNaEsteira,
        "caminhada-rapida-na-esteira" to ::caminhadaRapidaNaEsteira,
        "caminhada-inclinada-na-esteira" to ::caminhadaInclinadaNaEsteira,
        "trote-na-esteira" to ::troteNaEsteira,
        "corrida-na-esteira" to ::corridaNaEsteira,
        "tiros-na-esteira" to ::tirosNaEsteira,
        // Locomoção com carga
        "caminhada-do-fazendeiro" to ::caminhadaDoFazendeiro,
        "caminhada-com-peso-unilateral" to ::caminhadaComPesoUnilateral,
        "empurrar-treno" to ::empurrarTreno,
        "puxar-treno" to ::puxarTreno,
        "skipping-alto" to ::skippingAlto,
        "passadas-saltadas" to ::passadasSaltadas,
        // Bikes e máquinas
        "bicicleta-ergometrica-leve" to ::bicicletaLeve,
        "bicicleta-ergometrica-moderada" to ::bicicletaModerada,
        "bicicleta-ergometrica-intensa" to ::bicicletaIntensa,
        "bicicleta-ergometrica-intervalada" to ::bicicletaIntervalada,
        "spinning-moderado" to ::spinningModerado,
        "spinning-intenso" to ::spinningIntenso,
        "air-bike" to ::airBike,
        "air-bike-tiros" to ::airBikeTiros,
        "eliptico-moderado" to ::elipticoModerado,
        "eliptico-intenso" to ::elipticoIntenso,
        "remo-ergometro-moderado" to ::remoModerado,
        "remo-ergometro-intenso" to ::remoIntenso,
        "simulador-de-escada" to ::simuladorDeEscada,
        "simulador-de-escada-intervalado" to ::simuladorDeEscadaIntervalado,
        "ski-erg" to ::skiErg,
        "ski-erg-tiros" to ::skiErgTiros,
        // Saltos
        "agachamento-com-salto" to ::agachamentoComSalto,
        "salto-vertical" to ::saltoVertical,
        "tuck-jump" to ::tuckJump,
        "pogo-jumps" to ::pogoJumps,
        "polichinelo" to ::polichinelo,
        "polichinelo-estrela" to ::polichineloEstrela,
        "afundo-com-salto" to ::afundoComSalto,
        "salto-na-caixa" to ::saltoNaCaixa,
        "salto-em-profundidade" to ::saltoEmProfundidade,
        "salto-unipodal" to ::saltoUnipodal,
        "salto-horizontal" to ::saltoHorizontal,
        "salto-patinador" to ::saltoPatinador,
        "saltos-laterais-sobre-linha" to ::saltosLateraisSobreLinha,
        "salto-lateral-na-caixa" to ::saltoLateralNaCaixa,
        "subida-no-step" to ::subidaNoStep,
        // Chão: burpees, prancha, quadrupedia
        "burpee" to ::burpee,
        "burpee-sem-salto" to ::burpeeSemSalto,
        "burpee-sobre-caixa" to ::burpeeSobreCaixa,
        "sprawl" to ::sprawl,
        "mountain-climber" to ::mountainClimber,
        "devil-press" to ::devilPress,
        "man-maker" to ::manMaker,
        "bear-crawl" to ::bearCrawl,
        "caminhada-do-caranguejo" to ::caminhadaDoCaranguejo,
        // Kettlebell, bolas, cordas, landmine
        "kettlebell-swing" to ::kettlebellSwing,
        "kettlebell-swing-americano" to ::kettlebellSwingAmericano,
        "kettlebell-clean" to ::kettlebellClean,
        "kettlebell-snatch" to ::kettlebellSnatch,
        "turkish-get-up" to ::turkishGetUp,
        "thruster-com-halter" to ::thrusterComHalter,
        "wall-ball" to ::wallBall,
        "arremesso-de-medicine-ball-no-peito" to ::arremessoNoPeito,
        "arremesso-de-medicine-ball-lateral" to ::arremessoLateral,
        "arremesso-slam-ball" to ::slamBall,
        "corda-naval-ondas-alternadas" to ::cordaNavalOndas,
        "corda-naval-slam" to ::cordaNavalSlam,
        "corda-de-pular" to ::cordaDePular,
        "corda-de-pular-alternada" to ::cordaDePularAlternada,
        "corda-de-pular-dupla" to ::cordaDePularDupla,
        "rotacao-landmine" to ::rotacaoLandmine,
    )

    // =====================================================================================
    // Utilidades gerais
    // =====================================================================================

    private const val PIf = PI.toFloat()
    private val GOLD = 0xFF9C7A3C.toInt()
    private val RUBBER = 0xFF262F36.toInt()
    private val SLED_RED = 0xFF7A2A26.toInt()

    private fun sinD(d: Float) = sin(rad(d))
    private fun cosD(d: Float) = cos(rad(d))

    /** Tornozelo num ponto do mundo (pé esquerdo escrito com x real; o direito também, x negativo). */
    private fun ank(p: V3, pole: V3 = v(0.12, 0, 1), end: V3? = null) = Ik(p, Frame.WORLD, pole, end)

    /** Põe os dois pés em pontos do mundo (escreva o direito com x negativo). */
    private fun Pose.feet(l: V3, r: V3, poleL: V3 = v(0.15, 0, 1), endL: V3? = null, endR: V3? = null, poleR: V3? = null): Pose =
        copy(legL = ank(l, poleL, endL ?: FLAT), legR = ank(r, poleR ?: poleL.mirrorX(), endR ?: endL ?: FLAT))

    /** Braço pela direção no plano sagital: [ang] positivo = à frente, negativo = atrás (graus a partir de "para baixo"). */
    private fun swingArm(ang: Float, bend: Float, out: Float = 10f, grip: V3? = null): Limb {
        val a = rad(ang)
        val o = rad(out)
        val d = v(sin(o), -cos(a) * cos(o), sin(a) * cos(o)).norm()
        return fk(d, bend, grip = grip)
    }

    private fun smooth(t: Float): Float { val u = t.coerceIn(0f, 1f); return u * u * (3 - 2 * u) }

    // =====================================================================================
    // Marcha (caminhada/corrida no lugar) — gera as poses do ciclo
    // =====================================================================================

    /**
     * Parâmetros de um ciclo de marcha no lugar (esteira): o pé de apoio corre para trás com a
     * lona; o pé livre volta à frente pelo ar.
     */
    private data class Gait(
        val stride: Float = 0.28f,      // meio comprimento do apoio (m)
        val lift: Float = 0.12f,        // altura máx. do tornozelo no balanço
        val duty: Float = 0.62f,        // fração do ciclo com o pé no chão
        val hipY: Float = 0.93f,        // altura desejada do quadril
        val bounce: Float = 0f,         // oscilação vertical extra (corrida)
        val lean: Float = 3f,           // inclinação do tronco (pitch)
        val flex: Float = 0f,
        val armSwing: Float = 18f,      // amplitude do braço (graus)
        val armBias: Float = 0f,
        val elbow: Float = 18f,         // dobra do cotovelo
        val width: Float = 0.1f,        // meia distância entre pés
        val floorY: Float = 0f,         // altura da superfície de apoio
        val slope: Float = 0f,          // inclinação da superfície (graus, sobe para +z)
        val heelKick: Float = 0f,       // calcanhar sobe atrás (corrida)
        val kneeDrive: Float = 0f,      // joelho mais alto à frente
        val rootZ: Float = 0f,
        val period: Float = 1.1f,
        val steps: Int = 12,
        val reach: Float = 0.855f,
        val backward: Boolean = false,  // anda de costas (puxar trenó)
        val neckFlex: Float = 0f,
        val flatFeet: Boolean = false,  // degraus: pé sempre na horizontal
        val pushOff: Float = 1f,
        val swingToe: Float = 0.25f,
    )

    /** Altura da superfície no ponto z. */
    private fun Gait.surf(z: Float) = floorY + (z - 0f) * kotlin.math.tan(rad(slope))

    /** Tornozelo de uma perna na fase [p] (0 = toque do calcanhar à frente). */
    private fun Gait.ankleAt(p0: Float, sx: Float): Pair<V3, V3> {
        val p = ((p0 % 1f) + 1f) % 1f
        val dirZ = if (backward) -1f else 1f
        val s = stride * dirZ
        val nrm = if (flatFeet) V3.UP else v(0, cosD(slope), -sinD(slope))      // normal da superfície
        val along = if (flatFeet) V3.FWD else v(0, sinD(slope), cosD(slope))    // ao longo da superfície
        return if (p < duty) {
            val q = p / duty
            val z = rootZ + s * (1 - 2 * q)
            val y = surf(z) + Body.ANKLE_Y
            // Pé plano no apoio; no fim, sobe o calcanhar (empurrão).
            val toe = if (q > 0.75f && !backward) smooth((q - 0.75f) / 0.25f) * pushOff else 0f
            val end = (along - nrm * (toe * 0.6f)).norm()
            v(sx, y + 0.07f * toe, z) to end
        } else {
            val q = (p - duty) / (1 - duty)
            val zq = -s + 2 * s * smooth(q)
            val z = rootZ + zq
            val h = lift * sin(PIf * q.coerceIn(0f, 1f))
            val kick = heelKick * sin(PIf * (q * 1.6f).coerceIn(0f, 1f)) * (1 - q)
            val drive = kneeDrive * sin(PIf * ((q - 0.3f) / 0.7f).coerceIn(0f, 1f))
            val carry = if (backward) 0f else (1 - smooth(q / 0.5f)) * pushOff
            val y = surf(z) + Body.ANKLE_Y + h + kick + drive + 0.07f * carry
            val zz = z - kick * 0.6f * dirZ
            val toesDown = 0.6f * carry + swingToe * sin(PIf * q)
            val end = (along - nrm * toesDown + nrm * (0.12f * smooth((q - 0.6f) / 0.4f))).norm()
            v(sx, y, zz) to end
        }
    }

    private fun Gait.pose(p: Float): Pose {
        val (aL, eL) = ankleAt(p, width)
        val (aR, eR) = ankleAt(p + 0.5f, -width)
        // Altura do quadril: desejada (+ oscilação), limitada pelo alcance das pernas de apoio.
        var y = hipY + if (bounce > 0f) -bounce * cos(4 * PIf * (p - duty / 2)) else 0f
        for ((a, sx) in listOf(aL to Body.HIP_HALF, aR to -Body.HIP_HALF)) {
            val dx = a.x - sx
            val dz = a.z - rootZ
            val r2 = reach * reach - dx * dx - dz * dz
            if (r2 > 0) y = minOf(y, a.y + sqrt(r2))
        }
        val arm = -armSwing * cos(2 * PIf * p) // braço esquerdo vai para trás quando o pé esquerdo está à frente
        val pole = v(0.12, 0.1, 1)
        return Pose(root = v(0, y, rootZ), pitch = lean, flex = flex, neckFlex = neckFlex - lean * 0.6f,
            yaw = 4f * cos(2 * PIf * p) * (if (backward) -1f else 1f))
            .copy(
                legL = ank(aL, pole, eL), legR = ank(aR, pole.mirrorX(), eR),
                armL = swingArm(armBias + arm, elbow), armR = br.com.rumoaos5km.motion.mirror(swingArm(armBias - arm, elbow)),
            )
    }

    /** Poses de [cycles] ciclos completos. */
    private fun Gait.poses(): List<Pose> = (0 until steps).map { pose(it.toFloat() / steps) }

    private fun MotionBuilder.gait(g: Gait, effort: Float = 0.8f, cycles: Int = 1, modify: (Pose, Float) -> Pose = { p, _ -> p }) {
        repeat(cycles) {
            for (i in 0 until g.steps) {
                val ph = i.toFloat() / g.steps
                key(modify(g.pose(ph), ph), hold = 0f, move = g.period / g.steps, effort = effort, ease = Ease.LINEAR)
            }
        }
    }

    // =====================================================================================
    // Esteira
    // =====================================================================================

    private const val DECK = 0.2f

    private fun treadmill(incline: Float = 0f): Prop {
        val out = mutableListOf<Shape>()
        val t = kotlin.math.tan(rad(incline))
        fun yAt(z: Float) = DECK + z * t
        val zb = -0.85f; val zf = 0.8f
        // Lona inclinada (plataforma) e laterais.
        val mid = (zb + zf) / 2
        val len = zf - zb
        val c = v(0, yAt(mid) - 0.03f, mid)
        out += tiltedBox(c, v(0.27, 0.03, len / 2 / cosD(incline)), -incline, RUBBER)
        for (sx in listOf(-1f, 1f)) out += tiltedBox(c + v(sx * 0.34f, -0.01f, 0), v(0.07, 0.045, len / 2 / cosD(incline) + 0.03f), -incline, Palette.FRAME)
        // Base até o chão.
        out += box(v(-0.4, 0, zb - 0.05f), v(0.4, 0.06, zf + 0.25f), Palette.FRAME)
        out += box(v(-0.38, 0, zf - 0.05f), v(0.38, yAt(zf) + 0.02f, zf + 0.3f), Palette.FRAME) // capô do motor
        // Colunas, corrimãos e painel.
        for (sx in listOf(-1f, 1f)) {
            val x = sx * 0.37f
            out += Rod(v(x, yAt(zf), zf + 0.12f), v(x, 1.22, zf + 0.02f), 0.028f, Palette.FRAME)
            out += Rod(v(x, 1.08, zf + 0.06f), v(x, 1.08, 0.4), 0.02f, Palette.DARK_METAL)
        }
        out += tiltedBox(v(0, 1.27, zf - 0.02f), v(0.3, 0.015, 0.12), -60f, Palette.PAD)
        out += Rod(v(-0.37, 1.22, zf + 0.02f), v(0.37, 1.22, zf + 0.02f), 0.025f, Palette.FRAME)
        return static(out)
    }

    private fun MotionBuilder.treadmillCams() { hidden += View.CIMA }

    fun caminhadaNaEsteira() = motion(View.LADO) {
        prop(treadmill())
        gait(Gait(stride = 0.27f, lift = 0.1f, duty = 0.62f, hipY = Body.HIP_Y + DECK - 0.02f, floorY = DECK,
            armSwing = 17f, elbow = 14f, period = 1.15f, lean = 2f), effort = 0.45f, cycles = 2)
        treadmillCams()
    }

    fun caminhadaRapidaNaEsteira() = motion(View.LADO) {
        prop(treadmill())
        gait(Gait(stride = 0.31f, lift = 0.11f, duty = 0.6f, hipY = Body.HIP_Y + DECK - 0.02f, floorY = DECK,
            armSwing = 32f, elbow = 88f, armBias = 2f, period = 0.95f, lean = 3f), effort = 0.6f, cycles = 2)
        treadmillCams()
    }

    fun caminhadaInclinadaNaEsteira() = motion(View.LADO) {
        val inc = 7f
        prop(treadmill(inc))
        gait(Gait(stride = 0.26f, lift = 0.13f, duty = 0.63f, hipY = Body.HIP_Y + DECK - 0.03f, floorY = DECK, slope = inc,
            armSwing = 22f, elbow = 30f, period = 1.15f, lean = 7f, kneeDrive = 0.04f), effort = 0.7f, cycles = 2)
        treadmillCams()
    }

    fun troteNaEsteira() = motion(View.LADO) {
        prop(treadmill())
        gait(Gait(stride = 0.24f, lift = 0.16f, duty = 0.42f, hipY = Body.HIP_Y + DECK - 0.05f, bounce = 0.025f, floorY = DECK,
            armSwing = 26f, elbow = 88f, armBias = 4f, period = 0.78f, lean = 5f, heelKick = 0.1f, kneeDrive = 0.04f), effort = 0.7f, cycles = 2)
        treadmillCams()
    }

    fun corridaNaEsteira() = motion(View.LADO) {
        prop(treadmill())
        gait(Gait(stride = 0.3f, lift = 0.2f, duty = 0.37f, hipY = Body.HIP_Y + DECK - 0.05f, bounce = 0.035f, floorY = DECK,
            armSwing = 34f, elbow = 90f, armBias = 6f, period = 0.68f, lean = 7f, heelKick = 0.2f, kneeDrive = 0.08f), effort = 0.85f, cycles = 2)
        treadmillCams()
    }

    fun tirosNaEsteira() = motion(View.LADO) {
        prop(treadmill())
        // Tiro (3 ciclos em velocidade alta) e recuperação caminhando (2 ciclos).
        gait(Gait(stride = 0.36f, lift = 0.22f, duty = 0.33f, hipY = Body.HIP_Y + DECK - 0.06f, bounce = 0.04f, floorY = DECK,
            armSwing = 48f, elbow = 92f, armBias = 10f, period = 0.6f, lean = 11f, heelKick = 0.3f, kneeDrive = 0.14f), effort = 1f, cycles = 3)
        gait(Gait(stride = 0.25f, lift = 0.1f, duty = 0.62f, hipY = Body.HIP_Y + DECK - 0.02f, floorY = DECK,
            armSwing = 16f, elbow = 20f, period = 1.15f, lean = 2f), effort = 0.3f, cycles = 2)
        treadmillCams()
    }

    // =====================================================================================
    // Caminhadas com carga, trenó, skipping, bounding
    // =====================================================================================

    fun caminhadaDoFazendeiro() = motion(View.DESTAQUE) {
        val g = Gait(stride = 0.24f, lift = 0.09f, duty = 0.64f, hipY = Body.HIP_Y - 0.02f, armSwing = 0f, elbow = 4f, period = 1.0f, lean = 0f)
        gait(g, effort = 0.9f, cycles = 2) { p, _ ->
            p.copy(shrugL = -0.3f, shrugR = -0.3f, protractL = -0.3f, protractR = -0.3f)
                .both(arm = fk(D.dir(14, 90), 4f, grip = V3.FWD))
        }
        prop(Gear.dumbbells(size = 1.3f))
        hidden += View.CIMA
    }

    fun caminhadaComPesoUnilateral() = motion(View.FRENTE) {
        val g = Gait(stride = 0.24f, lift = 0.09f, duty = 0.64f, hipY = Body.HIP_Y - 0.02f, armSwing = 12f, elbow = 14f, period = 1.0f, lean = 0f)
        gait(g, effort = 0.9f, cycles = 2) { p, _ ->
            // Peso na mão direita, ombros nivelados; braço esquerdo levemente afastado.
            p.copy(shrugR = -0.25f, side = -2f)
                .side(Side.R, arm = fk(D.dir(12, 90), 4f, grip = V3.FWD))
                .side(Side.L, arm = fk(D.dir(28, 85), 12f))
        }
        prop(Gear.kettlebell(Side.R))
        hidden += View.CIMA
    }

    private fun sled(z: Float): Prop = static(
        box(v(-0.32, 0, z - 0.05f), v(0.32, 0.06, z + 0.6f), Palette.DARK_METAL),
        box(v(-0.34, 0, z), v(-0.28, 0.04, z + 0.75f), Palette.METAL),
        box(v(0.28, 0, z), v(0.34, 0.04, z + 0.75f), Palette.METAL),
        Rod(v(0, 0.06, z + 0.3f), v(0, 0.45, z + 0.3f), 0.035f, Palette.METAL),
        disc(v(0, 0.2, z + 0.3f), V3.UP, 0.225f, 0.05f, Palette.PLATE_RIM, seeThrough = false),
        disc(v(0, 0.26, z + 0.3f), V3.UP, 0.2f, 0.05f, Palette.PLATE, seeThrough = false),
    )

    fun empurrarTreno() = motion(View.LADO) {
        val sz = 0.62f
        // Hastes verticais do trenó, mãos nelas (braços estendidos), corpo inclinado em linha reta.
        prop(sled(sz))
        prop(static(
            Rod(v(0.22, 0.06, sz + 0.05f), v(0.22, 1.1, sz - 0.04f), 0.022f, Palette.FRAME),
            Rod(v(-0.22, 0.06, sz + 0.05f), v(-0.22, 1.1, sz - 0.04f), 0.022f, Palette.FRAME),
            Rod(v(0.22, 0.06, sz + 0.3f), v(0.22, 0.85, sz - 0.02f), 0.018f, Palette.FRAME),
            Rod(v(-0.22, 0.06, sz + 0.3f), v(-0.22, 0.85, sz - 0.02f), 0.018f, Palette.FRAME),
        ))
        val g = Gait(stride = 0.27f, lift = 0.14f, duty = 0.62f, hipY = 0.83f, lean = 50f, armSwing = 0f, rootZ = -0.36f,
            period = 0.9f, kneeDrive = 0.12f, width = 0.11f, neckFlex = 20f, reach = 0.845f)
        gait(g, effort = 1f, cycles = 2) { p, _ ->
            p.both(arm = ik(0.22, 1.0, sz - 0.03f, pole = v(0.4, -1, -0.3), grip = V3.UP))
        }
        hidden += View.CIMA
    }

    fun puxarTreno() = motion(View.LADO) {
        val sz = 1.45f
        prop(sled(sz))
        // Corda do trenó até as mãos.
        prop(Prop { s ->
            val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            listOf(Cable(v(0, 0.1, sz - 0.05f), m, 3.5f, Palette.WOOD), Rod(s.hand(Side.L), s.hand(Side.R), 0.018f, Palette.PAD))
        })
        val g = Gait(stride = 0.17f, lift = 0.1f, duty = 0.66f, hipY = 0.74f, lean = 10f, armSwing = 0f, rootZ = 0f,
            period = 1.0f, width = 0.13f, backward = true, reach = 0.84f, neckFlex = 5f)
        gait(g, effort = 0.9f, cycles = 2) { p, _ ->
            p.both(arm = ik(0.1, 0.86, 0.48, pole = v(0.3, -1, -0.2)))
        }
        hidden += View.CIMA
    }

    fun skippingAlto() = motion(View.LADO) {
        // Corrida no lugar com joelhos na altura do quadril, na ponta dos pés.
        val n = 12
        val period = 0.62f
        for (i in 0 until n) {
            val p = i.toFloat() / n
            fun leg(ph: Float, sx: Float): Pair<V3, V3> {
                val q = ((ph % 1f) + 1f) % 1f
                return if (q < 0.42f) {
                    v(sx, Body.ANKLE_Y + 0.05f, 0.02f) to v(0, -0.55, 1).norm()
                } else {
                    val u = (q - 0.42f) / 0.58f
                    val s = sin(PIf * u)
                    v(sx, Body.ANKLE_Y + 0.05f + 0.46f * s, 0.02f + 0.3f * s) to v(0, -0.8, 1).norm()
                }
            }
            val (aL, eL) = leg(p, 0.1f)
            val (aR, eR) = leg(p + 0.5f, -0.1f)
            val y = Body.HIP_Y - 0.02f + 0.02f * cos(4 * PIf * (p - 0.7f))
            val arm = 38f * cos(2 * PIf * (p + 0.29f))
            val pose = Pose(root = v(0, y, -0.04), pitch = -2f, neckFlex = 2f)
                .feet(aL, aR, endL = eL, endR = eR)
                .copy(armL = swingArm(arm, 88f), armR = br.com.rumoaos5km.motion.mirror(swingArm(-arm, 88f)))
            key(pose, hold = 0f, move = period / n, effort = 0.85f, ease = Ease.LINEAR)
        }
        hidden += View.CIMA
    }

    fun passadasSaltadas() = motion(View.LADO) {
        // Passadas longas com fase aérea: perna de trás estendida, joelho da frente alto (no lugar).
        val toes = v(0, -0.7, 1).norm()
        fun arms(p: Pose, l: Float) = p.copy(armL = swingArm(l, 75f), armR = br.com.rumoaos5km.motion.mirror(swingArm(-l, 75f)))
        val push = arms(Pose(root = v(0, 0.9, 0.0), pitch = 10f, neckFlex = -6f)
            .feet(v(0.1, 0.42, 0.3), v(-0.1, Body.ANKLE_Y + 0.05f, -0.38), endL = v(0, -0.3, 1).norm(), endR = toes), -45f)
        val air = arms(Pose(root = v(0, 1.1, 0.0), pitch = 8f, neckFlex = -6f)
            .feet(v(0.1, 0.56, 0.36), v(-0.1, 0.48, -0.55), endL = v(0, -0.25, 1).norm(), endR = toes), -55f)
        val land = arms(Pose(root = v(0, 0.98, 0.0), pitch = 6f, neckFlex = -4f)
            .feet(v(0.1, Body.ANKLE_Y + 0.02f, 0.16), v(-0.1, 0.42, -0.45), endL = V3.FWD, endR = toes), -25f)
        val mid = arms(Pose(root = v(0, 0.92, -0.04), pitch = 8f, neckFlex = -4f)
            .feet(v(0.1, Body.ANKLE_Y, -0.1), v(-0.1, 0.3, -0.12), endL = V3.FWD, endR = toes), 10f)
        for (side in 0..1) {
            fun m(p: Pose) = if (side == 0) p else p.mirrored()
            key(m(push), hold = 0f, move = 0.22f, effort = 1f, ease = Ease.OUT)
            key(m(air), hold = 0f, move = 0.2f, effort = 0.6f, ease = Ease.IN)
            key(m(land), hold = 0f, move = 0.1f, effort = 0.8f, ease = Ease.LINEAR)
            key(m(mid), hold = 0f, move = 0.12f, effort = 1f, ease = Ease.LINEAR)
        }
        hidden += View.CIMA
    }

    // =====================================================================================
    // Pedivela (bikes): pés presos aos pedais girando em volta do eixo
    // =====================================================================================

    private class Crank(val c: V3, val r: Float = 0.17f, val q: Float = 0.11f, val ankleOff: V3 = v(0, 0.075, -0.12), val footDir: V3 = v(0, -0.25, 1).norm())

    /** Pedal do lado [sx] (+1 esq.) com o pedivela esquerdo no ângulo [th] (0 = à frente; 90 = embaixo). */
    private fun Crank.pedal(th: Float, sx: Float): V3 {
        val a = rad(if (sx > 0) th else th + 180f)
        return c + v(q * sx, -r * sin(a), r * cos(a))
    }

    private fun Crank.legs(p: Pose, th: Float): Pose = p.copy(
        legL = ank(pedal(th, 1f) + ankleOff, v(0.12, 0.2, 1), footDir),
        legR = ank(pedal(th, -1f) + ankleOff, v(-0.12, 0.2, 1), footDir),
    )

    /** Desenha os pedivelas e pedais a partir dos pés. */
    private fun Crank.prop(): Prop = Prop { s ->
        val out = mutableListOf<Shape>()
        out += disc(c, V3.LEFT, 0.07f, 0.03f, Palette.DARK_METAL, seeThrough = false)
        for (side in Side.entries) {
            val ped = s.leg(side).end - ankleOff
            val cc = v(ped.x * 0.7f, c.y, c.z)
            out += Rod(cc, ped, 0.016f, Palette.METAL)
            out += Box(ped + v(0, -0.01, 0.0), Rot.I, v(0.045, 0.012, 0.06), Palette.DARK_METAL)
        }
        out
    }

    /** Gira o pedivela: [revs] voltas, cada uma em [period] s, chamando [pose] com o ângulo. */
    private fun MotionBuilder.pedal(revs: Int, period: Float, effort: Float, steps: Int = 12, start: Float = 0f, pose: (Float) -> Pose) {
        for (r in 0 until revs) for (i in 0 until steps) {
            val th = start + 360f * i / steps
            key(pose(th), hold = 0f, move = period / steps, effort = effort, ease = Ease.LINEAR)
        }
    }

    // ---------------------------------------------------------------- Bike vertical

    private val uprightCrank = Crank(v(0, 0.32, 0.0))
    private val UPRIGHT_SEAT = v(0, 1.04, -0.22)
    private val UPRIGHT_BAR = v(0, 1.12, 0.42)

    private fun uprightBike(withBars: Boolean = true): Prop {
        val seat = UPRIGHT_SEAT
        val out = mutableListOf<Shape>()
        // Selim, canote e quadro.
        out += Box(v(0, seat.y - 0.1f, seat.z - 0.02f), Rot.I, v(0.11, 0.03, 0.13), Palette.PAD)
        out += Rod(v(0, seat.y - 0.13f, seat.z), v(0, 0.35, -0.06), 0.03f, Palette.FRAME)
        out += Rod(v(0, 0.35, -0.06), v(0, 0.1, -0.12), 0.04f, Palette.FRAME)
        out += Rod(v(0, 0.35, -0.06), v(0, 0.62, 0.4), 0.04f, Palette.FRAME)
        out += Rod(v(0, 0.12, 0.45), v(0, UPRIGHT_BAR.y - 0.05f, 0.4), 0.04f, Palette.FRAME)
        // Volante (carenagem) na frente e base.
        out += disc(v(0, 0.36, 0.34), V3.LEFT, 0.24f, 0.12f, Palette.FRAME, seeThrough = false)
        out += box(v(-0.28, 0, -0.18), v(0.28, 0.05, -0.08), Palette.FRAME)
        out += box(v(-0.28, 0, 0.42), v(0.28, 0.05, 0.52), Palette.FRAME)
        out += box(v(-0.03, 0, -0.18), v(0.03, 0.12, 0.52), Palette.FRAME)
        if (withBars) {
            out += Rod(v(-0.22, UPRIGHT_BAR.y, UPRIGHT_BAR.z), v(0.22, UPRIGHT_BAR.y, UPRIGHT_BAR.z), 0.02f, Palette.DARK_METAL)
            out += Rod(v(-0.22, UPRIGHT_BAR.y, UPRIGHT_BAR.z), v(-0.22, UPRIGHT_BAR.y + 0.05f, UPRIGHT_BAR.z + 0.12f), 0.02f, Palette.DARK_METAL)
            out += Rod(v(0.22, UPRIGHT_BAR.y, UPRIGHT_BAR.z), v(0.22, UPRIGHT_BAR.y + 0.05f, UPRIGHT_BAR.z + 0.12f), 0.02f, Palette.DARK_METAL)
        }
        out += tiltedBox(v(0, UPRIGHT_BAR.y + 0.06f, 0.45), v(0.08, 0.01, 0.05), -70f, Palette.PAD)
        return static(out)
    }

    private fun MotionBuilder.uprightRide(period: Float, revs: Int, lean: Float, effort: Float, handZ: Float = 0.42f) {
        val cr = uprightCrank
        pedal(revs, period, effort) { th ->
            val sway = 0.6f * sin(rad(th))
            cr.legs(Pose(root = UPRIGHT_SEAT + v(0, 0.004f * cos(rad(2 * th)), 0), pitch = lean, roll = sway, flex = 4f, neckFlex = -lean * 0.5f), th)
                .both(arm = ik(0.22, UPRIGHT_BAR.y, handZ, pole = v(0.6, -1, -0.4), grip = V3.LEFT))
        }
    }

    fun bicicletaModerada() = motion(View.LADO) {
        prop(uprightBike(), uprightCrank.prop())
        uprightRide(period = 0.72f, revs = 2, lean = 14f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun bicicletaIntensa() = motion(View.LADO) {
        prop(uprightBike(), uprightCrank.prop())
        uprightRide(period = 0.6f, revs = 3, lean = 24f, effort = 0.95f, handZ = 0.5f)
        hidden += View.CIMA
    }

    fun bicicletaIntervalada() = motion(View.LADO) {
        prop(uprightBike(), uprightCrank.prop())
        // Tiro (cadência alta, tronco à frente) e recuperação leve.
        uprightRide(period = 0.5f, revs = 4, lean = 26f, effort = 1f, handZ = 0.5f)
        uprightRide(period = 1.0f, revs = 2, lean = 12f, effort = 0.3f, handZ = 0.42f)
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- Bike horizontal (encosto)

    private val recCrank = Crank(v(0, 0.42, 0.4), ankleOff = v(0, 0.065, -0.1), footDir = v(0, 0.35, 1).norm())
    private val REC_SEAT = v(0, 0.55, -0.34)

    private fun recumbentBike(): Prop {
        val out = mutableListOf<Shape>()
        val s = REC_SEAT
        out += Box(v(0, s.y - 0.1f, s.z + 0.02f), Rot.I, v(0.2, 0.04, 0.18), Palette.PAD)
        // Encosto em tela (moldura + tiras): um encosto cheio esconderia o atleta na vista de trás.
        val bc = v(0, s.y + 0.22f, s.z - 0.24f); val up = v(0, cosD(20f), -sinD(20f))
        val corners = listOf(bc + v(-0.2, 0, 0) - up * 0.3f, bc + v(0.2, 0, 0) - up * 0.3f, bc + v(0.2, 0, 0) + up * 0.3f, bc + v(-0.2, 0, 0) + up * 0.3f)
        for (i in 0 until 4) out += Rod(corners[i], corners[(i + 1) % 4], 0.022f, Palette.PAD)
        for (k in 1..4) { val t = k / 5f; out += Cable(lerp(corners[0], corners[3], t), lerp(corners[1], corners[2], t), 2.2f, Palette.PAD) }
        out += box(v(-0.05, 0, s.z - 0.25f), v(0.05, s.y - 0.13f, s.z + 0.1f), Palette.FRAME)
        out += Rod(v(0, 0.2, s.z + 0.1f), v(0, 0.42, 0.35), 0.045f, Palette.FRAME)
        out += disc(v(0, 0.42, 0.52), V3.LEFT, 0.22f, 0.14f, Palette.FRAME, seeThrough = false)
        out += Rod(v(0, 0.55, 0.55), v(0, 1.0, 0.62), 0.035f, Palette.FRAME)
        out += tiltedBox(v(0, 1.04, 0.6), v(0.13, 0.012, 0.09), 50f, Palette.PAD)
        out += box(v(-0.3, 0, s.z - 0.25f), v(0.3, 0.05, s.z - 0.15f), Palette.FRAME)
        out += box(v(-0.3, 0, 0.6), v(0.3, 0.05, 0.7), Palette.FRAME)
        out += box(v(-0.04, 0, s.z - 0.25f), v(0.04, 0.2, 0.7), Palette.FRAME)
        // Pegadores laterais no assento.
        for (x in listOf(-0.27f, 0.27f)) {
            out += Rod(v(x * 0.75f, s.y - 0.1f, s.z + 0.05f), v(x, s.y - 0.06f, s.z + 0.12f), 0.018f, Palette.FRAME)
            out += Rod(v(x, s.y - 0.06f, s.z + 0.12f), v(x, s.y - 0.06f, s.z + 0.28f), 0.022f, Palette.DARK_METAL)
        }
        return static(out)
    }

    fun bicicletaLeve() = motion(View.LADO) {
        prop(recumbentBike(), recCrank.prop())
        pedal(2, 0.85f, 0.4f) { th ->
            recCrank.legs(Pose(root = REC_SEAT, pitch = -20f, neckFlex = 14f), th)
                .both(arm = ik(0.27, REC_SEAT.y - 0.06f, REC_SEAT.z + 0.2f, pole = v(0.5, -0.3, -1), grip = V3.FWD))
        }
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- Spinning

    private val spinCrank = Crank(v(0, 0.3, 0.0))
    private val SPIN_SEAT = v(0, 1.02, -0.27)

    private fun spinBike(): Prop {
        val out = mutableListOf<Shape>()
        val s = SPIN_SEAT
        out += Box(v(0, s.y - 0.1f, s.z - 0.02f), Rot.I, v(0.07, 0.025, 0.13), Palette.PAD)
        out += Rod(v(0, s.y - 0.12f, s.z), v(0, 0.3, -0.08), 0.028f, Palette.METAL)
        out += Rod(v(0, 0.3, -0.08), v(0, 0.08, -0.2), 0.045f, Palette.FRAME)
        out += Rod(v(0, 0.3, -0.08), v(0, 0.75, 0.38), 0.045f, Palette.FRAME)
        out += Rod(v(0, 0.75, 0.38), v(0, 1.02, 0.44), 0.03f, Palette.METAL)
        // Guidão em "chifre".
        out += Rod(v(-0.2, 1.06, 0.44), v(0.2, 1.06, 0.44), 0.02f, Palette.DARK_METAL)
        for (sx in listOf(-1f, 1f)) out += Rod(v(sx * 0.2f, 1.06, 0.44), v(sx * 0.17f, 1.14, 0.6), 0.02f, Palette.DARK_METAL)
        // Volante pesado na frente.
        out += disc(v(0, 0.42, 0.48), V3.LEFT, 0.24f, 0.06f, Palette.DARK_METAL, seeThrough = false)
        out += disc(v(0, 0.42, 0.48), V3.LEFT, 0.07f, 0.08f, Palette.METAL, seeThrough = false)
        out += Rod(v(0, 0.66, 0.48), v(0, 0.08, 0.62), 0.04f, Palette.FRAME)
        out += box(v(-0.3, 0, -0.25), v(0.3, 0.06, -0.15), Palette.FRAME)
        out += box(v(-0.3, 0, 0.55), v(0.3, 0.06, 0.65), Palette.FRAME)
        return static(out)
    }

    private fun spinSeated(th: Float, lean: Float = 36f) = spinCrank.legs(Pose(root = SPIN_SEAT, pitch = lean, roll = 0.6f * sin(rad(th)), flex = 6f, neckFlex = -24f), th)
        .both(arm = ik(0.18, 1.07, 0.46, pole = v(0.7, -1, -0.2), grip = V3.LEFT))

    private fun spinStanding(th: Float) = spinCrank.legs(
        Pose(root = v(0.012f * sin(rad(th)), 1.05f + 0.012f * cos(rad(2 * th)), -0.05f), pitch = 32f, roll = 3f * sin(rad(th)), flex = 4f, neckFlex = -22f), th)
        .both(arm = ik(0.17, 1.14, 0.58, pole = v(0.7, -1, -0.2), grip = V3.FWD))

    /** Mistura sentado → em pé conforme [w] (0..1). */
    private fun spinBlend(th: Float, w: Float, lean: Float = 36f) =
        br.com.rumoaos5km.motion.lerpPose(spinSeated(th, lean), spinStanding(th), smooth(w))

    fun spinningModerado() = motion(View.LADO) {
        prop(spinBike(), spinCrank.prop())
        pedal(2, 0.75f, 0.6f) { spinSeated(it) }
        // Levanta durante uma volta, fica em pé, e senta de novo.
        pedal(1, 0.85f, 0.75f) { spinBlend(it, it / 360f) }
        pedal(2, 0.85f, 0.85f) { spinStanding(it) }
        pedal(1, 0.85f, 0.7f) { spinBlend(it, 1f - it / 360f) }
        hidden += View.CIMA
    }

    fun spinningIntenso() = motion(View.LADO) {
        prop(spinBike(), spinCrank.prop())
        // Subida em pé com carga alta (cadência baixa) e sprint sentado.
        pedal(3, 0.95f, 1f) { spinStanding(it) }
        pedal(1, 0.7f, 0.9f) { spinBlend(it, 1f - it / 360f, lean = 42f) }
        pedal(4, 0.46f, 0.95f) { spinSeated(it, lean = 42f) }
        pedal(1, 0.7f, 0.9f) { spinBlend(it, it / 360f, lean = 42f) }
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- Air bike

    private val AIR_PIVOT = v(0.28, 0.42, 0.2)
    private const val AIR_LEVER = 0.78f

    private fun airHand(phi: Float, sx: Float) = v(AIR_PIVOT.x * sx, AIR_PIVOT.y + AIR_LEVER * cosD(phi), AIR_PIVOT.z + AIR_LEVER * sinD(phi))

    private fun airBikeProp(): List<Prop> {
        val fan = static(
            disc(v(0, 0.52, 0.62), V3.LEFT, 0.34f, 0.2f, 0xFF2A3A47.toInt(), seeThrough = false),
            disc(v(0, 0.52, 0.62), V3.LEFT, 0.12f, 0.22f, Palette.DARK_METAL, seeThrough = false),
            Rod(v(0, 0.12, 0.62), v(0, 0.3, 0.62), 0.04f, Palette.FRAME),
            box(v(-0.3, 0, 0.55), v(0.3, 0.06, 0.7), Palette.FRAME),
            box(v(-0.28, 0, -0.18), v(0.28, 0.05, -0.08), Palette.FRAME),
            box(v(-0.03, 0, -0.18), v(0.03, 0.12, 0.62), Palette.FRAME),
            Box(v(0, UPRIGHT_SEAT.y - 0.1f, UPRIGHT_SEAT.z - 0.02f), Rot.I, v(0.12, 0.035, 0.14), Palette.PAD),
            Rod(v(0, UPRIGHT_SEAT.y - 0.13f, UPRIGHT_SEAT.z), v(0, 0.35, -0.06), 0.03f, Palette.FRAME),
            Rod(v(0, 0.35, -0.06), v(0, 0.1, -0.12), 0.04f, Palette.FRAME),
            Rod(v(0, 0.35, -0.06), v(0, 0.5, 0.45), 0.045f, Palette.FRAME),
            Rod(v(-AIR_PIVOT.x, AIR_PIVOT.y, AIR_PIVOT.z), v(AIR_PIVOT.x, AIR_PIVOT.y, AIR_PIVOT.z), 0.025f, Palette.FRAME),
            tiltedBox(v(0, 0.92, 0.6), v(0.07, 0.01, 0.05), -70f, Palette.PAD),
            Rod(v(0, 0.75, 0.6), v(0, 0.9, 0.6), 0.025f, Palette.FRAME),
        )
        // Braços móveis do pivô até as mãos (pegada vertical).
        val levers = Prop { s ->
            Side.entries.flatMap { side ->
                val h = s.hand(side)
                val sx = side.sign
                val pv = v(AIR_PIVOT.x * sx, AIR_PIVOT.y, AIR_PIVOT.z)
                val d = (h - pv).norm()
                listOf(sphere(pv, 0.035f, Palette.DARK_METAL), Rod(pv - d * 0.12f, h + d * 0.08f, 0.022f, Palette.FRAME))
            }
        }
        return listOf(fan, levers, uprightCrank.prop())
    }

    private fun MotionBuilder.airRide(period: Float, revs: Int, lean: Float, effort: Float, amp: Float) {
        val cr = uprightCrank
        pedal(revs, period, effort) { th ->
            val phiL = -amp * cos(rad(th)) - 2f
            val phiR = -amp * cos(rad(th + 180f)) - 2f
            cr.legs(Pose(root = UPRIGHT_SEAT, pitch = lean, twist = -0.12f * amp * cos(rad(th)), flex = 4f, neckFlex = -lean * 0.5f), th)
                .copy(
                    armL = Ik(airHand(phiL, 1f), Frame.WORLD, v(0.6, -0.6, -1), grip = V3.UP),
                    armR = Ik(airHand(phiR, -1f), Frame.WORLD, v(-0.6, -0.6, -1), grip = V3.UP),
                )
        }
    }

    fun airBike() = motion(View.LADO) {
        airBikeProp().forEach { prop(it) }
        airRide(period = 0.85f, revs = 2, lean = 12f, effort = 0.65f, amp = 17f)
        hidden += View.CIMA
    }

    fun airBikeTiros() = motion(View.LADO) {
        airBikeProp().forEach { prop(it) }
        airRide(period = 0.5f, revs = 4, lean = 20f, effort = 1f, amp = 22f)
        airRide(period = 1.1f, revs = 2, lean = 8f, effort = 0.25f, amp = 10f)
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- Elíptico

    private val ELL_C = v(0, 0.34, 0.02)
    private val ELL_PIVOT = v(0.27, 0.5, 0.29)
    private const val ELL_LEVER = 0.86f

    private fun ellPedal(p: Float, sx: Float, a: Float, b: Float): V3 {
        val ph = 2 * PIf * (if (sx > 0) p else p + 0.5f)
        return ELL_C + v(0.11f * sx, -b * sin(ph), a * cos(ph))
    }

    private fun ellHand(phi: Float, sx: Float) = v(ELL_PIVOT.x * sx, ELL_PIVOT.y + ELL_LEVER * cosD(phi), ELL_PIVOT.z + ELL_LEVER * sinD(phi))

    private fun ellipticalProps(): List<Prop> {
        val frame = static(
            box(v(-0.06, 0, -0.75), v(0.06, 0.08, 0.6), Palette.FRAME),
            box(v(-0.3, 0, -0.75), v(0.3, 0.05, -0.65), Palette.FRAME),
            box(v(-0.22, 0, 0.35), v(0.22, 0.42, 0.72), Palette.FRAME),
            disc(v(0, 0.3, 0.55), V3.LEFT, 0.2f, 0.36f, 0xFF2A3A47.toInt(), seeThrough = false),
            Rod(v(0, 0.4, 0.55), v(0, 1.28, 0.42), 0.035f, Palette.FRAME),
            tiltedBox(v(0, 1.34, 0.42), v(0.14, 0.012, 0.09), -55f, Palette.PAD),
            Rod(v(-ELL_PIVOT.x, ELL_PIVOT.y, ELL_PIVOT.z), v(ELL_PIVOT.x, ELL_PIVOT.y, ELL_PIVOT.z), 0.025f, Palette.FRAME),
        )
        val moving = Prop { s ->
            val out = mutableListOf<Shape>()
            for (side in Side.entries) {
                val sx = side.sign
                val pv = v(ELL_PIVOT.x * sx, ELL_PIVOT.y, ELL_PIVOT.z)
                val h = s.hand(side)
                val d = (h - pv).norm()
                val low = pv - d * 0.16f
                out += sphere(pv, 0.035f, Palette.DARK_METAL)
                out += Rod(low, h + d * 0.1f, 0.022f, Palette.FRAME)
                // Pedal sob o pé e braço do pedal até a alavanca e até o trilho de trás.
                val l = s.leg(side)
                val ped = v(l.end.x, l.end.y - 0.1f, l.end.z + 0.05f)
                out += Box(ped, Rot.I, v(0.07, 0.015, 0.17), Palette.DARK_METAL)
                out += Rod(ped + v(0, -0.02, -0.15), v(0.03f * sx, 0.1, -0.7), 0.022f, Palette.METAL)
                out += Rod(ped + v(0, -0.01, 0.1), low, 0.018f, Palette.METAL)
            }
            out
        }
        return listOf(frame, moving)
    }

    private fun MotionBuilder.elliptical(period: Float, cycles: Int, effort: Float, a: Float, b: Float, amp: Float, lean: Float) {
        val n = 12
        repeat(cycles) {
            for (i in 0 until n) {
                val p = i.toFloat() / n
                val aL = ellPedal(p, 1f, a, b) + v(0, 0.1, -0.05)
                val aR = ellPedal(p, -1f, a, b) + v(0, 0.1, -0.05)
                val phiL = -amp * cos(2 * PIf * p) // pé esquerdo à frente -> alavanca esquerda puxada
                val pose = Pose(root = v(0, 1.18f + 0.01f * cos(4 * PIf * p), -0.04), pitch = lean, twist = 0.15f * amp * cos(2 * PIf * p), neckFlex = -lean * 0.6f)
                    .feet(aL, aR, endL = V3.FWD, endR = V3.FWD)
                    .copy(
                        armL = Ik(ellHand(phiL, 1f), Frame.WORLD, v(0.5, -0.6, -1), grip = V3.UP),
                        armR = Ik(ellHand(-phiL, -1f), Frame.WORLD, v(-0.5, -0.6, -1), grip = V3.UP),
                    )
                key(pose, hold = 0f, move = period / n, effort = effort, ease = Ease.LINEAR)
            }
        }
    }

    fun elipticoModerado() = motion(View.LADO) {
        ellipticalProps().forEach { prop(it) }
        elliptical(period = 1.1f, cycles = 2, effort = 0.6f, a = 0.2f, b = 0.07f, amp = 11f, lean = 3f)
        hidden += View.CIMA
    }

    fun elipticoIntenso() = motion(View.LADO) {
        ellipticalProps().forEach { prop(it) }
        elliptical(period = 0.8f, cycles = 3, effort = 1f, a = 0.24f, b = 0.09f, amp = 16f, lean = 7f)
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- Remo ergômetro

    private const val ROW_SEAT_Y = 0.4f
    private val ROW_ANKLE = v(0.11, 0.25, 0.6)

    private fun rower(): List<Prop> {
        val frame = static(
            box(v(-0.06, 0.24, -1.15), v(0.06, 0.3, 0.75), Palette.METAL),
            box(v(-0.05, 0, -1.2), v(0.05, 0.27, -1.1), Palette.FRAME),
            box(v(-0.25, 0, -1.2), v(0.25, 0.04, -1.1), Palette.FRAME),
            // Apoio dos pés (inclinado) com fitas.
            tiltedBox(v(0.11, 0.25, 0.67), v(0.06, 0.15, 0.015), -40f, Palette.PAD),
            tiltedBox(v(-0.11, 0.25, 0.67), v(0.06, 0.15, 0.015), -40f, Palette.PAD),
            // Volante (gaiola) e monitor.
            disc(v(0, 0.45, 0.95), V3.LEFT, 0.2f, 0.26f, 0xFF2A3A47.toInt(), seeThrough = false),
            box(v(-0.25, 0, 0.85), v(0.25, 0.05, 1.05), Palette.FRAME),
            box(v(-0.05, 0.1, 0.72), v(0.05, 0.3, 1.0), Palette.FRAME),
            Rod(v(0, 0.66, 0.9), v(0, 1.0, 0.75), 0.02f, Palette.FRAME),
            tiltedBox(v(0, 1.02, 0.73), v(0.1, 0.07, 0.012), -20f, Palette.PAD),
        )
        val moving = Prop { s ->
            val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val pel = s.pelvis
            listOf(
                Box(v(0, ROW_SEAT_Y - 0.03f, pel.z - 0.02f), Rot.I, v(0.14, 0.03, 0.15), Palette.PAD),
                Box(v(0, 0.33, pel.z - 0.02f), Rot.I, v(0.07, 0.03, 0.09), Palette.DARK_METAL),
                Cable(v(0, 0.52, 0.8), m, 2.2f, Palette.DARK_METAL),
                Rod(s.hand(Side.L) + v(0.05, 0, 0), s.hand(Side.R) - v(0.05, 0, 0), 0.016f, Palette.PAD),
            )
        }
        return listOf(frame, moving)
    }

    private fun rowPose(rootZ: Float, pitch: Float, handY: Float, handZ: Float): Pose =
        Pose(root = v(0, ROW_SEAT_Y + 0.07f, rootZ), pitch = pitch, neckFlex = -pitch * 0.5f)
            .feet(ROW_ANKLE, ROW_ANKLE.mirrorX(), poleL = v(0.2, 1, 0.3), endL = v(0, 0.75, 0.65).norm(), endR = v(0, 0.75, 0.65).norm())
            .both(arm = ik(0.2, handY, handZ, pole = v(0.6, -0.2, -1), grip = V3.LEFT))

    private fun MotionBuilder.rowStroke(drive: Float, recovery: Float, layback: Float, effort: Float) {
        val catch = rowPose(0.08f, 28f, 0.62f, 0.66f)
        val legsDone = rowPose(-0.19f, 24f, 0.68f, 0.42f)
        val swing = rowPose(-0.21f, -layback, 0.74f, 0.22f)
        val finish = rowPose(-0.21f, -layback, 0.8f, -0.02f)
        val armsAway = rowPose(-0.21f, -layback + 4f, 0.72f, 0.26f)
        val bodyOver = rowPose(-0.19f, 26f, 0.66f, 0.46f)
        key(catch, hold = 0.05f, move = drive * 0.45f, effort = 1f, ease = Ease.IN_OUT)
        key(legsDone, hold = 0f, move = drive * 0.3f, effort = 1f, ease = Ease.LINEAR)
        key(swing, hold = 0f, move = drive * 0.25f, effort = 1f, ease = Ease.OUT)
        key(finish, hold = 0.05f, move = recovery * 0.2f, effort = 0.6f)
        key(armsAway, hold = 0f, move = recovery * 0.25f, effort = 0.3f)
        key(bodyOver, hold = 0f, move = recovery * 0.55f, effort = 0.2f)
    }

    fun remoModerado() = motion(View.LADO) {
        rower().forEach { prop(it) }
        rowStroke(drive = 0.85f, recovery = 1.6f, layback = 14f, effort = 0.8f)
        hidden += View.CIMA
    }

    fun remoIntenso() = motion(View.LADO) {
        rower().forEach { prop(it) }
        rowStroke(drive = 0.65f, recovery = 1.15f, layback = 18f, effort = 1f)
        rowStroke(drive = 0.65f, recovery = 1.15f, layback = 18f, effort = 1f)
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- Simulador de escada

    private const val STEP_H = 0.2f
    private const val STEP_D = 0.25f
    private const val STAIR_Y = 0.42f

    private fun stairGait(period: Float, lean: Float) = Gait(
        stride = STEP_D / 2, lift = 0.1f, duty = 0.55f, hipY = 1.5f, lean = lean, armSwing = 0f,
        floorY = STAIR_Y, slope = kotlin.math.atan(STEP_H / STEP_D) * 180f / PIf, flatFeet = true, pushOff = 0f,
        swingToe = 0.1f, period = period, reach = 0.84f, width = 0.11f,
    )

    private fun stairMachine(): List<Prop> {
        val slope = STEP_H / STEP_D
        val frame = static(
            box(v(-0.42, 0, -0.65), v(0.42, 0.12, 0.85), Palette.FRAME),
            // Longarinas laterais ao longo da escada.
            Rod(v(0.39, 0.12, -0.55), v(0.39, 1.0, 0.55), 0.03f, Palette.FRAME),
            Rod(v(-0.39, 0.12, -0.55), v(-0.39, 1.0, 0.55), 0.03f, Palette.FRAME),
            // Corrimãos.
            Rod(v(0.37, 0.98, -0.2), v(0.37, 1.33, 0.12), 0.022f, Palette.DARK_METAL),
            Rod(v(-0.37, 0.98, -0.2), v(-0.37, 1.33, 0.12), 0.022f, Palette.DARK_METAL),
            Rod(v(0.37, 1.33, 0.12), v(0.37, 1.33, 0.55), 0.022f, Palette.DARK_METAL),
            Rod(v(-0.37, 1.33, 0.12), v(-0.37, 1.33, 0.55), 0.022f, Palette.DARK_METAL),
            Rod(v(0.37, 0.12, 0.75), v(0.37, 1.33, 0.55), 0.028f, Palette.FRAME),
            Rod(v(-0.37, 0.12, 0.75), v(-0.37, 1.33, 0.55), 0.028f, Palette.FRAME),
            Rod(v(0, 0.12, 0.8), v(0, 1.45, 0.66), 0.035f, Palette.FRAME),
            tiltedBox(v(0, 1.48, 0.64), v(0.13, 0.01, 0.08), -60f, Palette.PAD),
        )
        // Degraus que descem junto com o pé de apoio (escada rolante ao contrário).
        val steps = Prop { s ->
            val la = s.leg(Side.L).end; val ra = s.leg(Side.R).end
            val low = if (la.y < ra.y) la else ra
            val top0 = low.y - Body.ANKLE_Y
            val zc0 = low.z + 0.06f
            val out = mutableListOf<Shape>()
            for (k in -4..5) {
                val top = top0 + k * STEP_H
                val zc = zc0 + k * STEP_D
                if (top < 0.2f || top > 1.05f) continue
                out += box(v(-0.34, top - STEP_H, zc - STEP_D / 2), v(0.34, top, zc + STEP_D / 2), if (k % 2 == 0) 0xFF33414C.toInt() else 0xFF2B3843.toInt())
            }
            if (slope < 0f) out.clear()
            out
        }
        return listOf(frame, steps)
    }

    fun simuladorDeEscada() = motion(View.LADO) {
        stairMachine().forEach { prop(it) }
        val g = stairGait(period = 1.3f, lean = 8f)
        gait(g, effort = 0.8f, cycles = 2) { p, _ ->
            // Mãos apoiadas de leve nos corrimãos.
            p.both(arm = ik(0.34, 1.33, 0.3, pole = v(0.5, -1, -0.5), grip = V3.FWD))
        }
        hidden += View.CIMA
    }

    fun simuladorDeEscadaIntervalado() = motion(View.LADO) {
        stairMachine().forEach { prop(it) }
        // Ritmo alto sem as mãos (braços balançando) e recuperação lenta apoiando de leve.
        gait(stairGait(period = 0.85f, lean = 12f).copy(armSwing = 26f, elbow = 85f), effort = 1f, cycles = 3)
        gait(stairGait(period = 1.5f, lean = 8f).copy(armSwing = 12f, elbow = 70f), effort = 0.4f, cycles = 1)
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- Ski erg

    private fun skiErgMachine(): Prop = Prop { s ->
        val out = mutableListOf<Shape>(
            box(v(-0.06, 0, 0.56), v(0.06, 2.15, 0.68), Palette.FRAME),
            box(v(-0.3, 0, 0.5), v(0.3, 0.05, 0.85), Palette.FRAME),
            box(v(-0.2, 2.1, 0.45), v(0.2, 2.24, 0.72), Palette.FRAME),
            disc(v(0, 0.55, 0.68), V3.LEFT, 0.18f, 0.22f, 0xFF2A3A47.toInt(), seeThrough = false),
            tiltedBox(v(0, 1.55, 0.53), v(0.11, 0.08, 0.012), -10f, Palette.PAD),
            box(v(-0.35, 0, -0.55), v(0.35, 0.03, 0.45), Palette.MAT),
        )
        for (side in Side.entries) {
            val h = s.hand(side)
            val top = v(0.15f * side.sign, 2.12, 0.47)
            out += sphere(top, 0.03f, Palette.DARK_METAL)
            out += Cable(top, h + v(0, 0.06, 0), 1.8f, Palette.CABLE)
            out += Rod(h + v(0, 0.07, 0), h - v(0, 0.07, 0), 0.02f, Palette.PAD)
        }
        out
    }

    private fun skiTop() = Pose(root = v(0, Body.HIP_Y - 0.01f, -0.02), pitch = -2f, neckFlex = -8f, shrugL = 0.4f, shrugR = 0.4f)
        .feet(v(0.13, Body.ANKLE_Y, 0.0), v(-0.13, Body.ANKLE_Y, 0.0))
        .both(arm = ik(0.17, 1.98, 0.3, pole = v(0.6, 0.2, -1), grip = V3.UP))

    private fun skiBottom(depth: Float) = Pose(root = v(0, 0.86f - 0.05f * depth, -0.16f - 0.04f * depth), pitch = 40f + 8f * depth, flex = 6f, neckFlex = -22f)
        .feet(v(0.13, Body.ANKLE_Y, 0.0), v(-0.13, Body.ANKLE_Y, 0.0), poleL = v(0.2, 0, 1))
        .both(arm = ik(0.21, 0.74f - 0.05f * depth, 0.2, pole = v(0.4, 0.3, -1), grip = V3.UP))

    private fun skiMid() = Pose(root = v(0, 0.92, -0.08), pitch = 22f, flex = 3f, neckFlex = -14f)
        .feet(v(0.13, Body.ANKLE_Y, 0.0), v(-0.13, Body.ANKLE_Y, 0.0), poleL = v(0.2, 0, 1))
        .both(arm = ik(0.2, 1.38, 0.5, pole = v(0.6, 0.2, -1), grip = V3.UP))

    fun skiErg() = motion(View.LADO) {
        prop(skiErgMachine())
        key(skiTop(), hold = 0.2f, move = 0.35f, effort = 0.4f)
        key(skiMid(), hold = 0f, move = 0.35f, effort = 1f, ease = Ease.LINEAR)
        key(skiBottom(0f), hold = 0.15f, move = 1.1f, effort = 0.9f)
    }

    fun skiErgTiros() = motion(View.LADO) {
        prop(skiErgMachine())
        repeat(3) {
            key(skiTop(), hold = 0.05f, move = 0.25f, effort = 0.6f)
            key(skiMid(), hold = 0f, move = 0.25f, effort = 1f, ease = Ease.LINEAR)
            key(skiBottom(1f), hold = 0.05f, move = 0.7f, effort = 1f)
        }
        key(skiTop(), hold = 0.3f, move = 0.5f, effort = 0.3f)
        key(skiMid(), hold = 0f, move = 0.5f, effort = 0.5f, ease = Ease.LINEAR)
        key(skiBottom(0f), hold = 0.3f, move = 1.4f, effort = 0.4f)
    }

    // =====================================================================================
    // Saltos
    // =====================================================================================

    private val TOE = v(0, -0.65, 1).norm()
    private val FLAT = V3.FWD
    private const val A = Body.ANKLE_Y
    private const val W = 0.12f

    /** Pose com os dois pés em pontos do mundo e braços simétricos. */
    private fun bp(
        root: V3, pitch: Float = 0f, l: V3, r: V3 = l.mirrorX(), arm: Limb = fk(D.dir(8, 12), 10f),
        endL: V3 = FLAT, endR: V3 = endL, pole: V3 = v(0.25, 0, 1), flex: Float = 0f, neck: Float = Float.NaN,
    ): Pose = Pose(root = root, pitch = pitch, flex = flex, neckFlex = if (neck.isNaN()) -pitch * 0.55f else neck)
        .feet(l, r, poleL = pole, endL = endL, endR = endR)
        .both(arm = arm)

    /**
     * Passos (para a frente ou de costas) a partir dos pés em [lz]/[rz]: cada passo levanta o pé e o
     * põe no novo z; o quadril acompanha o pé de apoio. Fica na última posição (a próxima pose-chave segue).
     */
    private fun MotionBuilder.walk(lz0: Float, rz0: Float, steps: List<Pair<Side, Float>>, dt: Float = 0.3f, last: Boolean = true, armFn: (Pose) -> Pose = { it }) {
        var lz = lz0; var rz = rz0
        steps.forEachIndexed { i, (side, z) ->
            val stanceZ = if (side == Side.L) rz else lz
            val fromZ = if (side == Side.L) lz else rz
            val midZ = (fromZ + z) / 2
            val lift = { zz: Float -> v(0, A + 0.08f, zz) }
            val l1 = if (side == Side.L) lift(midZ) else v(0, A, lz)
            val r1 = if (side == Side.R) lift(midZ) else v(0, A, rz)
            key(armFn(bp(v(0, Body.HIP_Y - 0.03f, stanceZ * 0.7f + midZ * 0.3f), 0f, l1 + v(W, 0, 0), r1 + v(-W, 0, 0), endL = FLAT)), hold = 0f, move = dt, effort = 0.1f)
            if (side == Side.L) lz = z else rz = z
            val y = Body.HIP_Y - 0.03f - 0.08f * kotlin.math.abs(lz - rz)
            if (last || i < steps.size - 1) key(armFn(bp(v(0, y, (lz + rz) / 2), 0f, v(W, A, lz), v(-W, A, rz))), hold = 0f, move = dt, effort = 0.1f)
        }
    }

    private val ARMS_DOWN = fk(D.dir(8, 12), 10f)
    private val ARMS_BACK = fk(D.dir(50, 175), 12f)
    private val ARMS_UP = fk(D.dir(165, 8), 8f)
    private val ARMS_FWD = fk(D.dir(80, 5), 25f)

    fun agachamentoComSalto() = motion(View.LADO) {
        val f = v(0.15, A, 0.02)
        val bottom = bp(v(0, 0.52, -0.2), 36f, f, arm = ARMS_BACK, pole = v(0.4, 0, 1))
        val takeoff = bp(v(0, 1.02, 0.0), 4f, f + v(0, 0.08, 0), arm = ARMS_UP, endL = TOE)
        val peak = bp(v(0, 1.3, 0.0), 0f, f + v(0, 0.36, 0), arm = fk(D.dir(150, 10), 10f), endL = TOE)
        val land = bp(v(0, 1.0, 0.0), 6f, f + v(0, 0.07, 0), arm = ARMS_FWD, endL = TOE)
        val absorb = bp(v(0, 0.72, -0.1), 24f, f, arm = fk(D.dir(70, 5), 30f), pole = v(0.4, 0, 1))
        key(bottom, hold = 0.12f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.28f, effort = 1f, ease = Ease.OUT)
        key(peak, hold = 0.02f, move = 0.28f, effort = 0.5f, ease = Ease.IN)
        key(land, hold = 0f, move = 0.18f, effort = 0.7f, ease = Ease.OUT)
        key(absorb, hold = 0.05f, move = 0.45f, effort = 0.8f)
        hidden += View.CIMA
    }

    fun saltoVertical() = motion(View.LADO) {
        val f = v(0.12, A, 0.02)
        val stand = bp(v(0, Body.HIP_Y - 0.01f, 0.0), 0f, f)
        val dip = bp(v(0, 0.76, -0.12), 28f, f, arm = fk(D.dir(60, 178), 8f), pole = v(0.3, 0, 1))
        val takeoff = bp(v(0, 1.03, 0.0), 2f, f + v(0, 0.08, 0), arm = fk(D.dir(170, 6), 6f), endL = TOE)
        val peak = bp(v(0, 1.36, 0.0), -2f, f + v(0, 0.42, 0), arm = fk(D.dir(176, 6), 4f), endL = TOE, neck = -10f)
        val land = bp(v(0, 1.0, 0.0), 6f, f + v(0, 0.07, 0), arm = fk(D.dir(120, 10), 15f), endL = TOE)
        val absorb = bp(v(0, 0.7, -0.12), 28f, f, arm = ARMS_FWD, pole = v(0.3, 0, 1))
        key(stand, hold = 0.7f, move = 0.45f, effort = 0.1f)
        key(dip, hold = 0.03f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.3f, effort = 1f, ease = Ease.OUT)
        key(peak, hold = 0.02f, move = 0.3f, effort = 0.5f, ease = Ease.IN)
        key(land, hold = 0f, move = 0.18f, effort = 0.7f, ease = Ease.OUT)
        key(absorb, hold = 0.3f, move = 0.8f, effort = 0.7f)
        hidden += View.CIMA
    }

    fun tuckJump() = motion(View.LADO) {
        val f = v(0.11, A, 0.02)
        val dip = bp(v(0, 0.8, -0.1), 22f, f, arm = fk(D.dir(45, 175), 10f), pole = v(0.3, 0, 1))
        val takeoff = bp(v(0, 1.03, 0.0), 0f, f + v(0, 0.08, 0), arm = fk(D.dir(120, 5), 20f), endL = TOE)
        val tuck = Pose(root = v(0, 1.3, 0.0), pitch = -8f, flex = 8f, neckFlex = 4f)
            .feet(v(0.12, 0.9, 0.12), v(-0.12, 0.9, 0.12), poleL = v(0.1, 0.6, 1), endL = TOE, endR = TOE)
            .both(arm = fk(D.dir(70, 10), 40f))
        val open = bp(v(0, 1.22, 0.0), 0f, f + v(0, 0.3, 0), arm = fk(D.dir(70, 10), 30f), endL = TOE)
        val land = bp(v(0, 0.99, 0.0), 6f, f + v(0, 0.07, 0), arm = ARMS_FWD, endL = TOE)
        key(dip, hold = 0.05f, move = 0.18f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(tuck, hold = 0.06f, move = 0.16f, effort = 1f)
        key(open, hold = 0f, move = 0.14f, effort = 0.6f, ease = Ease.IN)
        key(land, hold = 0f, move = 0.3f, effort = 0.7f, ease = Ease.OUT)
        hidden += View.CIMA
    }

    fun pogoJumps() = motion(View.LADO) {
        val f = v(0.1, A, 0.02)
        val ground = bp(v(0, 0.99, 0.0), 2f, f + v(0, 0.06, 0), arm = fk(D.dir(25, 12), 80f), endL = TOE, pole = v(0.1, 0, 1))
        val air = bp(v(0, 1.13, 0.0), 1f, f + v(0, 0.2, 0), arm = fk(D.dir(28, 12), 80f), endL = v(0, -0.85, 1).norm(), pole = v(0.1, 0, 1))
        repeat(3) {
            key(ground, hold = 0.02f, move = 0.15f, effort = 1f, ease = Ease.OUT)
            key(air, hold = 0f, move = 0.15f, effort = 0.5f, ease = Ease.IN)
        }
        hidden += View.CIMA
    }

    fun polichinelo() = motion(View.FRENTE) {
        val closed = bp(v(0, 0.92, 0.0), 2f, v(0.08, A + 0.03f, 0.02), arm = fk(D.dir(6, 80), 6f), endL = v(0.15, -0.35, 1).norm(), pole = v(0.2, 0, 1))
        val airOut = bp(v(0, 1.0, 0.0), 1f, v(0.2, A + 0.09f, 0.02), arm = fk(D.dir(95, 85), 6f), endL = v(0.2, -0.6, 1).norm(), pole = v(0.4, 0, 1))
        val open = bp(v(0, 0.88, 0.0), 2f, v(0.33, A + 0.03f, 0.02), arm = fk(D.dir(172, 70), 8f), endL = v(0.35, -0.35, 1).norm(), pole = v(0.5, 0, 1))
        key(closed, hold = 0.02f, move = 0.18f, effort = 0.6f)
        key(airOut, hold = 0f, move = 0.18f, effort = 0.8f)
        key(open, hold = 0.02f, move = 0.18f, effort = 0.8f)
        key(airOut, hold = 0f, move = 0.18f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun polichineloEstrela() = motion(View.FRENTE) {
        val f = v(0.12, A, 0.02)
        val crouch = bp(v(0, 0.74, -0.1), 26f, f, arm = fk(D.dir(10, 40), 10f), pole = v(0.4, 0, 1))
        val takeoff = bp(v(0, 1.02, 0.0), 2f, f + v(0, 0.08, 0), arm = fk(D.dir(110, 60), 6f), endL = TOE)
        val star = bp(v(0, 1.3, 0.0), 0f, v(0.36, 0.5, 0.02), arm = fk(D.dir(140, 82), 4f), endL = v(0.4, -0.7, 0.6).norm(), pole = v(0.6, 0.2, 1))
        val close = bp(v(0, 1.16, 0.0), 0f, f + v(0, 0.2, 0), arm = fk(D.dir(40, 60), 8f), endL = TOE)
        val land = bp(v(0, 0.98, 0.0), 4f, f + v(0, 0.07, 0), arm = fk(D.dir(20, 50), 10f), endL = TOE)
        key(crouch, hold = 0.1f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(star, hold = 0.06f, move = 0.2f, effort = 0.9f, ease = Ease.IN_OUT)
        key(close, hold = 0f, move = 0.14f, effort = 0.5f, ease = Ease.IN)
        key(land, hold = 0f, move = 0.3f, effort = 0.7f, ease = Ease.OUT)
        hidden += View.CIMA
    }

    fun afundoComSalto() = motion(View.LADO) {
        // Afundo com a esquerda à frente → salto trocando as pernas no ar → afundo com a direita à frente.
        fun lunge(y: Float) = Pose(root = v(0, y, -0.04), pitch = 4f, neckFlex = -3f)
            .feet(v(W, A, 0.38), v(-W, A + 0.06f, -0.5), poleL = v(0.15, 0, 1), endL = FLAT, endR = v(0, -0.75, 1).norm())
            .copy(armL = swingArm(-30f, 60f), armR = br.com.rumoaos5km.motion.mirror(swingArm(35f, 60f)))
        val bottom = lunge(0.6f)
        val drive = lunge(0.84f).copy(root = v(0, 0.84, -0.01))
        val air = Pose(root = v(0, 1.08, -0.02), pitch = 2f, neckFlex = -2f)
            .feet(v(W, 0.32, -0.06), v(-W, 0.36, 0.04), poleL = v(0.15, 0, 1), endL = TOE, endR = TOE)
            .copy(armL = swingArm(0f, 60f), armR = br.com.rumoaos5km.motion.mirror(swingArm(0f, 60f)))
        val landR = lunge(0.8f).mirrored()
        key(bottom, hold = 0.08f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(drive, hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(air, hold = 0f, move = 0.2f, effort = 0.6f, ease = Ease.IN)
        key(landR, hold = 0f, move = 0.4f, effort = 0.8f)
        key(bottom.mirrored(), hold = 0.08f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(drive.mirrored(), hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(air.mirrored(), hold = 0f, move = 0.2f, effort = 0.6f, ease = Ease.IN)
        key(lunge(0.8f), hold = 0f, move = 0.4f, effort = 0.8f)
        hidden += View.CIMA
    }

    fun saltoNaCaixa() = motion(View.LADO) {
        val boxH = 0.5f
        prop(Gear.step(v(0, 0, 0.6), v(0.35, boxH / 2, 0.27)))
        val top = boxH + A
        val fz = -0.12f
        val stand = bp(v(0, Body.HIP_Y - 0.01f, fz), 0f, v(W, A, fz))
        val dip = bp(v(0, 0.74, fz - 0.12f), 30f, v(W, A, fz), arm = fk(D.dir(60, 178), 8f), pole = v(0.3, 0, 1))
        val takeoff = bp(v(0, 1.02, fz + 0.1f), 8f, v(W, A + 0.08f, fz), arm = fk(D.dir(150, 5), 10f), endL = TOE)
        val air = bp(v(0, 1.36, 0.32), 10f, v(W, 0.68, 0.4), arm = fk(D.dir(110, 5), 25f), endL = v(0, -0.2, 1).norm(), pole = v(0.2, 0.3, 1))
        val land = bp(v(0, top + 0.56f, 0.44), 32f, v(W, top, 0.6), arm = fk(D.dir(75, 5), 35f), pole = v(0.35, 0, 1))
        val up = bp(v(0, top + 0.86f, 0.58), 0f, v(W, top, 0.6))
        // Desce com um passo para trás (direita, depois esquerda) e volta ao ponto de partida.
        val stepR1 = up.copy(root = v(0, top + 0.78f, 0.5), pitch = 8f).feet(v(W, top, 0.6), v(-W, top + 0.1f, 0.38), endL = FLAT, endR = FLAT)
        val stepR2 = bp(v(0, 0.9, 0.33), 10f, v(W, top, 0.6), v(-W, A, 0.08)).copy(pitch = 10f)
        val stepL1 = bp(v(0, 0.93, 0.12), 2f, v(W, A + 0.2f, 0.3), v(-W, A, 0.08))
        val both = bp(v(0, Body.HIP_Y - 0.02f, 0.08), 0f, v(W, A, 0.08))
        val back1 = bp(v(0, Body.HIP_Y - 0.03f, -0.02), 0f, v(W, A, 0.08), v(-W, A + 0.08f, -0.04))
        key(stand, hold = 0.35f, move = 0.4f, effort = 0.1f)
        key(dip, hold = 0.03f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.3f, effort = 1f, ease = Ease.OUT)
        key(air, hold = 0f, move = 0.22f, effort = 0.6f, ease = Ease.IN)
        key(land, hold = 0.15f, move = 0.6f, effort = 0.8f)
        key(up, hold = 0.4f, move = 0.4f, effort = 0.4f)
        key(stepR1, hold = 0f, move = 0.4f, effort = 0.5f)
        key(stepR2, hold = 0.1f, move = 0.4f, effort = 0.5f)
        key(stepL1, hold = 0f, move = 0.3f, effort = 0.3f)
        key(both, hold = 0.15f, move = 0.35f, effort = 0.2f)
        key(back1, hold = 0f, move = 0.35f, effort = 0.2f)
        hidden += View.CIMA
    }

    fun saltoEmProfundidade() = motion(View.LADO) {
        val boxH = 0.4f
        prop(Gear.step(v(0, 0, -0.5), v(0.35, boxH / 2, 0.27)))
        val top = boxH + A
        val bz = -0.5f
        val onBox = bp(v(0, top + 0.86f, bz), 0f, v(W, top, bz))
        val stepOff = Pose(root = v(0, top + 0.82f, bz + 0.12f), pitch = 4f, neckFlex = 5f)
            .feet(v(W, top, bz), v(-W, top + 0.12f, bz + 0.38f), endL = FLAT, endR = v(0, -0.3, 1).norm())
            .both(arm = fk(D.dir(30, 20), 15f))
        val fall = bp(v(0, 1.08, -0.02), 2f, v(W, 0.25, 0.02), arm = fk(D.dir(40, 30), 15f), endL = v(0, -0.5, 1).norm())
        val contact = bp(v(0, 0.8, -0.1), 22f, v(W, A, 0.02), arm = fk(D.dir(50, 175), 10f), pole = v(0.3, 0, 1))
        val takeoff = bp(v(0, 1.03, 0.0), 2f, v(W, A + 0.08f, 0.02), arm = fk(D.dir(170, 6), 6f), endL = TOE)
        val peak = bp(v(0, 1.32, 0.0), -2f, v(W, A + 0.38f, 0.02), arm = fk(D.dir(175, 6), 4f), endL = TOE)
        val land = bp(v(0, 1.0, 0.0), 6f, v(W, A + 0.07f, 0.02), arm = fk(D.dir(110, 10), 15f), endL = TOE)
        val absorb = bp(v(0, 0.72, -0.1), 26f, v(W, A, 0.02), arm = ARMS_FWD, pole = v(0.3, 0, 1))
        val stand = bp(v(0, Body.HIP_Y - 0.02f, 0.0), 0f, v(W, A, 0.02))
        // Volta para a caixa: sobe de costas com a direita, depois a esquerda.
        val back1 = Pose(root = v(0, 0.86, -0.12), pitch = 18f, neckFlex = -8f)
            .feet(v(W, A, 0.02), v(-W, top, bz + 0.06f), endL = FLAT, endR = FLAT).both(arm = ARMS_DOWN)
        val back2 = Pose(root = v(0, top + 0.8f, bz + 0.04f), pitch = 6f)
            .feet(v(W, top + 0.15f, bz + 0.2f), v(-W, top, bz + 0.06f), endL = FLAT, endR = FLAT).both(arm = ARMS_DOWN)
        key(onBox, hold = 0.45f, move = 0.35f, effort = 0.1f)
        key(stepOff, hold = 0f, move = 0.25f, effort = 0.2f, ease = Ease.IN)
        key(fall, hold = 0f, move = 0.1f, effort = 0.4f, ease = Ease.IN)
        key(contact, hold = 0f, move = 0.16f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.3f, effort = 1f, ease = Ease.OUT)
        key(peak, hold = 0.02f, move = 0.3f, effort = 0.5f, ease = Ease.IN)
        key(land, hold = 0f, move = 0.18f, effort = 0.7f, ease = Ease.OUT)
        key(absorb, hold = 0.2f, move = 0.5f, effort = 0.7f)
        key(stand, hold = 0.3f, move = 0.6f, effort = 0.1f)
        key(back1, hold = 0.05f, move = 0.6f, effort = 0.5f)
        key(back2, hold = 0f, move = 0.4f, effort = 0.3f)
        hidden += View.CIMA
    }

    fun saltoUnipodal() = motion(View.LADO) {
        // Saltos na perna direita para a frente; a esquerda fica dobrada atrás.
        val free = { z: Float -> v(W, 0.36, z - 0.22f) }
        fun on(zf: Float, y: Float, pitch: Float, arm: Limb, end: V3 = FLAT, ay: Float = A, rz: Float = -0.08f) =
            Pose(root = v(0, y, zf + rz), pitch = pitch, roll = -3f, neckFlex = -pitch * 0.5f)
                .feet(free(zf), v(-W, ay, zf), endL = v(0, -0.5, 1).norm(), endR = end, poleL = v(0.15, -0.2, 1))
                .both(arm = arm)
        val start = on(0f, 0.9f, 8f, ARMS_DOWN, rz = -0.02f)
        val dip = on(0f, 0.74f, 26f, fk(D.dir(45, 175), 12f))
        val takeoff = on(0f, 0.98f, 14f, fk(D.dir(110, 5), 25f), end = TOE, ay = A + 0.08f, rz = 0.08f)
        val air = Pose(root = v(0, 1.12, 0.32), pitch = 8f, neckFlex = -4f)
            .feet(v(W, 0.4, 0.15), v(-W, 0.36, 0.45), endL = TOE, endR = v(0, -0.3, 1).norm())
            .both(arm = fk(D.dir(95, 5), 30f))
        val land = on(0.6f, 0.92f, 10f, fk(D.dir(70, 10), 30f), end = TOE, ay = A + 0.06f)
        val absorb = on(0.6f, 0.74f, 26f, fk(D.dir(60, 15), 25f))
        val settle = on(0.6f, 0.88f, 8f, ARMS_DOWN, rz = -0.02f)
        // Apoia a esquerda e volta andando de costas.
        val down = bp(v(0, Body.HIP_Y - 0.03f, 0.5), 0f, v(W, A, 0.42), v(-W, A, 0.6))
        key(start, hold = 0.3f, move = 0.3f, effort = 0.3f)
        key(dip, hold = 0.02f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(air, hold = 0f, move = 0.2f, effort = 0.6f, ease = Ease.IN)
        key(land, hold = 0f, move = 0.18f, effort = 0.8f, ease = Ease.OUT)
        key(absorb, hold = 0.15f, move = 0.4f, effort = 0.9f)
        key(settle, hold = 0.4f, move = 0.35f, effort = 0.5f)
        key(down, hold = 0.1f, move = 0.3f, effort = 0.1f)
        walk(0.42f, 0.6f, listOf(Side.R to 0.25f, Side.L to 0.0f, Side.R to 0.0f), last = false)
        hidden += View.CIMA
    }

    fun saltoHorizontal() = motion(View.LADO) {
        val z0 = -0.5f; val z1 = 0.55f
        val stand = bp(v(0, Body.HIP_Y - 0.01f, z0), 0f, v(W, A, z0))
        val load = bp(v(0, 0.7, z0 - 0.16f), 42f, v(W, A, z0), arm = fk(D.dir(70, 178), 6f), pole = v(0.3, 0, 1))
        val takeoff = bp(v(0, 0.95, z0 + 0.3f), 32f, v(W, A + 0.08f, z0), arm = fk(D.dir(150, 4), 8f), endL = TOE, neck = -18f)
        val air = Pose(root = v(0, 1.08, 0.05), pitch = 18f, neckFlex = -12f)
            .feet(v(W, 0.42, 0.2), v(-W, 0.42, 0.2), poleL = v(0.2, 0.3, 1), endL = v(0, -0.1, 1).norm(), endR = v(0, -0.1, 1).norm())
            .both(arm = fk(D.dir(120, 5), 15f))
        val reach = bp(v(0, 0.88, z1 - 0.32f), 24f, v(W, A + 0.12f, z1 + 0.02f), arm = fk(D.dir(70, 5), 15f), endL = v(0, 0.2, 1).norm(), pole = v(0.25, 0, 1))
        val land = bp(v(0, 0.6, z1 - 0.2f), 34f, v(W, A, z1), arm = fk(D.dir(80, 8), 25f), pole = v(0.35, 0, 1))
        val up = bp(v(0, Body.HIP_Y - 0.01f, z1), 0f, v(W, A, z1))
        key(stand, hold = 0.3f, move = 0.5f, effort = 0.1f)
        key(load, hold = 0.05f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(air, hold = 0f, move = 0.2f, effort = 0.6f)
        key(reach, hold = 0f, move = 0.12f, effort = 0.7f, ease = Ease.OUT)
        key(land, hold = 0.25f, move = 0.6f, effort = 0.9f)
        key(up, hold = 0.3f, move = 0.3f, effort = 0.2f)
        // Volta andando de costas.
        walk(z1, z1, listOf(Side.R to 0.2f, Side.L to -0.15f, Side.R to z0, Side.L to z0))
        hidden += View.CIMA
    }

    fun saltoPatinador() = motion(View.TRAS) {
        // Aterrissa na perna esquerda em x = +0,42, com a direita cruzando atrás.
        val landL = Pose(root = v(0.36, 0.78, -0.08), pitch = 30f, roll = -6f, twist = 10f, neckFlex = -16f)
            .feet(v(0.42, A, 0.0), v(0.55, 0.26, -0.34), poleL = v(0.1, 0, 1), endL = FLAT, endR = v(0, -0.6, 1).norm(), poleR = v(0.1, 0, 1))
            .copy(armL = fk(D.dir(55, 160), 15f), armR = br.com.rumoaos5km.motion.mirror(fk(D.dir(75, -40), 25f)))
        val pushL = landL.copy(root = v(0.3, 0.86, -0.06), roll = 6f)
        val air = Pose(root = v(0, 1.08, -0.04), pitch = 16f, neckFlex = -10f)
            .feet(v(0.2, 0.36, -0.05), v(-0.16, 0.3, 0.02), poleL = v(0.1, 0, 1), endL = TOE, endR = TOE, poleR = v(-0.1, 0, 1))
            .copy(armL = fk(D.dir(40, 60), 20f), armR = br.com.rumoaos5km.motion.mirror(fk(D.dir(40, 60), 20f)))
        val airR = air.mirrored()
        key(landL, hold = 0.2f, move = 0.15f, effort = 0.9f)
        key(pushL, hold = 0f, move = 0.16f, effort = 1f, ease = Ease.OUT)
        key(airR, hold = 0f, move = 0.18f, effort = 0.5f, ease = Ease.IN)
        key(landL.mirrored(), hold = 0.2f, move = 0.15f, effort = 0.9f)
        key(pushL.mirrored(), hold = 0f, move = 0.16f, effort = 1f, ease = Ease.OUT)
        key(air, hold = 0f, move = 0.18f, effort = 0.5f, ease = Ease.IN)
        hidden += View.CIMA
    }

    private fun lateralHops(jumpY: Float, rootH: Float, x: Float, tuck: Float, period: Float): List<Key3> {
        val ground = { cx: Float ->
            Pose(root = v(cx, 0.9, -0.05), pitch = 12f, neckFlex = -10f)
                .feet(v(cx + 0.08f, A + 0.05f, 0.02), v(cx - 0.08f, A + 0.05f, 0.02), poleL = v(0.15, 0, 1), endL = TOE, endR = TOE)
                .both(arm = fk(D.dir(30, 15), 70f))
        }
        val air = Pose(root = v(0, 0.98f + rootH, -0.04), pitch = 12f + tuck * 10f, neckFlex = -10f)
            .feet(v(0.08, A + jumpY, 0.02f + tuck * 0.12f), v(-0.08, A + jumpY, 0.02f + tuck * 0.12f), poleL = v(0.15, 0, 1), endL = TOE, endR = TOE)
            .both(arm = fk(D.dir(35, 15), 70f))
        return listOf(Key3(ground(x), period * 0.3f), Key3(air, period * 0.35f), Key3(ground(-x), period * 0.3f), Key3(air, period * 0.35f))
    }

    private class Key3(val pose: Pose, val move: Float)

    fun saltosLateraisSobreLinha() = motion(View.FRENTE) {
        prop(static(box(v(-0.015, 0, -0.6), v(0.015, 0.004, 0.6), 0xFFE0E6EA.toInt())))
        lateralHops(jumpY = 0.1f, rootH = 0.06f, x = 0.18f, tuck = 0f, period = 0.5f).forEachIndexed { i, k ->
            key(k.pose, hold = if (i % 2 == 0) 0.03f else 0f, move = k.move, effort = if (i % 2 == 0) 1f else 0.6f, ease = if (i % 2 == 0) Ease.OUT else Ease.IN)
        }
        hidden += View.CIMA
    }

    fun saltoLateralNaCaixa() = motion(View.FRENTE) {
        prop(Gear.step(v(0, 0, 0.02), v(0.13, 0.11, 0.4)))
        lateralHops(jumpY = 0.42f, rootH = 0.28f, x = 0.36f, tuck = 1f, period = 0.9f).forEachIndexed { i, k ->
            key(k.pose, hold = if (i % 2 == 0) 0.08f else 0f, move = k.move, effort = if (i % 2 == 0) 1f else 0.6f, ease = if (i % 2 == 0) Ease.OUT else Ease.IN)
        }
        hidden += View.CIMA
    }

    fun subidaNoStep() = motion(View.LADO) {
        val h = 0.25f
        prop(Gear.step(v(0, 0, 0.42), v(0.32, h / 2, 0.2)))
        val top = h + A
        val zf = -0.08f; val zs = 0.42f
        val floor = bp(v(0, Body.HIP_Y - 0.01f, zf), 0f, v(W, A, zf))
        // Lidera com a direita: sobe D, sobe E, desce D, desce E.
        val rUp1 = bp(v(0, 0.92, zf + 0.06f), 6f, v(W, A, zf), v(-W, A + 0.32f, 0.2f), endL = FLAT).copy(armL = swingArm(20f, 20f), armR = br.com.rumoaos5km.motion.mirror(swingArm(-20f, 20f)))
        val rOn = bp(v(0, 0.86, 0.2), 12f, v(W, A, zf), v(-W, top, zs)).copy(armL = swingArm(25f, 20f), armR = br.com.rumoaos5km.motion.mirror(swingArm(-25f, 20f)))
        val lUp = bp(v(0, top + 0.82f, zs - 0.02f), 3f, v(W, top + 0.1f, zs - 0.05f), v(-W, top, zs))
        val bothTop = bp(v(0, top + 0.855f, zs), 0f, v(W, top, zs), v(-W, top, zs))
        val rDown = bp(v(0, 0.88, 0.2f), 10f, v(W, top, zs), v(-W, A + 0.02f, zf + 0.02f)).copy(armL = swingArm(-20f, 20f), armR = br.com.rumoaos5km.motion.mirror(swingArm(20f, 20f)))
        val lDown = bp(v(0, 0.92, zf + 0.04f), 2f, v(W, A + 0.2f, 0.18f), v(-W, A, zf))
        for (side in 0..1) {
            fun m(p: Pose) = if (side == 0) p else p.mirrored()
            key(m(floor), hold = 0.1f, move = 0.25f, effort = 0.3f)
            key(m(rUp1), hold = 0f, move = 0.25f, effort = 0.7f)
            key(m(rOn), hold = 0f, move = 0.3f, effort = 1f)
            key(m(lUp), hold = 0f, move = 0.15f, effort = 0.7f)
            key(m(bothTop), hold = 0.1f, move = 0.3f, effort = 0.4f)
            key(m(rDown), hold = 0f, move = 0.3f, effort = 0.6f)
            key(m(lDown), hold = 0f, move = 0.2f, effort = 0.3f)
        }
        hidden += View.CIMA
    }

    // =====================================================================================
    // Chão: prancha, burpees, sprawl, escalador, quadrupedia
    // =====================================================================================

    private val PLANK_TOE = v(0, -0.75, 0.66).norm()
    private const val FY = 0.14f

    private fun armsW(p: Pose, l: V3, pole: V3 = v(0.5, 0, -1), end: V3? = null, grip: V3? = null, r: V3 = l.mirrorX()): Pose =
        p.copy(armL = Ik(l, Frame.WORLD, pole, end, grip), armR = Ik(r, Frame.WORLD, pole.mirrorX(), end?.mirrorX(), grip?.mirrorX()))

    /** Prancha alta: pés em z = [za], corpo a [alpha] graus do chão, mãos em ([hx], [hy], [hz]). */
    private fun plank(za: Float = -0.86f, alpha: Float = 17f, hz: Float = 0.44f, hy: Float = 0.03f, hx: Float = 0.2f, fw: Float = 0.1f,
                      handEnd: V3? = V3.FWD, grip: V3? = null, hipDrop: Float = 0f, neck: Float = -12f): Pose {
        val root = v(0, FY, za) + v(0, sinD(alpha), cosD(alpha)) * 0.86f - v(0, hipDrop, 0)
        val p = Pose(root = root, pitch = 90f - alpha, neckFlex = neck)
            .feet(v(fw, FY, za), v(-fw, FY, za), poleL = v(0.1, -1, 0.3), endL = PLANK_TOE, endR = PLANK_TOE)
        return armsW(p, v(hx, hy, hz), pole = v(0.5, 0, -1), end = handEnd, grip = grip)
    }

    /** Agachado com as mãos no chão à frente dos pés. */
    private fun crouchHands(hz: Float = 0.44f, hy: Float = 0.03f, handEnd: V3? = V3.FWD, grip: V3? = null) =
        armsW(Pose(root = v(0, 0.4, -0.1), pitch = 72f, neckFlex = -30f)
            .feet(v(0.2, A, 0.0), v(-0.2, A, 0.0), poleL = v(0.6, 0.7, 1), endL = v(0.2, 0, 1).norm(), endR = v(-0.2, 0, 1).norm()),
            v(0.2, hy, hz), pole = v(0.5, 0, -1), end = handEnd, grip = grip)

    private fun standW(handY: Float = 0.86f, root: V3 = v(0, Body.HIP_Y - 0.02f, 0.0), fx: Float = 0.15f, fz: Float = 0f, fy: Float = A) =
        armsW(Pose(root = root).feet(v(fx, fy, fz), v(-fx, fy, fz)), v(0.24, handY, root.z + 0.03f), pole = v(0.3, 0, -1))

    fun burpee() = motion(View.LADO) {
        val stand = standW()
        val reach = armsW(Pose(root = v(0, 0.7, -0.1), pitch = 40f, neckFlex = -25f).feet(v(0.2, A, 0.0), v(-0.2, A, 0.0), poleL = v(0.6, 0, 1)), v(0.22, 0.55, 0.45))
        val down = crouchHands()
        val kick = armsW(Pose(root = v(0, 0.42, -0.12), pitch = 76f, neckFlex = -20f)
            .feet(v(0.13, 0.3, -0.68), v(-0.13, 0.3, -0.68), poleL = v(0.2, 0, 1), endL = PLANK_TOE, endR = PLANK_TOE), v(0.2, 0.03, 0.44), end = V3.FWD)
        val pl = plank()
        val chest = plank(alpha = 5f)
        val rise = armsW(Pose(root = v(0, 0.72, -0.1), pitch = 30f, neckFlex = -10f).feet(v(0.2, A, 0.0), v(-0.2, A, 0.0), poleL = v(0.6, 0, 1)), v(0.2, 1.15, 0.35))
        val takeoff = armsW(Pose(root = v(0, 1.02, 0.0)).feet(v(0.15, A + 0.08f, 0.0), v(-0.15, A + 0.08f, 0.0), endL = TOE, endR = TOE), v(0.05, 2.08, 0.06), pole = v(1, 0, -0.3))
        val peak = armsW(Pose(root = v(0, 1.24, 0.0)).feet(v(0.15, A + 0.3f, 0.0), v(-0.15, A + 0.3f, 0.0), endL = TOE, endR = TOE), v(0.035, 2.3, 0.06), pole = v(1, 0, -0.3))
        val land = armsW(Pose(root = v(0, 0.86, -0.06), pitch = 14f).feet(v(0.15, A, 0.0), v(-0.15, A, 0.0), poleL = v(0.3, 0, 1)), v(0.24, 0.95, 0.2), pole = v(0.3, 0, -1))
        key(stand, hold = 0.1f, move = 0.25f, effort = 0.3f)
        key(reach, hold = 0f, move = 0.2f, effort = 0.5f)
        key(down, hold = 0.02f, move = 0.18f, effort = 0.6f)
        key(kick, hold = 0f, move = 0.14f, effort = 0.8f)
        key(pl, hold = 0.05f, move = 0.4f, effort = 0.8f)
        key(chest, hold = 0.05f, move = 0.35f, effort = 0.9f)
        key(pl, hold = 0.02f, move = 0.14f, effort = 1f)
        key(kick, hold = 0f, move = 0.14f, effort = 0.9f)
        key(down, hold = 0.02f, move = 0.25f, effort = 0.9f)
        key(rise, hold = 0f, move = 0.18f, effort = 1f)
        key(takeoff, hold = 0f, move = 0.24f, effort = 1f, ease = Ease.OUT)
        key(peak, hold = 0.04f, move = 0.24f, effort = 0.6f, ease = Ease.IN)
        key(land, hold = 0.05f, move = 0.35f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun burpeeSemSalto() = motion(View.LADO) {
        val stand = standW()
        val reach = armsW(Pose(root = v(0, 0.7, -0.1), pitch = 40f, neckFlex = -25f).feet(v(0.2, A, 0.0), v(-0.2, A, 0.0), poleL = v(0.6, 0, 1)), v(0.22, 0.55, 0.45))
        val down = crouchHands()
        val pl = plank()
        // Uma perna de cada vez.
        val rBack = armsW(Pose(root = v(0, 0.42, -0.1), pitch = 75f, roll = 3f, neckFlex = -20f)
            .feet(v(0.2, A, 0.0), v(-0.1, FY, -0.86), poleL = v(0.6, 0.7, 1), endL = v(0.2, 0, 1).norm(), endR = PLANK_TOE),
            v(0.2, 0.03, 0.44), end = V3.FWD)
        val rMid = armsW(Pose(root = v(0, 0.42, -0.1), pitch = 74f, neckFlex = -20f)
            .feet(v(0.2, A, 0.0), v(-0.14, 0.28, -0.42), poleL = v(0.6, 0.7, 1), endL = v(0.2, 0, 1).norm(), endR = PLANK_TOE),
            v(0.2, 0.03, 0.44), end = V3.FWD)
        val lMid = armsW(Pose(root = v(0, 0.42, -0.08), pitch = 76f, neckFlex = -16f)
            .feet(v(0.14, 0.28, -0.42), v(-0.1, FY, -0.86), poleL = v(0.3, 0.2, 1), endL = PLANK_TOE, endR = PLANK_TOE),
            v(0.2, 0.03, 0.44), end = V3.FWD)
        key(stand, hold = 0.4f, move = 0.45f, effort = 0.2f)
        key(reach, hold = 0f, move = 0.35f, effort = 0.4f)
        key(down, hold = 0.1f, move = 0.3f, effort = 0.5f)
        key(rMid, hold = 0f, move = 0.3f, effort = 0.6f)
        key(rBack, hold = 0.05f, move = 0.3f, effort = 0.7f)
        key(lMid, hold = 0f, move = 0.3f, effort = 0.8f)
        key(pl, hold = 0.6f, move = 0.3f, effort = 0.9f)
        key(rBack.copy(legL = lMid.legL).let { it }, hold = 0f, move = 0.01f, effort = 0.8f)
        key(rBack, hold = 0f, move = 0.3f, effort = 0.8f)
        key(rMid, hold = 0f, move = 0.3f, effort = 0.7f)
        key(down, hold = 0.1f, move = 0.4f, effort = 0.6f)
        key(reach, hold = 0f, move = 0.45f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun burpeeSobreCaixa() = motion(View.LADO) {
        val boxZ = 1.0f; val boxH = 0.4f
        prop(Gear.step(v(0, 0, boxZ), v(0.35, boxH / 2, 0.25)))
        val top = boxH + A
        val stand = standW()
        val reach = armsW(Pose(root = v(0, 0.7, -0.1), pitch = 40f, neckFlex = -25f).feet(v(0.2, A, 0.0), v(-0.2, A, 0.0), poleL = v(0.6, 0, 1)), v(0.22, 0.55, 0.45))
        val down = crouchHands()
        val kick = armsW(Pose(root = v(0, 0.42, -0.12), pitch = 76f, neckFlex = -20f)
            .feet(v(0.13, 0.3, -0.68), v(-0.13, 0.3, -0.68), poleL = v(0.2, 0, 1), endL = PLANK_TOE, endR = PLANK_TOE), v(0.2, 0.03, 0.44), end = V3.FWD)
        val pl = plank()
        val chest = plank(alpha = 2f)
        val dip = armsW(Pose(root = v(0, 0.72, -0.12), pitch = 30f, neckFlex = -10f).feet(v(0.15, A, 0.0), v(-0.15, A, 0.0), poleL = v(0.4, 0, 1)), v(0.22, 0.7, -0.25))
        val takeoff = armsW(Pose(root = v(0, 1.0, 0.15), pitch = 10f).feet(v(0.15, A + 0.08f, 0.0), v(-0.15, A + 0.08f, 0.0), endL = TOE, endR = TOE), v(0.22, 1.5, 0.6))
        val air = armsW(Pose(root = v(0, 1.3, 0.6), pitch = 12f).feet(v(0.15, 0.62, 0.75), v(-0.15, 0.62, 0.75), poleL = v(0.2, 0.3, 1), endL = v(0, -0.2, 1).norm(), endR = v(0, -0.2, 1).norm()), v(0.22, 1.35, 0.95))
        val land = armsW(Pose(root = v(0, top + 0.58f, boxZ - 0.15f), pitch = 30f, neckFlex = -16f).feet(v(0.15, top, boxZ), v(-0.15, top, boxZ), poleL = v(0.35, 0, 1)), v(0.22, 1.2, boxZ + 0.3f))
        val ext = standW(handY = top + 0.78f, root = v(0, top + 0.855f, boxZ), fz = boxZ, fy = top)
        val rDown = armsW(Pose(root = v(0, 0.88, boxZ - 0.28f), pitch = 12f).feet(v(0.15, top, boxZ), v(-0.15, A, boxZ - 0.5f)), v(0.24, top + 0.48f, boxZ - 0.2f), pole = v(0.3, 0, -1))
        val lDown = standW(root = v(0, Body.HIP_Y - 0.03f, boxZ - 0.5f), fz = boxZ - 0.5f)
        key(stand, hold = 0.1f, move = 0.25f, effort = 0.3f)
        key(reach, hold = 0f, move = 0.2f, effort = 0.5f)
        key(down, hold = 0.02f, move = 0.18f, effort = 0.6f)
        key(kick, hold = 0f, move = 0.14f, effort = 0.8f)
        key(pl, hold = 0.02f, move = 0.35f, effort = 0.8f)
        key(chest, hold = 0.1f, move = 0.35f, effort = 0.9f)
        key(pl, hold = 0.02f, move = 0.14f, effort = 1f)
        key(kick, hold = 0f, move = 0.14f, effort = 0.9f)
        key(down, hold = 0.02f, move = 0.3f, effort = 0.9f)
        key(dip, hold = 0.02f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(takeoff, hold = 0f, move = 0.2f, effort = 1f)
        key(air, hold = 0f, move = 0.2f, effort = 0.7f, ease = Ease.IN)
        key(land, hold = 0.1f, move = 0.45f, effort = 0.9f)
        key(ext, hold = 0.3f, move = 0.4f, effort = 1f)
        key(rDown, hold = 0f, move = 0.35f, effort = 0.4f)
        key(lDown, hold = 0.1f, move = 0.3f, effort = 0.2f)
        walk(boxZ - 0.5f, boxZ - 0.5f, listOf(Side.R to 0.15f, Side.L to 0f, Side.R to 0f), dt = 0.25f, last = false) { p ->
            armsW(p, v(0.24, 0.86, p.root.z + 0.03f), pole = v(0.3, 0, -1))
        }
        hidden += View.CIMA
    }

    fun sprawl() = motion(View.LADO) {
        val stand = armsW(Pose(root = v(0, 0.9, -0.03), pitch = 8f, neckFlex = -4f).feet(v(0.18, A, 0.0), v(-0.18, A, 0.0), poleL = v(0.3, 0, 1)), v(0.25, 0.95, 0.3), pole = v(0.4, -0.3, -1))
        val down = crouchHands()
        val spr = armsW(Pose(root = v(0, 0.28, -0.2), pitch = 72f, flex = -20f, neckFlex = -24f)
            .feet(v(0.28, FY, -1.0), v(-0.28, FY, -1.0), poleL = v(0.2, 1, 0.1), endL = PLANK_TOE, endR = PLANK_TOE),
            v(0.2, 0.03, 0.44), end = V3.FWD)
        val kick = armsW(Pose(root = v(0, 0.42, -0.14), pitch = 76f, neckFlex = -20f)
            .feet(v(0.18, 0.3, -0.7), v(-0.18, 0.3, -0.7), poleL = v(0.2, 0, 1), endL = PLANK_TOE, endR = PLANK_TOE), v(0.2, 0.03, 0.44), end = V3.FWD)
        key(stand, hold = 0.2f, move = 0.25f, effort = 0.3f)
        key(down, hold = 0f, move = 0.14f, effort = 0.7f)
        key(kick, hold = 0f, move = 0.14f, effort = 0.8f)
        key(spr, hold = 0.15f, move = 0.16f, effort = 0.9f)
        key(kick, hold = 0f, move = 0.14f, effort = 1f)
        key(down, hold = 0f, move = 0.3f, effort = 1f)
        hidden += View.CIMA
    }

    fun mountainClimber() = motion(View.LADO) {
        val base0 = plank(alpha = 16f)
        val base = base0.copy(root = v(0, 0.45, -0.07), pitch = 79f)
        fun climb(inL: Boolean): Pose {
            val inF = v(0.1, 0.14, -0.02); val outF = v(-0.1, FY, -0.86)
            val p = base.copy(root = base.root + v(0, 0.015, 0.01))
            return if (inL) p.copy(legL = ank(inF, v(0.05, -0.3, 1), v(0, -0.5, -1).norm()), legR = ank(outF, v(-0.05, -0.5, 1), PLANK_TOE))
            else p.copy(legR = ank(inF.mirrorX(), v(-0.05, -0.3, 1), v(0, -0.5, -1).norm()), legL = ank(outF.mirrorX(), v(0.05, -0.5, 1), PLANK_TOE))
        }
        val switch = base.copy(root = base.root + v(0, 0.02, 0.01),
            legL = ank(v(0.1, 0.2, -0.74), v(0.05, -0.5, 1), PLANK_TOE), legR = ank(v(-0.1, 0.2, -0.74), v(-0.05, -0.5, 1), PLANK_TOE))
        repeat(2) {
            key(climb(true), hold = 0.04f, move = 0.12f, effort = 1f)
            key(switch, hold = 0f, move = 0.12f, effort = 0.9f)
            key(climb(false), hold = 0.04f, move = 0.12f, effort = 1f)
            key(switch, hold = 0f, move = 0.12f, effort = 0.9f)
        }
        hidden += View.CIMA
    }

    /** Burpee/prancha segurando halteres no chão. */
    private val DB_Y = 0.07f

    fun devilPress() = motion(View.LADO) {
        prop(Gear.dumbbells())
        val g = V3.FWD
        val pl = plank(alpha = 21f, hy = DB_Y, handEnd = null, grip = g)
        val chest = plank(alpha = 5f, hy = DB_Y, handEnd = null, grip = g)
        val kick = armsW(Pose(root = v(0, 0.42, -0.12), pitch = 76f, neckFlex = -20f)
            .feet(v(0.15, 0.3, -0.68), v(-0.15, 0.3, -0.68), poleL = v(0.2, 0, 1), endL = PLANK_TOE, endR = PLANK_TOE), v(0.2, DB_Y, 0.44), grip = g)
        val hinge = armsW(Pose(root = v(0, 0.42, -0.18), pitch = 64f, neckFlex = -30f)
            .feet(v(0.22, A, 0.0), v(-0.22, A, 0.0), poleL = v(0.5, 0.6, 1), endL = v(0.2, 0, 1).norm(), endR = v(-0.2, 0, 1).norm()), v(0.2, DB_Y, 0.42), grip = g)
        val swing = armsW(Pose(root = v(0, 0.62, -0.26), pitch = 64f, neckFlex = -30f)
            .feet(v(0.22, A, 0.0), v(-0.22, A, 0.0), poleL = v(0.5, 0, 1)), v(0.12, 0.42, -0.06), grip = g, pole = v(0.4, 0.3, -1))
        val drive = armsW(Pose(root = v(0, 0.92, -0.04), pitch = 6f, neckFlex = -4f).feet(v(0.22, A, 0.0), v(-0.22, A, 0.0), poleL = v(0.4, 0, 1)), v(0.22, 1.25, 0.42), grip = g, pole = v(0.6, -0.3, -1))
        val top = armsW(Pose(root = v(0, Body.HIP_Y - 0.03f, 0.0), pitch = 0f, neckFlex = 0f).feet(v(0.22, A, 0.0), v(-0.22, A, 0.0)), v(0.22, 2.02, 0.05), grip = g, pole = v(1, -0.2, -0.3))
        val lower = armsW(Pose(root = v(0, 0.86, -0.06), pitch = 12f).feet(v(0.22, A, 0.0), v(-0.22, A, 0.0), poleL = v(0.4, 0, 1)), v(0.24, 1.3, 0.3), grip = g, pole = v(0.6, -0.3, -1))
        key(pl, hold = 0.05f, move = 0.35f, effort = 0.7f)
        key(chest, hold = 0.05f, move = 0.3f, effort = 0.9f)
        key(pl, hold = 0f, move = 0.14f, effort = 1f)
        key(kick, hold = 0f, move = 0.14f, effort = 0.9f)
        key(hinge, hold = 0.05f, move = 0.25f, effort = 0.8f)
        key(swing, hold = 0f, move = 0.25f, effort = 1f, ease = Ease.IN)
        key(drive, hold = 0f, move = 0.2f, effort = 1f, ease = Ease.OUT)
        key(top, hold = 0.25f, move = 0.4f, effort = 1f)
        key(lower, hold = 0f, move = 0.35f, effort = 0.6f)
        key(hinge, hold = 0.02f, move = 0.14f, effort = 0.7f)
        key(kick, hold = 0f, move = 0.14f, effort = 0.8f)
        hidden += View.CIMA
    }

    fun manMaker() = motion(View.DESTAQUE) {
        prop(Gear.dumbbells())
        val g = V3.FWD
        val pl = plank(alpha = 21f, hy = DB_Y, handEnd = null, grip = g, fw = 0.2f)
        val chest = plank(alpha = 5f, hy = DB_Y, handEnd = null, grip = g, fw = 0.2f)
        // Remada: um halter sobe até a costela, o outro apoia.
        fun row(s: Side): Pose {
            val p = pl.copy(root = pl.root + v(0.03f * s.sign, 0.01, 0), roll = -3f * s.sign)
            val tgt = Ik(v(0.22f * s.sign, 0.38, 0.22), Frame.WORLD, v(0.3f * s.sign, 1, -0.6), null, g)
            return p.withArm(s, tgt)
        }
        val kick = armsW(Pose(root = v(0, 0.42, -0.12), pitch = 76f, neckFlex = -20f)
            .feet(v(0.2, 0.3, -0.68), v(-0.2, 0.3, -0.68), poleL = v(0.2, 0, 1), endL = PLANK_TOE, endR = PLANK_TOE), v(0.2, DB_Y, 0.44), grip = g)
        val squat = armsW(Pose(root = v(0, 0.42, -0.18), pitch = 64f, neckFlex = -30f)
            .feet(v(0.22, A, 0.0), v(-0.22, A, 0.0), poleL = v(0.5, 0.6, 1), endL = v(0.2, 0, 1).norm(), endR = v(-0.2, 0, 1).norm()), v(0.2, DB_Y, 0.42), grip = g)
        val pull = armsW(Pose(root = v(0, 0.88, -0.04), pitch = 8f).feet(v(0.22, A, 0.0), v(-0.22, A, 0.0), poleL = v(0.4, 0, 1)), v(0.24, 1.15, 0.2), grip = g, pole = v(0.6, 0.4, -1))
        val rack = armsW(Pose(root = v(0, 0.9, -0.03), pitch = 4f).feet(v(0.22, A, 0.0), v(-0.22, A, 0.0), poleL = v(0.4, 0, 1)), v(0.22, 1.42, 0.16), grip = g, pole = v(0.3, -1, 0.1))
        val press = armsW(Pose(root = v(0, Body.HIP_Y - 0.03f, 0.0)).feet(v(0.22, A, 0.0), v(-0.22, A, 0.0)), v(0.22, 2.02, 0.04), grip = g, pole = v(1, -0.3, -0.2))
        key(pl, hold = 0.05f, move = 0.4f, effort = 0.7f)
        key(chest, hold = 0.05f, move = 0.35f, effort = 0.9f)
        key(pl, hold = 0.05f, move = 0.3f, effort = 0.8f)
        key(row(Side.R), hold = 0.1f, move = 0.35f, effort = 1f)
        key(pl, hold = 0.05f, move = 0.3f, effort = 0.8f)
        key(row(Side.L), hold = 0.1f, move = 0.35f, effort = 1f)
        key(pl, hold = 0f, move = 0.16f, effort = 0.8f)
        key(kick, hold = 0f, move = 0.16f, effort = 0.9f)
        key(squat, hold = 0.05f, move = 0.3f, effort = 0.9f)
        key(pull, hold = 0f, move = 0.25f, effort = 1f)
        key(rack, hold = 0.1f, move = 0.3f, effort = 0.8f)
        key(rack.copy(root = v(0, 0.86, -0.06), pitch = 6f), hold = 0f, move = 0.2f, effort = 0.9f)
        key(press, hold = 0.3f, move = 0.45f, effort = 1f)
        key(rack, hold = 0.05f, move = 0.45f, effort = 0.6f)
        key(squat, hold = 0.05f, move = 0.16f, effort = 0.7f)
        key(kick, hold = 0f, move = 0.16f, effort = 0.8f)
        hidden += View.CIMA
    }

    // ---------------------------------------------------------------- Quadrupedia

    private class Quad(val root: V3, val hL: V3, val hR: V3, val fL: V3, val fR: V3)

    private fun bearPose(q: Quad): Pose {
        val p = Pose(root = q.root, pitch = 90f, neckFlex = -45f)
            .copy(legL = ank(q.fL, v(0.1, -1, 0.5), PLANK_TOE), legR = ank(q.fR, v(-0.1, -1, 0.5), PLANK_TOE))
        return armsW(p, q.hL, pole = v(0.3, 0, -1), end = V3.FWD, r = q.hR)
    }

    private fun MotionBuilder.crawl(build: (Quad) -> Pose, start: Quad, stepLen: Float, moves: Int, dt: Float, lift: Float, effort: Float) {
        // Alterna pares diagonais: (mão D + pé E) e (mão E + pé D). Vai [moves] passos e volta.
        var q = start
        val seq = (0 until moves).map { 1f } + (0 until moves).map { -1f }
        seq.forEachIndexed { i, dir ->
            val pairA = i % 2 == 0
            val d = v(0, 0, stepLen * dir)
            fun mv(p: V3, on: Boolean, half: Boolean) = if (!on) p else if (half) p + d * 0.5f + v(0, lift, 0) else p + d
            val mid = Quad(q.root + d * 0.25f, mv(q.hL, !pairA, true), mv(q.hR, pairA, true), mv(q.fL, pairA, true), mv(q.fR, !pairA, true))
            val end = Quad(q.root + d * 0.5f, mv(q.hL, !pairA, false), mv(q.hR, pairA, false), mv(q.fL, pairA, false), mv(q.fR, !pairA, false))
            key(build(q), hold = 0.02f, move = dt * 0.5f, effort = effort)
            key(build(mid), hold = 0f, move = dt * 0.5f, effort = effort)
            q = end
        }
    }

    fun bearCrawl() = motion(View.LADO) {
        val q = Quad(v(0, 0.53, 0.0), v(0.2, 0.03, 0.52), v(-0.2, 0.03, 0.52), v(0.12, 0.13, -0.4), v(-0.12, 0.13, -0.4))
        crawl(::bearPose, q, stepLen = 0.2f, moves = 4, dt = 0.5f, lift = 0.07f, effort = 0.9f)
        hidden += View.CIMA
    }

    private fun crabPose(q: Quad): Pose {
        val p = Pose(root = q.root, pitch = -78f, neckFlex = 30f)
            .copy(legL = ank(q.fL, v(0.2, 0.6, 1), FLAT), legR = ank(q.fR, v(-0.2, 0.6, 1), FLAT))
        return armsW(p, q.hL, pole = v(0.2, 0, 1), end = V3.FWD, r = q.hR)
    }

    fun caminhadaDoCaranguejo() = motion(View.LADO) {
        val q = Quad(v(0, 0.42, -0.02), v(0.2, 0.03, -0.42), v(-0.2, 0.03, -0.42), v(0.17, A, 0.5), v(-0.17, A, 0.5))
        crawl(::crabPose, q, stepLen = 0.18f, moves = 4, dt = 0.5f, lift = 0.07f, effort = 0.9f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Kettlebell
    // =====================================================================================

    /** Kettlebell que pende da mão; no rack fica por fora do antebraço e, acima da cabeça, atrás dele. */
    private fun kbProp(vararg sides: Side) = Prop { s ->
        sides.flatMap { side ->
            val a = s.arm(side)
            val fa = (a.end - a.mid).norm()
            val up = smooth((fa.y + 0.1f) / 0.7f)
            val fwd = s.chestRot.apply(V3.FWD)
            val lat = s.chestRot.apply(V3.LEFT) * side.sign
            val rack = (lat * 0.7f + fwd * 0.35f - fa * 0.4f).norm()
            val over = (-fwd * 0.85f - fa * 0.3f + lat * 0.2f).norm()
            val hi = smooth((a.tip.y - s.neck.y) / 0.35f)
            val upDir = (rack * (1 - hi) + over * hi).norm()
            val dir = (a.endDir * (1 - up) + upDir * up).norm()
            val g = a.tip
            listOf(Rod(g - dir * 0.02f, g + dir * 0.05f, 0.012f, Palette.DARK_METAL), sphere(g + dir * 0.13f, 0.095f, Palette.BELL))
        }
    }

    private fun ikC(x: Number, y: Number, z: Number, pole: V3, grip: V3? = null) = Ik(v(x, y, z), Frame.CHEST, pole, null, grip)

    private fun swingBase(root: V3, pitch: Float, neck: Float, w: Float = 0.22f) =
        Pose(root = root, pitch = pitch, neckFlex = neck).feet(v(w, A, 0.05), v(-w, A, 0.05), poleL = v(0.4, 0, 1), endL = v(0.2, 0, 1).norm(), endR = v(-0.2, 0, 1).norm())

    fun kettlebellSwing() = motion(View.LADO) {
        prop(Gear.kettlebell(bothHands = true))
        val pole = v(0.3, 0.2, -1)
        val hike = swingBase(v(0, 0.8, -0.2), 58f, -30f).both(arm = ikC(0.04, -0.6, 0.12, pole))
        val mid = swingBase(v(0, 0.9, -0.1), 26f, -16f).both(arm = ikC(0.04, -0.46, 0.42, pole))
        val top = swingBase(v(0, Body.HIP_Y - 0.02f, 0.0), -3f, 0f).both(arm = ikC(0.04, -0.12, 0.58, pole))
        key(hike, hold = 0.05f, move = 0.25f, effort = 1f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.25f, effort = 1f, ease = Ease.OUT)
        key(top, hold = 0.12f, move = 0.3f, effort = 1f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.3f, effort = 0.4f, ease = Ease.OUT)
        hidden += View.CIMA
    }

    fun kettlebellSwingAmericano() = motion(View.LADO) {
        prop(Gear.kettlebell(bothHands = true))
        val pole = v(0.3, 0.2, -1)
        val hike = swingBase(v(0, 0.8, -0.2), 58f, -30f).both(arm = ikC(0.04, -0.6, 0.12, pole))
        val mid = swingBase(v(0, 0.9, -0.1), 26f, -16f).both(arm = ikC(0.04, -0.46, 0.42, pole))
        val chest = swingBase(v(0, Body.HIP_Y - 0.02f, 0.0), -2f, 0f).both(arm = ikC(0.05, -0.05, 0.58, pole))
        val top = swingBase(v(0, Body.HIP_Y - 0.02f, 0.0), 0f, 0f).both(arm = ikC(0.06, 0.55, 0.14, v(1, 0.2, -0.3)))
        key(hike, hold = 0.05f, move = 0.25f, effort = 1f, ease = Ease.IN)
        key(mid, hold = 0f, move = 0.22f, effort = 1f, ease = Ease.OUT)
        key(chest, hold = 0f, move = 0.25f, effort = 1f)
        key(top, hold = 0.15f, move = 0.35f, effort = 1f, ease = Ease.IN)
        key(chest, hold = 0f, move = 0.25f, effort = 0.5f)
        key(mid, hold = 0f, move = 0.25f, effort = 0.4f, ease = Ease.OUT)
        hidden += View.CIMA
    }

    fun kettlebellClean() = motion(View.DESTAQUE) {
        prop(kbProp(Side.R))
        val free = fk(D.dir(30, 45), 25f)
        fun b(root: V3, pitch: Float, neck: Float, r: Ik) = swingBase(root, pitch, neck).both(arm = free).copy(armR = r)
        val hike = b(v(0, 0.8, -0.2), 58f, -30f, ikC(-0.05, -0.6, 0.12, v(-0.3, 0.2, -1)))
        val pull = b(v(0, Body.HIP_Y - 0.03f, -0.02), 0f, 0f, ikC(-0.22, -0.4, 0.22, v(-1, 0.4, -0.3)))
        val rack = b(v(0, Body.HIP_Y - 0.02f, 0.0), -2f, 0f, ikC(-0.1, -0.14, 0.2, v(-0.3, -1, 0.2)))
        key(hike, hold = 0.05f, move = 0.3f, effort = 1f, ease = Ease.IN)
        key(pull, hold = 0f, move = 0.25f, effort = 1f, ease = Ease.OUT)
        key(rack, hold = 0.6f, move = 0.3f, effort = 0.6f)
        key(pull, hold = 0f, move = 0.3f, effort = 0.4f, ease = Ease.IN)
        hidden += View.CIMA
    }

    fun kettlebellSnatch() = motion(View.DESTAQUE) {
        prop(kbProp(Side.R))
        val free = fk(D.dir(30, 45), 25f)
        fun b(root: V3, pitch: Float, neck: Float, r: Ik) = swingBase(root, pitch, neck).both(arm = free).copy(armR = r)
        val hike = b(v(0, 0.8, -0.2), 58f, -30f, ikC(-0.05, -0.6, 0.12, v(-0.3, 0.2, -1)))
        val pull = b(v(0, Body.HIP_Y - 0.03f, -0.02), 0f, 0f, ikC(-0.24, -0.25, 0.25, v(-1, 0.3, -0.4)))
        val punch = b(v(0, Body.HIP_Y - 0.02f, 0.0), 0f, 0f, ikC(-0.2, 0.32, 0.18, v(-1, 0.3, -0.4)))
        val lock = b(v(0, Body.HIP_Y - 0.02f, 0.0), 0f, 0f, ikC(-0.19, 0.56, 0.04, v(-1, 0, -0.3)))
        key(hike, hold = 0.05f, move = 0.3f, effort = 1f, ease = Ease.IN)
        key(pull, hold = 0f, move = 0.18f, effort = 1f)
        key(punch, hold = 0f, move = 0.15f, effort = 1f, ease = Ease.OUT)
        key(lock, hold = 0.6f, move = 0.3f, effort = 0.7f)
        key(punch, hold = 0f, move = 0.2f, effort = 0.4f)
        key(pull, hold = 0f, move = 0.3f, effort = 0.4f, ease = Ease.IN)
        hidden += View.CIMA
    }

    /** Inclinação (pitch, roll) que faz o tronco apontar para [up], com a bacia virada para [yaw]. */
    private fun tiltTo(yaw: Float, up: V3): Pair<Float, Float> {
        val u = Rot.y(-yaw).apply(up.norm())
        val pitch = Math.toDegrees(kotlin.math.asin(u.z.coerceIn(-1f, 1f).toDouble())).toFloat()
        val roll = Math.toDegrees(atan2(-u.x, u.y).toDouble()).toFloat()
        return pitch to roll
    }

    /** Levantamento turco: kettlebell sempre na vertical acima do ombro direito. */
    fun turkishGetUp() = motion(View.DESTAQUE) {
        prop(kbProp(Side.R), Gear.mat(v(0.1, 0, 0.1), length = 2.0f, width = 1.3f))
        val rF = v(-0.2, A, 0.38)
        val lLegOut = v(0.3, 0.09, 0.82)
        val toesUp = v(0.2, 1, 0.3).norm()
        fun solve(p: Pose) = br.com.rumoaos5km.motion.Rig.solve(p)
        fun withKb(p: Pose): Pose {
            val sk = solve(p)
            val sh = sk.arm(Side.R).root
            val tgt = sk.chestRot.inverseApply(sh + v(0, 0.6, 0) - sk.neck)
            return p.copy(armR = Ik(tgt, Frame.CHEST, sk.chestRot.inverseApply(v(-1, 0, 0.3))))
        }
        /** Raiz a 0,54 m do pescoço desejado, na altura [y], vindo da direção horizontal [hd]. */
        fun rootFor(neck: V3, y: Float, hd: V3): V3 {
            val dy = neck.y - y
            val hz = sqrt(maxOf(0f, 0.54f * 0.54f - dy * dy))
            val d = v(hd.x, 0, hd.z).norm()
            return v(neck.x - d.x * hz, y, neck.z - d.z * hz)
        }
        fun body(root: V3, yaw: Float, up: V3, neck: Float, l: Limb, r: Limb = ank(rF, v(-0.3, 1, 0.3), FLAT)): Pose {
            val (pitch, roll) = tiltTo(yaw, up)
            return Pose(root = root, yaw = yaw, pitch = pitch, roll = roll, neckFlex = neck).copy(legL = l, legR = r)
        }
        fun lArm(p: Pose, hand: V3, pole: V3) = withKb(p.copy(armL = Ik(hand, Frame.WORLD, pole, V3.FWD)))
        /** Desloca o corpo para o ombro esquerdo cair em [sh]. */
        fun fit(p: Pose, sh: V3): Pose {
            var q = p
            repeat(4) { q = q.copy(root = q.root + (sh - solve(q).arm(Side.L).root)) }
            return q
        }
        // Deitado, cotovelo, mão.
        val lieB = body(v(0, 0.12, 0.0), 0f, v(0, 0, -1), 25f, ank(lLegOut, v(0.2, 1, 0), toesUp))
        val lie = lArm(lieB, v(0.52, 0.03, -0.3), v(0.3, 1, 0))
        val elbowB = body(v(0, 0.12, 0.03), -25f, v(0.3, 0.45, -0.84), 12f, ank(lLegOut, v(0.2, 1, 0), toesUp))
        val shE = solve(elbowB).arm(Side.L).root
        val elbow = lArm(elbowB, v(shE.x + 0.16f, 0.03, shE.z - 0.22f), v(0.3, -1, 0.2))
        val handB = body(v(0, 0.13, 0.04), -30f, v(0.33, 0.8, -0.5), 2f, ank(lLegOut, v(0.2, 1, 0), toesUp))
        val shH = solve(handB).arm(Side.L).root
        val hDir = v(0.6, 0, -0.8)
        val h = sqrt(maxOf(0.01f, 0.5f * 0.5f - (shH.y - 0.03f) * (shH.y - 0.03f)))
        val hand = v(shH.x, 0.03, shH.z) + hDir * (h + 0.075f)
        val handP = lArm(handB, hand, v(0.6, 0, -0.8))
        // Ponte de quadril (mão, calcanhar esquerdo e pé direito no chão).
        val wrist = hand - hDir * 0.075f
        val toHand = v(wrist.x - 0.0f, 0, wrist.z - 0.14f).norm()
        val bridgeB = fit(body(v(0, 0.42, 0.14), -30f, toHand + V3.UP * 0.3f, 0f, ank(lLegOut, v(0.2, 1, 0), toesUp)), wrist + v(0, 0.5, 0.02))
        val bridge = lArm(bridgeB, hand, v(0.6, 0, -0.8))
        // Passa a perna esquerda por baixo: joelho no chão alinhado com a mão.
        // Ajoelhado olhando para yaw = -45: mão esquerda fica atrás do joelho (o tronco inclina para ela).
        val yawK = -45f
        val fwd = v(-0.7071, 0, 0.7071); val left = v(0.7071, 0, 0.7071)
        val knee = rF - fwd * 0.55f + left * 0.1f + v(0, 0.06f - A, 0)
        val kneelRoot = v(knee.x, 0.5, knee.z) - left * 0.09f
        val toHand2 = v(wrist.x - kneelRoot.x, 0, wrist.z - kneelRoot.z).norm()
        val tuck = (fwd - V3.UP * 0.8f).norm()
        val sweepB = fit(body(kneelRoot, yawK, toHand2 + V3.UP * 0.18f, -5f,
            ank(knee - fwd * 0.42f + v(0, 0.07, 0), v(0.1, -1, 0.2), tuck), ank(rF, v(-0.6, 0.6, 0.6), FLAT)), wrist + v(0, 0.5, 0))
        val sweep = lArm(sweepB, hand, v(0.6, 0, -0.8))
        val kneelB = body(kneelRoot, yawK, V3.UP, 0f,
            ank(knee - fwd * 0.42f + v(0, 0.07, 0), v(0.1, -1, 0.2), tuck), ank(rF, fwd, FLAT))
        val kneel = lArm(kneelB, kneelRoot + left * 0.28f + v(0, 0.02, 0), v(0.3, 0, -1))
        val lungeRoot = kneelRoot + fwd * 0.15f + v(0, 0.28, 0)
        val lungeB = body(lungeRoot, yawK, V3.UP, 0f, ank(knee - fwd * 0.38f + v(0, 0.1, 0), fwd, tuck), ank(rF, fwd, FLAT))
        val lunge = lArm(lungeB, lungeRoot + left * 0.28f + v(0, 0.0, 0), v(0.3, 0, -1))
        val lFinal = rF + left * 0.22f
        val standRoot = (rF + lFinal) * 0.5f + v(0, Body.HIP_Y - 0.02f - A, 0)
        val stepRoot = lerp(lungeRoot, standRoot, 0.6f) + v(0, 0.02, 0)
        val stepB = body(stepRoot, yawK, V3.UP, 0f, ank(lerp(knee - fwd * 0.38f, lFinal, 0.55f) + v(0, 0.16, 0), fwd, fwd), ank(rF, fwd, FLAT))
        val step = lArm(stepB, stepRoot + left * 0.26f - v(0, 0.04, 0), v(0.3, 0, -1))
        val standB = body(standRoot, yawK, V3.UP, 0f, ank(lFinal, fwd, fwd), ank(rF, fwd, fwd))
        val stand = lArm(standB, standRoot + left * 0.25f - v(0, 0.04, 0), v(0.3, 0, -1))
        val seq = listOf(lie, elbow, handP, bridge, sweep, kneel, lunge, step, stand)
        val times = listOf(0.9f, 0.8f, 0.8f, 0.9f, 0.8f, 0.9f, 0.5f, 0.5f)
        for (i in 0 until seq.size - 1) key(seq[i], hold = 0.3f, move = times[i], effort = 0.5f + 0.06f * i)
        key(stand, hold = 0.6f, move = 0.5f, effort = 0.9f)
        for (i in seq.size - 2 downTo 1) key(seq[i], hold = 0.2f, move = times[i - 1], effort = 0.6f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Halteres, bolas
    // =====================================================================================

    fun thrusterComHalter() = motion(View.LADO) {
        prop(Gear.dumbbells())
        val g = V3.FWD
        val rack = ikC(0.21, -0.06, 0.14, v(0.3, -1, 0.2), g)
        fun base(root: V3, pitch: Float, neck: Float) = Pose(root = root, pitch = pitch, neckFlex = neck)
            .feet(v(0.17, A, 0.02), v(-0.17, A, 0.02), poleL = v(0.4, 0, 1), endL = v(0.25, 0, 1).norm(), endR = v(-0.25, 0, 1).norm())
        val top = base(v(0, Body.HIP_Y - 0.03f, 0.0), 0f, 0f).both(arm = rack)
        val bottom = base(v(0, 0.5, -0.2), 34f, -20f).both(arm = rack)
        val drive = base(v(0, 0.88, -0.04), 6f, -4f).both(arm = rack)
        val press = base(v(0, Body.HIP_Y - 0.02f, 0.0), 0f, 0f).both(arm = ikC(0.21, 0.56, 0.02, v(1, -0.2, -0.2), g))
        key(top, hold = 0.1f, move = 0.9f, effort = 0.3f)
        key(bottom, hold = 0.1f, move = 0.45f, effort = 1f)
        key(drive, hold = 0f, move = 0.3f, effort = 1f, ease = Ease.OUT)
        key(press, hold = 0.25f, move = 0.5f, effort = 1f)
        hidden += View.CIMA
    }

    /** Bola que sai das mãos quando os braços chegam ao fim da extensão (d = distância mãos→pescoço). */
    private fun flyingBall(r: Float, d0: Float, d1: Float, target: (Skeleton) -> V3, color: Int = Palette.BALL) = Prop { s ->
        val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
        val fwd = s.chestRot.apply(V3.FWD)
        val hold = m + fwd * (r * 0.6f)
        val d = (m - s.neck).len()
        val f = smooth((d - d0) / (d1 - d0))
        listOf(sphere(lerp(hold, target(s), f), r, color))
    }

    /**
     * Parede à frente do atleta desenhada como moldura (rodapé + contorno + linhas de blocos):
     * uma caixa cheia esconderia o atleta nas vistas de frente.
     */
    private fun wallFrame(halfW: Float, h: Float, z: Float): List<Shape> {
        val c = 0xFF3A4752.toInt()
        val out = mutableListOf<Shape>(box(v(-halfW, 0, z - 0.02f), v(halfW, 0.12, z + 0.03f), 0xFF26323C.toInt()))
        out += Rod(v(-halfW, 0, z), v(-halfW, h, z), 0.02f, c)
        out += Rod(v(halfW, 0, z), v(halfW, h, z), 0.02f, c)
        out += Rod(v(-halfW, h, z), v(halfW, h, z), 0.02f, c)
        var y = 0.5f
        while (y < h - 0.1f) { out += Cable(v(-halfW, y, z), v(halfW, y, z), 1.2f, c); y += 0.5f }
        return out
    }

    fun wallBall() = motion(View.LADO) {
        prop(static(*wallFrame(0.8f, 3.0f, 0.97f).toTypedArray(),
            disc(v(0, 2.75, 0.94), V3.FWD, 0.2f, 0.01f, 0xFF6A2A28.toInt(), seeThrough = false)))
        prop(flyingBall(0.15f, 0.535f, 0.558f, { v(0, 2.72, 0.78) }))
        fun base(root: V3, pitch: Float, neck: Float) = Pose(root = root, pitch = pitch, neckFlex = neck)
            .feet(v(0.18, A, 0.02), v(-0.18, A, 0.02), poleL = v(0.45, 0, 1), endL = v(0.25, 0, 1).norm(), endR = v(-0.25, 0, 1).norm())
        val hold = ikC(0.11, -0.2, 0.24, v(0.5, -1, 0))
        val top = base(v(0, Body.HIP_Y - 0.03f, -0.02), 0f, -10f).both(arm = hold)
        val bottom = base(v(0, 0.44, -0.22), 36f, -24f).both(arm = hold)
        val drive = base(v(0, 0.86, -0.06), 8f, -16f).both(arm = ikC(0.11, -0.05, 0.3, v(0.5, -1, 0)))
        val release = base(v(0, 1.02, 0.0), -2f, -25f).feet(v(0.18, A + 0.08f, 0.02), v(-0.18, A + 0.08f, 0.02), endL = TOE, endR = TOE).both(arm = ikC(0.11, 0.44, 0.3, v(0.5, -1, 0)))
        val follow = base(v(0, Body.HIP_Y - 0.02f, 0.0), -2f, -28f).both(arm = ikC(0.11, 0.46, 0.32, v(0.5, -1, 0)))
        val catch = base(v(0, Body.HIP_Y - 0.02f, 0.0), 0f, -20f).both(arm = ikC(0.11, 0.36, 0.36, v(0.5, -1, 0)))
        key(bottom, hold = 0.08f, move = 0.3f, effort = 1f, ease = Ease.OUT)
        key(drive, hold = 0f, move = 0.15f, effort = 1f)
        key(release, hold = 0f, move = 0.45f, effort = 1f, ease = Ease.OUT)
        key(follow, hold = 0.1f, move = 0.45f, effort = 0.4f, ease = Ease.IN)
        key(catch, hold = 0f, move = 0.25f, effort = 0.5f)
        key(top, hold = 0f, move = 0.5f, effort = 0.6f)
        hidden += View.CIMA
    }

    fun arremessoNoPeito() = motion(View.LADO) {
        prop(static(*wallFrame(0.8f, 2.3f, 1.77f).toTypedArray()))
        prop(flyingBall(0.13f, 0.575f, 0.598f, { s -> v(0, s.neck.y - 0.15f, 1.6) }))
        fun base(arm: Ik, pitch: Float = 6f) = Pose(root = v(0, 0.9, -0.03), pitch = pitch, neckFlex = -6f)
            .feet(v(0.2, A, 0.02), v(-0.2, A, 0.02), poleL = v(0.35, 0, 1), endL = v(0.2, 0, 1).norm(), endR = v(-0.2, 0, 1).norm())
            .both(arm = arm)
        val pole = v(0.8, -0.5, -0.2)
        val chest = base(ikC(0.11, -0.2, 0.22, pole))
        val push = base(ikC(0.1, -0.16, 0.55, pole), 10f)
        val follow = base(ikC(0.1, -0.15, 0.58, pole), 12f)
        key(chest, hold = 0.12f, move = 0.22f, effort = 0.6f)
        key(push, hold = 0f, move = 0.35f, effort = 1f, ease = Ease.OUT)
        key(follow, hold = 0.05f, move = 0.35f, effort = 0.5f, ease = Ease.IN)
        key(push, hold = 0f, move = 0.25f, effort = 0.6f, ease = Ease.OUT)
        hidden += View.CIMA
    }

    fun arremessoLateral() = motion(View.FRENTE) {
        // Parede à esquerda do atleta; gira para a direita (carrega) e arremessa para a esquerda.
        prop(static(box(v(1.05, 0, -0.8), v(1.1, 2.3, 0.8), 0xFF26323C.toInt())))
        prop(Prop { s ->
            val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val f = smooth((m.x - 0.38f) / 0.12f)
            listOf(sphere(lerp(m + v(0, 0, 0.08), v(0.92, m.y, 0.25), f), 0.14f, Palette.BALL))
        })
        fun base(root: V3, yaw: Float, twist: Float, pitch: Float, hand: V3, lHeel: Float, rHeel: Float) =
            armsW(Pose(root = root, yaw = yaw, twist = twist, pitch = pitch, neckFlex = -8f, neckTwist = -twist * 0.4f)
                .feet(v(0.2, A + lHeel, 0.02), v(-0.2, A + rHeel, 0.02), poleL = v(0.35, 0, 1),
                    endL = v(0.2, -lHeel * 6f, 1).norm(), endR = v(-0.2, -rHeel * 6f, 1).norm()),
                hand + v(0.09, 0, 0), pole = v(0.2, -1, -0.3), r = hand - v(0.09, 0, 0))
        val load = base(v(-0.04, 0.86, -0.04), -25f, -30f, 18f, v(-0.38, 0.85, 0.22), 0.05f, 0f)
        val throwP = base(v(0.04, 0.9, 0.0), 22f, 30f, 6f, v(0.4, 1.12, 0.34), 0f, 0.07f)
        val follow = base(v(0.05, 0.9, 0.0), 26f, 34f, 6f, v(0.5, 1.14, 0.3), 0f, 0.08f)
        key(load, hold = 0.15f, move = 0.3f, effort = 1f, ease = Ease.IN_OUT)
        key(throwP, hold = 0f, move = 0.3f, effort = 1f, ease = Ease.OUT)
        key(follow, hold = 0.05f, move = 0.3f, effort = 0.4f, ease = Ease.IN)
        key(throwP, hold = 0f, move = 0.6f, effort = 0.5f)
        hidden += View.CIMA
    }

    fun slamBall() = motion(View.LADO) {
        prop(Prop { s ->
            val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val fwd = s.chestRot.apply(V3.FWD)
            val c = m + fwd * 0.08f
            listOf(sphere(v(c.x, maxOf(c.y, 0.15f), c.z), 0.15f, 0xFF2B2F33.toInt()))
        })
        fun base(root: V3, pitch: Float, neck: Float, hand: V3, pole: V3, heel: Float = 0f) =
            armsW(Pose(root = root, pitch = pitch, neckFlex = neck)
                .feet(v(0.2, A + heel, 0.02), v(-0.2, A + heel, 0.02), poleL = v(0.4, 0, 1),
                    endL = if (heel > 0) TOE else v(0.2, 0, 1).norm(), endR = if (heel > 0) TOE else v(-0.2, 0, 1).norm()),
                hand + v(0.1, 0, 0), pole = pole, r = hand - v(0.1, 0, 0))
        val over = base(v(0, 1.02, 0.0), -4f, -12f, v(0, 2.12, 0.02), v(1, 0, -0.3), heel = 0.08f)
        val slam = base(v(0, 0.55, -0.25), 62f, -30f, v(0, 0.35, 0.55), v(1, 0.5, -0.3))
        val pick = base(v(0, 0.42, -0.18), 58f, -30f, v(0, 0.22, 0.4), v(1, 0.5, -0.3))
        val chest = base(v(0, 0.9, -0.04), 6f, -6f, v(0, 1.2, 0.3), v(1, -0.6, -0.3))
        key(over, hold = 0.12f, move = 0.32f, effort = 1f, ease = Ease.IN)
        key(slam, hold = 0.12f, move = 0.35f, effort = 0.8f)
        key(pick, hold = 0.12f, move = 0.4f, effort = 0.7f)
        key(chest, hold = 0f, move = 0.35f, effort = 0.8f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Cordas
    // =====================================================================================

    private const val ROPE_ANCHOR_Z = 2.3f

    private fun battleRopes(restY: Float) = Prop { s ->
        val out = mutableListOf<Shape>(
            box(v(-0.08, 0, ROPE_ANCHOR_Z - 0.04f), v(0.08, 0.3, ROPE_ANCHOR_Z + 0.08f), Palette.FRAME),
        )
        for (side in Side.entries) {
            val h = s.hand(side)
            val anchor = v(0.05f * side.sign, 0.2, ROPE_ANCHOR_Z)
            val n = 22
            var prev = h
            val amp = h.y - restY
            for (i in 1..n) {
                val u = i.toFloat() / n
                val base = lerp(h, anchor, u)
                val sag = lerp(h.y, 0.06f, smooth(u / 0.3f)).let { if (u > 0.85f) lerp(it, anchor.y, (u - 0.85f) / 0.15f) else it }
                val wave = amp * 0.9f * cos(2 * PIf * u * 2.6f) * (1 - u) * smooth(u / 0.08f + 0.3f)
                val y = maxOf(0.03f, sag + wave)
                val p = v(base.x, y, base.z)
                out += Cable(prev, p, 5f, 0xFF3B4A33.toInt())
                prev = p
            }
            out += Rod(h + v(0, 0, -0.06), h + v(0, 0, 0.08), 0.028f, 0xFF1D2328.toInt())
        }
        out
    }

    private fun ropeStance(arms: Pose.() -> Pose, y: Float = 0.74f, pitch: Float = 22f) =
        Pose(root = v(0, y, -0.12), pitch = pitch, neckFlex = -14f)
            .feet(v(0.2, A, 0.02), v(-0.2, A, 0.02), poleL = v(0.4, 0, 1), endL = v(0.2, 0, 1).norm(), endR = v(-0.2, 0, 1).norm())
            .arms()

    fun cordaNavalOndas() = motion(View.DESTAQUE) {
        prop(battleRopes(0.95f))
        val pole = v(0.6, -0.3, -1)
        fun hands(l: Float, r: Float): Pose.() -> Pose = { armsW(this, v(0.24, l, 0.48), pole = pole, grip = V3.FWD, r = v(-0.24, r, 0.48)) }
        val a = ropeStance(hands(1.22f, 0.72f))
        val b = ropeStance(hands(0.72f, 1.22f))
        repeat(2) {
            key(a, hold = 0f, move = 0.2f, effort = 1f)
            key(b, hold = 0f, move = 0.2f, effort = 1f)
        }
        hidden += View.CIMA
    }

    fun cordaNavalSlam() = motion(View.LADO) {
        prop(battleRopes(1.0f))
        val up = Pose(root = v(0, 0.92, -0.04), pitch = 2f, neckFlex = -8f)
            .feet(v(0.2, A + 0.05f, 0.02), v(-0.2, A + 0.05f, 0.02), poleL = v(0.3, 0, 1), endL = TOE, endR = TOE)
            .let { armsW(it, v(0.18, 1.85, 0.3), pole = v(1, 0, -0.4), grip = V3.FWD) }
        val down = ropeStance({ armsW(this, v(0.22, 0.6, 0.5), pole = v(0.6, -0.2, -1), grip = V3.FWD) }, y = 0.66f, pitch = 40f)
        key(up, hold = 0.08f, move = 0.28f, effort = 0.8f, ease = Ease.IN)
        key(down, hold = 0.1f, move = 0.5f, effort = 1f)
        hidden += View.CIMA
    }

    /** Corda de pular: a corda gira junto com o pequeno círculo que as mãos fazem (punhos). */
    private val ROPE_C = v(0.25, -0.62, 0.16)
    private const val ROPE_R = 0.035f

    private fun jumpRope() = Prop { s ->
        val hl = s.hand(Side.L); val hr = s.hand(Side.R)
        val rel = s.chestRot.inverseApply(hl - s.neck) - ROPE_C
        val th = atan2(-rel.z, -rel.y) // 0 = embaixo, 90 = atrás, 180 = em cima
        val dir = v(0, -cos(th), -sin(th))
        val out = mutableListOf<Shape>()
        val n = 24
        var prev = hl
        for (i in 1..n) {
            val u = i.toFloat() / n
            val ax = lerp(hl, hr, u)
            val bow = maxOf(0f, sin(PIf * u))
            val p0 = ax + dir * (1.02f * Math_pow(bow, 0.55f)) + v(ax.x * 0.35f * bow, 0, 0)
            val p = v(p0.x, maxOf(p0.y, 0.01f), p0.z)
            out += Cable(prev, p, 1.6f, 0xFFD9DEE2.toInt())
            prev = p
        }
        for (h in listOf(hl, hr)) out += Rod(h + v(0, -0.06, 0), h + v(0, 0.06, 0), 0.016f, 0xFF7A2A26.toInt())
        out
    }

    private fun Math_pow(a: Float, b: Float) = Math.pow(a.toDouble(), b.toDouble()).toFloat()

    private fun ropeHands(th: Float): Limb {
        val d = v(0, -cos(rad(th)), -sin(rad(th))) * ROPE_R
        return Ik(ROPE_C + d, Frame.CHEST, v(0.5, -0.2, -1), null, V3.UP)
    }

    /**
     * Gera o pulo de corda: [revs] voltas da corda por ciclo; [footY] dá a altura de cada pé no
     * instante t (0..1 do ciclo).
     */
    private fun MotionBuilder.ropeCycle(period: Float, revs: Int, footY: (Float, Side) -> Float, steps: Int = 8 * revs, lift: (Float, Side) -> Float = { _, _ -> 0f }) {
        for (i in 0 until steps) {
            val t = i.toFloat() / steps
            val th = 360f * revs * t
            val yl = footY(t, Side.L); val yr = footY(t, Side.R)
            val rootY = Body.HIP_Y - 0.03f + minOf(yl, yr)
            val pose = Pose(root = v(0, rootY, -0.01), pitch = 3f, neckFlex = -4f)
                .feet(v(0.1, A + 0.05f + yl, 0.03f - lift(t, Side.L)), v(-0.1, A + 0.05f + yr, 0.03f - lift(t, Side.R)), poleL = v(0.1, 0, 1), endL = TOE, endR = TOE)
                .copy(armL = ropeHands(th), armR = br.com.rumoaos5km.motion.mirror(ropeHands(th)))
            key(pose, hold = 0f, move = period / steps, effort = 0.8f, ease = Ease.LINEAR)
        }
    }

    fun cordaDePular() = motion(View.LADO) {
        prop(jumpRope())
        // Um salto baixo por volta; no alto do salto a corda passa sob os pés (th = 0).
        ropeCycle(0.46f, 1, { t, _ -> 0.06f * maxOf(0f, cos(2 * PIf * t)).let { sqrt(it) } })
        ropeCycle(0.46f, 1, { t, _ -> 0.06f * maxOf(0f, cos(2 * PIf * t)).let { sqrt(it) } })
        hidden += View.CIMA
    }

    fun cordaDePularAlternada() = motion(View.LADO) {
        prop(jumpRope())
        // Corre no lugar: a cada volta da corda troca o pé de apoio.
        ropeCycle(0.84f, 2, { t, side ->
            val support = if (t < 0.5f) Side.L else Side.R
            val local = (t * 2) % 1f
            val hop = 0.04f * maxOf(0f, cos(2 * PIf * local)).let { sqrt(it) }
            if (side == support) hop else 0.13f + 0.05f * sin(PIf * local)
        }, lift = { t, side ->
            val support = if (t < 0.5f) Side.L else Side.R
            if (side == support) 0f else 0.06f
        })
        hidden += View.CIMA
    }

    fun cordaDePularDupla() = motion(View.LADO) {
        prop(jumpRope())
        // Duas voltas da corda em um salto mais alto (apoio curto entre 0,7 e 0,9 do ciclo).
        ropeCycle(0.52f, 2, { t, _ ->
            val tt = ((t + 0.1f) % 1f) // voo de 0 a 0,8
            if (tt > 0.8f) 0f else 0.19f * 4f * (tt / 0.8f) * (1 - tt / 0.8f)
        }, steps = 20)
        ropeCycle(0.52f, 2, { t, _ ->
            val tt = ((t + 0.1f) % 1f)
            if (tt > 0.8f) 0f else 0.19f * 4f * (tt / 0.8f) * (1 - tt / 0.8f)
        }, steps = 20)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Landmine
    // =====================================================================================

    private val LM_PIVOT = v(0, 0.06, 1.75)
    private const val LM_LEN = 1.95f

    private fun lmHands(az: Float, elev: Float): V3 {
        // Ponto da barra a LM_LEN do pivô, girado [az] (positivo = para a esquerda do atleta) e [elev] acima do chão.
        val d = v(sinD(az) * cosD(elev), sinD(elev), -cosD(az) * cosD(elev))
        return LM_PIVOT + d * LM_LEN
    }

    fun rotacaoLandmine() = motion(View.FRENTE) {
        prop(Prop { s ->
            val m = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val d = (m - LM_PIVOT).norm()
            listOf(
                box(v(-0.12, 0, LM_PIVOT.z - 0.12f), v(0.12, 0.05, LM_PIVOT.z + 0.12f), Palette.FRAME),
                sphere(LM_PIVOT, 0.05f, Palette.DARK_METAL),
                Rod(LM_PIVOT, m + d * 0.12f, 0.016f, Palette.METAL),
                disc(LM_PIVOT + d * (LM_LEN - 0.32f), d, 0.2f, 0.05f, Palette.PLATE_RIM),
                Rod(LM_PIVOT + d * (LM_LEN - 0.36f), LM_PIVOT + d * (LM_LEN - 0.28f), 0.025f, Palette.DARK_METAL),
            )
        })
        fun pose(az: Float, elev: Float, yaw: Float, twist: Float, roll: Float, lHeel: Float, rHeel: Float): Pose {
            val h = lmHands(az, elev)
            return armsW(Pose(root = v(0, 0.9, -0.02), yaw = yaw, twist = twist, roll = roll, pitch = 6f, neckFlex = -6f, neckTwist = -twist * 0.3f)
                .feet(v(0.2, A + lHeel, 0.02), v(-0.2, A + rHeel, 0.02), poleL = v(0.35, 0, 1),
                    endL = v(0.2, -lHeel * 6f, 1).norm(), endR = v(-0.2, -rHeel * 6f, 1).norm()),
                h + v(0.05, 0, 0), pole = v(0.4, -1, -0.2), r = h - v(0.05, 0, 0))
        }
        val center = pose(0f, 48f, 0f, 0f, 0f, 0f, 0f)
        val left = pose(13f, 29f, 20f, 30f, -4f, 0f, 0.06f)
        val right = pose(-13f, 29f, -20f, -30f, 4f, 0.06f, 0f)
        key(center, hold = 0.15f, move = 0.9f, effort = 0.7f)
        key(left, hold = 0.2f, move = 0.9f, effort = 1f)
        key(center, hold = 0.15f, move = 0.9f, effort = 0.7f)
        key(right, hold = 0.2f, move = 0.9f, effort = 1f)
        hidden += View.CIMA
    }
}
