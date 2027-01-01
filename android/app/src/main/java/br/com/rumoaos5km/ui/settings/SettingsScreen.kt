@file:OptIn(ExperimentalLayoutApi::class)

package br.com.rumoaos5km.ui.settings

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
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.rumoaos5km.data.catalog.Equipment
import br.com.rumoaos5km.data.model.Sex
import br.com.rumoaos5km.data.model.UserProfile
import br.com.rumoaos5km.data.store.AppRepository
import br.com.rumoaos5km.notify.RestAlarm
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
import org.json.JSONObject
import java.io.File
import java.time.LocalDate

/** Backup lido e validado, esperando a confirmação da pessoa. */
private data class PendingImport(val text: String, val workouts: Int, val sessions: Int)

/** Aba Perfil: dados da pessoa, preferências do treino e backup. */
@Composable
fun SettingsScreen() {
    val profile by AppRepository.profile.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    // Muda depois de importar um backup, para os campos de texto relerem o perfil.
    var reloadKey by remember { mutableIntStateOf(0) }
    var showEquipment by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<PendingImport?>(null) }

    // Relido sempre que a tela volta (a pessoa pode ter ligado as notificações nas configurações).
    var notificationsOn by remember { mutableStateOf(RestAlarm.canNotify(context)) }
    LifecycleResumeEffect(Unit) {
        notificationsOn = RestAlarm.canNotify(context)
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

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) exportTo(context, uri, scope, ::message)
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val read = withContext(Dispatchers.IO) { runCatching { readBackup(context, uri) } }
                read.fold(
                    onSuccess = { pendingImport = it },
                    onFailure = { e -> message(humanImportError(e)) },
                )
            }
        }
    }

    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
    }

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
                ProfileCard(profile, Modifier.padding(horizontal = Spacing.screen).padding(bottom = Spacing.lg))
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
                            if (!notificationsOn) {
                                SectionRow(
                                    icon = Icons.Filled.NotificationsOff,
                                    title = "Notificações desligadas · Ativar",
                                    subtitle = "Sem elas, a contagem do descanso não aparece com a tela bloqueada",
                                    onClick = { openNotificationSettings(context) },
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
                                onClick = {
                                    try {
                                        saveLauncher.launch(backupFileName())
                                    } catch (e: ActivityNotFoundException) {
                                        message("Nenhum app para salvar arquivos foi encontrado.")
                                    }
                                },
                            )
                            HorizontalDivider(color = OutlineSoft)
                            SectionRow(
                                icon = Icons.Filled.Share,
                                title = "Enviar backup",
                                subtitle = "Para o Drive, e-mail ou WhatsApp",
                                onClick = { shareBackup(context, scope, ::message) },
                            )
                            HorizontalDivider(color = OutlineSoft)
                            SectionRow(
                                icon = Icons.Filled.FileUpload,
                                title = "Importar backup",
                                subtitle = "Escolha um arquivo .json do Fullsterkur",
                                onClick = {
                                    try {
                                        openLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                                    } catch (e: ActivityNotFoundException) {
                                        message("Nenhum app para abrir arquivos foi encontrado.")
                                    }
                                },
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

/** Abre a tela de notificações do app nas configurações do Android (cai nos detalhes do app se não houver). */
private fun openNotificationSettings(context: Context) {
    val notif = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(notif)
    } catch (e: ActivityNotFoundException) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}

private fun formatRest(sec: Int): String = "%d:%02d".format(sec / 60, sec % 60)

private fun count(n: Int, one: String, many: String): String = if (n == 1) "1 $one" else "$n $many"

private fun backupFileName(): String = "fullsterkur-backup-${LocalDate.now()}.json"

/** Lê o arquivo escolhido e confere se parece um backup (lança exceção com mensagem humana se não). */
private fun readBackup(context: Context, uri: Uri): PendingImport {
    val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }
        ?: throw IllegalArgumentException("Não foi possível abrir o arquivo.")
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

private fun exportTo(context: Context, uri: Uri, scope: CoroutineScope, message: (String) -> Unit) {
    scope.launch {
        val ok = withContext(Dispatchers.IO) {
            runCatching {
                val text = AppRepository.exportAll()
                val out = context.contentResolver.openOutputStream(uri, "wt")
                    ?: throw IllegalStateException("sem saída")
                out.use { it.write(text.toByteArray(Charsets.UTF_8)) }
            }.isSuccess
        }
        message(if (ok) "Backup salvo." else "Não foi possível salvar o backup. Tente de novo.")
    }
}

private fun shareBackup(context: Context, scope: CoroutineScope, message: (String) -> Unit) {
    scope.launch {
        val file = withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "compartilhar").apply { mkdirs() }
                File(dir, backupFileName()).apply { writeText(AppRepository.exportAll(), Charsets.UTF_8) }
            }.getOrNull()
        }
        if (file == null) {
            message("Não foi possível preparar o backup. Tente de novo.")
            return@launch
        }
        val sent = runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.arquivos", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Backup do Fullsterkur")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, "Enviar backup").apply {
                if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }.isSuccess
        if (!sent) message("Nenhum app disponível para enviar o backup.")
    }
}

/** Cartão do topo: iniciais grandes e três números (treinos feitos, treinos salvos, peso). */
@Composable
private fun ProfileCard(profile: br.com.rumoaos5km.data.model.UserProfile, modifier: Modifier = Modifier) {
    val sessions by AppRepository.sessions.collectAsStateWithLifecycle()
    val workouts by AppRepository.workouts.collectAsStateWithLifecycle()
    val initials = profile.name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        .let { parts -> (parts.take(1) + parts.drop(1).takeLast(1)).joinToString("") { it.take(1).uppercase() } }
        .ifEmpty { "?" }
    Column(
        modifier
            .fillMaxWidth()
            .sceneBackground(glowX = 0.2f, glowY = 0.2f, glowAlpha = 0.26f)
            .padding(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(BrandBlue),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials, style = MaterialTheme.typography.headlineSmall, color = Black)
            }
            Column {
                Text(profile.name.ifBlank { "Seu nome" }, style = MaterialTheme.typography.headlineSmall, color = TextPrimary)
                Text("Fullsterkur", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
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
