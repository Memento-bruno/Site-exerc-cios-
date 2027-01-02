package br.com.rumoaos5km.domain

import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutItem
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.kmp.Instant

/** Um exercício dentro de um modelo pronto (somente leitura). */
data class TemplateExercise(
    val exerciseId: String,
    val sets: Int,
    /** Repetições (ou início da faixa). Null para exercícios por tempo. */
    val reps: Int? = null,
    /** Teto da faixa de repetições (ex.: 8–12). */
    val repsMax: Int? = null,
    /** Segundos por série (prancha, alongamento, mobilidade). */
    val seconds: Int? = null,
    val restSec: Int = 90,
    val notes: String = "",
    /** Mesmo número = bi-set com o vizinho. */
    val supersetGroup: Int? = null,
)

/** Um dos treinos de um modelo (ex.: o "A" do ABC). */
data class TemplateDay(
    val name: String,
    val colorIndex: Int,
    /** 1 = segunda … 7 = domingo. */
    val weekdays: Set<Int>,
    val exercises: List<TemplateExercise>,
    val notes: String = "",
)

/** Modelo pronto. "Usar" cria cópias editáveis com ids novos; o modelo nunca é alterado. */
data class WorkoutTemplate(
    val id: String,
    val name: String,
    val description: String,
    /** Público-alvo em poucas palavras: "Iniciante", "Intermediário", "Todos". */
    val level: String,
    val days: List<TemplateDay>,
) {
    val exerciseCount: Int get() = days.sumOf { it.exercises.size }

    /** Cria os treinos (um por dia do modelo) com ids novos, prontos para `AppRepository.saveWorkout`. */
    fun toWorkouts(now: Instant = Instant.now()): List<Workout> = days.mapIndexed { i, d ->
        Workout(
            id = newId(),
            name = d.name,
            notes = d.notes,
            colorIndex = d.colorIndex,
            weekdays = d.weekdays,
            items = d.exercises.map { e ->
                WorkoutItem(
                    id = newId(),
                    exerciseId = e.exerciseId,
                    sets = List(e.sets.coerceIn(1, 20)) {
                        PlannedSet(reps = e.reps, repsMax = e.repsMax, seconds = e.seconds)
                    },
                    restSec = e.restSec,
                    notes = e.notes,
                    supersetGroup = e.supersetGroup,
                )
            },
            // createdAt crescente (A < B < C): é a ordem da rotação "Próximo treino" no Início
            // (A → B → C → A). O updatedAt decrescente deixa o A no topo da lista (mais recente primeiro).
            createdAt = now.plusMillis(i.toLong()),
            updatedAt = now.plusMillis((days.size - i).toLong()),
        )
    }
}

/**
 * Modelos prontos para ninguém começar com a tela vazia. Todo `exerciseId` existe nos JSON de
 * `composeResources/files/exercicios/` (conferido com script; ao mudar um id, confira de novo).
 */
object Templates {
    private fun r(id: String, sets: Int, reps: Int, repsMax: Int? = null, rest: Int = 90, notes: String = "", ss: Int? = null) =
        TemplateExercise(id, sets, reps = reps, repsMax = repsMax, restSec = rest, notes = notes, supersetGroup = ss)

    private fun t(id: String, sets: Int, seconds: Int, rest: Int = 15, notes: String = "") =
        TemplateExercise(id, sets, seconds = seconds, restSec = rest, notes = notes)

    val fullBody = WorkoutTemplate(
        id = "modelo-full-body",
        name = "Full body iniciante",
        description = "Corpo todo em um treino, 3 vezes por semana. Máquinas e halteres para aprender os movimentos com segurança.",
        level = "Iniciante",
        days = listOf(
            TemplateDay(
                name = "Full body", colorIndex = 0, weekdays = setOf(1, 3, 5),
                notes = "Escolha cargas que deixem 2 repetições na reserva.",
                exercises = listOf(
                    r("leg-press-45", 3, 10, 12, rest = 120),
                    r("supino-reto-halteres", 3, 10, 12),
                    r("puxada-frente-aberta", 3, 10, 12),
                    r("desenvolvimento-maquina", 3, 10, 12),
                    r("mesa-flexora", 3, 12, 15, rest = 60),
                    r("remada-baixa-triangulo", 3, 10, 12),
                    t("prancha-frontal", 3, 30, rest = 45),
                ),
            ),
        ),
    )

    val abc = WorkoutTemplate(
        id = "modelo-abc",
        name = "ABC clássico",
        description = "Três treinos: peito, ombros e tríceps; costas e bíceps; pernas. Cada grupo uma vez por semana.",
        level = "Intermediário",
        days = listOf(
            TemplateDay(
                name = "A · Peito, ombros e tríceps", colorIndex = 0, weekdays = setOf(1, 4),
                exercises = listOf(
                    r("supino-reto-barra", 4, 8, 10, rest = 120),
                    r("supino-inclinado-halteres", 3, 10, 12),
                    r("crucifixo-reto-halteres", 3, 12, 15, rest = 60),
                    r("desenvolvimento-halteres-sentado", 3, 8, 12),
                    r("elevacao-lateral-halteres", 3, 12, 15, rest = 60),
                    r("triceps-pulley-barra", 3, 10, 12, rest = 60, ss = 1),
                    r("triceps-frances-halter", 3, 10, 12, rest = 60, ss = 1),
                ),
            ),
            TemplateDay(
                name = "B · Costas e bíceps", colorIndex = 3, weekdays = setOf(2, 5),
                exercises = listOf(
                    r("puxada-frente-aberta", 4, 8, 12),
                    r("remada-curvada-barra", 4, 8, 10, rest = 120),
                    r("remada-unilateral-halter", 3, 10, 12),
                    r("face-pull", 3, 12, 15, rest = 60),
                    r("rosca-direta-barra", 3, 8, 12, rest = 60),
                    r("rosca-martelo-halteres", 3, 10, 12, rest = 60),
                ),
            ),
            TemplateDay(
                name = "C · Pernas", colorIndex = 4, weekdays = setOf(3, 6),
                exercises = listOf(
                    r("agachamento-livre-barra", 4, 6, 10, rest = 150),
                    r("leg-press-45", 3, 10, 12, rest = 120),
                    r("cadeira-extensora", 3, 12, 15, rest = 60),
                    r("mesa-flexora", 3, 10, 12, rest = 60),
                    r("terra-romeno-halteres", 3, 10, 12),
                    r("panturrilha-em-pe-maquina", 4, 12, 15, rest = 45),
                ),
            ),
        ),
    )

    val abcd = WorkoutTemplate(
        id = "modelo-abcd",
        name = "ABCD",
        description = "Quatro treinos para quem treina 4 ou mais vezes por semana: peito e tríceps; costas e bíceps; pernas; ombros e abdômen.",
        level = "Intermediário",
        days = listOf(
            TemplateDay(
                name = "A · Peito e tríceps", colorIndex = 0, weekdays = setOf(1),
                exercises = listOf(
                    r("supino-reto-barra", 4, 6, 10, rest = 120),
                    r("supino-inclinado-halteres", 3, 8, 12),
                    r("peck-deck", 3, 12, 15, rest = 60),
                    r("paralelas-mergulho", 3, 6, 10, rest = 120),
                    r("triceps-testa-barra-w", 3, 10, 12, rest = 60),
                    r("triceps-pulley-barra", 3, 12, 15, rest = 60),
                ),
            ),
            TemplateDay(
                name = "B · Costas e bíceps", colorIndex = 3, weekdays = setOf(2),
                exercises = listOf(
                    r("barra-fixa-pronada", 4, 5, 8, rest = 120, notes = "Use o gravitron se ainda não fizer 5 repetições."),
                    r("remada-curvada-barra", 4, 8, 10, rest = 120),
                    r("remada-baixa-triangulo", 3, 10, 12),
                    r("pulldown-bracos-estendidos", 3, 12, 15, rest = 60),
                    r("rosca-direta-barra", 3, 8, 12, rest = 60),
                    r("rosca-martelo-halteres", 3, 10, 12, rest = 60),
                ),
            ),
            TemplateDay(
                name = "C · Pernas", colorIndex = 4, weekdays = setOf(4),
                exercises = listOf(
                    r("agachamento-livre-barra", 4, 6, 10, rest = 150),
                    r("terra-romeno-barra", 3, 8, 10, rest = 120),
                    r("leg-press-45", 3, 10, 12, rest = 120),
                    r("cadeira-extensora", 3, 12, 15, rest = 60),
                    r("mesa-flexora", 3, 10, 12, rest = 60),
                    r("panturrilha-sentado-maquina", 4, 12, 15, rest = 45),
                ),
            ),
            TemplateDay(
                name = "D · Ombros e abdômen", colorIndex = 7, weekdays = setOf(5),
                exercises = listOf(
                    r("desenvolvimento-militar-barra", 4, 6, 10, rest = 120),
                    r("elevacao-lateral-halteres", 4, 12, 15, rest = 60),
                    r("crucifixo-invertido-maquina", 3, 12, 15, rest = 60),
                    r("encolhimento-barra", 3, 10, 12, rest = 60),
                    r("abdominal-supra", 3, 15, rest = 45, ss = 1),
                    r("abdominal-infra", 3, 15, rest = 45, ss = 1),
                    t("prancha-lateral", 3, 30, rest = 45),
                ),
            ),
        ),
    )

    val ppl = WorkoutTemplate(
        id = "modelo-ppl",
        name = "Push / Pull / Legs",
        description = "Empurrar, puxar e pernas. Faça 3 dias seguidos e repita, ou uma vez por semana cada.",
        level = "Intermediário",
        days = listOf(
            TemplateDay(
                name = "Push · Empurrar", colorIndex = 1, weekdays = setOf(1, 4),
                exercises = listOf(
                    r("supino-reto-barra", 4, 6, 8, rest = 150),
                    r("desenvolvimento-militar-barra", 3, 6, 10, rest = 120),
                    r("supino-inclinado-halteres", 3, 8, 12),
                    r("elevacao-lateral-halteres", 3, 12, 15, rest = 60),
                    r("triceps-testa-barra-w", 3, 10, 12, rest = 60),
                    r("triceps-pulley-barra", 3, 12, 15, rest = 60),
                ),
            ),
            TemplateDay(
                name = "Pull · Puxar", colorIndex = 3, weekdays = setOf(2, 5),
                exercises = listOf(
                    r("barra-fixa-pronada", 4, 5, 8, rest = 120),
                    r("remada-curvada-barra", 3, 6, 10, rest = 120),
                    r("puxada-frente-aberta", 3, 10, 12),
                    r("face-pull", 3, 12, 15, rest = 60),
                    r("rosca-direta-barra", 3, 8, 12, rest = 60),
                    r("rosca-martelo-halteres", 3, 10, 12, rest = 60),
                ),
            ),
            TemplateDay(
                name = "Legs · Pernas", colorIndex = 4, weekdays = setOf(3, 6),
                exercises = listOf(
                    r("agachamento-livre-barra", 4, 5, 8, rest = 180),
                    r("terra-romeno-barra", 3, 8, 10, rest = 120),
                    r("leg-press-45", 3, 10, 15, rest = 120),
                    r("mesa-flexora", 3, 10, 12, rest = 60),
                    r("cadeira-extensora", 3, 12, 15, rest = 60),
                    r("panturrilha-em-pe-maquina", 4, 10, 15, rest = 45),
                ),
            ),
        ),
    )

    val upperLower = WorkoutTemplate(
        id = "modelo-superior-inferior",
        name = "Superior / Inferior",
        description = "Dois treinos que se alternam, 4 vezes por semana. Cada músculo trabalha duas vezes.",
        level = "Todos",
        days = listOf(
            TemplateDay(
                name = "Superior", colorIndex = 0, weekdays = setOf(1, 4),
                exercises = listOf(
                    r("supino-reto-halteres", 4, 8, 12),
                    r("remada-unilateral-halter", 4, 8, 12),
                    r("desenvolvimento-maquina", 3, 10, 12),
                    r("puxada-frente-aberta", 3, 10, 12),
                    r("rosca-direta-barra", 3, 10, 12, rest = 60, ss = 1),
                    r("triceps-pulley-barra", 3, 10, 12, rest = 60, ss = 1),
                ),
            ),
            TemplateDay(
                name = "Inferior", colorIndex = 4, weekdays = setOf(2, 5),
                exercises = listOf(
                    r("hack-squat-maquina", 4, 8, 12, rest = 120),
                    r("terra-romeno-halteres", 3, 10, 12),
                    r("cadeira-extensora", 3, 12, 15, rest = 60),
                    r("mesa-flexora", 3, 12, 15, rest = 60),
                    r("panturrilha-em-pe-maquina", 4, 12, 15, rest = 45),
                    t("prancha-frontal", 3, 40, rest = 45),
                ),
            ),
        ),
    )

    val glutes = WorkoutTemplate(
        id = "modelo-gluteos",
        name = "Glúteos e posteriores",
        description = "Foco em glúteo máximo, glúteo médio e posteriores da coxa. Combine com um treino de superiores.",
        level = "Todos",
        days = listOf(
            TemplateDay(
                name = "Glúteos e posteriores", colorIndex = 7, weekdays = setOf(2, 5),
                exercises = listOf(
                    r("hip-thrust-barra", 4, 8, 12, rest = 120, notes = "Segure 1 segundo no topo."),
                    r("terra-romeno-barra", 3, 8, 10, rest = 120),
                    r("agachamento-bulgaro-halteres", 3, 8, 12),
                    r("mesa-flexora", 3, 10, 12, rest = 60),
                    r("cadeira-abdutora", 3, 15, 20, rest = 45),
                    r("coice-maquina-gluteo", 3, 12, 15, rest = 45),
                    r("hiperextensao-banco-romano", 3, 12, 15, rest = 60),
                ),
            ),
        ),
    )

    val calisthenics = WorkoutTemplate(
        id = "modelo-calistenia",
        name = "Calistenia em casa",
        description = "Só com o peso do corpo e uma cadeira. Ótimo para começar ou para dias sem academia.",
        level = "Iniciante",
        days = listOf(
            TemplateDay(
                name = "Calistenia em casa", colorIndex = 2, weekdays = setOf(1, 3, 5),
                exercises = listOf(
                    r("agachamento-livre-peso-corporal", 3, 12, 20, rest = 60),
                    r("flexao-de-joelhos", 3, 8, 12, rest = 60, notes = "Quando fizer 12 fácil, passe para a flexão de braço."),
                    r("afundo-peso-corporal", 3, 10, 12, rest = 60),
                    r("mergulho-no-banco", 3, 8, 12, rest = 60),
                    r("ponte-gluteo-ativacao", 3, 15, rest = 45),
                    t("prancha-frontal", 3, 30, rest = 45),
                    t("mountain-climber", 3, 30, rest = 45),
                ),
            ),
        ),
    )

    val stretching = WorkoutTemplate(
        id = "modelo-alongamento",
        name = "Alongamento pós-treino",
        description = "Dez minutos para soltar o corpo depois do treino. Respire fundo e não force a dor.",
        level = "Todos",
        days = listOf(
            TemplateDay(
                name = "Alongamento pós-treino", colorIndex = 6, weekdays = emptySet(),
                exercises = listOf(
                    t("alongamento-peitoral-parede", 2, 30),
                    t("alongamento-dorsal-lateral-em-pe", 2, 30),
                    t("alongamento-triceps-acima-cabeca", 2, 30),
                    t("alongamento-quadriceps-em-pe", 2, 30),
                    t("alongamento-posteriores-em-pe", 2, 30),
                    t("alongamento-psoas-ajoelhado", 2, 30),
                    t("alongamento-figura-4-deitado", 2, 30),
                    t("alongamento-panturrilha-parede", 2, 30),
                ),
            ),
        ),
    )

    val morningMobility = WorkoutTemplate(
        id = "modelo-mobilidade",
        name = "Mobilidade matinal",
        description = "Rotina curta para acordar as articulações: coluna, quadril e ombros.",
        level = "Todos",
        days = listOf(
            TemplateDay(
                name = "Mobilidade matinal", colorIndex = 6, weekdays = setOf(1, 2, 3, 4, 5, 6, 7),
                exercises = listOf(
                    r("gato-vaca", 1, 10, rest = 10),
                    r("rotacao-toracica-quatro-apoios", 1, 8, rest = 10),
                    r("livro-aberto", 1, 8, rest = 10),
                    r("circulo-ombros", 1, 10, rest = 10),
                    t("postura-cachorro-olhando-baixo", 1, 40, rest = 10),
                    r("worlds-greatest-stretch", 1, 5, rest = 10),
                    t("postura-agachamento-profundo", 1, 45, rest = 10),
                ),
            ),
        ),
    )

    /** Todos os modelos, na ordem em que aparecem na tela. */
    val all: List<WorkoutTemplate> = listOf(
        fullBody, abc, abcd, ppl, upperLower, glutes, calisthenics, stretching, morningMobility,
    )

    fun byId(id: String): WorkoutTemplate? = all.firstOrNull { it.id == id }
}
