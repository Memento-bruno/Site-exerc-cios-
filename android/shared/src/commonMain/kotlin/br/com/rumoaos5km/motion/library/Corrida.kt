package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Limb
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Poly
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.mirror
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.tiltedBox
import br.com.rumoaos5km.motion.v
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Animações dos drills do grupo Corrida (exercícios em composeResources/files/exercicios/drills-corrida.json). Lista de ids: android/tools/motion-preview/grupos/Corrida.txt */
object Corrida : MotionGroup {
    override val name = "Corrida"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Treinos de corrida (usados pelo gerador de plano)
        "corrida-caminhada-trote" to ::caminhadaTrote,
        "corrida-rodagem-leve" to ::rodagemLeve,
        "corrida-longao" to ::longao,
        "corrida-progressiva" to ::progressiva,
        "corrida-ritmo-limiar" to ::ritmoLimiar,
        "corrida-tiros-400m" to ::tiros400,
        "corrida-tiros-1000m" to ::tiros1000,
        "corrida-fartlek" to ::fartlek,
        "corrida-subidas" to ::subidas,
        "corrida-trote-regenerativo" to ::troteRegenerativo,
        "corrida-aceleracoes" to ::aceleracoes,
        // Educativos de técnica
        "corrida-skipping-a" to ::skippingA,
        "corrida-skipping-b" to ::skippingB,
        "corrida-anfersen" to ::anfersen,
        "corrida-dribbling" to ::dribbling,
        "corrida-marcha-a" to ::marchaA,
        "corrida-bounding" to { CardioFuncional.passadasSaltadas() },
        "corrida-deslocamento-lateral" to ::deslocamentoLateral,
        "corrida-cruzado-carioca" to ::carioca,
        "corrida-de-costas" to ::corridaDeCostas,
        "corrida-bracos-no-lugar" to ::bracosNoLugar,
        "corrida-passos-rapidos-cadencia" to ::passosRapidos,
        // Com equipamento
        "corrida-escada-agilidade" to ::escadaAgilidade,
        "corrida-mini-barreiras" to ::miniBarreiras,
        "corrida-corda-de-pular" to { CardioFuncional.cordaDePularAlternada() },
        "corrida-ativacao-gluteo-mini-band" to { Mobilidade.monsterWalk() },
        "corrida-step-up-caixa" to { CardioFuncional.subidaNoStep() },
        "corrida-esteira-inclinada" to ::esteiraInclinada,
        "corrida-treno" to { CardioFuncional.empurrarTreno() },
        // Força e prevenção
        "corrida-panturrilha-unilateral" to ::panturrilhaUnilateral,
        "corrida-elevacao-pelvica-unilateral" to ::elevacaoPelvicaUnilateral,
        "corrida-afundo-bulgaro" to { Calistenia.bulgaro() },
        "corrida-prancha-elevacao-joelho" to ::pranchaElevacaoJoelho,
        "corrida-tibial-na-parede" to ::tibialNaParede,
        "corrida-equilibrio-unipodal" to ::equilibrioUnipodal,
        // Aquecimento dinâmico
        "corrida-balanco-de-perna" to { Mobilidade.balancoPernaFrontal() },
        "corrida-abertura-de-quadril" to { Mobilidade.rotacaoQuadrilEmPe() },
    )

    // =====================================================================================
    // Utilidades (copiadas/adaptadas de CardioFuncional.kt)
    // =====================================================================================

    private const val PIf = PI.toFloat()
    private const val A = Body.ANKLE_Y
    private val FLAT = V3.FWD
    private val RUBBER = 0xFF262F36.toInt()
    private val WALL = 0x553A4752

    private fun sinD(d: Float) = sin(rad(d))
    private fun cosD(d: Float) = cos(rad(d))
    private fun smooth(t: Float): Float { val u = t.coerceIn(0f, 1f); return u * u * (3 - 2 * u) }

    private fun ank(p: V3, pole: V3 = v(0.12, 0, 1), end: V3? = null) = Ik(p, Frame.WORLD, pole, end)

    /** Braço no plano sagital: [ang] positivo = à frente, negativo = atrás (graus a partir de "para baixo"). */
    private fun swingArm(ang: Float, bend: Float, out: Float = 10f): Limb {
        val a = rad(ang)
        val o = rad(out)
        val d = v(sin(o), -cos(a) * cos(o), sin(a) * cos(o)).norm()
        return fk(d, bend)
    }

    /** Braços de corrida: [l] = ângulo do braço esquerdo; o direito faz o oposto. */
    private fun Pose.runArms(l: Float, bend: Float = 88f, bias: Float = 0f): Pose =
        copy(armL = swingArm(bias + l, bend), armR = mirror(swingArm(bias - l, bend)))

    /** Limita a altura do quadril ao alcance das pernas apoiadas nos tornozelos [ankles]. */
    private fun clampHip(want: Float, rx: Float, rz: Float, vararg ankles: V3, reach: Float = 0.855f): Float {
        var y = want
        for ((i, a) in ankles.withIndex()) {
            val sx = rx + if (i == 0) Body.HIP_HALF else -Body.HIP_HALF
            val dx = a.x - sx
            val dz = a.z - rz
            val r2 = reach * reach - dx * dx - dz * dz
            if (r2 > 0) y = minOf(y, a.y + sqrt(r2))
        }
        return y
    }

    // =====================================================================================
    // Molde 1: marcha/corrida no lugar (como na esteira), com parâmetros de ritmo
    // =====================================================================================

    private data class Gait(
        val stride: Float = 0.28f,
        val lift: Float = 0.12f,
        val duty: Float = 0.62f,
        val hipY: Float = 0.93f,
        val bounce: Float = 0f,
        val lean: Float = 3f,
        val armSwing: Float = 18f,
        val armBias: Float = 0f,
        val elbow: Float = 18f,
        val width: Float = 0.1f,
        val floorY: Float = 0f,
        val slope: Float = 0f,
        val heelKick: Float = 0f,
        val kneeDrive: Float = 0f,
        val rootZ: Float = 0f,
        val period: Float = 1.1f,
        val steps: Int = 12,
        val reach: Float = 0.855f,
        val backward: Boolean = false,
        val neckFlex: Float = 0f,
        val pushOff: Float = 1f,
        val swingToe: Float = 0.25f,
    )

    private fun Gait.surf(z: Float) = floorY + z * kotlin.math.tan(rad(slope))

    private fun Gait.ankleAt(p0: Float, sx: Float): Pair<V3, V3> {
        val p = ((p0 % 1f) + 1f) % 1f
        val dirZ = if (backward) -1f else 1f
        val s = stride * dirZ
        val nrm = v(0, cosD(slope), -sinD(slope))
        val along = v(0, sinD(slope), cosD(slope))
        return if (p < duty) {
            val q = p / duty
            val z = rootZ + s * (1 - 2 * q)
            val y = surf(z) + Body.ANKLE_Y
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
        var y = hipY + if (bounce > 0f) -bounce * cos(4 * PIf * (p - duty / 2)) else 0f
        for ((a, sx) in listOf(aL to Body.HIP_HALF, aR to -Body.HIP_HALF)) {
            val dx = a.x - sx
            val dz = a.z - rootZ
            val r2 = reach * reach - dx * dx - dz * dz
            if (r2 > 0) y = minOf(y, a.y + sqrt(r2))
        }
        val arm = -armSwing * cos(2 * PIf * p)
        val pole = v(0.12, 0.1, 1)
        return Pose(root = v(0, y, rootZ), pitch = lean, neckFlex = neckFlex - lean * 0.6f,
            yaw = 4f * cos(2 * PIf * p) * (if (backward) -1f else 1f))
            .copy(
                legL = ank(aL, pole, eL), legR = ank(aR, pole.mirrorX(), eR),
                armL = swingArm(armBias + arm, elbow), armR = mirror(swingArm(armBias - arm, elbow)),
            )
    }

    private fun MotionBuilder.gait(g: Gait, effort: Float = 0.8f, cycles: Int = 1) {
        repeat(cycles) {
            for (i in 0 until g.steps) {
                key(g.pose(i.toFloat() / g.steps), hold = 0f, move = g.period / g.steps, effort = effort, ease = Ease.LINEAR)
            }
        }
    }

    // Ritmos (do mais leve ao mais forte).
    private val WALK = Gait(stride = 0.27f, lift = 0.1f, duty = 0.62f, hipY = Body.HIP_Y - 0.02f, armSwing = 17f, elbow = 16f, period = 1.15f, lean = 2f)
    private val SHUFFLE = Gait(stride = 0.17f, lift = 0.11f, duty = 0.5f, hipY = Body.HIP_Y - 0.04f, bounce = 0.012f,
        armSwing = 15f, elbow = 80f, armBias = 2f, period = 0.86f, lean = 3f, heelKick = 0.05f)
    private val EASY = Gait(stride = 0.22f, lift = 0.14f, duty = 0.45f, hipY = Body.HIP_Y - 0.045f, bounce = 0.02f,
        armSwing = 22f, elbow = 86f, armBias = 3f, period = 0.8f, lean = 4f, heelKick = 0.09f, kneeDrive = 0.03f)
    private val STEADY = Gait(stride = 0.27f, lift = 0.17f, duty = 0.4f, hipY = Body.HIP_Y - 0.05f, bounce = 0.03f,
        armSwing = 28f, elbow = 88f, armBias = 5f, period = 0.72f, lean = 6f, heelKick = 0.15f, kneeDrive = 0.06f)
    private val TEMPO = Gait(stride = 0.31f, lift = 0.2f, duty = 0.37f, hipY = Body.HIP_Y - 0.05f, bounce = 0.035f,
        armSwing = 34f, elbow = 90f, armBias = 6f, period = 0.68f, lean = 7f, heelKick = 0.2f, kneeDrive = 0.08f)
    private val FAST = Gait(stride = 0.36f, lift = 0.22f, duty = 0.33f, hipY = Body.HIP_Y - 0.06f, bounce = 0.04f,
        armSwing = 46f, elbow = 92f, armBias = 9f, period = 0.62f, lean = 10f, heelKick = 0.28f, kneeDrive = 0.13f)
    private val SPRINT = Gait(stride = 0.4f, lift = 0.24f, duty = 0.3f, hipY = Body.HIP_Y - 0.06f, bounce = 0.04f,
        armSwing = 55f, elbow = 92f, armBias = 11f, period = 0.56f, lean = 12f, heelKick = 0.33f, kneeDrive = 0.17f)

    private fun MotionBuilder.runCams() { hidden += View.CIMA }

    /** Caminha 2 ciclos e trota 2 (intervalos para iniciantes). */
    fun caminhadaTrote() = motion(View.LADO) {
        gait(WALK, effort = 0.35f, cycles = 2)
        gait(EASY, effort = 0.6f, cycles = 3)
        runCams()
    }

    fun rodagemLeve() = motion(View.LADO) {
        gait(EASY, effort = 0.6f, cycles = 3)
        runCams()
    }

    /** Longão: mais lento e econômico que a rodagem (passada curta, pouca oscilação). */
    fun longao() = motion(View.LADO) {
        gait(EASY.copy(stride = 0.2f, lift = 0.13f, period = 0.82f, bounce = 0.016f, armSwing = 19f, heelKick = 0.07f), effort = 0.55f, cycles = 3)
        runCams()
    }

    /** Começa leve e termina forte. */
    fun progressiva() = motion(View.LADO) {
        gait(EASY, effort = 0.5f, cycles = 2)
        gait(STEADY, effort = 0.7f, cycles = 2)
        gait(TEMPO, effort = 0.9f, cycles = 2)
        runCams()
    }

    fun ritmoLimiar() = motion(View.LADO) {
        gait(TEMPO, effort = 0.9f, cycles = 3)
        runCams()
    }

    /** Tiro rápido e recuperação caminhando/trotando. */
    fun tiros400() = motion(View.LADO) {
        gait(FAST, effort = 1f, cycles = 3)
        gait(WALK, effort = 0.3f, cycles = 2)
        runCams()
    }

    fun tiros1000() = motion(View.LADO) {
        gait(TEMPO.copy(stride = 0.34f, armSwing = 40f, lean = 8f, period = 0.65f, heelKick = 0.24f), effort = 0.95f, cycles = 3)
        gait(SHUFFLE, effort = 0.35f, cycles = 2)
        runCams()
    }

    /** Fartlek: trote, acelera, trote, acelera curto. */
    fun fartlek() = motion(View.LADO) {
        gait(EASY, effort = 0.55f, cycles = 2)
        gait(FAST, effort = 1f, cycles = 2)
        gait(EASY, effort = 0.55f, cycles = 2)
        gait(TEMPO, effort = 0.85f, cycles = 1)
        runCams()
    }

    private const val HILL = 8f
    private const val HILL_Y = 0.13f

    private fun ramp(): Prop {
        val t = kotlin.math.tan(rad(HILL))
        val z0 = -HILL_Y / t; val z1 = 1.3f
        val y1 = HILL_Y + z1 * t
        val mid = (z0 + z1) / 2
        val len = (z1 - z0) / cosD(HILL)
        val out = mutableListOf<Shape>()
        out += tiltedBox(v(0, HILL_Y + mid * t - 0.015f, mid), v(0.55, 0.015, len / 2), -HILL, 0xFF2E3B2A.toInt())
        for (sx in listOf(-0.55f, 0.55f)) out += Poly(listOf(v(sx, 0, z0), v(sx, 0, z1), v(sx, y1, z1)), 0xFF26321F.toInt())
        return static(out)
    }

    /** Tiros em subida: inclinado a partir dos tornozelos, joelhos altos e braços fortes; pausa curta. */
    fun subidas() = motion(View.LADO) {
        prop(ramp())
        val up = FAST.copy(floorY = HILL_Y, slope = HILL, hipY = Body.HIP_Y + HILL_Y - 0.07f, stride = 0.27f, lean = 13f, kneeDrive = 0.16f,
            heelKick = 0.2f, armSwing = 50f, period = 0.62f)
        gait(up, effort = 1f, cycles = 3)
        gait(WALK.copy(floorY = HILL_Y, slope = HILL, hipY = Body.HIP_Y + HILL_Y - 0.03f, stride = 0.22f, lean = 6f, lift = 0.12f), effort = 0.35f, cycles = 2)
        runCams()
    }

    fun troteRegenerativo() = motion(View.LADO) {
        gait(SHUFFLE, effort = 0.4f, cycles = 3)
        runCams()
    }

    /** Strides: acelera de trote a quase sprint, mantém e desacelera. */
    fun aceleracoes() = motion(View.LADO) {
        gait(EASY, effort = 0.5f, cycles = 1)
        gait(TEMPO, effort = 0.8f, cycles = 1)
        gait(SPRINT, effort = 1f, cycles = 2)
        gait(TEMPO, effort = 0.7f, cycles = 1)
        gait(WALK, effort = 0.3f, cycles = 1)
        runCams()
    }

    fun corridaDeCostas() = motion(View.LADO) {
        gait(Gait(stride = 0.18f, lift = 0.13f, duty = 0.5f, hipY = Body.HIP_Y - 0.06f, bounce = 0.015f, lean = 6f,
            armSwing = 24f, elbow = 86f, period = 0.7f, backward = true, pushOff = 0f, swingToe = 0.35f, neckFlex = 2f), effort = 0.7f, cycles = 3)
        runCams()
    }

    /** Passos curtíssimos e rápidos no lugar (cadência alta). */
    fun passosRapidos() = motion(View.LADO) {
        gait(Gait(stride = 0.1f, lift = 0.1f, duty = 0.42f, hipY = Body.HIP_Y - 0.06f, bounce = 0.012f, lean = 5f,
            armSwing = 30f, elbow = 90f, armBias = 4f, period = 0.34f, heelKick = 0.05f, kneeDrive = 0.04f, swingToe = 0.4f), effort = 0.9f, cycles = 5)
        runCams()
    }

    // ----- Esteira inclinada (cópia do aparelho de CardioFuncional) -----

    private const val DECK = 0.2f

    private fun treadmill(incline: Float): Prop {
        val out = mutableListOf<Shape>()
        val t = kotlin.math.tan(rad(incline))
        fun yAt(z: Float) = DECK + z * t
        val zb = -0.85f; val zf = 0.8f
        val mid = (zb + zf) / 2
        val len = zf - zb
        val c = v(0, yAt(mid) - 0.03f, mid)
        out += tiltedBox(c, v(0.27, 0.03, len / 2 / cosD(incline)), -incline, RUBBER)
        for (sx in listOf(-1f, 1f)) out += tiltedBox(c + v(sx * 0.34f, -0.01f, 0), v(0.07, 0.045, len / 2 / cosD(incline) + 0.03f), -incline, Palette.FRAME)
        out += box(v(-0.4, 0, zb - 0.05f), v(0.4, 0.06, zf + 0.25f), Palette.FRAME)
        out += box(v(-0.38, 0, zf - 0.05f), v(0.38, yAt(zf) + 0.02f, zf + 0.3f), Palette.FRAME)
        for (sx in listOf(-1f, 1f)) {
            val x = sx * 0.37f
            out += Rod(v(x, yAt(zf), zf + 0.12f), v(x, 1.3, zf + 0.02f), 0.028f, Palette.FRAME)
            out += Rod(v(x, 1.15, zf + 0.06f), v(x, 1.15, 0.45), 0.02f, Palette.DARK_METAL)
        }
        out += tiltedBox(v(0, 1.35, zf - 0.02f), v(0.3, 0.015, 0.12), -60f, Palette.PAD)
        out += Rod(v(-0.37, 1.3, zf + 0.02f), v(0.37, 1.3, zf + 0.02f), 0.025f, Palette.FRAME)
        return static(out)
    }

    fun esteiraInclinada() = motion(View.LADO) {
        val inc = 6f
        prop(treadmill(inc))
        gait(STEADY.copy(floorY = DECK, slope = inc, hipY = Body.HIP_Y + DECK - 0.06f, lean = 9f, kneeDrive = 0.09f, stride = 0.25f), effort = 0.85f, cycles = 3)
        runCams()
    }

    // =====================================================================================
    // Molde 2: educativos no lugar (trajetória do tornozelo por fase)
    // =====================================================================================

    /** Trajetória de uma perna: fase 0..1 -> (y, z) do tornozelo relativos ao chão/apoio e direção do pé. */
    private class LegPath(val ground: Float, val swing: (Float) -> Triple<Float, Float, V3>, val groundEnd: V3 = v(0, -0.3, 1).norm())

    private fun LegPath.at(p0: Float): Triple<Float, Float, V3> {
        val p = ((p0 % 1f) + 1f) % 1f
        // Apoio na frente do pé: o tornozelo fica mais alto para a ponta não entrar no chão.
        val up = 0.17f * maxOf(0f, -groundEnd.y)
        return if (p < ground) Triple(A + up, 0f, groundEnd) else swing((p - ground) / (1 - ground)).let { Triple(it.first + up, it.second, it.third) }
    }

    /** Fase em que a perna esquerda está no alto do balanço (para sincronizar os braços). */
    private fun LegPath.peak() = ground + (1 - ground) * 0.5f

    private fun MotionBuilder.drillInPlace(
        path: LegPath, period: Float, cycles: Int = 2, n: Int = 12, drop: Float = 0.03f, hop: Float = 0f,
        pitch: Float = 2f, armAmp: Float = 35f, elbow: Float = 88f, armBias: Float = 0f, width: Float = 0.1f,
        pole: V3 = v(0.1, 0.2, 1), effort: Float = 0.85f, rootZ: Float = -0.03f,
    ) {
        val pk = path.peak()
        // Quadril na altura da perna de apoio quase estendida (apoio na frente do pé).
        val hipY = path.at(0f).first + Body.THIGH + Body.SHIN - 0.005f - drop
        repeat(cycles) {
            for (i in 0 until n) {
                val p = i.toFloat() / n
                val (yl, zl, el) = path.at(p)
                val (yr, zr, er) = path.at(p + 0.5f)
                val aL = v(width, yl, zl); val aR = v(-width, yr, zr)
                val want = hipY + hop * cos(4 * PIf * (p - pk))
                val y = clampHip(want, 0f, rootZ, aL, aR)
                // Braço esquerdo à frente quando o joelho direito está no alto.
                val arm = -armAmp * cos(2 * PIf * (p - pk))
                val pose = Pose(root = v(0, y, rootZ), pitch = pitch, neckFlex = -pitch * 0.5f)
                    .copy(legL = ank(aL, pole, el), legR = ank(aR, pole.mirrorX(), er.mirrorX()))
                    .runArms(arm, elbow, armBias)
                key(pose, hold = 0f, move = period / n, effort = effort, ease = Ease.LINEAR)
            }
        }
        hidden += View.CIMA
    }

    /** Interpolação suave por pontos (u 0..1 dividido igualmente). */
    private fun path(u: Float, pts: List<Triple<Float, Float, V3>>): Triple<Float, Float, V3> {
        val n = pts.size - 1
        val f = (u.coerceIn(0f, 1f) * n)
        val i = minOf(f.toInt(), n - 1)
        val t = smooth(f - i)
        val a = pts[i]; val b = pts[i + 1]
        return Triple(a.first + (b.first - a.first) * t, a.second + (b.second - a.second) * t, (a.third * (1 - t) + b.third * t).norm())
    }

    private val DORSI = v(0, 0.05, 1).norm()
    private val BALL = v(0, -0.35, 1).norm()

    fun skippingA() = motion(View.LADO) {
        val lp = LegPath(0.45f, { u ->
            val s = sin(PIf * u)
            Triple(A + 0.4f * s, 0.2f * s, (DORSI * s + BALL * (1 - s)).norm())
        }, groundEnd = BALL)
        drillInPlace(lp, period = 0.68f, cycles = 4, hop = 0.02f, pitch = 0f, armAmp = 38f)
    }

    fun skippingB() = motion(View.LADO) {
        val pts = listOf(
            Triple(A, 0f, BALL),
            Triple(0.42f, 0.2f, DORSI),
            Triple(0.4f, 0.52f, DORSI),
            Triple(0.2f, 0.28f, v(0, -0.1, 1).norm()),
            Triple(A, 0f, BALL),
        )
        val lp = LegPath(0.4f, { u -> path(u, pts) }, groundEnd = BALL)
        drillInPlace(lp, period = 0.95f, cycles = 4, hop = 0.015f, pitch = -2f, armAmp = 36f)
    }

    /** Anfersen: calcanhar vai ao glúteo, coxa quase vertical. */
    fun anfersen() = motion(View.LADO) {
        val lp = LegPath(0.45f, { u ->
            val s = sin(PIf * u)
            Triple(A + 0.66f * s, -0.22f * s, (v(0, -1, -0.15) * s + BALL * (1 - s)).norm())
        }, groundEnd = BALL)
        drillInPlace(lp, period = 0.56f, cycles = 4, hop = 0.02f, pitch = 5f, armAmp = 30f, pole = v(0.05, -0.4, 1))
    }

    /** Dribbling: tornozelo sobe pouco, pela canela da outra perna, muito rápido. */
    fun dribbling() = motion(View.LADO) {
        val lp = LegPath(0.5f, { u ->
            val s = sin(PIf * u)
            Triple(A + 0.15f * s, -0.03f * s + 0.04f * (u - 0.5f), (v(0, -0.6, 1) * s + BALL * (1 - s)).norm())
        }, groundEnd = BALL)
        drillInPlace(lp, period = 0.42f, cycles = 4, drop = 0.07f, pitch = 4f, armAmp = 22f, elbow = 90f)
    }

    /** Marcha A: sem fase aérea, joelho à altura do quadril, pé em dorsiflexão. */
    fun marchaA() = motion(View.LADO) {
        val lp = LegPath(0.5f, { u ->
            val s = sin(PIf * u)
            Triple(A + 0.44f * s, 0.2f * s, (DORSI * s + FLAT * (1 - s)).norm())
        }, groundEnd = v(0, -0.2, 1).norm())
        drillInPlace(lp, period = 1.5f, cycles = 2, drop = 0.01f, pitch = -1f, armAmp = 40f, elbow = 90f, effort = 0.7f)
    }

    /** Braços no lugar: base dividida, só os braços balançam (ombro relaxado, cotovelo a 90°). */
    fun bracosNoLugar() = motion(View.LADO) {
        val base = Pose(root = v(0, 0.9, -0.03), pitch = 5f, neckFlex = -3f).copy(
            legL = ank(v(0.11, A, 0.2), v(0.1, 0, 1), FLAT),
            legR = ank(v(-0.11, A + 0.04f, -0.25), v(-0.1, 0, 1), v(0, -0.6, 1).norm()),
        )
        repeat(4) {
            key(base.runArms(45f, 90f, 5f), hold = 0f, move = 0.3f, effort = 0.8f, ease = Ease.IN_OUT)
            key(base.runArms(-45f, 90f, 5f), hold = 0f, move = 0.3f, effort = 0.8f, ease = Ease.IN_OUT)
        }
        hidden += View.CIMA
    }

    // =====================================================================================
    // Molde 3: passos (deslocamento com pés plantados em pontos): lateral, cruzado, escada, barreiras
    // =====================================================================================

    private data class Step(val side: Side, val x: Float, val z: Float, val lift: Float = 0.12f, val yaw: Float = 0f)

    private fun MotionBuilder.footwork(
        l0: V3, r0: V3, steps: List<Step>, dt: Float, hipY: Float, pitch: Float,
        arms: (Pose, Side) -> Pose, effort: Float = 0.85f, pole: V3 = v(0.15, 0, 1), rootAhead: Float = 0f,
    ) {
        var l = l0; var r = r0
        var yaw = 0f
        fun build(lp: V3, rp: V3, rx: Float, rz: Float, yw: Float, moving: Side?, lEnd: V3 = FLAT, rEnd: V3 = FLAT): Pose {
            val y = clampHip(hipY, rx, rz, lp, rp)
            val fe = v(sinD(yw) * 0.5f, 0, 1).norm()
            val p = Pose(root = v(rx, y, rz), yaw = yw, twist = -yw * 0.8f, pitch = pitch, neckFlex = -pitch * 0.5f)
                .copy(legL = ank(lp, pole, if (lEnd == FLAT) fe else lEnd), legR = ank(rp, pole.mirrorX(), if (rEnd == FLAT) fe.mirrorX() else rEnd))
            return arms(p, moving ?: Side.L)
        }
        for (st in steps) {
            val from = if (st.side == Side.L) l else r
            val stance = if (st.side == Side.L) r else l
            val to = v(st.x, A, st.z)
            for (f in listOf(0.3f, 0.72f)) {
                val m = from + (to - from) * f + v(0, st.lift * (if (f < 0.5f) 0.85f else 1f), 0)
                val rx = stance.x * 0.55f + m.x * 0.45f
                val rz = stance.z * 0.55f + m.z * 0.45f + rootAhead
                val toeDown = v(0, -0.5, 1).norm()
                val yw = yaw + (st.yaw - yaw) * f
                key(if (st.side == Side.L) build(m, stance, rx, rz, yw, st.side, lEnd = toeDown) else build(stance, m, rx, rz, yw, st.side, rEnd = toeDown),
                    hold = 0f, move = dt, effort = effort, ease = Ease.LINEAR)
            }
            if (st.side == Side.L) l = to else r = to
            yaw = st.yaw
            key(build(l, r, (l.x + r.x) / 2, (l.z + r.z) / 2 + rootAhead, yaw, st.side), hold = 0f, move = dt, effort = effort, ease = Ease.LINEAR)
        }
    }

    /** Braços prontos (postura atlética). */
    private fun readyArms(p: Pose, @Suppress("UNUSED_PARAMETER") s: Side) = p.both(arm = fk(D.dir(40, 18), 85f))

    /** Braços de corrida: o braço oposto ao pé que avança vai à frente. */
    private fun runArmsFor(amp: Float) = { p: Pose, s: Side -> p.runArms(if (s == Side.L) -amp else amp, 88f, 5f) }

    /** Corrida lateral (shuffle): postura atlética, pés não se cruzam; 3 passos para a direita e 3 de volta. */
    fun deslocamentoLateral() = motion(View.FRENTE) {
        val w = 0.2f
        val seq = mutableListOf<Step>()
        var c = 0f
        repeat(3) { c -= 0.34f; seq += Step(Side.R, c - w, 0f, 0.08f); seq += Step(Side.L, c + w * 0.55f, 0f, 0.06f) }
        repeat(3) { c += 0.34f; seq += Step(Side.L, c + w, 0f, 0.08f); seq += Step(Side.R, c - w * 0.55f, 0f, 0.06f) }
        footwork(v(w * 0.55f, A, 0), v(-w * 0.55f, A, 0), seq, dt = 0.1f, hipY = 0.8f, pitch = 18f, arms = ::readyArms, pole = v(0.4, 0, 1))
        hidden += View.CIMA
    }

    /** Carioca: para a direita, a perna esquerda cruza pela frente e depois por trás; quadril gira, ombros de frente. */
    fun carioca() = motion(View.FRENTE) {
        val seq = mutableListOf<Step>()
        var x = 0f
        // Para a direita (-x).
        for (k in 0 until 2) {
            x -= 0.26f; seq += Step(Side.L, x, 0.12f, 0.1f, yaw = -28f)
            x -= 0.26f; seq += Step(Side.R, x, 0f, 0.08f, yaw = 0f)
            x -= 0.26f; seq += Step(Side.L, x, -0.12f, 0.1f, yaw = 28f)
            x -= 0.26f; seq += Step(Side.R, x, 0f, 0.08f, yaw = 0f)
        }
        // Volta para a esquerda (+x): a direita cruza.
        for (k in 0 until 2) {
            x += 0.26f; seq += Step(Side.R, x, 0.12f, 0.1f, yaw = 28f)
            x += 0.26f; seq += Step(Side.L, x, 0f, 0.08f, yaw = 0f)
            x += 0.26f; seq += Step(Side.R, x, -0.12f, 0.1f, yaw = -28f)
            x += 0.26f; seq += Step(Side.L, x, 0f, 0.08f, yaw = 0f)
        }
        footwork(v(0.12, A, 0), v(-0.12, A, 0), seq, dt = 0.11f, hipY = 0.88f, pitch = 6f,
            arms = { p, _ -> p.both(arm = fk(D.dir(65, 88), 20f)) }, pole = v(0.2, 0, 1))
        hidden += View.CIMA
    }

    private const val RUNG = 0.45f

    private fun ladder(n: Int = 6): Prop {
        val out = mutableListOf<Shape>()
        val z0 = 0f; val z1 = n * RUNG
        val col = 0xFFD9B43A.toInt()
        for (sx in listOf(-0.24f, 0.24f)) out += Rod(v(sx, 0.01, z0), v(sx, 0.01, z1), 0.012f, col)
        for (i in 0..n) out += Rod(v(-0.24, 0.01, z0 + i * RUNG), v(0.24, 0.01, z0 + i * RUNG), 0.012f, col)
        return static(out)
    }

    /** Escada: um pé em cada quadrado, rápido, e volta trotando de costas. */
    fun escadaAgilidade() = motion(View.DESTAQUE) {
        prop(ladder())
        val fwd = mutableListOf<Step>()
        var z = 0f
        for (i in 0 until 5) { z = RUNG * (i + 0.5f); fwd += Step(if (i % 2 == 0) Side.L else Side.R, if (i % 2 == 0) 0.07f else -0.07f, z, 0.13f) }
        footwork(v(0.1, A, -0.35), v(-0.1, A, -0.35), fwd, dt = 0.08f, hipY = Body.HIP_Y - 0.08f, pitch = 10f, arms = runArmsFor(35f), rootAhead = 0.02f)
        // Volta de costas, fora da escada (pela lateral esquerda), mais devagar.
        val back = mutableListOf<Step>()
        val zs = listOf(1.35f, 0.7f, 0.05f, -0.35f, -0.35f)
        zs.forEachIndexed { i, zz -> back += Step(if (i % 2 == 0) Side.R else Side.L, if (i % 2 == 0) -0.1f else 0.1f, zz, 0.08f) }
        footwork(v(0.07, A, RUNG * 4.5f), v(-0.07, A, RUNG * 3.5f), back, dt = 0.13f, hipY = Body.HIP_Y - 0.05f, pitch = 4f, arms = runArmsFor(18f), effort = 0.4f)
    }

    private const val HURDLE_GAP = 0.8f
    private const val HURDLE_H = 0.18f

    private fun hurdles(n: Int = 3): Prop {
        val out = mutableListOf<Shape>()
        val col = 0xFFE07A2E.toInt()
        for (i in 0 until n) {
            val z = HURDLE_GAP * (i + 0.5f)
            for (sx in listOf(-0.3f, 0.3f)) out += Rod(v(sx, 0, z), v(sx, HURDLE_H, z), 0.012f, col)
            out += Rod(v(-0.3, HURDLE_H, z), v(0.3, HURDLE_H, z), 0.014f, col)
        }
        return static(out)
    }

    /** Mini barreiras: um apoio entre elas, joelho alto e pé que passa por cima; volta caminhando. */
    fun miniBarreiras() = motion(View.LADO) {
        prop(hurdles())
        val fwd = mutableListOf<Step>()
        for (i in 0 until 4) fwd += Step(if (i % 2 == 0) Side.L else Side.R, if (i % 2 == 0) 0.09f else -0.09f, HURDLE_GAP * i + HURDLE_GAP * 0.5f + HURDLE_GAP * 0.5f, 0.3f)
        footwork(v(0.09, A, -0.2), v(-0.09, A, 0f), fwd, dt = 0.11f, hipY = Body.HIP_Y - 0.04f, pitch = 5f, arms = runArmsFor(40f), rootAhead = 0.03f)
        val back = mutableListOf<Step>()
        // Sai pela lateral esquerda (fora das barreiras), volta andando de costas e entra na posição inicial.
        listOf(Side.L to v(0.62, 0, 2.5), Side.R to v(0.44, 0, 2.7), Side.L to v(0.62, 0, 1.8), Side.R to v(0.44, 0, 1.1),
            Side.L to v(0.62, 0, 0.4), Side.R to v(0.44, 0, -0.1), Side.L to v(0.09, 0, -0.2), Side.R to v(-0.09, 0, 0))
            .forEach { (sd, p) -> back += Step(sd, p.x, p.z, 0.07f) }
        footwork(v(0.09, A, HURDLE_GAP * 3), v(-0.09, A, HURDLE_GAP * 4), back, dt = 0.16f, hipY = Body.HIP_Y - 0.03f, pitch = 2f, arms = runArmsFor(12f), effort = 0.3f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Molde 4: força e prevenção
    // =====================================================================================

    private fun sideWall(x: Float) = static(box(v(x, 0, -0.7), v(x + 0.06f, 2.0, 0.7), WALL))
    private fun backWall(z: Float) = static(box(v(-0.8, 0, z - 0.06f), v(0.8, 2.0, z), WALL))

    /** Em pé só no pé direito, mão esquerda na parede: sobe na ponta do pé e desce devagar. */
    fun panturrilhaUnilateral() = motion(View.LADO) {
        val ballZ = 0.19f
        fun pose(th: Float): Pose {
            val d = v(0, -sinD(th), cosD(th))
            val ankle = v(-0.1, A, ballZ) - d * 0.19f + v(0, 0, 0)
            val a2 = v(ankle.x, A + 0.19f * sinD(th), ballZ - 0.19f * cosD(th))
            return Pose(root = v(-0.05, Body.HIP_Y - 0.01f + 0.19f * sinD(th), a2.z - 0.01f), roll = -2f)
                .copy(legR = ank(a2, v(-0.05, 0, 1), d.norm()))
                .withLeg(Side.L, fk(D.dir(14, -8), 80f))
                .withArm(Side.L, ik(0.5, 1.15, 0.05, pole = v(0.3, -1, -0.5), end = v(0.3, 1, 0.2).norm()))
                .side(Side.R, arm = ik(0.2, 0.08, 0.06, frame = Frame.PELVIS, pole = v(1, 0.2, -0.6), end = v(-0.4, -0.8, 0.3).norm()))
        }
        prop(sideWall(0.6f))
        rep(pose(0f), pose(38f), toEnd = 0.9f, back = 1.6f, holdEnd = 0.5f)
        hidden += View.CIMA
    }

    /** Costas e glúteos na parede, calcanhares à frente: sobe a ponta dos pés e desce. */
    fun tibialNaParede() = motion(View.LADO) {
        val wallZ = -0.42f
        fun pose(toes: Float): Pose {
            val e = v(0, sinD(toes), cosD(toes)).norm()
            return Pose(root = v(0, 0.84, -0.25), pitch = -5f, neckFlex = -2f)
                .both(arm = fk(D.dir(8, 12), 10f))
                .copy(legL = ank(v(0.11, A + 0.01f * sinD(toes), 0.13), v(0.1, 0, 1), e), legR = ank(v(-0.11, A + 0.01f * sinD(toes), 0.13), v(-0.1, 0, 1), e.mirrorX()))
        }
        prop(backWall(wallZ))
        rep(pose(0f), pose(34f), toEnd = 0.7f, back = 1.1f, holdEnd = 0.3f)
        hidden += View.CIMA
    }

    /** Deitado de costas, pé esquerdo no chão e perna direita estendida: sobe o quadril. */
    fun elevacaoPelvicaUnilateral() = motion(View.LADO) {
        val neck = v(0, 0.125, -Body.TORSO)
        fun at(a: Float): Pose {
            val root = neck + v(0, sinD(a), cosD(a)) * Body.TORSO
            return Pose(root = root, pitch = -90f - a, neckFlex = a * 0.9f)
                .copy(legL = ank(v(0.13, A, 0.36), v(0.15, 1, 0.4).norm(), v(0.08, 0, 1).norm()))
                .side(Side.R, leg = fk(D.dir(4, 0), 3f))
                .copy(
                    armL = Ik(v(0.25, 0.04, 0.05), Frame.WORLD, v(0.2, 1, 0).norm(), V3.FWD),
                    armR = Ik(v(-0.25, 0.04, 0.05), Frame.WORLD, v(-0.2, 1, 0).norm(), V3.FWD),
                )
        }
        rep(at(0f), at(28f), toEnd = 1.0f, back = 1.6f, holdEnd = 1.0f)
    }

    /** Prancha alta: leva um joelho em direção ao peito devagar, volta e troca. */
    fun pranchaElevacaoJoelho() = motion(View.LADO) {
        val angle = 15f
        val ankle = v(0, 0.2, -0.78)
        val dir = v(0, sinD(angle), cosD(angle))
        val root = ankle + dir * (Body.THIGH + Body.SHIN)
        val toe = v(0, -0.75, 0.66).norm()
        val plank = Pose(root = root, pitch = 90f - angle, neckFlex = -10f)
            .both(arm = ik(0.26, 0.03, 0.47, pole = v(0.5, 0, -1), end = V3.FWD))
            .copy(legL = ank(v(0.09, 0.2, -0.78), v(0, -1, 0.1), toe), legR = ank(v(-0.09, 0.2, -0.78), v(0, -1, 0.1), toe))
        // Quadril sobe um pouco (giro em torno dos ombros) para o joelho passar sob o tronco.
        val neck = root + v(0, sinD(angle), cosD(angle)) * Body.TORSO
        val a2 = 2f
        val root2 = neck - v(0, sinD(a2), cosD(a2)) * Body.TORSO + v(0, 0.02, 0)
        val knee = plank.copy(root = root2, pitch = 90f - a2, flex = 6f, legR = ank(v(-0.1, 0.28, 0.12), v(0, 0, 1), v(0, -1, 0.3).norm()))
        alternate(plank, knee, toA = 0.9f, back = 0.9f, holdA = 0.5f, holdNeutral = 0.2f)
        hidden += View.CIMA
    }

    /** Equilíbrio no pé direito, joelho esquerdo à altura do quadril, braços de corrida. */
    fun equilibrioUnipodal() = motion(View.DESTAQUE) {
        fun pose(roll: Float, lean: Float) = Pose(root = v(-0.06, Body.HIP_Y - 0.03f, -0.01), roll = roll, pitch = lean)
            .copy(legR = ank(v(-0.1, A, 0.0), v(-0.1, 0, 1), FLAT))
            .withLeg(Side.L, fk(D.dir(88, 0), 92f))
            .runArms(-38f, 88f, 4f)
        val stand = Pose(root = v(0, Body.HIP_Y - 0.01f, 0))
            .copy(legR = ank(v(-0.1, A, 0.0), v(-0.1, 0, 1), FLAT))
            .withLeg(Side.L, fk(D.dir(3, 0), 4f))
            .runArms(-5f, 20f)
        key(stand, hold = 0.4f, move = 0.8f, effort = 0.2f)
        key(pose(0f, 2f), hold = 0.6f, move = 0.6f, effort = 0.8f)
        key(pose(2.5f, 3f), hold = 0.1f, move = 0.6f, effort = 0.9f)
        key(pose(-2f, 1f), hold = 0.1f, move = 0.6f, effort = 0.9f)
        key(pose(0f, 2f), hold = 0.6f, move = 0.9f, effort = 0.8f)
    }
}
