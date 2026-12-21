package br.com.rumoaos5km.motion.library

import br.com.rumoaos5km.motion.Body
import br.com.rumoaos5km.motion.Cable
import br.com.rumoaos5km.motion.Fk
import br.com.rumoaos5km.motion.Frame
import br.com.rumoaos5km.motion.Gear
import br.com.rumoaos5km.motion.Ik
import br.com.rumoaos5km.motion.Motion
import br.com.rumoaos5km.motion.Palette
import br.com.rumoaos5km.motion.Pose
import br.com.rumoaos5km.motion.Prop
import br.com.rumoaos5km.motion.Rig
import br.com.rumoaos5km.motion.Rod
import br.com.rumoaos5km.motion.Rot
import br.com.rumoaos5km.motion.Shape
import br.com.rumoaos5km.motion.Side
import br.com.rumoaos5km.motion.Skeleton
import br.com.rumoaos5km.motion.StaticProp
import br.com.rumoaos5km.motion.V3
import br.com.rumoaos5km.motion.View
import br.com.rumoaos5km.motion.Box
import br.com.rumoaos5km.motion.box
import br.com.rumoaos5km.motion.disc
import br.com.rumoaos5km.motion.lerp
import br.com.rumoaos5km.motion.capsule
import br.com.rumoaos5km.motion.sphere
import br.com.rumoaos5km.motion.static
import br.com.rumoaos5km.motion.tiltedBox
import br.com.rumoaos5km.motion.v

/** Animações do grupo Quadriceps. Lista de ids: android/tools/motion-preview/grupos/Quadriceps.txt */
object Quadriceps : MotionGroup {
    override val name = "Quadriceps"
    override val motions: Map<String, () -> Motion> = mapOf(
        "agachamento-frontal-barra" to ::agachamentoFrontalBarra,
        "agachamento-com-pausa-barra" to ::agachamentoComPausa,
        "agachamento-smith" to ::agachamentoSmith,
        "agachamento-frontal-smith" to ::agachamentoFrontalSmith,
        "agachamento-hack-smith" to ::agachamentoHackSmith,
        "agachamento-sumo-smith" to ::agachamentoSumoSmith,
        "agachamento-box-barra" to ::agachamentoBox,
        "agachamento-goblet-halter" to ::gobletHalter,
        "agachamento-goblet-kettlebell" to ::gobletKettlebell,
        "agachamento-halteres-lado" to ::agachamentoHalteresLado,
        "agachamento-sumo-halter" to ::sumoHalter,
        "agachamento-sumo-kettlebell" to ::sumoKettlebell,
        "agachamento-zercher" to ::agachamentoZercher,
        "agachamento-landmine" to ::agachamentoLandmine,
        "agachamento-frontal-kettlebell-duplo" to ::frontalKettlebellDuplo,
        "agachamento-cossaco-kettlebell" to ::cossacoKettlebell,
        "levantamento-terra-hexagonal" to ::terraHexagonal,
        "leg-press-45" to ::legPress45,
        "leg-press-45-pes-baixos" to ::legPress45PesBaixos,
        "leg-press-45-pes-altos" to ::legPress45PesAltos,
        "leg-press-45-sumo" to ::legPress45Sumo,
        "leg-press-45-unilateral" to ::legPress45Unilateral,
        "panturrilha-leg-press-45" to ::panturrilhaLegPress45,
        "leg-press-horizontal" to ::legPressHorizontal,
        "leg-press-horizontal-unilateral" to ::legPressHorizontalUnilateral,
        "panturrilha-leg-press-horizontal" to ::panturrilhaLegPressHorizontal,
        "hack-squat-maquina" to ::hackSquat,
        "hack-squat-reverso" to ::hackSquatReverso,
        "panturrilha-hack" to ::panturrilhaHack,
        "cadeira-extensora" to ::extensora,
        "cadeira-extensora-unilateral" to ::extensoraUnilateral,
        "cadeira-extensora-isometria" to ::extensoraIsometria,
        "cadeira-adutora" to ::adutora,
        "agachamento-bulgaro-halteres" to ::bulgaroHalteres,
        "agachamento-bulgaro-barra" to ::bulgaroBarra,
        "agachamento-bulgaro-smith" to ::bulgaroSmith,
        "agachamento-bulgaro-kettlebell" to ::bulgaroKettlebell,
        "afundo-estatico-halteres" to ::afundoEstaticoHalteres,
        "afundo-estatico-barra" to ::afundoEstaticoBarra,
        "afundo-smith" to ::afundoSmith,
        "afundo-frente-halteres" to ::afundoFrente,
        "afundo-reverso-halteres" to ::afundoReversoHalteres,
        "afundo-reverso-barra" to ::afundoReversoBarra,
        "afundo-cruzado-halteres" to ::afundoCruzado,
        "afundo-andando-halteres" to ::afundoAndando,
        "subida-banco-halteres" to ::subidaBancoHalteres,
        "subida-banco-barra" to ::subidaBancoBarra,
        "subida-caixa-lateral-halteres" to ::subidaLateral,
        "afundo-lateral-halter" to ::afundoLateralHalter,
        "aducao-quadril-polia" to ::aducaoPolia,
        "prancha-copenhagen" to ::pranchaCopenhagen,
        "panturrilha-smith" to ::panturrilhaSmith,
    )

    // =====================================================================================
    // Ajudantes gerais
    // =====================================================================================

    private fun sk(p: Pose): Skeleton = Rig.solve(p)

    /** Pé apoiado com a ponta virada [toesOut] graus para fora e o joelho apontando para a ponta. */
    private fun planted(x: Number, z: Number, toesOut: Number = 15, kneeOut: Number = 0.35, kneeUp: Number = 0): Ik =
        foot(x, z, pole = v(kneeOut, kneeUp, 1), end = D.dir(90, toesOut))

    /** Barra nas costas (trapézio), mãos um pouco além dos ombros. */
    private fun backBarHands(width: Number = 0.42) = ik(width, -0.03, -0.08, frame = Frame.CHEST, pole = v(0.2, -1, -0.6))
    private val BACK_BAR_LOCAL = v(0, -0.03, -0.08)

    /** Barra apoiada na frente dos ombros, cotovelos altos apontando para a frente. */
    private fun frontRackHands() = fk(D.dir(84, 14), 145f, bendTo = V3.UP, end = v(0, -0.6, 0.8))
    private val FRONT_BAR_LOCAL = v(0, -0.02, 0.12)

    /** Barra apoiada no ponto [local] do tórax (ex.: na frente dos ombros). */
    private fun chestBar(local: V3, length: Float = 2.2f, plates: Int = 2) = Gear.barbellAt(length, plates) { s ->
        (s.neck + s.chestRot.apply(local)) to s.chestRot.apply(V3.LEFT)
    }

    /** Move o quadril em z para que o ponto [local] do tórax fique em [z] (barra guiada do Smith). */
    private fun alignChestZ(p: Pose, local: V3, z: Float): Pose {
        val s = sk(p)
        val pt = s.neck + s.chestRot.apply(local)
        return p.copy(root = p.root + v(0, 0, z - pt.z))
    }

    /** Move o quadril em y para que o ponto [local] do tórax fique em [y]. */
    private fun alignChestY(p: Pose, local: V3, y: Float): Pose {
        val s = sk(p)
        val pt = s.neck + s.chestRot.apply(local)
        return p.copy(root = p.root + v(0, y - pt.y, 0))
    }

    /**
     * Braços pendurados na vertical do MUNDO (halteres ao lado do corpo), com a mão [out] metros para
     * fora da linha do ombro. Calculado no referencial do tórax da pose dada.
     */
    private fun hangArms(p: Pose, out: Float = 0.06f, fwd: Float = 0f, bend: Float = 6f, neutral: Boolean = true): Pose {
        val s = sk(p)
        val worldDir = v(out, -0.6, fwd).norm()
        val local = s.chestRot.inverseApply(worldDir)
        val grip = if (neutral) s.chestRot.inverseApply(s.pelvisRot.apply(V3.FWD).let { v(it.x, 0, it.z).norm() }) else null
        return p.both(arm = fk(local, bend, grip = grip))
    }

    /**
     * Ajuste por bisseção: acha o valor de [lo]..[hi] que, aplicado com [apply], faz [measure] valer [target]
     * (supõe [measure] monótono no intervalo).
     */
    private fun fit(p: Pose, lo: Float, hi: Float, target: Float, apply: (Pose, Float) -> Pose, measure: (Skeleton) -> Float): Pose {
        var a = lo; var b = hi
        val fa = measure(sk(apply(p, a))) - target
        repeat(30) {
            val m = (a + b) / 2
            val fm = measure(sk(apply(p, m))) - target
            if ((fm > 0) == (fa > 0)) a = m else b = m
        }
        return apply(p, (a + b) / 2)
    }

    /** Mãos juntas penduradas na vertical à frente do quadril (peso entre as pernas), alvo no mundo. */
    private fun hangTogether(p: Pose, drop: Float = 0.6f, sep: Float = 0.045f, fwd: Float = 0.06f): Pose {
        val s = sk(p)
        val f = s.pelvisRot.apply(V3.FWD).let { v(it.x, 0, it.z).norm() }
        val c = s.neck + v(0, -0.04f - drop, 0) + f * fwd
        return p.both(arm = ik(sep, c.y, c.z, pole = v(0.4, 0, -1), end = V3.DOWN, grip = V3.FWD))
    }

    private fun mid(s: Skeleton) = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f

    // ------------------------------------------------------------------ Smith

    private const val SMITH_RAIL_X = 0.5f

    /** Estrutura do Smith: duas guias verticais em z = [z], vigas no topo e base. */
    private fun smithFrame(z: Float): StaticProp {
        val out = mutableListOf<Shape>()
        for (sx in listOf(-1f, 1f)) {
            val x = SMITH_RAIL_X * sx
            out += Rod(v(x, 0.05, z), v(x, 2.25, z), 0.018f, Palette.METAL)
            out += Rod(v(x * 1.3f, 0, z - 0.42f), v(x * 1.3f, 2.3, z - 0.42f), 0.03f, Palette.FRAME)
            out += Rod(v(x * 1.3f, 2.3, z - 0.42f), v(x, 2.25, z), 0.025f, Palette.FRAME)
            out += Rod(v(x * 1.3f, 0.03, z - 0.42f), v(x * 1.3f, 0.03, z + 0.3f), 0.03f, Palette.FRAME)
            out += Rod(v(x, 0.05, z), v(x * 1.3f, 0.03, z), 0.02f, Palette.FRAME)
            // travas de segurança
            out += box(v(x - 0.03f, 0.55, z - 0.1f), v(x + 0.03f, 0.58, z + 0.1f), Palette.DARK_METAL)
        }
        out += Rod(v(-SMITH_RAIL_X * 1.3f, 2.3, z - 0.42f), v(SMITH_RAIL_X * 1.3f, 2.3, z - 0.42f), 0.03f, Palette.FRAME)
        out += Rod(v(-SMITH_RAIL_X, 2.25, z), v(SMITH_RAIL_X, 2.25, z), 0.025f, Palette.FRAME)
        return static(out)
    }

    /** Barra do Smith entre as mãos (sempre na horizontal, presa às guias). */
    private fun smithBar(plates: Int = 2, local: V3? = null) = Prop { s ->
        val c = if (local == null) mid(s) else s.neck + s.chestRot.apply(local)
        val out = mutableListOf<Shape>()
        out += Gear.bar(c, V3.LEFT, 2.0f, plates, 0.2f)
        for (sx in listOf(-1f, 1f)) {
            out += box(v(SMITH_RAIL_X * sx - 0.035f, c.y - 0.06f, c.z - 0.035f), v(SMITH_RAIL_X * sx + 0.035f, c.y + 0.06f, c.z + 0.035f), Palette.DARK_METAL)
            out += Rod(v(SMITH_RAIL_X * sx, c.y, c.z), v(SMITH_RAIL_X * sx, c.y, c.z - 0.07f), 0.012f, Palette.METAL)
        }
        out
    }

    // =====================================================================================
    // Agachamentos com barra / Smith
    // =====================================================================================

    fun agachamentoFrontalBarra() = motion(View.DESTAQUE) {
        val hands = frontRackHands()
        val top = Pose(root = v(0, Body.HIP_Y - 0.02f, 0.02), neckFlex = -4f)
            .both(arm = hands, leg = planted(0.17, 0.04, 18, 0.35))
        val bottom = top.copy(root = v(0, 0.42, -0.1), pitch = 22f, flex = -2f, neckFlex = -12f)
            .both(arm = hands, leg = planted(0.17, 0.04, 18, 0.5))
        prop(chestBar(FRONT_BAR_LOCAL))
        repDown(top, bottom, down = 1.8f, up = 1.1f)
        hidden += View.CIMA
    }

    fun agachamentoComPausa() = motion(View.LADO) {
        val hands = backBarHands()
        val top = Pose(root = v(0, Body.HIP_Y - 0.02f, 0), neckFlex = 0f)
            .both(arm = hands, leg = planted(0.18, 0.02, 18))
        val bottom = top.copy(root = v(0, 0.45, -0.2), pitch = 40f, flex = 6f, neckFlex = -22f)
            .both(arm = hands, leg = planted(0.18, 0.02, 18, 0.5))
        prop(Gear.barbell())
        key(top, hold = 0.4f, move = 1.8f, effort = 0.2f)
        key(bottom, hold = 2.5f, move = 0.85f, effort = 1f)
        hidden += View.CIMA
    }

    private const val SMITH_Z = -0.06f

    fun agachamentoSmith() = motion(View.DESTAQUE) {
        val hands = backBarHands()
        val legsTop = planted(0.18, SMITH_Z + 0.12f, 15)
        val top = alignChestZ(Pose(root = v(0, Body.HIP_Y - 0.03f, 0)).both(arm = hands, leg = legsTop), BACK_BAR_LOCAL, SMITH_Z)
        val bottom = alignChestZ(
            Pose(root = v(0, 0.52, -0.2), pitch = 32f, flex = 4f, neckFlex = -18f).both(arm = hands, leg = planted(0.18, SMITH_Z + 0.12f, 15, 0.45)),
            BACK_BAR_LOCAL, SMITH_Z,
        )
        prop(smithFrame(SMITH_Z), smithBar())
        repDown(top, bottom, down = 1.7f, up = 1.1f)
    }

    fun agachamentoFrontalSmith() = motion(View.DESTAQUE) {
        val z = 0.1f
        val hands = frontRackHands()
        val top = alignChestZ(Pose(root = v(0, Body.HIP_Y - 0.03f, 0), neckFlex = -4f).both(arm = hands, leg = planted(0.17, z + 0.03f, 15)), FRONT_BAR_LOCAL, z)
        val bottom = alignChestZ(
            Pose(root = v(0, 0.43, -0.1), pitch = 20f, flex = -2f, neckFlex = -12f).both(arm = hands, leg = planted(0.17, z + 0.03f, 15, 0.5)),
            FRONT_BAR_LOCAL, z,
        )
        prop(smithFrame(z), smithBar(local = FRONT_BAR_LOCAL))
        repDown(top, bottom, down = 1.8f, up = 1.1f)
    }

    fun agachamentoHackSmith() = motion(View.LADO) {
        val hands = backBarHands()
        val feet = planted(0.11, SMITH_Z + 0.32f, 8, 0.15)
        val top = alignChestZ(Pose(root = v(0, Body.HIP_Y - 0.08f, 0), pitch = -6f, neckFlex = 4f).both(arm = hands, leg = feet), BACK_BAR_LOCAL, SMITH_Z)
        val bottom = alignChestZ(
            Pose(root = v(0, 0.47, 0), pitch = 6f, neckFlex = -4f).both(arm = hands, leg = planted(0.11, SMITH_Z + 0.32f, 8, 0.2)),
            BACK_BAR_LOCAL, SMITH_Z,
        )
        prop(smithFrame(SMITH_Z), smithBar())
        repDown(top, bottom, down = 2.4f, up = 1.1f)
    }

    fun agachamentoSumoSmith() = motion(View.FRENTE) {
        val hands = backBarHands(0.45)
        val top = alignChestZ(Pose(root = v(0, Body.HIP_Y - 0.1f, 0)).both(arm = hands, leg = planted(0.34, SMITH_Z + 0.06f, 42, 0.9)), BACK_BAR_LOCAL, SMITH_Z)
        val bottom = alignChestZ(
            Pose(root = v(0, 0.53, -0.1), pitch = 16f, neckFlex = -8f).both(arm = hands, leg = planted(0.34, SMITH_Z + 0.06f, 42, 1.1)),
            BACK_BAR_LOCAL, SMITH_Z,
        )
        prop(smithFrame(SMITH_Z), smithBar())
        repDown(top, bottom, down = 1.7f, up = 1.1f)
    }

    fun agachamentoBox() = motion(View.LADO) {
        val hands = backBarHands()
        val feet = planted(0.22, 0.04, 20, 0.5)
        val top = Pose(root = v(0, Body.HIP_Y - 0.03f, 0)).both(arm = hands, leg = feet)
        val seated = Pose(root = v(0, 0.53, -0.3), pitch = 42f, flex = 4f, neckFlex = -24f).both(arm = hands, leg = feet)
        prop(Gear.flatBench(v(0, 0, -0.42), length = 1.1f, h = 0.42f, yaw = 90f), Gear.barbell())
        key(top, hold = 0.35f, move = 1.8f, effort = 0.2f)
        key(seated, hold = 0.6f, move = 1.0f, effort = 0.9f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Agachamentos com halter / kettlebell
    // =====================================================================================

    /** Halter na vertical seguro pela cabeça junto ao peito. */
    private fun gobletDumbbell() = Prop { s ->
        val up = s.chestRot.apply(V3.UP)
        Gear.dumbbell(mid(s) + up * 0.08f + s.chestRot.apply(V3.FWD) * 0.01f, up, 1.4f)
    }

    /** Kettlebell segurado pelos chifres da alça, sino para baixo, junto ao peito. */
    private fun gobletBell() = Prop { s ->
        val a = s.hand(Side.L); val b = s.hand(Side.R)
        val up = s.chestRot.apply(V3.UP)
        val fwd = s.chestRot.apply(V3.FWD)
        val m = (a + b) * 0.5f
        listOf(
            Rod(a + up * 0.02f, b + up * 0.02f, 0.012f, Palette.DARK_METAL),
            Rod(a + up * 0.02f, a - up * 0.06f, 0.012f, Palette.DARK_METAL),
            Rod(b + up * 0.02f, b - up * 0.06f, 0.012f, Palette.DARK_METAL),
            sphere(m - up * 0.14f + fwd * 0.01f, 0.1f, Palette.BELL),
        )
    }

    private fun gobletSquat(holdKb: Boolean) = motion(View.DESTAQUE) {
        val hands = if (holdKb) ik(0.075, -0.13, 0.2, frame = Frame.CHEST, pole = v(0.35, -1, -0.1), grip = V3.UP)
        else ik(0.045, -0.2, 0.175, frame = Frame.CHEST, pole = v(0.35, -1, -0.1), grip = V3.UP)
        val top = Pose(root = v(0, Body.HIP_Y - 0.04f, 0)).both(arm = hands, leg = planted(0.22, 0.03, 25, 0.6))
        val bottom = top.copy(root = v(0, 0.42, -0.13), pitch = 26f, flex = -2f, neckFlex = -14f)
            .both(arm = hands, leg = planted(0.22, 0.03, 25, 0.75))
        prop(if (holdKb) gobletBell() else gobletDumbbell())
        repDown(top, bottom, down = 1.7f, up = 1.1f)
        hidden += View.CIMA
    }

    fun gobletHalter() = gobletSquat(holdKb = false)
    fun gobletKettlebell() = gobletSquat(holdKb = true)

    fun agachamentoHalteresLado() = motion(View.LADO) {
        val top = hangArms(Pose(root = v(0, Body.HIP_Y - 0.03f, 0)).both(leg = planted(0.15, 0.02, 12, 0.3)), out = 0.08f)
        val bottomBase = Pose(root = v(0, 0.52, -0.18), pitch = 34f, flex = 4f, neckFlex = -20f, shrugL = -0.2f, shrugR = -0.2f)
            .both(leg = planted(0.15, 0.02, 12, 0.45))
        val bottom = hangArms(bottomBase, out = 0.1f)
        prop(Gear.dumbbells())
        repDown(top, bottom, down = 1.6f, up = 1.0f)
        hidden += View.CIMA
    }

    // ------------------------------------------------------------------ Sumô

    /** Halter na vertical seguro pela cabeça de cima, braços estendidos. */
    private fun hangingDumbbell() = Prop { s ->
        Gear.dumbbell(mid(s) + V3.DOWN * 0.12f, V3.UP, 1.5f)
    }

    private fun sumo(kb: Boolean) = motion(View.DESTAQUE) {
        val feet = { k: Float -> planted(0.36, 0.02, 45, k, 0) }
        val top = hangTogether(Pose(root = v(0, Body.HIP_Y - 0.08f, 0)).both(leg = feet(0.9f)))
        val bottom = hangTogether(Pose(root = v(0, 0.5, -0.07), pitch = 14f, neckFlex = -6f).both(leg = feet(1.0f)))
        prop(if (kb) Gear.kettlebell(bothHands = true) else hangingDumbbell())
        repDown(top, bottom, down = 2.0f, up = 1.1f)
    }

    fun sumoHalter() = sumo(kb = false)
    fun sumoKettlebell() = sumo(kb = true)

    // ------------------------------------------------------------------ Zercher, landmine, kettlebells

    fun agachamentoZercher() = motion(View.DESTAQUE) {
        val arms = ik(0.035, -0.17, 0.24, frame = Frame.CHEST, pole = v(0.45, -1, 0.15), end = v(-0.4, 0.6, 0.3))
        val top = Pose(root = v(0, Body.HIP_Y - 0.03f, 0), shrugL = 0.2f, shrugR = 0.2f).both(arm = arms, leg = planted(0.2, 0.03, 20, 0.45))
        val bottom = top.copy(root = v(0, 0.44, -0.12), pitch = 22f, flex = -2f, neckFlex = -12f).both(arm = arms, leg = planted(0.2, 0.03, 20, 0.6))
        prop(Gear.barbellAt { s ->
            val e = (s.arm(Side.L).mid + s.arm(Side.R).mid) * 0.5f
            (e + s.chestRot.apply(v(0, 0.03, 0.035))) to V3.LEFT
        })
        repDown(top, bottom, down = 1.8f, up = 1.1f)
        hidden += View.CIMA
    }

    private val LANDMINE_ANCHOR = v(0, 0.06, 1.75)

    fun agachamentoLandmine() = motion(View.LADO) {
        val hands = ik(0.045, -0.2, 0.22, frame = Frame.CHEST, pole = v(0.4, -1, -0.2), end = v(0, 0.5, 1))
        val feet = planted(0.19, 0.02, 18, 0.45)
        val top = Pose(root = v(0, Body.HIP_Y - 0.03f, 0), pitch = 7f, neckFlex = -4f).both(arm = hands, leg = feet)
        val len = (mid(sk(top)) - LANDMINE_ANCHOR).len()
        // Embaixo: o quadril recua até a ponta da barra continuar a [len] do pivô (barra rígida).
        val bottom0 = Pose(root = v(0, 0.47, -0.12), pitch = 24f, neckFlex = -12f).both(arm = hands, leg = planted(0.19, 0.02, 18, 0.6))
        val bottom = fit(bottom0, -0.4f, 0.2f, len, { p, z -> p.copy(root = v(p.root.x, p.root.y, z)) }) { (mid(it) - LANDMINE_ANCHOR).len() }
        prop(Prop { s ->
            val h = mid(s)
            val dir = (h - LANDMINE_ANCHOR).norm()
            listOf(
                box(LANDMINE_ANCHOR + v(-0.12, -0.06, -0.12), LANDMINE_ANCHOR + v(0.12, -0.03, 0.12), Palette.FRAME),
                sphere(LANDMINE_ANCHOR, 0.05f, Palette.DARK_METAL),
                Rod(LANDMINE_ANCHOR, h + dir * 0.04f, 0.016f, Palette.METAL),
                Rod(h - dir * 0.62f, h + dir * 0.04f, 0.024f, Palette.METAL),
                disc(h - dir * 0.56f, dir, 0.15f, 0.04f, Palette.PLATE_RIM),
            )
        })
        repDown(top, bottom, down = 1.7f, up = 1.1f)
        hidden += View.CIMA
    }

    fun frontalKettlebellDuplo() = motion(View.DESTAQUE) {
        val hands = ik(0.11, -0.1, 0.17, frame = Frame.CHEST, pole = v(0.25, -1, 0.1), end = v(-0.1, 1, 0.15), grip = v(1, 0, 0.3))
        val top = Pose(root = v(0, Body.HIP_Y - 0.03f, 0)).both(arm = hands, leg = planted(0.18, 0.03, 18, 0.45))
        val bottom = top.copy(root = v(0, 0.44, -0.12), pitch = 24f, flex = -2f, neckFlex = -12f).both(arm = hands, leg = planted(0.18, 0.03, 18, 0.6))
        prop(Prop { s ->
            Side.entries.flatMap { side ->
                val a = s.arm(side)
                val out = s.chestRot.apply(V3.LEFT * side.sign)
                val back = s.chestRot.apply(V3.BACK)
                listOf(
                    Rod(a.tip - a.grip * 0.05f, a.tip + a.grip * 0.05f, 0.012f, Palette.DARK_METAL),
                    sphere(a.tip + out * 0.09f + back * 0.03f - a.endDir * 0.02f, 0.085f, Palette.BELL),
                )
            }
        })
        repDown(top, bottom, down = 1.8f, up = 1.1f)
        hidden += View.CIMA
    }

    fun cossacoKettlebell() = motion(View.FRENTE) {
        val hands = ik(0.075, -0.13, 0.2, frame = Frame.CHEST, pole = v(0.35, -1, -0.1), grip = V3.UP)
        val wide = 0.5f
        val neutral = Pose(root = v(0, 0.84, 0)).both(arm = hands, leg = planted(wide, 0.0, 15, 0.4))
        val toesUp = foot(wide, 0.0, pole = v(0.1, 1, 0.3), end = v(0.15, 0.95, 0.3).norm())
        val left = Pose(root = v(0.3, 0.43, -0.16), pitch = 26f, side = 4f, neckFlex = -12f)
            .both(arm = hands)
            .side(Side.L, leg = foot(wide, 0.0, pole = v(0.45, 0.1, 1), end = D.dir(90, 15)))
            .side(Side.R, leg = toesUp)
        prop(gobletBell())
        alternate(neutral, left, toA = 1.6f, back = 1.1f, holdA = 0.4f, holdNeutral = 0.3f)
        hidden += View.CIMA
    }

    fun terraHexagonal() = motion(View.LADO) {
        val feet = planted(0.11, 0.03, 8, 0.15)
        val top0 = Pose(root = v(0, Body.HIP_Y - 0.01f, 0), shrugL = -0.3f, shrugR = -0.3f).both(leg = feet)
        val top = hangArms(top0, out = 0.1f)
        val handY = 0.3f
        val bot0 = Pose(root = v(0, 0.6, -0.2), pitch = 46f, flex = 2f, neckFlex = -26f, shrugL = -0.3f, shrugR = -0.3f).both(leg = planted(0.11, 0.03, 8, 0.2))
        val bottom = fit(bot0, 0.45f, 0.75f, handY, { p, y -> hangArms(p.copy(root = v(p.root.x, y, p.root.z)), out = 0.1f) }) { mid(it).y }
        prop(Prop { s ->
            val c = mid(s)
            val hx = (s.hand(Side.L).x - s.hand(Side.R).x) / 2
            val y = c.y - 0.05f
            fun p(x: Float, z: Float) = v(c.x + x, y, c.z + z)
            val out = mutableListOf<Shape>()
            val hex = listOf(p(0.45f, 0f), p(0.24f, 0.4f), p(-0.24f, 0.4f), p(-0.45f, 0f), p(-0.24f, -0.4f), p(0.24f, -0.4f))
            for (i in hex.indices) out += Rod(hex[i], hex[(i + 1) % 6], 0.016f, Palette.METAL)
            for (sx in listOf(-1f, 1f)) {
                out += Rod(v(c.x + hx * sx, c.y, c.z - 0.11f), v(c.x + hx * sx, c.y, c.z + 0.11f), 0.016f, Palette.METAL)
                out += Rod(v(c.x + hx * sx, c.y, c.z - 0.11f), p(0.24f * sx, -0.4f) + v(0, 0, 0.1f), 0.014f, Palette.METAL)
                out += Rod(v(c.x + hx * sx, c.y, c.z + 0.11f), p(0.24f * sx, 0.4f) - v(0, 0, 0.1f), 0.014f, Palette.METAL)
                out += Rod(p(0.45f * sx, 0f), p(0.9f * sx, 0f), 0.022f, Palette.METAL)
                out += disc(p(0.66f * sx, 0f), V3.LEFT, 0.225f, 0.05f, Palette.PLATE_RIM)
                out += disc(p(0.72f * sx, 0f), V3.LEFT, 0.18f, 0.05f, Palette.PLATE)
            }
            out
        })
        rep(bottom, top, toEnd = 1.2f, back = 1.6f, holdStart = 0.4f)
        hidden += View.CIMA
    }

    // =====================================================================================
    // Máquinas
    // =====================================================================================

    /** Bisseção escalar: x em [lo, hi] com f(x) = target (f monótona). */
    private fun solve1(lo: Float, hi: Float, target: Float, f: (Float) -> Float): Float {
        var a = lo; var b = hi
        val fa = f(a) - target
        repeat(32) {
            val m = (a + b) / 2
            if ((f(m) - target > 0) == (fa > 0)) a = m else b = m
        }
        return (a + b) / 2
    }

    /** Pé apoiado numa plataforma qualquer: tornozelo calculado a partir da ponta do pé ([ball]) e da direção do pé. */
    private fun ankleFromBall(ball: V3, footDir: V3, soleN: V3): V3 = ball - footDir.norm() * 0.17f + soleN.norm() * 0.075f

    // ------------------------------------------------------------------ Leg press 45°

    private val LP_R = v(0, 0.7071, 0.7071)     // trilho (sobe para a frente)
    private val LP_U = v(0, 0.7071, -0.7071)    // "para cima" na superfície da plataforma
    private val LP_N = v(0, -0.7071, -0.7071)   // normal da plataforma, voltada para o atleta
    private val LP_HIP = v(0, 0.5, 0)
    private val LP_P0 = LP_HIP + LP_U * -0.06f

    private class Lp(val pose: Pose, val plate: V3)

    /**
     * Pose do leg press 45° com a plataforma a uma distância tal que o quadril fica a [reach] do tornozelo.
     * [feetX] meia distância entre os pés, [feetU] altura dos pés na plataforma (+ = alto), [toesOut] graus.
     */
    private fun legPress45Pose(reach: Float, feetX: Float, feetU: Float, toesOut: Float, kneeOut: Float, single: Boolean = false, calf: Float? = null): Lp {
        val base = Pose(root = LP_HIP, pitch = -52f, neckFlex = 18f)
            .both(arm = ik(0.3, 0.47, 0.12, pole = v(0.3, 0.2, -1), grip = V3.FWD))
        val toes = (LP_U * kotlin.math.cos(br.com.rumoaos5km.motion.rad(toesOut)) + V3.LEFT * kotlin.math.sin(br.com.rumoaos5km.motion.rad(toesOut))).norm()
        fun ankle(t: Float): V3 {
            val plate = LP_P0 + LP_R * t
            return if (calf == null) plate + LP_N * 0.085f + LP_U * feetU + V3.LEFT * feetX
            else {
                // Ponta do pé na borda de baixo; o pé gira [calf] graus (+ = flexão plantar).
                val a = br.com.rumoaos5km.motion.rad(calf)
                val fd = (LP_U * kotlin.math.cos(a) + LP_R * kotlin.math.sin(a)).norm()
                val sn = (LP_N * kotlin.math.cos(a) + LP_U * kotlin.math.sin(a)).norm()
                ankleFromBall(plate + LP_U * -0.3f + LP_N * 0.02f + V3.LEFT * feetX, fd, sn)
            }
        }
        val hipL = LP_HIP + V3.LEFT * Body.HIP_HALF
        val t = solve1(0f, 1.2f, reach) { (ankle(it) - hipL).len() }
        val a = ankle(t)
        val fd = if (calf == null) toes else {
            val r = br.com.rumoaos5km.motion.rad(calf)
            (LP_U * kotlin.math.cos(r) + LP_R * kotlin.math.sin(r)).norm()
        }
        val leg = ik(a.x, a.y, a.z, pole = (LP_U + V3.LEFT * kneeOut).norm(), end = fd)
        var p = base.both(leg = leg)
        if (single) {
            // Perna esquerda fora: pé apoiado no quadro da máquina, ao lado.
            p = p.side(Side.L, leg = ik(0.36, 0.2, 0.42, pole = v(0.5, 1, 0.2), end = v(0.3, 0, 1).norm()))
        }
        return Lp(p, LP_P0 + LP_R * t)
    }

    private fun legPress45Machine(plateOf: (Skeleton) -> V3): List<Prop> {
        val s0 = sk(Pose(root = LP_HIP, pitch = -52f))
        val back = s0.pelvisRot
        val frame = static(
            Box(s0.pelvis + back.apply(v(0, 0.33, -0.165)), back, v(0.21, 0.42, 0.04), Palette.PAD),
            tiltedBox(LP_HIP + v(0, -0.17, 0.06), v(0.21, 0.04, 0.2), -12f, Palette.PAD),
            box(v(-0.16, 0, -0.55), v(0.16, 0.3, 0.2), Palette.FRAME),
            Rod(v(-0.33, 0.47, 0.12), v(-0.33, 0.3, 0.12), 0.02f, Palette.FRAME),
            Rod(v(0.33, 0.47, 0.12), v(0.33, 0.3, 0.12), 0.02f, Palette.FRAME),
            Rod(v(-0.33, 0.47, 0.02), v(-0.33, 0.47, 0.2), 0.018f, Palette.DARK_METAL),
            Rod(v(0.33, 0.47, 0.02), v(0.33, 0.47, 0.2), 0.018f, Palette.DARK_METAL),
            // trilhos
            Rod(v(-0.42, 0.25, 0.2), v(-0.42, 0.25, 0.2) + LP_R * 1.5f, 0.03f, Palette.METAL),
            Rod(v(0.42, 0.25, 0.2), v(0.42, 0.25, 0.2) + LP_R * 1.5f, 0.03f, Palette.METAL),
            box(v(-0.5, 0, 0.15), v(0.5, 0.05, 1.35), Palette.FRAME),
            Rod(v(-0.42, 0.03, 0.2), v(-0.42, 0.25, 0.2), 0.03f, Palette.FRAME),
            Rod(v(0.42, 0.03, 0.2), v(0.42, 0.25, 0.2), 0.03f, Palette.FRAME),
            Rod(v(-0.42, 0.03, 1.26), v(-0.42, 0.25, 0.2) + LP_R * 1.5f, 0.03f, Palette.FRAME),
            Rod(v(0.42, 0.03, 1.26), v(0.42, 0.25, 0.2) + LP_R * 1.5f, 0.03f, Palette.FRAME),
        )
        val sled = Prop { s ->
            val c = plateOf(s)
            val out = mutableListOf<Shape>()
            out += tiltedBox(c, v(0.36, 0.36, 0.025), -45f, Palette.DARK_METAL)
            // carrinho correndo nos trilhos, com pinos de anilhas
            for (sx in listOf(-1f, 1f)) {
                val railPt = v(0.42f * sx, 0.25f, 0.2f) + LP_R * ((c - v(0.42f * sx, 0.25f, 0.2f)) dot LP_R)
                out += Rod(c + V3.LEFT * (0.34f * sx) - LP_N * 0.03f, railPt, 0.025f, Palette.FRAME)
                // pinos de anilhas no alto do carrinho (acima dos pés, sem esconder as pernas)
                val pin = c + LP_U * 0.4f + V3.LEFT * (0.3f * sx) - LP_N * 0.08f
                out += Rod(c + LP_U * 0.3f + V3.LEFT * (0.3f * sx) - LP_N * 0.03f, pin, 0.02f, Palette.FRAME)
                out += Rod(pin, pin + V3.LEFT * (0.2f * sx), 0.02f, Palette.METAL)
                out += disc(pin + V3.LEFT * (0.1f * sx), V3.LEFT, 0.17f, 0.05f, Palette.PLATE_RIM)
            }
            out
        }
        return listOf(frame, sled)
    }

    private fun legPress45(feetX: Float, feetU: Float, toesOut: Float, kneeOut: Float, bottomReach: Float, single: Boolean = false) = motion(View.LADO) {
        val top = legPress45Pose(0.83f, feetX, feetU, toesOut, kneeOut, single)
        val bottom = legPress45Pose(bottomReach, feetX, feetU, toesOut, kneeOut * 1.1f, single)
        val ref = if (single) Side.R else null
        legPress45Machine { s ->
            if (ref != null) s.leg(ref).end - LP_N * 0.085f - LP_U * feetU + V3.LEFT * feetX
            else (s.leg(Side.L).end + s.leg(Side.R).end) * 0.5f - LP_N * 0.085f - LP_U * feetU
        }.forEach { prop(it) }
        repDown(top.pose, bottom.pose, down = 1.8f, up = 1.1f)
        hidden += View.FRENTE // a plataforma cobre o corpo inteiro vista de frente
    }

    fun legPress45() = legPress45(0.17f, 0f, 15f, 0.3f, 0.6f)
    fun legPress45PesBaixos() = legPress45(0.1f, -0.17f, 6f, 0.15f, 0.5f)
    fun legPress45PesAltos() = legPress45(0.17f, 0.16f, 12f, 0.3f, 0.5f)
    fun legPress45Sumo() = legPress45(0.3f, -0.02f, 40f, 0.9f, 0.58f)
    fun legPress45Unilateral() = legPress45(-0.0f, 0f, 10f, 0.25f, 0.6f, single = true).let { it }

    fun panturrilhaLegPress45() = motion(View.LADO) {
        val down = legPress45Pose(0.84f, 0.14f, 0f, 0f, 0.1f, calf = -15f)
        val up = legPress45Pose(0.84f, 0.14f, 0f, 0f, 0.1f, calf = 30f)
        legPress45Machine { s ->
            val l = s.leg(Side.L)
            l.tip + LP_U * 0.3f - LP_N * 0.02f - V3.LEFT * 0.14f
        }.forEach { prop(it) }
        rep(down.pose, up.pose, toEnd = 0.9f, back = 1.3f, holdStart = 0.6f, holdEnd = 0.4f)
        hidden += View.FRENTE
    }

    // ------------------------------------------------------------------ Leg press horizontal

    private val LPH_HIP = v(0, 0.56, 0)
    private const val LPH_PLATE_Y = 0.72f

    private fun legPressHPose(reach: Float, feetX: Float, single: Boolean = false, calf: Float? = null): Pose {
        val base = Pose(root = LPH_HIP, pitch = -24f, neckFlex = 10f)
            .both(arm = ik(0.29, 0.55, 0.12, pole = v(0.3, 0.2, -1), grip = V3.FWD))
        val hipL = LPH_HIP + V3.LEFT * Body.HIP_HALF
        fun ankle(z: Float): V3 =
            if (calf == null) v(feetX, LPH_PLATE_Y, z - 0.085f)
            else {
                val a = br.com.rumoaos5km.motion.rad(calf)
                val fd = v(0, kotlin.math.cos(a), kotlin.math.sin(a))
                val sn = v(0, -kotlin.math.sin(a), -kotlin.math.cos(a))
                ankleFromBall(v(feetX, LPH_PLATE_Y - 0.28f, z - 0.02f), fd, sn)
            }
        val z = solve1(0.2f, 1.3f, reach) { (ankle(it) - hipL).len() }
        val a = ankle(z)
        val fd = if (calf == null) v(0.2, 1, -0.05).norm() else br.com.rumoaos5km.motion.rad(calf).let { v(0, kotlin.math.cos(it), kotlin.math.sin(it)) }
        var p = base.both(leg = ik(a.x, a.y, a.z, pole = v(0.3, 1, 0).norm(), end = fd))
        if (single) p = p.side(Side.L, leg = ik(0.2, 0.3, 0.45, pole = v(0.3, 1, 0.3), end = v(0.2, 0, 1).norm()))
        return p
    }

    private fun legPressHMachine(plateZ: (Skeleton) -> Float): List<Prop> {
        val s0 = sk(Pose(root = LPH_HIP, pitch = -24f))
        val frame = static(
            Box(s0.pelvis + s0.pelvisRot.apply(v(0, 0.33, -0.165)), s0.pelvisRot, v(0.21, 0.42, 0.04), Palette.PAD),
            tiltedBox(LPH_HIP + v(0, -0.15, 0.02), v(0.21, 0.04, 0.2), -6f, Palette.PAD),
            box(v(-0.16, 0, -0.45), v(0.16, 0.37, 0.18), Palette.FRAME),
            Rod(v(-0.32, 0.55, 0.02), v(-0.32, 0.55, 0.22), 0.018f, Palette.DARK_METAL),
            Rod(v(0.32, 0.55, 0.02), v(0.32, 0.55, 0.22), 0.018f, Palette.DARK_METAL),
            Rod(v(-0.32, 0.55, 0.12), v(-0.32, 0.37, 0.12), 0.02f, Palette.FRAME),
            Rod(v(0.32, 0.55, 0.12), v(0.32, 0.37, 0.12), 0.02f, Palette.FRAME),
            box(v(-0.45, 0, -0.45), v(0.45, 0.06, 1.7), Palette.FRAME),
            Rod(v(-0.42, 0.36, 0.3), v(-0.42, 0.36, 1.6), 0.025f, Palette.METAL),
            Rod(v(0.42, 0.36, 0.3), v(0.42, 0.36, 1.6), 0.025f, Palette.METAL),
            box(v(-0.45, 0.06, 1.6), v(0.45, 0.4, 1.7), Palette.FRAME),
        )
        val sled = Prop { s ->
            val z = plateZ(s)
            val c = v(0, LPH_PLATE_Y, z + 0.025f)
            val out = mutableListOf<Shape>(box(c - v(0.33, 0.34, 0.025), c + v(0.33, 0.34, 0.025), Palette.DARK_METAL))
            for (sx in listOf(-1f, 1f)) {
                out += Rod(v(0.33f * sx, 0.5f, z + 0.03f), v(0.42f * sx, 0.36f, z + 0.15f), 0.025f, Palette.FRAME)
                out += Rod(v(0.42f * sx, 0.36f, z + 0.15f), v(0.42f * sx, 0.36f, 1.6f), 0.012f, Palette.CABLE)
            }
            out
        }
        return listOf(frame, sled, Gear.weightStack(v(0.7, 0.0, 1.2)))
    }

    private fun legPressH(single: Boolean) = motion(View.LADO) {
        val feetX = if (single) -0.1f else 0.17f
        val bent = legPressHPose(0.58f, feetX, single)
        val ext = legPressHPose(0.82f, feetX, single)
        val ref = if (single) Side.R else Side.L
        legPressHMachine { s -> s.leg(ref).end.z + 0.085f }.forEach { prop(it) }
        rep(bent, ext, toEnd = 1.1f, back = 1.7f)
        hidden += View.FRENTE
    }

    fun legPressHorizontal() = legPressH(false)
    fun legPressHorizontalUnilateral() = legPressH(true)

    fun panturrilhaLegPressHorizontal() = motion(View.LADO) {
        val down = legPressHPose(0.84f, 0.13f, calf = -15f)
        val up = legPressHPose(0.84f, 0.13f, calf = 30f)
        legPressHMachine { s -> s.leg(Side.L).tip.z + 0.02f }.forEach { prop(it) }
        rep(down, up, toEnd = 0.9f, back = 1.3f, holdStart = 0.6f, holdEnd = 0.4f)
        hidden += View.FRENTE
    }

    // ------------------------------------------------------------------ Hack

    /**
     * Pose no hack: tronco encostado no encosto que corre num trilho a [railDeg] graus do chão.
     * [facing] true = de frente para o encosto (hack reverso).
     */
    private fun hackPose(reach: Float, facing: Boolean, feetX: Float, feetZ: Float, kneeOut: Float, calf: Float? = null): Pose {
        val railDeg = 60f
        val lean = 90f - railDeg
        val r = br.com.rumoaos5km.motion.rad(railDeg)
        val rail = if (facing) v(0, kotlin.math.sin(r), kotlin.math.cos(r)) else v(0, kotlin.math.sin(r), -kotlin.math.cos(r))
        val r0 = v(0, 0.55, if (facing) -0.05f else 0.12f)
        val plateTilt = br.com.rumoaos5km.motion.rad(18f)
        val pFwd = v(0, kotlin.math.sin(plateTilt), kotlin.math.cos(plateTilt))
        val pN = v(0, kotlin.math.cos(plateTilt), -kotlin.math.sin(plateTilt))
        val ankle: V3
        val fd: V3
        if (calf == null) {
            ankle = v(feetX, HACK_PLATE_Y + 0.085f, feetZ)
            fd = (pFwd + V3.LEFT * 0.25f).norm()
        } else {
            val a = br.com.rumoaos5km.motion.rad(calf)
            fd = (pFwd * kotlin.math.cos(a) + pN * -kotlin.math.sin(a)).norm()
            val sn = (pN * kotlin.math.cos(a) + pFwd * kotlin.math.sin(a)).norm()
            ankle = ankleFromBall(v(feetX, HACK_PLATE_Y + 0.01f, feetZ), fd, sn)
        }
        val t = solve1(-0.2f, 0.9f, reach) { (r0 + rail * it + V3.LEFT * Body.HIP_HALF - ankle).len() }
        val hands = ik(0.26, 0.06, if (facing) 0.12f else 0.1f, frame = Frame.CHEST, pole = v(0.6, -1, -0.3), grip = V3.FWD)
        return Pose(root = r0 + rail * t, pitch = if (facing) lean else -lean, neckFlex = if (facing) -20f else 6f)
            .both(arm = hands, leg = ik(ankle.x, ankle.y, ankle.z, pole = v(kneeOut, 0.15, 1).norm(), end = fd))
    }

    private const val HACK_PLATE_Y = 0.1f

    private fun hackMachine(facing: Boolean, plateZ: Float, ref: Pose): List<Prop> {
        val railDeg = 60f
        val r = br.com.rumoaos5km.motion.rad(railDeg)
        val rail = if (facing) v(0, kotlin.math.sin(r), kotlin.math.cos(r)) else v(0, kotlin.math.sin(r), -kotlin.math.cos(r))
        val s0 = sk(ref)
        val o = s0.pelvis + s0.pelvisRot.apply(v(0, 0, if (facing) 0.26f else -0.26f))
        val a = o - rail * ((o.y - 0.4f) / rail.y)
        val b = a + rail * 1.65f
        val frame = static(
            tiltedBox(v(0, HACK_PLATE_Y - 0.03f, plateZ), v(0.38, 0.03, 0.3), -18f, Palette.DARK_METAL),
            box(v(-0.45, 0, minOf(plateZ - 0.35f, a.z - 0.1f)), v(0.45, 0.05, maxOf(plateZ + 0.32f, a.z + 0.1f)), Palette.FRAME),
            Rod(a + V3.LEFT * 0.3f, b + V3.LEFT * 0.3f, 0.03f, Palette.METAL),
            Rod(a - V3.LEFT * 0.3f, b - V3.LEFT * 0.3f, 0.03f, Palette.METAL),
            Rod(v(0.3, 0.03, a.z), a + V3.LEFT * 0.3f, 0.03f, Palette.FRAME),
            Rod(v(-0.3, 0.03, a.z), a - V3.LEFT * 0.3f, 0.03f, Palette.FRAME),
            Rod(v(0.3, 0.0, b.z), b + V3.LEFT * 0.3f, 0.03f, Palette.FRAME),
            Rod(v(-0.3, 0.0, b.z), b - V3.LEFT * 0.3f, 0.03f, Palette.FRAME),
            box(v(-0.34, 0, b.z - 0.08f), v(0.34, 0.05, b.z + 0.08f), Palette.FRAME),
        )
        val sled = Prop { s ->
            val pr = s.chestRot
            val side = if (facing) 1f else -1f
            val out = mutableListOf<Shape>()
            // encosto (nas costas, ou no peito no reverso)
            out += Box(s.pelvis + s.pelvisRot.apply(v(0, 0.36, 0.165 * side)), s.pelvisRot, v(0.2f, 0.46f, 0.04f), Palette.PAD)
            // almofadas dos ombros
            for (sx in listOf(-1f, 1f)) {
                val sh = s.neck + pr.apply(v(0.13f * sx, 0.07f, -0.01f))
                out += capsule(sh + pr.apply(v(0, 0, -0.12f)), sh + pr.apply(v(0, 0, 0.1f)), 0.05f, Palette.PAD, extra = 0f)
                out += Rod(sh + pr.apply(v(0.13f * sx, -0.04f, 0.1f * side)), sh + pr.apply(v(0.13f * sx, -0.04f, -0.12f * side)), 0.016f, Palette.DARK_METAL)
            }
            // carrinho ligando o encosto aos trilhos, com pinos de anilhas na altura dos ombros
            for (yy in listOf(0.1f, 0.62f)) {
                val c = s.pelvis + s.pelvisRot.apply(v(0f, yy, 0.26f * side))
                out += Rod(c + V3.LEFT * 0.3f, c - V3.LEFT * 0.3f, 0.025f, Palette.FRAME)
            }
            val pinC = s.pelvis + s.pelvisRot.apply(v(0f, 0.62f, 0.26f * side))
            for (sx in listOf(-1f, 1f)) {
                val pin = pinC + V3.LEFT * (0.3f * sx)
                out += Rod(pin, pin + V3.LEFT * (0.2f * sx), 0.02f, Palette.METAL)
                out += disc(pin + V3.LEFT * (0.1f * sx), V3.LEFT, 0.17f, 0.05f, Palette.PLATE_RIM)
            }
            out
        }
        return listOf(frame, sled)
    }

    fun hackSquat() = motion(View.LADO) {
        val top = hackPose(0.82f, false, 0.17f, 0.42f, 0.35f)
        val bottom = hackPose(0.46f, false, 0.17f, 0.42f, 0.45f)
        hackMachine(false, 0.45f, top).forEach { prop(it) }
        repDown(top, bottom, down = 1.9f, up = 1.1f)
    }

    fun hackSquatReverso() = motion(View.LADO) {
        val top = hackPose(0.82f, true, 0.12f, 0.14f, 0.3f)
        val bottom = hackPose(0.5f, true, 0.12f, 0.14f, 0.4f)
        hackMachine(true, 0.12f, top).forEach { prop(it) }
        repDown(top, bottom, down = 1.9f, up = 1.1f)
    }

    fun panturrilhaHack() = motion(View.LADO) {
        val down = hackPose(0.85f, false, 0.14f, 0.32f, 0.2f, calf = -15f)
        val up = hackPose(0.85f, false, 0.14f, 0.32f, 0.2f, calf = 32f)
        hackMachine(false, 0.45f, down).forEach { prop(it) }
        rep(down, up, toEnd = 0.9f, back = 1.3f, holdStart = 0.6f, holdEnd = 0.4f)
    }

    // ------------------------------------------------------------------ Cadeiras (extensora, adutora)

    private val CHAIR_HIP = v(0, 0.6, 0)

    private fun seated(): Pose = Pose(root = CHAIR_HIP, pitch = -10f, neckFlex = 4f)
        .both(arm = ik(0.27, 0.55, 0.12, pole = v(0.4, 0.1, -1), grip = V3.FWD))

    private fun extLeg(bend: Float, foot: V3 = v(0, 0.35, 1)) = fk(D.dir(80, 3), bend, bendTo = V3.DOWN, end = foot)
    private val EXT_FLEXED = 92f

    /** Anterior da canela (para onde o rolo encosta). */
    private fun shinFront(s: Skeleton, side: Side): V3 {
        val l = s.leg(side)
        val df = (l.end - l.mid).norm()
        return (df cross s.pelvisRot.apply(V3.LEFT)).norm()
    }

    private fun chairFrame(): StaticProp {
        val s0 = sk(seated())
        return static(
            Box(s0.pelvis + s0.pelvisRot.apply(v(0, 0.36, -0.17)), s0.pelvisRot, v(0.2, 0.36, 0.04), Palette.PAD),
            box(v(-0.21, CHAIR_HIP.y - 0.17f, -0.2f), v(0.21, CHAIR_HIP.y - 0.09f, 0.32f), Palette.PAD),
            box(v(-0.12, 0, -0.35), v(0.12, CHAIR_HIP.y - 0.17f, 0.1f), Palette.FRAME),
            box(v(-0.4, 0, -0.45), v(0.4, 0.05, 0.25), Palette.FRAME),
            Rod(v(-0.3, 0.55, 0.0), v(-0.3, 0.55, 0.22), 0.018f, Palette.DARK_METAL),
            Rod(v(0.3, 0.55, 0.0), v(0.3, 0.55, 0.22), 0.018f, Palette.DARK_METAL),
            Rod(v(-0.3, 0.55, 0.1), v(-0.25, CHAIR_HIP.y - 0.13f, 0.1f), 0.02f, Palette.FRAME),
            Rod(v(0.3, 0.55, 0.1), v(0.25, CHAIR_HIP.y - 0.13f, 0.1f), 0.02f, Palette.FRAME),
        )
    }

    private fun extensoraProps(ref: Side?): List<Prop> {
        val roller = Prop { s ->
            fun pt(side: Side) = lerp(s.leg(side).mid, s.leg(side).end, 0.82f) + shinFront(s, side) * 0.1f
            val c = if (ref == null) (pt(Side.L) + pt(Side.R)) * 0.5f else pt(ref).let { v(0, it.y, it.z) }
            val knee = (s.leg(Side.L).mid + s.leg(Side.R).mid) * 0.5f
            val out = mutableListOf<Shape>(capsule(c + V3.LEFT * 0.22f, c - V3.LEFT * 0.22f, 0.055f, Palette.PAD, extra = 0f))
            for (sx in listOf(-1f, 1f)) {
                val pivot = v(0.3f * sx, knee.y, knee.z)
                out += sphere(pivot, 0.045f, Palette.DARK_METAL)
                out += Rod(pivot, v(0.3f * sx, c.y, c.z), 0.025f, Palette.FRAME)
                out += Rod(v(0.3f * sx, c.y, c.z), v(0.22f * sx, c.y, c.z), 0.02f, Palette.FRAME)
            }
            out
        }
        return listOf(chairFrame(), roller, Gear.weightStack(v(0.66, 0.0, -0.3)))
    }

    fun extensora() = motion(View.LADO) {
        val start = seated().both(leg = extLeg(EXT_FLEXED))
        val top = seated().both(leg = extLeg(3f, v(0, 1, -0.2)))
        extensoraProps(null).forEach { prop(it) }
        rep(start, top, toEnd = 1.0f, back = 2.2f, holdEnd = 1.0f)
    }

    fun extensoraUnilateral() = motion(View.LADO) {
        val start = seated().both(leg = extLeg(EXT_FLEXED)).side(Side.L, leg = extLeg(112f, v(0, -0.2, 1)))
        val top = start.side(Side.R, leg = extLeg(3f, v(0, 1, -0.2)))
        extensoraProps(Side.R).forEach { prop(it) }
        rep(start, top, toEnd = 1.0f, back = 2.0f, holdEnd = 1.0f)
    }

    fun extensoraIsometria() = motion(View.LADO) {
        val start = seated().both(leg = extLeg(EXT_FLEXED))
        val top = seated().both(leg = extLeg(3f, v(0, 1, -0.2)))
        extensoraProps(null).forEach { prop(it) }
        key(start, hold = 0.35f, move = 1.0f, effort = 0.15f)
        key(top, hold = 4.0f, move = 2.0f, effort = 1f)
    }

    fun adutora() = motion(View.FRENTE) {
        fun legs(az: Float) = fk(D.dir(82, az), 88f, bendTo = V3.DOWN, end = v(0.2, 0.1, 1))
        val open = seated().both(leg = legs(40f))
        val closed = seated().both(leg = legs(8f))
        val pads = Prop { s ->
            val out = mutableListOf<Shape>()
            for (side in Side.entries) {
                val l = s.leg(side)
                val inward = s.pelvisRot.apply(V3.RIGHT * side.sign)
                val thighDir = (l.mid - l.root).norm()
                val c = l.mid + inward * 0.1f - thighDir * 0.04f
                out += Box(c, Rot.fromUpFwd(V3.UP, thighDir), v(0.03f, 0.12f, 0.07f), Palette.PAD)
                val pivot = v(0.06f * side.sign, CHAIR_HIP.y - 0.2f, 0.3f)
                out += Rod(c + V3.DOWN * 0.1f, pivot, 0.025f, Palette.FRAME)
                out += sphere(pivot, 0.04f, Palette.DARK_METAL)
                // apoio dos pés
                out += Rod(l.end + V3.DOWN * 0.06f - inward * 0.1f, l.end + V3.DOWN * 0.06f + inward * 0.06f, 0.02f, Palette.METAL)
            }
            out
        }
        prop(chairFrame(), pads, Gear.weightStack(v(0.66, 0.0, -0.3)))
        rep(open, closed, toEnd = 1.0f, back = 1.8f, holdEnd = 1.0f)
    }

    // =====================================================================================
    // Afundos, búlgaros e subidas (perna DIREITA trabalhando na frente)
    // =====================================================================================

    /**
     * Pé apoiado só na ponta (calcanhar elevado [lift] graus). A ponta do pé fica em ([x], [tipZ]); o
     * tornozelo sobe e recua. Escrito para o lado em que for usado (use com side()).
     */
    private fun toeFoot(x: Number, tipZ: Number, lift: Float, pole: V3 = v(0.1, -0.2, 1)): Ik {
        val a = br.com.rumoaos5km.motion.rad(lift)
        val dir = v(0, -kotlin.math.sin(a), kotlin.math.cos(a))
        val tipY = lerp(Body.ANKLE_Y, 0.055f, (lift / 50f).coerceIn(0f, 1f))
        val ankle = v(x, tipY, tipZ) - dir * 0.19f
        return ik(ankle.x, ankle.y, ankle.z, pole = pole, end = dir)
    }

    /** Pé chapado com a ponta em [tipZ] (mesma referência do [toeFoot], para o calcanhar poder subir sem a ponta sair do lugar). */
    private fun flatFoot(x: Number, tipZ: Number, pole: V3 = v(0.1, 0, 1)) = toeFoot(x, tipZ, 0f, pole)

    /** Carga do afundo/búlgaro. */
    private enum class Load { HALTERES, BARRA, SMITH, GOBLET }

    private fun loaded(p: Pose, load: Load): Pose = when (load) {
        Load.HALTERES -> hangArms(p, out = 0.06f)
        Load.BARRA, Load.SMITH -> p.both(arm = backBarHands())
        Load.GOBLET -> p.both(arm = ik(0.075, -0.13, 0.2, frame = Frame.CHEST, pole = v(0.35, -1, -0.1), grip = V3.UP))
    }

    private fun MotionBuilder.loadProps(load: Load) {
        when (load) {
            Load.HALTERES -> prop(Gear.dumbbells())
            Load.BARRA -> prop(Gear.barbell())
            Load.SMITH -> prop(smithFrame(SMITH_Z), smithBar())
            Load.GOBLET -> prop(gobletBell())
        }
    }

    private fun bulgaro(load: Load) = motion(View.LADO) {
        val front = foot(-0.11, 0.36, pole = v(-0.1, 0, 1), end = D.dir(90, -8))
        val rear = ik(0.11, 0.44 + 0.09, -0.62, pole = v(0.05, -1, 0.35), end = v(0, -0.3, -1).norm())
        fun pose(y: Float, z: Float, pitch: Float, neck: Float): Pose {
            var p = loaded(Pose(root = v(0, y, z), pitch = pitch, neckFlex = neck).side(Side.R, leg = front.copy(target = front.target.mirrorX(), pole = front.pole?.mirrorX(), end = front.end?.mirrorX())).side(Side.L, leg = rear), load)
            if (load == Load.SMITH) p = loaded(alignChestZ(p, BACK_BAR_LOCAL, SMITH_Z), load)
            return p
        }
        val top = pose(0.83f, -0.04f, 6f, 0f)
        val bottom = pose(0.49f, -0.09f, 14f, -10f)
        prop(Gear.flatBench(v(0, 0, -1.15), length = 1.2f, h = 0.44f))
        loadProps(load)
        repDown(top, bottom, down = 1.7f, up = 1.1f)
        hidden += View.CIMA
    }

    fun bulgaroHalteres() = bulgaro(Load.HALTERES)
    fun bulgaroBarra() = bulgaro(Load.BARRA)
    fun bulgaroSmith() = bulgaro(Load.SMITH)
    fun bulgaroKettlebell() = bulgaro(Load.GOBLET)

    // ------------------------------------------------------------------ Afundo estático

    private fun afundoEstatico(load: Load) = motion(View.LADO) {
        val frontR = foot(0.11, 0.3, pole = v(0.1, 0, 1), end = D.dir(90, 8))
        fun pose(y: Float, z: Float, pitch: Float, lift: Float): Pose {
            var p = loaded(
                Pose(root = v(0, y, z), pitch = pitch, neckFlex = 0f)
                    .side(Side.R, leg = frontR)
                    .side(Side.L, leg = toeFoot(0.11, -0.47, lift, pole = v(0.05, -0.4, 1))),
                load,
            )
            if (load == Load.SMITH) p = loaded(alignChestZ(p, BACK_BAR_LOCAL, SMITH_Z), load)
            return p
        }
        val top = pose(0.83f, -0.08f, 2f, 48f)
        val bottom = pose(0.51f, -0.1f, 6f, 60f)
        loadProps(load)
        repDown(top, bottom, down = 1.6f, up = 1.1f)
        hidden += View.CIMA
    }

    fun afundoEstaticoHalteres() = afundoEstatico(Load.HALTERES)
    fun afundoEstaticoBarra() = afundoEstatico(Load.BARRA)
    fun afundoSmith() = afundoEstatico(Load.SMITH)

    // ------------------------------------------------------------------ Afundos com passo

    /**
     * Uma repetição de afundo com passo, perna DIREITA na frente. [stepBack] = afundo reverso (a esquerda vai
     * para trás); senão a direita dá o passo à frente. [cross] = esquerda cruza por trás (curtsy).
     */
    private fun stepLungeKeys(load: Load, stepBack: Boolean, cross: Boolean = false): List<Pair<Pose, Float>> {
        val stand = loaded(Pose(root = v(0, Body.HIP_Y - 0.02f, 0)).side(Side.R, leg = flatFoot(0.11, 0.19)).side(Side.L, leg = flatFoot(0.11, 0.19)), load)
        return if (!stepBack) {
            // Passo à frente com a direita.
            val air = loaded(
                Pose(root = v(0, 0.88, 0.1), pitch = 4f).side(Side.R, leg = ik(0.11, 0.24, 0.38, pole = v(0.1, 0.2, 1), end = v(0, -0.2, 1).norm()))
                    .side(Side.L, leg = toeFoot(0.11, 0.19, 15f)),
                load,
            )
            val bottom = loaded(
                Pose(root = v(0, 0.5, 0.33), pitch = 6f).side(Side.R, leg = flatFoot(0.11, 0.84))
                    .side(Side.L, leg = toeFoot(0.11, 0.19, 62f, pole = v(0.05, -0.4, 1))),
                load,
            )
            listOf(stand to 0.2f, air to 0.15f, bottom to 1f, air to 0.5f)
        } else {
            val tipX = if (cross) -0.36f else 0.11f
            val tipZ = if (cross) -0.42f else -0.55f
            val air = loaded(
                Pose(root = v(0, 0.86, -0.05), pitch = 6f).side(Side.R, leg = flatFoot(0.11, 0.19))
                    .side(Side.L, leg = ik(if (cross) -0.05f else 0.11f, 0.26, -0.3, pole = v(0, -0.3, 1), end = v(0, -0.5, 1).norm())),
                load,
            )
            val bottom = loaded(
                Pose(root = v(if (cross) -0.04f else 0f, 0.5, -0.12), pitch = if (cross) 10f else 8f, roll = if (cross) -3f else 0f)
                    .side(Side.R, leg = flatFoot(0.11, 0.19, pole = v(0.1, 0, 1)))
                    .side(Side.L, leg = toeFoot(tipX, tipZ, 62f, pole = v(if (cross) -0.4f else 0.05f, -0.4, 1))),
                load,
            )
            listOf(stand to 0.2f, air to 0.15f, bottom to 1f, air to 0.5f)
        }
    }

    private fun MotionBuilder.playLunge(keys: List<Pair<Pose, Float>>, mirror: Boolean) {
        // stand -> air (rápido) -> fundo (desce devagar) -> air (sobe com força) -> stand
        val ks = keys.map { (p, e) -> (if (mirror) p.mirrored() else p) to e }
        key(ks[0].first, hold = 0.35f, move = 0.5f, effort = ks[0].second)
        key(ks[1].first, hold = 0f, move = 0.9f, effort = ks[1].second, ease = br.com.rumoaos5km.motion.Ease.LINEAR)
        key(ks[2].first, hold = 0.2f, move = 0.8f, effort = ks[2].second)
        key(ks[3].first, hold = 0f, move = 0.45f, effort = ks[3].second, ease = br.com.rumoaos5km.motion.Ease.LINEAR)
    }

    fun afundoFrente() = motion(View.LADO) {
        val keys = stepLungeKeys(Load.HALTERES, stepBack = false)
        playLunge(keys, false); playLunge(keys, true)
        loadProps(Load.HALTERES)
        hidden += View.CIMA
    }

    fun afundoReversoHalteres() = motion(View.LADO) {
        playLunge(stepLungeKeys(Load.HALTERES, stepBack = true), false)
        loadProps(Load.HALTERES)
        hidden += View.CIMA
    }

    fun afundoReversoBarra() = motion(View.LADO) {
        val keys = stepLungeKeys(Load.BARRA, stepBack = true)
        playLunge(keys, false); playLunge(keys, true)
        loadProps(Load.BARRA)
        hidden += View.CIMA
    }

    fun afundoCruzado() = motion(View.DESTAQUE) {
        playLunge(stepLungeKeys(Load.HALTERES, stepBack = true, cross = true), false)
        loadProps(Load.HALTERES)
    }

    // ------------------------------------------------------------------ Afundo andando (vai, vira e volta)

    private fun rot180(p: Pose, zc: Float): Pose {
        fun pt(a: V3) = v(-a.x, a.y, 2 * zc - a.z)
        fun dir(a: V3?) = a?.let { v(-it.x, it.y, -it.z) }
        fun limb(l: br.com.rumoaos5km.motion.Limb) = when (l) {
            is Ik -> if (l.frame == Frame.WORLD) l.copy(target = pt(l.target), pole = dir(l.pole), end = dir(l.end), grip = dir(l.grip)) else l
            is Fk -> l
        }
        return p.copy(root = pt(p.root), yaw = p.yaw + 180f, armL = limb(p.armL), armR = limb(p.armR), legL = limb(p.legL), legR = limb(p.legR))
    }

    fun afundoAndando() = motion(View.LADO) {
        val step = 0.66f
        val z0 = -step
        fun lunge(frontIsR: Boolean, zFront: Float, zRearTip: Float): Pose {
            val f = flatFoot(0.11, zFront + 0.19f)
            val r = toeFoot(0.11, zRearTip, 62f, pole = v(0.05, -0.4, 1))
            val p = Pose(root = v(0, 0.5, (zFront + zRearTip) / 2 - 0.02f), pitch = 6f)
            return hangArms(if (frontIsR) p.side(Side.R, leg = f).side(Side.L, leg = r) else p.side(Side.L, leg = f).side(Side.R, leg = r))
        }
        fun pass(onR: Boolean, zSupport: Float): Pose {
            val sup = flatFoot(0.11, zSupport + 0.19f)
            val swing = ik(0.11, 0.25, zSupport + 0.05f, pole = v(0.1, 0.2, 1), end = v(0, -0.3, 1).norm())
            val p = Pose(root = v(0, 0.9, zSupport - 0.02f), pitch = 3f)
            return hangArms(if (onR) p.side(Side.R, leg = sup).side(Side.L, leg = swing) else p.side(Side.L, leg = sup).side(Side.R, leg = swing))
        }
        val stand0 = hangArms(Pose(root = v(0, Body.HIP_Y - 0.02f, z0)).both(leg = flatFoot(0.11, z0 + 0.19f)))
        val stepIn = hangArms(Pose(root = v(0, 0.88, z0 + 0.1f), pitch = 4f).side(Side.L, leg = toeFoot(0.11, z0 + 0.19f, 15f))
            .side(Side.R, leg = ik(0.11, 0.24, z0 + 0.38f, pole = v(0.1, 0.2, 1), end = v(0, -0.2, 1).norm())))
        val l1 = lunge(true, z0 + step, z0 + 0.19f)
        val p1 = pass(true, z0 + step)
        val l2 = lunge(false, z0 + 2 * step, z0 + step + 0.19f)
        val p2 = pass(false, z0 + 2 * step)
        val zEnd = z0 + 2 * step
        val stand1 = hangArms(Pose(root = v(0, Body.HIP_Y - 0.02f, zEnd)).both(leg = flatFoot(0.11, zEnd + 0.19f)))
        val zc = (z0 + zEnd) / 2
        // Giro no lugar: pose intermediária olhando para +x, pés sem se cruzar.
        val turn = hangArms(
            Pose(root = v(0, Body.HIP_Y - 0.03f, zEnd), yaw = 90f)
                .side(Side.L, leg = ik(0.0, Body.ANKLE_Y, zEnd - 0.11f, pole = v(1, 0, 0), end = v(1, 0, 0)))
                .side(Side.R, leg = ik(0.0, Body.ANKLE_Y, zEnd + 0.11f, pole = v(1, 0, 0), end = v(1, 0, 0))),
        )
        val turnBack = rot180(turn, zc)
        val half = listOf(stand0, stepIn, l1, p1, l2, p2, stand1)
        val efforts = listOf(0.2f, 0.3f, 1f, 0.6f, 1f, 0.6f, 0.2f)
        val moves = listOf(0.5f, 0.9f, 0.9f, 0.9f, 0.9f, 0.6f, 0.5f)
        val holds = listOf(0.3f, 0f, 0.15f, 0f, 0.15f, 0f, 0.15f)
        for (i in half.indices) key(half[i], hold = holds[i], move = moves[i], effort = efforts[i])
        key(turn, hold = 0f, move = 0.45f, effort = 0.1f)
        for (i in half.indices) key(rot180(half[i], zc), hold = holds[i], move = moves[i], effort = efforts[i])
        key(turnBack, hold = 0f, move = 0.45f, effort = 0.1f)
        prop(Gear.dumbbells())
        hidden += View.CIMA
    }

    // ------------------------------------------------------------------ Afundo lateral

    fun afundoLateralHalter() = motion(View.FRENTE) {
        val hands = ik(0.045, -0.2, 0.2, frame = Frame.CHEST, pole = v(0.35, -1, -0.1), grip = V3.UP)
        val stand = Pose(root = v(0, Body.HIP_Y - 0.02f, 0)).both(arm = hands, leg = planted(0.1, 0.0, 5, 0.2))
        // Passo largo para o lado com a esquerda (o espelho faz a direita): pé no ar no meio do passo.
        val air = Pose(root = v(0.08, 0.89, 0)).both(arm = hands)
            .side(Side.R, leg = planted(0.1, 0.0, 5, 0.2))
            .side(Side.L, leg = ik(0.38, 0.2, 0.02, pole = v(0.3, 0.2, 1), end = D.dir(90, 5)))
        val bottom = Pose(root = v(0.38, 0.47, -0.16), pitch = 30f, side = -6f, neckFlex = -16f).both(arm = hands)
            .side(Side.R, leg = planted(0.1, 0.0, 5, 0.1))
            .side(Side.L, leg = foot(0.62, 0.0, pole = v(0.25, 0.1, 1), end = D.dir(90, 5)))
        for (m in listOf(false, true)) {
            fun f(p: Pose) = if (m) p.mirrored() else p
            key(f(stand), hold = 0.3f, move = 0.4f, effort = 0.2f)
            key(f(air), hold = 0f, move = 0.8f, effort = 0.3f)
            key(f(bottom), hold = 0.25f, move = 0.7f, effort = 1f)
            key(f(air), hold = 0f, move = 0.4f, effort = 0.5f)
        }
        prop(gobletDumbbell())
        hidden += View.CIMA
    }

    // ------------------------------------------------------------------ Subidas

    private const val STEP_H = 0.44f

    private fun subida(load: Load, bothOnTop: Boolean) = motion(View.LADO) {
        val benchZ = 0.45f
        val onBench = ik(-0.11, STEP_H + Body.ANKLE_Y, benchZ - 0.02f, pole = v(-0.1, 0.1, 1), end = D.dir(90, -5))
        val floorL = foot(0.11, -0.02, pole = v(0.1, 0, 1), end = D.dir(90, 5))
        fun legs(p: Pose, l: Ik) = loaded(p.side(Side.R, leg = onBench.copy(target = onBench.target.mirrorX(), pole = onBench.pole?.mirrorX(), end = onBench.end?.mirrorX())).side(Side.L, leg = l), load)
        val start = legs(Pose(root = v(0, 0.8, 0.1), pitch = 14f, neckFlex = -6f), floorL)
        val mid = legs(Pose(root = v(0, 1.12, 0.3), pitch = 10f), ik(0.11, 0.42, 0.12, pole = v(0.1, 0.3, 1), end = v(0, -0.4, 1).norm()))
        val topL = if (bothOnTop) ik(0.11, STEP_H + Body.ANKLE_Y, benchZ - 0.02f, pole = v(0.1, 0, 1), end = D.dir(90, 5))
        else ik(0.11, 0.62, 0.5, pole = v(0.1, 0.5, 1), end = v(0, -0.3, 1).norm())
        val top = legs(Pose(root = v(0, STEP_H + Body.HIP_Y - 0.02f, benchZ - 0.04f), pitch = 0f), topL)
        key(start, hold = 0.3f, move = 0.6f, effort = 0.5f)
        key(mid, hold = 0f, move = 0.6f, effort = 1f, ease = br.com.rumoaos5km.motion.Ease.OUT)
        key(top, hold = 0.35f, move = 0.8f, effort = 0.9f)
        key(mid, hold = 0f, move = 0.8f, effort = 0.5f, ease = br.com.rumoaos5km.motion.Ease.IN)
        prop(Gear.flatBench(v(0, 0, benchZ), length = 1.2f, h = STEP_H, yaw = 90f))
        loadProps(load)
        hidden += View.CIMA
    }

    fun subidaBancoHalteres() = subida(Load.HALTERES, bothOnTop = false)
    fun subidaBancoBarra() = subida(Load.BARRA, bothOnTop = true)

    fun subidaLateral() = motion(View.FRENTE) {
        val boxH = 0.4f
        val boxX = -0.42f
        val onBox = foot(0.36, 0.0, pole = v(0.2, 0, 1), end = D.dir(90, 5)).let { it.copy(target = v(it.target.x, boxH + Body.ANKLE_Y, it.target.z)) }
        fun pose(root: V3, sideLean: Float, l: Ik) = hangArms(Pose(root = root, side = sideLean, roll = -sideLean * 0.3f).side(Side.R, leg = onBox).side(Side.L, leg = l), out = 0.07f)
        val start = pose(v(-0.08, 0.8, 0), 6f, foot(0.13, 0.0, pole = v(0.1, 0, 1), end = D.dir(90, 5)))
        val mid = pose(v(-0.24, 1.12, 0), 3f, ik(0.02, 0.32, 0.05, pole = v(0.1, 0.3, 1), end = v(0, -0.3, 1).norm()))
        val top = pose(v(-0.3, boxH + Body.HIP_Y - 0.02f, 0), 0f, ik(-0.06, 0.56, 0.06, pole = v(0, 0.3, 1), end = v(0, -0.6, 1).norm()))
        key(start, hold = 0.3f, move = 0.6f, effort = 0.5f)
        key(mid, hold = 0f, move = 0.6f, effort = 1f, ease = br.com.rumoaos5km.motion.Ease.OUT)
        key(top, hold = 0.35f, move = 0.8f, effort = 0.9f)
        key(mid, hold = 0f, move = 0.8f, effort = 0.5f, ease = br.com.rumoaos5km.motion.Ease.IN)
        prop(Gear.step(v(boxX, 0, 0), v(0.22, boxH / 2, 0.26)), Gear.dumbbells())
        hidden += View.CIMA
    }

    // =====================================================================================
    // Adutores e panturrilha em pé
    // =====================================================================================

    /** Em pé de lado para a polia (à direita do atleta); a perna direita, presa pelo tornozelo, cruza para dentro. */
    fun aducaoPolia() = motion(View.FRENTE) {
        val anchor = v(-0.9, 0.12, 0.0)
        val base = Pose(root = v(0.02, Body.HIP_Y - 0.01f, 0), roll = -2f)
            .side(Side.L, leg = planted(0.1, 0.0, 8, 0.2), arm = fk(D.dir(25, 40), 95f, bendTo = v(-0.6, 0.2, 0.4)))
            .side(Side.R, arm = ik(0.6, 1.08, 0.06, pole = v(0.2, -1, -0.3), grip = V3.UP))
        val open = base.side(Side.R, leg = fk(D.dir(24, 88), 3f, end = v(0.15, -0.15, 1).norm()))
        val closed = base.side(Side.R, leg = fk(D.dir(14, -38), 3f, end = v(-0.1, -0.15, 1).norm()))
        prop(
            static(
                Rod(v(-0.95, 0, -0.45), v(-0.95, 2.05, -0.45), 0.04f, Palette.FRAME),
                box(v(-1.0, 0.04, -0.45), v(-0.9, 0.2, 0.05), Palette.FRAME),
                Rod(v(-0.95, 1.08, -0.45), v(-0.62, 1.08, 0.06), 0.02f, Palette.METAL),
                Rod(v(-0.6, 1.0, 0.06), v(-0.6, 1.16, 0.06), 0.018f, Palette.DARK_METAL),
            ),
            Gear.weightStack(v(-0.95, 0.0, -0.62)),
            Prop { s ->
                val a = s.leg(Side.R)
                listOf(Cable(anchor, a.end), sphere(anchor, 0.04f, Palette.DARK_METAL), capsule(a.end + V3.UP * 0.03f, a.end - V3.UP * 0.03f, 0.065f, Palette.PAD, extra = 0f))
            },
        )
        rep(open, closed, toEnd = 1.0f, back = 1.6f, holdEnd = 0.4f)
        hidden += View.CIMA
    }

    /** Deitado sobre o lado esquerdo, antebraço no chão, parte interna do tornozelo de cima (direito) no banco. */
    fun pranchaCopenhagen() = motion(View.FRENTE) {
        val roll = -85f
        fun body(rootY: Float, lift: Float): Pose {
            val p0 = Pose(root = v(0, rootY, 0), roll = roll + lift, neckSide = 4f)
            // Ombro de baixo bem acima do cotovelo apoiado no chão.
            val s0 = sk(p0)
            val sh = s0.arm(Side.L).root
            val hand = ik(sh.x + 0.02f, 0.055, sh.z + 0.33f, pole = v(0, -1, -0.4), end = V3.FWD, grip = V3.UP)
            return p0.side(Side.L, arm = hand, leg = fk(D.dir(10, 20), 25f))
                .side(Side.R, arm = fk(D.dir(12, -10), 8f))
        }
        // Na sustentação o tronco fica alinhado: ajusta a altura para o ombro ficar a 0,34 m.
        val holdP0 = fit(body(0.5f, 0f), 0.3f, 0.8f, 0.34f, { _, y -> body(y, 0f) }) { it.arm(Side.L).root.y }
        val sHold = sk(holdP0)
        val axisDown = sHold.pelvisRot.apply(V3.DOWN)
        val ankle = sHold.leg(Side.R).root + axisDown * 0.84f
        val topLeg = ik(ankle.x, ankle.y, ankle.z, pole = sHold.pelvisRot.apply(V3.FWD), end = sHold.pelvisRot.apply(V3.FWD))
        val holdP = holdP0.side(Side.R, leg = topLeg.copy(target = topLeg.target.mirrorX(), pole = topLeg.pole?.mirrorX(), end = topLeg.end?.mirrorX()))
        // Quadril baixo: o corpo gira em volta do ombro apoiado (o antebraço não sai do lugar).
        val shHold = sHold.arm(Side.L).root
        val down1 = fit(body(0.3f, -9f), 0.1f, 0.6f, 0.34f, { _, y -> body(y, -9f) }) { it.arm(Side.L).root.y }
        val dx = shHold.x - sk(down1).arm(Side.L).root.x
        val downP0 = down1.copy(root = down1.root + v(dx, 0, 0))
        val downP = downP0.copy(armL = holdP.armL).side(Side.R, leg = topLeg.copy(target = topLeg.target.mirrorX(), pole = topLeg.pole?.mirrorX(), end = topLeg.end?.mirrorX()))
        prop(Gear.flatBench(v(ankle.x, 0, 0), length = 1.0f, h = ankle.y - 0.06f), Gear.mat(v(0.3, 0, 0), length = 1.6f, width = 0.6f, alongX = true))
        key(downP, hold = 0.6f, move = 1.3f, effort = 0.2f)
        key(holdP, hold = 3.0f, move = 1.3f, effort = 1f)
    }

    fun panturrilhaSmith() = motion(View.LADO) {
        val stepTop = 0.08f
        fun pose(angle: Float): Pose {
            val a = br.com.rumoaos5km.motion.rad(angle)
            val dir = v(0, -kotlin.math.sin(a), kotlin.math.cos(a))
            val pivot = v(0.12, stepTop + 0.035f, SMITH_Z + 0.23f)
            val ankle = pivot - dir * 0.19f
            val legL = ik(ankle.x, ankle.y, ankle.z, pole = v(0.1, 0, 1), end = dir)
            val p = Pose(root = v(0, ankle.y + 0.862f, ankle.z + 0.01f)).both(arm = backBarHands(), leg = legL)
            return alignChestZ(p, BACK_BAR_LOCAL, SMITH_Z).let { q -> q.copy(root = v(0, q.root.y, q.root.z)) }
        }
        val down = pose(-20f)
        val up = pose(38f)
        prop(smithFrame(SMITH_Z), smithBar(), Gear.step(v(0, 0, SMITH_Z + 0.2f), v(0.32, stepTop / 2, 0.13), Palette.PLATE))
        rep(down, up, toEnd = 0.9f, back = 1.4f, holdStart = 0.6f, holdEnd = 0.5f)
        hidden += View.CIMA
    }
}
