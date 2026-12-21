package br.com.rumoaos5km.motion

/** Aparelho ou carga. Recalculado a cada quadro a partir do esqueleto. */
fun interface Prop {
    fun shapes(s: Skeleton): List<Shape>
}

/** Peça parada no mundo (banco, rack, máquina...). */
class StaticProp(private val list: List<Shape>) : Prop {
    override fun shapes(s: Skeleton) = list
}

fun static(vararg shapes: Shape) = StaticProp(shapes.toList())
fun static(shapes: List<Shape>) = StaticProp(shapes)

/** Aparelhos prontos. Medidas em metros; y = 0 é o chão. */
object Gear {
    // ------------------------------------------------------------ Cargas nas mãos

    /**
     * Barra entre as duas mãos.
     * @param length 2,2 (olímpica), 1,2 (W), 1,5 (barra curta).
     * @param plates número de anilhas de cada lado (0 = barra vazia).
     */
    fun barbell(length: Float = 2.2f, plates: Int = 2, plateR: Float = 0.225f, offset: V3 = V3.ZERO) = Prop { s ->
        val a = s.hand(Side.L) + offset
        val b = s.hand(Side.R) + offset
        val c = (a + b) * 0.5f
        val ax = (a - b).let { if (it.len() < 1e-3f) s.chestRot.apply(V3.LEFT) else it }.norm()
        bar(c, ax, length, plates, plateR)
    }

    /** Barra posicionada por função (ex.: apoiada no trapézio, no quadril). */
    fun barbellAt(length: Float = 2.2f, plates: Int = 2, plateR: Float = 0.225f, where: (Skeleton) -> Pair<V3, V3>) = Prop { s ->
        val (c, ax) = where(s)
        bar(c, ax.norm(), length, plates, plateR)
    }

    fun bar(c: V3, ax: V3, length: Float = 2.2f, plates: Int = 2, plateR: Float = 0.225f): List<Shape> {
        val out = mutableListOf<Shape>()
        val half = length / 2
        out += Rod(c - ax * half, c + ax * half, 0.014f, Palette.METAL)
        if (plates > 0 && length >= 1.4f) {
            val start = half - 0.42f
            for (sgn in listOf(-1f, 1f)) {
                for (i in 0 until plates) {
                    val r = if (i == 0) plateR else plateR * 0.8f
                    out += disc(c + ax * (sgn * (start + i * 0.05f)), ax, r, 0.04f, if (i == 0) Palette.PLATE_RIM else Palette.PLATE)
                }
                out += Rod(c + ax * (sgn * (start - 0.04f)), c + ax * (sgn * (start - 0.02f)), 0.025f, Palette.DARK_METAL)
            }
        } else if (plates > 0) {
            for (sgn in listOf(-1f, 1f)) {
                out += disc(c + ax * (sgn * (half - 0.1f)), ax, plateR * 0.75f, 0.04f, Palette.PLATE_RIM)
            }
        }
        return out
    }

    /** Halter em cada mão indicada. O eixo segue o `grip` do membro. */
    fun dumbbells(vararg sides: Side = arrayOf(Side.L, Side.R), size: Float = 1f) = Prop { s ->
        sides.flatMap { side -> dumbbell(s.arm(side).tip, s.arm(side).grip, size) }
    }

    fun dumbbell(c: V3, ax: V3, size: Float = 1f): List<Shape> {
        val a = ax.norm()
        val h = 0.075f * size
        return listOf(
            Rod(c - a * h, c + a * h, 0.016f, Palette.METAL),
            disc(c + a * (h + 0.025f), a, 0.065f * size, 0.05f, Palette.BELL),
            disc(c - a * (h + 0.025f), a, 0.065f * size, 0.05f, Palette.BELL),
        )
    }

    /** Kettlebell pendurado na pegada (alça para cima). */
    fun kettlebell(vararg sides: Side = arrayOf(Side.R), bothHands: Boolean = false) = Prop { s ->
        if (bothHands) {
            val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
            val down = (s.arm(Side.L).endDir + s.arm(Side.R).endDir).norm()
            bell(c, down)
        } else sides.flatMap { side -> bell(s.arm(side).tip, s.arm(side).endDir) }
    }

    private fun bell(grip: V3, down: V3): List<Shape> = listOf(
        Rod(grip - down * 0.02f, grip + down * 0.06f, 0.012f, Palette.DARK_METAL),
        sphere(grip + down * 0.15f, 0.1f, Palette.BELL),
    )

    /** Bola (medicine/slam) entre as mãos. */
    fun ball(r: Float = 0.14f, color: Int = Palette.BALL) = Prop { s ->
        val c = (s.hand(Side.L) + s.hand(Side.R)) * 0.5f
        val out = (s.arm(Side.L).front + s.arm(Side.R).front).let { if (it.len() < 1e-3f) V3.FWD else it.norm() }
        listOf(sphere(c + out * (r * 0.5f), r, color))
    }

    /** Anilha segurada com as duas mãos. */
    fun heldPlate(r: Float = 0.2f) = Prop { s ->
        val a = s.hand(Side.L); val b = s.hand(Side.R)
        val c = (a + b) * 0.5f
        val axis = (s.arm(Side.L).front + s.arm(Side.R).front).let { if (it.len() < 1e-3f) s.chestRot.apply(V3.FWD) else it }
        listOf(disc(c, axis, r, 0.04f, Palette.PLATE_RIM))
    }

    // ------------------------------------------------------------ Cabos e elásticos

    /**
     * Cabo saindo de [anchor] (mundo) até as mãos indicadas, com roldana.
     * @param toMiddle true = um só cabo até o meio das mãos (barra, corda, triângulo).
     * @param handle "barra", "corda" ou null (pegador simples).
     */
    fun cable(anchor: V3, vararg sides: Side = arrayOf(Side.R), toMiddle: Boolean = false, handle: String? = null, column: Boolean = true) = Prop { s ->
        val out = mutableListOf<Shape>()
        out += sphere(anchor, 0.045f, Palette.DARK_METAL)
        if (column) {
            out += box(v(anchor.x - 0.06f, 0, anchor.z - 0.16f), v(anchor.x + 0.06f, maxOf(anchor.y + 0.25f, 2.2f), anchor.z - 0.06f), Palette.FRAME)
        }
        if (toMiddle) {
            val a = s.hand(Side.L); val b = s.hand(Side.R)
            val m = (a + b) * 0.5f
            when (handle) {
                "corda" -> {
                    val top = m + (anchor - m).norm() * 0.12f
                    out += Cable(anchor, top, 2.4f, Palette.CABLE)
                    out += Cable(top, a, 4.5f, Palette.WOOD)
                    out += Cable(top, b, 4.5f, Palette.WOOD)
                }
                else -> {
                    out += Cable(anchor, m)
                    out += Rod(a + (a - b).norm() * 0.06f, b - (a - b).norm() * 0.06f, 0.013f, Palette.METAL)
                }
            }
        } else {
            sides.forEach { side -> out += Cable(anchor, s.hand(side)); out += sphere(s.hand(side), 0.03f, Palette.DARK_METAL) }
        }
        out
    }

    /** Elástico preso em [anchor] (ou sob os pés quando null) até as mãos. */
    fun band(anchor: V3?, vararg sides: Side = arrayOf(Side.L, Side.R)) = Prop { s ->
        sides.map { side ->
            val a = anchor ?: s.leg(side).let { (it.end + it.tip) * 0.5f }
            Cable(a, s.hand(side), 3f, Palette.BAND)
        }
    }

    /** Mini band em volta das coxas, logo acima dos joelhos. */
    fun miniBand() = Prop { s ->
        val a = lerp(s.leg(Side.L).root, s.leg(Side.L).mid, 0.85f)
        val b = lerp(s.leg(Side.R).root, s.leg(Side.R).mid, 0.85f)
        listOf(Cable(a, b, 5f, Palette.BAND))
    }

    // ------------------------------------------------------------ Bancos e estações

    /** Banco reto: tampo com altura [h], comprimento ao longo de z, centrado em [center] (x, z). */
    fun flatBench(center: V3 = v(0, 0, 0), length: Float = 1.2f, h: Float = 0.44f, yaw: Float = 0f): StaticProp {
        val r = Rot.y(yaw)
        fun p(x: Float, y: Float, z: Float) = center + r.apply(v(x, y, z))
        return static(
            Box(p(0f, h - 0.04f, 0f), r, v(0.14f, 0.04f, length / 2), Palette.PAD),
            Box(p(0f, (h - 0.08f) / 2, length / 2 - 0.12f), r, v(0.04f, (h - 0.08f) / 2, 0.04f), Palette.FRAME),
            Box(p(0f, (h - 0.08f) / 2, -length / 2 + 0.12f), r, v(0.04f, (h - 0.08f) / 2, 0.04f), Palette.FRAME),
            Box(p(0f, 0.02f, length / 2 - 0.12f), r, v(0.22f, 0.02f, 0.04f), Palette.FRAME),
            Box(p(0f, 0.02f, -length / 2 + 0.12f), r, v(0.22f, 0.02f, 0.04f), Palette.FRAME),
        )
    }

    /**
     * Banco com encosto inclinado (supino inclinado, rosca sentada, desenvolvimento).
     * O assento fica em [seat] (centro do tampo); o encosto sobe para trás (-z) com [angle] graus
     * em relação ao chão (90 = vertical). Negativo = declinado (cabeça para baixo).
     */
    fun inclineBench(seat: V3 = v(0, 0.45, 0), angle: Float = 30f, backLen: Float = 0.85f, yaw: Float = 0f): StaticProp {
        val r = Rot.y(yaw)
        val out = mutableListOf<Shape>()
        val seatC = seat + r.apply(v(0, -0.04, 0.12))
        out += Box(seatC, r, v(0.15f, 0.04f, 0.2f), Palette.PAD)
        val dir = r.apply(Rot.x(-angle).apply(v(0, 0, -1))) // sobe para trás
        val back0 = seat + r.apply(v(0, -0.02, -0.06))
        val backC = back0 + dir * (backLen / 2)
        out += Box(backC, r * Rot.x(-angle), v(0.14f, 0.04f, backLen / 2), Palette.PAD)
        out += Box(v(seatC.x, seatC.y / 2 - 0.02f, seatC.z), r, v(0.04f, seatC.y / 2 - 0.02f, 0.04f), Palette.FRAME)
        val backEnd = back0 + dir * (backLen * 0.75f)
        if (backEnd.y > 0.1f) out += Rod(v(backEnd.x, 0, backEnd.z), backEnd - r.apply(v(0, 0.05, 0)), 0.025f, Palette.FRAME)
        out += Box(v(seatC.x, 0.02f, seatC.z), r, v(0.24f, 0.02f, 0.3f), Palette.FRAME)
        return static(out)
    }

    /** Rack/gaiola com suportes na altura [hookY] e barra fixa no topo. */
    fun rack(z: Float = -0.35f, width: Float = 1.2f, hookY: Float = 1.35f, depth: Float = 0.6f): StaticProp {
        val out = mutableListOf<Shape>()
        val w = width / 2
        for (x in listOf(-w, w)) for (zz in listOf(z, z + depth)) out += Rod(v(x, 0, zz), v(x, 2.3, zz), 0.03f, Palette.FRAME)
        out += Rod(v(-w, 2.3, z), v(w, 2.3, z), 0.025f, Palette.FRAME)
        out += Rod(v(-w, 2.3, z + depth), v(w, 2.3, z + depth), 0.025f, Palette.FRAME)
        for (x in listOf(-w, w)) out += Box(v(x, hookY, z + depth), Rot.I, v(0.03f, 0.03f, 0.06f), Palette.DARK_METAL)
        return static(out)
    }

    /** Barra fixa horizontal na altura [y], ao longo de x. */
    fun pullUpBar(y: Float = 2.25f, z: Float = 0f, width: Float = 1.3f): StaticProp {
        val w = width / 2
        return static(
            Rod(v(-w, y, z), v(w, y, z), 0.016f, Palette.METAL),
            Rod(v(-w - 0.05f, y, z), v(-w - 0.05f, y + 0.4f, z), 0.025f, Palette.FRAME),
            Rod(v(w + 0.05f, y, z), v(w + 0.05f, y + 0.4f, z), 0.025f, Palette.FRAME),
        )
    }

    /** Paralelas: duas barras ao longo de z, em x = ±[halfWidth]. */
    fun parallels(y: Float = 1.15f, halfWidth: Float = 0.27f, z: Float = 0f, length: Float = 0.9f): StaticProp {
        val out = mutableListOf<Shape>()
        for (x in listOf(-halfWidth, halfWidth)) {
            out += Rod(v(x, y, z - length / 2), v(x, y, z + length / 2), 0.022f, Palette.METAL)
            out += Rod(v(x, 0, z - length / 2 + 0.08f), v(x, y, z - length / 2 + 0.08f), 0.03f, Palette.FRAME)
            out += Rod(v(x, 0, z + length / 2 - 0.08f), v(x, y, z + length / 2 - 0.08f), 0.03f, Palette.FRAME)
        }
        return static(out)
    }

    /** Caixa/step/plataforma. */
    fun step(center: V3, half: V3 = v(0.3, 0.2, 0.25), color: Int = Palette.WOOD) =
        static(Box(center + v(0, half.y, 0), Rot.I, half, color))

    /** Colchonete no chão ao longo de z (ou x se [alongX]). */
    fun mat(center: V3 = V3.ZERO, length: Float = 1.8f, width: Float = 0.6f, alongX: Boolean = false): StaticProp {
        val h = if (alongX) v(length / 2, 0.008f, width / 2) else v(width / 2, 0.008f, length / 2)
        return static(Box(center + v(0, 0.008, 0), Rot.I, h, Palette.MAT))
    }

    /** Bola suíça. */
    fun swissBall(center: V3, r: Float = 0.32f) = static(sphere(center, r, 0xFF3A6E8F.toInt()))

    /** Rolo de espuma ao longo de x. */
    fun foamRoller(center: V3, alongX: Boolean = true) =
        static(capsule(center - (if (alongX) V3.LEFT else V3.FWD) * 0.4f, center + (if (alongX) V3.LEFT else V3.FWD) * 0.4f, 0.075f, 0xFF2F5D7A.toInt(), extra = 0f))

    /** Estofado preso a um ponto do corpo (rolo da extensora, apoio de máquina). */
    fun padAt(r: Float = 0.06f, len: Float = 0.32f, color: Int = Palette.PAD, where: (Skeleton) -> Pair<V3, V3>) = Prop { s ->
        val (c, axis) = where(s)
        listOf(capsule(c - axis.norm() * (len / 2), c + axis.norm() * (len / 2), r, color, extra = 0f))
    }

    /** Alavanca de máquina: tubo do pivô até um ponto do corpo + pegador/rolo. */
    fun lever(pivot: V3, where: (Skeleton) -> V3, color: Int = Palette.FRAME) = Prop { s ->
        listOf(sphere(pivot, 0.05f, Palette.DARK_METAL), Rod(pivot, where(s), 0.025f, color))
    }

    /** Pilha de anilhas da máquina (decorativa) com cabo até [to]. */
    fun weightStack(base: V3, to: ((Skeleton) -> V3)? = null) = Prop { s ->
        val out = mutableListOf<Shape>(
            box(base + v(-0.14, 0, -0.1), base + v(0.14, 1.9, 0.1), Palette.FRAME),
            box(base + v(-0.11, 0.08, -0.08), base + v(0.11, 0.6, 0.11), Palette.PLATE),
        )
        if (to != null) out += Cable(base + v(0, 1.9, 0.11), to(s))
        out
    }
}
