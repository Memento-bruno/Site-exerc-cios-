@file:OptIn(ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.settings

import br.com.rumoaos5km.kmp.format
import br.com.rumoaos5km.ui.theme.TextPrimary
import br.com.rumoaos5km.ui.theme.Black
import br.com.rumoaos5km.ui.theme.BrandBlue
import br.com.rumoaos5km.ui.theme.sceneBackground
import br.com.rumoaos5km.ui.components.TwoToneNumber
import br.com.rumoaos5km.ui.components.BracketLabel
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Warehouse
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.model.Sex
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.platform.RestAlarm
import br.com.rumoaos5km.platform.appVersion
import br.com.rumoaos5km.platform.isWeb
import br.com.rumoaos5km.platform.rememberBackupActions
import br.com.rumoaos5km.ui.builder.BuilderLogic
import br.com.rumoaos5km.ui.components.ConfirmDialog
import br.com.rumoaos5km.ui.components.NumberStepper
import br.com.rumoaos5km.ui.components.Pill
import br.com.rumoaos5km.ui.components.ScreenHeader
import br.com.rumoaos5km.ui.components.Section
import br.com.rumoaos5km.ui.components.SectionRow
import br.com.rumoaos5km.ui.components.formatStepperNumber
import br.com.rumoaos5km.ui.theme.OutlineSoft
import br.com.rumoaos5km.ui.theme.Spacing
import br.com.rumoaos5km.ui.theme.TextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import br.com.rumoaos5km.kmp.JSONObject
import br.com.rumoaos5km.kmp.LocalDate
import br.com.rumoaos5km.kmp.DateTimeFormatter
import br.com.rumoaos5km.kmp.Locale
import br.com.rumoaos5km.data.store.PhotoRepository
import br.com.rumoaos5km.platform.PhotoPicker
import br.com.rumoaos5km.platform.rememberPhotoPicker
import br.com.rumoaos5km.ui.photos.ProfileAvatar
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem

/** Backup lido e validado, esperando a confirmação da pessoa. */
private data class PendingImport(val text: String, val workouts: Int, val sessions: Int)

/** Aba Perfil: dados da pessoa, preferências do treino e backup. */
@Composable
fun SettingsScreen(onOpenProgressPhotos: () -> Unit = {}) {
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    val photoId by PhotoRepository.profilePhotoId.collectAsStateWithLifecycle()
    val progressPhotos by PhotoRepository.progress.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    // Muda depois de importar um backup, para os campos de texto relerem o perfil.
    var reloadKey by remember { mutableIntStateOf(0) }
    var showEquipment by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<PendingImport?>(null) }

    // Relido sempre que a tela volta (a pessoa pode ter ligado as notificações nas configurações).
    var notificationsOn by remember { mutableStateOf(RestAlarm.canNotify()) }
    LifecycleResumeEffect(Unit) {
        notificationsOn = RestAlarm.canNotify()
        onPauseOrDispose { }
    }

    /** Toda mudança grava na hora, sempre a partir do perfil mais recente. */
    fun update(transform: (UserProfile) -> UserProfile) {
        AppRepository.saveProfile(transform(AppRepository.profile.value))
    }

    fun message(text: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(text)
        }
    }

    val backup = rememberBackupActions(
        export = { AppRepository.exportAll() },
        onOpened = { read ->
            read.mapCatching { checkBackup(it) }.fold(
                onSuccess = { pendingImport = it },
                onFailure = { e -> message(humanImportError(e)) },
            )
        },
        message = ::message,
    )

    val version = remember { appVersion() }

    val photoPicker = rememberPhotoPicker(
        onPicked = { picked ->
            scope.launch {
                if (!PhotoRepository.setProfilePhoto(picked)) message("Não foi possível usar esta foto. Tente outra.")
            }
        },
        onError = ::message,
    )

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
        ) {
            item(key = "header") {
                ScreenHeader(title = "Perfil", eyebrow = "Seus dados ficam só neste celular")
            }

            item(key = "card") {
                ProfileCard(
                    profile = profile,
                    photoId = photoId,
                    picker = photoPicker,
                    modifier = Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.lg),
                )
            }

            if (photoPicker.available) {
                item(key = "photos") {
                    Box(Modifier.padding(horizontal = Spacing.screen)) {
                        Section("Fotos do progresso") {
                            SectionRow(
                                icon = Icons.Filled.PhotoLibrary,
                                title = "Fotos do corpo",
                                subtitle = when (progressPhotos.size) {
                                    0 -> "Tire fotos com data e compare o antes e depois"
                                    1 -> "1 foto · ${progressPhotos.first().date.format(PhotoDate)}"
                                    else -> "${progressPhotos.size} fotos · ${progressPhotos.last().date.format(PhotoDate)} a ${progressPhotos.first().date.format(PhotoDate)}"
                                },
                                onClick = onOpenProgressPhotos,
                                trailing = {
                                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                                },
                            )
                        }
                    }
                }
            }

            item(key = "you") {
                Box(Modifier.padding(horizontal = Spacing.screen)) {
                    Section("Você") {
                        PersonalFields(profile = profile, reloadKey = reloadKey, update = ::update)
                    }
                }
            }

            item(key = "training") {
                Box(Modifier.padding(horizontal = Spacing.screen)) {
                    Section("Treino") {
                        Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                            NumberStepper(
                                value = profile.defaultRestSec,
                                onValueChange = { v -> update { it.copy(defaultRestSec = v) } },
                                step = 15,
                                min = 15,
                                max = 600,
                                label = "Descanso padrão entre séries",
                                unit = "s",
                            )
                            Hint(
                                if (profile.defaultRestSec == BuilderLogic.FACTORY_REST_SEC) {
                                    "Em 90 s, cada exercício que você adiciona a um treino vem com o descanso sugerido para ele. Mude o valor para usar o seu em todos."
                                } else {
                                    "Cada exercício que você adiciona a um treino vem com ${formatRest(profile.defaultRestSec)} de descanso. Volte para 90 s para usar o sugerido de cada exercício."
                                },
                            )
                            NumberStepper(
                                value = profile.weightStepKg,
                                onValueChange = { v -> update { it.copy(weightStepKg = v) } },
                                step = 0.5,
                                min = 0.5,
                                max = 20.0,
                                label = "Incremento de carga",
                                unit = "kg",
                            )
                            Hint("Quanto subir quando você bate as repetições.")
                        }
                    }
                }
            }

            item(key = "gym") {
                Box(Modifier.padding(horizontal = Spacing.screen)) {
                    Section("Minha academia") {
                        val saved = profile.availableEquipment
                        SectionRow(
                            icon = Icons.Filled.Warehouse,
                            title = "Equipamentos disponíveis",
                            subtitle = when {
                                saved.isEmpty() -> "Todos (sem filtro)"
                                saved == CondoPreset -> "Academia do condomínio · ${saved.size} equipamentos"
                                else -> "${saved.size} de ${Equipment.entries.size} equipamentos"
                            },
                            onClick = { showEquipment = true },
                            trailing = {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                            },
                        )
                    }
                }
            }

            item(key = "alerts") {
                Box(Modifier.padding(horizontal = Spacing.screen)) {
                    Section("Alertas") {
                        Column {
                            if (!notificationsOn && !isWeb) {
                                SectionRow(
                                    icon = Icons.Filled.NotificationsOff,
                                    title = "Notificações desligadas · Ativar",
                                    subtitle = "Sem elas, a contagem do descanso não aparece com a tela bloqueada",
                                    onClick = { RestAlarm.openNotificationSettings() },
                                    trailing = {
                                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextSecondary)
                                    },
                                )
                                HorizontalDivider(color = OutlineSoft)
                            }
                            SwitchRow(
                                icon = Icons.Filled.Vibration,
                                title = "Vibrar no fim do descanso",
                                checked = profile.restAlertVibrate,
                                onChange = { on -> update { it.copy(restAlertVibrate = on) } },
                            )
                            HorizontalDivider(color = OutlineSoft)
                            SwitchRow(
                                icon = Icons.Filled.MusicNote,
                                title = "Som no fim do descanso",
                                checked = profile.restAlertSound,
                                onChange = { on -> update { it.copy(restAlertSound = on) } },
                            )
                            HorizontalDivider(color = OutlineSoft)
                            SwitchRow(
                                icon = Icons.Filled.LightMode,
                                title = "Manter a tela ligada",
                                subtitle = "Durante o treino",
                                checked = profile.keepScreenOn,
                                onChange = { on -> update { it.copy(keepScreenOn = on) } },
                            )
                        }
                    }
                }
            }

            item(key = "data") {
                Box(Modifier.padding(horizontal = Spacing.screen)) {
                    Section("Dados") {
                        Column {
                            SectionRow(
                                icon = Icons.Filled.FileDownload,
                                title = "Salvar backup em arquivo",
                                subtitle = "Treinos, histórico, perfil e exercícios próprios (.json)",
                                onClick = { backup.save(backupFileName()) },
                            )
                            HorizontalDivider(color = OutlineSoft)
                            SectionRow(
                                icon = Icons.Filled.Share,
                                title = "Enviar backup",
                                subtitle = "Para o Drive, e-mail ou WhatsApp",
                                onClick = { backup.share(backupFileName()) },
                            )
                            HorizontalDivider(color = OutlineSoft)
                            SectionRow(
                                icon = Icons.Filled.FileUpload,
                                title = "Importar backup",
                                subtitle = "Escolha um arquivo .json do Fullsterkur",
                                onClick = { backup.open() },
                            )
                        }
                    }
                }
            }

            item(key = "about") {
                Box(Modifier.padding(horizontal = Spacing.screen)) {
                    Section("Sobre") {
                        SectionRow(
                            icon = Icons.Filled.Info,
                            title = "Fullsterkur",
                            subtitle = "Versão $version · Highlands",
                        )
                    }
                }
            }

            item(key = "footer") {
                Text(
                    "Feito para treinar sem internet: nada sai do celular sem você mandar.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Spacing.xl),
                )
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).padding(Spacing.md),
        )
    }

    if (showEquipment) {
        EquipmentSheet(
            saved = profile.availableEquipment,
            onChange = { set -> update { it.copy(availableEquipment = set) } },
            onDismiss = { showEquipment = false },
        )
    }

    val toImport = pendingImport
    if (toImport != null) {
        ConfirmDialog(
            title = "Importar backup?",
            message = "O arquivo tem ${count(toImport.workouts, "treino salvo", "treinos salvos")} e " +
                "${count(toImport.sessions, "treino feito", "treinos feitos")}. Eles se juntam aos seus dados; " +
                "itens repetidos são substituídos e o perfil passa a ser o do arquivo.",
            confirmLabel = "Importar",
            onConfirm = {
                val result = runCatching { AppRepository.importAll(toImport.text) }
                result.fold(
                    onSuccess = { (w, s) ->
                        reloadKey++
                        message("Backup importado: ${count(w, "treino", "treinos")} e ${count(s, "sessão", "sessões")}.")
                    },
                    onFailure = { e -> message(humanImportError(e)) },
                )
            },
            onDismiss = { pendingImport = null },
            icon = Icons.Filled.FileUpload,
        )
    }
}

// ---------------------------------------------------------------- Campos pessoais

@Composable
private fun PersonalFields(profile: UserProfile, reloadKey: Int, update: ((UserProfile) -> UserProfile) -> Unit) {
    val currentYear = LocalDate.now().year
    var name by remember(reloadKey) { mutableStateOf(profile.name) }
    var weight by remember(reloadKey) { mutableStateOf(profile.weightKg?.let { formatStepperNumber(it) }.orEmpty()) }
    var height by remember(reloadKey) { mutableStateOf(profile.heightCm?.toString().orEmpty()) }
    var birth by remember(reloadKey) { mutableStateOf(profile.birthYear?.toString().orEmpty()) }

    val weightValue = parseDecimal(weight)
    val weightError = weight.isNotBlank() && (weightValue == null || weightValue !in 20.0..400.0)
    val heightValue = height.toIntOrNull()
    val heightError = height.isNotBlank() && (heightValue == null || heightValue !in 100..250)
    val birthValue = birth.toIntOrNull()
    val birthError = birth.isNotBlank() && (birthValue == null || birthValue !in 1900..(currentYear - 10))

    val numberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)

    Column(Modifier.padding(Spacing.md), verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        OutlinedTextField(
            value = name,
            onValueChange = { v ->
                name = v.take(40)
                update { it.copy(name = name.trim()) }
            },
            label = { Text("Nome") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = weight,
            onValueChange = { v ->
                val clean = v.filter { it.isDigit() || it == ',' || it == '.' }.take(6)
                if (clean.count { it == ',' || it == '.' } <= 1) {
                    weight = clean
                    val parsed = parseDecimal(clean)
                    when {
                        clean.isBlank() -> update { it.copy(weightKg = null) }
                        parsed != null && parsed in 20.0..400.0 -> update { it.copy(weightKg = parsed) }
                    }
                }
            },
            label = { Text("Peso") },
            suffix = { Text("kg") },
            isError = weightError,
            supportingText = {
                Text(if (weightError) "Digite um peso entre 20 e 400 kg (ex.: 82,5)" else "Usado na estimativa de calorias")
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
            OutlinedTextField(
                value = height,
                onValueChange = { v ->
                    val clean = v.filter { it.isDigit() }.take(3)
                    height = clean
                    val parsed = clean.toIntOrNull()
                    when {
                        clean.isBlank() -> update { it.copy(heightCm = null) }
                        parsed != null && parsed in 100..250 -> update { it.copy(heightCm = parsed) }
                    }
                },
                label = { Text("Altura") },
                suffix = { Text("cm") },
                isError = heightError,
                supportingText = { Text(if (heightError) "Entre 100 e 250" else " ") },
                singleLine = true,
                keyboardOptions = numberKeyboard,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = birth,
                onValueChange = { v ->
                    val clean = v.filter { it.isDigit() }.take(4)
                    birth = clean
                    val parsed = clean.toIntOrNull()
                    when {
                        clean.isBlank() -> update { it.copy(birthYear = null) }
                        parsed != null && parsed in 1900..(currentYear - 10) -> update { it.copy(birthYear = parsed) }
                    }
                },
                label = { Text("Nascimento") },
                isError = birthError,
                supportingText = {
                    val age = birthValue?.takeIf { !birthError }?.let { currentYear - it }
                    Text(
                        when {
                            birthError -> "Ano entre 1900 e ${currentYear - 10}"
                            age != null -> "$age anos"
                            else -> "Ano, ex.: 1990"
                        },
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            "Sexo (para as calorias)",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Sex.entries.forEach { sex ->
                Pill(
                    text = sex.label,
                    selected = profile.sex == sex,
                    onClick = { update { it.copy(sex = sex) } },
                )
            }
            Pill(
                text = "Prefiro não dizer",
                selected = profile.sex == null,
                onClick = { update { it.copy(sex = null) } },
            )
        }
    }
}

@Composable
private fun SwitchRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    SectionRow(
        icon = icon,
        title = title,
        subtitle = subtitle,
        onClick = { onChange(!checked) },
        trailing = { Switch(checked = checked, onCheckedChange = onChange) },
    )
}

@Composable
private fun Hint(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = Spacing.xs),
    )
}

// ---------------------------------------------------------------- Lógica

/** Aceita "82,5" e "82.5". Null se não for um número finito. */
private fun parseDecimal(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

private fun formatRest(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

private fun count(n: Int, one: String, many: String): String = if (n == 1) "1 $one" else "$n $many"

private fun backupFileName(): String = "fullsterkur-backup-${LocalDate.now()}.json"

/** Confere se o texto parece um backup (lança exceção com mensagem humana se não). */
private fun checkBackup(text: String): PendingImport {
    val o = runCatching { JSONObject(text) }.getOrNull()
        ?: throw IllegalArgumentException("Este arquivo não é um backup do Fullsterkur.")
    require(o.has("workouts") || o.has("sessions")) { "Este arquivo não é um backup do Fullsterkur." }
    val workouts = o.optJSONArray("workouts")?.length() ?: 0
    val sessions = o.optJSONArray("sessions")?.length() ?: 0
    return PendingImport(text, workouts, sessions)
}

/** Só mostra mensagens que nós mesmos escrevemos (em pt-BR); o resto vira uma frase genérica. */
private fun humanImportError(e: Throwable): String {
    val msg = e.message
    return if (e is IllegalArgumentException && msg != null && !msg.contains("JSON")) {
        msg
    } else {
        "Não foi possível ler este backup. Escolha um arquivo .json salvo pelo Fullsterkur."
    }
}

private val PhotoDate: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.forLanguageTag("pt-BR"))

/** Cartão do topo: foto (ou iniciais) e três números (treinos feitos, treinos salvos, peso). */
@Composable
private fun ProfileCard(
    profile: UserProfile,
    photoId: String?,
    picker: PhotoPicker,
    modifier: Modifier = Modifier,
) {
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val workouts by AppRepository.workouts.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    Column(
        modifier
            .fillMaxWidth()
            .sceneBackground(glowX = 0.2f, glowY = 0.2f, glowAlpha = 0.26f)
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Box {
                ProfileAvatar(
                    name = profile.name,
                    photoId = photoId,
                    size = 72.dp,
                    onClick = if (picker.available) ({ menu = true }) else null,
                    clickLabel = if (photoId == null) "Adicionar foto do perfil" else "Trocar foto do perfil",
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Tirar foto") },
                        leadingIcon = { Icon(Icons.Filled.PhotoCamera, contentDescription = null) },
                        onClick = { menu = false; picker.camera() },
                    )
                    DropdownMenuItem(
                        text = { Text("Escolher da galeria") },
                        leadingIcon = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null) },
                        onClick = { menu = false; picker.gallery() },
                    )
                    if (photoId != null) {
                        DropdownMenuItem(
                            text = { Text("Remover foto") },
                            leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                            onClick = { menu = false; PhotoRepository.removeProfilePhoto() },
                        )
                    }
                }
            }
            Column {
                Text(profile.name.ifBlank { "Seu nome" }, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text(
                    if (picker.available && photoId == null) "Toque no círculo para pôr sua foto" else "Fullsterkur",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column { BracketLabel("Feitos"); TwoToneNumber("${sessions.size}", "treinos") }
            Column { BracketLabel("Salvos"); TwoToneNumber("${workouts.size}", "treinos") }
            Column {
                BracketLabel("Peso")
                TwoToneNumber(profile.weightKg?.let { br.com.rumoaos5km.ui.builder.BuilderLogic.formatDecimal(it) } ?: "—", if (profile.weightKg != null) "kg" else null)
            }
        }
    }
}
