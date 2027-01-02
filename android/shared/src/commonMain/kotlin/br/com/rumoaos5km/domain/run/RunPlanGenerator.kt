package br.com.rumoaos5km.domain.run

import br.com.rumoaos5km.kmp.format
import br.com.rumoaos5km.kmp.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Monta o plano de corrida, sem IA e sem Android (testável):
 * - longão sobe até ~10% por semana, com uma semana leve (-25%) a cada 4;
 * - polimento nas últimas 1–3 semanas, conforme a distância;
 * - longão máximo coerente com o alvo (5 km → 6; 10 → 12; 21 → 19; 42 → 32);
 * - ~75–80% do volume leve: 1 treino de qualidade com 3 dias, 2 com 4 ou mais;
 * - quem corre menos de 3 km começa alternando caminhada e trote.
 */
object RunPlanGenerator {
    const val GROWTH = 0.10
    const val RELIEF_EVERY = 4
    const val RELIEF_FACTOR = 0.75
    /** Ritmo usado só para estimar tempo quando a pessoa não informa (7:00/km). */
    const val DEFAULT_PACE = 420
    private const val BEGINNER_KM = 3.0
    private const val START_MIN = 2.0
    /** Longão de partida depois da fase de caminhada e trote (~30 min seguidos). */
    private const val AFTER_WALK_RUN = 4.0
    /** Fase de caminhada e trote: minutos de trote, de caminhada e total de cada semana. */
    private val WALK_RUN = listOf(Triple(1, 2, 20), Triple(2, 2, 24), Triple(3, 2, 26), Triple(5, 2, 28), Triple(8, 2, 30), Triple(10, 1, 32))

    /** Semanas de caminhada e trote antes de correr direto (0 para quem já corre 3 km). */
    fun walkRunWeeks(currentKm: Double): Int = when {
        currentKm < 1.0 -> 6
        currentKm < 2.0 -> 4
        currentKm < BEGINNER_KM -> 2
        else -> 0
    }

    fun peakLong(targetKm: Double): Double = when {
        targetKm <= 10.0 -> targetKm * 1.2
        targetKm <= 21.1 -> 12.0 + (targetKm - 10.0) * (7.0 / 11.1)
        targetKm <= 42.2 -> 19.0 + (targetKm - 21.1) * (13.0 / 21.1)
        else -> min(40.0, 32.0 + (targetKm - 42.2) * 0.5)
    }.let { roundDown(it) }

    fun taperWeeks(targetKm: Double): Int = when {
        targetKm <= 10.0 -> 1
        targetKm <= 21.1 -> 2
        else -> 3
    }

    private fun startLong(currentKm: Double, targetKm: Double): Double =
        min(if (currentKm < BEGINNER_KM) AFTER_WALK_RUN else max(currentKm, START_MIN), peakLong(targetKm))

    /** Arredonda para baixo (0,1 km abaixo de 5 km; 0,5 km acima): nunca passa dos 10%. */
    fun roundDown(km: Double): Double = if (km < 5.0) floor(km * 10 + 1e-6) / 10 else floor(km * 2 + 1e-6) / 2

    /** Longões das semanas de construção (sem o polimento). */
    private fun buildLongs(start: Double, peak: Double, n: Int): List<Pair<Double, Boolean>> {
        val out = mutableListOf<Pair<Double, Boolean>>()
        var base = start
        for (i in 0 until n) {
            val relief = (i + 1) % RELIEF_EVERY == 0 && i < n - 1
            if (relief) {
                out += roundDown(max(base * RELIEF_FACTOR, START_MIN)) to true
            } else {
                if (i > 0) base = min(peak, max(base, roundDown(base * (1 + GROWTH))).let { if (it == base && base < peak) min(peak, base + 0.1) else it })
                out += base to false
            }
        }
        return out
    }

    /** Semanas mínimas para chegar ao longão máximo com segurança (mais o polimento). */
    fun minWeeks(currentKm: Double, targetKm: Double): Int {
        val peak = peakLong(targetKm)
        val start = startLong(currentKm, targetKm)
        var n = 1
        while (n < RunPlanRequest.MAX_WEEKS) {
            val longs = buildLongs(start, peak, n)
            if (longs.last().first >= peak - 0.5) break
            n++
        }
        return (walkRunWeeks(currentKm) + n + taperWeeks(targetKm)).coerceIn(RunPlanRequest.MIN_WEEKS, RunPlanRequest.MAX_WEEKS)
    }

    fun generate(request: RunPlanRequest, id: String = "plano"): RunPlan {
        val r = request.copy(
            weeks = request.weeks.coerceIn(RunPlanRequest.MIN_WEEKS, RunPlanRequest.MAX_WEEKS),
            weekdays = request.weekdays.filter { it in 1..7 }.toSet().let {
                if (it.size in RunPlanRequest.MIN_DAYS..RunPlanRequest.MAX_DAYS) it else RunPlanRequest.defaultWeekdays(it.size)
            },
            currentKm = request.currentKm.coerceIn(0.0, 60.0),
            targetKm = request.targetKm.coerceIn(1.0, 100.0),
        )
        val peak = peakLong(r.targetKm)
        val taper = taperWeeks(r.targetKm)
        // Prazo curto encurta primeiro a fase de caminhada e trote (mínimo 1 semana), depois a construção.
        val walkN = min(walkRunWeeks(r.currentKm), max(if (r.currentKm < BEGINNER_KM) 1 else 0, r.weeks - taper - 2))
        val buildN = max(1, r.weeks - taper - walkN)
        val longs = buildLongs(startLong(r.currentKm, r.targetKm), peak, buildN)
        val reached = longs.maxOf { it.first }
        val minW = minWeeks(r.currentKm, r.targetKm)
        val pace = r.easyPaceSec ?: DEFAULT_PACE
        val beginner = r.currentKm < BEGINNER_KM

        val warnings = mutableListOf<String>()
        if (r.weeks < minW) {
            warnings += "Prazo curto: partindo de ${km(r.currentKm)}, o seguro para ${km(r.targetKm)} são $minW semanas. " +
                "Com ${r.weeks}, o longão chega a ${km(reached)} (o ideal seria ${km(peak)})."
        }
        if (r.currentKm >= r.targetKm) warnings += "Você já corre a distância-alvo. O plano foca em correr com mais folga e ritmo."
        if (beginner) warnings += "Começo com caminhada e trote: o corpo se adapta ao impacto antes de correr direto."

        val days = r.weekdays.sorted()
        val longDay = days.last()
        val others = days - longDay
        // Com 5 ou 6 dias, o primeiro dia da semana é um trote regenerativo (dia seguinte ao longão).
        val recoveryDay = if (r.days >= 5) others.first() else null
        val free = others - setOfNotNull(recoveryDay)
        val qualityCount = if (r.days >= 4) 2 else 1
        // Qualidade longe do longão e sem dias seguidos quando dá.
        val notEve = if (free.size >= 3) free.filter { it != longDay - 1 } else free
        val qualityDays = when (qualityCount) {
            1 -> listOf(free[free.size / 2])
            else -> listOf(notEve.first(), notEve.last())
        }.distinct()
        val stridesDay = (free - qualityDays.toSet()).firstOrNull()
        val rotation = if (r.targetKm <= 10.0) {
            listOf(RunType.FARTLEK, RunType.TIROS_400, RunType.PROGRESSIVO, RunType.SUBIDAS, RunType.LIMIAR)
        } else {
            listOf(RunType.FARTLEK, RunType.LIMIAR, RunType.TIROS_1000, RunType.PROGRESSIVO, RunType.SUBIDAS, RunType.TIROS_400)
        }

        val weeks = mutableListOf<RunWeek>()
        var qIndex = 0
        fun weekOf(index: Int, kind: WeekKind, long: Double, walkRun: Boolean, qualities: Int, race: Boolean, walkStage: Int = 0): RunWeek {
            val sessions = mutableListOf<RunSession>()
            val easyKm = roundDown(max(long * 0.5, 2.0)).coerceAtMost(12.0)
            var qLeft = qualities
            for (d in days) {
                sessions += when {
                    d == longDay && race -> raceSession(index, d, r.targetKm, pace, r.easyPaceSec != null)
                    walkRun -> walkRunSession(index, d, walkStage, pace)
                    d == longDay -> longSession(index, d, long, pace, r.easyPaceSec != null)
                    race && d == days[days.size - 2] -> shakeout(index, d, pace)
                    d in qualityDays && qLeft > 0 -> {
                        qLeft--
                        val t = rotation[qIndex++ % rotation.size]
                        qualitySession(index, d, t, long, pace, r.easyPaceSec != null, light = kind != WeekKind.BASE)
                    }
                    d == recoveryDay -> recoverySession(index, d, easyKm * 0.8, pace)
                    else -> easySession(index, d, easyKm, pace, strides = d == stridesDay && !race)
                }
            }
            return RunWeek(index, kind, sessions)
        }

        for (i in 0 until walkN) {
            weeks += weekOf(i + 1, WeekKind.BASE, 0.0, walkRun = true, qualities = 0, race = false, walkStage = WALK_RUN.size - walkN + i)
        }
        longs.forEach { (long, relief) ->
            weeks += weekOf(weeks.size + 1, if (relief) WeekKind.ALIVIO else WeekKind.BASE, long, false, if (relief) 1 else qualityCount, race = false)
        }
        val taperFactors = when (taper) {
            1 -> listOf<Double>()
            2 -> listOf(0.7)
            else -> listOf(0.75, 0.55)
        }
        val taperFrom = max(reached, START_MIN)
        taperFactors.forEach { f ->
            weeks += weekOf(weeks.size + 1, WeekKind.POLIMENTO, roundDown(max(taperFrom * f, START_MIN)), false, 1, race = false)
        }
        weeks += weekOf(weeks.size + 1, WeekKind.PROVA, roundDown(max(taperFrom * 0.5, START_MIN)), false, 1, race = true)

        return RunPlan(id = id, request = r, weeks = weeks, minWeeks = minW, peakLongKm = reached, warnings = warnings)
    }

    // ------------------------------------------------------------------ Sessões

    private fun minutes(km: Double, pace: Int) = max(10, (km * pace / 60.0).roundToInt())

    private fun paceText(sec: Int): String = String.format(Locale.ROOT, "%d:%02d/km", sec / 60, sec % 60)

    private fun easyFeel(hasPace: Boolean, pace: Int) =
        if (hasPace) "ritmo de conversa (cerca de ${paceText(pace)})" else "ritmo de conversa (dá para falar frases inteiras, esforço 4 de 10)"

    private fun walkRunSession(week: Int, day: Int, stage: Int, pace: Int): RunSession {
        val (run, walk, total) = WALK_RUN[stage.coerceIn(0, WALK_RUN.size - 1)]
        // Distância só para a soma da semana: trote no ritmo leve, caminhada a ~10 min/km.
        val cycles = total.toDouble() / (run + walk)
        val km = roundDown(cycles * (run * 60.0 / (pace + 30) + walk / 10.0))
        return RunSession(
            week, day, RunType.CAMINHADA_TROTE, km, total, 0.0,
            "Caminhada e trote · $total min",
            "Aquecimento: 5 min de caminhada rápida.\n" +
                "Principal: alterne $run min de trote leve e $walk min de caminhada até completar $total min. " +
                "O trote é tão leve que dá para conversar.\nDesaquecimento: 5 min caminhando e alongamento leve de panturrilha e coxa.",
        )
    }

    private fun easySession(week: Int, day: Int, km: Double, pace: Int, strides: Boolean): RunSession {
        val extra = if (strides) "\nNo fim: 4 a 6 acelerações de 15–20 s, soltas e rápidas, voltando caminhando." else ""
        return RunSession(
            week, day, RunType.LEVE, km, minutes(km, pace), 0.0,
            "Rodagem leve · ${km(km)}" + if (strides) " + acelerações" else "",
            "Aquecimento: 5 min de caminhada rápida ou trote bem lento.\n" +
                "Principal: ${km(km)} em ${easyFeel(pace != DEFAULT_PACE, pace)}.$extra\nDesaquecimento: 5 min caminhando.",
            reps = if (strides) 6 else null, repSeconds = if (strides) 20 else null, recoverySec = if (strides) 60 else null,
        )
    }

    private fun recoverySession(week: Int, day: Int, km0: Double, pace: Int): RunSession {
        val km = roundDown(max(km0, 2.0))
        return RunSession(
            week, day, RunType.REGENERATIVO, km, minutes(km, pace + 30), 0.0,
            "Trote regenerativo · ${km(km)}",
            "Principal: ${km(km)} bem devagar, mais lento que a rodagem (esforço 3 de 10). Serve para soltar as pernas depois do longão.\n" +
                "Se estiver muito cansado ou com dor, troque por caminhada ou descanso.",
        )
    }

    private fun longSession(week: Int, day: Int, km: Double, pace: Int, hasPace: Boolean): RunSession = RunSession(
        week, day, RunType.LONGAO, km, minutes(km, pace + 15), 0.0,
        "Longão · ${km(km)}",
        "Aquecimento: 5 min de caminhada e 5 min de trote bem lento.\n" +
            "Principal: ${km(km)} sem pressa, ${if (hasPace) "cerca de ${paceText(pace + 15)} ou mais lento" else "ritmo em que dá para conversar"}. " +
            "Leve água se passar de 60 min.\nDesaquecimento: 5 min caminhando.",
    )

    private fun qualitySession(week: Int, day: Int, t: RunType, long: Double, pace: Int, hasPace: Boolean, light: Boolean): RunSession {
        val warm = "Aquecimento: 10 min de trote leve + 4 acelerações curtas."
        val cool = "Desaquecimento: 10 min de trote leve e caminhada."
        val scale = if (light) 0.7 else 1.0
        fun p(delta: Int) = if (hasPace) " (cerca de ${paceText(max(150, pace - delta))})" else ""
        return when (t) {
            RunType.TIROS_400 -> {
                val reps = ((4 + long / 2) * scale).roundToInt().coerceIn(4, 12)
                val hard = reps * 0.4
                RunSession(week, day, t, roundDown(hard + 3.0), minutes(hard + 3.0, pace), hard, "Tiros de 400 m · $reps×",
                    "$warm\nPrincipal: $reps × 400 m forte" + p(90) + ", esforço 8 de 10, com 90 s de trote ou caminhada entre eles.\n$cool",
                    reps = reps, repMeters = 400, recoverySec = 90)
            }
            RunType.TIROS_1000 -> {
                val reps = ((2 + long / 5) * scale).roundToInt().coerceIn(2, 6)
                val hard = reps * 1.0
                RunSession(week, day, t, roundDown(hard + 3.5), minutes(hard + 3.5, pace), hard, "Tiros de 1 km · $reps×",
                    "$warm\nPrincipal: $reps × 1 km em ritmo forte e constante" + p(70) + ", esforço 7–8 de 10, com 2 min de trote entre eles.\n$cool",
                    reps = reps, repMeters = 1000, recoverySec = 120)
            }
            RunType.LIMIAR -> {
                val mins = ((10 + long * 1.2) * scale).roundToInt().coerceIn(10, 35)
                val hard = mins * 60.0 / max(150, pace - 50)
                RunSession(week, day, t, roundDown(hard + 3.0), mins + 20, hard, "Ritmo de limiar · $mins min",
                    "$warm\nPrincipal: $mins min em ritmo \"confortavelmente difícil\"" + p(50) + ": dá para falar só palavras soltas, esforço 7 de 10.\n$cool")
            }
            RunType.FARTLEK -> {
                val reps = ((5 + long / 3) * scale).roundToInt().coerceIn(5, 12)
                val hard = reps * 60.0 / max(150, pace - 60)
                RunSession(week, day, t, roundDown(hard + 3.5), reps * 2 + 20, hard, "Fartlek · $reps× 1 min",
                    "$warm\nPrincipal: $reps vezes 1 min rápido (esforço 7–8 de 10) + 1 min de trote leve, sem parar.\n$cool",
                    reps = reps, repSeconds = 60, recoverySec = 60)
            }
            RunType.SUBIDAS -> {
                val reps = ((5 + long / 3) * scale).roundToInt().coerceIn(5, 10)
                val hard = reps * 0.2
                RunSession(week, day, t, roundDown(hard + 3.5), reps * 2 + 20, hard, "Subidas · $reps× 45 s",
                    "$warm\nPrincipal: ache uma subida moderada. Suba $reps vezes por 45 s forte (esforço 8 de 10), tronco alto e braços ativos; desça caminhando ou trotando.\n$cool",
                    reps = reps, repSeconds = 45, recoverySec = 90)
            }
            else -> { // PROGRESSIVO
                val km = roundDown(max(long * 0.6, 3.0) * scale).coerceAtLeast(3.0)
                val hard = km / 3
                RunSession(week, day, RunType.PROGRESSIVO, km, minutes(km, pace), hard, "Progressivo · ${km(km)}",
                    "Aquecimento: os primeiros minutos já são o aquecimento, bem leves.\n" +
                        "Principal: ${km(km)} dividido em 3 partes: leve, moderado e o último terço forte" + p(40) + " (esforço 7 de 10).\nDesaquecimento: 5 min caminhando.")
            }
        }
    }

    private fun shakeout(week: Int, day: Int, pace: Int) = RunSession(
        week, day, RunType.REGENERATIVO, 2.0, minutes(2.0, pace + 20), 0.0,
        "Véspera · trote de 15 min",
        "Principal: 15 min de trote bem leve com 3 acelerações curtas no fim. Só para soltar. Durma bem e prepare roupa e tênis.",
    )

    private fun raceSession(week: Int, day: Int, target: Double, pace: Int, hasPace: Boolean) = RunSession(
        week, day, RunType.PROVA, target, minutes(target, pace), 0.0,
        "Dia da prova · ${km(target)}",
        "Aquecimento: 10 min de trote leve e 3 acelerações.\n" +
            "Principal: ${km(target)}. Comece mais devagar do que tem vontade" +
            (if (hasPace) " (cerca de ${paceText(pace)})" else "") + " e só aperte na segunda metade se estiver bem.\nDepois: caminhe 10 min e hidrate-se.",
    )

    fun km(v: Double): String {
        val r = (v * 10).roundToInt() / 10.0
        return (if (r == floor(r)) r.toInt().toString() else String.format(Locale.ROOT, "%.1f", r).replace('.', ',')) + " km"
    }
}
