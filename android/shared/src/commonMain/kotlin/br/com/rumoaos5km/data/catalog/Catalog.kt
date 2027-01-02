package br.com.rumoaos5km.data.catalog

/**
 * Vocabulário fixo da biblioteca de exercícios. Os arquivos JSON em `composeResources/files/exercicios/`
 * citam estes nomes (ex.: "PEITORAL", "HALTER"). Ao mudar um nome aqui, rode
 * `python3 scripts/validate_exercises.py` para conferir os JSON.
 */

/** Lado do corpo onde o músculo aparece no mapa muscular. */
enum class BodySide { FRENTE, COSTAS }

/** Grupo usado nos filtros da biblioteca. */
enum class MuscleGroup(val label: String) {
    PEITO("Peito"),
    COSTAS("Costas"),
    OMBROS("Ombros"),
    BRACOS("Braços"),
    CORE("Core"),
    PERNAS("Pernas"),
    GLUTEOS("Glúteos"),
    PESCOCO("Pescoço"),
}

enum class Muscle(val label: String, val group: MuscleGroup, val side: BodySide) {
    PEITORAL_SUPERIOR("Peitoral superior", MuscleGroup.PEITO, BodySide.FRENTE),
    PEITORAL("Peitoral maior", MuscleGroup.PEITO, BodySide.FRENTE),
    SERRATIL("Serrátil anterior", MuscleGroup.PEITO, BodySide.FRENTE),
    DELTOIDE_ANTERIOR("Deltoide anterior", MuscleGroup.OMBROS, BodySide.FRENTE),
    DELTOIDE_LATERAL("Deltoide lateral", MuscleGroup.OMBROS, BodySide.FRENTE),
    DELTOIDE_POSTERIOR("Deltoide posterior", MuscleGroup.OMBROS, BodySide.COSTAS),
    MANGUITO_ROTADOR("Manguito rotador", MuscleGroup.OMBROS, BodySide.COSTAS),
    TRAPEZIO("Trapézio", MuscleGroup.COSTAS, BodySide.COSTAS),
    DORSAL("Grande dorsal", MuscleGroup.COSTAS, BodySide.COSTAS),
    ROMBOIDES("Romboides", MuscleGroup.COSTAS, BodySide.COSTAS),
    LOMBAR("Lombar (eretores)", MuscleGroup.COSTAS, BodySide.COSTAS),
    BICEPS("Bíceps", MuscleGroup.BRACOS, BodySide.FRENTE),
    BRAQUIAL("Braquial", MuscleGroup.BRACOS, BodySide.FRENTE),
    TRICEPS("Tríceps", MuscleGroup.BRACOS, BodySide.COSTAS),
    ANTEBRACO("Antebraço", MuscleGroup.BRACOS, BodySide.FRENTE),
    ABDOMEN("Reto abdominal", MuscleGroup.CORE, BodySide.FRENTE),
    OBLIQUOS("Oblíquos", MuscleGroup.CORE, BodySide.FRENTE),
    TRANSVERSO("Transverso do abdômen", MuscleGroup.CORE, BodySide.FRENTE),
    FLEXORES_QUADRIL("Flexores do quadril", MuscleGroup.PERNAS, BodySide.FRENTE),
    QUADRICEPS("Quadríceps", MuscleGroup.PERNAS, BodySide.FRENTE),
    ADUTORES("Adutores", MuscleGroup.PERNAS, BodySide.FRENTE),
    ABDUTORES("Abdutores", MuscleGroup.GLUTEOS, BodySide.COSTAS),
    POSTERIORES("Posteriores da coxa", MuscleGroup.PERNAS, BodySide.COSTAS),
    GLUTEO_MAXIMO("Glúteo máximo", MuscleGroup.GLUTEOS, BodySide.COSTAS),
    GLUTEO_MEDIO("Glúteo médio", MuscleGroup.GLUTEOS, BodySide.COSTAS),
    PANTURRILHA("Panturrilha", MuscleGroup.PERNAS, BodySide.COSTAS),
    TIBIAL("Tibial anterior", MuscleGroup.PERNAS, BodySide.FRENTE),
    PESCOCO("Pescoço", MuscleGroup.PESCOCO, BodySide.FRENTE),
}

enum class EquipmentKind(val label: String) {
    PESO_LIVRE("Pesos livres"),
    MAQUINA("Máquinas"),
    POLIA("Polias e cabos"),
    BANCO("Bancos e estações"),
    ACESSORIO("Acessórios"),
    CARDIO("Cardio"),
    ESPORTE("Esportes e lutas"),
    NENHUM("Sem equipamento"),
}

enum class Equipment(val label: String, val kind: EquipmentKind) {
    PESO_CORPORAL("Peso corporal", EquipmentKind.NENHUM),
    /** Uma parede firme (passes, arremessos, apoio). Conta como "sem equipamento". */
    PAREDE("Parede", EquipmentKind.NENHUM),
    // Pesos livres
    BARRA("Barra olímpica", EquipmentKind.PESO_LIVRE),
    BARRA_W("Barra W", EquipmentKind.PESO_LIVRE),
    BARRA_HEXAGONAL("Barra hexagonal", EquipmentKind.PESO_LIVRE),
    HALTER("Halteres", EquipmentKind.PESO_LIVRE),
    KETTLEBELL("Kettlebell", EquipmentKind.PESO_LIVRE),
    ANILHA("Anilha", EquipmentKind.PESO_LIVRE),
    MEDICINE_BALL("Medicine ball", EquipmentKind.PESO_LIVRE),
    SLAM_BALL("Slam ball", EquipmentKind.PESO_LIVRE),
    LANDMINE("Landmine", EquipmentKind.PESO_LIVRE),
    // Máquinas
    SMITH("Smith", EquipmentKind.MAQUINA),
    LEG_PRESS_45("Leg press 45°", EquipmentKind.MAQUINA),
    LEG_PRESS_HORIZONTAL("Leg press horizontal", EquipmentKind.MAQUINA),
    HACK("Hack squat", EquipmentKind.MAQUINA),
    CADEIRA_EXTENSORA("Cadeira extensora", EquipmentKind.MAQUINA),
    MESA_FLEXORA("Mesa flexora", EquipmentKind.MAQUINA),
    CADEIRA_FLEXORA("Cadeira flexora", EquipmentKind.MAQUINA),
    FLEXORA_EM_PE("Flexora em pé", EquipmentKind.MAQUINA),
    CADEIRA_ADUTORA("Cadeira adutora", EquipmentKind.MAQUINA),
    CADEIRA_ABDUTORA("Cadeira abdutora", EquipmentKind.MAQUINA),
    GLUTEO_MAQUINA("Máquina de glúteo (coice)", EquipmentKind.MAQUINA),
    HIP_THRUST_MAQUINA("Máquina de hip thrust", EquipmentKind.MAQUINA),
    PANTURRILHA_EM_PE("Panturrilha em pé (máquina)", EquipmentKind.MAQUINA),
    PANTURRILHA_SENTADO("Panturrilha sentado (máquina)", EquipmentKind.MAQUINA),
    PEC_DECK("Peck deck / voador", EquipmentKind.MAQUINA),
    SUPINO_MAQUINA("Supino máquina", EquipmentKind.MAQUINA),
    DESENVOLVIMENTO_MAQUINA("Desenvolvimento máquina", EquipmentKind.MAQUINA),
    ELEVACAO_LATERAL_MAQUINA("Elevação lateral máquina", EquipmentKind.MAQUINA),
    REMADA_MAQUINA("Remada máquina (articulada)", EquipmentKind.MAQUINA),
    PULLDOWN_MAQUINA("Pulldown articulado", EquipmentKind.MAQUINA),
    BICEPS_MAQUINA("Rosca máquina", EquipmentKind.MAQUINA),
    TRICEPS_MAQUINA("Tríceps máquina", EquipmentKind.MAQUINA),
    ABDOMINAL_MAQUINA("Abdominal máquina", EquipmentKind.MAQUINA),
    LOMBAR_MAQUINA("Lombar máquina", EquipmentKind.MAQUINA),
    GRAVITRON("Barra/paralela assistida (gravitron)", EquipmentKind.MAQUINA),
    // Polias
    CROSSOVER("Crossover", EquipmentKind.POLIA),
    PUXADOR_ALTO("Puxador alto (pulldown)", EquipmentKind.POLIA),
    REMADA_BAIXA("Remada baixa (polia)", EquipmentKind.POLIA),
    POLIA("Polia ajustável", EquipmentKind.POLIA),
    // Bancos e estações
    BANCO_RETO("Banco reto", EquipmentKind.BANCO),
    BANCO_INCLINADO("Banco inclinado", EquipmentKind.BANCO),
    BANCO_DECLINADO("Banco declinado", EquipmentKind.BANCO),
    BANCO_SCOTT("Banco Scott", EquipmentKind.BANCO),
    BANCO_ROMANO("Banco romano / hiperextensão", EquipmentKind.BANCO),
    RACK("Rack / gaiola", EquipmentKind.BANCO),
    BARRA_FIXA("Barra fixa", EquipmentKind.BANCO),
    PARALELAS("Paralelas", EquipmentKind.BANCO),
    ESPALDAR("Espaldar", EquipmentKind.BANCO),
    // Acessórios
    ARGOLAS("Argolas", EquipmentKind.ACESSORIO),
    TRX("Fita de suspensão (TRX)", EquipmentKind.ACESSORIO),
    ELASTICO("Elástico / superband", EquipmentKind.ACESSORIO),
    MINI_BAND("Mini band", EquipmentKind.ACESSORIO),
    BOLA_SUICA("Bola suíça", EquipmentKind.ACESSORIO),
    BOSU("Bosu", EquipmentKind.ACESSORIO),
    CAIXA("Caixa pliométrica / step", EquipmentKind.ACESSORIO),
    CORDA_NAVAL("Corda naval", EquipmentKind.ACESSORIO),
    CORDA_PULAR("Corda de pular", EquipmentKind.ACESSORIO),
    ROLO_ESPUMA("Rolo de espuma", EquipmentKind.ACESSORIO),
    RODA_ABDOMINAL("Roda abdominal", EquipmentKind.ACESSORIO),
    COLCHONETE("Colchonete", EquipmentKind.ACESSORIO),
    BASTAO("Bastão", EquipmentKind.ACESSORIO),
    TRENO("Trenó (sled)", EquipmentKind.ACESSORIO),
    PARALETTES("Paralettes", EquipmentKind.ACESSORIO),
    // Cardio
    ESTEIRA("Esteira", EquipmentKind.CARDIO),
    BICICLETA("Bicicleta ergométrica", EquipmentKind.CARDIO),
    BIKE_SPINNING("Bike de spinning", EquipmentKind.CARDIO),
    ELIPTICO("Elíptico (transport)", EquipmentKind.CARDIO),
    REMO_ERGOMETRO("Remo ergômetro", EquipmentKind.CARDIO),
    ESCADA("Simulador de escada", EquipmentKind.CARDIO),
    AIR_BIKE("Air bike", EquipmentKind.CARDIO),
    SKI_ERG("Ski erg", EquipmentKind.CARDIO),
    // Esportes e lutas
    CONES("Cones", EquipmentKind.ESPORTE),
    ESCADA_AGILIDADE("Escada de agilidade", EquipmentKind.ESPORTE),
    MINI_BARREIRAS("Mini barreiras", EquipmentKind.ESPORTE),
    BOLA_FUTEBOL_AMERICANO("Bola de futebol americano", EquipmentKind.ESPORTE),
    BOLA_BASQUETE("Bola de basquete", EquipmentKind.ESPORTE),
    CESTA("Cesta de basquete", EquipmentKind.ESPORTE),
    BOLA_FUTEBOL("Bola de futebol", EquipmentKind.ESPORTE),
    GOL("Gol / trave", EquipmentKind.ESPORTE),
    BOLA_TENIS("Bola de tênis", EquipmentKind.ESPORTE),
    SACO_PANCADA("Saco de pancada", EquipmentKind.ESPORTE),
    LUVAS_BOXE("Luvas de boxe", EquipmentKind.ESPORTE),
    BONECO_GRAPPLING("Boneco de grappling", EquipmentKind.ESPORTE),
    KIMONO("Kimono / faixa", EquipmentKind.ESPORTE),
    ;

    /** Não precisa de nada além do corpo (peso corporal ou uma parede). */
    val isNone: Boolean get() = kind == EquipmentKind.NENHUM
}

enum class Category(val label: String) {
    MUSCULACAO("Musculação"),
    CALISTENIA("Calistenia"),
    ALONGAMENTO("Alongamento"),
    MOBILIDADE("Mobilidade"),
    CARDIO("Cardio"),
    PLIOMETRIA("Pliometria"),
    FUNCIONAL("Funcional"),
    /** Drill de esporte ou luta para fazer sozinho (sempre com [Exercise.sport]). */
    DRILL("Drills de esporte"),
}

/** Tipo de modalidade, para agrupar os esportes na tela de drills. */
enum class SportKind(val label: String) {
    COLETIVO("Esportes com bola"),
    CORRIDA("Corrida"),
    LUTA("Lutas"),
}

/** Esporte ou luta de um drill. */
enum class Sport(val label: String, val kind: SportKind, val blurb: String) {
    FUTEBOL_AMERICANO("Futebol americano", SportKind.COLETIVO, "Drills por posição: do quarterback à linha."),
    BASQUETE("Basquete", SportKind.COLETIVO, "Drible, arremesso, finalização e defesa."),
    FUTEBOL("Futebol", SportKind.COLETIVO, "Do goleiro ao atacante, treino por posição."),
    CORRIDA("Corrida", SportKind.CORRIDA, "Técnica, velocidade e fôlego para ir mais longe."),
    BOXE("Boxe", SportKind.LUTA, "Sombra, saco, esquivas e trabalho de pés."),
    KARATE("Karatê", SportKind.LUTA, "Kihon, chutes, bases e kata em casa."),
    JIU_JITSU("Jiu-jitsu", SportKind.LUTA, "Fugas, quedas, guarda e movimentação de solo."),
    KRAV_MAGA("Krav maga", SportKind.LUTA, "Golpes, defesas e combinações de defesa pessoal."),
    ;

    val positions: List<Position> get() = Position.entries.filter { it.sport == this }
}

/** Posição em campo, para os esportes que treinam por posição. */
enum class Position(val label: String, val sport: Sport) {
    // Futebol americano
    QB("Quarterback", Sport.FUTEBOL_AMERICANO),
    RB("Running back", Sport.FUTEBOL_AMERICANO),
    WR("Wide receiver", Sport.FUTEBOL_AMERICANO),
    TE("Tight end", Sport.FUTEBOL_AMERICANO),
    OL("Linha ofensiva", Sport.FUTEBOL_AMERICANO),
    DL("Linha defensiva", Sport.FUTEBOL_AMERICANO),
    LB("Linebacker", Sport.FUTEBOL_AMERICANO),
    DB("Cornerback e safety", Sport.FUTEBOL_AMERICANO),
    ST("Kicker e punter", Sport.FUTEBOL_AMERICANO),
    // Futebol
    GOLEIRO("Goleiro", Sport.FUTEBOL),
    ZAGUEIRO("Zagueiro", Sport.FUTEBOL),
    VOLANTE("Volante", Sport.FUTEBOL),
    MEIA("Meia", Sport.FUTEBOL),
    ATACANTE("Atacante", Sport.FUTEBOL),
}

enum class Level(val label: String) {
    INICIANTE("Iniciante"),
    INTERMEDIARIO("Intermediário"),
    AVANCADO("Avançado"),
}

enum class Mechanic(val label: String) {
    COMPOSTO("Composto"),
    ISOLADO("Isolado"),
}

/** Como as séries do exercício são registradas. */
enum class Tracking(val label: String) {
    /** Repetições com carga (kg). */
    REPS_PESO("Repetições e carga"),
    /** Só repetições (peso corporal). */
    REPS("Repetições"),
    /** Tempo de execução ou sustentação (prancha, alongamento). */
    TEMPO("Tempo"),
    /** Distância e tempo (cardio). */
    DISTANCIA_TEMPO("Distância e tempo"),
}

data class Exercise(
    val id: String,
    val name: String,
    val category: Category,
    val primary: List<Muscle>,
    val secondary: List<Muscle>,
    val equipment: List<Equipment>,
    val level: Level,
    val mechanic: Mechanic?,
    val tracking: Tracking,
    /** Equivalente metabólico (MET), usado na estimativa de calorias. */
    val met: Double,
    val unilateral: Boolean,
    /** Passo a passo da execução correta. */
    val steps: List<String>,
    /** Dicas de postura, respiração e cadência. */
    val tips: List<String>,
    /** Erros comuns a evitar. */
    val mistakes: List<String>,
    /** Outros nomes pelos quais o exercício é conhecido (usados na busca). */
    val aliases: List<String>,
    /** Id do exercício base, quando este é uma variação. */
    val variationOf: String?,
    /** Padrão sugerido ao adicionar ao treino. */
    val defaultSets: Int,
    val defaultReps: Int?,
    val defaultSeconds: Int?,
    val defaultRestSec: Int,
    /** Esporte do drill (só na categoria [Category.DRILL]). */
    val sport: Sport? = null,
    /** Posições a que o drill serve. Vazio = todas (drill geral do esporte). */
    val positions: List<Position> = emptyList(),
    /** true = criado pela pessoa (fica em `exercicios-proprios.json`, pode ser editado e apagado). */
    val custom: Boolean = false,
) {
    /** Sem equipamento: só o corpo (ou uma parede). */
    val noEquipment: Boolean get() = equipment.all { it.isNone }
}
