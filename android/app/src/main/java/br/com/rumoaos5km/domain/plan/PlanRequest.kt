package br.com.rumoaos5km.domain.plan

import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.model.Sex

/** O que a pessoa quer alcançar. */
enum class Goal(val label: String, val description: String) {
    HIPERTROFIA("Ganhar massa muscular", "Músculos maiores, com ganho de peso controlado."),
    EMAGRECER("Emagrecer", "Perder gordura mantendo os músculos."),
    RECOMPOSICAO("Definir", "Perder gordura e ganhar músculo ao mesmo tempo, peso quase igual."),
    FORCA("Ficar mais forte", "Levantar mais peso nos exercícios básicos."),
    CONDICIONAMENTO("Condicionamento e fôlego", "Cansar menos, aguentar mais tempo e mais ritmo."),
    SAUDE("Saúde e bem-estar", "Treinar para viver melhor: postura, disposição, coração."),
    MOBILIDADE("Flexibilidade e mobilidade", "Soltar o corpo, alcançar mais longe, menos rigidez."),
    ;

    /** Objetivos em que um peso-alvo faz sentido. */
    val usesTargetWeight: Boolean get() = this == HIPERTROFIA || this == EMAGRECER || this == RECOMPOSICAO
}

enum class Experience(val label: String, val description: String) {
    INICIANTE("Iniciante", "Comecei agora ou fiquei mais de 6 meses parado."),
    INTERMEDIARIO("Intermediário", "Treino há 6 meses a 2 anos, sem parar."),
    AVANCADO("Avançado", "Mais de 2 anos de treino com regularidade."),
}

/** Região que a pessoa quer priorizar. */
enum class Focus(val label: String) {
    EQUILIBRADO("Corpo todo por igual"),
    SUPERIORES("Mais parte de cima"),
    INFERIORES("Mais pernas e glúteos"),
}

/** Dores ou limitações que tiram exercícios de risco do treino. */
enum class Limitation(val label: String, val advice: String) {
    JOELHO("Joelho", "Sem saltos, corrida e agachamentos profundos de uma perna só. O cardio fica na bike ou no elíptico."),
    LOMBAR("Lombar", "Sem levantamento terra pesado, bom-dia e agachamento com barra nas costas. Prioriza máquinas com apoio."),
    OMBRO("Ombro", "Sem desenvolvimento com barra, mergulho nas paralelas, remada alta e exercícios acima da cabeça com barra."),
    PUNHO("Punho", "Sem flexões apoiadas na mão, rosca com barra reta e posições em que o punho carrega o corpo."),
}

/** Onde a pessoa vai treinar. */
enum class EquipmentPreset(val label: String, val description: String) {
    ACADEMIA_COMPLETA("Academia completa", "Todos os aparelhos, pesos livres e cardio."),
    MINHA_ACADEMIA("Minha academia", "Só o que está marcado em Perfil › Minha academia."),
    CASA_HALTERES("Em casa, com halteres", "Halteres, colchonete e uma cadeira ou banco firme."),
    CASA_CORPO("Em casa, só o corpo", "Peso do corpo, colchonete e uma cadeira firme."),
    ;

    /** Equipamentos do conjunto. [myGym] é o que a pessoa marcou no perfil (vazio = tudo). */
    fun equipment(myGym: Set<Equipment>): Set<Equipment> = when (this) {
        ACADEMIA_COMPLETA -> Equipment.entries.toSet()
        MINHA_ACADEMIA -> if (myGym.isEmpty()) Equipment.entries.toSet() else myGym + Equipment.PESO_CORPORAL
        CASA_HALTERES -> setOf(Equipment.PESO_CORPORAL, Equipment.COLCHONETE, Equipment.BANCO_RETO, Equipment.HALTER)
        CASA_CORPO -> setOf(Equipment.PESO_CORPORAL, Equipment.COLCHONETE, Equipment.BANCO_RETO)
    }
}

/** Respostas do questionário "Treino sob medida". */
data class PlanRequest(
    val goal: Goal = Goal.HIPERTROFIA,
    val experience: Experience = Experience.INICIANTE,
    val focus: Focus = Focus.EQUILIBRADO,
    /** Dias da semana escolhidos (1 = segunda … 7 = domingo). O tamanho é a frequência. */
    val weekdays: Set<Int> = setOf(1, 3, 5),
    /** Minutos por treino, contando aquecimento. */
    val minutes: Int = 60,
    val preset: EquipmentPreset = EquipmentPreset.ACADEMIA_COMPLETA,
    /** Equipamentos efetivos (já resolvidos a partir do [preset]). */
    val equipment: Set<Equipment> = Equipment.entries.toSet(),
    val limitations: Set<Limitation> = emptySet(),
    val weightKg: Double? = null,
    val heightCm: Int? = null,
    val sex: Sex? = null,
    val age: Int? = null,
    /** Peso que quer alcançar (só nos objetivos de peso). Null = sem peso-alvo. */
    val targetWeightKg: Double? = null,
    /** Em quantas semanas quer chegar lá. */
    val weeks: Int = 12,
    /** Muda as escolhas de exercício para gerar outra versão do mesmo plano. */
    val variant: Int = 0,
) {
    val daysPerWeek: Int get() = weekdays.size.coerceIn(MIN_DAYS, MAX_DAYS)

    companion object {
        const val MIN_DAYS = 2
        const val MAX_DAYS = 6
        val MINUTE_OPTIONS = listOf(30, 45, 60, 75, 90)

        /** Dias espalhados na semana para cada frequência (descanso entre eles quando dá). */
        fun defaultWeekdays(days: Int): Set<Int> = when (days.coerceIn(MIN_DAYS, MAX_DAYS)) {
            2 -> setOf(2, 5)
            3 -> setOf(1, 3, 5)
            4 -> setOf(1, 2, 4, 5)
            5 -> setOf(1, 2, 3, 4, 5)
            else -> setOf(1, 2, 3, 4, 5, 6)
        }
    }
}
