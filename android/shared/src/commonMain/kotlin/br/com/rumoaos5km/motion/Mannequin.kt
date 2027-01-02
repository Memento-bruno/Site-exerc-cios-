package br.com.rumoaos5km.motion

import br.com.rumoaos5km.data.catalog.Muscle

/** Parte do corpo desenhada (elipsoide) com o referencial usado para prender os músculos. */
class Part(val name: String, val side: Side?, val shape: Ellipsoid)

/** Gera as formas do boneco a partir do esqueleto. */
object Mannequin {
    fun parts(s: Skeleton): List<Part> {
        val out = ArrayList<Part>(32)
        val c = Palette.BODY
        // Tronco
        out += Part("pelvis", null, Ellipsoid(s.pelvis + s.pelvisRot.apply(v(0, 0.045, -0.01)), s.pelvisRot, v(0.165, 0.115, 0.115), c))
        out += Part("abdomen", null, Ellipsoid(s.waist + s.lumbarRot.apply(v(0, 0.07, 0.005)), s.lumbarRot, v(0.138, 0.135, 0.1), c))
        out += Part("chest", null, Ellipsoid(s.neck + s.chestRot.apply(v(0, -0.16, -0.005)), s.chestRot, v(0.17, 0.165, 0.118), c))
        // Pescoço e cabeça
        out += Part("neck", null, capsule(s.neck, s.neck + s.neckRot.apply(v(0, 0.1, 0.01)), 0.052f, c, s.neckRot.apply(V3.FWD), extra = 0.03f))
        out += Part("head", null, Ellipsoid(s.head, s.neckRot, v(0.088, 0.113, 0.1), c))

        for (side in Side.entries) {
            val a = s.arm(side)
            out += Part("upperArm", side, capsule(a.root, a.mid, 0.055f, c, a.front, extra = 0.025f))
            out += Part("forearm", side, capsule(a.mid, a.end, 0.045f, c, a.front, rz = 0.041f, extra = 0.02f))
            out += Part("hand", side, Ellipsoid(a.end + a.endDir * 0.045f, Rot.fromUpFwd(a.endDir, a.front), v(0.04, 0.055, 0.022), c))
            // Ombro (cabeça do deltoide): segue o braço, um pouco alongado ao longo dele.
            val ua = (a.mid - a.root).norm()
            out += Part("shoulder", side, Ellipsoid(a.root + ua * 0.03f, Rot.fromUpFwd(ua, a.front), v(0.066, 0.085, 0.066), c))
            out += Part("elbow", side, sphere(a.mid, 0.043f, c))

            val l = s.leg(side)
            out += Part("thigh", side, capsule(l.root, l.mid, 0.082f, c, l.front, rz = 0.085f, extra = 0.03f))
            out += Part("shin", side, capsule(l.mid, l.end, 0.058f, c, l.front, extra = 0.02f))
            out += Part("knee", side, sphere(l.mid, 0.058f, c))
            val footUp = (-(l.end - l.mid)).norm()
            val heel = l.end - l.endDir * 0.06f
            val footC = (heel + l.tip) * 0.5f - footUp * 0.045f
            out += Part("foot", side, Ellipsoid(footC, Rot.fromUpFwd(l.endDir, footUp), v(0.048, Body.FOOT / 2, 0.04), c))
            out += Part("ankle", side, sphere(l.end, 0.045f, c))
        }
        return out
    }
}

/**
 * Onde cada músculo aparece no boneco: mancha elíptica "pintada" na superfície de uma parte.
 * pos/normal/radii no referencial da parte, em frações dos raios dela:
 * x = para fora (lateral), y = ao longo do osso (negativo = perto do tronco) ou para cima no tronco, z = frente.
 */
class Patch(val part: String, val pos: V3, val normal: V3, val radii: V3, val bilateral: Boolean = true)

object MusclePatches {
    private fun p(part: String, pos: V3, normal: V3, radii: V3, bilateral: Boolean = true) = Patch(part, pos, normal, radii, bilateral)

    val map: Map<Muscle, List<Patch>> = mapOf(
        Muscle.PEITORAL to listOf(p("chest", v(0.42, 0.1, 0.8), v(0.3, 0.1, 1), v(0.52, 0.42, 0.5))),
        Muscle.PEITORAL_SUPERIOR to listOf(p("chest", v(0.4, 0.42, 0.72), v(0.25, 0.4, 1), v(0.5, 0.24, 0.45))),
        Muscle.SERRATIL to listOf(p("chest", v(0.82, -0.32, 0.35), v(1, -0.1, 0.5), v(0.3, 0.38, 0.45))),
        Muscle.DELTOIDE_ANTERIOR to listOf(p("shoulder", v(0.15, 0.1, 0.62), v(0.2, 0.2, 1), v(0.78, 0.95, 0.6))),
        Muscle.DELTOIDE_LATERAL to listOf(p("shoulder", v(0.68, 0.1, 0.0), v(1, 0.2, 0), v(0.6, 0.95, 0.8))),
        Muscle.DELTOIDE_POSTERIOR to listOf(p("shoulder", v(0.15, 0.1, -0.62), v(0.2, 0.2, -1), v(0.78, 0.95, 0.6))),
        Muscle.MANGUITO_ROTADOR to listOf(p("chest", v(0.55, 0.3, -0.75), v(0.3, 0.2, -1), v(0.32, 0.28, 0.45))),
        Muscle.TRAPEZIO to listOf(
            p("chest", v(0.0, 0.5, -0.7), v(0, 0.6, -1), v(0.62, 0.42, 0.5), bilateral = false),
            p("neck", v(0.45, -0.3, -0.5), v(0.6, 0, -1), v(0.6, 0.6, 0.6)),
        ),
        Muscle.ROMBOIDES to listOf(p("chest", v(0.22, 0.12, -0.88), v(0.1, 0, -1), v(0.22, 0.32, 0.4))),
        Muscle.DORSAL to listOf(
            p("chest", v(0.62, -0.3, -0.62), v(0.6, -0.1, -1), v(0.45, 0.55, 0.5)),
            p("abdomen", v(0.6, 0.5, -0.6), v(0.6, 0, -1), v(0.38, 0.4, 0.5)),
        ),
        Muscle.LOMBAR to listOf(p("abdomen", v(0.3, -0.05, -0.85), v(0.1, 0, -1), v(0.28, 0.62, 0.4))),
        Muscle.BICEPS to listOf(p("upperArm", v(0.0, 0.12, 0.7), v(0, 0, 1), v(0.7, 0.55, 0.5))),
        Muscle.BRAQUIAL to listOf(p("upperArm", v(0.62, 0.45, 0.4), v(1, 0, 0.6), v(0.5, 0.35, 0.5))),
        Muscle.TRICEPS to listOf(p("upperArm", v(0.0, 0.05, -0.7), v(0, 0, -1), v(0.75, 0.65, 0.5))),
        Muscle.ANTEBRACO to listOf(p("forearm", v(0.2, -0.3, 0.45), v(0.4, 0, 1), v(0.85, 0.6, 0.65))),
        Muscle.ABDOMEN to listOf(
            p("abdomen", v(0.0, 0.0, 0.85), v(0, 0, 1), v(0.42, 0.75, 0.4), bilateral = false),
            p("chest", v(0.0, -0.72, 0.75), v(0, -0.2, 1), v(0.32, 0.25, 0.4), bilateral = false),
        ),
        Muscle.OBLIQUOS to listOf(p("abdomen", v(0.75, 0.0, 0.42), v(1, 0, 0.6), v(0.35, 0.7, 0.45))),
        Muscle.TRANSVERSO to listOf(p("abdomen", v(0.0, -0.35, 0.82), v(0, -0.1, 1), v(0.75, 0.42, 0.4), bilateral = false)),
        Muscle.FLEXORES_QUADRIL to listOf(p("thigh", v(0.05, -0.82, 0.62), v(0, 0.1, 1), v(0.55, 0.22, 0.5))),
        Muscle.QUADRICEPS to listOf(p("thigh", v(0.08, 0.02, 0.62), v(0.15, 0, 1), v(0.78, 0.78, 0.55))),
        Muscle.ADUTORES to listOf(p("thigh", v(-0.68, -0.25, 0.15), v(-1, 0, 0.2), v(0.45, 0.6, 0.6))),
        Muscle.ABDUTORES to listOf(p("thigh", v(0.72, -0.55, 0.05), v(1, 0, 0), v(0.45, 0.45, 0.7))),
        Muscle.POSTERIORES to listOf(p("thigh", v(0.0, 0.08, -0.65), v(0, 0, -1), v(0.72, 0.75, 0.55))),
        Muscle.GLUTEO_MAXIMO to listOf(p("pelvis", v(0.48, -0.12, -0.72), v(0.3, -0.1, -1), v(0.48, 0.62, 0.5))),
        Muscle.GLUTEO_MEDIO to listOf(p("pelvis", v(0.8, 0.35, -0.3), v(1, 0.3, -0.5), v(0.3, 0.35, 0.5))),
        Muscle.PANTURRILHA to listOf(p("shin", v(0.0, -0.32, -0.68), v(0, 0, -1), v(0.78, 0.5, 0.55))),
        Muscle.TIBIAL to listOf(p("shin", v(0.35, -0.2, 0.68), v(0.4, 0, 1), v(0.45, 0.55, 0.5))),
        Muscle.PESCOCO to listOf(p("neck", v(0.3, 0.0, 0.5), v(0.5, 0, 1), v(0.7, 0.8, 0.7))),
    )
}
