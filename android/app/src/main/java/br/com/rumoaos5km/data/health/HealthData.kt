package br.com.rumoaos5km.data.health

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** O que o Galaxy Ring mandou hoje (Samsung Health → Health Connect). `null` = sem dado. */
data class RingToday(
    val steps: Long? = null,
    /** Calorias gastas em atividade (kcal). */
    val activeKcal: Double? = null,
    /** Calorias totais do dia, incluindo metabolismo basal (kcal). */
    val totalKcal: Double? = null,
    val restingHeartRate: Long? = null,
    val heartRateMin: Long? = null,
    val heartRateMax: Long? = null,
    /** Última saturação de oxigênio medida (%). */
    val spo2: Double? = null,
    /** Última variabilidade da frequência cardíaca (RMSSD, ms). */
    val hrvMs: Double? = null,
)

/** Fases do sono, na mesma divisão que o Samsung Health mostra. */
enum class SleepStage { Acordado, Leve, Profundo, Rem, Dormindo, Desconhecido }

data class SleepSegment(val start: Instant, val end: Instant, val stage: SleepStage) {
    val minutes: Long get() = Duration.between(start, end).toMinutes()
}

data class SleepNight(
    val start: Instant,
    val end: Instant,
    /** Minutos dormindo de fato (sem os períodos acordado). */
    val asleepMinutes: Long,
    val awakeMinutes: Long,
    val lightMinutes: Long,
    val deepMinutes: Long,
    val remMinutes: Long,
    /** Fases ao longo da noite, para o hipnograma. Vazio se a fonte não mandou fases. */
    val segments: List<SleepSegment> = emptyList(),
) {
    val inBedMinutes: Long get() = Duration.between(start, end).toMinutes()
}

data class HrSample(val time: Instant, val bpm: Long)

/** Um valor por dia, para os gráficos da semana. */
data class DayValue(val date: LocalDate, val value: Double)

/** Uma pesagem com a composição corporal, quando a fonte tiver. */
data class BodyReading(
    val time: Instant,
    val kg: Double,
    val bodyFatPct: Double? = null,
    /** Massa magra (tudo que não é gordura), kg. */
    val leanKg: Double? = null,
    val waterKg: Double? = null,
    val boneKg: Double? = null,
    val bmrKcal: Double? = null,
    /** De onde veio: "Samsung Health", "Balança (Bluetooth)"... */
    val source: String? = null,
)

data class WeightPoint(val date: LocalDate, val kg: Double)

data class HealthSummary(
    val ring: RingToday = RingToday(),
    val sleep: SleepNight? = null,
    val body: BodyReading? = null,
    /** Um ponto por dia, últimos 30 dias, do mais antigo ao mais novo. */
    val weightHistory: List<WeightPoint> = emptyList(),
    val ringSources: Set<String> = emptySet(),
    /** Batimentos de hoje (do início do dia até agora), em ordem. */
    val hrToday: List<HrSample> = emptyList(),
    /** Batimentos durante a noite passada, para achar a FC de repouso quando a fonte não manda. */
    val hrNight: List<HrSample> = emptyList(),
    val steps7: List<DayValue> = emptyList(),
    val hrv7: List<DayValue> = emptyList(),
    /** FC de repouso por dia (ou a mínima do dia, se a fonte não manda repouso). */
    val rhr7: List<DayValue> = emptyList(),
    val respiratoryRate: Double? = null,
    val fetchedAt: Instant = Instant.now(),
)

/** O que cada tipo de dado tem no Health Connect nas últimas 48 h (tela de diagnóstico). */
data class DiagnosticRow(
    val label: String,
    val records: Int,
    val latest: Instant?,
    val sources: Set<String>,
    val error: String? = null,
)

enum class HealthStatus {
    /** Health Connect não existe neste aparelho. */
    Indisponivel,
    /** Health Connect precisa ser instalado ou atualizado pela Play Store. */
    PrecisaInstalar,
    /** Instalado, mas o app ainda não tem permissão de leitura. */
    SemPermissao,
    Conectado,
}

/** Fonte dos dados de saúde. */
interface HealthRepository {
    suspend fun status(): HealthStatus
    suspend fun readSummary(): HealthSummary
    suspend fun diagnostics(): List<DiagnosticRow> = emptyList()
}

/** Fonte vazia, usada nas prévias e nos testes. */
class NotConnectedHealthRepository : HealthRepository {
    override suspend fun status() = HealthStatus.SemPermissao
    override suspend fun readSummary() = HealthSummary()
}

/** Contas puras sobre os dados, sem Android, para poder testar. */
object HealthMath {
    /** Junta as fases de uma sessão de sono. Sem fases, conta a sessão inteira como sono. */
    fun summarizeSleep(start: Instant, end: Instant, segments: List<SleepSegment>): SleepNight {
        if (segments.isEmpty()) {
            val total = Duration.between(start, end).toMinutes()
            return SleepNight(start, end, total, 0, 0, 0, 0, emptyList())
        }
        fun sum(vararg stages: SleepStage) = segments.filter { it.stage in stages }.sumOf { it.minutes }
        val awake = sum(SleepStage.Acordado)
        val light = sum(SleepStage.Leve)
        val deep = sum(SleepStage.Profundo)
        val rem = sum(SleepStage.Rem)
        val asleep = segments.filter { it.stage != SleepStage.Acordado }.sumOf { it.minutes }
        return SleepNight(start, end, asleep, awake, light, deep, rem, segments.sortedBy { it.start })
    }

    /** Uma pesagem por dia (a última de cada dia), em ordem de data. */
    fun dailyWeights(readings: List<Pair<Instant, Double>>, zone: ZoneId): List<WeightPoint> =
        readings.sortedBy { it.first }
            .groupBy { it.first.atZone(zone).toLocalDate() }
            .map { (date, list) -> WeightPoint(date, list.last().second) }
            .sortedBy { it.date }

    /** Variação entre a primeira e a última pesagem da lista (kg), ou null com menos de 2 pontos. */
    fun weightDelta(points: List<WeightPoint>): Double? =
        if (points.size < 2) null else points.last().kg - points.first().kg

    /** Início da janela da "noite passada": 18 h do dia anterior. */
    fun lastNightWindowStart(today: LocalDate, zone: ZoneId): Instant =
        today.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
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

    /** 450 → "7 h 30"; 420 → "7 h"; 45 → "45 min". */
    fun sleep(minutes: Long): String {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h == 0L -> "$m min"
            m == 0L -> "$h h"
            else -> "$h h ${m.toString().padStart(2, '0')}"
        }
    }

    /** Nome legível de quem gravou o dado no Health Connect. */
    fun sourceName(packageName: String): String = when (packageName) {
        "com.sec.android.app.shealth" -> "Samsung Health"
        "com.xiaomi.hm.health" -> "Zepp Life"
        "com.huami.watch.hmwatchmanager" -> "Zepp"
        "com.mi.health" -> "Mi Fitness"
        "com.google.android.apps.fitness" -> "Google Fit"
        "br.com.rumoaos5km" -> "Balança (Bluetooth)"
        else -> packageName
    }
}
