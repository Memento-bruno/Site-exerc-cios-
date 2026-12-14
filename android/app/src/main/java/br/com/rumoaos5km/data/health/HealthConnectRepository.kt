package br.com.rumoaos5km.data.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.metadata.Device
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Percentage
import androidx.health.connect.client.units.Power
import br.com.rumoaos5km.data.scale.Composition
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.reflect.KClass

/**
 * Lê do Health Connect o que o Samsung Health grava: dados do Galaxy Ring e pesagens.
 * Cada leitura é independente: se uma permissão foi negada, só aquele dado fica vazio.
 */
class HealthConnectRepository(private val context: Context) : HealthRepository {

    companion object {
        const val PROVIDER = "com.google.android.apps.healthdata"

        private val recordTypes: List<KClass<out Record>> = listOf(
            StepsRecord::class,
            TotalCaloriesBurnedRecord::class,
            ActiveCaloriesBurnedRecord::class,
            HeartRateRecord::class,
            RestingHeartRateRecord::class,
            SleepSessionRecord::class,
            OxygenSaturationRecord::class,
            HeartRateVariabilityRmssdRecord::class,
            WeightRecord::class,
            BodyFatRecord::class,
            LeanBodyMassRecord::class,
            BoneMassRecord::class,
            BodyWaterMassRecord::class,
            BasalMetabolicRateRecord::class,
        )

        /** Permissões de leitura pedidas ao usuário (as mesmas declaradas no manifesto). */
        val readPermissions: Set<String> = recordTypes.map { HealthPermission.getReadPermission(it) }.toSet()

        /** Permissões de escrita, para salvar as pesagens lidas da balança pelo Bluetooth. */
        val writePermissions: Set<String> = listOf(
            WeightRecord::class,
            BodyFatRecord::class,
            LeanBodyMassRecord::class,
            BoneMassRecord::class,
            BodyWaterMassRecord::class,
            BasalMetabolicRateRecord::class,
        ).map { HealthPermission.getWritePermission(it) }.toSet()

        fun sdkStatus(context: Context): HealthStatus =
            when (HealthConnectClient.getSdkStatus(context, PROVIDER)) {
                HealthConnectClient.SDK_AVAILABLE -> HealthStatus.SemPermissao
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthStatus.PrecisaInstalar
                else -> HealthStatus.Indisponivel
            }
    }

    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    override suspend fun status(): HealthStatus {
        val sdk = sdkStatus(context)
        if (sdk != HealthStatus.SemPermissao) return sdk
        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        // Basta uma permissão para já mostrar algo; o cartão de conexão some quando há qualquer acesso.
        return if (granted.intersect(readPermissions).isEmpty()) HealthStatus.SemPermissao else HealthStatus.Conectado
    }

    override suspend fun readSummary(): HealthSummary {
        val now = Instant.now()
        val today = LocalDate.now(zone)
        val startOfDay = today.atStartOfDay(zone).toInstant()
        val todayRange = TimeRangeFilter.between(startOfDay, now)
        val monthRange = TimeRangeFilter.between(now.minus(30, ChronoUnit.DAYS), now)

        val sources = mutableSetOf<String>()

        val activity = safe {
            client.aggregate(
                AggregateRequest(
                    metrics = setOf(
                        StepsRecord.COUNT_TOTAL,
                        TotalCaloriesBurnedRecord.ENERGY_TOTAL,
                        ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL,
                        HeartRateRecord.BPM_MIN,
                        HeartRateRecord.BPM_MAX,
                    ),
                    timeRangeFilter = todayRange,
                ),
            )
        }
        activity?.dataOrigins?.forEach { sources += Format.sourceName(it.packageName) }

        // Cada métrica também é lida sozinha: se a permissão de uma faltar, o agregado acima falha inteiro.
        val steps = activity?.get(StepsRecord.COUNT_TOTAL)
            ?: aggregateOne(todayRange, StepsRecord.COUNT_TOTAL)
        val totalKcal = (activity?.get(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
            ?: aggregateOne(todayRange, TotalCaloriesBurnedRecord.ENERGY_TOTAL))?.inKilocalories
        val activeKcal = (activity?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            ?: aggregateOne(todayRange, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL))?.inKilocalories
        val hrMin = activity?.get(HeartRateRecord.BPM_MIN) ?: aggregateOne(todayRange, HeartRateRecord.BPM_MIN)
        val hrMax = activity?.get(HeartRateRecord.BPM_MAX) ?: aggregateOne(todayRange, HeartRateRecord.BPM_MAX)

        val lastDay = TimeRangeFilter.between(now.minus(36, ChronoUnit.HOURS), now)
        val resting = latest<RestingHeartRateRecord>(lastDay)?.beatsPerMinute
        val spo2 = latest<OxygenSaturationRecord>(lastDay)?.percentage?.value
        val hrv = latest<HeartRateVariabilityRmssdRecord>(lastDay)?.heartRateVariabilityMillis

        val ring = RingToday(
            steps = steps,
            activeKcal = activeKcal,
            totalKcal = totalKcal,
            restingHeartRate = resting,
            heartRateMin = hrMin,
            heartRateMax = hrMax,
            spo2 = spo2,
            hrvMs = hrv,
        )

        return HealthSummary(
            ring = ring,
            sleep = readLastNight(today, now),
            body = readBody(monthRange),
            weightHistory = readWeightHistory(monthRange),
            ringSources = sources,
            fetchedAt = now,
        )
    }

    suspend fun hasWritePermissions(): Boolean =
        runCatching { client.permissionController.getGrantedPermissions().containsAll(writePermissions) }.getOrDefault(false)

    /**
     * Salva uma pesagem no Health Connect (e daí no Samsung Health).
     * `id` vem do relógio da balança: a mesma pesagem salva duas vezes só é atualizada.
     */
    suspend fun saveWeighing(time: Instant, kg: Double, comp: Composition?, id: String) {
        val offset = zone.rules.getOffset(time)
        val device = Device(type = Device.TYPE_SCALE, manufacturer = "Xiaomi", model = "Mi Body Composition Scale 2")
        fun meta(kind: String) = Metadata.autoRecorded(device = device, clientRecordId = "miscale2-$kind-$id")
        val records = mutableListOf<Record>(
            WeightRecord(time = time, zoneOffset = offset, weight = Mass.kilograms(kg), metadata = meta("peso")),
        )
        if (comp != null) {
            records += BodyFatRecord(time = time, zoneOffset = offset, percentage = Percentage(comp.bodyFatPct), metadata = meta("gordura"))
            records += LeanBodyMassRecord(time = time, zoneOffset = offset, mass = Mass.kilograms(comp.leanKg), metadata = meta("magra"))
            records += BoneMassRecord(time = time, zoneOffset = offset, mass = Mass.kilograms(comp.boneKg), metadata = meta("ossos"))
            records += BodyWaterMassRecord(
                time = time, zoneOffset = offset, mass = Mass.kilograms(comp.waterPct / 100 * kg), metadata = meta("agua"),
            )
            records += BasalMetabolicRateRecord(
                time = time, zoneOffset = offset, basalMetabolicRate = Power.kilocaloriesPerDay(comp.bmrKcal), metadata = meta("tmb"),
            )
        }
        client.insertRecords(records)
    }

    private suspend fun readLastNight(today: LocalDate, now: Instant): SleepNight? {
        val from = HealthMath.lastNightWindowStart(today, zone)
        val sessions = safe {
            client.readRecords(
                ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(from, now)),
            ).records
        }.orEmpty()
        // A sessão principal é a mais longa (cochilos ficam de fora).
        val main = sessions.maxByOrNull { it.endTime.toEpochMilli() - it.startTime.toEpochMilli() } ?: return null
        val segments = main.stages.map { SleepSegment(it.startTime, it.endTime, stageOf(it.stage)) }
        return HealthMath.summarizeSleep(main.startTime, main.endTime, segments)
    }

    private fun stageOf(type: Int): SleepStage = when (type) {
        SleepSessionRecord.STAGE_TYPE_AWAKE,
        SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED,
        SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> SleepStage.Acordado
        SleepSessionRecord.STAGE_TYPE_LIGHT -> SleepStage.Leve
        SleepSessionRecord.STAGE_TYPE_DEEP -> SleepStage.Profundo
        SleepSessionRecord.STAGE_TYPE_REM -> SleepStage.Rem
        SleepSessionRecord.STAGE_TYPE_SLEEPING -> SleepStage.Dormindo
        else -> SleepStage.Desconhecido
    }

    private suspend fun readBody(range: TimeRangeFilter): BodyReading? {
        val w = latest<WeightRecord>(range) ?: return null
        return BodyReading(
            time = w.time,
            kg = w.weight.inKilograms,
            bodyFatPct = latest<BodyFatRecord>(range)?.percentage?.value,
            leanKg = latest<LeanBodyMassRecord>(range)?.mass?.inKilograms,
            waterKg = latest<BodyWaterMassRecord>(range)?.mass?.inKilograms,
            boneKg = latest<BoneMassRecord>(range)?.mass?.inKilograms,
            bmrKcal = latest<BasalMetabolicRateRecord>(range)?.basalMetabolicRate?.inKilocaloriesPerDay,
            source = Format.sourceName(w.metadata.dataOrigin.packageName),
        )
    }

    private suspend fun readWeightHistory(range: TimeRangeFilter): List<WeightPoint> {
        val records = safe {
            client.readRecords(ReadRecordsRequest(WeightRecord::class, range, pageSize = 500)).records
        }.orEmpty()
        return HealthMath.dailyWeights(records.map { it.time to it.weight.inKilograms }, zone)
    }

    private suspend inline fun <reified T : Record> latest(range: TimeRangeFilter): T? = safe {
        client.readRecords(
            ReadRecordsRequest(T::class, range, ascendingOrder = false, pageSize = 1),
        ).records.firstOrNull()
    }

    private suspend fun <T : Any> aggregateOne(
        range: TimeRangeFilter,
        metric: androidx.health.connect.client.aggregate.AggregateMetric<T>,
    ): T? = safe {
        client.aggregate(AggregateRequest(metrics = setOf(metric), timeRangeFilter = range))[metric]
    }

    /** Sem permissão ou com erro, devolve null em vez de derrubar a tela. */
    private inline fun <T> safe(block: () -> T): T? = try {
        block()
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        // SecurityException = permissão negada; o resto (ex.: Health Connect ocupado) também vira "sem dado".
        null
    }
}
