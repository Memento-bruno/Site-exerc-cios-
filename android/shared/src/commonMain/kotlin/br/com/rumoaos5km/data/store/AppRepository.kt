package br.com.rumoaos5km.data.store

import br.com.rumoaos5km.platform.Synchronized
import br.com.rumoaos5km.data.catalog.Exercise
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.domain.Calories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import br.com.rumoaos5km.kmp.JSONArray
import br.com.rumoaos5km.kmp.JSONObject
import br.com.rumoaos5km.kmp.Instant
import br.com.rumoaos5km.platform.Storage

/** Estado do cronômetro de descanso. `endsAt == null` = sem descanso correndo. */
data class RestState(val endsAt: Instant? = null, val totalSec: Int = 0, val entryId: String? = null)

/**
 * Fonte única dos dados do app: treinos salvos, histórico, treino em andamento, perfil e descanso.
 * Tudo fica em arquivos JSON no armazenamento interno do app (nada sai do celular).
 *
 * Chame [init] na MainActivity. As telas observam os StateFlow com `collectAsStateWithLifecycle()`.
 */
object AppRepository {

    private val _workouts = MutableStateFlow<List<Workout>>(emptyList())
    /** Treinos salvos, do mais recente para o mais antigo. */
    val workouts: StateFlow<List<Workout>> = _workouts.asStateFlow()

    private val _sessions = MutableStateFlow<List<WorkoutSession>>(emptyList())
    /** Treinos terminados, do mais recente para o mais antigo. */
    val sessions: StateFlow<List<WorkoutSession>> = _sessions.asStateFlow()

    private val _active = MutableStateFlow<WorkoutSession?>(null)
    /** Treino em andamento (sobrevive ao fechamento do app). */
    val active: StateFlow<WorkoutSession?> = _active.asStateFlow()

    private val _profile = MutableStateFlow(UserProfile())
    val profile: StateFlow<UserProfile> = _profile.asStateFlow()

    private val _rest = MutableStateFlow(RestState())
    val rest: StateFlow<RestState> = _rest.asStateFlow()

    private val _customExercises = MutableStateFlow<List<Exercise>>(emptyList())
    /** Exercícios criados pela pessoa (também entram em ExerciseCatalog.all / byId / search). */
    val customExercises: StateFlow<List<Exercise>> = _customExercises.asStateFlow()

    private var initialized = false

    /** Lê os dados salvos. Chame depois de [ExerciseCatalog.init] (ver [br.com.rumoaos5km.data.AppStartup]). */
    @Synchronized
    fun init() {
        if (initialized) return
        // Um item corrompido é pulado, não derruba o app na abertura.
        _workouts.value = readList("treinos.json") { Json.workout(it) }.sortedByDescending { it.updatedAt }
        _sessions.value = readList("sessoes.json") { Json.session(it) }.sortedByDescending { it.start }
        _active.value = readOne("em-andamento.json") { Json.session(it) }
        _profile.value = readOne("perfil.json") { Json.profile(it) } ?: UserProfile()
        _customExercises.value = readList("exercicios-proprios.json") { ExerciseCatalog.fromJson(it) }
        ExerciseCatalog.setCustom(_customExercises.value)
        initialized = true
    }

    // ---------------- Treinos ----------------

    fun workout(id: String): Workout? = _workouts.value.firstOrNull { it.id == id }

    fun saveWorkout(w: Workout) {
        val updated = w.copy(updatedAt = Instant.now())
        _workouts.value = (listOf(updated) + _workouts.value.filterNot { it.id == w.id })
        persistWorkouts()
    }

    fun deleteWorkout(id: String) {
        _workouts.value = _workouts.value.filterNot { it.id == id }
        persistWorkouts()
    }

    fun duplicateWorkout(id: String): Workout? {
        val w = workout(id) ?: return null
        val copy = w.copy(
            id = newId(), name = "${w.name} (cópia)",
            items = w.items.map { it.copy(id = newId()) },
            createdAt = Instant.now(),
        )
        saveWorkout(copy)
        return copy
    }

    // ---------------- Exercícios próprios ----------------

    /** Cria ou atualiza um exercício próprio. Use um id como `"proprio-" + newId()`. */
    fun saveCustomExercise(e: Exercise) {
        val x = e.copy(custom = true)
        _customExercises.value = listOf(x) + _customExercises.value.filterNot { it.id == x.id }
        ExerciseCatalog.setCustom(_customExercises.value)
        persistCustom()
    }

    /** Apaga um exercício próprio. Treinos e histórico que o citam continuam (a tela mostra "Exercício removido"). */
    fun deleteCustomExercise(id: String) {
        _customExercises.value = _customExercises.value.filterNot { it.id == id }
        ExerciseCatalog.setCustom(_customExercises.value)
        persistCustom()
    }

    // ---------------- Sessão em andamento ----------------

    /** Começa um treino a partir de um modelo salvo, ou vazio (treino livre) se `workout == null`. */
    fun startSession(workout: Workout?): WorkoutSession {
        val s = WorkoutSession(
            workoutId = workout?.id,
            name = workout?.name ?: "Treino livre",
            start = Instant.now(),
            bodyWeightKg = _profile.value.weightKg,
            entries = workout?.items?.map { item ->
                val last = lastSetsFor(item.exerciseId).orEmpty()
                SessionEntry(
                    exerciseId = item.exerciseId,
                    restSec = item.restSec,
                    notes = item.notes,
                    supersetGroup = item.supersetGroup,
                    planned = item.sets,
                    sets = item.sets.mapIndexed { i, p ->
                        val prev = previousFor(item.sets, i, last)
                        LoggedSet(
                            type = p.type,
                            reps = p.reps ?: prev?.reps,
                            weightKg = p.weightKg ?: prev?.weightKg,
                            seconds = p.seconds ?: prev?.seconds,
                            distanceM = p.distanceM ?: prev?.distanceM,
                        )
                    },
                )
            } ?: emptyList(),
        )
        _active.value = s
        _rest.value = RestState()
        persistActive()
        return s
    }

    /**
     * A série da última vez que corresponde à série planejada `i`: a k-ésima de aquecimento casa com a
     * k-ésima de aquecimento, e a k-ésima de trabalho com a k-ésima de trabalho (assim um aquecimento
     * novo não desalinha as cargas).
     */
    fun previousFor(planned: List<PlannedSet>, i: Int, last: List<LoggedSet>): LoggedSet? {
        val p = planned.getOrNull(i) ?: return null
        val warm = p.type == SetType.AQUECIMENTO
        val k = planned.take(i).count { (it.type == SetType.AQUECIMENTO) == warm }
        return last.filter { (it.type == SetType.AQUECIMENTO) == warm }.getOrNull(k)
    }

    /** Altera o treino em andamento. Ignorado se não houver treino ativo. */
    fun updateActive(transform: (WorkoutSession) -> WorkoutSession) {
        val cur = _active.value ?: return
        _active.value = transform(cur)
        persistActive()
    }

    /**
     * Termina o treino: calcula calorias, guarda no histórico e devolve a sessão salva.
     * Devolve null (e descarta o treino) se nenhuma série foi marcada como feita, para não sujar o
     * calendário. [endAt] permite corrigir o fim de um treino esquecido aberto (ver [suggestedEnd]).
     */
    fun finishActive(notes: String = "", feeling: Int? = null, endAt: Instant? = null): WorkoutSession? {
        val cur = _active.value ?: return null
        if (cur.entries.none { e -> e.sets.any { it.done } }) { discardActive(); return null }
        val end = (endAt ?: Instant.now()).let { if (it.isBefore(cur.start)) cur.start else it }
        val ended = cur.copy(
            end = end,
            bodyWeightKg = cur.bodyWeightKg ?: _profile.value.weightKg,
            notes = notes.ifBlank { cur.notes },
            feeling = feeling ?: cur.feeling,
            // Séries não marcadas como feitas não entram no histórico.
            entries = cur.entries.map { e -> e.copy(sets = e.sets.filter { it.done }) }.filter { it.sets.isNotEmpty() },
        )
        val withKcal = ended.copy(kcal = Calories.estimate(ended, _profile.value))
        _sessions.value = (listOf(withKcal) + _sessions.value).sortedByDescending { it.start }
        _active.value = null
        _rest.value = RestState()
        persistSessions(); persistActive()
        return withKcal
    }

    /**
     * Fim provável do treino ativo: se a última série feita foi há mais de 30 min, sugere essa hora + 5 min
     * (a pessoa esqueceu o treino aberto e as calorias explodiriam). Senão, agora.
     */
    fun suggestedEnd(now: Instant = Instant.now()): Instant {
        val cur = _active.value ?: return now
        val last = cur.entries.flatMap { it.sets }.mapNotNull { it.completedAt }.maxOrNull() ?: return now
        return if (last.plusSeconds(30L * 60).isBefore(now)) last.plusSeconds(5L * 60) else now
    }

    fun discardActive() {
        _active.value = null
        _rest.value = RestState()
        persistActive()
    }

    // ---------------- Histórico ----------------

    fun session(id: String): WorkoutSession? = _sessions.value.firstOrNull { it.id == id }

    fun saveSession(s: WorkoutSession) {
        _sessions.value = (listOf(s) + _sessions.value.filterNot { it.id == s.id }).sortedByDescending { it.start }
        persistSessions()
    }

    fun deleteSession(id: String) {
        _sessions.value = _sessions.value.filterNot { it.id == id }
        persistSessions()
    }

    /** Séries feitas na última vez que o exercício apareceu num treino terminado. */
    fun lastSetsFor(exerciseId: String): List<LoggedSet>? =
        _sessions.value.firstNotNullOfOrNull { s ->
            s.entries.firstOrNull { it.exerciseId == exerciseId && it.sets.isNotEmpty() }?.sets
        }

    /** Todas as vezes que o exercício foi feito: (sessão, séries), da mais recente para a mais antiga. */
    fun historyFor(exerciseId: String): List<Pair<WorkoutSession, List<LoggedSet>>> =
        _sessions.value.mapNotNull { s ->
            val sets = s.entries.filter { it.exerciseId == exerciseId }.flatMap { it.sets }
            if (sets.isEmpty()) null else s to sets
        }

    // ---------------- Perfil ----------------

    fun saveProfile(p: UserProfile) {
        _profile.value = p
        write("perfil.json", Json.profile(p).toString())
    }

    // ---------------- Descanso ----------------

    fun startRest(seconds: Int, entryId: String? = null) {
        if (seconds <= 0) { _rest.value = RestState(); return }
        _rest.value = RestState(Instant.now().plusSeconds(seconds.toLong()), seconds, entryId)
    }

    fun addRest(seconds: Int) {
        val r = _rest.value
        val ends = r.endsAt ?: return
        val newEnd = ends.plusSeconds(seconds.toLong())
        if (!newEnd.isAfter(Instant.now())) { _rest.value = RestState(); return }
        _rest.value = r.copy(endsAt = newEnd, totalSec = (r.totalSec + seconds).coerceAtLeast(1))
    }

    fun skipRest() { _rest.value = RestState() }

    // ---------------- Backup ----------------

    /** Tudo num JSON só (treinos, histórico e perfil), para exportar. */
    fun exportAll(): String = JSONObject().apply {
        put("app", "fullsterkur"); put("version", 1)
        put("workouts", JSONArray().also { a -> _workouts.value.forEach { a.put(Json.workout(it)) } })
        put("sessions", JSONArray().also { a -> _sessions.value.forEach { a.put(Json.session(it)) } })
        put("profile", Json.profile(_profile.value))
        put("exercises", JSONArray().also { a -> _customExercises.value.forEach { a.put(ExerciseCatalog.toJson(it)) } })
    }.toString(2)

    /**
     * Junta um backup aos dados atuais (mesmo id = substitui). Devolve (treinos, sessões) importados.
     * Lança exceção se o texto não for um backup: chame dentro de `runCatching` e mostre o erro.
     */
    fun importAll(text: String): Pair<Int, Int> {
        val o = JSONObject(text)
        require(o.has("workouts") || o.has("sessions")) { "Este arquivo não é um backup do Fullsterkur." }
        val ws = Json.safeList(Json.objects(o.optJSONArray("workouts"))) { Json.workout(it) }
        val ss = Json.safeList(Json.objects(o.optJSONArray("sessions"))) { Json.session(it) }
        val xs = Json.safeList(Json.objects(o.optJSONArray("exercises"))) { ExerciseCatalog.fromJson(it) }
        if (xs.isNotEmpty()) {
            val xIds = xs.map { it.id }.toSet()
            _customExercises.value = xs.map { it.copy(custom = true) } + _customExercises.value.filterNot { it.id in xIds }
            ExerciseCatalog.setCustom(_customExercises.value)
            persistCustom()
        }
        val wIds = ws.map { it.id }.toSet()
        val sIds = ss.map { it.id }.toSet()
        _workouts.value = (ws + _workouts.value.filterNot { it.id in wIds }).sortedByDescending { it.updatedAt }
        _sessions.value = (ss + _sessions.value.filterNot { it.id in sIds }).sortedByDescending { it.start }
        o.optJSONObject("profile")?.let { saveProfile(Json.profile(it)) }
        persistWorkouts(); persistSessions()
        return ws.size to ss.size
    }

    // ---------------- Arquivos ----------------

    private fun persistWorkouts() {
        val text = JSONArray().also { a -> _workouts.value.forEach { a.put(Json.workout(it)) } }.toString()
        write("treinos.json", text)
    }

    private fun persistSessions() {
        val text = JSONArray().also { a -> _sessions.value.forEach { a.put(Json.session(it)) } }.toString()
        write("sessoes.json", text)
    }

    private fun persistCustom() {
        val text = JSONArray().also { a -> _customExercises.value.forEach { a.put(ExerciseCatalog.toJson(it)) } }.toString()
        write("exercicios-proprios.json", text)
    }

    private fun persistActive() {
        val s = _active.value
        if (s == null) { if (initialized) Storage.delete("em-andamento.json") }
        else write("em-andamento.json", Json.session(s).toString())
    }

    private fun write(name: String, text: String) {
        if (!initialized) return
        Storage.write(name, text)
    }

    /**
     * Lê uma lista salva. Se o arquivo ou algum item não puder ser lido, guarda o texto original
     * numa cópia antes de seguir: a próxima gravação não pode apagar de vez o que a pessoa tinha.
     */
    private fun <T> readList(name: String, f: (JSONObject) -> T): List<T> {
        val text = Storage.read(name) ?: return emptyList()
        val objects = runCatching { Json.objects(JSONArray(text)) }.getOrNull()
        val items = objects?.let { Json.safeList(it, f) }
        if (items == null || items.size < objects.size) keepUnreadable(name, text)
        return items ?: emptyList()
    }

    private fun <T> readOne(name: String, f: (JSONObject) -> T): T? {
        val text = Storage.read(name) ?: return null
        val item = runCatching { f(JSONObject(text)) }.getOrNull()
        if (item == null) keepUnreadable(name, text)
        return item
    }

    /** Cópia de segurança de um arquivo que não deu para ler (a primeira fica, não é trocada). */
    private fun keepUnreadable(name: String, text: String) {
        if (text.isBlank() || Storage.read("$name.nao-lido") != null) return
        runCatching { Storage.write("$name.nao-lido", text) }
    }
}
