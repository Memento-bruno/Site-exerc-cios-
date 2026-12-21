package br.com.rumoaos5km.data.store

import android.content.Context
import br.com.rumoaos5km.data.catalog.ExerciseCatalog
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.domain.Calories
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.util.concurrent.Executors

/** Estado do cronômetro de descanso. `endsAt == null` = sem descanso correndo. */
data class RestState(val endsAt: Instant? = null, val totalSec: Int = 0, val entryId: String? = null)

/**
 * Fonte única dos dados do app: treinos salvos, histórico, treino em andamento, perfil e descanso.
 * Tudo fica em arquivos JSON no armazenamento interno do app (nada sai do celular).
 *
 * Chame [init] na MainActivity. As telas observam os StateFlow com `collectAsStateWithLifecycle()`.
 */
object AppRepository {
    private lateinit var dir: File
    private val io = Executors.newSingleThreadExecutor()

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

    private var initialized = false

    @Synchronized
    fun init(context: Context) {
        if (initialized) return
        ExerciseCatalog.init(context)
        dir = File(context.filesDir, "dados").apply { mkdirs() }
        _workouts.value = readArray("treinos.json").map { Json.workout(it) }.sortedByDescending { it.updatedAt }
        _sessions.value = readArray("sessoes.json").map { Json.session(it) }.sortedByDescending { it.start }
        _active.value = readObject("em-andamento.json")?.let { runCatching { Json.session(it) }.getOrNull() }
        _profile.value = readObject("perfil.json")?.let { Json.profile(it) } ?: UserProfile()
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

    // ---------------- Sessão em andamento ----------------

    /** Começa um treino a partir de um modelo salvo, ou vazio (treino livre) se `workout == null`. */
    fun startSession(workout: Workout?): WorkoutSession {
        val s = WorkoutSession(
            workoutId = workout?.id,
            name = workout?.name ?: "Treino livre",
            start = Instant.now(),
            bodyWeightKg = _profile.value.weightKg,
            entries = workout?.items?.map { item ->
                val last = lastSetsFor(item.exerciseId)
                SessionEntry(
                    exerciseId = item.exerciseId,
                    restSec = item.restSec,
                    notes = item.notes,
                    supersetGroup = item.supersetGroup,
                    sets = item.sets.mapIndexed { i, p ->
                        val prev = last?.getOrNull(i)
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

    /** Altera o treino em andamento. Ignorado se não houver treino ativo. */
    fun updateActive(transform: (WorkoutSession) -> WorkoutSession) {
        val cur = _active.value ?: return
        _active.value = transform(cur)
        persistActive()
    }

    /** Termina o treino: calcula calorias, guarda no histórico e devolve a sessão salva. */
    fun finishActive(notes: String = "", feeling: Int? = null): WorkoutSession? {
        val cur = _active.value ?: return null
        val ended = cur.copy(
            end = Instant.now(),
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
    }.toString(2)

    /** Junta um backup aos dados atuais (mesmo id = substitui). Devolve (treinos, sessões) importados. */
    fun importAll(text: String): Pair<Int, Int> {
        val o = JSONObject(text)
        val ws = Json.objects(o.optJSONArray("workouts")).map { Json.workout(it) }
        val ss = Json.objects(o.optJSONArray("sessions")).map { Json.session(it) }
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

    private fun persistActive() {
        val s = _active.value
        if (s == null) io.execute { File(dir, "em-andamento.json").delete() }
        else write("em-andamento.json", Json.session(s).toString())
    }

    private fun write(name: String, text: String) {
        if (!::dir.isInitialized) return
        io.execute {
            val tmp = File(dir, "$name.tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(File(dir, name))) {
                File(dir, name).writeText(text); tmp.delete()
            }
        }
    }

    private fun readArray(name: String): List<JSONObject> {
        val f = File(dir, name)
        if (!f.exists()) return emptyList()
        return runCatching { Json.objects(JSONArray(f.readText())) }.getOrDefault(emptyList())
    }

    private fun readObject(name: String): JSONObject? {
        val f = File(dir, name)
        if (!f.exists()) return null
        return runCatching { JSONObject(f.readText()) }.getOrNull()
    }
}
