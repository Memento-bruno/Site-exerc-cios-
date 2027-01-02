package br.com.rumoaos5km.motion

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.data.catalog.Muscle
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Transforma esqueleto + aparelhos em operações de desenho 2D já ordenadas (do fundo para a frente).
 * Os desenhistas (Compose no app, AWT na prévia) só pintam o que vem aqui.
 */

/** Elipse na tela. [hx], [hy]: ponto de brilho no círculo unitário da elipse (antes da escala). */
class OvalOp(
    val cx: Float, val cy: Float, val rx: Float, val ry: Float, val angleDeg: Float,
    val light: Int, val base: Int, val dark: Int,
    val hx: Float, val hy: Float,
    val alpha: Float = 1f,
    /** Elipse da parte do corpo onde o músculo é pintado (recorte). */
    val clip: OvalOp? = null,
    val outline: Int? = null,
    /** Brilho extra (músculo em esforço). */
    val glow: Float = 0f,
) : DrawOp

class PolyOp(val xs: FloatArray, val ys: FloatArray, val color: Int, val outline: Int? = null) : DrawOp

class LineOp(val x0: Float, val y0: Float, val x1: Float, val y1: Float, val width: Float, val color: Int, val sheen: Int? = null) : DrawOp

sealed interface DrawOp

/** Câmera em órbita em volta do atleta. */
class Camera(val yaw: Float, val pitch: Float, val distance: Float = 6f) {
    val dir: V3 = v(sin(rad(yaw)) * cos(rad(pitch)), sin(rad(pitch)), cos(rad(yaw)) * cos(rad(pitch))).norm()
    val right: V3 = (V3.UP cross dir).norm()
    val up: V3 = (dir cross right).norm()
    /** Direção da luz (vem de cima, da esquerda da tela e um pouco da frente). */
    val light: V3 = (up * 0.75f - right * 0.45f + dir * 0.6f).norm()

    fun depth(p: V3) = p dot dir
}

/** Enquadramento: centro e escala (px por metro). */
class Fit(val cx: Float, val cy: Float, val scale: Float, val center: V3)

object MotionRenderer {
    private const val OUTLINE = 0xFF0B1116.toInt()

    /** Caixa 3D que contém todo o movimento (para enquadrar sem a câmera "pular"). */
    fun bounds(motion: Motion, samples: Int = 24): Pair<V3, V3> {
        var lo = v(1e9, 1e9, 1e9)
        var hi = v(-1e9, -1e9, -1e9)
        fun add(p: V3, r: Float) {
            lo = v(min(lo.x, p.x - r), min(lo.y, p.y - r), min(lo.z, p.z - r))
            hi = v(max(hi.x, p.x + r), max(hi.y, p.y + r), max(hi.z, p.z + r))
        }
        for (i in 0 until samples) {
            val (pose, _) = motion.sample(motion.duration * i / samples)
            val sk = Rig.solve(pose)
            for (part in Mannequin.parts(sk)) add(part.shape.center, max(part.shape.radii.x, max(part.shape.radii.y, part.shape.radii.z)))
            for (prop in motion.props) for (sh in prop.shapes(sk)) when (sh) {
                is Ellipsoid -> add(sh.center, max(sh.radii.x, max(sh.radii.y, sh.radii.z)))
                is Rod -> { add(sh.a, sh.radius); add(sh.b, sh.radius) }
                is Cable -> { add(sh.a, 0f); add(sh.b, 0f) }
                is Box -> for (i in 0 until 8) add(sh.center + sh.axes.apply(v(if (i and 1 == 0) -sh.half.x else sh.half.x, if (i and 2 == 0) -sh.half.y else sh.half.y, if (i and 4 == 0) -sh.half.z else sh.half.z)), 0f)
                is Poly -> sh.points.forEach { add(it, 0f) }
            }
        }
        return lo to hi
    }

    fun fit(bounds: Pair<V3, V3>, cam: Camera, w: Float, h: Float, pad: Float = 0.08f): Fit {
        val (lo, hi) = bounds
        val center = (lo + hi) * 0.5f
        var minX = 1e9f; var maxX = -1e9f; var minY = 1e9f; var maxY = -1e9f
        for (i in 0 until 8) {
            val p = v(if (i and 1 == 0) lo.x else hi.x, if (i and 2 == 0) lo.y else hi.y, if (i and 4 == 0) lo.z else hi.z) - center
            val x = p dot cam.right
            val y = -(p dot cam.up)
            minX = min(minX, x); maxX = max(maxX, x); minY = min(minY, y); maxY = max(maxY, y)
        }
        val bw = (maxX - minX).coerceAtLeast(0.4f)
        val bh = (maxY - minY).coerceAtLeast(0.4f)
        val scale = min(w * (1 - 2 * pad) / bw, h * (1 - 2 * pad) / bh)
        return Fit(w / 2 - (minX + maxX) / 2 * scale, h / 2 - (minY + maxY) / 2 * scale, scale, center)
    }

    /**
     * Desenha um quadro.
     * @param primary músculos principais (vermelho); [secondary] em azul.
     * @param effort 0..1 vindo da animação.
     * @param density px por dp (para traços finos).
     */
    fun frame(
        motion: Motion,
        time: Float,
        cam: Camera,
        fit: Fit,
        primary: Set<Muscle>,
        secondary: Set<Muscle>,
        density: Float = 1f,
        floor: Boolean = true,
        /** Exercício unilateral: acende só os músculos deste lado (ver [workingSide]). */
        onlySide: Side? = null,
    ): List<DrawOp> {
        val (pose, effort) = motion.sample(time)
        val sk = Rig.solve(pose)
        val ops = ArrayList<DrawOp>(96)

        fun proj(p: V3): Triple<Float, Float, Float> {
            val q = p - fit.center
            val d = q dot cam.dir
            val k = cam.distance / (cam.distance - d).coerceAtLeast(0.5f)
            return Triple(fit.cx + (q dot cam.right) * fit.scale * k, fit.cy - (q dot cam.up) * fit.scale * k, fit.scale * k)
        }

        if (floor) floorOps(sk, cam, ::proj, ops, density)

        // ---- Itens a ordenar
        val items = ArrayList<Item>(80)
        val parts = Mannequin.parts(sk)
        val partOval = HashMap<Pair<String, Side?>, OvalOp>()

        // Faixa de profundidade do corpo, para escurecer o lado de trás.
        val depths = parts.map { cam.depth(it.shape.center) }
        val dMin = depths.min(); val dMax = depths.max()
        fun depthShade(d: Float) = if (dMax - dMin < 1e-3f) 0f else 1f - (d - dMin) / (dMax - dMin)

        for (part in parts) {
            val oval = ellipseOp(part.shape, cam, ::proj, part.shape.color, darken = 0.22f * depthShade(cam.depth(part.shape.center)), outline = OUTLINE)
            partOval[part.name to part.side] = oval
            val patches = if (onlySide != null && part.side != null && part.side != onlySide) emptyList()
                else musclePatches(part, primary, secondary, effort, cam, ::proj, oval, onlySide)
            val faceOps = if (part.name == "head") listOfNotNull(faceOp(part, cam, ::proj, oval)) else emptyList()
            items += Item(cam.depth(part.shape.center)) { listOf(oval) + patches + faceOps }
        }

        for (prop in motion.props) addShapes(prop.shapes(sk), cam, ::proj, fit, density, items)
        items.sortBy { it.depth }
        for (it in items) ops += it.emit()
        return ops
    }

    /**
     * Lado que trabalha num exercício unilateral: o lado cujos membros se movem claramente mais.
     * null quando os dois lados se movem parecido (alternados, bilaterais).
     */
    fun workingSide(motion: Motion, samples: Int = 24): Side? {
        val moved = HashMap<Side, Float>()
        var prev: Skeleton? = null
        for (i in 0..samples) {
            val sk = Rig.solve(motion.sample(motion.duration * i / samples).first)
            prev?.let { p ->
                for (s in Side.entries) {
                    val d = (sk.arm(s).tip - p.arm(s).tip).len() + (sk.leg(s).end - p.leg(s).end).len() +
                        (sk.arm(s).mid - p.arm(s).mid).len() + (sk.leg(s).mid - p.leg(s).mid).len()
                    moved[s] = (moved[s] ?: 0f) + d
                }
            }
            prev = sk
        }
        val l = moved[Side.L] ?: 0f
        val r = moved[Side.R] ?: 0f
        return when {
            l > r * 1.6f && l > 0.05f -> Side.L
            r > l * 1.6f && r > 0.05f -> Side.R
            else -> null
        }
    }


    /** Item a ordenar por profundidade (do fundo para a frente). */
    private class Item(val depth: Float, val emit: () -> List<DrawOp>)

    private fun addShapes(
        shapes: List<Shape>,
        cam: Camera,
        proj: (V3) -> Triple<Float, Float, Float>,
        fit: Fit,
        density: Float,
        items: MutableList<Item>,
    ) {
        for (shape in shapes) {
            when (shape) {
                is Ellipsoid -> items += Item(cam.depth(shape.center)) {
                    val o = ellipseOp(shape, cam, proj, shape.color, 0f, OUTLINE)
                    if (!shape.seeThrough) listOf(o) else {
                        // Anilha vista de frente cobre o corpo: fica translúcida.
                        val faceOn = kotlin.math.abs(shape.axes.cy dot cam.dir)
                        val a = 1f - 0.55f * smoothstep(0.55f, 0.9f, faceOn)
                        listOf(OvalOp(o.cx, o.cy, o.rx, o.ry, o.angleDeg, o.light, o.base, o.dark, o.hx, o.hy, alpha = a, outline = o.outline))
                    }
                }
                is Box -> boxFaces(shape, cam, proj).forEach { (d, op) -> items += Item(d) { listOf(op) } }
                is Rod -> rodOps(shape, cam, proj, fit, items = { d, op -> items += Item(d) { listOf(op) } })
                is Cable -> {
                    val (x0, y0) = proj(shape.a); val (x1, y1) = proj(shape.b)
                    items += Item(cam.depth((shape.a + shape.b) * 0.5f) + 0.02f) { listOf(LineOp(x0, y0, x1, y1, shape.widthDp * density, shape.color)) }
                }
                is Poly -> {
                    val pts = shape.points.map { proj(it) }
                    val d = shape.points.fold(0f) { acc, p -> acc + cam.depth(p) } / shape.points.size
                    items += Item(d) { listOf(PolyOp(pts.map { it.first }.toFloatArray(), pts.map { it.second }.toFloatArray(), shape.color, OUTLINE)) }
                }
            }
        }
    }

    // ------------------------------------------------------------ Objeto parado (sem boneco)

    /** Caixa 3D que contém as formas (para enquadrar um aparelho sozinho). */
    fun bounds(shapes: List<Shape>): Pair<V3, V3> {
        var lo = v(1e9, 1e9, 1e9)
        var hi = v(-1e9, -1e9, -1e9)
        fun add(p: V3, r: Float) {
            lo = v(min(lo.x, p.x - r), min(lo.y, p.y - r), min(lo.z, p.z - r))
            hi = v(max(hi.x, p.x + r), max(hi.y, p.y + r), max(hi.z, p.z + r))
        }
        for (sh in shapes) when (sh) {
            is Ellipsoid -> add(sh.center, max(sh.radii.x, max(sh.radii.y, sh.radii.z)))
            is Rod -> { add(sh.a, sh.radius); add(sh.b, sh.radius) }
            is Cable -> { add(sh.a, 0f); add(sh.b, 0f) }
            is Box -> for (i in 0 until 8) add(sh.center + sh.axes.apply(v(if (i and 1 == 0) -sh.half.x else sh.half.x, if (i and 2 == 0) -sh.half.y else sh.half.y, if (i and 4 == 0) -sh.half.z else sh.half.z)), 0f)
            is Poly -> sh.points.forEach { add(it, 0f) }
        }
        return lo to hi
    }

    /**
     * Desenha um aparelho parado, sem o boneco (tela de equipamentos).
     * O piso acompanha o tamanho do aparelho.
     */
    fun still(shapes: List<Shape>, cam: Camera, fit: Fit, density: Float = 1f, floor: Boolean = true): List<DrawOp> {
        fun proj(p: V3): Triple<Float, Float, Float> {
            val q = p - fit.center
            val d = q dot cam.dir
            val k = cam.distance / (cam.distance - d).coerceAtLeast(0.5f)
            return Triple(fit.cx + (q dot cam.right) * fit.scale * k, fit.cy - (q dot cam.up) * fit.scale * k, fit.scale * k)
        }
        val ops = ArrayList<DrawOp>(64)
        if (floor) {
            val (lo, hi) = bounds(shapes)
            val c = v((lo.x + hi.x) / 2, 0, (lo.z + hi.z) / 2)
            val r = (maxOf(hi.x - lo.x, hi.z - lo.z) * 0.62f).coerceIn(0.35f, 1.6f)
            floorDisc(c, r, ::proj, ops, density)
            val shadow = Ellipsoid(v(c.x, 0.001f, c.z), Rot.I, v((hi.x - lo.x) * 0.5f + 0.05f, 0.001f, (hi.z - lo.z) * 0.5f + 0.05f), 0xFF000000.toInt())
            val o = ellipseOp(shadow, cam, ::proj, 0xFF000000.toInt(), 0f, null)
            ops += OvalOp(o.cx, o.cy, o.rx, o.ry, o.angleDeg, 0x00000000, 0x44000000, 0x00000000, 0f, 0f)
        }
        val items = ArrayList<Item>(shapes.size * 2)
        addShapes(shapes, cam, ::proj, fit, density, items)
        items.sortBy { it.depth }
        for (it in items) ops += it.emit()
        return ops
    }

    // ------------------------------------------------------------ Chão e sombra

    private fun floorOps(sk: Skeleton, cam: Camera, proj: (V3) -> Triple<Float, Float, Float>, ops: MutableList<DrawOp>, density: Float) {
        floorDisc(v(sk.pelvis.x, 0, sk.pelvis.z), 1.3f, proj, ops, density)
        // Sombra suave sob o corpo.
        val sc = v(sk.pelvis.x, 0.001f, sk.pelvis.z)
        val h = sk.pelvis.y
        val sr = 0.32f + 0.1f * (1f - (h / Body.HIP_Y).coerceIn(0f, 1f))
        val shadow = Ellipsoid(sc, Rot.I, v(sr, 0.001f, sr * 0.8f), 0xFF000000.toInt())
        val o = ellipseOp(shadow, cam, proj, 0xFF000000.toInt(), 0f, null)
        ops += OvalOp(o.cx, o.cy, o.rx, o.ry, o.angleDeg, 0x00000000, 0x55000000, 0x00000000, 0f, 0f)
    }

    /** Disco do piso com linhas a cada 0,5 m. */
    private fun floorDisc(c: V3, r: Float, proj: (V3) -> Triple<Float, Float, Float>, ops: MutableList<DrawOp>, density: Float) {
        val n = 24
        val xs = FloatArray(n); val ys = FloatArray(n)
        for (i in 0 until n) {
            val a = 2 * Math.PI.toFloat() * i / n
            val (x, y) = proj(c + v(cos(a) * r, 0, sin(a) * r))
            xs[i] = x; ys[i] = y
        }
        ops += PolyOp(xs, ys, Palette.FLOOR)
        // Linhas do piso (a cada 0,5 m) recortadas ao disco.
        val kMax = (r / 0.5f).toInt()
        for (k in -kMax..kMax) {
            val o = k * 0.5f
            val h = sqrt((r * r - o * o).coerceAtLeast(0f))
            val (ax, ay) = proj(c + v(o, 0, -h)); val (bx, by) = proj(c + v(o, 0, h))
            ops += LineOp(ax, ay, bx, by, 1f * density, Palette.FLOOR_LINE)
            val (cx2, cy2) = proj(c + v(-h, 0, o)); val (dx, dy) = proj(c + v(h, 0, o))
            ops += LineOp(cx2, cy2, dx, dy, 1f * density, Palette.FLOOR_LINE)
        }
    }

    // ------------------------------------------------------------ Elipses

    /** Projeção de um elipsoide: elipse com covariância (P·M)(P·M)ᵀ. O 3º valor de [proj] é px por metro. */
    fun ellipseOp(e: Ellipsoid, cam: Camera, proj: (V3) -> Triple<Float, Float, Float>, color: Int, darken: Float, outline: Int?): OvalOp {
        val (cx, cy, k) = proj(e.center)
        val a = e.axes.cx * e.radii.x
        val b = e.axes.cy * e.radii.y
        val c = e.axes.cz * e.radii.z
        // Linhas da projeção (direita, baixo).
        val r = cam.right; val u = -cam.up
        val m00 = a dot r; val m01 = b dot r; val m02 = c dot r
        val m10 = a dot u; val m11 = b dot u; val m12 = c dot u
        val sxx = m00 * m00 + m01 * m01 + m02 * m02
        val syy = m10 * m10 + m11 * m11 + m12 * m12
        val sxy = m00 * m10 + m01 * m11 + m02 * m12
        val tr = (sxx + syy) / 2
        val det = sqrt(((sxx - syy) / 2).let { it * it } + sxy * sxy)
        val l1 = (tr + det).coerceAtLeast(1e-8f)
        val l2 = (tr - det).coerceAtLeast(1e-8f)
        val ang = 0.5f * atan2(2 * sxy, sxx - syy)
        val scale = k
        val rx = sqrt(l1) * scale
        val ry = sqrt(l2) * scale
        val base = shade(color, 1f - darken)
        // Brilho: luz no canto superior esquerdo da tela, convertido para o círculo unitário.
        val lx = -0.38f; val ly = -0.48f
        val ca = cos(-ang); val sa = sin(-ang)
        val hx = (lx * ca - ly * sa); val hy = (lx * sa + ly * ca)
        return OvalOp(cx, cy, rx, ry, deg(ang), shade(base, 1.42f), base, shade(base, 0.48f), hx, hy, outline = outline)
    }

    // ------------------------------------------------------------ Músculos

    private fun musclePatches(
        part: Part,
        primary: Set<Muscle>,
        secondary: Set<Muscle>,
        effort: Float,
        cam: Camera,
        proj: (V3) -> Triple<Float, Float, Float>,
        parentOval: OvalOp,
        onlySide: Side? = null,
    ): List<DrawOp> {
        val out = ArrayList<DrawOp>()
        fun add(m: Muscle, isPrimary: Boolean) {
            for (patch in MusclePatches.map[m].orEmpty()) {
                if (patch.part != part.name) continue
                val sides: List<Float> = when {
                    part.side != null -> listOf(-part.side.sign) // nos membros, x local positivo = medial no lado esquerdo
                    patch.bilateral && onlySide != null -> listOf(onlySide.sign)
                    patch.bilateral -> listOf(1f, -1f)
                    else -> listOf(1f)
                }
                val e = part.shape
                for (sx in sides) {
                    val local = v(patch.pos.x * e.radii.x * sx, patch.pos.y * e.radii.y, patch.pos.z * e.radii.z)
                    val center = e.center + e.axes.apply(local)
                    val n = e.axes.apply(v(patch.normal.x * sx, patch.normal.y, patch.normal.z)).norm()
                    val facing = n dot cam.dir
                    val vis = smoothstep(-0.25f, 0.3f, facing)
                    if (vis <= 0.02f) continue
                    val pe = Ellipsoid(center, e.axes, v(patch.radii.x * e.radii.x, patch.radii.y * e.radii.y, patch.radii.z * e.radii.z), 0)
                    val col = if (isPrimary) Palette.PRIMARY else Palette.SECONDARY
                    val o = ellipseOp(pe, cam, proj, col, 0f, null)
                    val strength = if (isPrimary) 0.78f + 0.22f * effort else 0.62f + 0.12f * effort
                    out += OvalOp(o.cx, o.cy, o.rx, o.ry, o.angleDeg, o.light, o.base, o.dark, o.hx, o.hy,
                        alpha = vis * strength, clip = parentOval, glow = if (isPrimary) effort else 0f)
                }
            }
        }
        // Secundários primeiro; principais por cima.
        secondary.filter { it !in primary }.forEach { add(it, false) }
        primary.forEach { add(it, true) }
        return out
    }

    /** Viseira escura na frente da cabeça para mostrar para onde o boneco olha. */
    private fun faceOp(part: Part, cam: Camera, proj: (V3) -> Triple<Float, Float, Float>, parent: OvalOp): OvalOp? {
        val e = part.shape
        val n = e.axes.cz
        val vis = smoothstep(-0.3f, 0.25f, n dot cam.dir)
        if (vis <= 0.02f) return null
        val pe = Ellipsoid(e.center + e.axes.apply(v(0, 0.1 * e.radii.y, 0.62 * e.radii.z)), e.axes, v(0.78 * e.radii.x, 0.36 * e.radii.y, 0.5 * e.radii.z), 0)
        val o = ellipseOp(pe, cam, proj, Palette.FACE, 0f, null)
        return OvalOp(o.cx, o.cy, o.rx, o.ry, o.angleDeg, o.light, o.base, o.dark, o.hx, o.hy, alpha = vis, clip = parent)
    }

    // ------------------------------------------------------------ Caixas e barras

    private fun boxFaces(b: Box, cam: Camera, proj: (V3) -> Triple<Float, Float, Float>): List<Pair<Float, DrawOp>> {
        val out = ArrayList<Pair<Float, DrawOp>>(3)
        val ax = listOf(b.axes.cx * b.half.x, b.axes.cy * b.half.y, b.axes.cz * b.half.z)
        for (i in 0 until 3) for (sgn in listOf(-1f, 1f)) {
            val n = ax[i] * sgn
            val nn = n.norm()
            if ((nn dot cam.dir) <= 0.001f) continue // face de costas para a câmera
            val u = ax[(i + 1) % 3]; val w = ax[(i + 2) % 3]
            val fc = b.center + n
            val corners = listOf(fc + u + w, fc + u - w, fc - u - w, fc - u + w)
            val pts = corners.map { proj(it) }
            val lambert = 0.55f + 0.55f * (nn dot cam.light).coerceAtLeast(0f)
            val col = shade(b.color, lambert)
            out += cam.depth(b.center) + (nn dot cam.dir) * 0.001f to PolyOp(pts.map { it.first }.toFloatArray(), pts.map { it.second }.toFloatArray(), col, OUTLINE)
        }
        return out
    }

    private fun rodOps(r: Rod, cam: Camera, proj: (V3) -> Triple<Float, Float, Float>, fit: Fit, items: (Float, DrawOp) -> Unit) {
        // Barras longas são quebradas em pedaços para ordenar direito com o corpo.
        val len = (r.b - r.a).len()
        val n = (len / 0.25f).toInt().coerceIn(1, 12)
        for (i in 0 until n) {
            val p0 = lerp(r.a, r.b, i.toFloat() / n)
            val p1 = lerp(r.a, r.b, (i + 1).toFloat() / n)
            val (x0, y0, k0) = proj(p0); val (x1, y1, k1) = proj(p1)
            val w = 2 * r.radius * (k0 + k1) / 2
            items(cam.depth((p0 + p1) * 0.5f), LineOp(x0, y0, x1, y1, w.coerceAtLeast(1.5f), shade(r.color, 0.85f), sheen = shade(r.color, 1.35f)))
        }
    }

    // ------------------------------------------------------------ Cor

    fun shade(argb: Int, f: Float): Int {
        val a = argb ushr 24 and 0xFF
        fun ch(sh: Int): Int {
            val c = (argb shr sh) and 0xFF
            val v = if (f <= 1f) c * f else c + (255 - c) * (f - 1f) * 0.6f
            return v.toInt().coerceIn(0, 255)
        }
        return (a shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Pontos do contorno de uma elipse (para recorte e contorno). */
    fun ovalPoints(o: OvalOp, n: Int = 28): Pair<FloatArray, FloatArray> {
        val xs = FloatArray(n); val ys = FloatArray(n)
        val ca = cos(rad(o.angleDeg)); val sa = sin(rad(o.angleDeg))
        for (i in 0 until n) {
            val t = 2 * Math.PI.toFloat() * i / n
            val ex = cos(t) * o.rx; val ey = sin(t) * o.ry
            xs[i] = o.cx + ex * ca - ey * sa
            ys[i] = o.cy + ex * sa + ey * ca
        }
        return xs to ys
    }
}
