package br.com.rumoaos5km.data.store

import br.com.rumoaos5km.data.model.ProgressPhoto
import br.com.rumoaos5km.data.model.newId
import br.com.rumoaos5km.kmp.JSONArray
import br.com.rumoaos5km.kmp.JSONObject
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.platform.PhotoStore
import br.com.rumoaos5km.platform.PickedPhoto
import br.com.rumoaos5km.platform.Storage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Foto do perfil e fotos do progresso. A lista fica em `fotos-progresso.json`; as imagens, no [PhotoStore].
 * Nada disso entra no backup .json (as imagens ficam só no aparelho).
 */
object PhotoRepository {
    /** Lado maior das fotos gravadas: foto do perfil e do corpo. */
    const val PROFILE_SIDE = 512
    const val PROGRESS_SIDE = 1600

    private const val LIST_FILE = "fotos-progresso.json"
    private const val PROFILE_FILE = "foto-perfil.json"

    private val _progress = MutableStateFlow<List<ProgressPhoto>>(emptyList())
    /** Fotos do progresso, da mais recente para a mais antiga. */
    val progress: StateFlow<List<ProgressPhoto>> = _progress.asStateFlow()

    private val _profilePhotoId = MutableStateFlow<String?>(null)
    /** Id da foto do perfil (muda a cada troca), ou null sem foto. */
    val profilePhotoId: StateFlow<String?> = _profilePhotoId.asStateFlow()

    private var initialized = false

    fun init() {
        if (initialized) return
        _progress.value = runCatching { parseList(Storage.read(LIST_FILE)) }.getOrDefault(emptyList())
        _profilePhotoId.value = Storage.read(PROFILE_FILE)
            ?.let { runCatching { JSONObject(it).optString("id").ifBlank { null } }.getOrNull() }
        initialized = true
    }

    // ---------------- Perfil ----------------

    suspend fun setProfilePhoto(picked: PickedPhoto): Boolean {
        val id = "perfil-" + newId()
        if (!PhotoStore.save(id, picked.bytes, PROFILE_SIDE)) return false
        val old = _profilePhotoId.value
        _profilePhotoId.value = id
        Storage.write(PROFILE_FILE, JSONObject().put("id", id).toString())
        if (old != null) PhotoStore.delete(old)
        return true
    }

    fun removeProfilePhoto() {
        val old = _profilePhotoId.value ?: return
        _profilePhotoId.value = null
        Storage.delete(PROFILE_FILE)
        PhotoStore.delete(old)
    }

    // ---------------- Progresso ----------------

    /** Grava a foto com a data do arquivo (ou [today]) e o peso atual. Devolve null se não deu para gravar. */
    suspend fun addProgress(picked: PickedPhoto, weightKg: Double?, today: LocalDate = LocalDate.now()): ProgressPhoto? {
        val id = "corpo-" + newId()
        if (!PhotoStore.save(id, picked.bytes, PROGRESS_SIDE)) return null
        val date = picked.takenOn?.takeIf { !it.isAfter(today) } ?: today
        // Foto antiga da galeria: o peso de hoje não vale para ela.
        val photo = ProgressPhoto(id = id, date = date, weightKg = if (date == today) weightKg else null)
        _progress.value = sorted(_progress.value + photo)
        persist()
        return photo
    }

    fun updateProgress(photo: ProgressPhoto) {
        _progress.value = sorted(_progress.value.map { if (it.id == photo.id) photo else it })
        persist()
    }

    fun deleteProgress(id: String) {
        _progress.value = _progress.value.filterNot { it.id == id }
        persist()
        PhotoStore.delete(id)
    }

    private fun persist() {
        if (!initialized) return
        Storage.write(LIST_FILE, toJson(_progress.value))
    }

    // ---------------- JSON ----------------

    internal fun sorted(list: List<ProgressPhoto>) = list.sortedWith(compareByDescending<ProgressPhoto> { it.date }.thenByDescending { it.id })

    internal fun toJson(list: List<ProgressPhoto>): String = JSONArray().also { a ->
        list.forEach { p ->
            a.put(JSONObject().apply {
                put("id", p.id)
                put("date", p.date.toString())
                p.weightKg?.let { put("weightKg", it) }
                if (p.note.isNotBlank()) put("note", p.note)
            })
        }
    }.toString()

    internal fun parseList(text: String?): List<ProgressPhoto> {
        if (text.isNullOrBlank()) return emptyList()
        val a = JSONArray(text)
        return sorted((0 until a.length()).mapNotNull { i ->
            runCatching {
                val o = a.getJSONObject(i)
                ProgressPhoto(
                    id = o.getString("id"),
                    date = LocalDate.parse(o.getString("date")),
                    weightKg = o.optDouble("weightKg").takeIf { !it.isNaN() },
                    note = o.optString("note"),
                )
            }.getOrNull()
        })
    }
}
