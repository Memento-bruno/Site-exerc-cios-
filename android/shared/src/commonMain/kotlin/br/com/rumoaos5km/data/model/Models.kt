package br.com.rumoaos5km.data.model

import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.kmp.Instant
import br.com.rumoaos5km.kmp.LocalDate

@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
fun newId(): String = kotlin.uuid.Uuid.random().toString()

enum class SetType(val label: String, val short: String) {
    AQUECIMENTO("Aquecimento", "A"),
    NORMAL("Normal", ""),
    DROP("Drop set", "D"),
    FALHA("Até a falha", "F"),
}

/** Uma série planejada no treino. Campos nulos = livre. */
data class PlannedSet(
    val type: SetType = SetType.NORMAL,
    val reps: Int? = null,
    /** Teto da faixa (ex.: 8–12). Null = número fixo. */
    val repsMax: Int? = null,
    val weightKg: Double? = null,
    val seconds: Int? = null,
    val distanceM: Int? = null,
)

/** Um exercício dentro de um treino. */
data class WorkoutItem(
    val id: String = newId(),
    val exerciseId: String,
    val sets: List<PlannedSet>,
    val restSec: Int,
    val notes: String = "",
    /** Itens seguidos com o mesmo número formam um bi-set/tri-set (sem descanso entre eles). Null = sozinho. */
    val supersetGroup: Int? = null,
)

/** Um treino salvo (modelo) montado pela pessoa. */
data class Workout(
    val id: String = newId(),
    val name: String,
    val notes: String = "",
    /** Índice da cor de destaque (0..7) escolhida pela pessoa. */
    val colorIndex: Int = 0,
    /** Dias da semana planejados (1 = segunda … 7 = domingo). */
    val weekdays: Set<Int> = emptySet(),
    val items: List<WorkoutItem> = emptyList(),
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
)

/** Uma série feita (ou a fazer) durante a sessão. */
data class LoggedSet(
    val type: SetType = SetType.NORMAL,
    val reps: Int? = null,
    val weightKg: Double? = null,
    val seconds: Int? = null,
    val distanceM: Int? = null,
    /** Esforço percebido 1..10 (opcional). */
    val rpe: Int? = null,
    val done: Boolean = false,
    val completedAt: Instant? = null,
)

data class SessionEntry(
    val id: String = newId(),
    val exerciseId: String,
    val sets: List<LoggedSet>,
    val restSec: Int,
    val notes: String = "",
    val supersetGroup: Int? = null,
    /**
     * Séries planejadas do treino de origem (com a faixa de repetições `reps..repsMax`), copiadas ao
     * começar. Use em `Progression.suggest(planned = entry.planned.getOrNull(i))`. Vazio no treino livre.
     */
    val planned: List<PlannedSet> = emptyList(),
)

/** Um treino realizado (ou em andamento, enquanto `end == null`). */
data class WorkoutSession(
    val id: String = newId(),
    /** Treino salvo de origem; null para treino livre. */
    val workoutId: String? = null,
    val name: String,
    val start: Instant,
    val end: Instant? = null,
    val entries: List<SessionEntry> = emptyList(),
    /** Calorias estimadas, gravadas ao terminar. */
    val kcal: Double = 0.0,
    /** Peso corporal usado no cálculo das calorias. */
    val bodyWeightKg: Double? = null,
    val notes: String = "",
    /** Como a pessoa se sentiu, 1..5 (opcional). */
    val feeling: Int? = null,
) {
    val isActive: Boolean get() = end == null
}

enum class Sex(val label: String) { MASCULINO("Masculino"), FEMININO("Feminino") }

/** Dados da pessoa, usados nas calorias e nos padrões do treino. */
data class UserProfile(
    val name: String = "",
    val weightKg: Double? = null,
    val heightCm: Int? = null,
    val birthYear: Int? = null,
    val sex: Sex? = null,
    /** Descanso padrão entre séries, em segundos. */
    val defaultRestSec: Int = 90,
    /** Incremento de carga sugerido (kg) quando bate as repetições. */
    val weightStepKg: Double = 2.5,
    /** Vibrar e tocar som no fim do descanso. */
    val restAlertVibrate: Boolean = true,
    val restAlertSound: Boolean = true,
    /** Manter a tela ligada durante o treino. */
    val keepScreenOn: Boolean = true,
    /** Meta de treinos por semana. */
    val weeklyGoal: Int = 3,
    /** Equipamentos da "minha academia". Vazio = tudo disponível (não filtra). */
    val availableEquipment: Set<Equipment> = emptySet(),
) {
    fun age(today: LocalDate = LocalDate.now()): Int? = birthYear?.let { today.year - it }
}
