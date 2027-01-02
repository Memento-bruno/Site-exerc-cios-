package br.com.rumoaos5km.motion.equipment

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Ellipsoid
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Mannequin
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.library.both
import br.com.rumoaos5km.motion.library.foot
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.v
import kotlin.math.cos
import kotlin.math.sin

/*
 * Aparelhos da academia em 3D, no mesmo estilo (e com o mesmo motor) do boneco das animações.
 * Cada equipamento do catálogo tem um modelo: no `when` abaixo ou, pelo nome, em [byName] (para
 * equipamentos que chegam por outro PR). O teste EquipmentModelsTest falha se algum sair vazio.
 *
 * Medidas em metros, y = 0 é o chão, z = frente de quem usa o aparelho, x = lado esquerdo.
 * A câmera 3/4 olha da frente-direita: deixe o que identifica o aparelho virado para +z.
 */
object EquipmentModels {

    /** Formas do aparelho, paradas no mundo. */
    fun of(e: Equipment): List<Shape> = cache.getOrPut(e) { build(e).map(::recolor) }

    /**
     * Sem o boneco na frente, estofado e estrutura escuros somem no fundo da tela: aqui eles ficam
     * um tom mais claros (azul-marinho do app no estofado).
     */
    private fun recolor(s: Shape): Shape {
        fun c(x: Int) = when (x) {
            Palette.PAD -> PAD
            Palette.FRAME -> FRAME
            else -> x
        }
        return when (s) {
            is Box -> if (c(s.color) == s.color) s else Box(s.center, s.axes, s.half, c(s.color))
            is Rod -> if (c(s.color) == s.color) s else Rod(s.a, s.b, s.radius, c(s.color))
            is Ellipsoid -> if (c(s.color) == s.color) s else Ellipsoid(s.center, s.axes, s.radii, c(s.color), s.tag, s.seeThrough)
            else -> s
        }
    }

    private val cache = HashMap<Equipment, List<Shape>>()

    @Suppress("REDUNDANT_ELSE_IN_WHEN")
    private fun build(e: Equipment): List<Shape> = when (e) {
        Equipment.PESO_CORPORAL -> bodyweight()

        // ------------------------------------------------ Pesos livres
        Equipment.BARRA -> Gear.bar(v(0, 0.225, 0), V3.LEFT, 2.2f, plates = 2)
        Equipment.BARRA_W -> ezBar()
        Equipment.BARRA_HEXAGONAL -> hexBar()
        Equipment.HALTER -> dumbbellPair()
        Equipment.KETTLEBELL -> kettlebell(v(0, 0, 0), 1f) + kettlebell(v(0.32, 0, -0.1), 0.8f)
        Equipment.ANILHA -> plates()
        Equipment.MEDICINE_BALL -> medBall()
        Equipment.SLAM_BALL -> slamBall()
        Equipment.LANDMINE -> landmine()

        // ------------------------------------------------ Máquinas
        Equipment.SMITH -> smith()
        Equipment.LEG_PRESS_45 -> legPress45()
        Equipment.LEG_PRESS_HORIZONTAL -> legPressHorizontal()
        Equipment.HACK -> hack()
        Equipment.CADEIRA_EXTENSORA -> legExtension()
        Equipment.MESA_FLEXORA -> lyingCurl()
        Equipment.CADEIRA_FLEXORA -> seatedCurl()
        Equipment.FLEXORA_EM_PE -> standingCurl()
        Equipment.CADEIRA_ADUTORA -> hipMachine(padsInside = true)
        Equipment.CADEIRA_ABDUTORA -> hipMachine(padsInside = false)
        Equipment.GLUTEO_MAQUINA -> gluteKickback()
        Equipment.HIP_THRUST_MAQUINA -> hipThrust()
        Equipment.PANTURRILHA_EM_PE -> standingCalf()
        Equipment.PANTURRILHA_SENTADO -> seatedCalf()
        Equipment.PEC_DECK -> pecDeck()
        Equipment.SUPINO_MAQUINA -> pressMachine(handleY = 1.05f, handleZ = 0.42f, upright = true)
        Equipment.DESENVOLVIMENTO_MAQUINA -> pressMachine(handleY = 1.35f, handleZ = 0.08f, upright = false)
        Equipment.ELEVACAO_LATERAL_MAQUINA -> lateralRaise()
        Equipment.REMADA_MAQUINA -> rowMachine()
        Equipment.PULLDOWN_MAQUINA -> leverPulldown()
        Equipment.BICEPS_MAQUINA -> bicepsMachine()
        Equipment.TRICEPS_MAQUINA -> tricepsMachine()
        Equipment.ABDOMINAL_MAQUINA -> abMachine()
        Equipment.LOMBAR_MAQUINA -> backExtensionMachine()
        Equipment.GRAVITRON -> gravitron()

        // ------------------------------------------------ Polias
        Equipment.CROSSOVER -> crossover()
        Equipment.PUXADOR_ALTO -> latPulldown()
        Equipment.REMADA_BAIXA -> seatedCableRow()
        Equipment.POLIA -> singlePulley()

        // ------------------------------------------------ Bancos e estações
        Equipment.BANCO_RETO -> Gear.flatBench(length = 1.2f).list
        Equipment.BANCO_INCLINADO -> Gear.inclineBench(seat = v(0, 0.45, 0.2), angle = 38f).list
        Equipment.BANCO_DECLINADO -> declineBench()
        Equipment.BANCO_SCOTT -> preacherBench()
        Equipment.BANCO_ROMANO -> romanChair()
        Equipment.RACK -> Gear.rack(z = -0.3f).list + Gear.bar(v(0, 1.38, 0.3), V3.LEFT, 2.2f, plates = 1)
        Equipment.BARRA_FIXA -> pullUpStation()
        Equipment.PARALELAS -> Gear.parallels().list + feet(0.27f, 0.9f)
        Equipment.ESPALDAR -> wallBars()

        // ------------------------------------------------ Acessórios
        Equipment.ARGOLAS -> rings()
        Equipment.TRX -> suspension()
        Equipment.ELASTICO -> bandLoop(v(0, 0.5, 0), 0.5f, 0.09f, 5f)
        Equipment.MINI_BAND -> miniBands()
        Equipment.BOLA_SUICA -> listOf(sphere(v(0, 0.33, 0), 0.33f, BALL_BLUE))
        Equipment.BOSU -> bosu()
        Equipment.CAIXA -> plyoBox()
        Equipment.CORDA_NAVAL -> battleRope()
        Equipment.CORDA_PULAR -> jumpRope()
        Equipment.ROLO_ESPUMA -> listOf(capsule(v(0.4, 0.075, 0), v(-0.4, 0.075, 0), 0.075f, FOAM, extra = 0f))
        Equipment.RODA_ABDOMINAL -> abWheel()
        Equipment.COLCHONETE -> listOf(box(v(-0.3, 0, -0.75), v(0.3, 0.02, 0.9), MAT), capsule(v(0.3, 0.07, -0.82), v(-0.3, 0.07, -0.82), 0.07f, MAT, extra = 0f))
        Equipment.BASTAO -> listOf(Rod(v(-0.8, 0.03, 0.05), v(0.8, 0.03, -0.05), 0.016f, Palette.WOOD))
        Equipment.TRENO -> sled()
        Equipment.PARALETTES -> parallettes()

        // ------------------------------------------------ Cárdio
        Equipment.ESTEIRA -> treadmill()
        Equipment.BICICLETA -> bike(spin = false)
        Equipment.BIKE_SPINNING -> bike(spin = true)
        Equipment.ELIPTICO -> elliptical()
        Equipment.REMO_ERGOMETRO -> rower()
        Equipment.ESCADA -> stairClimber()
        Equipment.AIR_BIKE -> airBike()
        Equipment.SKI_ERG -> skiErg()
        else -> byName[e.name]?.invoke().orEmpty()
    }

    /**
     * Modelos por nome do enum, para equipamentos do PR de esportes e lutas (PAREDE e o tipo ESPORTE).
     * Quando os dois PRs estiverem juntos, pode mover cada um para o `when`.
     */
    val byName: Map<String, () -> List<Shape>> = mapOf(
        "PAREDE" to ::wall,
        "CONES" to ::cones,
        "ESCADA_AGILIDADE" to ::agilityLadder,
        "MINI_BARREIRAS" to ::miniHurdles,
        "BOLA_FUTEBOL_AMERICANO" to ::americanFootball,
        "BOLA_BASQUETE" to ::basketball,
        "CESTA" to ::hoop,
        "BOLA_FUTEBOL" to ::soccerBall,
        "GOL" to ::goal,
        "BOLA_TENIS" to ::tennis,
        "SACO_PANCADA" to ::heavyBag,
        "LUVAS_BOXE" to ::boxingGloves,
        "BONECO_GRAPPLING" to ::grapplingDummy,
        "KIMONO" to ::kimono,
    )

    /** Mesmo que [of], pelo nome (prévia e testes dos modelos de [byName]). */
    fun ofName(name: String): List<Shape> = byName[name]?.invoke().orEmpty().map(::recolor)

    // ================================================================ Cores extras

    private val BALL_BLUE = 0xFF3A6E8F.toInt()
    private val FOAM = 0xFF2F5D7A.toInt()
    private val RED = Palette.PRIMARY
    private val SCREEN = 0xFF0E2A3B.toInt()
    private val RUBBER = 0xFF27323B.toInt()
    private val PAD = 0xFF24506E.toInt()
    private val FRAME = 0xFF55636F.toInt()
    private val MAT = 0xFF2A4A60.toInt()

    // ================================================================ Peças

    private fun tube(a: V3, b: V3, r: Float = 0.028f, color: Int = Palette.FRAME) = Rod(a, b, r, color)
    private fun bar(a: V3, b: V3, r: Float = 0.016f) = Rod(a, b, r, Palette.METAL)
    private fun post(x: Number, z: Number, h: Number, r: Float = 0.032f) = tube(v(x, 0, z), v(x, h, z), r)

    /** Caixa esticada de [a] até [b] (estofado, tampo, trilho), com largura [w] em x e espessura [t]. */
    private fun slab(a: V3, b: V3, w: Float, t: Float, color: Int = Palette.PAD, side: V3 = V3.LEFT): Box {
        val d = b - a
        val z = d.norm()
        val x = (side - z * (side dot z)).norm()
        val y = z cross x
        return Box((a + b) * 0.5f, Rot(x, y, z), v(w / 2, t / 2, d.len() / 2), color)
    }

    /** Rolo estofado ao longo de x. */
    private fun roller(c: V3, len: Float = 0.34f, r: Float = 0.055f) =
        capsule(c + V3.LEFT * (len / 2), c - V3.LEFT * (len / 2), r, Palette.PAD, extra = 0f)

    /** Pegador (manopla) de [a] a [b], com borracha. */
    private fun grip(a: V3, b: V3) = listOf(bar(a, b, 0.014f), Rod(lerpV(a, b, 0.2f), lerpV(a, b, 0.8f), 0.02f, RUBBER))

    /** Torre de placas com cobertura, centrada no chão em [c]. */
    private fun stack(c: V3, h: Float = 1.9f, pulleyFront: Boolean = true): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(c + v(-0.2, 0, -0.14), c + v(0.2, 0.05, 0.14), Palette.FRAME)
        for (x in listOf(-0.17f, 0.17f)) out += tube(c + v(x, 0, 0), c + v(x, h, 0), 0.03f)
        out += box(c + v(-0.2, h - 0.06, -0.14), c + v(0.2, h, 0.14), Palette.FRAME)
        for (i in 0 until 9) {
            val y = 0.08f + i * 0.055f
            out += box(c + v(-0.13, y, -0.08), c + v(0.13, y + 0.045, 0.08), if (i == 8) RED else Palette.PLATE)
        }
        out += bar(c + v(0, 0.6, 0), c + v(0, h - 0.06, 0), 0.01f)
        if (pulleyFront) out += sphere(c + v(0, h + 0.02, 0.1), 0.05f, Palette.DARK_METAL)
        return out
    }

    /** Base em U no chão (pés de máquina). */
    private fun base(x0: Float, x1: Float, z0: Float, z1: Float): List<Shape> = listOf(
        box(v(x0, 0, z0), v(x1, 0.05, z0 + 0.08), Palette.FRAME),
        box(v(x0, 0, z1 - 0.08), v(x1, 0.05, z1), Palette.FRAME),
        box(v((x0 + x1) / 2 - 0.05, 0, z0), v((x0 + x1) / 2 + 0.05, 0.05, z1), Palette.FRAME),
    )

    /** Assento (centro do tampo em [c]) com coluna até o chão. */
    private fun seat(c: V3, w: Float = 0.36f, d: Float = 0.38f): List<Shape> = listOf(
        box(c + v(-w / 2, -0.05, -d / 2), c + v(w / 2, 0.03, d / 2), Palette.PAD),
        tube(v(c.x, 0.05, c.z), c + v(0, -0.05, 0), 0.035f),
    )

    /** Encosto que sobe de [bottom] com [tiltDeg] graus para trás da vertical. */
    private fun backrest(bottom: V3, len: Float = 0.62f, tiltDeg: Float = 12f, w: Float = 0.34f): List<Shape> {
        val t = Math.toRadians(tiltDeg.toDouble())
        val top = bottom + v(0, len * cos(t), -len * sin(t))
        return listOf(slab(bottom, top, w, 0.08f), tube(bottom + v(0, 0.1, -0.06), v(bottom.x, 0.05, bottom.z - 0.06), 0.03f))
    }

    private fun lerpV(a: V3, b: V3, t: Float) = a + (b - a) * t

    private fun plate(c: V3, axis: V3, r: Float, color: Int = Palette.PLATE_RIM): List<Shape> = listOf(
        disc(c, axis, r, 0.045f, color, seeThrough = false),
        disc(c + axis.norm() * 0.024f, axis, r * 0.35f, 0.01f, Palette.PLATE, seeThrough = false),
        disc(c + axis.norm() * 0.03f, axis, 0.03f, 0.01f, Palette.METAL, seeThrough = false),
    )

    private fun feet(halfWidth: Float, length: Float): List<Shape> =
        listOf(-halfWidth, halfWidth).map { x -> box(v(x - 0.05, 0, -length / 2), v(x + 0.05, 0.04, length / 2), Palette.FRAME) }

    // ================================================================ Sem equipamento

    private fun bodyweight(): List<Shape> {
        val pose = Pose().both(leg = foot(0.13, 0.0))
        return Mannequin.parts(Rig.solve(pose)).map { it.shape }
    }

    // ================================================================ Pesos livres

    private fun ezBar(): List<Shape> {
        val pts = listOf(
            v(-0.62, 0, 0), v(-0.3, 0, 0), v(-0.22, 0, 0.05), v(-0.13, 0, -0.02), v(-0.05, 0, 0.03),
            v(0.05, 0, 0.03), v(0.13, 0, -0.02), v(0.22, 0, 0.05), v(0.3, 0, 0), v(0.62, 0, 0),
        ).map { it + v(0, 0.16, 0) }
        val out = mutableListOf<Shape>()
        for (i in 0 until pts.size - 1) out += bar(pts[i], pts[i + 1], 0.014f)
        for (s in listOf(-1f, 1f)) {
            out += plate(v(s * 0.42f, 0.16f, 0f), V3.LEFT * s, 0.16f)
            out += plate(v(s * 0.47f, 0.16f, 0f), V3.LEFT * s, 0.12f, Palette.PLATE)
            out += Rod(v(s * 0.36f, 0.16f, 0f), v(s * 0.37f, 0.16f, 0f), 0.025f, Palette.DARK_METAL)
        }
        return out
    }

    private fun hexBar(): List<Shape> {
        val out = mutableListOf<Shape>()
        val y = 0.225f
        val r = 0.36f
        val hex = (0 until 6).map { i -> val a = Math.PI / 3 * i; v(cos(a) * r, y, sin(a) * r * 0.85) }
        for (i in 0 until 6) out += bar(hex[i], hex[(i + 1) % 6], 0.018f)
        for (s in listOf(-1f, 1f)) {
            out += grip(v(s * 0.26f, y, -0.11f), v(s * 0.26f, y, 0.11f))
            out += bar(v(s * r, y, 0f), v(s * 1.0f, y, 0f), 0.022f)
            out += plate(v(s * 0.62f, y, 0f), V3.LEFT * s, 0.225f)
            out += plate(v(s * 0.67f, y, 0f), V3.LEFT * s, 0.18f, Palette.PLATE)
        }
        return out
    }

    private fun dumbbellPair(): List<Shape> {
        val out = mutableListOf<Shape>()
        // Suporte baixo com dois pares.
        out += box(v(-0.45, 0.32, -0.2), v(0.45, 0.36, 0.2), Palette.FRAME)
        for (x in listOf(-0.42f, 0.42f)) for (z in listOf(-0.17f, 0.17f)) out += post(x, z, 0.32, 0.02f)
        out += Gear.dumbbell(v(-0.2, 0.43, 0), V3.FWD, 1.05f)
        out += Gear.dumbbell(v(0.2, 0.43, 0), V3.FWD, 1.05f)
        out += Gear.dumbbell(v(-0.05, 0.065, 0.32), V3.LEFT, 1f)
        return out
    }

    private fun kettlebell(at: V3, s: Float): List<Shape> {
        val c = at + v(0, 0.12 * s, 0)
        val out = mutableListOf<Shape>(sphere(c, 0.12f * s, Palette.BELL), disc(at + v(0, 0.015, 0), V3.UP, 0.08f * s, 0.03f, Palette.BELL, seeThrough = false))
        val hx = 0.065f * s
        val h0 = c.y + 0.07f * s; val h1 = c.y + 0.2f * s
        out += Rod(v(at.x - hx, h0, at.z), v(at.x - hx * 0.9f, h1, at.z), 0.016f * s, Palette.BELL)
        out += Rod(v(at.x + hx, h0, at.z), v(at.x + hx * 0.9f, h1, at.z), 0.016f * s, Palette.BELL)
        out += Rod(v(at.x - hx * 0.9f, h1, at.z), v(at.x + hx * 0.9f, h1, at.z), 0.016f * s, Palette.BELL)
        return out
    }

    private fun plates(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += plate(v(0, 0.225, 0), V3.FWD, 0.225f)
        // Pilha deitada ao lado.
        for (i in 0 until 3) {
            val r = 0.19f - i * 0.03f
            out += disc(v(0.48, 0.025 + i * 0.045, 0.1), V3.UP, r, 0.04f, if (i % 2 == 0) Palette.PLATE_RIM else Palette.PLATE, seeThrough = false)
        }
        out += disc(v(0.48, 0.16, 0.1), V3.UP, 0.03f, 0.01f, Palette.METAL, seeThrough = false)
        return out
    }

    private fun medBall(): List<Shape> = listOf(
        sphere(v(0, 0.17, 0), 0.17f, Palette.BALL),
        disc(v(0, 0.17, 0), V3.UP, 0.172f, 0.025f, 0xFF3A2620.toInt(), seeThrough = false),
    )

    private fun slamBall(): List<Shape> = listOf(
        sphere(v(0, 0.19, 0), 0.19f, RUBBER),
        disc(v(0, 0.19, 0), V3.FWD, 0.192f, 0.02f, Palette.DARK_METAL, seeThrough = false),
        disc(v(0, 0.19, 0), V3.LEFT, 0.192f, 0.02f, Palette.DARK_METAL, seeThrough = false),
    )

    private fun landmine(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.25, 0, -0.95), v(0.25, 0.03, -0.55), Palette.FRAME)
        out += sphere(v(0, 0.1, -0.75), 0.06f, Palette.DARK_METAL)
        val end = v(0, 0.55, 0.85)
        out += bar(v(0, 0.1, -0.75), end, 0.018f)
        out += plate(lerpV(v(0, 0.1, -0.75), end, 0.82f), (end - v(0, 0.1, -0.75)).norm(), 0.2f)
        return out
    }

    // ================================================================ Máquinas

    private fun smith(): List<Shape> {
        val out = mutableListOf<Shape>()
        val w = 0.75f
        for (x in listOf(-w, w)) {
            out += box(v(x - 0.05, 0, -0.5), v(x + 0.05, 0.05, 0.5), Palette.FRAME)
            out += post(x, 0, 2.2, 0.035f)
            out += tube(v(x - 0.06, 0.05, 0), v(x - 0.06, 2.2, 0), 0.012f, Palette.METAL)
        }
        out += tube(v(-w, 2.2, 0), v(w, 2.2, 0), 0.035f)
        out += Gear.bar(v(0, 1.25, 0.04), V3.LEFT, 2.0f, plates = 1)
        for (x in listOf(-w + 0.06f, w - 0.06f)) out += box(v(x - 0.04, 1.2, 0), v(x + 0.04, 1.3, 0.08), Palette.DARK_METAL)
        out += box(v(-w, 0.0, -0.5), v(w, 0.02, -0.42), Palette.FRAME)
        return out
    }

    private fun legPress45(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.35, 0, -0.9), v(0.35, 0.06, 1.2), Palette.FRAME)
        // Assento baixo e encosto bem reclinado.
        out += slab(v(0, 0.42, -0.35), v(0, 0.36, 0.05), 0.42f, 0.09f)
        out += slab(v(0, 0.45, -0.42), v(0, 1.0, -0.95), 0.42f, 0.09f)
        out += tube(v(0, 0.06, -0.3), v(0, 0.36, -0.3), 0.04f)
        out += tube(v(0, 0.06, -0.85), v(0, 0.85, -0.85), 0.04f)
        for (x in listOf(-0.2f, 0.2f)) out += grip(v(x * 1.35f, 0.5, -0.3), v(x * 1.35f, 0.5, -0.05))
        // Trilhos a 45°.
        val r0 = v(0, 0.35, 0.1); val r1 = v(0, 1.75, 1.5)
        for (x in listOf(-0.3f, 0.3f)) out += tube(r0 + v(x, 0, 0), r1 + v(x, 0, 0), 0.035f, Palette.METAL)
        out += post(-0.3, 1.2, 1.35, 0.04f); out += post(0.3, 1.2, 1.35, 0.04f)
        // Plataforma dos pés (perpendicular aos trilhos) e pinos de anilha.
        val p = lerpV(r0, r1, 0.35f)
        val along = (r1 - r0).norm()
        val up = v(0, along.z, -along.y)
        out += slab(p - up * 0.28f, p + up * 0.32f, 0.62f, 0.05f, Palette.DARK_METAL)
        for (x in listOf(-0.42f, 0.42f)) {
            val peg = p + along * 0.15f + v(x * 0.75f, 0, 0)
            out += bar(peg, peg + v(x * 0.45f, 0, 0), 0.02f)
            out += plate(peg + v(x * 0.2f, 0, 0), V3.LEFT, 0.225f)
        }
        return out
    }

    private fun legPressHorizontal(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.3, 0, -0.8), v(0.3, 0.06, 1.0), Palette.FRAME)
        out += seat(v(0, 0.48, -0.25))
        out += backrest(v(0, 0.55, -0.48), 0.6f, 28f)
        out += slab(v(0, 0.3, 0.75), v(0, 1.05, 0.68), 0.55f, 0.05f, Palette.DARK_METAL)
        out += tube(v(0, 0.06, 0.82), v(0, 0.6, 0.82), 0.04f)
        for (x in listOf(-0.24f, 0.24f)) out += grip(v(x, 0.5, -0.35), v(x, 0.5, -0.1))
        out += stack(v(0.65, 0, 0.1))
        out += Cable(v(0.65, 1.92, 0.2), v(0.1, 0.65, 0.72))
        return out
    }

    private fun hack(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.4, 0, -0.9), v(0.4, 0.06, 0.8), Palette.FRAME)
        // Plataforma inclinada na frente e encosto a ~45° atrás.
        out += slab(v(0, 0.12, 0.6), v(0, 0.3, 0.15), 0.62f, 0.05f, Palette.DARK_METAL)
        val b0 = v(0, 0.5, -0.05); val b1 = v(0, 1.4, -0.75)
        for (x in listOf(-0.32f, 0.32f)) out += tube(v(x, 0.1, 0.1), v(x, 2.0, -1.1), 0.035f, Palette.METAL)
        out += slab(b0, b1, 0.36f, 0.09f)
        for (x in listOf(-0.15f, 0.15f)) out += capsule(b1 + v(x, 0.08, 0.05), b1 + v(x, 0.0, 0.25), 0.055f, Palette.PAD, extra = 0f)
        for (x in listOf(-0.36f, 0.36f)) out += plate(b1 + v(x * 1.25f, -0.1, 0.05), V3.LEFT, 0.2f)
        out += post(-0.32, -1.05, 1.9, 0.035f); out += post(0.32, -1.05, 1.9, 0.035f)
        return out
    }

    private fun legExtension(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.35f, 0.35f, -0.6f, 0.6f)
        out += seat(v(0, 0.52, 0.05))
        out += backrest(v(0, 0.58, -0.17), 0.62f, 8f)
        for (x in listOf(-0.24f, 0.24f)) out += grip(v(x, 0.55, -0.05), v(x, 0.55, 0.18))
        // Alavanca no joelho com rolo na canela.
        val pivot = v(0.23, 0.52, 0.25)
        out += sphere(pivot, 0.05f, RED)
        out += tube(pivot, v(0.23, 0.2, 0.42), 0.025f)
        out += tube(v(0.23, 0.2, 0.42), v(-0.18, 0.2, 0.42), 0.02f)
        out += roller(v(0, 0.2, 0.42))
        out += roller(v(0, 0.58, 0.28), 0.32f, 0.045f)
        out += stack(v(0.55, 0, -0.35))
        return out
    }

    private fun lyingCurl(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.3f, 0.3f, -0.85f, 0.75f)
        // Banco deitado com quebra no quadril (cabeça em -z).
        out += slab(v(0, 0.72, -0.8), v(0, 0.82, -0.1), 0.34f, 0.09f)
        out += slab(v(0, 0.82, -0.1), v(0, 0.76, 0.35), 0.34f, 0.09f)
        out += tube(v(0, 0.05, -0.5), v(0, 0.72, -0.5), 0.035f)
        out += tube(v(0, 0.05, 0.2), v(0, 0.75, 0.2), 0.035f)
        for (x in listOf(-0.22f, 0.22f)) out += grip(v(x, 0.78, -0.75), v(x, 0.78, -0.55))
        val pivot = v(0.22, 0.8, 0.42)
        out += sphere(pivot, 0.05f, RED)
        out += tube(pivot, v(0.22, 0.9, 0.68), 0.025f)
        out += roller(v(0, 0.9, 0.68))
        out += stack(v(0.6, 0, 0.45))
        return out
    }

    private fun seatedCurl(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.35f, 0.35f, -0.6f, 0.65f)
        out += seat(v(0, 0.5, 0.0))
        out += backrest(v(0, 0.56, -0.22), 0.62f, 15f)
        // Apoio de coxa por cima e rolo sob a panturrilha.
        out += roller(v(0, 0.7, 0.2), 0.36f, 0.055f)
        out += tube(v(0.24, 0.7, 0.2), v(0.24, 0.52, 0.0), 0.02f)
        val pivot = v(0.24, 0.5, 0.26)
        out += sphere(pivot, 0.05f, RED)
        out += tube(pivot, v(0.24, 0.45, 0.6), 0.025f)
        out += roller(v(0, 0.45, 0.6))
        out += stack(v(0.6, 0, -0.35))
        return out
    }

    private fun standingCurl(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.3f, 0.3f, -0.4f, 0.5f)
        out += box(v(-0.2, 0.05, 0.0), v(0.05, 0.1, 0.35), Palette.DARK_METAL)
        out += post(0, -0.25, 1.35, 0.04f)
        out += slab(v(0, 0.95, -0.15), v(0, 1.35, -0.2), 0.32f, 0.08f) // peito
        out += roller(v(0.12, 0.55, -0.12), 0.18f, 0.05f) // joelho
        for (x in listOf(-0.22f, 0.22f)) out += grip(v(x, 1.3, -0.15), v(x, 1.3, 0.05))
        val pivot = v(0.24, 0.55, -0.2)
        out += sphere(pivot, 0.05f, RED)
        out += tube(pivot, v(0.24, 0.2, -0.32), 0.025f)
        out += roller(v(0.12, 0.2, -0.32), 0.24f, 0.05f)
        out += stack(v(0.55, 0, -0.2))
        return out
    }

    private fun hipMachine(padsInside: Boolean): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.45f, 0.45f, -0.6f, 0.7f)
        out += seat(v(0, 0.5, 0.05), 0.4f, 0.42f)
        out += backrest(v(0, 0.56, -0.2), 0.65f, 25f)
        val open = if (padsInside) 0.28f else 0.2f
        for (s in listOf(-1f, 1f)) {
            val pivot = v(s * 0.1f, 0.45f, 0.2f)
            val knee = v(s * open, 0.58f, 0.52f)
            out += sphere(pivot, 0.04f, RED)
            out += tube(pivot, knee + v(0, -0.12, 0), 0.025f)
            val padX = if (padsInside) knee.x - s * 0.06f else knee.x + s * 0.06f
            out += slab(v(padX, 0.52, 0.32), v(padX, 0.52, 0.62), 0.05f, 0.14f, Palette.PAD, side = V3.UP)
            out += box(v(s * (open + 0.05f) - 0.06f, 0.2, 0.55), v(s * (open + 0.05f) + 0.06f, 0.23, 0.7), Palette.DARK_METAL)
        }
        for (x in listOf(-0.26f, 0.26f)) out += grip(v(x, 0.55, -0.1), v(x, 0.55, 0.12))
        out += stack(v(0, 0, -0.75))
        return out
    }

    private fun gluteKickback(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.35f, 0.35f, -0.7f, 0.6f)
        out += slab(v(0, 0.45, -0.1), v(0, 0.45, 0.25), 0.36f, 0.08f) // joelhos
        out += slab(v(0, 0.95, 0.15), v(0, 1.15, 0.45), 0.34f, 0.08f) // peito
        out += tube(v(0, 0.05, 0.3), v(0, 1.0, 0.3), 0.04f)
        for (x in listOf(-0.25f, 0.25f)) out += grip(v(x, 1.15, 0.45), v(x, 1.15, 0.62))
        val pivot = v(0.25, 0.5, -0.15)
        out += sphere(pivot, 0.05f, RED)
        out += tube(pivot, v(0.25, 0.85, -0.6), 0.025f)
        out += slab(v(0.05, 0.75, -0.55), v(0.05, 0.95, -0.65), 0.28f, 0.03f, Palette.DARK_METAL)
        out += stack(v(0.6, 0, 0.0))
        return out
    }

    private fun hipThrust(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.45, 0, -0.7), v(0.45, 0.08, 0.8), Palette.FRAME)
        out += slab(v(0, 0.45, -0.55), v(0, 0.5, -0.2), 0.5f, 0.09f) // apoio das costas
        out += tube(v(0, 0.08, -0.4), v(0, 0.45, -0.4), 0.04f)
        out += box(v(-0.35, 0.08, 0.3), v(0.35, 0.12, 0.75), Palette.DARK_METAL) // pés
        // Almofada do quadril presa em braços.
        out += slab(v(0, 0.62, -0.02), v(0, 0.62, 0.2), 0.5f, 0.07f)
        for (s in listOf(-1f, 1f)) {
            out += sphere(v(s * 0.4f, 0.35f, -0.35f), 0.05f, RED)
            out += tube(v(s * 0.4f, 0.35f, -0.35f), v(s * 0.3f, 0.62f, 0.1f), 0.025f)
            out += bar(v(s * 0.4f, 0.35f, -0.35f), v(s * 0.75f, 0.35f, -0.35f), 0.02f)
            out += plate(v(s * 0.6f, 0.35f, -0.35f), V3.LEFT, 0.2f)
        }
        return out
    }

    private fun standingCalf(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.4f, 0.4f, -0.5f, 0.5f)
        out += box(v(-0.3, 0.05, 0.05), v(0.3, 0.16, 0.3), Palette.DARK_METAL) // degrau
        for (x in listOf(-0.35f, 0.35f)) out += post(x, -0.3, 2.0, 0.035f)
        out += tube(v(-0.35, 2.0, -0.3), v(0.35, 2.0, -0.3), 0.035f)
        for (x in listOf(-0.18f, 0.18f)) out += capsule(v(x, 1.55, -0.2), v(x, 1.55, 0.15), 0.055f, Palette.PAD, extra = 0f)
        out += tube(v(0, 1.62, -0.2), v(0, 1.62, -0.3), 0.03f)
        for (x in listOf(-0.3f, 0.3f)) out += grip(v(x, 1.65, 0.05), v(x, 1.65, 0.25))
        out += stack(v(0, 0, -0.75))
        return out
    }

    private fun seatedCalf(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.3, 0, -0.5), v(0.3, 0.05, 0.6), Palette.FRAME)
        out += seat(v(0, 0.48, -0.2))
        out += box(v(-0.22, 0.05, 0.22), v(0.22, 0.14, 0.4), Palette.DARK_METAL) // apoio dos pés
        val pivot = v(0.27, 0.35, 0.5)
        out += sphere(pivot, 0.05f, RED)
        out += tube(pivot, v(0.27, 0.6, 0.05), 0.025f)
        out += roller(v(0, 0.62, 0.08), 0.42f, 0.055f)
        out += bar(v(0.27, 0.6, 0.05), v(0.27, 0.6, -0.15), 0.02f)
        out += plate(v(0.3, 0.6, -0.08), V3.LEFT, 0.18f)
        return out
    }

    private fun pecDeck(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.45f, 0.45f, -0.8f, 0.5f)
        out += seat(v(0, 0.5, 0.15))
        out += backrest(v(0, 0.58, -0.05), 0.7f, 5f)
        for (x in listOf(-0.42f, 0.42f)) out += post(x, -0.2, 2.0, 0.035f)
        out += tube(v(-0.42, 2.0, -0.2), v(0.42, 2.0, -0.2), 0.035f)
        for (s in listOf(-1f, 1f)) {
            val pivot = v(s * 0.3f, 1.55f, -0.15f)
            out += sphere(pivot, 0.045f, RED)
            out += tube(pivot, v(s * 0.55f, 1.55f, 0.15f), 0.025f)
            out += tube(v(s * 0.55f, 1.55f, 0.15f), v(s * 0.55f, 1.0f, 0.15f), 0.025f)
            out += slab(v(s * 0.53f, 1.0, 0.15), v(s * 0.53f, 1.42, 0.15), 0.14f, 0.06f, Palette.PAD, side = V3.FWD)
        }
        out += stack(v(0, 0, -0.62))
        return out
    }

    private fun pressMachine(handleY: Float, handleZ: Float, upright: Boolean): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.5f, 0.5f, -0.75f, 0.6f)
        out += seat(v(0, 0.48, 0.1))
        out += backrest(v(0, 0.56, -0.12), 0.72f, if (upright) 10f else 6f)
        for (x in listOf(-0.45f, 0.45f)) out += post(x, -0.35, 1.9, 0.035f)
        out += tube(v(-0.45, 1.9, -0.35), v(0.45, 1.9, -0.35), 0.035f)
        for (s in listOf(-1f, 1f)) {
            val pivot = if (upright) v(s * 0.45f, 1.7f, -0.35f) else v(s * 0.45f, 0.7f, -0.35f)
            val hand = v(s * 0.3f, handleY, handleZ)
            out += sphere(pivot, 0.05f, RED)
            out += tube(pivot, hand + v(s * 0.12f, 0, 0), 0.028f)
            out += grip(hand + v(s * 0.12f, 0, 0), hand + v(s * 0.12f, if (upright) -0.18f else 0f, if (upright) 0f else 0.18f))
        }
        out += stack(v(0, 0, -0.62))
        return out
    }

    private fun lateralRaise(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.5f, 0.5f, -0.6f, 0.55f)
        out += seat(v(0, 0.5, -0.05))
        out += slab(v(0, 0.75, 0.2), v(0, 1.2, 0.2), 0.34f, 0.08f, side = V3.LEFT) // apoio do peito
        out += tube(v(0, 0.5, 0.25), v(0, 0.75, 0.25), 0.035f)
        for (s in listOf(-1f, 1f)) {
            val pivot = v(s * 0.2f, 1.35f, 0.05f)
            out += sphere(pivot, 0.045f, RED)
            out += tube(pivot, v(s * 0.55f, 1.2f, 0.05f), 0.025f)
            out += slab(v(s * 0.3f, 1.27, 0.05), v(s * 0.55f, 1.15, 0.05), 0.12f, 0.06f, Palette.PAD, side = V3.FWD)
        }
        out += stack(v(0, 0, -0.45), 1.5f)
        return out
    }

    private fun rowMachine(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.45f, 0.45f, -0.5f, 0.9f)
        out += seat(v(0, 0.5, -0.15))
        out += slab(v(0, 0.9, 0.2), v(0, 1.35, 0.2), 0.32f, 0.08f) // peito
        out += tube(v(0, 0.05, 0.28), v(0, 0.9, 0.28), 0.035f)
        for (s in listOf(-1f, 1f)) {
            val pivot = v(s * 0.38f, 1.9f, 0.6f)
            out += post(s * 0.38f, 0.6f, 1.9f, 0.035f)
            out += sphere(pivot, 0.05f, RED)
            out += tube(pivot, v(s * 0.25f, 1.15f, 0.5f), 0.028f)
            out += grip(v(s * 0.25f, 1.15f, 0.5f), v(s * 0.25f, 0.95f, 0.5f))
            out += plate(v(s * 0.45f, 1.5f, 0.6f), V3.LEFT, 0.2f)
        }
        out += tube(v(-0.38, 1.9, 0.6), v(0.38, 1.9, 0.6), 0.035f)
        return out
    }

    private fun leverPulldown(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.45f, 0.45f, -0.9f, 0.5f)
        out += seat(v(0, 0.48, 0.1))
        out += roller(v(0, 0.68, 0.3), 0.42f, 0.055f)
        out += tube(v(0, 0.48, 0.3), v(0, 0.68, 0.3), 0.025f)
        for (x in listOf(-0.42f, 0.42f)) out += post(x, -0.7, 2.2, 0.035f)
        out += tube(v(-0.42, 2.2, -0.7), v(0.42, 2.2, -0.7), 0.035f)
        for (s in listOf(-1f, 1f)) {
            val pivot = v(s * 0.42f, 2.2f, -0.7f)
            out += sphere(pivot, 0.05f, RED)
            out += tube(pivot, v(s * 0.5f, 1.85f, 0.15f), 0.028f)
            out += grip(v(s * 0.5f, 1.85f, 0.15f), v(s * 0.5f, 1.65f, 0.2f))
            out += plate(v(s * 0.5f, 2.1f, -0.9f), V3.LEFT, 0.2f)
        }
        return out
    }

    private fun bicepsMachine(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.4f, 0.4f, -0.55f, 0.6f)
        out += seat(v(0, 0.5, -0.2))
        out += slab(v(0, 0.95, 0.05), v(0, 0.8, 0.45), 0.6f, 0.08f) // apoio dos braços
        out += tube(v(0, 0.05, 0.25), v(0, 0.85, 0.25), 0.04f)
        for (s in listOf(-1f, 1f)) {
            val pivot = v(s * 0.34f, 0.85f, 0.38f)
            out += sphere(pivot, 0.045f, RED)
            out += tube(pivot, v(s * 0.34f, 1.2f, 0.6f), 0.025f)
        }
        out += grip(v(-0.34, 1.2, 0.6), v(0.34, 1.2, 0.6))
        out += stack(v(0, 0, 0.85), 1.4f)
        return out
    }

    private fun tricepsMachine(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.45f, 0.45f, -0.7f, 0.55f)
        out += seat(v(0, 0.5, 0.05))
        out += backrest(v(0, 0.58, -0.17), 0.65f, 8f)
        for (s in listOf(-1f, 1f)) {
            val pivot = v(s * 0.33f, 1.25f, -0.05f)
            out += sphere(pivot, 0.045f, RED)
            out += tube(pivot, v(s * 0.33f, 0.85f, 0.2f), 0.025f)
            out += grip(v(s * 0.33f, 0.85f, 0.2f), v(s * 0.33f, 0.7f, 0.2f))
        }
        out += stack(v(0, 0, -0.55), 1.55f)
        return out
    }

    private fun abMachine(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.4f, 0.4f, -0.65f, 0.55f)
        out += seat(v(0, 0.5, 0.05))
        out += backrest(v(0, 0.58, -0.17), 0.7f, 10f)
        out += roller(v(0, 0.32, 0.35), 0.34f, 0.05f) // pés
        val pivot = v(0.3, 1.2, -0.15)
        out += sphere(pivot, 0.05f, RED)
        for (s in listOf(-1f, 1f)) {
            out += tube(v(s * 0.3f, 1.2f, -0.15f), v(s * 0.2f, 1.32f, 0.12f), 0.025f)
            out += capsule(v(s * 0.15f, 1.32f, 0.02f), v(s * 0.15f, 1.32f, 0.2f), 0.05f, Palette.PAD, extra = 0f)
        }
        out += stack(v(0, 0, -0.5), 1.55f)
        return out
    }

    private fun backExtensionMachine(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.4f, 0.4f, -0.55f, 0.65f)
        out += seat(v(0, 0.5, 0.1))
        out += roller(v(0, 0.62, 0.3), 0.4f, 0.055f) // coxas
        out += box(v(-0.2, 0.05, 0.38), v(0.2, 0.1, 0.6), Palette.DARK_METAL)
        val pivot = v(0.28, 0.55, -0.1)
        out += sphere(pivot, 0.05f, RED)
        out += tube(pivot, v(0.28, 1.2, -0.18), 0.025f)
        out += slab(v(0, 1.0, -0.2), v(0, 1.3, -0.2), 0.42f, 0.09f) // rolo das costas
        out += stack(v(0.6, 0, -0.3), 1.6f)
        return out
    }

    private fun gravitron(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.5f, 0.5f, -0.6f, 0.6f)
        for (x in listOf(-0.5f, 0.5f)) out += post(x, -0.35, 2.3, 0.04f)
        out += tube(v(-0.5, 2.3, -0.35), v(0.5, 2.3, -0.35), 0.035f)
        for (s in listOf(-1f, 1f)) {
            out += tube(v(s * 0.5f, 2.3f, -0.35f), v(s * 0.55f, 2.3f, 0.15f), 0.025f)
            out += grip(v(s * 0.55f, 2.3f, 0.15f), v(s * 0.55f, 2.3f, 0.35f))
            out += tube(v(s * 0.5f, 1.25f, -0.35f), v(s * 0.3f, 1.25f, 0.1f), 0.025f)
            out += grip(v(s * 0.3f, 1.25f, 0.1f), v(s * 0.3f, 1.25f, 0.3f))
        }
        out += box(v(-0.2, 0.95, -0.15), v(0.2, 1.02, 0.25), Palette.PAD) // plataforma dos joelhos
        out += tube(v(0, 1.0, -0.15), v(0, 0.5, -0.4), 0.03f)
        out += box(v(-0.3, 0.45, 0.0), v(0.3, 0.5, 0.25), Palette.DARK_METAL) // degraus
        out += stack(v(0, 0, -0.55), 2.1f)
        return out
    }

    // ================================================================ Polias

    private fun tower(x: Float, z: Float, h: Float = 2.2f): List<Shape> = listOf(
        box(v(x - 0.15, 0, z - 0.15), v(x + 0.15, 0.05, z + 0.15), Palette.FRAME),
        post(x - 0.08f, z, h, 0.03f), post(x + 0.08f, z, h, 0.03f),
        box(v(x - 0.12, h - 0.05, z - 0.08), v(x + 0.12, h, z + 0.08), Palette.FRAME),
        box(v(x - 0.07, 0.08, z - 0.05), v(x + 0.07, 0.6, z + 0.05), Palette.PLATE),
    )

    private fun crossover(): List<Shape> {
        val out = mutableListOf<Shape>()
        for (s in listOf(-1f, 1f)) {
            val x = s * 1.25f
            out += tower(x, 0f)
            out += tube(v(x, 1.4, 0.1), v(x, 2.1, 0.1), 0.012f, Palette.METAL) // trilho da roldana
            val p = v(x, 1.95, 0.14)
            out += sphere(p, 0.045f, RED)
            val h = v(s * 0.9f, 1.35f, 0.35f)
            out += Cable(p, h)
            out += grip(h + v(0, 0.05, 0), h + v(0, -0.08, 0))
        }
        out += tube(v(-1.25, 2.2, 0), v(1.25, 2.2, 0), 0.035f)
        out += bar(v(-0.6, 2.12, 0.15), v(0.6, 2.12, 0.15), 0.016f)
        for (x in listOf(-0.6f, 0.6f)) out += tube(v(x, 2.2, 0), v(x, 2.12, 0.15), 0.02f)
        return out
    }

    private fun latPulldown(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.35f, 0.35f, -0.5f, 0.6f)
        out += seat(v(0, 0.48, 0.25))
        out += roller(v(0, 0.68, 0.45), 0.42f, 0.055f)
        out += tube(v(0, 0.48, 0.45), v(0, 0.68, 0.45), 0.025f)
        out += stack(v(0, 0, -0.3), 2.3f)
        out += tube(v(0, 2.3, -0.3), v(0, 2.3, 0.3), 0.035f)
        out += sphere(v(0, 2.28, 0.3), 0.045f, RED)
        val barY = 1.75f
        out += Cable(v(0, 2.28, 0.3), v(0, barY, 0.3))
        out += bar(v(-0.6, barY, 0.3), v(0.6, barY, 0.3), 0.016f)
        for (s in listOf(-1f, 1f)) out += Rod(v(s * 0.6f, barY, 0.3f), v(s * 0.66f, barY - 0.08f, 0.3f), 0.016f, Palette.METAL)
        out += grip(v(-0.55, barY, 0.3), v(-0.35, barY, 0.3)); out += grip(v(0.35, barY, 0.3), v(0.55, barY, 0.3))
        return out
    }

    private fun seatedCableRow(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += slab(v(0, 0.42, -0.9), v(0, 0.42, 0.3), 0.3f, 0.08f) // banco comprido
        for (z in listOf(-0.75f, 0.15f)) out += tube(v(0, 0, z), v(0, 0.38, z), 0.035f)
        out += box(v(-0.12, 0, -0.9), v(0.12, 0.04, 0.9), Palette.FRAME)
        out += slab(v(0, 0.08, 0.55), v(0, 0.42, 0.65), 0.5f, 0.04f, Palette.DARK_METAL) // apoio dos pés
        out += stack(v(0, 0, 1.0), 1.5f, pulleyFront = false)
        val p = v(0, 0.55, 0.92)
        out += sphere(p, 0.045f, RED)
        val h = v(0, 0.75, 0.2)
        out += Cable(p, h)
        out += bar(h + v(-0.1, 0, 0), h + v(0.1, 0, 0), 0.014f)
        out += bar(h + v(-0.1, 0, 0), h + v(0, 0, 0.12), 0.012f); out += bar(h + v(0.1, 0, 0), h + v(0, 0, 0.12), 0.012f)
        return out
    }

    private fun singlePulley(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += tower(0f, 0f, 2.2f)
        out += tube(v(0, 0.2, 0.1), v(0, 2.1, 0.1), 0.012f, Palette.METAL)
        for (i in 0 until 12) out += sphere(v(0.1, 0.35 + i * 0.14, 0.11), 0.012f, Palette.DARK_METAL) // furos de regulagem
        val p = v(0, 1.2, 0.16)
        out += box(v(-0.06, 1.13, 0.08), v(0.06, 1.27, 0.14), Palette.FRAME)
        out += sphere(p, 0.045f, RED)
        val h = v(0, 1.0, 0.55)
        out += Cable(p, h)
        out += grip(h + v(-0.07, 0, 0), h + v(0.07, 0, 0))
        return out
    }

    // ================================================================ Bancos e estações

    private fun declineBench(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += slab(v(0, 0.35, -0.6), v(0, 0.62, 0.35), 0.3f, 0.09f)
        out += box(v(-0.05, 0, -0.65), v(0.05, 0.04, 0.6), Palette.FRAME)
        out += tube(v(0, 0.04, -0.45), v(0, 0.38, -0.45), 0.035f)
        out += tube(v(0, 0.04, 0.3), v(0, 0.58, 0.3), 0.035f)
        out += tube(v(0, 0.58, 0.3), v(0, 0.55, 0.6), 0.03f)
        out += roller(v(0, 0.55, 0.6), 0.34f, 0.05f)
        out += roller(v(0, 0.4, 0.62), 0.34f, 0.05f)
        out += box(v(-0.24, 0, -0.5), v(0.24, 0.04, -0.4), Palette.FRAME)
        return out
    }

    private fun preacherBench(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += base(-0.3f, 0.3f, -0.5f, 0.5f)
        out += seat(v(0, 0.6, -0.25), 0.34f, 0.3f)
        out += slab(v(0, 1.05, 0.0), v(0, 0.78, 0.32), 0.55f, 0.08f) // apoio inclinado
        out += tube(v(0, 0.05, 0.1), v(0, 0.95, 0.1), 0.04f)
        for (x in listOf(-0.3f, 0.3f)) out += tube(v(x, 0.9, 0.05), v(x, 1.15, 0.0), 0.02f)
        out += Gear.bar(v(0, 1.17, -0.02), V3.LEFT, 1.2f, plates = 1, plateR = 0.16f)
        return out
    }

    private fun romanChair(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.3, 0, -0.55), v(0.3, 0.05, 0.75), Palette.FRAME)
        val a = v(0, 0.2, -0.45); val b = v(0, 1.0, 0.35)
        out += tube(a + v(0, -0.15, 0), b, 0.04f)
        out += slab(v(0, 0.95, 0.3), v(0, 1.08, 0.45), 0.42f, 0.1f) // quadril
        out += box(v(-0.2, 0.2, -0.5), v(0.2, 0.25, -0.2), Palette.DARK_METAL) // pés
        out += roller(v(0, 0.38, -0.2), 0.34f, 0.05f)
        for (x in listOf(-0.26f, 0.26f)) out += grip(v(x, 1.0, 0.45), v(x, 1.0, 0.62))
        return out
    }

    private fun pullUpStation(): List<Shape> {
        val out = mutableListOf<Shape>()
        for (x in listOf(-0.65f, 0.65f)) {
            out += post(x, 0, 2.3, 0.035f)
            out += box(v(x - 0.05, 0, -0.5), v(x + 0.05, 0.05, 0.5), Palette.FRAME)
            out += tube(v(x, 1.1, 0), v(x, 0.05, -0.45), 0.02f)
        }
        out += bar(v(-0.65, 2.25, 0.05), v(0.65, 2.25, 0.05), 0.016f)
        for (s in listOf(-1f, 1f)) out += grip(v(s * 0.45f, 2.25f, 0.05f), v(s * 0.45f, 2.25f, 0.3f))
        return out
    }

    private fun wallBars(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.5, 0, -0.08), v(0.5, 2.4, -0.05), 0xFF1E2A33.toInt()) // parede
        for (x in listOf(-0.42f, 0.42f)) out += box(v(x - 0.03, 0, -0.05), v(x + 0.03, 2.35, 0.04), Palette.WOOD)
        for (i in 0 until 14) {
            val y = 0.15f + i * 0.155f
            val z = if (i == 12) 0.12f else 0f
            out += Rod(v(-0.39, y, z), v(0.39, y, z), 0.016f, Palette.WOOD)
        }
        return out
    }

    // ================================================================ Acessórios

    private fun ring(c: V3, r: Float, normal: V3, color: Int, rod: Float = 0.014f): List<Shape> {
        val n = normal.norm()
        val a = (if (kotlin.math.abs(n.y) < 0.9f) V3.UP cross n else V3.LEFT cross n).norm()
        val b = n cross a
        val k = 14
        return (0 until k).map { i ->
            val t0 = 2 * Math.PI * i / k; val t1 = 2 * Math.PI * (i + 1) / k
            Rod(c + a * (cos(t0).toFloat() * r) + b * (sin(t0).toFloat() * r), c + a * (cos(t1).toFloat() * r) + b * (sin(t1).toFloat() * r), rod, color)
        }
    }

    private fun rings(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += tube(v(-0.6, 2.4, 0), v(0.6, 2.4, 0), 0.035f)
        for (s in listOf(-1f, 1f)) {
            val c = v(s * 0.25f, 1.35f, 0f)
            out += Cable(v(s * 0.25f, 2.4f, 0f), c + v(0, 0.12, 0), 3.5f, 0xFF2A3A48.toInt())
            out += ring(c, 0.11f, V3.LEFT, Palette.WOOD, 0.018f)
        }
        return out
    }

    private fun suspension(): List<Shape> {
        val out = mutableListOf<Shape>()
        val top = v(0, 2.3, 0)
        out += tube(v(-0.4, 2.35, 0), v(0.4, 2.35, 0), 0.03f)
        out += sphere(top, 0.03f, Palette.DARK_METAL)
        val strap = 0xFFE0B234.toInt()
        val mid = v(0, 1.75, 0.05)
        out += Cable(top, mid, 4f, RUBBER)
        for (s in listOf(-1f, 1f)) {
            val h = v(s * 0.2f, 1.0f, 0.15f)
            out += Cable(mid, h + v(0, 0.08, 0), 4f, strap)
            out += Cable(mid + v(0, -0.05, 0), h + v(0, 0.08, 0), 2f, RUBBER)
            out += grip(h + v(-0.07, 0, 0), h + v(0.07, 0, 0))
            out += Cable(h + v(-0.07, 0, 0), h + v(0, 0.08, 0), 2f, strap); out += Cable(h + v(0.07, 0, 0), h + v(0, 0.08, 0), 2f, strap)
        }
        return out
    }

    /** Elástico fechado: anel achatado de traços largos. */
    private fun bandLoop(c: V3, rx: Float, ry: Float, width: Float, color: Int = Palette.BAND, normal: V3 = V3.FWD): List<Shape> {
        val n = normal.norm()
        val a = (if (kotlin.math.abs(n.y) < 0.9f) V3.UP cross n else V3.LEFT cross n).norm()
        val b = n cross a
        val k = 24
        return (0 until k).map { i ->
            val t0 = 2 * Math.PI * i / k; val t1 = 2 * Math.PI * (i + 1) / k
            Cable(c + a * (cos(t0).toFloat() * rx) + b * (sin(t0).toFloat() * ry), c + a * (cos(t1).toFloat() * rx) + b * (sin(t1).toFloat() * ry), width, color)
        }
    }

    private fun miniBands(): List<Shape> =
        bandLoop(v(-0.12, 0.012, 0), 0.15f, 0.15f, 7f, Palette.BAND, V3.UP) +
            bandLoop(v(0.2, 0.024, 0.08), 0.15f, 0.15f, 7f, Palette.SECONDARY, V3.UP) +
            bandLoop(v(0.05, 0.15, -0.15), 0.15f, 0.15f, 7f, RED, V3.FWD)

    private fun bosu(): List<Shape> = listOf(
        disc(v(0, 0.03, 0), V3.UP, 0.32f, 0.05f, RUBBER, seeThrough = false),
        Ellipsoid(v(0, 0.13, 0), Rot.I, v(0.3, 0.12, 0.3), BALL_BLUE),
        disc(v(0, 0.04, 0), V3.UP, 0.33f, 0.04f, RUBBER, seeThrough = false),
    )

    private fun plyoBox(): List<Shape> = listOf(
        box(v(-0.38, 0, -0.3), v(0.38, 0.6, 0.3), Palette.WOOD),
        box(v(-0.12, 0.42, 0.3), v(0.12, 0.48, 0.305), 0xFF5E462F.toInt()),
    )

    private fun battleRope(): List<Shape> {
        val out = mutableListOf<Shape>()
        val anchor = v(0, 0.12, -1.3)
        out += box(v(-0.12, 0, -1.42), v(0.12, 0.2, -1.18), Palette.FRAME)
        val rope = 0xFF5A7080.toInt()
        for (s in listOf(-1f, 1f)) {
            var prev = anchor
            val k = 16
            for (i in 1..k) {
                val t = i.toFloat() / k
                val z = -1.3f + t * 2.2f
                val x = s * (0.05f + 0.35f * t)
                val y = 0.05f + 0.18f * sin(t * 10f + (if (s > 0) 0f else 1.5f)).coerceAtLeast(-0.2f) * t + 0.03f
                val p = v(x, y, z)
                out += Rod(prev, p, 0.028f, rope)
                prev = p
            }
            out += Rod(prev, prev + v(0, 0, 0.18), 0.032f, RUBBER)
        }
        return out
    }

    private fun jumpRope(): List<Shape> {
        val out = mutableListOf<Shape>()
        val l = v(-0.35, 0.9, 0.1); val r = v(0.35, 0.9, 0.1)
        out += Rod(l, l + v(0, -0.16, 0), 0.02f, RED)
        out += Rod(r, r + v(0, -0.16, 0), 0.02f, RED)
        var prev = l + v(0, -0.16, 0)
        val k = 18
        for (i in 1..k) {
            val t = i.toFloat() / k
            val x = lerpV(l, r, t).x
            val y = 0.74f - 0.7f * sin(Math.PI.toFloat() * t)
            val z = 0.1f + 0.25f * sin(Math.PI.toFloat() * t)
            val p = v(x, y.coerceAtLeast(0.02f), z)
            out += Cable(prev, p, 2f, 0xFFB7C3CC.toInt())
            prev = p
        }
        return out
    }

    private fun abWheel(): List<Shape> = listOf(
        disc(v(0, 0.1, 0), V3.LEFT, 0.1f, 0.07f, RUBBER, seeThrough = false),
        disc(v(0, 0.1, 0), V3.LEFT, 0.06f, 0.075f, RED, seeThrough = false),
        bar(v(-0.2, 0.1, 0), v(0.2, 0.1, 0), 0.012f),
    ) + grip(v(-0.22, 0.1, 0), v(-0.07, 0.1, 0)) + grip(v(0.07, 0.1, 0), v(0.22, 0.1, 0))

    private fun sled(): List<Shape> {
        val out = mutableListOf<Shape>()
        for (x in listOf(-0.3f, 0.3f)) {
            out += tube(v(x, 0.03, -0.45), v(x, 0.03, 0.45), 0.025f, Palette.METAL)
            out += tube(v(x, 0.03, 0.45), v(x, 0.1, 0.55), 0.025f, Palette.METAL)
        }
        out += box(v(-0.33, 0.05, -0.4), v(0.33, 0.09, 0.4), Palette.FRAME)
        out += tube(v(0, 0.09, 0), v(0, 0.45, 0), 0.03f, Palette.METAL)
        for (i in 0 until 3) out += disc(v(0, 0.13 + i * 0.05, 0), V3.UP, 0.225f - i * 0.02f, 0.045f, if (i == 1) Palette.PLATE else Palette.PLATE_RIM, seeThrough = false)
        for (x in listOf(-0.3f, 0.3f)) out += tube(v(x, 0.09, 0.35), v(x, 1.1, 0.5), 0.025f)
        for (x in listOf(-0.3f, 0.3f)) out += grip(v(x, 1.1, 0.5), v(x, 1.1, 0.7))
        return out
    }

    private fun parallettes(): List<Shape> {
        val out = mutableListOf<Shape>()
        for (x in listOf(-0.3f, 0.3f)) {
            out += bar(v(x, 0.25, -0.3), v(x, 0.25, 0.3), 0.018f)
            for (z in listOf(-0.3f, 0.3f)) {
                out += tube(v(x, 0.25, z), v(x, 0.02, z), 0.018f, Palette.FRAME)
                out += tube(v(x - 0.15f, 0.02, z), v(x + 0.15f, 0.02, z), 0.018f, Palette.FRAME)
            }
            out += grip(v(x, 0.25, -0.12), v(x, 0.25, 0.12))
        }
        return out
    }

    // ================================================================ Cárdio

    private fun console(c: V3): List<Shape> = listOf(
        slab(c + v(0, -0.06, -0.08), c + v(0, 0.08, 0.06), 0.5f, 0.06f, Palette.FRAME),
        slab(c + v(0, -0.03, -0.045), c + v(0, 0.06, 0.045), 0.34f, 0.065f, SCREEN),
    )

    private fun treadmill(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.42, 0, -0.9), v(0.42, 0.17, 0.75), Palette.FRAME)
        out += box(v(-0.3, 0.17, -0.85), v(0.3, 0.19, 0.6), RUBBER) // lona
        for (x in listOf(-0.36f, 0.36f)) out += box(v(x - 0.06, 0.17, -0.85), v(x + 0.06, 0.2, 0.6), Palette.DARK_METAL)
        out += box(v(-0.42, 0, 0.6), v(0.42, 0.3, 0.9), Palette.FRAME) // motor
        for (x in listOf(-0.38f, 0.38f)) {
            out += tube(v(x, 0.25, 0.8), v(x, 1.3, 0.75), 0.035f)
            out += grip(v(x, 1.05, 0.75), v(x, 1.05, 0.35))
        }
        out += tube(v(-0.38, 1.3, 0.75), v(0.38, 1.3, 0.75), 0.035f)
        out += console(v(0, 1.38, 0.72))
        return out
    }

    private fun bike(spin: Boolean): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.28, 0, -0.55), v(0.28, 0.06, -0.45), Palette.FRAME)
        out += box(v(-0.28, 0, 0.45), v(0.28, 0.06, 0.55), Palette.FRAME)
        out += box(v(-0.04, 0.03, -0.5), v(0.04, 0.08, 0.5), Palette.FRAME)
        val seatP = v(0, 0.95, -0.3)
        val bars = if (spin) v(0, 1.05, 0.38) else v(0, 1.15, 0.3)
        val crank = v(0, 0.35, 0.02)
        out += tube(v(0, 0.08, -0.35), seatP + v(0, -0.08, 0), 0.04f)
        out += tube(v(0, 0.08, 0.35), bars + v(0, -0.08, -0.05), 0.04f)
        out += tube(v(0, 0.08, -0.1), crank, 0.035f)
        out += slab(seatP + v(0, 0, -0.12), seatP + v(0, 0, 0.12), 0.2f, 0.06f, RUBBER)
        // Guidão.
        if (spin) {
            out += bar(bars + v(-0.25, 0, 0), bars + v(0.25, 0, 0), 0.016f)
            for (s in listOf(-1f, 1f)) out += grip(bars + v(s * 0.25f, 0, 0), bars + v(s * 0.2f, 0.05f, 0.2f))
        } else {
            out += grip(bars + v(-0.28, 0, 0), bars + v(0.28, 0, 0))
            out += console(bars + v(0, 0.12, -0.05))
        }
        // Volante e pedais.
        if (spin) {
            out += disc(v(0, 0.35, 0.32), V3.LEFT, 0.24f, 0.05f, Palette.METAL, seeThrough = false)
            out += disc(v(0, 0.35, 0.32), V3.LEFT, 0.08f, 0.055f, RED, seeThrough = false)
        } else {
            out += Ellipsoid(v(0, 0.42, 0.1), Rot.I, v(0.12, 0.3, 0.32), Palette.FRAME)
        }
        for (s in listOf(-1f, 1f)) {
            val p = crank + v(s * 0.12f, 0.15f * s, 0.05f * s)
            out += tube(crank + v(s * 0.1f, 0, 0), p, 0.015f, Palette.METAL)
            out += box(p + v(s * 0.0f - 0.05f, -0.015f, -0.06f), p + v(s * 0.0f + 0.05f, 0.015f, 0.06f), RUBBER)
        }
        return out
    }

    private fun elliptical(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.08, 0, -0.8), v(0.08, 0.08, 0.65), Palette.FRAME)
        out += Ellipsoid(v(0, 0.35, 0.6), Rot.I, v(0.15, 0.32, 0.22), Palette.FRAME) // volante
        out += tube(v(0, 0.3, 0.55), v(0, 1.35, 0.5), 0.04f)
        out += console(v(0, 1.42, 0.45))
        for (s in listOf(-1f, 1f)) {
            val foot = v(s * 0.15f, 0.2f + (if (s > 0) 0.08f else 0f), -0.25f + (if (s > 0) 0.15f else -0.05f))
            out += tube(v(s * 0.08f, 0.3f, 0.55f), foot, 0.025f, Palette.METAL)
            out += box(foot + v(-0.07, 0.02, -0.18), foot + v(0.07, 0.05, 0.12), RUBBER)
            val top = v(s * 0.25f, 1.6f, 0.3f + (if (s > 0) -0.1f else 0.1f))
            out += tube(foot + v(0, 0.05, 0.1), v(s * 0.2f, 1.0f, 0.45f), 0.025f, Palette.METAL)
            out += tube(v(s * 0.2f, 1.0f, 0.45f), top, 0.025f, Palette.METAL)
            out += grip(top + v(0, -0.3, 0.05), top)
        }
        return out
    }

    private fun rower(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += tube(v(0, 0.35, -1.1), v(0, 0.35, 0.7), 0.035f, Palette.METAL) // trilho
        out += tube(v(0, 0.35, -1.1), v(0, 0, -1.2), 0.03f)
        out += box(v(-0.25, 0, -1.25), v(0.25, 0.04, -1.15), Palette.FRAME)
        out += box(v(-0.12, 0.38, -0.35), v(0.12, 0.45, -0.1), RUBBER) // carrinho
        out += Ellipsoid(v(0, 0.42, 0.95), Rot.I, v(0.1, 0.3, 0.3), Palette.FRAME) // volante
        out += disc(v(0.1, 0.42, 0.95), V3.LEFT, 0.2f, 0.01f, RED, seeThrough = false)
        out += box(v(-0.3, 0, 0.9), v(0.3, 0.05, 1.05), Palette.FRAME)
        for (s in listOf(-1f, 1f)) out += slab(v(s * 0.13f, 0.3, 0.45), v(s * 0.13f, 0.5, 0.52), 0.12f, 0.03f, Palette.DARK_METAL)
        out += tube(v(0, 0.55, 0.75), v(0, 0.95, 0.85), 0.03f)
        out += console(v(0, 1.0, 0.85))
        out += Cable(v(0, 0.55, 0.75), v(0, 0.6, 0.55))
        out += grip(v(-0.2, 0.6, 0.55), v(0.2, 0.6, 0.55))
        return out
    }

    private fun stairClimber(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.45, 0, -0.55), v(0.45, 0.08, 0.6), Palette.FRAME)
        for (x in listOf(-0.42f, 0.42f)) out += slab(v(x, 0.08, -0.5), v(x, 1.3, 0.45), 0.06f, 0.35f, Palette.FRAME, side = V3.LEFT)
        for (i in 0 until 5) {
            val y = 0.15f + i * 0.2f
            val z = -0.35f + i * 0.18f
            out += box(v(-0.36, y, z - 0.12), v(0.36, y + 0.04, z + 0.12), RUBBER)
            out += box(v(-0.36, y - 0.16, z + 0.08), v(0.36, y, z + 0.12), Palette.DARK_METAL)
        }
        for (x in listOf(-0.42f, 0.42f)) {
            out += tube(v(x, 1.3, 0.45), v(x, 1.35, 0.6), 0.03f)
            out += grip(v(x, 1.1, -0.35), v(x, 1.1, 0.1))
            out += tube(v(x, 1.1, -0.35), v(x, 0.8, -0.35), 0.025f)
        }
        out += console(v(0, 1.42, 0.62))
        out += tube(v(-0.42, 1.35, 0.6), v(0.42, 1.35, 0.6), 0.03f)
        return out
    }

    private fun airBike(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.3, 0, -0.6), v(0.3, 0.06, -0.5), Palette.FRAME)
        out += box(v(-0.3, 0, 0.55), v(0.3, 0.06, 0.65), Palette.FRAME)
        out += box(v(-0.04, 0.03, -0.55), v(0.04, 0.08, 0.6), Palette.FRAME)
        val fan = v(0, 0.45, 0.42)
        out += disc(fan, V3.LEFT, 0.36f, 0.16f, Palette.FRAME, seeThrough = false)
        out += ring(fan + v(0.085, 0, 0), 0.36f, V3.LEFT, Palette.METAL, 0.012f)
        out += ring(fan + v(-0.085, 0, 0), 0.36f, V3.LEFT, Palette.METAL, 0.012f)
        for (i in 0 until 8) {
            val a = Math.PI / 4 * i
            out += Rod(fan + v(0.09, 0, 0), fan + v(0.09, sin(a) * 0.34, cos(a) * 0.34), 0.008f, Palette.METAL)
        }
        out += disc(fan + v(0.09, 0, 0), V3.LEFT, 0.06f, 0.02f, RED, seeThrough = false)
        val seatP = v(0, 0.95, -0.3)
        out += tube(v(0, 0.08, -0.4), seatP + v(0, -0.08, 0), 0.04f)
        out += slab(seatP + v(0, 0, -0.14), seatP + v(0, 0, 0.12), 0.24f, 0.07f, RUBBER)
        out += tube(v(0, 0.08, -0.05), v(0, 0.4, 0.05), 0.04f)
        for (s in listOf(-1f, 1f)) {
            val arm0 = v(s * 0.18f, 0.55f, 0.15f)
            val arm1 = v(s * 0.3f, 1.35f, 0.05f + s * 0.06f)
            out += tube(arm0, arm1, 0.025f, Palette.METAL)
            out += grip(arm1 + v(0, -0.2, 0), arm1)
            out += box(v(s * 0.16f - 0.05f, 0.28f, -0.08f + s * 0.08f), v(s * 0.16f + 0.05f, 0.31f, 0.06f + s * 0.08f), RUBBER)
        }
        out += console(v(0, 1.2, 0.3))
        return out
    }

    private fun skiErg(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.5, 0, -0.1), v(0.5, 0.05, 0.75), Palette.FRAME) // plataforma
        out += box(v(-0.12, 0, -0.25), v(0.12, 2.0, -0.08), Palette.FRAME) // coluna
        out += Ellipsoid(v(0, 1.85, -0.05), Rot.I, v(0.2, 0.2, 0.1), Palette.FRAME)
        out += disc(v(0, 1.85, 0.05), V3.FWD, 0.14f, 0.01f, RED, seeThrough = false)
        out += console(v(0, 1.55, 0.0))
        for (s in listOf(-1f, 1f)) {
            val p = v(s * 0.1f, 2.0f, -0.05f)
            val h = v(s * 0.22f, 1.5f, 0.2f)
            out += sphere(p, 0.03f, Palette.DARK_METAL)
            out += Cable(p, h + v(0, 0.08, 0))
            out += grip(h + v(0, 0.08, 0), h + v(0, -0.08, 0))
        }
        return out
    }

    // ================================================================ Esportes e lutas

    private val ORANGE = 0xFFF26A1B.toInt()
    private val YELLOW = 0xFFE0B234.toInt()
    private val WHITE = 0xFFE4E9EC.toInt()
    private val LEATHER = 0xFF7A4326.toInt()

    private fun wall(): List<Shape> = listOf(
        box(v(-0.7, 0, -0.12), v(0.7, 2.4, 0), 0xFF3B4A56.toInt()),
        box(v(-0.7, 0, 0), v(0.7, 0.1, 0.02), Palette.DARK_METAL), // rodapé
    )

    /** Cone de treino (discos empilhados afinando). */
    private fun cone(at: V3, h: Float = 0.24f): List<Shape> {
        val out = mutableListOf<Shape>(box(at + v(-0.09, 0, -0.09), at + v(0.09, 0.015, 0.09), ORANGE))
        val n = 8
        for (i in 0 until n) {
            val t = i.toFloat() / n
            out += disc(at + v(0, 0.02 + t * h, 0), V3.UP, 0.075f * (1 - t) + 0.012f, h / n + 0.005f, if (i == 3) WHITE else ORANGE, seeThrough = false)
        }
        return out
    }

    private fun cones(): List<Shape> = cone(v(-0.35, 0, 0.2)) + cone(v(0.0, 0, -0.15)) + cone(v(0.35, 0, 0.2)) + cone(v(0.0, 0, 0.45), 0.2f)

    private fun agilityLadder(): List<Shape> {
        val out = mutableListOf<Shape>()
        for (x in listOf(-0.22f, 0.22f)) out += box(v(x - 0.012, 0, -1.0), v(x + 0.012, 0.01, 1.0), Palette.DARK_METAL)
        for (i in 0..4) {
            val z = -0.9f + i * 0.45f
            out += box(v(-0.22, 0.004, z - 0.018), v(0.22, 0.016, z + 0.018), YELLOW)
        }
        return out
    }

    private fun miniHurdles(): List<Shape> {
        val out = mutableListOf<Shape>()
        for (i in 0 until 3) {
            val z = -0.5f + i * 0.5f
            for (x in listOf(-0.25f, 0.25f)) {
                out += Rod(v(x, 0, z), v(x, 0.22, z), 0.014f, ORANGE)
                out += Rod(v(x, 0.005, z - 0.08), v(x, 0.005, z + 0.08), 0.012f, ORANGE)
            }
            out += Rod(v(-0.25, 0.22, z), v(0.25, 0.22, z), 0.014f, YELLOW)
        }
        return out
    }

    private fun americanFootball(): List<Shape> {
        val axes = Rot.y(75f) * Rot.x(-12f)
        val c = v(0, 0.1, 0)
        val out = mutableListOf<Shape>(Ellipsoid(c, axes, v(0.085, 0.085, 0.145), LEATHER))
        val top = c + axes.apply(v(0, 0.085, 0))
        out += Rod(top + axes.apply(v(0, 0.002, -0.05)), top + axes.apply(v(0, 0.002, 0.05)), 0.005f, WHITE)
        for (i in -2..2) out += Rod(top + axes.apply(v(-0.015, 0.002, i * 0.02)), top + axes.apply(v(0.015, 0.002, i * 0.02)), 0.004f, WHITE)
        return out
    }

    /** Costuras: anéis finos em volta da bola (disco cheio cobriria a bola). */
    private fun seams(c: V3, r: Float, color: Int, vararg normals: V3): List<Shape> =
        normals.flatMap { ring(c, r * 1.01f, it, color, 0.004f) }

    private fun basketball(): List<Shape> {
        val c = v(0, 0.12, 0)
        return listOf(sphere(c, 0.12f, ORANGE)) + seams(c, 0.12f, RUBBER, V3.UP, V3.LEFT, v(0, 0.3, 1))
    }

    private fun hoop(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.3, 0, -0.9), v(0.3, 0.12, -0.5), RUBBER) // base
        out += tube(v(0, 0.12, -0.7), v(0, 3.0, -0.7), 0.05f, Palette.DARK_METAL)
        out += tube(v(0, 2.85, -0.7), v(0, 2.85, -0.35), 0.035f, Palette.DARK_METAL)
        out += box(v(-0.6, 2.6, -0.35), v(0.6, 3.3, -0.31), WHITE) // tabela
        out += box(v(-0.15, 2.75, -0.31), v(0.15, 2.95, -0.305), RED)
        val c = v(0, 2.75, -0.08)
        out += ring(c, 0.23f, V3.UP, ORANGE, 0.012f)
        out += tube(v(0, 2.75, -0.31), c + v(0, 0, -0.2), 0.012f, ORANGE)
        for (i in 0 until 10) {
            val a = 2 * Math.PI * i / 10
            val p = c + v(cos(a) * 0.23, 0, sin(a) * 0.23)
            out += Cable(p, c + v(cos(a) * 0.13, -0.4, sin(a) * 0.13), 1.2f, WHITE)
        }
        return out
    }

    private fun soccerBall(): List<Shape> {
        val c = v(0, 0.11, 0)
        val r = 0.11f
        val out = mutableListOf<Shape>(sphere(c, r, WHITE))
        // Gomos pretos (pentágonos) como discos sobre a esfera.
        val dirs = listOf(v(0, 1, 0), v(0.95, 0.3, 0), v(-0.3, 0.3, 0.9), v(-0.8, 0.3, -0.5), v(0.3, 0.3, -0.9), v(0.6, -0.5, 0.6), v(-0.6, -0.5, 0.6))
        for (d in dirs) {
            val n = d.norm()
            out += disc(c + n * (r * 0.93f), n, r * 0.36f, 0.012f, RUBBER, seeThrough = false)
        }
        return out
    }

    private fun goal(): List<Shape> {
        val out = mutableListOf<Shape>()
        val w = 1.5f; val h = 2.0f; val d = 0.9f
        for (x in listOf(-w, w)) {
            out += Rod(v(x, 0, 0), v(x, h, 0), 0.04f, WHITE)
            out += Rod(v(x, h, 0), v(x, h * 0.8f, -d * 0.5f), 0.02f, Palette.METAL)
            out += Rod(v(x, h * 0.8f, -d * 0.5f), v(x, 0, -d), 0.02f, Palette.METAL)
            out += Rod(v(x, 0, 0), v(x, 0, -d), 0.02f, Palette.METAL)
        }
        out += Rod(v(-w, h, 0), v(w, h, 0), 0.04f, WHITE)
        out += Rod(v(-w, 0, -d), v(w, 0, -d), 0.02f, Palette.METAL)
        // Rede: linhas verticais e horizontais no fundo.
        val net = 0xFF9DAAB4.toInt()
        for (i in 0..10) {
            val x = -w + 2 * w * i / 10
            out += Cable(v(x, h, 0), v(x, h * 0.8f, -d * 0.5f), 0.8f, net)
            out += Cable(v(x, h * 0.8f, -d * 0.5f), v(x, 0, -d), 0.8f, net)
        }
        for (j in 1..5) {
            val t = j / 6f
            val y = h * 0.8f * (1 - t); val z = -d * 0.5f - d * 0.5f * t
            out += Cable(v(-w, y, z), v(w, y, z), 0.8f, net)
        }
        return out
    }

    private fun tennis(): List<Shape> {
        val ball = 0xFFD4E157.toInt()
        val out = mutableListOf<Shape>()
        for ((i, p) in listOf(v(0.25, 0.034, 0.15), v(0.33, 0.034, 0.05), v(0.2, 0.034, -0.02)).withIndex()) {
            out += sphere(p, 0.034f, ball)
            out += seams(p, 0.034f, WHITE, if (i % 2 == 0) v(0.3, 1, 0.2) else v(1, 0.2, 0.3))
        }
        // Raquete deitada.
        val head = v(-0.1, 0.02, -0.05)
        out += (0 until 20).map { i ->
            val a0 = 2 * Math.PI * i / 20; val a1 = 2 * Math.PI * (i + 1) / 20
            Rod(head + v(cos(a0) * 0.12, 0, sin(a0) * 0.15), head + v(cos(a1) * 0.12, 0, sin(a1) * 0.15), 0.012f, RED)
        }
        for (k in -3..3) {
            out += Cable(head + v(k * 0.03, 0, -kotlin.math.sqrt(1 - (k * 0.03f / 0.12f).let { it * it }) * 0.15), head + v(k * 0.03, 0, kotlin.math.sqrt(1 - (k * 0.03f / 0.12f).let { it * it }) * 0.15), 0.8f, WHITE)
        }
        out += Rod(head + v(0, 0, 0.15), head + v(0, 0, 0.42), 0.016f, RUBBER)
        return out
    }

    private fun heavyBag(): List<Shape> {
        val out = mutableListOf<Shape>()
        // Suporte em L.
        out += box(v(-0.35, 0, -0.75), v(0.35, 0.05, -0.45), Palette.FRAME)
        out += tube(v(0, 0.05, -0.6), v(0, 2.3, -0.6), 0.04f)
        out += tube(v(0, 2.3, -0.6), v(0, 2.3, 0.05), 0.035f)
        val top = v(0, 1.62, 0.05)
        for (a in listOf(0.0, 2.1, 4.2)) out += Cable(v(0, 2.28, 0.05), top + v(cos(a) * 0.14, 0, sin(a) * 0.14), 1.5f, Palette.METAL)
        out += capsule(v(0, 0.55, 0.05), v(0, 1.6, 0.05), 0.18f, RUBBER, extra = 0.02f)
        out += disc(v(0, 1.35, 0.05), V3.UP, 0.183f, 0.06f, RED, seeThrough = false)
        return out
    }

    private fun glove(c: V3, side: Float): List<Shape> {
        val axes = Rot.y(side * 20f)
        return listOf(
            Ellipsoid(c, axes, v(0.065, 0.08, 0.1), RED),
            Ellipsoid(c + axes.apply(v(side * 0.06, -0.01, 0.02)), axes, v(0.025, 0.03, 0.045), RED),
            Ellipsoid(c + axes.apply(v(0, -0.02, -0.1)), axes, v(0.055, 0.055, 0.05), WHITE),
        )
    }

    private fun boxingGloves(): List<Shape> = glove(v(-0.1, 0.08, 0), -1f) + glove(v(0.1, 0.08, 0.04), 1f)

    private fun grapplingDummy(): List<Shape> {
        val out = mutableListOf<Shape>()
        val c = LEATHER
        // Sentado no chão, pernas à frente, braços curtos.
        out += capsule(v(0, 0.18, -0.1), v(0, 0.72, -0.2), 0.16f, c, rz = 0.11f)
        out += sphere(v(0, 0.86, -0.22), 0.1f, c)
        for (s in listOf(-1f, 1f)) {
            out += capsule(v(s * 0.09f, 0.1f, -0.12f), v(s * 0.13f, 0.08f, 0.55f), 0.08f, c)
            out += capsule(v(s * 0.16f, 0.62f, -0.18f), v(s * 0.3f, 0.48f, 0.0f), 0.055f, c)
        }
        out += disc(v(0, 0.42, -0.15), V3.UP, 0.17f, 0.04f, RUBBER, seeThrough = false)
        return out
    }

    private fun kimono(): List<Shape> {
        val out = mutableListOf<Shape>()
        out += box(v(-0.2, 0, -0.16), v(0.2, 0.06, 0.16), WHITE)
        out += box(v(-0.19, 0.06, -0.15), v(0.19, 0.11, 0.15), 0xFFD5DADD.toInt())
        // Faixa preta passando por cima e pontas caídas.
        out += box(v(-0.205, 0.0, -0.025), v(0.205, 0.115, 0.025), RUBBER)
        out += box(v(0.05, 0.115, -0.03), v(0.11, 0.125, 0.03), RUBBER)
        out += slab(v(0.08, 0.12, 0.02), v(0.14, 0.02, 0.25), 0.045f, 0.01f, RUBBER)
        out += slab(v(0.08, 0.12, 0.02), v(0.02, 0.02, 0.27), 0.045f, 0.01f, RUBBER)
        return out
    }
}
