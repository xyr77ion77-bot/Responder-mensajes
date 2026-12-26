package com.universal.autoreply.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.universal.autoreply.AutoReplyApplication
import com.universal.autoreply.adapters.channel.android.AutoReplyNotificationListener
import com.universal.autoreply.core.model.AIProviderPreset
import com.universal.autoreply.core.model.AIResponseStyle
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.AudienceMode
import com.universal.autoreply.core.model.ChatScope
import com.universal.autoreply.core.model.ContactInfo
import com.universal.autoreply.core.model.CooldownMode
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
    val phoneContacts by vm.phoneContacts.collectAsState()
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
                0 -> HomeScreen(settings, phoneContacts, vm)
                1 -> RulesScreen(settings, vm)
                2 -> AISettingsScreen(settings, testStatus, isTesting, vm)
                3 -> LogsScreen(logs, vm)
            }
        }
    }
}

@Composable
private fun HomeScreen(
    settings: AppSettings,
    phoneContacts: List<ContactInfo>,
    vm: MainViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val hasListenerPermission = isNotificationListenerEnabled(context)
    var hasContactsPerm by remember { mutableStateOf(vm.hasContactsPermission()) }
    var hasNotifPerm by remember { mutableStateOf(hasPostNotificationsPermission(context)) }
    var customPkg by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }

    // Selectores de contactos
    var showAudiencePicker by remember { mutableStateOf(false) }
    var showCooldownPicker by remember { mutableStateOf(false) }
    var showPerContactDialog by remember { mutableStateOf(false) }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPerm = granted
        if (granted) vm.refreshContacts()
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
        if (granted) vm.updateSettings { it }
    }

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

        if (!hasListenerPermission) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Permiso de lectura requerido", fontWeight = FontWeight.SemiBold)
                    Text("Activa el acceso a notificaciones para detectar y responder mensajes.")
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }) {
                        Text("Abrir ajustes")
                    }
                }
            }
        }

        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notificación de estado activo", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Permite mostrar si la app está en ejecución.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Button(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Permitir")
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
                        if (settings.masterEnabled) "En ejecución (notificación activa)" else "En pausa",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Switch(
                    checked = settings.masterEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPerm) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        vm.updateSettings { it.copy(masterEnabled = enabled) }
                    }
                )
            }
        }

        // Audiencia estilo WhatsApp
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("¿A quién responder?", style = MaterialTheme.typography.titleMedium)
                    if (!hasContactsPerm) {
                        TextButton(onClick = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) }) {
                            Icon(Icons.Default.Contacts, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                            Text("Conectar agenda")
                        }
                    }
                }

                AudienceMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if ((mode == AudienceMode.MY_CONTACTS || mode == AudienceMode.MY_CONTACTS_EXCEPT) && !hasContactsPerm) {
                                    contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                                vm.updateSettings { it.copy(audienceMode = mode) }
                            }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.audienceMode == mode,
                            onClick = {
                                if ((mode == AudienceMode.MY_CONTACTS || mode == AudienceMode.MY_CONTACTS_EXCEPT) && !hasContactsPerm) {
                                    contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                                vm.updateSettings { it.copy(audienceMode = mode) }
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.label, fontWeight = FontWeight.Medium)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (settings.audienceMode == AudienceMode.MY_CONTACTS_EXCEPT) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (!hasContactsPerm) contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                            else {
                                vm.refreshContacts()
                                showAudiencePicker = true
                            }
                        }
                    ) {
                        Text("Elegir excluidos (${settings.excludedContacts.size})")
                    }
                }
            }
        }

        // Cooldown estilo WhatsApp + por contacto específico
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cooldown (espera entre respuestas)", style = MaterialTheme.typography.titleMedium)

                OutlinedTextField(
                    value = settings.cooldownSeconds.toString(),
                    onValueChange = { raw ->
                        val parsed = raw.filter(Char::isDigit).toIntOrNull() ?: 0
                        vm.updateSettings { it.copy(cooldownSeconds = parsed) }
                    },
                    label = { Text("Tiempo global (segundos)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                CooldownMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                vm.updateSettings { it.copy(cooldownMode = mode) }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.cooldownMode == mode,
                            onClick = { vm.updateSettings { it.copy(cooldownMode = mode) } }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.label, fontWeight = FontWeight.Medium)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                if (settings.cooldownMode == CooldownMode.MY_CONTACTS_EXCEPT ||
                    settings.cooldownMode == CooldownMode.SELECTED_ONLY
                ) {
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            if (!hasContactsPerm) contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                            else {
                                vm.refreshContacts()
                                showCooldownPicker = true
                            }
                        }
                    ) {
                        val btnText = if (settings.cooldownMode == CooldownMode.SELECTED_ONLY) {
                            "Contactos con cooldown (${settings.cooldownContacts.size})"
                        } else {
                            "Excepciones sin cooldown (${settings.cooldownContacts.size})"
                        }
                        Text(btnText)
                    }
                }

                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showPerContactDialog = true }
                ) {
                    Text("Tiempos personalizados por contacto (${settings.perContactCooldownSeconds.size})")
                }
            }
        }

        // Canales / Apps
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

        // Grupos y horario
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                    clipboard.setText(AnnotatedString(vm.exportConfigJson(includeApiKey = false)))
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

    if (showAudiencePicker) {
        ContactPickerDialog(
            title = "Mis contactos excepto...",
            contacts = phoneContacts,
            initialSelected = settings.excludedContacts,
            onDismiss = { showAudiencePicker = false },
            onConfirm = { chosen ->
                vm.updateSettings { it.copy(excludedContacts = chosen) }
                showAudiencePicker = false
            }
        )
    }

    if (showCooldownPicker) {
        ContactPickerDialog(
            title = if (settings.cooldownMode == CooldownMode.SELECTED_ONLY) {
                "Elegir contactos con cooldown"
            } else {
                "Excepciones sin cooldown"
            },
            contacts = phoneContacts,
            initialSelected = settings.cooldownContacts,
            onDismiss = { showCooldownPicker = false },
            onConfirm = { chosen ->
                vm.updateSettings { it.copy(cooldownContacts = chosen) }
                showCooldownPicker = false
            }
        )
    }

    if (showPerContactDialog) {
        PerContactCooldownDialog(
            contacts = phoneContacts,
            currentMap = settings.perContactCooldownSeconds,
            onDismiss = { showPerContactDialog = false },
            onSave = { updatedMap ->
                vm.updateSettings { it.copy(perContactCooldownSeconds = updatedMap) }
                showPerContactDialog = false
            }
        )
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
                TextButton(onClick = { showImportDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ContactPickerDialog(
    title: String,
    contacts: List<ContactInfo>,
    initialSelected: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initialSelected) }
    var manualEntry by remember { mutableStateOf("") }

    val filtered = contacts.filter {
        search.isBlank() ||
            it.displayName.contains(search, ignoreCase = true) ||
            it.phoneNumber.contains(search)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$title (${selected.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Buscar contacto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (contacts.isEmpty()) {
                    Text(
                        "No se encontraron contactos o falta permiso. También puedes añadir un nombre exacto:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = manualEntry,
                            onValueChange = { manualEntry = it },
                            label = { Text("Nombre") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            val clean = manualEntry.trim()
                            if (clean.isNotEmpty()) {
                                selected = selected + clean
                                manualEntry = ""
                            }
                        }) { Text("Añadir") }
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                        items(filtered, key = { "${it.id}_${it.displayName}" }) { c ->
                            val checked = selected.any { it.equals(c.displayName, ignoreCase = true) }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selected = if (checked) {
                                            selected.filterNot { it.equals(c.displayName, ignoreCase = true) }.toSet()
                                        } else {
                                            selected + c.displayName
                                        }
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        selected = if (checked) {
                                            selected.filterNot { it.equals(c.displayName, ignoreCase = true) }.toSet()
                                        } else {
                                            selected + c.displayName
                                        }
                                    }
                                )
                                Column {
                                    Text(c.displayName, fontWeight = FontWeight.Medium)
                                    if (c.phoneNumber.isNotBlank()) {
                                        Text(c.phoneNumber, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selected) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PerContactCooldownDialog(
    contacts: List<ContactInfo>,
    currentMap: Map<String, Int>,
    onDismiss: () -> Unit,
    onSave: (Map<String, Int>) -> Unit
) {
    var map by remember { mutableStateOf(currentMap.toMutableMap()) }
    var nameInput by remember { mutableStateOf("") }
    var secondsInput by remember { mutableStateOf("120") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cooldown por contacto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Asigna un tiempo de espera propio a contactos puntuales (ej. 0 para sin espera).",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Nombre") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = secondsInput,
                        onValueChange = { secondsInput = it.filter(Char::isDigit) },
                        label = { Text("Seg") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        val clean = nameInput.trim()
                        val sec = secondsInput.toIntOrNull() ?: 60
                        if (clean.isNotEmpty()) {
                            map = map.toMutableMap().apply { put(clean, sec) }
                            nameInput = ""
                        }
                    }
                ) {
                    Text("Añadir / Actualizar")
                }

                if (contacts.isNotEmpty() && nameInput.isNotBlank()) {
                    val suggestions = contacts.filter {
                        it.displayName.contains(nameInput, ignoreCase = true)
                    }.take(3)
                    suggestions.forEach { s ->
                        TextButton(onClick = { nameInput = s.displayName }) {
                            Text(s.displayName)
                        }
                    }
                }

                LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                    items(map.entries.toList(), key = { it.key }) { (contact, sec) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$contact — ${sec}s")
                            IconButton(onClick = {
                                map = map.toMutableMap().apply { remove(contact) }
                            }) {
                                Icon(Icons.Default.Delete, contentDescription = "Quitar")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(map) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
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
                    "Prioridad de arriba hacia abajo. Variables: {nombre}, {hora}, {mensaje}.",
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
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.name, fontWeight = FontWeight.SemiBold)
                                val tags = buildList {
                                    add(rule.matchType.label)
                                    if (rule.useAI) add("IA") else add("Fija")
                                    if (rule.chatScope != ChatScope.ALL) add(rule.chatScope.label)
                                    if (!rule.targetChannel.isNullOrBlank()) {
                                        add(KNOWN_APPS.firstOrNull { it.first == rule.targetChannel }?.second ?: rule.targetChannel)
                                    }
                                    if (rule.delaySeconds > 0) add("delay ${rule.delaySeconds}s")
                                }
                                Text(tags.joinToString(" • "), style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { enabled -> vm.addOrUpdateRule(rule.copy(enabled = enabled)) }
                            )
                        }
                        if (rule.pattern.isNotBlank()) {
                            Text("Patrón: ${rule.pattern}", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { vm.moveRule(rule.id, -1) }) {
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Subir prioridad")
                            }
                            IconButton(onClick = { vm.moveRule(rule.id, 1) }) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Bajar prioridad")
                            }
                            IconButton(onClick = { vm.deleteRule(rule.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                            }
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
    var caseSensitive by remember { mutableStateOf(initialRule.caseSensitive) }
    var chatScope by remember { mutableStateOf(initialRule.chatScope) }
    var targetChannel by remember { mutableStateOf(initialRule.targetChannel ?: "") }
    var delaySeconds by remember { mutableStateOf(initialRule.delaySeconds.toString()) }
    var overrideCooldown by remember { mutableStateOf(initialRule.overrideCooldownSeconds?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Nueva regla" else "Editar regla") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Tipo de coincidencia", style = MaterialTheme.typography.labelMedium)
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
                                when (matchType) {
                                    MatchType.KEYWORD, MatchType.CONTAINS_ALL -> "Palabras separadas por comas"
                                    else -> "Patrón"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Distinguir mayúsculas")
                        Switch(checked = caseSensitive, onCheckedChange = { caseSensitive = it })
                    }
                }
                Text("Ámbito de chat", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChatScope.entries.forEach { scope ->
                        FilterChip(
                            selected = chatScope == scope,
                            onClick = { chatScope = scope },
                            label = { Text(scope.label) }
                        )
                    }
                }
                Text("Canal específico (opcional)", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = targetChannel.isBlank(),
                        onClick = { targetChannel = "" },
                        label = { Text("Todos") }
                    )
                    KNOWN_APPS.forEach { (pkg, label) ->
                        FilterChip(
                            selected = targetChannel == pkg,
                            onClick = { targetChannel = pkg },
                            label = { Text(label) }
                        )
                    }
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
                    label = { Text(if (useAI) "Respuesta de respaldo" else "Texto (acepta {nombre}, {hora})") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = delaySeconds,
                        onValueChange = { delaySeconds = it.filter(Char::isDigit) },
                        label = { Text("Delay (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = overrideCooldown,
                        onValueChange = { overrideCooldown = it.filter(Char::isDigit) },
                        label = { Text("Cooldown (opc)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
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
                        useAI = useAI,
                        caseSensitive = caseSensitive,
                        chatScope = chatScope,
                        targetChannel = targetChannel.ifBlank { null },
                        delaySeconds = delaySeconds.toIntOrNull()?.coerceIn(0, 30) ?: 0,
                        overrideCooldownSeconds = overrideCooldown.toIntOrNull()
                    )
                )
            }) { Text("Guardar") }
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
            "Personaliza tu IA",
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

        // Bloque 1: Contexto del usuario
        Text(
            "¿Qué te gustaría que la IA supiera sobre ti para adaptar mejor sus respuestas?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = ai.userContext,
            onValueChange = { value ->
                if (value.length <= 500) vm.updateAIConfig { it.copy(userContext = value) }
            },
            placeholder = { Text("Ej: Soy diseñador freelance en Caracas. Atiendo de 9am a 6pm...") },
            minLines = 3,
            supportingText = {
                Text(
                    "${ai.userContext.length}/500",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        // Bloque 2: Selector de estilo en cuadrícula 2x2
        Text(
            "¿Cómo te gustaría que respondiera?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        val styles = AIResponseStyle.entries
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            styles.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEach { style ->
                        val isSelected = ai.responseStyle == style
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { vm.updateAIConfig { it.copy(responseStyle = style) } },
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surface
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(style.title, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(style.subtitle, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }

        // Bloque 3: Instrucción personalizada / Voz
        Text(
            "Instrucción personalizada: ¿Cómo debería comportarse?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = ai.customInstructions,
            onValueChange = { value ->
                if (value.length <= 4000) vm.updateAIConfig { it.copy(customInstructions = value) }
            },
            placeholder = { Text("VOZ\nHabla cercano y natural, evita frases robóticas, no prometas precios...") },
            minLines = 5,
            supportingText = {
                Text(
                    "${ai.customInstructions.length}/4000",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mantener contexto en la conversación")
            Switch(
                checked = ai.enableConversationContext,
                onCheckedChange = { flag -> vm.updateAIConfig { it.copy(enableConversationContext = flag) } }
            )
        }

        // Bloque técnico API
        Text(
            "Conexión con API",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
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
                    val n = raw.filter(Char::isDigit).toIntOrNull() ?: 180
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
            TextButton(onClick = { vm.clearLogs() }) { Text("Limpiar") }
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

private fun hasPostNotificationsPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else true
}
