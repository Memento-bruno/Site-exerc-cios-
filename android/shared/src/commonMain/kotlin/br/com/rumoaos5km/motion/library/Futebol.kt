package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Ease
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Key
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
import br.com.rumoaos5km.motion.lerpPose
import br.com.rumoaos5km.motion.mirror
import br.com.rumoaos5km.motion.rad
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.v
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Animações dos drills do grupo Futebol (exercícios em composeResources/files/exercicios/drills-futebol.json). Lista de ids: android/tools/motion-preview/grupos/Futebol.txt */
object Futebol : MotionGroup {
    override val name = "Futebol"
    override val motions: Map<String, () -> Motion> = mapOf(
        // Goleiro
        "futebol-goleiro-base-e-passos-laterais" to ::gkBase,
        "futebol-goleiro-passo-cruzado" to ::gkCruzado,
        "futebol-goleiro-reflexo-ao-sinal" to ::gkReflexo,
        "futebol-goleiro-queda-lateral-no-colchonete" to ::gkQueda,
        "futebol-goleiro-pegada-em-w-na-parede" to ::gkPegadaW,
        "futebol-goleiro-reacao-bola-de-tenis" to ::gkTenis,
        "futebol-goleiro-salto-para-cruzamento" to ::gkCruzamento,
        "futebol-goleiro-reposicao-com-a-mao" to ::gkReposicaoMao,
        "futebol-goleiro-tiro-de-meta" to ::gkTiroDeMeta,
        // Zagueiro
        "futebol-zagueiro-cabeceio-com-salto" to ::zgCabeceio,
        "futebol-zagueiro-salto-de-cabeceio-sem-bola" to ::zgCabeceioSemBola,
        "futebol-zagueiro-giro-de-quadril-e-recuperacao" to ::zgGiroQuadril,
        "futebol-zagueiro-postura-de-desarme" to ::zgDesarme,
        "futebol-zagueiro-lancamento-na-parede" to ::zgLancamento,
        "futebol-zagueiro-backpedal-e-sprint" to ::zgBackpedal,
        // Volante
        "futebol-volante-passe-de-primeira-na-parede" to ::voPassePrimeira,
        "futebol-volante-dominio-orientado-e-giro" to ::voDominio,
        "futebol-volante-conducao-curta-com-mudanca-de-direcao" to ::voConducaoCurta,
        "futebol-volante-corrida-intermitente" to ::voIntermitente,
        "futebol-volante-cobertura-shuffle-e-sprint" to ::voCobertura,
        // Meia
        "futebol-meia-slalom-com-cones" to ::meSlalom,
        "futebol-meia-passe-com-as-duas-pernas-na-parede" to ::mePasseDuasPernas,
        "futebol-meia-scanning-e-dominio-com-giro" to ::meScanningBola,
        "futebol-meia-scanning-sem-bola" to ::meScanningSemBola,
        "futebol-meia-finta-de-corpo-sem-bola" to ::meFinta,
        "futebol-meia-pedalada" to ::mePedalada,
        "futebol-meia-chute-de-media-distancia" to ::meChuteMedia,
        // Atacante
        "futebol-atacante-finalizacao-de-primeira" to ::atPrimeira,
        "futebol-atacante-chute-com-peito-do-pe" to ::atPeitoDoPe,
        "futebol-atacante-finalizacao-apos-drible" to ::atAposDrible,
        "futebol-atacante-cabeceio-para-o-gol" to ::atCabeceio,
        "futebol-atacante-aceleracao-curta" to ::atAceleracao,
        "futebol-atacante-desmarque-de-ruptura" to ::atRuptura,
        "futebol-atacante-drible-1x1-no-cone" to ::atDrible1x1,
        // Gerais
        "futebol-embaixadinhas" to ::embaixadinhas,
        "futebol-conducao-em-linha" to ::conducaoEmLinha,
        "futebol-toques-na-sola" to ::toquesNaSola,
        "futebol-tic-tac" to ::ticTac,
        "futebol-aceleracao-10-a-20-m" to ::aceleracao1020,
        "futebol-escada-de-agilidade" to ::escada,
        "futebol-agilidade-em-marcas-no-chao" to ::marcasNoChao,
        "futebol-pliometria-com-mini-barreiras" to ::miniBarreiras,
        "futebol-pliometria-saltos-laterais" to ::saltosLaterais,
        "futebol-corrida-de-ida-e-volta" to ::idaEVolta,
    )

    // =====================================================================================
    // Utilidades (swingArm/ank/smooth copiados de CardioFuncional)
    // =====================================================================================

    private const val PIf = PI.toFloat()
    private val FLAT = V3.FWD
    private const val AY = Body.ANKLE_Y
    private const val BR = 0.11f
    private val WHITE = 0xFFE4E8EC.toInt()
    private val ORANGE = 0xFFE0782C.toInt()
    private val YELLOW = 0xFFCADB3A.toInt()
    private val WALL = 0x553A4752
    private val LINE = 0xFFB8C2CA.toInt()

    private fun sinD(d: Float) = sin(rad(d))
    private fun cosD(d: Float) = cos(rad(d))
    private fun ank(p: V3, pole: V3 = v(0.12, 0, 1), end: V3? = null) = Ik(p, Frame.WORLD, pole, end)
    private fun swingArm(ang: Float, bend: Float, out: Float = 10f, grip: V3? = null): Limb {
        val a = rad(ang)
        val o = rad(out)
        val d = v(sin(o), -cos(a) * cos(o), sin(a) * cos(o)).norm()
        return fk(d, bend, grip = grip)
    }
    private fun smooth(t: Float): Float { val u = t.coerceIn(0f, 1f); return u * u * (3 - 2 * u) }
    private fun g(x: Number, z: Number) = v(x, AY, z)


    // =====================================================================================
    // Transformações de pose (girar/deslocar no mundo)
    // =====================================================================================

    private fun Limb.worldMap(f: (V3) -> V3, r: Rot): Limb =
        if (this is Ik && frame == Frame.WORLD) copy(target = f(target), pole = pole?.let { r.apply(it) }, end = end?.let { r.apply(it) }) else this

    /** Gira a pose inteira [deg] graus em volta do eixo vertical que passa por [c]. */
    private fun Pose.turned(deg: Float, c: V3 = V3.ZERO): Pose {
        if (deg == 0f) return this
        val r = Rot.y(deg)
        val f = { p: V3 -> c + r.apply(p - c) }
        return copy(root = f(root), yaw = yaw + deg, armL = armL.worldMap(f, r), armR = armR.worldMap(f, r), legL = legL.worldMap(f, r), legR = legR.worldMap(f, r))
    }

    private fun Pose.moved(d: V3): Pose {
        val f = { p: V3 -> p + d }
        return copy(root = root + d, armL = armL.worldMap(f, Rot.I), armR = armR.worldMap(f, Rot.I), legL = legL.worldMap(f, Rot.I), legR = legR.worldMap(f, Rot.I))
    }

    /** Pose intermediária com um pulinho (pés fora do chão) para trocar a base sem deslizar. */
    private fun hopBetween(a: Pose, b: Pose, h: Float = 0.07f): Pose {
        val m = lerpPose(a, b, 0.5f)
        fun up(l: Limb) = if (l is Ik && l.frame == Frame.WORLD) l.copy(target = l.target + v(0, h, 0)) else l
        return m.copy(root = m.root + v(0, h * 0.7f, 0), legL = up(m.legL), legR = up(m.legR))
    }

    // =====================================================================================
    // Estado mutável de uma pose (pés no mundo) + sequência de poses-chave
    // =====================================================================================

    private val RUN_ARM = fk(D.dir(20, 8), 80f)
    private val GK_READY = fk(D.dir(38, 22), 72f)

    private data class St(
        var root: V3 = v(0, 0.9, 0), var yaw: Float = 0f, var pitch: Float = 8f, var roll: Float = 0f,
        var flex: Float = 3f, var twist: Float = 0f, var side: Float = 0f, var neck: Float = -6f, var neckTwist: Float = 0f,
        var l: V3 = v(0.13, AY, 0), var r: V3 = v(-0.13, AY, 0),
        var endL: V3 = V3.FWD, var endR: V3 = V3.FWD,
        var poleL: V3 = v(0.25, 0, 1), var poleR: V3 = v(-0.25, 0, 1),
        var armL: Limb = fk(D.dir(20, 8), 80f), var armR: Limb = mirror(fk(D.dir(20, 8), 80f)),
    ) {
        fun pose() = Pose(
            root = root, yaw = yaw, pitch = pitch, roll = roll, flex = flex, side = side, twist = twist,
            neckFlex = neck, neckTwist = neckTwist, armL = armL, armR = armR,
            legL = Ik(l, Frame.WORLD, poleL, endL), legR = Ik(r, Frame.WORLD, poleR, endR),
        )
        fun arms(a: Limb) { armL = a; armR = mirror(a) }
    }

    private class Seq(val b: MotionBuilder, val s: St) {
        var turn = 0f
        var pivot: V3 = V3.ZERO
        fun k(move: Float, effort: Float = 0.6f, hold: Float = 0f, ease: Ease = Ease.LINEAR) =
            b.key(s.pose().turned(turn, pivot), hold, move, effort, ease)
        fun foot(side: Side) = if (side == Side.L) s.l else s.r
        fun setFoot(side: Side, p: V3) { if (side == Side.L) s.l = p else s.r = p }
        /** Passo: o pé sobe no meio do caminho (não desliza); a raiz vai junto. */
        fun step(side: Side, to: V3, dt: Float, root: V3? = null, lift: Float = 0.07f, effort: Float = 0.6f, hold: Float = 0f) {
            val from = foot(side)
            val r0 = s.root
            val r1 = root ?: r0
            setFoot(side, lerp(from, to, 0.5f) + v(0, lift, 0)); s.root = lerp(r0, r1, 0.5f); k(dt / 2, effort)
            setFoot(side, to); s.root = r1; k(dt / 2, effort, hold = hold)
        }
    }

    private fun MotionBuilder.seq(s: St, block: Seq.() -> Unit) = Seq(this, s.copy()).block()

    /** Repete todas as poses já criadas espelhadas (outro lado), com pulinho de troca se [hop]. */
    private fun MotionBuilder.mirrorAll(hop: Boolean = false) {
        val ks = keys.toList()
        val m = ks.map { it.copy(pose = it.pose.mirrored()) }
        if (hop) keys += Key(hopBetween(ks.last().pose, m.first().pose), 0f, 0.18f, Ease.LINEAR, 0.5f)
        keys += m
        if (hop) keys += Key(hopBetween(m.last().pose, ks.first().pose), 0f, 0.18f, Ease.LINEAR, 0.5f)
    }

    private fun MotionBuilder.addKeys(list: List<Key>, f: (Pose) -> Pose = { it }) { keys += list.map { it.copy(pose = f(it.pose)) } }

    private fun build(block: MotionBuilder.() -> Unit): List<Key> = MotionBuilder().apply(block).keys.toList()

    // =====================================================================================
    // Aparelhos
    // =====================================================================================

    private fun ballAt(f: (Skeleton) -> V3) = Prop { s -> listOf(sphere(f(s), BR, WHITE)) }
    private fun staticBall(p: V3) = static(sphere(p, BR, WHITE))
    private fun cone(x: Number, z: Number): List<Shape> = listOf(
        disc(v(x, 0.012, z), V3.UP, 0.1f, 0.02f, ORANGE, seeThrough = false),
        capsule(v(x, 0.02, z), v(x, 0.25, z), 0.045f, ORANGE, extra = 0f),
    )
    private fun cones(vararg xz: Pair<Number, Number>) = static(xz.flatMap { cone(it.first, it.second) })

    /** Parede à frente (semitransparente) em z = [z]. */
    private fun wall(z: Float = 2.0f, half: Float = 1.3f, h: Float = 2.3f, marks: List<V3> = emptyList()): Prop {
        val out = mutableListOf<Shape>(box(v(-half, 0, z), v(half, h, z + 0.08f), WALL))
        marks.forEach { out += disc(it, V3.FWD, 0.13f, 0.01f, ORANGE, seeThrough = false) }
        return static(out)
    }

    /** Gol (pequeno) à frente, centrado em x = [cx], linha em z = [z]. */
    private fun goal(z: Float = 2.5f, half: Float = 0.9f, h: Float = 0.9f, cx: Float = 0f, depth: Float = 0.5f): Prop {
        val a = v(cx - half, 0, z); val b = v(cx + half, 0, z)
        val out = mutableListOf<Shape>(
            Rod(a, a + v(0, h, 0), 0.03f, WHITE), Rod(b, b + v(0, h, 0), 0.03f, WHITE),
            Rod(a + v(0, h, 0), b + v(0, h, 0), 0.03f, WHITE),
            Rod(a + v(0, 0, depth), b + v(0, 0, depth), 0.015f, LINE),
        )
        for (i in 0..4) {
            val x = cx - half + 2 * half * i / 4f
            out += Cable(v(x, h, z), v(x, 0, z + depth), 1.2f, LINE)
        }
        return static(out)
    }

    // =====================================================================================
    // Marcha (corrida no lugar) — copiado de CardioFuncional
    // =====================================================================================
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

    private val JOG = Gait(stride = 0.24f, lift = 0.12f, duty = 0.42f, hipY = 0.9f, bounce = 0.02f, lean = 7f, armSwing = 32f, elbow = 85f, heelKick = 0.12f, period = 0.7f)
    private val BALL_JOG = JOG.copy(lean = 12f, stride = 0.2f, neckFlex = -14f, armSwing = 24f)
    private val SPRINT = Gait(stride = 0.36f, lift = 0.16f, duty = 0.36f, hipY = 0.88f, bounce = 0.03f, lean = 14f, armSwing = 50f, elbow = 88f, heelKick = 0.2f, kneeDrive = 0.12f, period = 0.56f)
    private val BACKPEDAL = Gait(stride = 0.16f, lift = 0.08f, duty = 0.5f, hipY = 0.84f, lean = 12f, armSwing = 25f, elbow = 85f, period = 0.55f, backward = true)

    /** Pulinho de ligação entre a última pose criada e [to] (ou a primeira, fechando o loop). */
    private fun MotionBuilder.hopTo(to: Pose? = null, move: Float = 0.2f, h: Float = 0.06f) {
        val b = to ?: keys.first().pose
        key(hopBetween(keys.last().pose, b, h), hold = 0f, move = move, effort = 0.5f, ease = Ease.LINEAR)
    }

    // =====================================================================================
    // Moldes
    // =====================================================================================

    private fun gkStance(half: Float = 0.21f) = St(
        root = v(0, 0.8, 0), pitch = 20f, flex = 6f, neck = -14f, l = g(half, 0), r = g(-half, 0),
        endL = v(0.15, 0, 1).norm(), endR = v(-0.15, 0, 1).norm(), poleL = v(0.4, 0, 1), poleR = v(-0.4, 0, 1),
    ).apply { arms(GK_READY) }

    /** Deslocamento lateral (ou cruzado) para a direita e volta (espelhado). */
    private fun MotionBuilder.shuffle(s0: St, half: Float, stepLen: Float, n: Int, dt: Float, cross: Boolean = false, effort: Float = 0.7f, mirror: Boolean = true) {
        seq(s0) {
            val y = s.root.y
            val z = s.root.z
            var c = n * stepLen / 2
            s.root = v(c, y, z); s.l = g(c + half, 0); s.r = g(c - half, 0)
            k(0.2f, 0.4f, hold = 0.2f)
            repeat(n) {
                val nc = c - stepLen
                if (!cross) {
                    step(Side.R, g(nc - half, 0), dt, root = v(c - stepLen * 0.55f, y, z), lift = 0.05f, effort = effort)
                    step(Side.L, g(nc + half, 0), dt, root = v(nc, y, z), lift = 0.05f, effort = effort)
                } else {
                    s.yaw = -14f; s.twist = 14f
                    step(Side.L, v(nc + half, AY, 0.18f), dt, root = v(c - stepLen * 0.5f, y, z), lift = 0.09f, effort = effort)
                    s.yaw = 0f; s.twist = 0f
                    step(Side.R, g(nc - half, 0), dt, root = v(nc, y, z), lift = 0.06f, effort = effort)
                    step(Side.L, g(nc + half, 0), dt * 0.6f, lift = 0.03f, effort = effort)
                }
                c = nc
            }
            k(0.2f, 0.4f, hold = 0.2f)
        }
        if (mirror) mirrorAll()
    }

    private enum class K { INSIDE, INSTEP }
    private const val BZ = 0.32f

    /**
     * Chute/passe com a perna direita: (aproximação) → pé de apoio ao lado da bola + perna atrás →
     * contato → acompanhamento → volta andando. Bola parada em (0, BR, BZ).
     */
    private fun kickKeys(type: K, approach: Int, follow: Float, lean: Float, ready: Float = 0.3f): List<Key> = build {
        val z0 = if (approach >= 2) -0.66f else -0.36f
        val st = St(root = v(0, 0.92, z0), pitch = 6f, l = g(0.12, z0), r = g(-0.12, z0 - 0.06))
        st.arms(fk(D.dir(18, 12), 30f))
        seq(st) {
            k(0.25f, 0.2f, hold = ready)
            if (approach >= 2) step(Side.L, g(0.12, -0.42), 0.32f, root = v(0, 0.92, -0.45))
            if (approach >= 1) step(Side.R, g(-0.12, -0.14), 0.32f, root = v(0, 0.91, -0.22))
            // apoio ao lado da bola, perna de chute atrás
            s.armL = fk(D.dir(75, 75), 20f); s.armR = mirror(fk(D.dir(45, -30), 45f)); s.twist = -14f
            s.r = v(-0.12, 0.42, if (approach >= 1) -0.36f else -0.4f); s.endR = v(0, -1, -0.25).norm()
            step(Side.L, g(0.2, 0.22), 0.36f, root = v(0.04, 0.86, 0.02), lift = 0.08f, effort = 0.7f)
            s.endL = v(0.1, 0, 1).norm()
            // contato
            s.pitch = 8f + lean * 0.5f; s.twist = 0f
            s.r = v(-0.02, 0.12, BZ - 0.2f)
            if (type == K.INSIDE) { s.endR = v(-1, 0, 0.35).norm(); s.poleR = v(-1, 0.3, 0.5) } else { s.endR = v(0, -0.55, 1).norm(); s.poleR = v(0, 0, 1) }
            k(0.1f, 1f)
            // acompanhamento
            s.r = v(-0.02, 0.14 + 0.5f * follow, BZ + 0.1f + 0.18f * follow)
            s.endR = if (type == K.INSIDE) v(-1, 0.1, 0.4).norm() else v(0, -0.2f + 0.5f * follow, 1).norm()
            s.pitch = lean; s.twist = 14f; s.root = v(0.03, 0.9, 0.08)
            s.armL = fk(D.dir(55, 45), 25f); s.armR = mirror(fk(D.dir(70, 70), 25f))
            k(0.32f, 0.8f, hold = 0.12f)
            // apoia o pé do chute à frente
            s.r = g(-0.14, 0.34); s.endR = V3.FWD; s.poleR = v(-0.25, 0, 1); s.pitch = 6f; s.twist = 0f; s.root = v(0, 0.92, 0.2)
            s.arms(fk(D.dir(18, 12), 30f))
            k(0.3f, 0.4f, hold = 0.1f)
            // volta andando de costas
            s.endL = V3.FWD
            step(Side.L, g(0.12, -0.08), 0.42f, root = v(0, 0.89, 0.06))
            if (approach >= 2) {
                step(Side.R, g(-0.12, -0.4), 0.42f, root = v(0, 0.92, -0.3))
                step(Side.L, g(0.12, -0.66), 0.42f, root = v(0, 0.92, -0.55))
                step(Side.R, g(-0.12, -0.72), 0.36f, root = v(0, 0.92, z0))
            } else {
                step(Side.R, g(-0.12, -0.42), 0.42f, root = v(0, 0.92, -0.3))
                step(Side.L, g(0.12, -0.36), 0.36f, root = v(0, 0.92, z0))
            }
        }
    }

    /** Bola empurrada pelo pé que passa por trás dela (qualquer lado); [gain] para o pé direito (o esquerdo espelha x). */
    private fun kickedBall(gain: V3, maxA: Float = 0.6f, rest: (Skeleton) -> V3 = { v(0, BR, BZ) }) = ballAt { s ->
        val r0 = rest(s)
        var best = 0f
        var gx = gain.x
        for (side in Side.entries) {
            val e = s.leg(side).end
            val w = smooth(1f - (kotlin.math.abs(e.x - r0.x) - 0.07f) / 0.06f)
            val a = (e.z - (r0.z - 0.22f)).coerceIn(0f, maxA) * w
            if (a > best) { best = a; gx = if (side == Side.R) gain.x else -gain.x }
        }
        r0 + v(gx, gain.y, gain.z) * best
    }

    private fun forehead(s: Skeleton) = s.head + s.neckRot.apply(v(0, 0.05, 1)).norm() * 0.2f

    /** Cabeceio com salto (zagueiro). */
    private fun MotionBuilder.headerJump(withBall: Boolean) {
        val chestHold = ik(0.1, -0.2, 0.32, Frame.CHEST, pole = v(0.8, -0.6, -0.3))
        val toss = ik(0.1, 0.4, 0.4, Frame.CHEST, pole = v(0.8, -0.2, -0.3))
        val relaxed = ik(0.21, -0.56, 0.2, Frame.CHEST, pole = v(0.5, -0.3, -1))
        val back = ik(0.24, -0.48, -0.12, Frame.CHEST, pole = v(0.5, -0.2, -1))
        val guard = ik(0.36, 0.02, 0.24, Frame.CHEST, pole = v(0.6, -0.6, -0.5))
        val strike = ik(0.32, -0.12, 0.2, Frame.CHEST, pole = v(0.6, -0.6, -0.5))
        val st = St(root = v(0, 0.92, 0), pitch = 4f, neck = -10f, l = g(0.14, 0.03), r = g(-0.14, -0.05)).apply { arms(if (withBall) chestHold else relaxed) }
        seq(st) {
            k(0.35f, 0.2f, hold = 0.3f)
            if (withBall) { s.arms(toss); s.neck = -30f; k(0.3f, 0.5f, hold = 0.1f) }
            s.arms(back); s.root = v(0, 0.72, -0.05); s.pitch = 28f; s.neck = -34f; k(0.22f, 0.8f, hold = 0.05f)
            s.root = v(0, 1.26, 0.02); s.pitch = -10f; s.flex = -10f; s.neck = -20f; s.arms(guard)
            s.l = v(0.13, 0.47, -0.02); s.r = v(-0.13, 0.47, -0.08); s.endL = v(0, -0.7, 1).norm(); s.endR = s.endL
            k(0.16f, 1f)
            s.pitch = 10f; s.flex = 12f; s.neck = 12f; s.arms(strike); s.root = v(0, 1.25, 0.05); k(0.22f, 1f)
            s.l = g(0.14, 0.05); s.r = g(-0.14, 0.0); s.endL = V3.FWD; s.endR = V3.FWD
            s.root = v(0, 0.76, 0.03); s.pitch = 22f; s.flex = 4f; s.neck = -10f; s.arms(relaxed)
            k(0.4f, 0.7f, hold = 0.12f)
            s.root = v(0, 0.92, 0.0); s.pitch = 4f; s.l = g(0.14, 0.03); s.r = g(-0.14, -0.05); k(0.3f, 0.2f)
        }
    }

    /** Receber, girar com o corpo (pivô no pé esquerdo) e sair conduzindo. */
    private fun MotionBuilder.receiveTurn(turnDeg: Float, scan: Boolean, withBall: Boolean) {
        val st = St(root = v(0, 0.88, 0), pitch = 10f, neck = -14f, l = g(0.14, 0), r = g(-0.14, 0)).apply { arms(fk(D.dir(25, 22), 45f)) }
        if (withBall) prop(ballAt { s ->
            val e = s.leg(Side.R).end
            val p = e + s.pelvisRot.apply(v(0.1, 0, 0.24))
            v(p.x, BR, p.z)
        })
        seq(st) {
            pivot = v(0.14, 0, 0)
            k(0.3f, 0.2f, hold = 0.25f)
            if (scan) {
                s.neckTwist = 70f; s.twist = 14f; k(0.3f, 0.3f, hold = 0.15f)
                s.neckTwist = -70f; s.twist = -14f; k(0.3f, 0.3f, hold = 0.15f)
                s.neckTwist = 0f; s.twist = 0f; k(0.25f, 0.3f)
            }
            // recebe e amortece com a parte interna
            s.r = v(-0.08, 0.15, 0.2); s.endR = v(-1, 0.1, 0.4).norm(); s.poleR = v(-1, 0.3, 0.5); k(0.25f, 0.6f, hold = 0.05f)
            // gira o corpo com a bola (pé direito no ar)
            turn = turnDeg; s.r = v(-0.1, 0.16, 0.1); s.twist = 0f; k(0.2f, 0.8f)
            s.r = g(-0.16, 0.1); s.endR = V3.FWD; s.poleR = v(-0.25, 0, 1); k(0.2f, 0.6f)
            step(Side.L, g(0.14, 0.45), 0.3f, root = v(0, 0.88, 0.25), effort = 0.8f)
            step(Side.R, g(-0.14, 0.72), 0.3f, root = v(0, 0.88, 0.5), effort = 0.8f, hold = 0.2f)
            step(Side.R, g(-0.16, 0.1), 0.4f, root = v(0, 0.88, 0.25), effort = 0.3f)
            step(Side.L, g(0.14, 0), 0.4f, root = v(0, 0.88, 0), effort = 0.3f)
            s.r = v(-0.1, 0.16, 0.1); k(0.2f, 0.3f)
            turn = 0f; k(0.3f, 0.3f)
            s.r = g(-0.14, 0); k(0.2f, 0.2f)
        }
    }

    // =====================================================================================
    // Goleiro
    // =====================================================================================

    fun gkBase() = motion(View.FRENTE) { shuffle(gkStance(), 0.21f, 0.32f, 3, 0.34f) }

    fun gkCruzado() = motion(View.FRENTE) { shuffle(gkStance(0.18f), 0.18f, 0.55f, 2, 0.38f, cross = true) }

    fun gkReflexo() = motion(View.FRENTE) {
        val base = gkStance()
        seq(base) {
            k(0.14f, 0.3f, hold = 0.35f)
            s.root = base.root + v(0, 0.05, 0); s.l = base.l + v(0, 0.04, 0); s.r = base.r + v(0, 0.04, 0); k(0.12f, 0.5f)
            s.root = base.root; s.l = base.l; s.r = base.r; k(0.1f, 0.6f)
            s.armL = fk(D.dir(112, 78), 12f); s.armR = mirror(fk(D.dir(108, -30), 18f)); s.roll = -10f; s.neck = -8f
            step(Side.L, g(0.76, 0.06), 0.24f, root = v(0.38, 0.72, 0.03), lift = 0.08f, effort = 1f, hold = 0.3f)
            s.arms(GK_READY); s.roll = 0f; s.neck = base.neck
            step(Side.L, base.l, 0.4f, root = base.root, lift = 0.05f, effort = 0.5f)
        }
        mirrorAll()
    }

    fun gkQueda() = motion(View.FRENTE) {
        val kneel = St(
            root = v(0, 0.57, 0), pitch = 4f, flex = 4f, neck = -6f, l = v(0.12, 0.1, -0.42), r = v(-0.12, 0.1, -0.42),
            endL = v(0, -0.25, -1).norm(), endR = v(0, -0.25, -1).norm(), poleL = v(0.1, -0.3, 1), poleR = v(-0.1, -0.3, 1),
        ).apply { arms(fk(D.dir(100, 8), 25f)) }
        prop(Gear.mat(V3.ZERO, length = 2.4f, width = 1.0f, alongX = true), Gear.ball(BR, WHITE))
        seq(kneel) {
            k(0.5f, 0.2f, hold = 0.5f)
            s.root = v(0.2, 0.58, 0); s.roll = -36f; s.arms(fk(D.dir(125, 5), 20f)); k(0.3f, 0.8f)
            s.root = v(0.42, 0.24, 0); s.roll = -84f; s.l = v(0.05, 0.13, -0.3); s.r = v(0.1, 0.3, -0.32); s.poleL = v(-0.3, 0.35, 1); s.poleR = v(-0.3, 0.45, 1)
            s.arms(fk(D.dir(150, 0), 12f)); s.neck = 0f
            k(0.7f, 1f, hold = 0.6f)
            s.root = v(0.2, 0.58, 0); s.roll = -36f; s.l = kneel.l; s.r = kneel.r; s.poleL = kneel.poleL; s.poleR = kneel.poleR; s.arms(fk(D.dir(110, 5), 25f)); s.neck = -6f
            k(0.5f, 0.4f)
        }
        mirrorAll()
    }

    fun gkPegadaW() = motion(View.DESTAQUE) {
        val pole = v(0.7, -0.6, -0.3)
        val base = St(root = v(0, 0.86, 0), pitch = 10f, flex = 4f, neck = -4f, l = g(0.2, 0), r = g(-0.2, 0), poleL = v(0.35, 0, 1), poleR = v(-0.35, 0, 1))
        fun St.hands(x: Number, y: Number, z: Number) = arms(ik(x, y, z, pole = pole))
        base.hands(0.1, 1.2, 0.3)
        prop(wall(2.2f), Gear.ball(BR, WHITE))
        seq(base) {
            k(0.3f, 0.3f, hold = 0.3f)
            s.hands(0.09, 1.32, 0.6); k(0.35f, 1f, hold = 0.15f)
            s.hands(0.1, 1.2, 0.3); k(0.3f, 0.5f, hold = 0.2f)
            s.hands(0.09, 1.72, 0.42); s.neck = -20f; k(0.35f, 1f, hold = 0.15f)
            s.hands(0.1, 1.2, 0.3); s.neck = -4f; k(0.35f, 0.5f, hold = 0.2f)
            s.root = v(0, 0.6, -0.12); s.pitch = 38f; s.neck = -25f; s.hands(0.1, 0.46, 0.4); k(0.4f, 1f, hold = 0.2f)
            s.root = base.root; s.pitch = base.pitch; s.neck = base.neck; s.hands(0.1, 1.2, 0.3); k(0.35f, 0.4f)
        }
    }

    fun gkTenis() = motion(View.DESTAQUE) {
        val pole = v(0.8, -0.6, -0.2)
        val ready = ik(0.2, 1.0, 0.32, pole = pole)
        val base = gkStance().apply { root = v(0, 0.78, 0); arms(ready) }
        prop(wall(2.0f), Prop { s ->
            val h = if (s.hand(Side.L).z > s.hand(Side.R).z) s.hand(Side.L) else s.hand(Side.R)
            listOf(sphere(h + v(0, 0, 0.04), 0.035f, YELLOW))
        })
        seq(base) {
            k(0.3f, 0.3f, hold = 0.2f)
            s.armR = mirror(ik(0.16, 1.18, 0.6, pole = pole)); k(0.2f, 0.6f, hold = 0.05f)
            s.armR = base.armR; k(0.15f, 0.4f)
            s.armL = ik(0.48, 0.9, 0.48, pole = pole); s.root = v(0.14, 0.75, 0.02); s.roll = -8f; k(0.3f, 1f, hold = 0.2f)
            s.armL = base.armL; s.root = base.root; s.roll = 0f; k(0.3f, 0.3f)
        }
        mirrorAll()
    }

    fun gkCruzamento() = motion(View.LADO) {
        val ready = ik(0.17, -0.42, 0.3, Frame.CHEST, pole = v(0.8, -0.5, -0.3))
        val back = ik(0.24, -0.48, -0.1, Frame.CHEST, pole = v(0.5, -0.2, -1))
        val up = ik(0.1, 0.5, 0.28, Frame.CHEST, pole = v(0.8, 0.2, -0.3))
        val chest = ik(0.1, -0.18, 0.3, Frame.CHEST, pole = v(0.8, -0.6, -0.3))
        val st = St(root = v(0, 0.9, -0.35), pitch = 8f, l = g(0.13, -0.33), r = g(-0.13, -0.38)).apply { arms(ready) }
        seq(st) {
            k(0.3f, 0.2f, hold = 0.3f)
            step(Side.R, g(-0.12, -0.02), 0.34f, root = v(0, 0.88, -0.15))
            s.arms(back); s.pitch = 18f
            step(Side.L, g(0.12, 0.42), 0.34f, root = v(0, 0.8, 0.3), lift = 0.06f, effort = 0.8f)
            s.arms(up); s.pitch = -2f; s.neck = -20f; s.root = v(0, 1.22, 0.5)
            s.l = v(0.12, 0.42, 0.42); s.endL = v(0, -0.6, 1).norm()
            s.r = v(-0.1, 0.78, 0.8); s.endR = v(0, -0.5, 1).norm(); s.poleR = v(0, 0.3, 1)
            k(0.22f, 1f, hold = 0.08f)
            s.arms(chest); s.root = v(0, 1.1, 0.55); s.neck = -6f; s.pitch = 6f; k(0.22f, 0.8f)
            s.l = g(0.13, 0.55); s.r = g(-0.13, 0.55); s.endL = V3.FWD; s.endR = V3.FWD; s.poleR = v(-0.25, 0, 1)
            s.root = v(0, 0.78, 0.55); s.pitch = 20f; k(0.35f, 0.8f, hold = 0.15f)
            s.root = v(0, 0.9, 0.52); s.pitch = 8f; k(0.3f, 0.3f)
            step(Side.L, g(0.13, 0.08), 0.42f, root = v(0, 0.9, 0.3), effort = 0.2f)
            step(Side.R, g(-0.13, -0.38), 0.45f, root = v(0, 0.9, -0.05), effort = 0.2f)
            s.arms(ready)
            step(Side.L, g(0.13, -0.33), 0.4f, root = v(0, 0.9, -0.35), effort = 0.2f)
        }
    }

    fun gkReposicaoMao() = motion(View.DESTAQUE) {
        val holdArm = fk(D.dir(35, -12), 105f)
        val st = St(root = v(0, 0.92, -0.2), pitch = 6f, l = g(0.13, -0.2), r = g(-0.14, -0.26)).apply { arms(holdArm) }
        prop(wall(2.6f, h = 2.6f, marks = listOf(v(0, 1.9, 2.59))), Prop { s ->
            listOf(sphere(s.hand(Side.R) + s.arm(Side.R).endDir * 0.09f, BR, WHITE))
        })
        seq(st) {
            k(0.3f, 0.2f, hold = 0.3f)
            s.armL = fk(D.dir(95, 10), 10f); s.armR = mirror(fk(D.dir(125, 150), 35f)); s.twist = -30f; s.pitch = 2f
            step(Side.L, g(0.15, 0.3), 0.5f, root = v(0.02, 0.88, 0.05), effort = 0.6f, hold = 0.1f)
            s.armR = mirror(fk(D.dir(165, 15), 10f)); s.twist = 10f; s.pitch = 12f; s.armL = fk(D.dir(40, 40), 30f); k(0.16f, 1f)
            s.armR = mirror(fk(D.dir(55, -35), 25f)); s.twist = 28f; s.pitch = 24f; s.root = v(0.02, 0.86, 0.1); k(0.4f, 0.7f, hold = 0.15f)
            s.arms(holdArm); s.twist = 0f; s.pitch = 6f
            step(Side.L, g(0.13, -0.2), 0.5f, root = v(0, 0.92, -0.2), effort = 0.2f)
        }
    }

    fun gkTiroDeMeta() = motion(View.DESTAQUE) {
        addKeys(kickKeys(K.INSTEP, approach = 2, follow = 1f, lean = -10f))
        prop(kickedBall(v(0, 2.4, 3.8)))
    }

    // =====================================================================================
    // Zagueiro
    // =====================================================================================

    fun zgCabeceio() = motion(View.LADO) {
        headerJump(withBall = true)
        val from = v(0, 1.9, 1.9)
        prop(wall(2.05f), ballAt { s -> lerp(from, forehead(s), smooth((s.pelvis.y - 0.95f) / 0.3f)) })
    }

    fun zgCabeceioSemBola() = motion(View.LADO) { headerJump(withBall = false) }

    fun zgGiroQuadril() = motion(View.DESTAQUE) {
        gait(BACKPEDAL, effort = 0.6f, cycles = 2)
        val drop = St(root = v(-0.06, 0.82, -0.08), yaw = -55f, pitch = 16f, neck = -10f, l = g(0.14, 0.02), r = g(-0.3, -0.32)).pose()
        hopTo(drop, 0.12f)
        key(drop, hold = 0.05f, move = 0.18f, effort = 1f)
        addKeys(build { gait(SPRINT, effort = 0.9f, cycles = 2) }) { it.turned(-135f) }
        hopTo(move = 0.3f)
        hidden += View.CIMA
    }

    fun zgDesarme() = motion(View.DESTAQUE) {
        val st = St(
            root = v(-0.04, 0.8, 0), yaw = 30f, pitch = 16f, flex = 4f, neck = -14f, l = g(0.12, 0.2), r = g(-0.2, -0.2),
            endL = v(0.5, 0, 1).norm(), endR = v(0.5, 0, 1).norm(), poleL = v(0.4, 0, 1), poleR = v(0.2, 0, 1),
        ).apply { arms(fk(D.dir(35, 55), 45f)) }
        seq(st) {
            k(0.3f, 0.4f, hold = 0.3f)
            step(Side.R, g(-0.24, -0.4), 0.3f, root = v(-0.06, 0.8, -0.12), lift = 0.05f)
            step(Side.L, g(0.1, -0.05), 0.3f, root = v(-0.06, 0.8, -0.2), lift = 0.05f, hold = 0.2f)
            s.l = v(0.1, 0.13, 0.5); s.endL = v(0.2, -0.3, 1).norm(); s.root = v(-0.02, 0.74, 0.0); s.pitch = 22f; k(0.16f, 1f, hold = 0.12f)
            s.l = g(0.1, -0.05); s.endL = v(0.5, 0, 1).norm(); s.root = v(-0.06, 0.8, -0.2); s.pitch = 16f; k(0.25f, 0.6f, hold = 0.2f)
            step(Side.L, g(0.12, 0.2), 0.3f, root = v(-0.05, 0.8, -0.08))
            step(Side.R, g(-0.2, -0.2), 0.3f, root = st.root)
        }
        mirrorAll(hop = true)
    }

    fun zgLancamento() = motion(View.DESTAQUE) {
        addKeys(kickKeys(K.INSTEP, approach = 2, follow = 0.9f, lean = -6f))
        prop(wall(2.6f, h = 2.6f, marks = listOf(v(0, 1.8, 2.59))), kickedBall(v(0, 3.4, 4.3)))
    }

    fun zgBackpedal() = motion(View.LADO) {
        gait(BACKPEDAL, effort = 0.6f, cycles = 2)
        val plant = St(root = v(0, 0.76, -0.05), yaw = 90f, pitch = 22f, neck = -10f, l = g(0.05, 0.25), r = g(-0.05, -0.3)).pose()
        hopTo(plant, 0.14f)
        key(plant, hold = 0.05f, move = 0.2f, effort = 1f)
        addKeys(build { gait(SPRINT, effort = 0.9f, cycles = 2) }) { it.turned(180f) }
        hopTo(move = 0.3f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Volante
    // =====================================================================================

    fun voPassePrimeira() = motion(View.DESTAQUE) {
        addKeys(kickKeys(K.INSIDE, approach = 0, follow = 0.2f, lean = 4f, ready = 0.1f))
        mirrorAll()
        prop(wall(2.0f), kickedBall(v(0, 0, 4.3)))
    }

    fun voDominio() = motion(View.DESTAQUE) {
        receiveTurn(100f, scan = false, withBall = true)
        prop(wall(2.0f))
    }

    fun voConducaoCurta() = motion(View.DESTAQUE) {
        val angles = listOf(0f, 0f, 75f, 75f, 0f, 0f, -75f, -75f)
        for ((i, a) in angles.withIndex()) {
            val next = angles[(i + 1) % angles.size]
            for (j in 0 until BALL_JOG.steps) {
                val ph = j.toFloat() / BALL_JOG.steps
                val ang = if (next != a && ph > 0.5f) lerp(a, next, smooth((ph - 0.5f) * 2f)) else a
                key(BALL_JOG.pose(ph).turned(ang), hold = 0f, move = BALL_JOG.period / BALL_JOG.steps, effort = 0.8f, ease = Ease.LINEAR)
            }
        }
        prop(dribbleBall(), cones(1.2 to 1.2, -1.2 to 1.2, 1.2 to -1.2, -1.2 to -1.2))
    }

    fun voIntermitente() = motion(View.LADO) {
        gait(SPRINT, effort = 1f, cycles = 3)
        gait(JOG, effort = 0.4f, cycles = 3)
        hidden += View.CIMA
    }

    fun voCobertura() = motion(View.DESTAQUE) {
        val st = St(root = v(0, 0.82, 0), pitch = 18f, neck = -12f, l = g(0.2, 0), r = g(-0.2, 0)).apply { arms(fk(D.dir(30, 25), 60f)) }
        shuffle(st, 0.2f, 0.35f, 2, 0.32f)
        val x0 = keys.first().pose.root.x
        val sprint = build { gait(SPRINT, effort = 0.9f, cycles = 2) }
        hopTo(sprint.first().pose.moved(v(x0, 0, 0)), 0.15f)
        addKeys(sprint) { it.moved(v(x0, 0, 0)) }
        hopTo(move = 0.3f)
    }

    // =====================================================================================
    // Meia
    // =====================================================================================

    private fun dribbleBall() = ballAt { s ->
        val f = s.pelvisRot.apply(V3.FWD).let { v(it.x, 0, it.z).norm() }
        val p = v(s.pelvis.x, 0, s.pelvis.z)
        val ahead = Side.entries.maxOf { (s.leg(it).end - p) dot f }
        p + f * (maxOf(ahead, 0f) + 0.3f) + v(0, BR, 0)
    }

    fun meSlalom() = motion(View.DESTAQUE) {
        val n = 4
        for (c in 0 until n) for (j in 0 until BALL_JOG.steps) {
            val ph = j.toFloat() / BALL_JOG.steps
            val u = (c + ph) / n
            key(BALL_JOG.pose(ph).turned(24f * sin(2 * PIf * u)), hold = 0f, move = BALL_JOG.period / BALL_JOG.steps, effort = 0.8f, ease = Ease.LINEAR)
        }
        prop(dribbleBall(), cones(0 to 1.1, 0 to 2.0, 0 to -1.1))
    }

    fun mePasseDuasPernas() = motion(View.DESTAQUE) {
        addKeys(kickKeys(K.INSIDE, approach = 1, follow = 0.3f, lean = 4f, ready = 0.15f))
        mirrorAll()
        prop(wall(2.0f, marks = listOf(v(0.5, 0.35, 1.99), v(-0.5, 0.35, 1.99))), kickedBall(v(0.32, 0, 4.0)))
    }

    fun meScanningBola() = motion(View.DESTAQUE) {
        receiveTurn(-110f, scan = true, withBall = true)
        prop(wall(2.0f))
    }

    fun meScanningSemBola() = motion(View.DESTAQUE) { receiveTurn(120f, scan = true, withBall = false) }

    fun meFinta() = motion(View.DESTAQUE) {
        val st = St(root = v(0, 0.9, -0.6), pitch = 10f, l = g(0.12, -0.55), r = g(-0.12, -0.65))
        seq(st) {
            k(0.2f, 0.3f, hold = 0.2f)
            step(Side.L, g(0.12, -0.25), 0.3f, root = v(0, 0.9, -0.35))
            step(Side.R, g(-0.12, 0.05), 0.3f, root = v(0, 0.88, -0.05))
            s.roll = -10f; s.neck = -10f; s.armL = fk(D.dir(45, 70), 40f); s.armR = mirror(fk(D.dir(30, -20), 60f))
            step(Side.L, g(0.45, 0.25), 0.3f, root = v(0.15, 0.8, 0.15), effort = 1f, hold = 0.08f)
            s.roll = 8f; s.armR = mirror(fk(D.dir(45, 70), 40f)); s.armL = fk(D.dir(30, -20), 60f)
            step(Side.R, g(-0.35, 0.5), 0.26f, root = v(-0.08, 0.8, 0.36), effort = 1f)
            s.roll = 0f; s.pitch = 16f; s.arms(RUN_ARM)
            step(Side.L, g(-0.2, 0.85), 0.24f, root = v(-0.22, 0.88, 0.72), effort = 0.9f)
            step(Side.R, g(-0.45, 1.15), 0.24f, root = v(-0.33, 0.88, 1.02), effort = 0.9f, hold = 0.15f)
            s.pitch = 8f
            step(Side.L, g(-0.2, 0.7), 0.4f, root = v(-0.2, 0.9, 0.8), effort = 0.2f)
            step(Side.R, g(-0.24, 0.3), 0.4f, root = v(-0.12, 0.9, 0.45), effort = 0.2f)
            step(Side.L, g(0.12, -0.1), 0.45f, root = v(0, 0.9, -0.15), effort = 0.2f)
            step(Side.R, g(-0.12, -0.65), 0.45f, root = v(0, 0.9, -0.5), effort = 0.2f)
            s.pitch = 10f
            step(Side.L, g(0.12, -0.55), 0.35f, root = v(0, 0.9, -0.6), effort = 0.2f)
        }
        mirrorAll()
    }

    fun mePedalada() = motion(View.DESTAQUE) {
        prop(ballAt { s ->
            val t = smooth((s.pelvis.x - 0.02f) / 0.18f)
            v(0.42f * t, BR, 0.34f + 0.3f * t)
        })
        val st = St(root = v(0, 0.86, 0), pitch = 14f, neck = -22f, l = g(0.15, 0), r = g(-0.15, 0)).apply { arms(fk(D.dir(30, 45), 40f)) }
        seq(st) {
            k(0.3f, 0.3f, hold = 0.3f)
            s.roll = 6f; s.root = v(-0.03, 0.85, 0.02)
            s.r = v(-0.02, 0.34, 0.18); s.endR = v(0, -0.4, 1).norm(); k(0.16f, 0.7f)
            s.r = v(-0.18, 0.34, 0.44); s.endR = v(-0.7, -0.3, 0.6).norm(); k(0.16f, 0.8f)
            s.r = g(-0.34, 0.3); s.endR = V3.FWD; s.root = v(-0.1, 0.82, 0.12); s.roll = 10f; k(0.2f, 1f, hold = 0.1f)
            s.l = v(0.03, 0.12, 0.08); s.endL = v(0.5, -0.2, 1).norm(); s.root = v(-0.02, 0.84, 0.14); s.roll = 0f; k(0.16f, 0.8f)
            s.l = g(0.32, 0.5); s.endL = v(0.6, 0, 1).norm(); s.root = v(0.2, 0.86, 0.32); s.roll = -6f; k(0.25f, 1f, hold = 0.2f)
            s.roll = 0f; s.endL = V3.FWD
            step(Side.R, g(-0.15, 0.05), 0.45f, root = v(0.05, 0.86, 0.12), effort = 0.2f)
            step(Side.L, g(0.15, 0), 0.4f, root = v(0, 0.86, 0), effort = 0.2f)
        }
    }

    fun meChuteMedia() = motion(View.DESTAQUE) {
        addKeys(kickKeys(K.INSTEP, approach = 2, follow = 0.9f, lean = 10f))
        prop(goal(3.2f, half = 1.2f, h = 1.1f), kickedBall(v(0, 1.2, 5.7)))
    }

    // =====================================================================================
    // Atacante
    // =====================================================================================

    fun atPrimeira() = motion(View.DESTAQUE) {
        addKeys(kickKeys(K.INSTEP, approach = 0, follow = 0.5f, lean = 6f, ready = 0.15f))
        prop(
            static(box(v(-1.5, 0, 0.0), v(-1.42, 1.3, 1.6), WALL)),
            goal(2.4f, half = 0.8f, cx = 0.5f),
            kickedBall(v(0.9, 0.5, 5.2)),
        )
    }

    fun atPeitoDoPe() = motion(View.DESTAQUE) {
        addKeys(kickKeys(K.INSTEP, approach = 1, follow = 0.8f, lean = 8f))
        prop(goal(2.5f), kickedBall(v(0, 1.0, 4.6)))
    }

    /** Finta para a esquerda e saída para a direita com a bola (raiz vai para -x). */
    private fun dribbleStart(): St = St(root = v(0, 0.86, 0), pitch = 14f, neck = -22f, l = g(0.15, 0), r = g(-0.15, 0)).apply { arms(fk(D.dir(30, 45), 40f)) }

    private fun Seq.feintAndCut() {
        k(0.3f, 0.3f, hold = 0.3f)
        s.roll = -10f; s.armL = fk(D.dir(45, 70), 40f); s.armR = mirror(fk(D.dir(30, -20), 60f))
        step(Side.L, g(0.42, 0.18), 0.28f, root = v(0.14, 0.8, 0.06), effort = 1f, hold = 0.1f)
        s.roll = 8f; s.armR = mirror(fk(D.dir(45, 70), 40f)); s.armL = fk(D.dir(30, -20), 60f); s.endR = v(-0.5, 0, 1).norm()
        step(Side.R, g(-0.42, 0.35), 0.24f, root = v(-0.1, 0.82, 0.2), effort = 1f)
    }

    fun atDrible1x1() = motion(View.DESTAQUE) {
        prop(
            ballAt { s -> val t = smooth((-s.pelvis.x - 0.02f) / 0.25f); v(-0.5f * t, BR, 0.36f + 0.9f * t) },
            cones(0 to 0.95, -0.78 to 1.6, -0.22 to 1.6, 0.22 to 1.6, 0.78 to 1.6),
        )
        seq(dribbleStart()) {
            feintAndCut()
            s.roll = 0f; s.pitch = 16f; s.arms(RUN_ARM); s.endR = V3.FWD
            step(Side.L, g(-0.2, 0.7), 0.24f, root = v(-0.3, 0.86, 0.5), effort = 0.9f)
            step(Side.R, g(-0.5, 1.0), 0.24f, root = v(-0.4, 0.88, 0.8), effort = 0.9f, hold = 0.2f)
            s.pitch = 10f
            step(Side.R, g(-0.4, 0.55), 0.4f, root = v(-0.35, 0.88, 0.62), effort = 0.2f)
            step(Side.L, g(0.0, 0.3), 0.45f, root = v(-0.18, 0.88, 0.38), effort = 0.2f)
            step(Side.R, g(-0.15, 0.0), 0.45f, root = v(-0.05, 0.86, 0.12), effort = 0.2f)
            s.pitch = 14f; s.arms(fk(D.dir(30, 45), 40f))
            step(Side.L, g(0.15, 0), 0.4f, root = v(0, 0.86, 0), effort = 0.2f)
        }
    }

    fun atAposDrible() = motion(View.DESTAQUE) {
        val d = v(-0.4, 0, 0.3)
        fun restFor(px: Float): V3 { val t = smooth((-px - 0.02f) / 0.2f); return v(0, BR, BZ) + d * t }
        prop(goal(3.0f, half = 1.0f), cones(0 to 1.2), kickedBall(v(0.15, 0.8, 4.4), rest = { s -> restFor(s.pelvis.x) }))
        seq(dribbleStart()) {
            feintAndCut()
            s.roll = 0f; s.arms(fk(D.dir(18, 12), 30f)); s.pitch = 6f; s.neck = -6f; s.endR = V3.FWD
            step(Side.L, g(-0.28, -0.06), 0.35f, root = v(-0.3, 0.9, 0.0))
            step(Side.R, g(-0.52, -0.12), 0.35f, root = v(-0.4, 0.92, -0.06))
        }
        val kick = kickKeys(K.INSTEP, approach = 0, follow = 0.8f, lean = 8f, ready = 0.05f)
        addKeys(kick.drop(1)) { it.moved(d) }
        val back = St(root = v(-0.4, 0.92, -0.06), pitch = 6f, l = g(-0.28, -0.06), r = g(-0.52, -0.12)).apply { arms(fk(D.dir(18, 12), 30f)) }
        seq(back) {
            step(Side.R, g(-0.3, -0.05), 0.4f, root = v(-0.2, 0.9, -0.05), effort = 0.2f)
            s.pitch = 14f; s.neck = -22f; s.arms(fk(D.dir(30, 45), 40f))
            step(Side.L, g(0.15, 0), 0.4f, root = v(-0.08, 0.87, 0), effort = 0.2f)
            step(Side.R, g(-0.15, 0), 0.35f, root = v(0, 0.86, 0), effort = 0.2f)
        }
    }

    fun atCabeceio() = motion(View.LADO) {
        val toss = v(0, 2.0, 0.35)
        val target = v(0, 0.25, 2.3)
        prop(goal(2.5f), ballAt { s ->
            val t = ((s.pose.flex + 10f) / 22f).coerceIn(0f, 1f)
            val fh = forehead(s)
            if (t < 0.5f) lerp(toss, fh, smooth(t * 2)) else lerp(fh, target, smooth((t - 0.5f) * 2))
        })
        val up = ik(0.1, 0.42, 0.4, Frame.CHEST, pole = v(0.8, -0.2, -0.3))
        val guard = ik(0.34, -0.05, 0.22, Frame.CHEST, pole = v(0.6, -0.6, -0.5))
        val st = St(root = v(0, 0.9, 0), pitch = 2f, flex = -10f, neck = -30f, l = g(0.14, 0.12), r = g(-0.14, -0.18)).apply { arms(up) }
        seq(st) {
            k(0.35f, 0.4f, hold = 0.3f)
            s.root = v(0, 0.85, -0.04); s.pitch = -8f; s.neck = -26f; s.arms(guard); k(0.2f, 0.8f, hold = 0.05f)
            s.root = v(0, 0.87, 0.05); s.pitch = 14f; s.flex = 12f; s.neck = 14f; k(0.35f, 1f, hold = 0.3f)
            s.pitch = 4f; s.flex = 0f; s.neck = -6f; k(0.4f, 0.3f, hold = 0.2f)
        }
    }

    fun atAceleracao() = motion(View.LADO) {
        val start = St(root = v(0, 0.84, 0), pitch = 14f, neck = -10f, l = g(0.2, 0), r = g(-0.2, 0)).apply { arms(fk(D.dir(25, 20), 60f)) }.pose().turned(90f)
        key(start, hold = 0.6f, move = 0.25f, effort = 0.3f)
        val sprint = build {
            gait(SPRINT, effort = 1f, cycles = 1) { p, ph -> p.copy(pitch = p.pitch + 14f * (1 - ph)) }
            gait(SPRINT, effort = 1f, cycles = 1)
            gait(JOG, effort = 0.4f, cycles = 1)
        }
        hopTo(sprint.first().pose, 0.15f)
        addKeys(sprint)
        hopTo(move = 0.3f)
        hidden += View.CIMA
    }

    fun atRuptura() = motion(View.DESTAQUE) {
        gait(BACKPEDAL.copy(period = 0.7f), effort = 0.4f, cycles = 1)
        val sprint = build { gait(SPRINT, effort = 1f, cycles = 2) { p, _ -> p.copy(neckTwist = -55f, twist = -10f) } }
        val first = sprint.first().pose.turned(35f)
        hopTo(first, 0.2f)
        addKeys(sprint) { it.turned(35f) }
        addKeys(build { gait(JOG, effort = 0.3f, cycles = 1) }) { it.turned(35f) }
        hopTo(move = 0.3f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Gerais
    // =====================================================================================

    fun embaixadinhas() = motion(View.LADO) {
        prop(ballAt { s ->
            val a = if (s.leg(Side.L).end.y > s.leg(Side.R).end.y) s.leg(Side.L).end else s.leg(Side.R).end
            val y = a.y + 0.14f + 2.2f * (0.3f - a.y).coerceAtLeast(0f)
            v(a.x * 0.5f, y, 0.3f)
        })
        val arms = fk(D.dir(40, 65), 35f)
        val neutral = St(root = v(0, 0.9, -0.03), pitch = 6f, neck = -28f, l = g(0.12, -0.03), r = g(-0.12, 0.0)).apply { this.arms(arms) }
        val touch = neutral.copy().apply {
            r = v(-0.08, 0.3, 0.2); endR = v(0, 0.15, 1).norm(); poleR = v(0, 0.2, 1); root = v(0.02, 0.89, -0.04); neck = -30f
        }
        alternate(neutral.pose(), touch.pose(), toA = 0.28f, back = 0.28f, holdA = 0.03f, holdNeutral = 0.02f)
        hidden += View.CIMA
    }

    fun conducaoEmLinha() = motion(View.LADO) {
        gait(BALL_JOG, effort = 0.8f, cycles = 3)
        prop(dribbleBall())
        hidden += View.CIMA
    }

    fun toquesNaSola() = motion(View.DESTAQUE) {
        prop(staticBall(v(0, BR, 0.34)))
        val toe = v(0, -0.3, 1).norm()
        val a = St(root = v(0, 0.92, -0.06), pitch = 4f, neck = -26f, l = v(0.05, 0.3, 0.18), r = g(-0.13, -0.08), endL = toe,
            armL = swingArm(30f, 80f), armR = mirror(swingArm(-30f, 80f)))
        val mid = a.copy(root = v(0, 0.94, -0.06), l = v(0.09, 0.2, 0.08), r = v(-0.09, 0.2, 0.06), endL = toe, endR = toe,
            armL = swingArm(0f, 80f), armR = mirror(swingArm(0f, 80f)))
        val p = a.pose(); val m = mid.pose()
        cycle(p, m, p.mirrored(), m.mirrored(), each = 0.12f, effort = 0.7f)
    }

    fun ticTac() = motion(View.FRENTE) {
        prop(ballAt { s -> v((s.leg(Side.L).end.x + s.leg(Side.R).end.x) * 0.5f, BR, 0.1f) })
        val a = St(root = v(-0.02, 0.88, -0.04), pitch = 6f, neck = -28f, l = g(0.09, 0.02), r = g(-0.22, 0.0),
            endL = v(0.4, 0, 1).norm(), endR = v(-0.3, 0, 1).norm()).apply { arms(fk(D.dir(30, 50), 40f)) }
        val mid = a.copy(root = v(0, 0.9, -0.04), l = v(0.16, AY + 0.04f, 0.01), r = v(-0.16, AY + 0.04f, 0.01))
        val p = a.pose(); val m = mid.pose()
        cycle(p, m, p.mirrored(), m.mirrored(), each = 0.13f, effort = 0.6f)
    }

    fun aceleracao1020() = motion(View.LADO) {
        val start = St(root = v(0, 0.78, -0.05), pitch = 32f, neck = -22f, l = g(0.1, 0.3), r = g(-0.1, -0.35),
            armL = fk(D.dir(40, 175), 60f), armR = mirror(fk(D.dir(55, 0), 85f))).pose()
        key(start, hold = 0.6f, move = 0.25f, effort = 0.4f)
        val sprint = build {
            gait(SPRINT, effort = 1f, cycles = 1) { p, ph -> p.copy(pitch = p.pitch + 16f * (1 - ph)) }
            gait(SPRINT, effort = 1f, cycles = 2)
            gait(JOG, effort = 0.4f, cycles = 1)
        }
        hopTo(sprint.first().pose, 0.15f)
        addKeys(sprint)
        hopTo(move = 0.3f)
        hidden += View.CIMA
    }

    private fun ladderProp(z0: Float, n: Int, dz: Float, half: Float = 0.25f): Prop {
        val out = mutableListOf<Shape>()
        val z1 = z0 + n * dz
        out += Rod(v(half, 0.012, z0), v(half, 0.012, z1), 0.012f, YELLOW)
        out += Rod(v(-half, 0.012, z0), v(-half, 0.012, z1), 0.012f, YELLOW)
        for (i in 0..n) out += Rod(v(-half, 0.012, z0 + i * dz), v(half, 0.012, z0 + i * dz), 0.01f, YELLOW)
        return static(out)
    }

    fun escada() = motion(View.DESTAQUE) {
        val n = 4; val dz = 0.45f; val z0 = -0.9f
        prop(ladderProp(z0, n, dz))
        val st = St(root = v(0, 0.88, z0 - 0.3f), pitch = 10f, neck = -22f, l = g(0.1, z0 - 0.25f), r = g(-0.1, z0 - 0.32f))
        seq(st) {
            k(0.2f, 0.3f, hold = 0.25f)
            for (i in 0 until n) {
                val zc = z0 + dz * (i + 0.5f)
                s.armL = swingArm(35f, 85f); s.armR = mirror(swingArm(-35f, 85f))
                step(Side.L, g(0.09, zc), 0.17f, root = v(0, 0.88, zc - 0.12f), lift = 0.12f, effort = 0.8f)
                s.armL = swingArm(-35f, 85f); s.armR = mirror(swingArm(35f, 85f))
                step(Side.R, g(-0.09, zc - 0.02f), 0.17f, root = v(0, 0.88, zc - 0.05f), lift = 0.12f, effort = 0.8f)
            }
            s.arms(RUN_ARM)
            step(Side.L, g(0.1, z0 + n * dz + 0.25f), 0.2f, root = v(0, 0.88, z0 + n * dz + 0.1f), lift = 0.1f)
            step(Side.R, g(-0.1, z0 + n * dz + 0.2f), 0.2f, root = v(0, 0.88, z0 + n * dz + 0.2f), lift = 0.1f, hold = 0.25f)
            for (i in n - 1 downTo 0) {
                val zc = z0 + dz * (i + 0.5f)
                step(Side.R, g(-0.09, zc - 0.02f), 0.2f, root = v(0, 0.88, zc + 0.05f), lift = 0.1f, effort = 0.6f)
                step(Side.L, g(0.09, zc), 0.2f, root = v(0, 0.88, zc), lift = 0.1f, effort = 0.6f)
            }
            step(Side.R, g(-0.1, z0 - 0.32f), 0.22f, root = v(0, 0.88, z0 - 0.15f), lift = 0.1f)
            step(Side.L, g(0.1, z0 - 0.25f), 0.22f, root = v(0, 0.88, z0 - 0.3f), lift = 0.1f)
        }
    }

    fun marcasNoChao() = motion(View.DESTAQUE) {
        val w = 0.45f; val n = 4; val x0 = 0.9f
        val lines = mutableListOf<Shape>()
        for (i in 0..n) lines += Rod(v(x0 - i * w, 0.006, -0.2), v(x0 - i * w, 0.006, 0.2), 0.008f, WHITE)
        lines += Rod(v(x0, 0.006, -0.2), v(x0 - n * w, 0.006, -0.2), 0.008f, WHITE)
        lines += Rod(v(x0, 0.006, 0.2), v(x0 - n * w, 0.006, 0.2), 0.008f, WHITE)
        prop(static(lines))
        val xs = (0 until n).map { x0 - w * (it + 0.5f) }
        val st = St(root = v(xs[0], 0.86, -0.5), pitch = 12f, neck = -22f, l = g(xs[0] + 0.125f, -0.42), r = g(xs[0] - 0.125f, -0.42))
        seq(st) {
            k(0.2f, 0.3f, hold = 0.2f)
            for (i in 1 until n) {
                val xc = xs[i]
                s.armL = swingArm(30f, 85f); s.armR = mirror(swingArm(-30f, 85f))
                step(Side.R, g(xc - 0.08f, 0.0), 0.16f, root = v(xc + 0.15f, 0.86, -0.25), lift = 0.1f, effort = 0.8f)
                step(Side.L, g(xc + 0.08f, 0.02), 0.16f, root = v(xc, 0.86, -0.15), lift = 0.1f, effort = 0.8f)
                s.armL = swingArm(-30f, 85f); s.armR = mirror(swingArm(30f, 85f))
                step(Side.R, g(xc - 0.125f, -0.42), 0.16f, root = v(xc - 0.03f, 0.86, -0.35), lift = 0.1f, effort = 0.8f)
                step(Side.L, g(xc + 0.125f, -0.42), 0.16f, root = v(xc, 0.86, -0.5), lift = 0.1f, effort = 0.8f)
            }
            k(0.2f, 0.3f, hold = 0.2f)
        }
        mirrorAll()
    }

    /** Salto a pés juntos de [z0] até [z1] (por cima da barreira). */
    private fun Seq.hopForward(z0: Float, z1: Float) {
        s.root = v(0, 0.72, z0 - 0.05f); s.pitch = 28f; s.neck = -22f; s.arms(fk(D.dir(40, 180), 20f)); k(0.14f, 0.8f)
        s.root = v(0, 1.05, (z0 + z1) / 2); s.pitch = 12f; s.arms(fk(D.dir(95, 5), 30f))
        s.l = v(0.1, 0.4, (z0 + z1) / 2 - 0.02f); s.r = v(-0.1, 0.4, (z0 + z1) / 2 - 0.02f); s.endL = v(0, -0.5, 1).norm(); s.endR = s.endL
        k(0.2f, 1f)
        s.l = g(0.1, z1); s.r = g(-0.1, z1); s.endL = V3.FWD; s.endR = V3.FWD
        s.root = v(0, 0.76, z1 - 0.06f); s.pitch = 24f; s.arms(fk(D.dir(45, 10), 30f)); k(0.12f, 0.9f)
    }

    fun miniBarreiras() = motion(View.LADO) {
        val hurdles = mutableListOf<Shape>()
        for (z in listOf(-0.45f, 0.45f)) {
            hurdles += Rod(v(-0.3, 0.2, z), v(0.3, 0.2, z), 0.014f, ORANGE)
            hurdles += Rod(v(-0.3, 0, z), v(-0.3, 0.2, z), 0.012f, ORANGE)
            hurdles += Rod(v(0.3, 0, z), v(0.3, 0.2, z), 0.012f, ORANGE)
        }
        prop(static(hurdles))
        val st = St(root = v(0, 0.86, -0.95), pitch = 12f, neck = -16f, l = g(0.1, -0.95), r = g(-0.1, -0.95))
        val fwd = build {
            seq(st) {
                k(0.2f, 0.3f, hold = 0.2f)
                hopForward(-0.95f, 0.0f)
                hopForward(0.0f, 0.95f)
                s.root = v(0, 0.86, 0.95); s.pitch = 12f; s.arms(fk(D.dir(20, 8), 80f)); k(0.2f, 0.3f, hold = 0.15f)
            }
        }
        addKeys(fwd)
        fun spin(p: Pose, c: V3) = hopBetween(p, p, 0.08f).turned(90f, c)
        key(spin(fwd.last().pose, v(0, 0, 0.95)), hold = 0f, move = 0.25f, effort = 0.5f, ease = Ease.LINEAR)
        addKeys(fwd) { it.turned(180f) }
        key(spin(fwd.last().pose.turned(180f), v(0, 0, -0.95)), hold = 0f, move = 0.25f, effort = 0.5f, ease = Ease.LINEAR)
        hidden += View.CIMA
    }

    fun saltosLaterais() = motion(View.FRENTE) {
        prop(static(Rod(v(0, 0.006, -0.6), v(0, 0.006, 0.6), 0.01f, WHITE)))
        val c = 0.22f
        val st = St(root = v(c, 0.8, 0), pitch = 14f, neck = -12f, l = g(c + 0.1f, 0), r = g(c - 0.1f, 0)).apply { arms(fk(D.dir(35, 25), 60f)) }
        seq(st) {
            k(0.1f, 0.7f, hold = 0.1f)
            for (i in 0 until 4) {
                val from = if (i % 2 == 0) c else -c
                val to = -from
                s.root = v(0, 0.96, 0); s.l = v(0.1, AY + 0.16f, 0); s.r = v(-0.1, AY + 0.16f, 0); k(0.13f, 1f)
                s.root = v(to, 0.8, 0); s.l = g(to + 0.1f, 0); s.r = g(to - 0.1f, 0); k(0.13f, 0.8f)
            }
            // salto vertical máximo
            s.root = v(c, 0.68, -0.04); s.pitch = 26f; s.neck = -26f; s.arms(fk(D.dir(40, 175), 20f)); k(0.2f, 0.9f)
            s.root = v(c, 1.22, 0); s.pitch = 0f; s.neck = -18f; s.arms(fk(D.dir(170, 15), 10f))
            s.l = v(c + 0.1f, 0.4, 0); s.r = v(c - 0.1f, 0.4, 0); s.endL = v(0, -0.6, 1).norm(); s.endR = s.endL; k(0.25f, 1f, hold = 0.05f)
            s.root = v(c, 0.76, -0.02); s.pitch = 18f; s.neck = -12f; s.arms(fk(D.dir(35, 25), 60f))
            s.l = g(c + 0.1f, 0); s.r = g(c - 0.1f, 0); s.endL = V3.FWD; s.endR = V3.FWD; k(0.3f, 0.7f, hold = 0.1f)
        }
    }

    fun idaEVolta() = motion(View.DESTAQUE) {
        val sprint = build { gait(SPRINT, effort = 0.95f, cycles = 2) }
        val plant = St(root = v(0, 0.76, 0), pitch = 24f, neck = -10f, l = g(0.3, 0.1), r = g(-0.3, -0.1)).pose()
        for (a in listOf(0f, 180f)) {
            addKeys(sprint) { it.turned(a) }
            val pl = plant.turned(a + 90f)
            hopTo(pl, 0.14f)
            key(pl, hold = 0.05f, move = 0.2f, effort = 1f)
            hopTo(sprint.first().pose.turned(a + 180f), 0.15f)
        }
        hidden += View.CIMA
    }
}
