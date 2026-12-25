package com.universal.autoreply.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.universal.autoreply.AutoReplyApplication
import com.universal.autoreply.adapters.channel.android.AutoReplyNotificationListener
import com.universal.autoreply.core.model.AIProviderPreset
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.FilterMode
import com.universal.autoreply.core.model.LogEntry
import com.universal.autoreply.core.model.LogLevel
import com.universal.autoreply.core.model.MatchType
import com.universal.autoreply.core.model.ReplyRule
import com.universal.autoreply.ui.theme.UniversalAutoReplyTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AutoReplyApplication).container
        setContent {
            UniversalAutoReplyTheme {
                val vm: MainViewModel = viewModel(factory = MainViewModel.factory(container))
                AutoReplyAppScreen(vm)
            }
        }
    }
}

private val KNOWN_APPS = listOf(
    "com.whatsapp" to "WhatsApp",
    "com.whatsapp.w4b" to "WhatsApp Business",
    "org.telegram.messenger" to "Telegram",
    "com.instagram.android" to "Instagram",
    "com.facebook.orca" to "Messenger",
    "org.thoughtcrime.securesms" to "Signal"
)

@Composable
private fun AutoReplyAppScreen(vm: MainViewModel) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val settings by vm.settings.collectAsState()
    val logs by vm.logs.collectAsState()
    val testStatus by vm.testStatus.collectAsState()
    val isTesting by vm.isTestingAI.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                    label = { Text("Inicio") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Rule, contentDescription = "Reglas") },
                    label = { Text("Reglas") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "IA") },
                    label = { Text("IA") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.ListAlt, contentDescription = "Registro") },
                    label = { Text("Registro") }
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (selectedTab) {
                0 -> HomeScreen(settings, vm)
                1 -> RulesScreen(settings, vm)
                2 -> AISettingsScreen(settings, testStatus, isTesting, vm)
                3 -> LogsScreen(logs, vm)
            }
        }
    }
}

@Composable
private fun HomeScreen(settings: AppSettings, vm: MainViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val hasPermission = isNotificationListenerEnabled(context)
    var customPkg by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Universal AutoReply",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        if (!hasPermission) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Permiso requerido",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("Activa el acceso a notificaciones para detectar y responder mensajes.")
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }) {
                        Text("Abrir ajustes")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Autorespondedor activo", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (settings.masterEnabled) "Escuchando canales habilitados" else "En pausa",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = settings.masterEnabled,
                    onCheckedChange = { enabled -> vm.updateSettings { it.copy(masterEnabled = enabled) } }
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Apps / Canales activos", style = MaterialTheme.typography.titleMedium)
                KNOWN_APPS.forEach { (pkg, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label)
                        Switch(
                            checked = pkg in settings.enabledChannels,
                            onCheckedChange = { vm.toggleChannel(pkg) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = customPkg,
                        onValueChange = { customPkg = it },
                        label = { Text("Paquete personalizado") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val cleaned = customPkg.trim()
                        if (cleaned.isNotEmpty()) {
                            vm.updateSettings { it.copy(enabledChannels = it.enabledChannels + cleaned) }
                            customPkg = ""
                        }
                    }) {
                        Text("Añadir")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Filtros y control de spam", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Ignorar grupos")
                    Switch(
                        checked = settings.ignoreGroups,
                        onCheckedChange = { ignore -> vm.updateSettings { it.copy(ignoreGroups = ignore) } }
                    )
                }

                OutlinedTextField(
                    value = settings.cooldownSeconds.toString(),
                    onValueChange = { raw ->
                        val parsed = raw.filter(Char::isDigit).toIntOrNull() ?: 0
                        vm.updateSettings { it.copy(cooldownSeconds = parsed) }
                    },
                    label = { Text("Cooldown por chat (segundos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.filterMode == mode,
                            onClick = { vm.updateSettings { it.copy(filterMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }

                if (settings.filterMode != FilterMode.ALL) {
                    OutlinedTextField(
                        value = settings.contactFilterList.joinToString(", "),
                        onValueChange = { raw ->
                            val list = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                            vm.updateSettings { it.copy(contactFilterList = list) }
                        },
                        label = { Text("Nombres separados por comas") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Horario activo")
                    Switch(
                        checked = settings.schedule.enabled,
                        onCheckedChange = { enabled ->
                            vm.updateSettings { it.copy(schedule = it.schedule.copy(enabled = enabled)) }
                        }
                    )
                }

                if (settings.schedule.enabled) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = settings.schedule.startHour.toString(),
                            onValueChange = { raw ->
                                val h = raw.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 23) ?: 9
                                vm.updateSettings { it.copy(schedule = it.schedule.copy(startHour = h)) }
                            },
                            label = { Text("Inicio (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = settings.schedule.endHour.toString(),
                            onValueChange = { raw ->
                                val h = raw.filter(Char::isDigit).toIntOrNull()?.coerceIn(0, 23) ?: 20
                                vm.updateSettings { it.copy(schedule = it.schedule.copy(endHour = h)) }
                            },
                            label = { Text("Fin (0-23)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = {
                    val json = vm.exportConfigJson(includeApiKey = false)
                    clipboard.setText(AnnotatedString(json))
                    Toast.makeText(context, "Configuración JSON copiada", Toast.LENGTH_SHORT).show()
                }
            ) {
                Text("Exportar JSON")
            }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { showImportDialog = true }
            ) {
                Text("Importar JSON")
            }
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Importar configuración JSON") },
            text = {
                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("Pega el JSON aquí") },
                    minLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val ok = vm.importConfigJson(jsonInput)
                    Toast.makeText(
                        context,
                        if (ok) "Configuración importada" else "JSON inválido",
                        Toast.LENGTH_SHORT
                    ).show()
                    if (ok) showImportDialog = false
                }) {
                    Text("Importar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun RulesScreen(settings: AppSettings, vm: MainViewModel) {
    var editingRule by remember { mutableStateOf<ReplyRule?>(null) }
    var isNewRule by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = {
                isNewRule = true
                editingRule = ReplyRule(name = "Nueva regla")
            }) {
                Icon(Icons.Default.Add, contentDescription = "Añadir regla")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Reglas de respuesta",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Se evalúan de arriba hacia abajo. La regla Por defecto se usa si ninguna coincide.",
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
            }
            items(settings.rules, key = { it.id }) { rule ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        isNewRule = false
                        editingRule = rule
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rule.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${rule.matchType.label}" +
                                    (if (rule.pattern.isNotBlank()) ": ${rule.pattern}" else "") +
                                    if (rule.useAI) " • IA" else " • Texto fijo",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Switch(
                            checked = rule.enabled,
                            onCheckedChange = { enabled -> vm.addOrUpdateRule(rule.copy(enabled = enabled)) }
                        )
                        IconButton(onClick = { vm.deleteRule(rule.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                        }
                    }
                }
            }
        }
    }

    editingRule?.let { initial ->
        RuleEditorDialog(
            initialRule = initial,
            isNew = isNewRule,
            onDismiss = { editingRule = null },
            onSave = { updated ->
                vm.addOrUpdateRule(updated)
                editingRule = null
            }
        )
    }
}

@Composable
private fun RuleEditorDialog(
    initialRule: ReplyRule,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ReplyRule) -> Unit
) {
    var name by remember { mutableStateOf(initialRule.name) }
    var matchType by remember { mutableStateOf(initialRule.matchType) }
    var pattern by remember { mutableStateOf(initialRule.pattern) }
    var replyText by remember { mutableStateOf(initialRule.replyText) }
    var useAI by remember { mutableStateOf(initialRule.useAI) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Nueva regla" else "Editar regla") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MatchType.entries.forEach { type ->
                        FilterChip(
                            selected = matchType == type,
                            onClick = { matchType = type },
                            label = { Text(type.label) }
                        )
                    }
                }
                if (matchType != MatchType.DEFAULT) {
                    OutlinedTextField(
                        value = pattern,
                        onValueChange = { pattern = it },
                        label = {
                            Text(
                                if (matchType == MatchType.KEYWORD) "Palabras separadas por comas"
                                else "Patrón"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Responder con IA")
                    Switch(checked = useAI, onCheckedChange = { useAI = it })
                }
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text(if (useAI) "Respuesta fija de respaldo" else "Texto de respuesta") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    initialRule.copy(
                        name = name.ifBlank { "Regla" },
                        matchType = matchType,
                        pattern = pattern,
                        replyText = replyText,
                        useAI = useAI
                    )
                )
            }) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun AISettingsScreen(
    settings: AppSettings,
    testStatus: String?,
    isTesting: Boolean,
    vm: MainViewModel
) {
    val ai = settings.aiConfig
    var showKey by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Configuración de IA (API)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Habilitar integración con IA", style = MaterialTheme.typography.titleMedium)
                Switch(
                    checked = ai.enabled,
                    onCheckedChange = { enabled -> vm.updateAIConfig { it.copy(enabled = enabled) } }
                )
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AIProviderPreset.entries.forEach { preset ->
                FilterChip(
                    selected = ai.provider == preset,
                    onClick = {
                        vm.updateAIConfig {
                            it.copy(
                                provider = preset,
                                baseUrl = preset.defaultBaseUrl,
                                model = preset.defaultModel
                            )
                        }
                    },
                    label = { Text(preset.displayName) }
                )
            }
        }

        OutlinedTextField(
            value = ai.baseUrl,
            onValueChange = { value -> vm.updateAIConfig { it.copy(baseUrl = value) } },
            label = { Text("Base URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = ai.model,
            onValueChange = { value -> vm.updateAIConfig { it.copy(model = value) } },
            label = { Text("Modelo") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = ai.apiKey,
            onValueChange = { value -> vm.updateAIConfig { it.copy(apiKey = value) } },
            label = { Text("API Key (almacenada cifrada)") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { showKey = !showKey }) {
                    Text(if (showKey) "Ocultar" else "Ver")
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = ai.systemPrompt,
            onValueChange = { value -> vm.updateAIConfig { it.copy(systemPrompt = value) } },
            label = { Text("System Prompt (tono y reglas)") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Temperatura: ${"%.1f".format(ai.temperature)}")
        Slider(
            value = ai.temperature.toFloat(),
            onValueChange = { value -> vm.updateAIConfig { it.copy(temperature = value.toDouble()) } },
            valueRange = 0f..1.5f
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = ai.maxTokens.toString(),
                onValueChange = { raw ->
                    val n = raw.filter(Char::isDigit).toIntOrNull() ?: 160
                    vm.updateAIConfig { it.copy(maxTokens = n) }
                },
                label = { Text("Max tokens") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = ai.historySize.toString(),
                onValueChange = { raw ->
                    val n = raw.filter(Char::isDigit).toIntOrNull() ?: 4
                    vm.updateAIConfig { it.copy(historySize = n.coerceIn(0, 20)) }
                },
                label = { Text("Historial (msgs)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = ai.fallbackReply,
            onValueChange = { value -> vm.updateAIConfig { it.copy(fallbackReply = value) } },
            label = { Text("Mensaje de respaldo si falla la IA") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Enviar respaldo si hay error de API")
            Switch(
                checked = ai.replyWithFallbackOnError,
                onCheckedChange = { flag -> vm.updateAIConfig { it.copy(replyWithFallbackOnError = flag) } }
            )
        }

        Button(
            onClick = { vm.testAIConnection() },
            enabled = !isTesting,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isTesting) {
                CircularProgressIndicator(
                    modifier = Modifier
                        .height(18.dp)
                        .padding(end = 8.dp),
                    strokeWidth = 2.dp
                )
            }
            Text("Probar conexión con IA")
        }

        if (!testStatus.isNullOrBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(testStatus, modifier = Modifier.padding(12.dp))
            }
        }
    }
}

@Composable
private fun LogsScreen(logs: List<LogEntry>, vm: MainViewModel) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Registro reciente",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { vm.clearLogs() }) {
                Text("Limpiar")
            }
        }

        if (logs.isEmpty()) {
            Text("Aún no hay eventos registrados.", style = MaterialTheme.typography.bodyMedium)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(logs, key = { it.id }) { entry ->
                    val prefix = when (entry.level) {
                        LogLevel.SENT -> "Enviado"
                        LogLevel.SKIPPED -> "Omitido"
                        LogLevel.ERROR -> "Error"
                        LogLevel.INFO -> "Info"
                    }
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                "${formatter.format(Date(entry.timestampMillis))} • $prefix • ${entry.sender}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(entry.summary, style = MaterialTheme.typography.bodySmall)
                            Text(entry.channel, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
    val cn = ComponentName(context, AutoReplyNotificationListener::class.java)
    return flat.contains(cn.flattenToString())
}
