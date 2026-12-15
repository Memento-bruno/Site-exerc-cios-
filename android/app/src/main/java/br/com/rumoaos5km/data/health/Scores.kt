package br.com.rumoaos5km.data.health

import kotlin.math.roundToInt

/**
 * Notas calculadas pelo próprio app (a Samsung não libera as dela pelo Health Connect).
 * Todas vão de 0 a 100 e as regras estão aqui, à vista, para poder ajustar.
 */
object Scores {
    data class Band(val label: String, val level: Int)

    /**
     * Nota do sono: duração (até 50), sono profundo (até 15), REM (até 15) e eficiência (até 20).
     * Ideal: 7 h 30 a 9 h dormindo, ≥ 15% profundo, ≥ 20% REM, ≥ 90% do tempo na cama dormindo.
     */
    fun sleep(n: SleepNight): Int {
        val h = n.asleepMinutes / 60.0
        val duration = when {
            h >= 7.5 && h <= 9.0 -> 50.0
            h < 7.5 -> 50.0 * (h / 7.5).coerceIn(0.0, 1.0).let { it * it }
            else -> 50.0 - (h - 9.0) * 10
        }.coerceIn(0.0, 50.0)
        val hasStages = n.deepMinutes + n.remMinutes + n.lightMinutes > 0
        val asleep = n.asleepMinutes.coerceAtLeast(1).toDouble()
        val deep = if (hasStages) 15.0 * (n.deepMinutes / asleep / 0.15).coerceIn(0.0, 1.0) else 10.0
        val rem = if (hasStages) 15.0 * (n.remMinutes / asleep / 0.20).coerceIn(0.0, 1.0) else 10.0
        val inBed = (n.asleepMinutes + n.awakeMinutes).coerceAtLeast(1).toDouble()
        val efficiency = 20.0 * ((n.asleepMinutes / inBed - 0.75) / 0.15).coerceIn(0.0, 1.0)
        return (duration + deep + rem + efficiency).roundToInt().coerceIn(0, 100)
    }

    fun sleepBand(score: Int) = when {
        score >= 85 -> Band("Excelente", 3)
        score >= 70 -> Band("Bom", 2)
        score >= 50 -> Band("Regular", 1)
        else -> Band("Ruim", 0)
    }

    /** Média dos dias anteriores a hoje (linha de base pessoal), ou null com menos de 3 dias. */
    fun baseline(history: List<DayValue>): Double? {
        val past = history.dropLast(1).map { it.value }
        return if (past.size < 3) null else past.average()
    }

    /**
     * Estresse pela VFC (RMSSD): VFC abaixo da sua média = mais estresse.
     * Sem histórico, usa faixas gerais (20 ms ≈ alto, 80 ms ≈ baixo).
     */
    fun stress(hrvMs: Double?, hrvBaseline: Double?, hrNow: Long?, rhr: Double?): Int? {
        val fromHrv = hrvMs?.let { v ->
            if (hrvBaseline != null && hrvBaseline > 0) 50 + (1 - v / hrvBaseline) * 100
            else 100 - (v - 20) / 60 * 80 - 10
        }
        val fromHr = if (hrNow != null && rhr != null && rhr > 0) ((hrNow - rhr) / (rhr * 0.6)) * 100 else null
        val v = when {
            fromHrv != null && fromHr != null -> fromHrv * 0.7 + fromHr * 0.3
            fromHrv != null -> fromHrv
            fromHr != null -> fromHr
            else -> return null
        }
        return v.roundToInt().coerceIn(0, 100)
    }

    fun stressBand(score: Int) = when {
        score <= 25 -> Band("Relaxado", 3)
        score <= 50 -> Band("Normal", 2)
        score <= 75 -> Band("Moderado", 1)
        else -> Band("Alto", 0)
    }

    /** Prontidão: média do sono, da VFC e da FC de repouso comparadas à sua linha de base. */
    fun readiness(sleepScore: Int?, hrvMs: Double?, hrvBaseline: Double?, rhr: Double?, rhrBaseline: Double?): Int? {
        val parts = mutableListOf<Double>()
        sleepScore?.let { parts += it.toDouble() }
        if (hrvMs != null && hrvBaseline != null && hrvBaseline > 0) {
            parts += (70 + (hrvMs / hrvBaseline - 1) * 150).coerceIn(0.0, 100.0)
        }
        if (rhr != null && rhrBaseline != null && rhrBaseline > 0) {
            parts += (70 - (rhr / rhrBaseline - 1) * 300).coerceIn(0.0, 100.0)
        }
        return if (parts.isEmpty()) null else parts.average().roundToInt().coerceIn(0, 100)
    }

    fun readinessBand(score: Int) = when {
        score >= 80 -> Band("Pronto para treinar forte", 3)
        score >= 60 -> Band("Bom para treinar", 2)
        score >= 40 -> Band("Treino leve", 1)
        else -> Band("Dia de recuperar", 0)
    }

    /**
     * FC de repouso quando a fonte não manda: a menor média de 5 leituras seguidas durante a noite;
     * sem dados da noite, o 10º percentil do dia.
     */
    fun restingFromSamples(night: List<HrSample>, day: List<HrSample>): Double? {
        if (night.size >= 5) {
            return night.map { it.bpm.toDouble() }.windowed(5).minOf { it.average() }
        }
        if (day.size >= 10) {
            val sorted = day.map { it.bpm }.sorted()
            return sorted[sorted.size / 10].toDouble()
        }
        return null
    }

    /** Zonas de FC pela FC máxima estimada (220 − idade). */
    fun zone(bpm: Long, age: Int?): Int {
        val max = 220 - (age ?: 35)
        val pct = bpm.toDouble() / max
        return when {
            pct < 0.5 -> 0
            pct < 0.6 -> 1
            pct < 0.7 -> 2
            pct < 0.8 -> 3
            pct < 0.9 -> 4
            else -> 5
        }
    }
}

/** Faixas de composição corporal para mostrar onde o valor cai (baixo, saudável, alto...). */
object BodyRanges {
    data class Range(val from: Double, val to: Double, val label: String, val level: Int)

    fun bmi() = listOf(
        Range(14.0, 18.5, "Baixo", 1), Range(18.5, 25.0, "Saudável", 3),
        Range(25.0, 30.0, "Sobrepeso", 1), Range(30.0, 40.0, "Obesidade", 0),
    )

    fun fat(male: Boolean, age: Int): List<Range> = when {
        male && age < 40 -> listOf(Range(3.0, 8.0, "Baixo", 1), Range(8.0, 20.0, "Saudável", 3), Range(20.0, 25.0, "Alto", 1), Range(25.0, 40.0, "Muito alto", 0))
        male && age < 60 -> listOf(Range(3.0, 11.0, "Baixo", 1), Range(11.0, 22.0, "Saudável", 3), Range(22.0, 28.0, "Alto", 1), Range(28.0, 40.0, "Muito alto", 0))
        male -> listOf(Range(3.0, 13.0, "Baixo", 1), Range(13.0, 25.0, "Saudável", 3), Range(25.0, 30.0, "Alto", 1), Range(30.0, 40.0, "Muito alto", 0))
        age < 40 -> listOf(Range(10.0, 21.0, "Baixo", 1), Range(21.0, 33.0, "Saudável", 3), Range(33.0, 39.0, "Alto", 1), Range(39.0, 50.0, "Muito alto", 0))
        age < 60 -> listOf(Range(10.0, 23.0, "Baixo", 1), Range(23.0, 34.0, "Saudável", 3), Range(34.0, 40.0, "Alto", 1), Range(40.0, 50.0, "Muito alto", 0))
        else -> listOf(Range(10.0, 24.0, "Baixo", 1), Range(24.0, 36.0, "Saudável", 3), Range(36.0, 42.0, "Alto", 1), Range(42.0, 50.0, "Muito alto", 0))
    }

    fun visceral() = listOf(Range(1.0, 10.0, "Normal", 3), Range(10.0, 15.0, "Alto", 1), Range(15.0, 25.0, "Muito alto", 0))

    fun water(male: Boolean) = if (male) {
        listOf(Range(40.0, 50.0, "Baixo", 1), Range(50.0, 65.0, "Saudável", 3), Range(65.0, 75.0, "Alto", 2))
    } else {
        listOf(Range(35.0, 45.0, "Baixo", 1), Range(45.0, 60.0, "Saudável", 3), Range(60.0, 70.0, "Alto", 2))
    }

    fun of(value: Double, ranges: List<Range>): Range =
        ranges.firstOrNull { value >= it.from && value < it.to } ?: if (value < ranges.first().from) ranges.first() else ranges.last()
}
