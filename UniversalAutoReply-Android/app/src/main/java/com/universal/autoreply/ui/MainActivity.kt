package com.universal.autoreply.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Rule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.universal.autoreply.core.engine.SimulationResult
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
import com.universal.autoreply.core.model.ThemeMode
import com.universal.autoreply.ui.components.AnimatedNexoBotLogo
import com.universal.autoreply.ui.theme.DiscordColors
import com.universal.autoreply.ui.theme.NexoBotTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class NavSection(val title: String, val icon: ImageVector) {
    HOME("# inicio", Icons.Default.Home),
    CHATS("# chats", Icons.Default.Contacts),
    RULES("# reglas", Icons.Default.Rule),
    AI("# ia", Icons.Default.AutoAwesome),
    SIMULATOR("# simulador", Icons.Default.BugReport),
    LOGS("# registro", Icons.Default.ListAlt),
    SETTINGS("# configuraciones", Icons.Default.Settings),
    HELP("# ayuda", Icons.Default.HelpOutline),
    ABOUT("# acerca-de", Icons.Default.Info)
}

private val KNOWN_APPS = listOf(
    "com.whatsapp" to "WhatsApp",
    "com.whatsapp.w4b" to "WhatsApp Business",
    "org.telegram.messenger" to "Telegram",
    "com.instagram.android" to "Instagram",
    "com.facebook.orca" to "Messenger",
    "org.thoughtcrime.securesms" to "Signal"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AutoReplyApplication).container
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.factory(container))
            val settings by vm.settings.collectAsState()
            NexoBotTheme(themeMode = settings.themeMode, accent = settings.accentTheme) {
                if (!settings.hasSeenWelcome) {
                    WelcomeScreen(
                        accent = settings.accentTheme,
                        onStart = { vm.completeWelcome() }
                    )
                } else {
                    DiscordShell(vm, settings)
                }
            }
        }
    }
}

@Composable
private fun NexoBotBrandIcon(
    size: Dp,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Image(
        painter = painterResource(R.drawable.ic_nexobot_mono),
        contentDescription = "NexoBot",
        colorFilter = ColorFilter.tint(accentColor),
        modifier = Modifier.size(size)
    )
}

@Composable
private fun WelcomeScreen(accent: AccentTheme, onStart: () -> Unit) {
    val accentColor = Color(accent.hex)
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedNexoBotLogo(
                lineColor = MaterialTheme.colorScheme.onSurface,
                fillColor = accentColor,
                modifier = Modifier.size(240.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "NEXOBOT",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Conectando tus canales con tu voz en IA",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Entrar a NexoBot", fontWeight = FontWeight.Bold, color = Color(0xFF111214))
            }
        }
    }
}

@Composable
private fun DiscordShell(vm: MainViewModel, settings: AppSettings) {
    var activeSection by remember { mutableStateOf(NavSection.HOME) }
    val logs by vm.logs.collectAsState()
    val phoneContacts by vm.phoneContacts.collectAsState()
    val isLoadingContacts by vm.isLoadingContacts.collectAsState()
    val testStatus by vm.testStatus.collectAsState()
    val isTesting by vm.isTestingAI.collectAsState()
    val simResult by vm.simResult.collectAsState()
    val isSimulating by vm.isSimulating.collectAsState()

    val accentColor = Color(settings.accentTheme.hex)

    Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Rail lateral izquierdo estilo Discord
        Column(
            modifier = Modifier
                .width(62.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()).weight(1f, fill = false)
            ) {
                // Botón principal NexoBot
                RailIconButton(
                    selected = activeSection == NavSection.HOME,
                    accent = accentColor,
                    onClick = { activeSection = NavSection.HOME }
                ) {
                    NexoBotBrandIcon(
                        size = 26.dp,
                        accentColor = if (activeSection == NavSection.HOME) Color(0xFF111214) else accentColor
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.width(30.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )

                listOf(
                    NavSection.CHATS,
                    NavSection.RULES,
                    NavSection.AI,
                    NavSection.SIMULATOR,
                    NavSection.LOGS
                ).forEach { section ->
                    RailIconButton(
                        selected = activeSection == section,
                        accent = accentColor,
                        onClick = { activeSection = section }
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = section.title,
                            tint = if (activeSection == section) Color(0xFF111214) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HorizontalDivider(
                    modifier = Modifier.width(30.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                )
                listOf(NavSection.SETTINGS, NavSection.HELP, NavSection.ABOUT).forEach { section ->
                    RailIconButton(
                        selected = activeSection == section,
                        accent = accentColor,
                        onClick = { activeSection = section }
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = section.title,
                            tint = if (activeSection == section) Color(0xFF111214) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Columna principal: cabecera + contenido + panel inferior de usuario estilo Discord
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Cabecera tipo canal de Discord
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = activeSection.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(
                                    if (settings.masterEnabled) DiscordColors.OnlineGreen
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (settings.masterEnabled) "En línea" else "En pausa",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Contenido de la sección activa
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeSection) {
                    NavSection.HOME -> HomeScreen(settings, vm, onNavigate = { activeSection = it })
                    NavSection.CHATS -> ContactsChatsScreen(settings, phoneContacts, isLoadingContacts, vm)
                    NavSection.RULES -> RulesScreen(settings, vm)
                    NavSection.AI -> AISettingsScreen(settings, testStatus, isTesting, vm)
                    NavSection.SIMULATOR -> SimulatorScreen(settings, simResult, isSimulating, vm)
                    NavSection.LOGS -> LogsScreen(logs, vm)
                    NavSection.SETTINGS -> SettingsScreen(settings, vm)
                    NavSection.HELP -> HelpScreen()
                    NavSection.ABOUT -> AboutScreen(settings)
                }
            }

            // Panel inferior de usuario estilo Discord (#232428)
            Surface(
                color = if (settings.themeMode == ThemeMode.LIGHT) MaterialTheme.colorScheme.surfaceVariant else DiscordColors.UserPanelDark
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            NexoBotBrandIcon(size = 20.dp, accentColor = accentColor)
                        }
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(
                                    if (settings.masterEnabled) DiscordColors.OnlineGreen
                                    else DiscordColors.IdleYellow
                                )
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("NexoBot", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Text(
                            if (settings.masterEnabled) "Escuchando ${settings.enabledChannels.size} apps" else "Pausado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { vm.updateSettings { it.copy(masterEnabled = !it.masterEnabled) } }) {
                        Icon(
                            imageVector = if (settings.masterEnabled) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Pausar o activar",
                            tint = if (settings.masterEnabled) DiscordColors.OnlineGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { activeSection = NavSection.SETTINGS }) {
                        Icon(
                            Icons.Default.Settings,
                            contentDescription = "Configuraciones",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RailIconButton(
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(if (selected) 34.dp else 0.dp)
                .clip(RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
                .background(MaterialTheme.colorScheme.onSurface)
        )
        Spacer(Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(if (selected) 14.dp else 22.dp))
                .background(if (selected) accent else MaterialTheme.colorScheme.surface)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            content()
        }
        Spacer(Modifier.width(8.dp))
    }
}

@Composable
private fun DiscordCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        content()
    }
}

@Composable
private fun HomeScreen(
    settings: AppSettings,
    vm: MainViewModel,
    onNavigate: (NavSection) -> Unit
) {
    val context = LocalContext.current
    val hasListener = isNotificationListenerEnabled(context)
    val hasNotif = hasPostNotificationsPermission(context)
    val ignoringBattery = isIgnoringBatteryOptimizations(context)

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) vm.updateSettings { it } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Alertas rápidas de salud del servicio
        if (!hasListener) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DiscordColors.DangerRed.copy(alpha = 0.2f)),
                border = BorderStroke(1.dp, DiscordColors.DangerRed),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Falta permiso de lectura de notificaciones", fontWeight = FontWeight.Bold)
                    Text("Sin este permiso NexoBot no puede ver ni responder mensajes.", style = MaterialTheme.typography.bodySmall)
                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = DiscordColors.DangerRed),
                        onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    ) { Text("Activar ahora", color = Color.White) }
                }
            }
        }

        if (!ignoringBattery) {
            DiscordCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Optimización de batería", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Desactívala para que Android no cierre NexoBot.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        runCatching {
                            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                        }
                    }) { Text("Ajustar") }
                }
            }
        }

        if (!hasNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            DiscordCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Notificación de estado", fontWeight = FontWeight.SemiBold)
                        Text("Permite ver si NexoBot está activo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                        Text("Permitir")
                    }
                }
            }
        }

        // Tarjeta de resumen rápido
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Estado rápido", fontWeight = FontWeight.Bold)
                Text("Audiencia: ${settings.audienceMode.label}", style = MaterialTheme.typography.bodySmall)
                Text("Reglas activas: ${settings.rules.count { it.enabled }} / ${settings.rules.size}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "IA: ${if (settings.aiConfig.enabled) "${settings.aiConfig.provider.displayName} (${settings.aiConfig.model})" else "Desactivada"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavSection.SIMULATOR) }
                    ) { Text("Probar bot") }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigate(NavSection.CHATS) }
                    ) { Text("Ver chats") }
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
                        Column {
                            Text(mode.label, fontWeight = FontWeight.Medium)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Canales
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            }
        }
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
    var targetListMode by remember { mutableIntStateOf(0) } // 0=Excluidos, 1=Cooldown
    var editingCooldownContact by remember { mutableStateOf<String?>(null) }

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
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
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

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Buscar contacto o número...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
            trailingIcon = {
                IconButton(onClick = {
                    if (hasPerm) vm.refreshContacts(force = true)
                    else launcher.launch(Manifest.permission.READ_CONTACTS)
                }) { Icon(Icons.Default.Refresh, contentDescription = "Recargar") }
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
                    val lower = filtered.map { it.displayName.lowercase() }.toSet()
                    updateActiveSet(activeSet.filterNot { it.lowercase() in lower }.toSet())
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
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Conecta tus contactos", fontWeight = FontWeight.Bold)
                    Text("Concede acceso a la agenda para buscar y marcar chats.", style = MaterialTheme.typography.bodySmall)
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
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { "${it.id}_${it.displayName}" }) { contact ->
                    val isChecked = activeSet.any { it.equals(contact.displayName, ignoreCase = true) }
                    val customCd = settings.perContactCooldownSeconds.entries
                        .firstOrNull { it.key.equals(contact.displayName, ignoreCase = true) }?.value
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth().clickable {
                            val next = if (isChecked) {
                                activeSet.filterNot { it.equals(contact.displayName, ignoreCase = true) }.toSet()
                            } else activeSet + contact.displayName
                            updateActiveSet(next)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(contact.displayName.take(1).uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(contact.displayName, fontWeight = FontWeight.Medium)
                                val sub = buildList {
                                    if (contact.phoneNumber.isNotBlank()) add(contact.phoneNumber)
                                    if (customCd != null) add("Cooldown: ${customCd}s")
                                }.joinToString(" • ")
                                if (sub.isNotBlank()) {
                                    Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { editingCooldownContact = contact.displayName }) {
                                Icon(Icons.Default.Timer, contentDescription = "Cooldown individual")
                            }
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = {
                                    val next = if (isChecked) {
                                        activeSet.filterNot { it.equals(contact.displayName, ignoreCase = true) }.toSet()
                                    } else activeSet + contact.displayName
                                    updateActiveSet(next)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    editingCooldownContact?.let { contactName ->
        val existing = settings.perContactCooldownSeconds.entries
            .firstOrNull { it.key.equals(contactName, ignoreCase = true) }?.value
        var secInput by remember { mutableStateOf(existing?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { editingCooldownContact = null },
            title = { Text("Cooldown para $contactName") },
            text = {
                OutlinedTextField(
                    value = secInput,
                    onValueChange = { secInput = it.filter(Char::isDigit) },
                    label = { Text("Segundos (vacío = usar global)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    val sec = secInput.toIntOrNull()
                    vm.updateSettings { current ->
                        val next = current.perContactCooldownSeconds.toMutableMap()
                        if (sec == null) next.remove(contactName) else next[contactName] = sec
                        current.copy(perContactCooldownSeconds = next)
                    }
                    editingCooldownContact = null
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { editingCooldownContact = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SimulatorScreen(
    settings: AppSettings,
    simResult: SimulationResult?,
    isSimulating: Boolean,
    vm: MainViewModel
) {
    var sender by remember { mutableStateOf("Carlos") }
    var text by remember { mutableStateOf("Hola, ¿estás disponible?") }
    var isGroup by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Prueba cómo respondería NexoBot sin necesitar otro teléfono.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = sender,
                    onValueChange = { sender = it },
                    label = { Text("Remitente de prueba") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Mensaje entrante") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Simular como grupo")
                    Switch(checked = isGroup, onCheckedChange = { isGroup = it })
                }
                Button(
                    onClick = {
                        val channel = settings.enabledChannels.firstOrNull() ?: "com.whatsapp"
                        vm.runSimulation(sender, text, isGroup, channel)
                    },
                    enabled = !isSimulating,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isSimulating) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp).padding(end = 8.dp), strokeWidth = 2.dp)
                    }
                    Text("Simular respuesta")
                }
            }
        }

        simResult?.let { res ->
            DiscordCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(res.decision, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    if (!res.matchedRuleName.isNullOrBlank()) {
                        Text("Regla aplicada: ${res.matchedRuleName}", style = MaterialTheme.typography.labelSmall)
                    }
                    if (!res.replyText.isNullOrBlank()) {
                        Text(res.replyText, style = MaterialTheme.typography.bodyMedium)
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
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                onClick = {
                    isNewRule = true
                    editingRule = ReplyRule(name = "Nueva regla")
                }
            ) { Icon(Icons.Default.Add, contentDescription = "Añadir", tint = Color(0xFF111214)) }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Text(
                    "Variables disponibles: {nombre}, {hora}, {mensaje}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(settings.rules, key = { it.id }) { rule ->
                DiscordCard(modifier = Modifier.clickable {
                    isNewRule = false
                    editingRule = rule
                }) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(rule.name, fontWeight = FontWeight.Bold)
                                Text(
                                    "${rule.matchType.label} • ${if (rule.useAI) "IA" else "Fija"}" +
                                        (if (rule.delaySeconds > 0) " • ${rule.delaySeconds}s" else ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = rule.enabled,
                                onCheckedChange = { en -> vm.addOrUpdateRule(rule.copy(enabled = en)) }
                            )
                        }
                        if (rule.pattern.isNotBlank()) {
                            Text("Patrón: ${rule.pattern}", style = MaterialTheme.typography.labelSmall)
                        }
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            IconButton(onClick = { vm.moveRule(rule.id, -1) }) { Icon(Icons.Default.ArrowUpward, contentDescription = "Subir") }
                            IconButton(onClick = { vm.moveRule(rule.id, 1) }) { Icon(Icons.Default.ArrowDownward, contentDescription = "Bajar") }
                            IconButton(onClick = { vm.deleteRule(rule.id) }) { Icon(Icons.Default.Delete, contentDescription = "Eliminar") }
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
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MatchType.entries.forEach { t ->
                        FilterChip(selected = matchType == t, onClick = { matchType = t }, label = { Text(t.label) })
                    }
                }
                if (matchType != MatchType.DEFAULT) {
                    OutlinedTextField(value = pattern, onValueChange = { pattern = it }, label = { Text("Patrón / palabras") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Distinguir mayúsculas")
                        Switch(checked = caseSensitive, onCheckedChange = { caseSensitive = it })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChatScope.entries.forEach { sc ->
                        FilterChip(selected = chatScope == sc, onClick = { chatScope = sc }, label = { Text(sc.label) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Responder con IA")
                    Switch(checked = useAI, onCheckedChange = { useAI = it })
                }
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text(if (useAI) "Respaldo si falla la IA" else "Respuesta fija") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = delaySeconds, onValueChange = { delaySeconds = it.filter(Char::isDigit) }, label = { Text("Delay (s)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = overrideCooldown, onValueChange = { overrideCooldown = it.filter(Char::isDigit) }, label = { Text("Cooldown") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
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
                        delaySeconds = delaySeconds.toIntOrNull()?.coerceIn(0, 30) ?: 0,
                        overrideCooldownSeconds = overrideCooldown.toIntOrNull()
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DiscordCard {
            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Habilitar IA", fontWeight = FontWeight.Bold)
                Switch(checked = ai.enabled, onCheckedChange = { en -> vm.updateAIConfig { it.copy(enabled = en) } })
            }
        }
        Text("¿Qué debe saber NexoBot sobre ti?", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = ai.userContext,
            onValueChange = { v -> if (v.length <= 500) vm.updateAIConfig { it.copy(userContext = v) } },
            minLines = 3,
            supportingText = { Text("${ai.userContext.length}/500", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
            modifier = Modifier.fillMaxWidth()
        )
        Text("Estilo de respuesta", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AIResponseStyle.entries.chunked(2).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { st ->
                        val sel = ai.responseStyle == st
                        Card(
                            modifier = Modifier.weight(1f).clickable { vm.updateAIConfig { it.copy(responseStyle = st) } },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(st.title, fontWeight = FontWeight.Bold)
                                Text(st.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        Text("Instrucción personalizada (Voz)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        OutlinedTextField(
            value = ai.customInstructions,
            onValueChange = { v -> if (v.length <= 4000) vm.updateAIConfig { it.copy(customInstructions = v) } },
            minLines = 4,
            supportingText = { Text("${ai.customInstructions.length}/4000", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End) },
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AIProviderPreset.entries.forEach { p ->
                FilterChip(
                    selected = ai.provider == p,
                    onClick = { vm.updateAIConfig { it.copy(provider = p, baseUrl = p.defaultBaseUrl, model = p.defaultModel) } },
                    label = { Text(p.displayName) }
                )
            }
        }
        OutlinedTextField(value = ai.model, onValueChange = { v -> vm.updateAIConfig { it.copy(model = v) } }, label = { Text("Modelo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = ai.baseUrl, onValueChange = { v -> vm.updateAIConfig { it.copy(baseUrl = v) } }, label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            value = ai.apiKey,
            onValueChange = { v -> vm.updateAIConfig { it.copy(apiKey = v) } },
            label = { Text("API Key (cifrada)") },
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Ocultar" else "Ver") } },
            modifier = Modifier.fillMaxWidth()
        )
        Text("Temperatura: ${"%.1f".format(ai.temperature)}")
        Slider(value = ai.temperature.toFloat(), onValueChange = { v -> vm.updateAIConfig { it.copy(temperature = v.toDouble()) } }, valueRange = 0f..1.5f)
        Button(onClick = { vm.testAIConnection() }, enabled = !isTesting, modifier = Modifier.fillMaxWidth()) {
            if (isTesting) CircularProgressIndicator(modifier = Modifier.size(18.dp).padding(end = 8.dp), strokeWidth = 2.dp)
            Text("Probar conexión con IA")
        }
        if (!testStatus.isNullOrBlank()) {
            DiscordCard { Text(testStatus, modifier = Modifier.padding(12.dp)) }
        }
    }
}

@Composable
private fun LogsScreen(logs: List<LogEntry>, vm: MainViewModel) {
    val formatter = remember { SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()) }
    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Historial SQLite (${logs.size})", fontWeight = FontWeight.Bold)
            TextButton(onClick = { vm.clearLogs() }) { Text("Limpiar") }
        }
        if (logs.isEmpty()) {
            Text("Aún no hay eventos registrados.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(logs, key = { it.id }) { entry ->
                    val badgeColor = when (entry.level) {
                        LogLevel.SENT -> DiscordColors.OnlineGreen
                        LogLevel.SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
                        LogLevel.ERROR -> DiscordColors.DangerRed
                        LogLevel.INFO -> MaterialTheme.colorScheme.primary
                    }
                    DiscordCard {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(badgeColor))
                                Spacer(Modifier.width(6.dp))
                                Text("${formatter.format(Date(entry.timestampMillis))} • ${entry.sender}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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

@Composable
private fun SettingsScreen(settings: AppSettings, vm: MainViewModel) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var showImport by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Apariencia", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { vm.updateSettings { it.copy(themeMode = mode) } },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Text("Color de acento e ícono", style = MaterialTheme.typography.labelMedium)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccentTheme.entries.forEach { theme ->
                        FilterChip(
                            selected = settings.accentTheme == theme,
                            onClick = { vm.updateSettings { it.copy(accentTheme = theme) } },
                            leadingIcon = { Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(Color(theme.hex))) },
                            label = { Text(theme.label) }
                        )
                    }
                }
            }
        }

        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cooldown global", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = settings.cooldownSeconds.toString(),
                    onValueChange = { raw -> vm.updateSettings { it.copy(cooldownSeconds = raw.filter(Char::isDigit).toIntOrNull() ?: 0) } },
                    label = { Text("Segundos entre respuestas") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                CooldownMode.entries.forEach { mode ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { vm.updateSettings { it.copy(cooldownMode = mode) } },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = settings.cooldownMode == mode, onClick = { vm.updateSettings { it.copy(cooldownMode = mode) } })
                        Text(mode.label)
                    }
                }
            }
        }

        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sistema y permisos", fontWeight = FontWeight.Bold)
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                ) { Text("Acceso a notificaciones") }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } }
                ) {
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.padding(end = 6.dp))
                    Text("Optimización de batería")
                }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { vm.updateSettings { it.copy(hasSeenWelcome = false) } }
                ) { Text("Ver animación de bienvenida") }
            }
        }

        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Copia de seguridad (JSON)", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            clipboard.setText(AnnotatedString(vm.exportConfigJson(includeApiKey = false)))
                            Toast.makeText(context, "JSON copiado", Toast.LENGTH_SHORT).show()
                        }
                    ) { Text("Exportar") }
                    OutlinedButton(modifier = Modifier.weight(1f), onClick = { showImport = true }) { Text("Importar") }
                }
            }
        }
    }

    if (showImport) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Importar JSON") },
            text = { OutlinedTextField(value = jsonInput, onValueChange = { jsonInput = it }, minLines = 5, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = {
                    val ok = vm.importConfigJson(jsonInput)
                    Toast.makeText(context, if (ok) "Importado" else "JSON inválido", Toast.LENGTH_SHORT).show()
                    if (ok) showImport = false
                }) { Text("Importar") }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun HelpScreen() {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("1. Primeros pasos", fontWeight = FontWeight.Bold)
                Text("Activa el acceso a notificaciones en #inicio y desactiva la optimización de batería para que Android no detenga el servicio.", style = MaterialTheme.typography.bodySmall)
            }
        }
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("2. Cómo usar la IA gratis", fontWeight = FontWeight.Bold)
                Text("En #ia elige Google Gemini, deja el modelo gemini-3.5-flash-lite, pega tu API Key de Google AI Studio y pulsa Probar conexión.", style = MaterialTheme.typography.bodySmall)
            }
        }
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("3. Cooldown y contactos", fontWeight = FontWeight.Bold)
                Text("En #chats puedes buscar contactos, usar Selec. Todo y tocar el reloj de cada contacto para asignarle un cooldown individual.", style = MaterialTheme.typography.bodySmall)
            }
        }
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("4. Simulador sin segundo teléfono", fontWeight = FontWeight.Bold)
                Text("Usa #simulador para enviar mensajes ficticios y verificar exactamente qué regla o respuesta de IA se dispararía.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AboutScreen(settings: AppSettings) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        AnimatedNexoBotLogo(
            lineColor = MaterialTheme.colorScheme.onBackground,
            fillColor = Color(settings.accentTheme.hex),
            modifier = Modifier.size(160.dp)
        )
        Text("NexoBot", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold)
        Text("Versión 5.0.0 (Debug / Pruebas)", color = MaterialTheme.colorScheme.onSurfaceVariant)
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Arquitectura Hexagonal", fontWeight = FontWeight.Bold)
                Text(
                    "Núcleo puro desacoplado de Android, persistencia SQLite de registros, soporte multi-proveedor de IA (Gemini, OpenAI, Anthropic, Groq/Ollama) y claves cifradas localmente.",
                    style = MaterialTheme.typography.bodySmall
                )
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

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}
