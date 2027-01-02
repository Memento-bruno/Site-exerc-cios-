package br.com.rumoaos5km.domain.plan

import br.com.rumoaos5km.kmp.format
import br.com.rumoaos5km.kmp.Math
import br.com.rumoaos5km.kmp.lowercase
import br.com.rumoaos5km.kmp.uppercase
import br.com.rumoaos5km.data.model.Sex
import br.com.rumoaos5km.kmp.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

/** Quão realista é o prazo pedido. */
enum class Feasibility(val label: String) {
    REALISTA("Prazo realista"),
    PUXADO("Prazo puxado"),
    IRREAL("Prazo curto demais"),
    NAO_RECOMENDADO("Meta não recomendada"),
}

/** Uma fase do plano no tempo ("Semanas 1–3: adaptação"). */
data class PlanPhase(val title: String, val text: String)

/** Leitura da meta: se o prazo é realista, quanto comer e o que esperar. */
data class GoalAnalysis(
    val feasibility: Feasibility,
    val headline: String,
    val details: List<String>,
    /** Prazo sugerido quando o pedido não é realista (null = manter o da pessoa). */
    val suggestedWeeks: Int? = null,
    /** Peso-alvo sugerido quando o pedido não é saudável. */
    val suggestedTargetKg: Double? = null,
    /** Mudança de peso por semana que o plano pressupõe (negativa = perder). */
    val weeklyChangeKg: Double? = null,
    /** Calorias por dia para seguir o plano (estimativa). */
    val kcalPerDay: Int? = null,
    /** Gasto estimado por dia, sem dieta (Mifflin-St Jeor × atividade). */
    val maintenanceKcal: Int? = null,
    /** Proteína por dia, em gramas. */
    val proteinG: IntRange? = null,
    val bmi: Double? = null,
    val phases: List<PlanPhase> = emptyList(),
)

/**
 * Regras de segurança e de realismo da meta. Referências usadas:
 * - perda de peso segura: 0,5–1% do peso por semana (ACSM; acima disso perde-se mais músculo);
 * - ganho de massa por mês: iniciante 1–1,5%, intermediário 0,5–1%, avançado 0,25–0,5% do peso (Aragon);
 * - 7.700 kcal ≈ 1 kg de gordura; gasto basal de Mifflin-St Jeor;
 * - proteína de 1,6 a 2,2 g/kg para quem treina força (ISSN);
 * - IMC abaixo de 18,5 é baixo peso (OMS).
 */
object GoalCheck {
    private const val KCAL_PER_KG = 7700.0
    private const val SAFE_LOSS_PCT = 0.010
    private const val GOOD_LOSS_PCT = 0.0075
    private const val RECOMP_LOSS_PCT = 0.005
    private const val MIN_BMI = 18.5

    fun analyze(r: PlanRequest): GoalAnalysis {
        val w = r.weightKg
        val h = r.heightCm
        val bmi = if (w != null && h != null && h > 0) w / ((h / 100.0) * (h / 100.0)) else null
        val maintenance = maintenanceKcal(r)
        val details = mutableListOf<String>()

        val base = when {
            r.goal.usesTargetWeight && w != null && r.targetWeightKg != null ->
                weightGoal(r, w, r.targetWeightKg, bmi, maintenance)
            r.goal == Goal.HIPERTROFIA -> gainWithoutTarget(r, w, maintenance)
            r.goal == Goal.EMAGRECER -> lossWithoutTarget(r, w, maintenance)
            r.goal == Goal.RECOMPOSICAO -> recompWithoutTarget(r, w, maintenance)
            else -> timeGoal(r)
        }
        details += base.details

        // Avisos que valem para qualquer objetivo.
        if (r.experience == Experience.INICIANTE && r.daysPerWeek >= 5) {
            details += "Começando agora, 3 ou 4 dias por semana já dão ótimo resultado. Mais que isso aumenta o risco de dor e de desistir."
        }
        val weeklyMinutes = r.daysPerWeek * r.minutes
        if (r.goal == Goal.SAUDE && weeklyMinutes < 150) {
            details += "A OMS recomenda pelo menos 150 minutos de atividade moderada por semana. Some caminhadas nos outros dias."
        }
        if ((r.age ?: 0) >= 60 || (bmi ?: 0.0) >= 35.0) {
            details += "Passe por uma avaliação médica antes de começar e suba as cargas devagar."
        }
        r.limitations.forEach { details += "${it.label}: ${it.advice}" }

        val protein = w?.let { proteinRange(r.goal, it) }
        return base.copy(
            details = details,
            maintenanceKcal = maintenance,
            proteinG = protein,
            bmi = bmi,
            phases = phases(r),
        )
    }

    // ------------------------------------------------------------------ Metas de peso

    private fun weightGoal(r: PlanRequest, w: Double, target: Double, bmi: Double?, maintenance: Int?): GoalAnalysis {
        val diff = target - w
        val weeks = r.weeks.coerceAtLeast(1)
        val h = r.heightCm
        val minHealthy = h?.let { MIN_BMI * (it / 100.0) * (it / 100.0) }

        if (abs(diff) < 0.5) {
            return when (r.goal) {
                Goal.EMAGRECER -> lossWithoutTarget(r, w, maintenance)
                else -> recompWithoutTarget(r, w, maintenance)
            }
        }

        // Meta abaixo do peso saudável: não recomenda e sugere o mínimo.
        if (diff < 0 && minHealthy != null && target < minHealthy) {
            val suggested = ceil(minHealthy).coerceAtMost(w)
            return GoalAnalysis(
                feasibility = Feasibility.NAO_RECOMENDADO,
                headline = "${kg(target)} fica abaixo do peso saudável para a sua altura",
                details = listOf(
                    "Com ${h} cm, abaixo de ${kg(minHealthy)} o IMC passa de 18,5, que é baixo peso. " +
                        "Sugerimos mirar em ${kg(suggested)} ou mais.",
                ),
                suggestedTargetKg = suggested,
            )
        }

        if (diff < 0) {
            // Perder peso.
            val loss = -diff
            val perWeek = loss / weeks
            val safe = w * if (r.goal == Goal.RECOMPOSICAO) RECOMP_LOSS_PCT else SAFE_LOSS_PCT
            val good = w * if (r.goal == Goal.RECOMPOSICAO) RECOMP_LOSS_PCT else GOOD_LOSS_PCT
            val okWeeks = ceil(loss / good).toInt()
            return when {
                perWeek > safe -> {
                    val rate = good
                    GoalAnalysis(
                        feasibility = Feasibility.IRREAL,
                        headline = "Perder ${kg(loss)} em ${weeksText(weeks)} é rápido demais",
                        details = listOf(
                            "Seria ${kg(perWeek)} por semana. O seguro é até ${kg(safe)} (1% do seu peso); acima disso você perde músculo junto e o peso volta fácil.",
                            "Num ritmo saudável de ${kg(good)} por semana, você chega lá em ${weeksText(okWeeks)}.",
                        ),
                        suggestedWeeks = okWeeks,
                        weeklyChangeKg = -rate,
                        kcalPerDay = dietKcal(r, maintenance, -rate),
                    )
                }
                perWeek > good -> GoalAnalysis(
                    feasibility = Feasibility.PUXADO,
                    headline = "Dá para chegar, mas o prazo é puxado",
                    details = listOf(
                        "São ${kg(perWeek)} por semana, perto do limite seguro de ${kg(safe)}. Exige dieta certinha todos os dias.",
                        "Com ${weeksText(okWeeks)}, o ritmo fica mais confortável e protege os músculos.",
                    ),
                    suggestedWeeks = okWeeks,
                    weeklyChangeKg = -perWeek,
                    kcalPerDay = dietKcal(r, maintenance, -perWeek),
                )
                else -> GoalAnalysis(
                    feasibility = Feasibility.REALISTA,
                    headline = "Perder ${kg(loss)} em ${weeksText(weeks)} é um ritmo saudável",
                    details = listOf("São cerca de ${kg(perWeek)} por semana. Pese-se sempre no mesmo horário e olhe a média da semana, não o dia."),
                    weeklyChangeKg = -perWeek,
                    kcalPerDay = dietKcal(r, maintenance, -perWeek),
                )
            }
        }

        // Ganhar peso.
        val gain = diff
        if (r.goal != Goal.HIPERTROFIA) {
            return GoalAnalysis(
                feasibility = Feasibility.PUXADO,
                headline = "Para subir ${kg(gain)}, o objetivo certo é ganhar massa",
                details = listOf("Com o objetivo “${r.goal.label}”, o peso tende a ficar igual ou cair. Se quer ganhar peso, escolha “Ganhar massa muscular”."),
            )
        }
        val perWeek = gain / weeks
        val (lo, hi) = monthlyGainPct(r.experience)
        val maxWeek = w * hi / 4.33
        val goodWeek = w * (lo + hi) / 2 / 4.33
        val okWeeks = ceil(gain / goodWeek).toInt()
        return when {
            perWeek > maxWeek -> GoalAnalysis(
                feasibility = Feasibility.IRREAL,
                headline = "Ganhar ${kg(gain)} de músculo em ${weeksText(weeks)} não é possível",
                details = listOf(
                    "Seria ${kg(perWeek)} por semana. ${r.experience.label} ganha no máximo uns ${kg(maxWeek)} por semana; o resto viraria gordura.",
                    "Num ritmo de ganho limpo, conte com ${weeksText(okWeeks)}.",
                ),
                suggestedWeeks = okWeeks,
                weeklyChangeKg = goodWeek,
                kcalPerDay = dietKcal(r, maintenance, goodWeek),
            )
            perWeek > goodWeek -> GoalAnalysis(
                feasibility = Feasibility.PUXADO,
                headline = "Possível, mas no limite",
                details = listOf(
                    "São ${kg(perWeek)} por semana, no teto do que dá para ganhar de músculo. Treine pesado, durma bem e coma proteína todos os dias.",
                    "Com ${weeksText(okWeeks)} o ganho fica mais limpo (menos gordura).",
                ),
                suggestedWeeks = okWeeks,
                weeklyChangeKg = perWeek,
                kcalPerDay = dietKcal(r, maintenance, perWeek),
            )
            else -> GoalAnalysis(
                feasibility = Feasibility.REALISTA,
                headline = "Ganhar ${kg(gain)} em ${weeksText(weeks)} é realista",
                details = listOf("São cerca de ${kg(perWeek)} por semana. Se a balança subir mais rápido que isso, tire um pouco de comida."),
                weeklyChangeKg = perWeek,
                kcalPerDay = dietKcal(r, maintenance, perWeek),
            )
        }
    }

    private fun gainWithoutTarget(r: PlanRequest, w: Double?, maintenance: Int?): GoalAnalysis {
        val (lo, hi) = monthlyGainPct(r.experience)
        val months = r.weeks / 4.33
        val text = if (w != null) {
            val a = w * lo * months
            val b = w * hi * months
            "Em ${weeksText(r.weeks)}, ${r.experience.label.lowercase(Locale.ROOT)} costuma ganhar de ${kg(a)} a ${kg(b)} de peso, a maior parte músculo, se comer um pouco acima do gasto."
        } else {
            "Informe seu peso para ver quanto dá para ganhar nesse prazo."
        }
        val perWeek = w?.let { it * (lo + hi) / 2 / 4.33 }
        return GoalAnalysis(
            feasibility = if (r.weeks < 8) Feasibility.PUXADO else Feasibility.REALISTA,
            headline = if (r.weeks < 8) "Em menos de 8 semanas a mudança no espelho é pequena" else "Prazo bom para ver músculo novo",
            details = listOfNotNull(text, if (r.weeks < 8) "Músculo leva tempo: planeje pelo menos 12 semanas." else null),
            suggestedWeeks = if (r.weeks < 8) 12 else null,
            weeklyChangeKg = perWeek,
            kcalPerDay = perWeek?.let { dietKcal(r, maintenance, it) },
        )
    }

    private fun lossWithoutTarget(r: PlanRequest, w: Double?, maintenance: Int?): GoalAnalysis {
        val perWeek = w?.let { it * GOOD_LOSS_PCT }
        val details = if (perWeek != null) {
            listOf("Num ritmo saudável (${kg(perWeek)} por semana), em ${weeksText(r.weeks)} dá para perder uns ${kg(perWeek * r.weeks)}.")
        } else {
            listOf("Informe seu peso para ver quanto dá para perder nesse prazo.")
        }
        return GoalAnalysis(
            feasibility = Feasibility.REALISTA,
            headline = "Treino de força + cardio + leve déficit de calorias",
            details = details,
            weeklyChangeKg = perWeek?.let { -it },
            kcalPerDay = perWeek?.let { dietKcal(r, maintenance, -it) },
        )
    }

    private fun recompWithoutTarget(r: PlanRequest, w: Double?, maintenance: Int?): GoalAnalysis {
        val kcal = maintenance?.let { max(it - 300, floorKcal(r)) }
        return GoalAnalysis(
            feasibility = if (r.weeks < 8) Feasibility.PUXADO else Feasibility.REALISTA,
            headline = if (r.weeks < 8) "Definição aparece de verdade depois de 8 a 12 semanas" else "Prazo bom para definir",
            details = listOf(
                "O peso muda pouco: a medida da cintura e as fotos mostram melhor o progresso que a balança.",
            ),
            suggestedWeeks = if (r.weeks < 8) 12 else null,
            weeklyChangeKg = w?.let { -it * 0.0025 },
            kcalPerDay = kcal,
        )
    }

    // ------------------------------------------------------------------ Metas sem peso

    private fun timeGoal(r: PlanRequest): GoalAnalysis {
        val (minWeeks, good, text) = when (r.goal) {
            Goal.FORCA -> Triple(
                6, 12,
                "Nas primeiras semanas a força sobe rápido porque o corpo aprende o movimento. Depois, contam carga pesada, descanso longo e constância.",
            )
            Goal.CONDICIONAMENTO -> Triple(
                4, 8,
                "Em 4 a 8 semanas de cardio e circuitos o fôlego melhora bem. Aumente o tempo ou o ritmo do cardio a cada semana.",
            )
            Goal.MOBILIDADE -> Triple(
                4, 8,
                "A flexibilidade melhora com frequência: alongar um pouco quase todo dia rende mais que uma sessão longa por semana.",
            )
            else -> Triple(
                4, 12,
                "Depois de 4 semanas a disposição e o sono costumam melhorar. Constância vale mais que intensidade.",
            )
        }
        val short = r.weeks < minWeeks
        return GoalAnalysis(
            feasibility = if (short) Feasibility.PUXADO else Feasibility.REALISTA,
            headline = if (short) "${weeksText(r.weeks)} é pouco tempo para esse objetivo" else "Prazo realista",
            details = listOfNotNull(text, if (short) "Sugerimos pelo menos ${weeksText(good)}." else null),
            suggestedWeeks = if (short) good else null,
        )
    }

    // ------------------------------------------------------------------ Contas

    /** Gasto diário: Mifflin-St Jeor × fator de atividade pelos dias de treino. Null sem peso e altura. */
    fun maintenanceKcal(r: PlanRequest): Int? {
        val w = r.weightKg ?: return null
        val h = r.heightCm ?: return null
        val age = r.age ?: 30
        val sexTerm = when (r.sex) {
            Sex.MASCULINO -> 5.0
            Sex.FEMININO -> -161.0
            null -> -78.0
        }
        val bmr = 10 * w + 6.25 * h - 5 * age + sexTerm
        val factor = when (r.daysPerWeek) {
            2 -> 1.375
            3 -> 1.45
            4 -> 1.5
            5 -> 1.55
            else -> 1.6
        }
        return (bmr * factor).roundToInt()
    }

    private fun floorKcal(r: PlanRequest): Int = if (r.sex == Sex.MASCULINO) 1500 else 1200

    /** Calorias por dia para mudar [perWeekKg] por semana, nunca abaixo do piso seguro. */
    private fun dietKcal(r: PlanRequest, maintenance: Int?, perWeekKg: Double): Int? {
        maintenance ?: return null
        val delta = perWeekKg * KCAL_PER_KG / 7.0
        val raw = maintenance + delta.coerceIn(-1000.0, 500.0)
        return (max(raw, floorKcal(r).toDouble()) / 10).roundToInt() * 10
    }

    private fun proteinRange(goal: Goal, w: Double): IntRange = when (goal) {
        Goal.EMAGRECER, Goal.RECOMPOSICAO -> (w * 1.8).roundToInt()..(w * 2.2).roundToInt()
        Goal.HIPERTROFIA, Goal.FORCA -> (w * 1.6).roundToInt()..(w * 2.2).roundToInt()
        else -> (w * 1.2).roundToInt()..(w * 1.6).roundToInt()
    }

    /** % do peso por mês que dá para ganhar de massa (mín, máx). */
    private fun monthlyGainPct(e: Experience): Pair<Double, Double> = when (e) {
        Experience.INICIANTE -> 0.010 to 0.015
        Experience.INTERMEDIARIO -> 0.005 to 0.010
        Experience.AVANCADO -> 0.0025 to 0.005
    }

    // ------------------------------------------------------------------ Fases

    /** Linha do tempo: adaptação, blocos de progressão com semana leve, reavaliação. */
    fun phases(r: PlanRequest): List<PlanPhase> {
        val total = r.weeks.coerceAtLeast(1)
        val out = mutableListOf<PlanPhase>()
        val adapt = when {
            total <= 3 -> total
            r.experience == Experience.INICIANTE -> 3
            else -> 1
        }
        out += PlanPhase(
            if (adapt == 1) "Semana 1 · Adaptação" else "Semanas 1–$adapt · Adaptação",
            if (r.goal == Goal.MOBILIDADE) {
                "Vá só até sentir o músculo alongar, sem dor. Respire devagar em cada posição."
            } else if (r.experience == Experience.INICIANTE) {
                "Cargas leves para aprender cada movimento. Termine as séries sentindo que faria mais 3 repetições."
            } else {
                "Ache as cargas de cada exercício deixando 2 repetições na reserva."
            },
        )
        var week = adapt + 1
        val block = if (r.experience == Experience.AVANCADO) 4 else 5
        // A última semana é a da reavaliação.
        val lastTraining = total - 1
        while (week <= lastTraining) {
            val end = (week + block - 1).coerceAtMost(lastTraining)
            val last = end == lastTraining
            if (end - week >= 1 && !last && r.goal != Goal.MOBILIDADE) {
                out += PlanPhase(
                    "Semanas $week–${end - 1} · Progressão",
                    progressionText(r.goal),
                )
                out += PlanPhase(
                    "Semana $end · Semana leve",
                    "Metade das séries com as mesmas cargas. O corpo se recupera e volta mais forte.",
                )
            } else {
                out += PlanPhase(
                    if (week == end) "Semana $week · Progressão" else "Semanas $week–$end · Progressão",
                    progressionText(r.goal),
                )
            }
            week = end + 1
        }
        if (total > adapt) out += PlanPhase(
            "Semana $total · Reavaliação",
            "Pese-se, meça a cintura e tire fotos. Depois, refaça o questionário para gerar o próximo ciclo.",
        )
        return out
    }

    private fun progressionText(goal: Goal): String = when (goal) {
        Goal.FORCA -> "Suba a carga sempre que completar todas as repetições com boa técnica. O app sugere o próximo peso."
        Goal.EMAGRECER, Goal.CONDICIONAMENTO -> "Descanse um pouco menos ou acrescente minutos de cardio a cada semana, mantendo a carga."
        Goal.MOBILIDADE -> "Segure cada posição alguns segundos a mais e vá um pouco mais fundo, sem dor."
        else -> "Quando fizer o topo da faixa de repetições em todas as séries, suba a carga. O app sugere o próximo peso."
    }

    // ------------------------------------------------------------------ Texto

    /** "1,5 kg", "72 kg". */
    fun kg(v: Double): String {
        val r = (v * 10).roundToInt() / 10.0
        val s = if (r == Math.floor(r)) r.toLong().toString() else String.format(Locale.ROOT, "%.1f", r).replace('.', ',')
        return "$s kg"
    }

    fun weeksText(w: Int): String = if (w == 1) "1 semana" else "$w semanas"
}
