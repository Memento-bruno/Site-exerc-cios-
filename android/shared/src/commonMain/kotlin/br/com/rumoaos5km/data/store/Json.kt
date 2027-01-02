package br.com.rumoaos5km.data.store

import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.catalog.optDoubleOrNull
import br.com.rumoaos5km.data.catalog.optIntOrNull
import br.com.rumoaos5km.data.catalog.optStringOrNull
import br.com.rumoaos5km.data.model.LoggedSet
import br.com.rumoaos5km.data.model.PlannedSet
import br.com.rumoaos5km.data.model.SessionEntry
import br.com.rumoaos5km.data.model.SetType
import br.com.rumoaos5km.data.model.Sex
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.model.Workout
import br.com.rumoaos5km.data.model.WorkoutItem
import br.com.rumoaos5km.data.model.WorkoutSession
import br.com.rumoaos5km.kmp.JSONArray
import br.com.rumoaos5km.kmp.JSONObject
import br.com.rumoaos5km.kmp.Instant

/** Conversão dos modelos para JSON e de volta. Campos novos devem ter padrão para ler arquivos antigos. */
object Json {
    // ---------- Treinos ----------
    fun workout(w: Workout) = JSONObject().apply {
        put("id", w.id); put("name", w.name); put("notes", w.notes); put("color", w.colorIndex)
        put("weekdays", JSONArray(w.weekdays.sorted()))
        put("items", JSONArray().also { a -> w.items.forEach { a.put(item(it)) } })
        put("created", w.createdAt.toEpochMilli()); put("updated", w.updatedAt.toEpochMilli())
    }

    fun workout(o: JSONObject) = Workout(
        id = o.getString("id"),
        name = o.getString("name"),
        notes = o.optString("notes", ""),
        colorIndex = o.optInt("color", 0),
        weekdays = o.optJSONArray("weekdays")?.let { a -> (0 until a.length()).map { a.getInt(it) }.toSet() } ?: emptySet(),
        items = objects(o.optJSONArray("items")).map { item(it) },
        createdAt = Instant.ofEpochMilli(o.optLong("created", br.com.rumoaos5km.kmp.currentTimeMillis())),
        updatedAt = Instant.ofEpochMilli(o.optLong("updated", br.com.rumoaos5km.kmp.currentTimeMillis())),
    )

    private fun item(i: WorkoutItem) = JSONObject().apply {
        put("id", i.id); put("ex", i.exerciseId); put("rest", i.restSec); put("notes", i.notes)
        i.supersetGroup?.let { put("ss", it) }
        put("sets", JSONArray().also { a -> i.sets.forEach { a.put(planned(it)) } })
    }

    private fun item(o: JSONObject) = WorkoutItem(
        id = o.getString("id"),
        exerciseId = o.getString("ex"),
        restSec = o.optInt("rest", 90),
        notes = o.optString("notes", ""),
        supersetGroup = o.optIntOrNull("ss"),
        sets = objects(o.optJSONArray("sets")).map { planned(it) },
    )

    private fun planned(s: PlannedSet) = JSONObject().apply {
        put("type", s.type.name)
        s.reps?.let { put("reps", it) }; s.repsMax?.let { put("repsMax", it) }
        s.weightKg?.takeIf { it.isFinite() }?.let { put("kg", it) }; s.seconds?.let { put("sec", it) }; s.distanceM?.let { put("m", it) }
    }

    private fun planned(o: JSONObject) = PlannedSet(
        type = setType(o), reps = o.optIntOrNull("reps"), repsMax = o.optIntOrNull("repsMax"),
        weightKg = o.optDoubleOrNull("kg"), seconds = o.optIntOrNull("sec"), distanceM = o.optIntOrNull("m"),
    )

    // ---------- Sessões ----------
    fun session(s: WorkoutSession) = JSONObject().apply {
        put("id", s.id); s.workoutId?.let { put("workoutId", it) }; put("name", s.name)
        put("start", s.start.toEpochMilli()); s.end?.let { put("end", it.toEpochMilli()) }
        put("kcal", if (s.kcal.isFinite()) s.kcal else 0.0); s.bodyWeightKg?.takeIf { it.isFinite() }?.let { put("bw", it) }; put("notes", s.notes)
        s.feeling?.let { put("feeling", it) }
        put("entries", JSONArray().also { a -> s.entries.forEach { a.put(entry(it)) } })
    }

    fun session(o: JSONObject) = WorkoutSession(
        id = o.getString("id"),
        workoutId = o.optStringOrNull("workoutId"),
        name = o.optString("name", "Treino"),
        start = Instant.ofEpochMilli(o.getLong("start")),
        end = if (o.has("end")) Instant.ofEpochMilli(o.getLong("end")) else null,
        kcal = o.optDouble("kcal", 0.0),
        bodyWeightKg = o.optDoubleOrNull("bw"),
        notes = o.optString("notes", ""),
        feeling = o.optIntOrNull("feeling"),
        entries = objects(o.optJSONArray("entries")).map { entry(it) },
    )

    private fun entry(e: SessionEntry) = JSONObject().apply {
        put("id", e.id); put("ex", e.exerciseId); put("rest", e.restSec); put("notes", e.notes)
        e.supersetGroup?.let { put("ss", it) }
        put("sets", JSONArray().also { a -> e.sets.forEach { a.put(logged(it)) } })
        if (e.planned.isNotEmpty()) put("plan", JSONArray().also { a -> e.planned.forEach { a.put(planned(it)) } })
    }

    private fun entry(o: JSONObject) = SessionEntry(
        id = o.getString("id"), exerciseId = o.getString("ex"), restSec = o.optInt("rest", 90),
        notes = o.optString("notes", ""), supersetGroup = o.optIntOrNull("ss"),
        sets = objects(o.optJSONArray("sets")).map { logged(it) },
        planned = objects(o.optJSONArray("plan")).map { planned(it) },
    )

    private fun logged(s: LoggedSet) = JSONObject().apply {
        put("type", s.type.name); put("done", s.done)
        s.reps?.let { put("reps", it) }; s.weightKg?.takeIf { it.isFinite() }?.let { put("kg", it) }; s.seconds?.let { put("sec", it) }
        s.distanceM?.let { put("m", it) }; s.rpe?.let { put("rpe", it) }
        s.completedAt?.let { put("at", it.toEpochMilli()) }
    }

    private fun logged(o: JSONObject) = LoggedSet(
        type = setType(o), reps = o.optIntOrNull("reps"), weightKg = o.optDoubleOrNull("kg"),
        seconds = o.optIntOrNull("sec"), distanceM = o.optIntOrNull("m"), rpe = o.optIntOrNull("rpe"),
        done = o.optBoolean("done", false),
        completedAt = if (o.has("at")) Instant.ofEpochMilli(o.getLong("at")) else null,
    )

    // ---------- Perfil ----------
    fun profile(p: UserProfile) = JSONObject().apply {
        put("name", p.name); p.weightKg?.takeIf { it.isFinite() }?.let { put("kg", it) }; p.heightCm?.let { put("cm", it) }
        p.birthYear?.let { put("born", it) }; p.sex?.let { put("sex", it.name) }
        put("rest", p.defaultRestSec); put("step", if (p.weightStepKg.isFinite()) p.weightStepKg else 2.5); put("vibrate", p.restAlertVibrate)
        put("sound", p.restAlertSound); put("screenOn", p.keepScreenOn); put("weeklyGoal", p.weeklyGoal)
        put("equipment", JSONArray(p.availableEquipment.map { it.name }.sorted()))
    }

    fun profile(o: JSONObject) = UserProfile(
        name = o.optString("name", ""),
        weightKg = o.optDoubleOrNull("kg"),
        heightCm = o.optIntOrNull("cm"),
        birthYear = o.optIntOrNull("born"),
        sex = o.optStringOrNull("sex")?.let { runCatching { Sex.valueOf(it) }.getOrNull() },
        defaultRestSec = o.optInt("rest", 90),
        weightStepKg = o.optDouble("step", 2.5),
        restAlertVibrate = o.optBoolean("vibrate", true),
        restAlertSound = o.optBoolean("sound", true),
        keepScreenOn = o.optBoolean("screenOn", true),
        weeklyGoal = o.optInt("weeklyGoal", 3),
        availableEquipment = o.optJSONArray("equipment")?.let { a ->
            (0 until a.length()).mapNotNull { i -> runCatching { Equipment.valueOf(a.getString(i)) }.getOrNull() }.toSet()
        } ?: emptySet(),
    )

    private fun setType(o: JSONObject) =
        runCatching { SetType.valueOf(o.optString("type", "NORMAL")) }.getOrDefault(SetType.NORMAL)

    /** Os objetos de um array JSON (o que não for objeto é pulado). */
    fun objects(a: JSONArray?): List<JSONObject> =
        if (a == null) emptyList() else (0 until a.length()).mapNotNull { a.optJSONObject(it) }

    /** Converte cada objeto e pula os que estiverem corrompidos, em vez de derrubar o app. */
    fun <T> safeList(list: List<JSONObject>, f: (JSONObject) -> T): List<T> =
        list.mapNotNull { runCatching { f(it) }.getOrNull() }
}
