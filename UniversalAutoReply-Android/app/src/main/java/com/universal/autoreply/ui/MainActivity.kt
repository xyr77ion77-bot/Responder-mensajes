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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.universal.autoreply.AutoReplyApplication
import com.universal.autoreply.R
import com.universal.autoreply.adapters.channel.android.AutoReplyNotificationListener
import com.universal.autoreply.core.model.AIProviderPreset
import com.universal.autoreply.core.model.AIResponseStyle
import com.universal.autoreply.core.model.AccentTheme
import com.universal.autoreply.core.model.AppSettings
import com.universal.autoreply.core.model.AudienceMode
import com.universal.autoreply.core.model.ChatScope
import com.universal.autoreply.core.model.ContactInfo
import com.universal.autoreply.core.model.CooldownMode
import com.universal.autoreply.core.model.LogEntry
import com.universal.autoreply.core.model.LogLevel
import com.universal.autoreply.core.model.MatchType
import com.universal.autoreply.core.model.ReplyRule
import com.universal.autoreply.ui.theme.DiscordColors
import com.universal.autoreply.ui.theme.NexoBotTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AutoReplyApplication).container
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.factory(container))
            val settings by vm.settings.collectAsState()
            NexoBotTheme(accent = settings.accentTheme) {
                if (!settings.hasSeenWelcome) {
                    WelcomeScreen(
                        accent = settings.accentTheme,
                        onStart = { vm.completeWelcome() }
                    )
                } else {
                    NexoBotMainScaffold(vm, settings)
                }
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
private fun NexoBotBrandIcon(
    size: Dp,
    tintWithPrimary: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    val isDark = isSystemInDarkTheme()
    val resId = when {
        tintWithPrimary -> R.drawable.ic_nexobot_mono
        isDark -> R.drawable.ic_nexobot_cyan
        else -> R.drawable.ic_nexobot_dark
    }
    Image(
        painter = painterResource(resId),
        contentDescription = "NexoBot",
        colorFilter = if (tintWithPrimary) ColorFilter.tint(accentColor) else null,
        modifier = Modifier.size(size)
    )
}

@Composable
private fun WelcomeScreen(accent: AccentTheme, onStart: () -> Unit) {
    val accentColor = Color(accent.hex)
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                NexoBotBrandIcon(size = 82.dp, tintWithPrimary = true, accentColor = accentColor)
            }
            Spacer(Modifier.height(24.dp))
            Text(
                text = "NexoBot",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Autorespondedor universal con IA, filtros estilo WhatsApp y control total de tu voz.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text("Entrar a NexoBot", fontWeight = FontWeight.Bold, color = Color(0xFF111214))
            }
        }
    }
}

@Composable
private fun NexoBotMainScaffold(vm: MainViewModel, settings: AppSettings) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val logs by vm.logs.collectAsState()
    val phoneContacts by vm.phoneContacts.collectAsState()
    val isLoadingContacts by vm.isLoadingContacts.collectAsState()
    val testStatus by vm.testStatus.collectAsState()
    val isTesting by vm.isTestingAI.collectAsState()

    val channelTitle = when (selectedTab) {
        0 -> "# inicio"
        1 -> "# contactos"
        2 -> "# reglas"
        3 -> "# ia"
        else -> "# registro"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NexoBotBrandIcon(size = 28.dp, tintWithPrimary = true)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(channelTitle, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (settings.masterEnabled) DiscordColors.OnlineGreen
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    if (settings.masterEnabled) "NexoBot en línea" else "En pausa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Switch(
                        checked = settings.masterEnabled,
                        onCheckedChange = { enabled -> vm.updateSettings { it.copy(masterEnabled = enabled) } }
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Inicio") },
                    label = { Text("Inicio") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.Contacts, contentDescription = "Contactos") },
                    label = { Text("Chats") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Rule, contentDescription = "Reglas") },
                    label = { Text("Reglas") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.AutoAwesome, contentDescription = "IA") },
                    label = { Text("IA") }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.ListAlt, contentDescription = "Registro") },
                    label = { Text("Logs") }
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
                0 -> HomeScreen(settings, vm, onOpenContactsTab = { selectedTab = 1 })
                1 -> ContactsChatsScreen(settings, phoneContacts, isLoadingContacts, vm)
                2 -> RulesScreen(settings, vm)
                3 -> AISettingsScreen(settings, testStatus, isTesting, vm)
                4 -> LogsScreen(logs, vm)
            }
        }
    }
}

@Composable
private fun DiscordCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        content()
    }
}

@Composable
private fun HomeScreen(
    settings: AppSettings,
    vm: MainViewModel,
    onOpenContactsTab: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val hasListenerPermission = isNotificationListenerEnabled(context)
    var hasNotifPerm by remember { mutableStateOf(hasPostNotificationsPermission(context)) }
    var customPkg by remember { mutableStateOf("") }
    var showImportDialog by remember { mutableStateOf(false) }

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
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasListenerPermission) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DiscordColors.DangerRed.copy(alpha = 0.2f)),
                border = BorderStroke(1.dp, DiscordColors.DangerRed),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Permiso de lectura requerido", fontWeight = FontWeight.Bold)
                    Text("Activa el acceso a notificaciones para que NexoBot pueda detectar y responder mensajes.")
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = DiscordColors.DangerRed),
                        onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    ) { Text("Abrir ajustes", color = Color.White) }
                }
            }
        }

        if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            DiscordCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notificación de estado activo", fontWeight = FontWeight.SemiBold)
                        Text("Muestra si NexoBot está corriendo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Permitir")
                    }
                }
            }
        }

        // Selector de tonalidad del ícono y tema (usando el ícono verde/monocromo)
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Color del tema e ícono", fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = settings.accentTheme == theme,
                            onClick = { vm.updateSettings { it.copy(accentTheme = theme) } },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color(theme.hex))
                                )
                            },
                            label = { Text(theme.label) }
                        )
                    }
                }
            }
        }

        // Audiencia estilo WhatsApp
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("¿A quién responder?", fontWeight = FontWeight.Bold)
                AudienceMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { vm.updateSettings { it.copy(audienceMode = mode) } }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.audienceMode == mode,
                            onClick = { vm.updateSettings { it.copy(audienceMode = mode) } }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.label, fontWeight = FontWeight.Medium)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenContactsTab
                ) {
                    Icon(Icons.Default.Contacts, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Abrir pestaña Chats (${settings.excludedContacts.size} excluidos)")
                }
            }
        }

        // Cooldown global y por audiencia
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Cooldown (espera entre respuestas)", fontWeight = FontWeight.Bold)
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
                            .clickable { vm.updateSettings { it.copy(cooldownMode = mode) } }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = settings.cooldownMode == mode,
                            onClick = { vm.updateSettings { it.copy(cooldownMode = mode) } }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.label, fontWeight = FontWeight.Medium)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Canales
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Canales activos", fontWeight = FontWeight.Bold)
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
                    }) { Text("Añadir") }
                }
            }
        }

        // Grupos y horario
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    Toast.makeText(context, "JSON copiado", Toast.LENGTH_SHORT).show()
                }
            ) { Text("Exportar JSON") }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                onClick = { showImportDialog = true }
            ) { Text("Importar JSON") }
        }
    }

    if (showImportDialog) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Importar JSON") },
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
                    Toast.makeText(context, if (ok) "Importado" else "JSON inválido", Toast.LENGTH_SHORT).show()
                    if (ok) showImportDialog = false
                }) { Text("Importar") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun ContactsChatsScreen(
    settings: AppSettings,
    phoneContacts: List<ContactInfo>,
    isLoading: Boolean,
    vm: MainViewModel
) {
    var hasPerm by remember { mutableStateOf(vm.hasContactsPermission()) }
    var searchQuery by remember { mutableStateOf("") }
    // 0 = Excluidos de respuesta, 1 = Lista de cooldown
    var targetListMode by remember { mutableIntStateOf(0) }
    var manualName by remember { mutableStateOf("") }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPerm = granted
        if (granted) vm.refreshContacts(force = true)
    }

    LaunchedEffect(hasPerm) {
        if (hasPerm) vm.refreshContacts(force = false)
    }

    val activeSet = if (targetListMode == 0) settings.excludedContacts else settings.cooldownContacts
    val filtered = remember(phoneContacts, searchQuery) {
        if (searchQuery.isBlank()) phoneContacts
        else phoneContacts.filter {
            it.displayName.contains(searchQuery, ignoreCase = true) ||
                it.phoneNumber.contains(searchQuery)
        }
    }

    fun updateActiveSet(next: Set<String>) {
        vm.updateSettings {
            if (targetListMode == 0) it.copy(excludedContacts = next)
            else it.copy(cooldownContacts = next)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = targetListMode == 0,
                onClick = { targetListMode = 0 },
                label = { Text("Excluidos (${settings.excludedContacts.size})") }
            )
            FilterChip(
                selected = targetListMode == 1,
                onClick = { targetListMode = 1 },
                label = { Text("Cooldown (${settings.cooldownContacts.size})") }
            )
        }

        // Lupa de búsqueda + Selec. Todo + Recargar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Buscar contacto o número...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
            trailingIcon = {
                IconButton(onClick = {
                    if (hasPerm) vm.refreshContacts(force = true)
                    else launcher.launch(Manifest.permission.READ_CONTACTS)
                }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Recargar")
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "${filtered.size} chats • ${activeSet.size} marcados",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val allVisibleSelected = filtered.isNotEmpty() &&
                filtered.all { c -> activeSet.any { it.equals(c.displayName, ignoreCase = true) } }
            TextButton(onClick = {
                if (allVisibleSelected) {
                    val visibleLower = filtered.map { it.displayName.lowercase() }.toSet()
                    updateActiveSet(activeSet.filterNot { it.lowercase() in visibleLower }.toSet())
                } else {
                    updateActiveSet(activeSet + filtered.map { it.displayName })
                }
            }) {
                Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.padding(end = 4.dp))
                Text(if (allVisibleSelected) "Quitar todo" else "Selec. Todo")
            }
        }

        if (!hasPerm) {
            DiscordCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Conecta tus contactos", fontWeight = FontWeight.Bold)
                    Text(
                        "Concede acceso a la agenda para buscar y marcar chats rápidamente.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = { launcher.launch(Manifest.permission.READ_CONTACTS) }) {
                        Text("Conectar agenda")
                    }
                }
            }
        } else if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            if (phoneContacts.isEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = manualName,
                        onValueChange = { manualName = it },
                        label = { Text("Añadir nombre manual") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        val clean = manualName.trim()
                        if (clean.isNotEmpty()) {
                            updateActiveSet(activeSet + clean)
                            manualName = ""
                        }
                    }) { Text("Añadir") }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { "${it.id}_${it.displayName}" }) { contact ->
                    val isChecked = activeSet.any { it.equals(contact.displayName, ignoreCase = true) }
                    val initials = contact.displayName.take(1).uppercase()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val next = if (isChecked) {
                                    activeSet.filterNot { it.equals(contact.displayName, ignoreCase = true) }.toSet()
                                } else {
                                    activeSet + contact.displayName
                                }
                                updateActiveSet(next)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(initials, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.displayName, fontWeight = FontWeight.Medium)
                                if (contact.phoneNumber.isNotBlank()) {
                                    Text(
                                        contact.phoneNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = {
                                    val next = if (isChecked) {
                                        activeSet.filterNot { it.equals(contact.displayName, ignoreCase = true) }.toSet()
                                    } else {
                                        activeSet + contact.displayName
                                    }
                                    updateActiveSet(next)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RulesScreen(settings: AppSettings, vm: MainViewModel) {
    var editingRule by remember { mutableStateOf<ReplyRule?>(null) }
    var isNewRule by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                onClick = {
                    isNewRule = true
                    editingRule = ReplyRule(name = "Nueva regla")
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = "Añadir regla", tint = Color(0xFF111214))
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    "Prioridad de arriba hacia abajo. Variables: {nombre}, {hora}, {mensaje}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(settings.rules, key = { it.id }) { rule ->
                DiscordCard(modifier = Modifier.clickable {
                    isNewRule = false
                    editingRule = rule
                }) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.name, fontWeight = FontWeight.Bold)
                                val tags = buildList {
                                    add(rule.matchType.label)
                                    if (rule.useAI) add("IA") else add("Fija")
                                    if (rule.chatScope != ChatScope.ALL) add(rule.chatScope.label)
                                    if (rule.delaySeconds > 0) add("delay ${rule.delaySeconds}s")
                                }
                                Text(
                                    tags.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                                Icon(Icons.Default.ArrowUpward, contentDescription = "Subir")
                            }
                            IconButton(onClick = { vm.moveRule(rule.id, 1) }) {
                                Icon(Icons.Default.ArrowDownward, contentDescription = "Bajar")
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
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChatScope.entries.forEach { scope ->
                        FilterChip(
                            selected = chatScope == scope,
                            onClick = { chatScope = scope },
                            label = { Text(scope.label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(selected = targetChannel.isBlank(), onClick = { targetChannel = "" }, label = { Text("Todos") })
                    KNOWN_APPS.forEach { (pkg, label) ->
                        FilterChip(selected = targetChannel == pkg, onClick = { targetChannel = pkg }, label = { Text(label) })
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
                    label = { Text(if (useAI) "Respuesta de respaldo" else "Texto ({nombre}, {hora})") },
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
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        DiscordCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Habilitar integración con IA", fontWeight = FontWeight.Bold)
                Switch(
                    checked = ai.enabled,
                    onCheckedChange = { enabled -> vm.updateAIConfig { it.copy(enabled = enabled) } }
                )
            }
        }

        Text(
            "¿Qué te gustaría que NexoBot supiera sobre ti?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        OutlinedTextField(
            value = ai.userContext,
            onValueChange = { value ->
                if (value.length <= 500) vm.updateAIConfig { it.copy(userContext = value) }
            },
            placeholder = { Text("Ej: Soy diseñador freelance. Atiendo de 9am a 6pm...") },
            minLines = 3,
            supportingText = {
                Text("${ai.userContext.length}/500", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "¿Cómo te gustaría que respondiera?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AIResponseStyle.entries.chunked(2).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { style ->
                        val isSelected = ai.responseStyle == style
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { vm.updateAIConfig { it.copy(responseStyle = style) } },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(style.title, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(2.dp))
                                Text(style.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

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
            placeholder = { Text("VOZ\nHabla cercano y natural, evita frases robóticas...") },
            minLines = 5,
            supportingText = {
                Text("${ai.customInstructions.length}/4000", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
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

        Text("Conexión con API", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AIProviderPreset.entries.forEach { preset ->
                FilterChip(
                    selected = ai.provider == preset,
                    onClick = {
                        vm.updateAIConfig {
                            it.copy(provider = preset, baseUrl = preset.defaultBaseUrl, model = preset.defaultModel)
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
            label = { Text("API Key (cifrada)") },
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
                    vm.updateAIConfig { it.copy(maxTokens = raw.filter(Char::isDigit).toIntOrNull() ?: 180) }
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
                label = { Text("Historial") },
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
                CircularProgressIndicator(modifier = Modifier.size(18.dp).padding(end = 8.dp), strokeWidth = 2.dp)
            }
            Text("Probar conexión con IA")
        }
        if (!testStatus.isNullOrBlank()) {
            DiscordCard { Text(testStatus, modifier = Modifier.padding(12.dp)) }
        }
    }
}

@Composable
private fun LogsScreen(logs: List<LogEntry>, vm: MainViewModel) {
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Actividad reciente", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            TextButton(onClick = { vm.clearLogs() }) { Text("Limpiar") }
        }
        if (logs.isEmpty()) {
            Text("Aún no hay eventos registrados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(logs, key = { it.id }) { entry ->
                    val badgeColor = when (entry.level) {
                        LogLevel.SENT -> DiscordColors.OnlineGreen
                        LogLevel.SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
                        LogLevel.ERROR -> DiscordColors.DangerRed
                        LogLevel.INFO -> MaterialTheme.colorScheme.primary
                    }
                    val prefix = when (entry.level) {
                        LogLevel.SENT -> "Enviado"
                        LogLevel.SKIPPED -> "Omitido"
                        LogLevel.ERROR -> "Error"
                        LogLevel.INFO -> "Info"
                    }
                    DiscordCard {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(badgeColor))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "${formatter.format(Date(entry.timestampMillis))} • $prefix • ${entry.sender}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(entry.summary, style = MaterialTheme.typography.bodySmall)
                            Text(entry.channel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
