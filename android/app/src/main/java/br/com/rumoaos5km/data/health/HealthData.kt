package br.com.rumoaos5km.data.health

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class WeightPoint(val date: LocalDate, val kg: Double)

/** Contas puras sobre os dados, sem Android, para poder testar. */
object HealthMath {
    /** Uma pesagem por dia (a última de cada dia), em ordem de data. */
    fun dailyWeights(readings: List<Pair<Instant, Double>>, zone: ZoneId): List<WeightPoint> =
        readings.sortedBy { it.first }
            .groupBy { it.first.atZone(zone).toLocalDate() }
            .map { (date, list) -> WeightPoint(date, list.last().second) }
            .sortedBy { it.date }

    /** Variação entre a primeira e a última pesagem da lista (kg), ou null com menos de 2 pontos. */
    fun weightDelta(points: List<WeightPoint>): Double? =
        if (points.size < 2) null else points.last().kg - points.first().kg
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

object Format {
    private val br = java.util.Locale.forLanguageTag("pt-BR")

    /** 8432 → "8.432" */
    fun int(n: Long): String = String.format(br, "%,d", n)

    /** 82.35 → "82,4" */
    fun oneDecimal(x: Double): String = String.format(br, "%.1f", x)

    /** +0.42 → "+0,4"; -1.26 → "−1,3" */
    fun signedOneDecimal(x: Double): String {
        val v = oneDecimal(kotlin.math.abs(x))
        return when {
            v == "0,0" -> "0,0"
            x > 0 -> "+$v"
            else -> "−$v"
        }
    }
}
