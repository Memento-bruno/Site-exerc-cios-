package br.com.rumoaos5km.domain.plan

import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.data.catalog.Category
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.catalog.EquipmentKind
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.Level
import br.com.rumoaos5km.data.catalog.Mechanic
import br.com.rumoaos5km.data.catalog.Muscle
import br.com.rumoaos5km.data.catalog.MuscleGroup
import br.com.rumoaos5km.data.catalog.Tracking
import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutItem
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.kmp.Instant

/** Um treino do plano, antes de virar [Workout]. */
data class GeneratedDay(
    val name: String,
    val colorIndex: Int,
    val weekdays: Set<Int>,
    val items: List<WorkoutItem>,
    val estimatedMinutes: Int,
)

/** Resultado do gerador: treinos, divisão escolhida e avisos. */
data class GeneratedPlan(
    val request: PlanRequest,
    val splitName: String,
    val splitWhy: String,
    val days: List<GeneratedDay>,
    val analysis: GoalAnalysis,
    /** Coisas que o gerador não conseguiu fazer (ex.: sem equipamento para puxar). */
    val warnings: List<String>,
) {
    /** Cria os treinos com ids novos, prontos para `AppRepository.saveWorkout`. */
    fun toWorkouts(now: Instant = Instant.now()): List<Workout> {
        val header = planNotes()
        return days.mapIndexed { i, d ->
            Workout(
                id = newId(),
                name = d.name,
                notes = header,
                colorIndex = d.colorIndex,
                weekdays = d.weekdays,
                items = d.items.map { it.copy(id = newId()) },
                // Mesma regra dos modelos prontos: createdAt crescente = ordem da rotação no Início.
                createdAt = now.plusMillis(i.toLong()),
                updatedAt = now.plusMillis((days.size - i).toLong()),
            )
        }
    }

    private fun planNotes(): String = buildString {
        append("$TAILORED_NOTES_PREFIX · ${request.goal.label} · ${request.daysPerWeek}x por semana · ${GoalCheck.weeksText(request.weeks)}.\n")
        append(GoalCheck.phases(request).firstOrNull { it.title.contains("Progressão") }?.text ?: "")
    }.trim()
}

/**
 * Monta um plano de treinos a partir das respostas do questionário, sem internet: escolhe a divisão
 * pela frequência e pela experiência, preenche cada dia com padrões de movimento (agachar, empurrar,
 * puxar…), escolhe para cada padrão o melhor exercício que a pessoa consegue fazer com o equipamento
 * dela e sem as limitações marcadas, e define séries, repetições e descanso pelo objetivo. Depois
 * ajusta tudo ao tempo disponível.
 */
object WorkoutGenerator {

    // ------------------------------------------------------------------ Padrões de movimento

    private enum class Role { MAIN, COMPOUND, ISOLATION, CORE, CARDIO, MOBILITY }

    private enum class Region { UPPER, LOWER, CORE, OTHER }

    private class Pattern(
        val label: String,
        val role: Role,
        val region: Region,
        val muscles: Set<Muscle>,
        /** Exercícios preferidos, em ordem. Os primeiros são os clássicos. */
        val prefer: List<String>,
        val mechanic: Mechanic? = null,
        /** Ordem de corte quando falta tempo: menor sai primeiro. */
        val priority: Int,
    )

    private val SQUAT = Pattern(
        "Agachar", Role.MAIN, Region.LOWER, setOf(Muscle.QUADRICEPS, Muscle.GLUTEO_MAXIMO),
        listOf(
            "agachamento-livre-barra", "hack-squat-maquina", "agachamento-smith", "leg-press-45",
            "agachamento-goblet-halter", "agachamento-goblet-kettlebell", "agachamento-bulgaro-halteres",
            "agachamento-livre-peso-corporal", "agachamento-bulgaro-peso-corporal",
        ),
        Mechanic.COMPOSTO, priority = 10,
    )
    private val HINGE = Pattern(
        "Dobrar o quadril", Role.MAIN, Region.LOWER, setOf(Muscle.POSTERIORES, Muscle.GLUTEO_MAXIMO),
        listOf(
            "terra-romeno-barra", "terra-romeno-halteres", "stiff-halteres", "terra-romeno-smith",
            "terra-romeno-kettlebell", "levantamento-terra-hexagonal", "pull-through-polia",
            "hiperextensao-45-gluteo", "hiperextensao-banco-romano", "hiperextensao-reversa-banco",
            "ponte-gluteo-ativacao",
        ),
        Mechanic.COMPOSTO, priority = 9,
    )
    private val DEADLIFT = Pattern(
        "Levantamento terra", Role.MAIN, Region.LOWER, setOf(Muscle.GLUTEO_MAXIMO, Muscle.POSTERIORES),
        listOf(
            "levantamento-terra-convencional", "levantamento-terra-hexagonal", "levantamento-terra-sumo",
            "terra-romeno-barra", "levantamento-terra-halteres", "terra-romeno-halteres", "ponte-gluteo-ativacao",
        ),
        Mechanic.COMPOSTO, priority = 9,
    )
    private val LEG_PRESS = Pattern(
        "Leg press", Role.COMPOUND, Region.LOWER, setOf(Muscle.QUADRICEPS),
        listOf(
            "leg-press-45", "leg-press-horizontal", "hack-squat-maquina", "agachamento-hack-smith",
            "agachamento-goblet-halter", "subida-banco-halteres", "afundo-reverso-halteres",
            "agachamento-bulgaro-peso-corporal", "afundo-reverso-peso-corporal",
        ),
        Mechanic.COMPOSTO, priority = 6,
    )
    private val LUNGE = Pattern(
        "Avanço", Role.COMPOUND, Region.LOWER, setOf(Muscle.QUADRICEPS, Muscle.GLUTEO_MAXIMO),
        listOf(
            "agachamento-bulgaro-halteres", "afundo-reverso-halteres", "agachamento-bulgaro-smith",
            "afundo-estatico-halteres", "subida-banco-halteres", "afundo-smith",
            "agachamento-bulgaro-peso-corporal", "afundo-reverso-peso-corporal", "afundo-peso-corporal",
        ),
        Mechanic.COMPOSTO, priority = 6,
    )
    private val HIP_THRUST = Pattern(
        "Elevação de quadril", Role.COMPOUND, Region.LOWER, setOf(Muscle.GLUTEO_MAXIMO),
        listOf(
            "hip-thrust-barra", "hip-thrust-maquina", "hip-thrust-smith", "hip-thrust-halter",
            "ponte-gluteo-barra", "hip-thrust-unilateral", "ponte-gluteo-ativacao",
        ),
        Mechanic.COMPOSTO, priority = 7,
    )
    private val KNEE_EXT = Pattern(
        "Extensão de joelho", Role.ISOLATION, Region.LOWER, setOf(Muscle.QUADRICEPS),
        listOf("cadeira-extensora", "cadeira-extensora-unilateral", "agachamento-sumo-peso-corporal"),
        Mechanic.ISOLADO, priority = 3,
    )
    private val KNEE_FLEX = Pattern(
        "Flexão de joelho", Role.ISOLATION, Region.LOWER, setOf(Muscle.POSTERIORES),
        listOf(
            "mesa-flexora", "cadeira-flexora", "flexora-em-pe-maquina", "flexora-polia-em-pe",
            "flexora-halter-deitado", "flexao-joelhos-bola-suica", "stiff-halteres",
        ),
        null, priority = 4,
    )
    private val CALF = Pattern(
        "Panturrilha", Role.ISOLATION, Region.LOWER, setOf(Muscle.PANTURRILHA),
        listOf(
            "panturrilha-em-pe-maquina", "panturrilha-sentado-maquina", "panturrilha-leg-press-45",
            "panturrilha-smith", "panturrilha-unilateral-halter", "panturrilha-sentado-halter",
            "panturrilha-unilateral-degrau",
        ),
        Mechanic.ISOLADO, priority = 1,
    )
    private val ABDUCTION = Pattern(
        "Glúteo médio", Role.ISOLATION, Region.LOWER, setOf(Muscle.GLUTEO_MEDIO, Muscle.ABDUTORES),
        listOf("cadeira-abdutora", "abducao-quadril-polia", "abducao-quadril-mini-band-sentado", "fire-hydrant"),
        null, priority = 2,
    )
    private val GLUTE_KICK = Pattern(
        "Coice", Role.ISOLATION, Region.LOWER, setOf(Muscle.GLUTEO_MAXIMO),
        listOf("coice-maquina-gluteo", "coice-polia", "coice-quatro-apoios-polia", "hiperextensao-45-gluteo", "fire-hydrant"),
        Mechanic.ISOLADO, priority = 2,
    )
    private val H_PUSH = Pattern(
        "Supino", Role.MAIN, Region.UPPER, setOf(Muscle.PEITORAL),
        listOf(
            "supino-reto-barra", "supino-reto-halteres", "supino-reto-maquina", "supino-reto-smith",
            "flexao-de-braco", "flexao-inclinada", "flexao-de-joelhos",
        ),
        Mechanic.COMPOSTO, priority = 10,
    )
    private val INCLINE_PUSH = Pattern(
        "Supino inclinado", Role.COMPOUND, Region.UPPER, setOf(Muscle.PEITORAL_SUPERIOR),
        listOf(
            "supino-inclinado-halteres", "supino-inclinado-barra", "supino-inclinado-maquina",
            "supino-inclinado-smith", "flexao-declinada", "flexao-de-braco", "flexao-de-joelhos",
        ),
        Mechanic.COMPOSTO, priority = 7,
    )
    private val CHEST_FLY = Pattern(
        "Crucifixo", Role.ISOLATION, Region.UPPER, setOf(Muscle.PEITORAL, Muscle.PEITORAL_SUPERIOR),
        listOf(
            "peck-deck", "crossover-polia-media", "crucifixo-reto-halteres", "crossover-polia-alta",
            "crucifixo-inclinado-halteres", "flexao-aberta",
        ),
        Mechanic.ISOLADO, priority = 3,
    )
    private val V_PUSH = Pattern(
        "Desenvolvimento", Role.COMPOUND, Region.UPPER, setOf(Muscle.DELTOIDE_ANTERIOR, Muscle.DELTOIDE_LATERAL),
        listOf(
            "desenvolvimento-halteres-sentado", "desenvolvimento-militar-barra", "desenvolvimento-maquina",
            "desenvolvimento-smith", "desenvolvimento-halteres-em-pe", "desenvolvimento-landmine", "flexao-pike",
        ),
        Mechanic.COMPOSTO, priority = 7,
    )
    private val LATERAL_RAISE = Pattern(
        "Elevação lateral", Role.ISOLATION, Region.UPPER, setOf(Muscle.DELTOIDE_LATERAL),
        listOf("elevacao-lateral-halteres", "elevacao-lateral-polia", "elevacao-lateral-maquina", "elevacao-lateral-sentado"),
        Mechanic.ISOLADO, priority = 4,
    )
    private val REAR_DELT = Pattern(
        "Posterior de ombro", Role.ISOLATION, Region.UPPER, setOf(Muscle.DELTOIDE_POSTERIOR),
        listOf(
            "face-pull", "crucifixo-invertido-maquina", "crucifixo-invertido-halteres",
            "crucifixo-invertido-polia", "crucifixo-invertido-banco-inclinado",
        ),
        null, priority = 3,
    )
    private val V_PULL = Pattern(
        "Puxada", Role.MAIN, Region.UPPER, setOf(Muscle.DORSAL),
        listOf(
            "barra-fixa-pronada", "puxada-frente-aberta", "pulldown-articulado", "barra-fixa-assistida-gravitron",
            "puxada-pegada-neutra-aberta", "puxada-supinada", "barra-fixa-supinada", "barra-fixa-negativa",
            "remada-curvada-halteres",
        ),
        Mechanic.COMPOSTO, priority = 9,
    )
    private val H_PULL = Pattern(
        "Remada", Role.COMPOUND, Region.UPPER, setOf(Muscle.DORSAL, Muscle.ROMBOIDES),
        listOf(
            "remada-curvada-barra", "remada-baixa-triangulo", "remada-unilateral-halter", "remada-maquina-articulada",
            "remada-apoiada-banco-inclinado", "remada-curvada-halteres", "remada-curvada-smith",
            "remada-invertida", "remada-invertida-trx",
        ),
        Mechanic.COMPOSTO, priority = 8,
    )
    private val BICEPS = Pattern(
        "Bíceps", Role.ISOLATION, Region.UPPER, setOf(Muscle.BICEPS, Muscle.BRAQUIAL),
        listOf(
            "rosca-direta-barra", "rosca-alternada-halteres", "rosca-martelo-halteres", "rosca-direta-polia",
            "rosca-scott-maquina", "rosca-direta-barra-w", "rosca-inclinada-halteres", "rosca-maquina",
        ),
        Mechanic.ISOLADO, priority = 2,
    )
    private val TRICEPS = Pattern(
        "Tríceps", Role.ISOLATION, Region.UPPER, setOf(Muscle.TRICEPS),
        listOf(
            "triceps-pulley-barra", "triceps-corda", "triceps-frances-halter", "triceps-testa-barra-w",
            "triceps-overhead-corda", "triceps-maquina", "triceps-testa-halteres", "mergulho-no-banco", "flexao-diamante",
        ),
        null, priority = 2,
    )
    private val CORE = Pattern(
        "Abdômen", Role.CORE, Region.CORE, setOf(Muscle.ABDOMEN, Muscle.TRANSVERSO, Muscle.OBLIQUOS),
        listOf(
            "prancha-frontal", "abdominal-supra", "pallof-press", "elevacao-pernas-deitado", "prancha-lateral",
            "abdominal-infra", "dead-bug-mobilidade", "abdominal-bicicleta", "roda-abdominal-ajoelhado",
            "abdominal-polia-em-pe", "hollow-body-hold",
        ),
        null, priority = 3,
    )
    private val CARDIO = Pattern(
        "Cardio", Role.CARDIO, Region.OTHER, emptySet(),
        listOf(
            "caminhada-inclinada-na-esteira", "bicicleta-ergometrica-moderada", "eliptico-moderado",
            "remo-ergometro-moderado", "spinning-moderado", "trote-na-esteira", "caminhada-rapida-na-esteira",
            "corda-de-pular", "polichinelo", "mountain-climber",
        ),
        null, priority = 5,
    )

    // ------------------------------------------------------------------ Divisões

    /** Usados só quando o dia ficou com menos de 4 exercícios. */
    private val FILLERS by lazy { listOf(H_PUSH, LUNGE, CORE, HIP_THRUST, V_PUSH, TRICEPS, SQUAT, CORE) }

    private class DayPlan(val name: String, val patterns: List<Pattern>)

    private class Split(val name: String, val why: String, val days: List<DayPlan>)

    private val FB_A = DayPlan("Full body", listOf(SQUAT, H_PUSH, V_PULL, HIP_THRUST, LATERAL_RAISE, TRICEPS, CORE))
    private val FB_B = DayPlan("Full body", listOf(HINGE, V_PUSH, H_PULL, LUNGE, CHEST_FLY, BICEPS, CORE))
    private val FB_C = DayPlan("Full body", listOf(LEG_PRESS, INCLINE_PUSH, V_PULL, KNEE_FLEX, REAR_DELT, CALF, CORE))
    private val PUSH = DayPlan("Push · Peito, ombros e tríceps", listOf(H_PUSH, V_PUSH, INCLINE_PUSH, CHEST_FLY, LATERAL_RAISE, TRICEPS, TRICEPS))
    private val PULL = DayPlan("Pull · Costas e bíceps", listOf(V_PULL, H_PULL, H_PULL, REAR_DELT, BICEPS, BICEPS, CORE))
    private val LEGS = DayPlan("Legs · Pernas", listOf(SQUAT, HINGE, LEG_PRESS, KNEE_EXT, KNEE_FLEX, CALF, CORE))
    private val UPPER_A = DayPlan("Superior", listOf(H_PUSH, H_PULL, V_PUSH, V_PULL, LATERAL_RAISE, BICEPS, TRICEPS))
    private val UPPER_B = DayPlan("Superior", listOf(V_PULL, INCLINE_PUSH, H_PULL, CHEST_FLY, REAR_DELT, TRICEPS, BICEPS))
    private val LOWER_A = DayPlan("Inferior · Quadríceps", listOf(SQUAT, LEG_PRESS, HINGE, KNEE_EXT, KNEE_FLEX, CALF, CORE))
    private val LOWER_B = DayPlan("Inferior · Glúteos e posteriores", listOf(HINGE, HIP_THRUST, LUNGE, KNEE_FLEX, ABDUCTION, CALF, CORE))
    private val GLUTES = DayPlan("Glúteos", listOf(HIP_THRUST, LUNGE, HINGE, ABDUCTION, GLUTE_KICK, KNEE_FLEX))
    private val CONDITIONING = DayPlan("Cardio e core", listOf(CARDIO, CORE, CORE))

    private fun chooseSplit(r: PlanRequest, canPull: Boolean): Split {
        val days = r.daysPerWeek
        // Sem nada para puxar (em casa só com o corpo), um dia só de costas ficaria vazio.
        val beginner = r.experience == Experience.INICIANTE || !canPull
        val legs = r.focus == Focus.INFERIORES
        val upper = r.focus == Focus.SUPERIORES
        val light = r.goal == Goal.EMAGRECER || r.goal == Goal.SAUDE || r.goal == Goal.CONDICIONAMENTO
        return when (days) {
            2 -> Split(
                "Full body A/B", "Com 2 dias, treinar o corpo todo em cada dia faz cada músculo trabalhar 2 vezes por semana.",
                listOf(FB_A, FB_B),
            )
            3 -> when {
                beginner || light -> Split(
                    "Full body A/B/C", "Três treinos de corpo todo: cada músculo trabalha 3 vezes por semana, com volume pequeno por dia. Ideal para aprender e para gastar mais energia.",
                    listOf(FB_A, FB_B, FB_C),
                )
                legs -> Split(
                    "Inferior / Superior / Inferior", "Pernas e glúteos duas vezes por semana, parte de cima uma vez.",
                    listOf(LOWER_A, UPPER_A, LOWER_B),
                )
                upper -> Split(
                    "Superior / Inferior / Superior", "Parte de cima duas vezes por semana, pernas uma vez.",
                    listOf(UPPER_A, LOWER_A, UPPER_B),
                )
                else -> Split(
                    "Push / Pull / Legs", "Empurrar, puxar e pernas: cada treino foca um grupo e dá tempo de recuperar.",
                    listOf(PUSH, PULL, LEGS),
                )
            }
            4 -> when {
                legs -> Split(
                    "Superior / Inferior + glúteos", "Dois dias de pernas, um de glúteos e um de parte de cima.",
                    listOf(LOWER_A, UPPER_A, LOWER_B, GLUTES),
                )
                else -> Split(
                    "Superior / Inferior", "Dois treinos de cima e dois de baixo: cada músculo trabalha 2 vezes por semana, que é o que mais dá resultado.",
                    listOf(UPPER_A, LOWER_A, UPPER_B, LOWER_B),
                )
            }
            5 -> when {
                beginner -> Split(
                    "Superior / Inferior + Full body", "Quatro treinos divididos e um de corpo todo, com volume moderado.",
                    listOf(UPPER_A, LOWER_A, FB_C, UPPER_B, LOWER_B),
                )
                legs -> Split(
                    "Inferior / Superior + glúteos", "Três dias para pernas e glúteos, dois para parte de cima.",
                    listOf(LOWER_A, UPPER_A, GLUTES, UPPER_B, LOWER_B),
                )
                light -> Split(
                    "Full body + cardio", "Três treinos de corpo todo e dois dias de cardio e core, para gastar mais energia sem sobrecarregar.",
                    listOf(FB_A, CONDITIONING, FB_B, CONDITIONING, FB_C),
                )
                else -> Split(
                    "Push / Pull / Legs + Superior / Inferior", "PPL e mais um dia de cima e um de baixo: cada músculo trabalha 2 vezes por semana.",
                    listOf(PUSH, PULL, LEGS, UPPER_A, LOWER_B),
                )
            }
            else -> when {
                beginner || light -> Split(
                    "Superior / Inferior + cardio", "Quatro treinos de força e dois de cardio e core. Seis dias pedem dias mais leves no meio.",
                    listOf(UPPER_A, LOWER_A, CONDITIONING, UPPER_B, LOWER_B, CONDITIONING),
                )
                else -> Split(
                    "Push / Pull / Legs 2x", "Cada grupo duas vezes por semana, com exercícios diferentes na segunda volta.",
                    listOf(PUSH, PULL, LEGS, PUSH, PULL, LEGS),
                )
            }
        }
    }

    private fun mobilitySplit(r: PlanRequest): Split {
        val names = listOf("Mobilidade · Quadril e coluna", "Alongamento · Corpo todo", "Mobilidade · Ombros e tórax")
        val n = r.daysPerWeek.coerceAtMost(3)
        return Split(
            "Mobilidade e alongamento",
            "Rotinas que se alternam entre mobilidade (movimento ativo) e alongamento (posições sustentadas).",
            List(n) { DayPlan(names[it], emptyList()) },
        )
    }

    // ------------------------------------------------------------------ Gerar

    fun generate(r: PlanRequest, catalog: List<Exercise>): GeneratedPlan {
        val byId = catalog.associateBy { it.id }
        val allowed = catalog.filter { allowedFor(it, r) }
        val allowedIds = allowed.map { it.id }.toSet()
        val warnings = mutableListOf<String>()
        val used = HashMap<String, Int>()

        val canPull = listOf(V_PULL, H_PULL).any { p -> p.prefer.any { it in allowedIds } }
        val split = if (r.goal == Goal.MOBILIDADE) mobilitySplit(r) else chooseSplit(r, canPull)
        val weekdays = r.weekdays.sorted().ifEmpty { PlanRequest.defaultWeekdays(r.daysPerWeek).sorted() }

        val days = split.days.mapIndexed { index, day ->
            val items = if (r.goal == Goal.MOBILIDADE) {
                mobilityDay(index, r, allowed)
            } else {
                strengthDay(day, r, allowed, allowedIds, byId, used, warnings)
            }
            val fitted = fitToTime(items, r, byId)
            GeneratedDay(
                name = letter(index, split.days.size) + day.name,
                colorIndex = COLOR_ORDER[index % COLOR_ORDER.size],
                weekdays = weekdays.filterIndexed { i, _ -> i % split.days.size == index }.toSet(),
                items = fitted,
                estimatedMinutes = minutes(fitted, byId),
            )
        }

        return GeneratedPlan(
            request = r,
            splitName = split.name,
            splitWhy = split.why,
            days = days,
            analysis = GoalCheck.analyze(r),
            warnings = warnings.distinct(),
        )
    }

    private val COLOR_ORDER = listOf(0, 3, 4, 1, 7, 2, 6, 5)

    /** "A · ", "B · "… na frente de cada treino do plano. */
    private fun letter(i: Int, n: Int): String {
        if (n <= 1) return ""
        return "${'A' + i} · "
    }

    // ------------------------------------------------------------------ Força

    private fun strengthDay(
        day: DayPlan,
        r: PlanRequest,
        allowed: List<Exercise>,
        allowedIds: Set<String>,
        byId: Map<String, Exercise>,
        used: HashMap<String, Int>,
        warnings: MutableList<String>,
    ): List<Planned> {
        val today = HashSet<String>()
        val out = mutableListOf<Planned>()
        var firstMain = true
        for (p in day.patterns) {
            val pattern = if (p === HINGE && r.goal == Goal.FORCA && day.patterns.none { it === DEADLIFT }) DEADLIFT else p
            val ex = pick(pattern, r, allowed, allowedIds, byId, used, today)
            if (ex == null) {
                warnings += missingWarning(pattern)
                continue
            }
            today += ex.id
            used[ex.id] = (used[ex.id] ?: 0) + 1
            val role = if (pattern.role == Role.MAIN && !firstMain) Role.COMPOUND else pattern.role
            if (pattern.role == Role.MAIN) firstMain = false
            out += Planned(ex, role, pattern.priority + focusBonus(pattern, r), pattern.region)
        }
        // Faltou equipamento para vários padrões: completa com o que der para fazer.
        for (p in FILLERS) {
            if (out.size >= 4) break
            val ex = pick(p, r, allowed, allowedIds, byId, used, today) ?: continue
            today += ex.id
            used[ex.id] = (used[ex.id] ?: 0) + 1
            out += Planned(ex, if (p.role == Role.MAIN) Role.COMPOUND else p.role, 1, p.region)
        }
        // Cardio no fim para quem quer emagrecer, definir, condicionamento ou saúde.
        if (wantsCardio(r) && out.none { it.role == Role.CARDIO }) {
            val cardio = pick(CARDIO, r, allowed, allowedIds, byId, used, today)
            if (cardio != null) {
                out += Planned(cardio, Role.CARDIO, if (r.goal == Goal.EMAGRECER || r.goal == Goal.CONDICIONAMENTO) 8 else 4, Region.OTHER)
            }
        }
        return out
    }

    private fun wantsCardio(r: PlanRequest) =
        r.goal == Goal.EMAGRECER || r.goal == Goal.RECOMPOSICAO || r.goal == Goal.CONDICIONAMENTO || r.goal == Goal.SAUDE

    private fun focusBonus(p: Pattern, r: PlanRequest): Int = if (focusOn(p.region, r)) 2 else 0

    private fun focusOn(region: Region, r: PlanRequest): Boolean =
        (r.focus == Focus.SUPERIORES && region == Region.UPPER) || (r.focus == Focus.INFERIORES && region == Region.LOWER)

    private fun missingWarning(p: Pattern): String = when (p.region) {
        Region.UPPER -> if (p.muscles.contains(Muscle.DORSAL)) {
            "Sem equipamento para exercícios de puxar (costas). Uma barra fixa de porta, um elástico ou uma fita de suspensão resolvem."
        } else {
            "Faltou equipamento para “${p.label}”; o treino ficou sem esse exercício."
        }
        else -> "Faltou equipamento para “${p.label}”; o treino ficou sem esse exercício."
    }

    /**
     * Escolhe o exercício de um padrão: primeiro a lista de preferidos (em ordem), depois qualquer
     * exercício da biblioteca que trabalhe os mesmos músculos. Evita repetir no mesmo dia e prefere o
     * que ainda não apareceu na semana. [PlanRequest.variant] troca entre as melhores opções.
     */
    private fun pick(
        p: Pattern,
        r: PlanRequest,
        allowed: List<Exercise>,
        allowedIds: Set<String>,
        byId: Map<String, Exercise>,
        used: Map<String, Int>,
        today: Set<String>,
    ): Exercise? {
        val curated = p.prefer.filter { it in allowedIds && it !in today }.mapNotNull { byId[it] }
        val extra = if (p.role == Role.CARDIO) {
            allowed.filter { it.category == Category.CARDIO && it.id !in today && it.id !in p.prefer }
        } else {
            allowed.asSequence()
                .filter { it.id !in today && it.id !in p.prefer }
                .filter { it.category == Category.MUSCULACAO || it.category == Category.CALISTENIA || it.category == Category.FUNCIONAL }
                .filter { e -> e.primary.any { it in p.muscles } }
                .filter { e -> p.mechanic == null || e.mechanic == p.mechanic }
                .filter { e -> e.tracking != Tracking.DISTANCIA_TEMPO }
                .sortedByDescending { e -> e.primary.count { it in p.muscles } * 3 + (if (e.variationOf == null) 1 else 0) }
                .toList()
        }
        var options = (curated + extra).distinctBy { it.id }
        if (options.isEmpty()) return null

        // Iniciante: máquinas e polias primeiro (mais seguras para aprender).
        if (r.experience == Experience.INICIANTE && p.role != Role.CARDIO) {
            options = options.sortedBy { if (isGuided(it)) 0 else 1 }
        }
        // Quem tem dor no joelho ou IMC alto: cardio de baixo impacto primeiro.
        if (p.role == Role.CARDIO && lowImpactCardio(r)) {
            options = options.sortedBy { if (isLowImpact(it)) 0 else 1 }
        }
        // Prefere o que ainda não foi usado na semana.
        options = options.sortedBy { used[it.id] ?: 0 }

        // Variação: escolhe entre os 3 melhores (padrões principais só entre os 2 primeiros).
        val window = if (p.role == Role.MAIN) 2 else 3
        val top = options.take(window)
        return top[Math.floorMod(r.variant + p.label.length, top.size)]
            .let { if (r.variant == 0) options.first() else it }
    }

    private fun isGuided(e: Exercise): Boolean =
        e.equipment.any { it.kind == EquipmentKind.MAQUINA || it.kind == EquipmentKind.POLIA }

    private fun lowImpactCardio(r: PlanRequest): Boolean {
        val bmi = if (r.weightKg != null && r.heightCm != null) r.weightKg / ((r.heightCm / 100.0) * (r.heightCm / 100.0)) else 0.0
        return Limitation.JOELHO in r.limitations || bmi >= 30.0 || (r.age ?: 0) >= 60
    }

    private fun isLowImpact(e: Exercise): Boolean =
        e.equipment.any { it == Equipment.BICICLETA || it == Equipment.ELIPTICO || it == Equipment.REMO_ERGOMETRO || it == Equipment.BIKE_SPINNING } ||
            e.id.startsWith("caminhada")

    // ------------------------------------------------------------------ Filtros

    /** O exercício cabe no equipamento, no nível e nas limitações da pessoa. */
    internal fun allowedFor(e: Exercise, r: PlanRequest): Boolean {
        if (!e.equipment.all { it in r.equipment || it.isNone }) return false
        val maxLevel = when (r.experience) {
            Experience.INICIANTE -> Level.INICIANTE
            Experience.INTERMEDIARIO -> Level.INTERMEDIARIO
            Experience.AVANCADO -> Level.AVANCADO
        }
        if (e.level.ordinal > maxLevel.ordinal) return false
        return r.limitations.none { blocks(it, e) }
    }

    private val KNEE_BLOCK = listOf(
        "pistol", "shrimp", "sissy", "salto", "jump", "burpee", "afundo-andando", "avanco-caminhando", "cossaco",
        "nordica", "tiros", "corrida", "trote", "corda-de-pular", "polichinelo", "sprawl", "skipping", "pliometr",
        "agachamento-com-pausa", "agachamento-frontal-barra", "zercher", "wall-ball", "thruster",
    )
    private val BACK_BLOCK = listOf(
        "levantamento-terra-convencional", "levantamento-terra-sumo", "levantamento-terra-deficit",
        "levantamento-terra-pegada-arranco", "levantamento-terra-parcial", "good-morning", "remada-curvada-barra",
        "remada-pendlay", "remada-curvada-supinada", "agachamento-livre-barra", "agachamento-com-pausa-barra",
        "agachamento-frontal-barra", "agachamento-zercher", "agachamento-box-barra", "stiff-barra",
        "desenvolvimento-militar-barra", "push-press", "kettlebell-swing-americano", "kettlebell-snatch",
        "rollout-barra", "roda-abdominal-em-pe", "man-maker", "devil-press", "remada-cavalinho", "remada-meadows",
        "hiperextensao-com-anilha", "afundo-estatico-barra", "afundo-reverso-barra", "subida-banco-barra",
        "agachamento-bulgaro-barra", "dragon-flag", "limpador",
    )
    private val SHOULDER_BLOCK = listOf(
        "desenvolvimento-militar-barra", "desenvolvimento-barra-sentado", "push-press", "z-press",
        "paralelas", "mergulho", "remada-alta", "encolhimento-barra-atras", "muscle-up", "skin-the-cat",
        "parada-de-mao", "flexao-parada", "planche", "lever", "pullover-barra-w", "barra-fixa-aberta",
        "snatch", "turkish", "bandeira", "flexao-pike", "supino-declinado",
    )
    private val WRIST_BLOCK = listOf(
        "flexao-", "prancha-mao-estendida", "burpee", "parada-de-mao", "planche", "l-sit", "rosca-punho",
        "rosca-direta-barra", "agachamento-frontal-barra", "clean", "snatch", "bear-crawl", "mountain-climber",
        "rosca-21", "sprawl", "man-maker", "devil-press", "caminhada-do-caranguejo",
    )

    private fun blocks(l: Limitation, e: Exercise): Boolean {
        val id = e.id
        return when (l) {
            Limitation.JOELHO -> e.category == Category.PLIOMETRIA || KNEE_BLOCK.any { id.contains(it) }
            Limitation.LOMBAR -> BACK_BLOCK.any { id.contains(it) }
            Limitation.OMBRO -> SHOULDER_BLOCK.any { id.contains(it) }
            Limitation.PUNHO -> WRIST_BLOCK.any { id.contains(it) } && id != "flexao-joelhos-bola-suica" &&
                !id.startsWith("flexao-lateral") && !id.startsWith("flexora")
        }
    }

    // ------------------------------------------------------------------ Mobilidade

    private fun mobilityDay(index: Int, r: PlanRequest, allowed: List<Exercise>): List<Planned> {
        val cat = if (index == 1) Category.ALONGAMENTO else Category.MOBILIDADE
        val groups = when (index) {
            0 -> listOf(MuscleGroup.GLUTEOS, MuscleGroup.COSTAS, MuscleGroup.PERNAS, MuscleGroup.CORE)
            2 -> listOf(MuscleGroup.OMBROS, MuscleGroup.PEITO, MuscleGroup.COSTAS, MuscleGroup.PESCOCO)
            else -> listOf(MuscleGroup.PEITO, MuscleGroup.OMBROS, MuscleGroup.COSTAS, MuscleGroup.CORE, MuscleGroup.PERNAS, MuscleGroup.GLUTEOS)
        }
        val pool = allowed.filter { it.category == cat }
        val rotated = pool.sortedBy { it.id }.let { list ->
            if (list.isEmpty()) list else list.drop(Math.floorMod(r.variant * 3, list.size)) + list.take(Math.floorMod(r.variant * 3, list.size))
        }
        val out = mutableListOf<Planned>()
        val target = 10
        var round = 0
        while (out.size < target && round < 4) {
            for (g in groups) {
                val e = rotated.firstOrNull { ex -> ex.primary.any { it.group == g } && out.none { it.exercise.id == ex.id } }
                if (e != null) out += Planned(e, Role.MOBILITY, 5 - round, Region.OTHER)
                if (out.size >= target) break
            }
            round++
        }
        // Um pouco de alongamento também nos dias de mobilidade, e vice-versa.
        val other = if (cat == Category.MOBILIDADE) Category.ALONGAMENTO else Category.MOBILIDADE
        allowed.filter { it.category == other && out.none { o -> o.exercise.id == it.id } }
            .sortedBy { it.id }
            .drop(Math.floorMod(r.variant + index, 5))
            .take(2)
            .forEach { out += Planned(it, Role.MOBILITY, 1, Region.OTHER) }
        return out
    }

    // ------------------------------------------------------------------ Séries e tempo

    private class Planned(val exercise: Exercise, val role: Role, val priority: Int, val region: Region)

    private data class Dose(val sets: Int, val reps: Int?, val repsMax: Int?, val seconds: Int?, val rest: Int, val warmups: Int, val note: String)

    private fun dose(p: Planned, r: PlanRequest): Dose {
        val e = p.exercise
        val beginner = r.experience == Experience.INICIANTE
        val timed = e.tracking == Tracking.TEMPO || e.tracking == Tracking.DISTANCIA_TEMPO
        val weighted = e.tracking == Tracking.REPS_PESO
        val focus = if (focusOn(p.region, r)) 1 else 0

        if (p.role == Role.CARDIO) {
            val min = when (r.goal) {
                Goal.EMAGRECER, Goal.CONDICIONAMENTO -> 20
                Goal.SAUDE -> 15
                else -> 12
            }
            val note = if (r.goal == Goal.CONDICIONAMENTO && !beginner) {
                "Alterne 1 min forte e 2 min leve. Termine com 3 min bem leves."
            } else {
                "Ritmo em que dá para falar frases curtas, sem ficar ofegante."
            }
            return Dose(1, null, null, min * 60, 0, 0, note)
        }
        if (p.role == Role.MOBILITY) {
            return if (timed) Dose(2, null, null, 30, 15, 0, "Respire fundo e não force a dor.")
            else Dose(2, 8, 10, null, 15, 0, "Movimento lento e controlado.")
        }
        if (p.role == Role.CORE || timed) {
            return if (timed) Dose(3, null, null, if (beginner) 30 else 40, 45, 0, "")
            else Dose(3, 12, 15, null, 45, 0, "")
        }

        var d = when (r.goal) {
            Goal.FORCA -> when (p.role) {
                Role.MAIN -> Dose(if (beginner) 4 else 5, if (beginner) 5 else 3, if (beginner) 6 else 5, null, 180, 2,
                    "Carga pesada com técnica perfeita. Descanse o tempo todo.")
                Role.COMPOUND -> Dose(4, 5, 8, null, 150, 1, "")
                else -> Dose(3, 8, 12, null, 75, 0, "")
            }
            Goal.HIPERTROFIA -> when (p.role) {
                Role.MAIN -> Dose(4, 6, 10, null, 120, 2, "Pare 1 ou 2 repetições antes da falha.")
                Role.COMPOUND -> Dose(3, 8, 12, null, 90, 0, "")
                else -> Dose(3, 10, 15, null, 60, 0, "")
            }
            Goal.RECOMPOSICAO -> when (p.role) {
                Role.MAIN -> Dose(4, 6, 10, null, 120, 1, "Mantenha as cargas altas: é o que protege os músculos no déficit.")
                Role.COMPOUND -> Dose(3, 8, 12, null, 90, 0, "")
                else -> Dose(3, 12, 15, null, 60, 0, "")
            }
            Goal.EMAGRECER -> when (p.role) {
                Role.MAIN -> Dose(3, 8, 12, null, 90, 1, "Carga desafiadora mesmo no déficit: é o que protege os músculos.")
                Role.COMPOUND -> Dose(3, 10, 12, null, 60, 0, "")
                else -> Dose(3, 12, 15, null, 45, 0, "")
            }
            Goal.CONDICIONAMENTO -> when (p.role) {
                Role.MAIN -> Dose(3, 10, 12, null, 60, 1, "")
                Role.COMPOUND -> Dose(3, 12, 15, null, 45, 0, "")
                else -> Dose(2, 15, 20, null, 30, 0, "")
            }
            else -> when (p.role) { // SAUDE
                Role.MAIN -> Dose(3, 8, 12, null, 90, 1, "Deixe 2 ou 3 repetições na reserva.")
                Role.COMPOUND -> Dose(3, 10, 12, null, 75, 0, "")
                else -> Dose(2, 12, 15, null, 60, 0, "")
            }
        }
        if (beginner && r.goal != Goal.FORCA) d = d.copy(sets = if (d.sets >= 4) d.sets - 1 else d.sets, warmups = d.warmups.coerceAtMost(1))
        if (!weighted) {
            // Peso do corpo: faixa mais alta e sem aquecimento com carga.
            d = if (r.goal == Goal.FORCA) {
                d.copy(reps = 5, repsMax = 8, warmups = 0, note = "Se passar de 8 repetições fácil, use uma versão mais difícil ou acrescente carga.")
            } else {
                d.copy(reps = (d.reps ?: 10).coerceAtLeast(8), repsMax = ((d.repsMax ?: 12) + 3).coerceAtMost(25), warmups = 0)
            }
        }
        return d.copy(sets = (d.sets + focus).coerceAtMost(5))
    }

    private fun toItem(p: Planned, d: Dose, group: Int?): WorkoutItem {
        val sets = buildList {
            repeat(d.warmups) { i ->
                add(PlannedSet(type = SetType.AQUECIMENTO, reps = if (i == 0 && d.warmups > 1) 12 else 8))
            }
            repeat(d.sets) { add(PlannedSet(reps = d.reps, repsMax = d.repsMax, seconds = d.seconds)) }
        }
        val notes = listOf(
            d.note,
            if (d.warmups > 0) "Comece com ${if (d.warmups == 1) "1 série leve" else "${d.warmups} séries leves"} de aquecimento." else "",
        ).filter { it.isNotBlank() }.joinToString(" ")
        return WorkoutItem(
            id = newId(),
            exerciseId = p.exercise.id,
            sets = sets,
            restSec = d.rest,
            notes = notes,
            supersetGroup = group,
        )
    }

    /** Converte para itens e corta (ou encurta) até caber nos minutos escolhidos. */
    private fun fitToTime(planned: List<Planned>, r: PlanRequest, byId: Map<String, Exercise>): List<WorkoutItem> {
        val budget = (r.minutes - WARMUP_MIN).coerceAtLeast(15) * 60
        val list = planned.toMutableList()
        val doses = HashMap<Planned, Dose>()
        list.forEach { doses[it] = dose(it, r) }

        fun items(): List<WorkoutItem> = build(list, doses, r)
        fun total(): Int = items().sumOf { seconds(it, byId) }

        // 1) Cardio encurta (até 15 min para emagrecer/fôlego, 10 nos outros) antes de cortar exercícios de força.
        while (total() > budget) {
            val cardio = list.firstOrNull { it.role == Role.CARDIO }
            val cd = cardio?.let { doses[it] }
            val floor = if (r.goal == Goal.EMAGRECER || r.goal == Goal.CONDICIONAMENTO) 900 else 600
            if (cardio != null && cd != null && (cd.seconds ?: 0) > floor) {
                doses[cardio] = cd.copy(seconds = (cd.seconds!! - 300).coerceAtLeast(floor))
                continue
            }
            // 2) Corta o de menor prioridade (mantém pelo menos 3).
            if (list.size > 3) {
                val victim = list.withIndex().minByOrNull { (i, p) -> p.priority * 100 - i }!!.value
                list.remove(victim)
                continue
            }
            // 3) Tira uma série de cada (mínimo 2).
            var changed = false
            for (p in list) {
                val d = doses[p]!!
                if (d.sets > 2) { doses[p] = d.copy(sets = d.sets - 1); changed = true }
                else if (d.warmups > 0) { doses[p] = d.copy(warmups = d.warmups - 1); changed = true }
            }
            if (!changed) break
        }
        // Sobrou bastante tempo: mais uma série nos compostos.
        if (r.goal != Goal.MOBILIDADE) {
            for (p in list.filter { it.role == Role.MAIN || it.role == Role.COMPOUND }) {
                val d = doses[p]!!
                if (d.sets >= 5) continue
                doses[p] = d.copy(sets = d.sets + 1)
                if (total() > budget * 0.95) doses[p] = d
            }
        }
        return items()
    }

    /** Ordem final e bi-sets: isolados vizinhos viram bi-set quando o objetivo pede ritmo ou o tempo é curto. */
    private fun build(list: List<Planned>, doses: Map<Planned, Dose>, r: PlanRequest): List<WorkoutItem> {
        val ordered = list.sortedWith(compareBy({ roleRank(it.role) }, { list.indexOf(it) }))
        val pairIsolations = r.goal == Goal.EMAGRECER || r.goal == Goal.CONDICIONAMENTO || r.minutes <= 45
        var group = 0
        val out = mutableListOf<WorkoutItem>()
        var i = 0
        while (i < ordered.size) {
            val p = ordered[i]
            val next = ordered.getOrNull(i + 1)
            if (pairIsolations && p.role == Role.ISOLATION && next != null && next.role == Role.ISOLATION) {
                group++
                out += toItem(p, doses.getValue(p).copy(rest = 0), group)
                out += toItem(next, doses.getValue(next), group)
                i += 2
            } else {
                out += toItem(p, doses.getValue(p), null)
                i++
            }
        }
        return out
    }

    private fun roleRank(r: Role) = when (r) {
        Role.MOBILITY -> 0
        Role.MAIN -> 1
        Role.COMPOUND -> 2
        Role.ISOLATION -> 3
        Role.CORE -> 4
        Role.CARDIO -> 5
    }

    private const val WARMUP_MIN = 5

    /** Tempo estimado de um item: execução de cada série + descanso + 1 min para trocar de aparelho. */
    private fun seconds(item: WorkoutItem, byId: Map<String, Exercise>): Int {
        val e = byId[item.exerciseId]
        val per = item.sets.sumOf { s ->
            val work = s.seconds ?: (((s.reps ?: 10) + (s.repsMax ?: s.reps ?: 10)) / 2 * 3 + 5).let { reps ->
                if (e?.unilateral == true) reps * 2 else reps
            }
            work + if (s.type == SetType.AQUECIMENTO) 45 else item.restSec
        }
        return per + 60
    }

    private fun minutes(items: List<WorkoutItem>, byId: Map<String, Exercise>): Int =
        WARMUP_MIN + (items.sumOf { seconds(it, byId) } + 59) / 60
}

/** Começo das notas dos treinos salvos pelo "Treino sob medida" (o Início usa para achar o plano). */
const val TAILORED_NOTES_PREFIX = "Treino sob medida"
