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
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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

private data class SimChatBubble(
    val fromBot: Boolean,
    val author: String,
    val text: String,
    val meta: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as AutoReplyApplication).container
        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.factory(container))
            val settings by vm.settings.collectAsState()
            var showSplash by remember { mutableStateOf(true) }

            NexoBotTheme(themeMode = settings.themeMode) {
                Box(modifier = Modifier.fillMaxSize()) {
                    DiscordShell(vm, settings)
                    if (showSplash) {
                        WelcomeScreen(
                            onStart = {
                                vm.completeWelcome()
                                showSplash = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NexoBotBrandIcon(
    size: Dp,
    tint: Color = DiscordColors.Blurple
) {
    Image(
        painter = painterResource(R.drawable.ic_nexobot_mono),
        contentDescription = "NexoBot",
        colorFilter = ColorFilter.tint(tint),
        modifier = Modifier.size(size)
    )
}

@Composable
private fun WelcomeScreen(onStart: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(5600L)
        onStart()
    }
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onStart),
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
                fillColor = DiscordColors.Blurple,
                replayOnTap = false,
                modifier = Modifier.size(260.dp)
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = "NEXOBOT",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Toca para entrar",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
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

    val blurple = DiscordColors.Blurple

    Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Rail lateral izquierdo (sin Ajustes duplicados: Ajustes vive únicamente en el panel inferior)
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
                RailIconButton(
                    selected = activeSection == NavSection.HOME,
                    accent = blurple,
                    onClick = { activeSection = NavSection.HOME }
                ) {
                    NexoBotBrandIcon(
                        size = 26.dp,
                        tint = if (activeSection == NavSection.HOME) Color.White else blurple
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.width(30.dp),
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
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
                        accent = blurple,
                        onClick = { activeSection = section }
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = section.title,
                            tint = if (activeSection == section) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                )
                listOf(NavSection.HELP, NavSection.ABOUT).forEach { section ->
                    RailIconButton(
                        selected = activeSection == section,
                        accent = blurple,
                        onClick = { activeSection = section }
                    ) {
                        Icon(
                            imageVector = section.icon,
                            contentDescription = section.title,
                            tint = if (activeSection == section) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            // Cabecera tipo canal
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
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
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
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

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeSection) {
                    NavSection.HOME -> HomeScreen(settings, vm, onNavigate = { activeSection = it })
                    NavSection.CHATS -> ContactsChatsScreen(settings, phoneContacts, isLoadingContacts, vm)
                    NavSection.RULES -> RulesScreen(settings, vm)
                    NavSection.AI -> AIPersonalizationScreen(settings, vm, onOpenApiSettings = { activeSection = NavSection.SETTINGS })
                    NavSection.SIMULATOR -> SimulatorScreen(settings, simResult, isSimulating, vm)
                    NavSection.LOGS -> LogsScreen(logs, vm)
                    NavSection.SETTINGS -> SettingsScreen(settings, testStatus, isTesting, vm)
                    NavSection.HELP -> HelpScreen()
                    NavSection.ABOUT -> AboutScreen()
                }
            }

            // Panel inferior de usuario estilo Discord (ÚNICO botón de Ajustes)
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
                                .background(blurple.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            NexoBotBrandIcon(size = 20.dp, tint = blurple)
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
                        Text(
                            "NexoBot",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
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
                            tint = if (activeSection == NavSection.SETTINGS) blurple else MaterialTheme.colorScheme.onSurfaceVariant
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
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        content()
    }
}

@Composable
private fun themedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MaterialTheme.colorScheme.onSurface,
    unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
    focusedBorderColor = DiscordColors.Blurple,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    focusedLabelColor = DiscordColors.Blurple,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = DiscordColors.Blurple
)

@Composable
private fun blurpleChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = DiscordColors.Blurple,
    selectedLabelColor = Color.White,
    labelColor = MaterialTheme.colorScheme.onSurface
)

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
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedNexoBotLogo(
                lineColor = MaterialTheme.colorScheme.onSurface,
                fillColor = DiscordColors.Blurple,
                modifier = Modifier.size(130.dp)
            )
        }

        if (!hasListener) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = DiscordColors.DangerRed.copy(alpha = 0.22f),
                    contentColor = MaterialTheme.colorScheme.onSurface
                ),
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
                        runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    }) { Text("Ajustar", color = DiscordColors.Blurple) }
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
                        Text("Permitir", color = DiscordColors.Blurple)
                    }
                }
            }
        }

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
                    Button(modifier = Modifier.weight(1f), onClick = { onNavigate(NavSection.SIMULATOR) }) {
                        Text("Probar bot", color = Color.White)
                    }
                    OutlinedButton(modifier = Modifier.weight(1f), onClick = { onNavigate(NavSection.CHATS) }) {
                        Text("Ver chats", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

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
    var targetListMode by remember { mutableIntStateOf(0) }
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
                colors = blurpleChipColors(),
                label = { Text("Excluidos (${settings.excludedContacts.size})") }
            )
            FilterChip(
                selected = targetListMode == 1,
                onClick = { targetListMode = 1 },
                colors = blurpleChipColors(),
                label = { Text("Cooldown (${settings.cooldownContacts.size})") }
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Buscar contacto o número...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar", tint = MaterialTheme.colorScheme.onSurfaceVariant) },
            trailingIcon = {
                IconButton(onClick = {
                    if (hasPerm) vm.refreshContacts(force = true)
                    else launcher.launch(Manifest.permission.READ_CONTACTS)
                }) { Icon(Icons.Default.Refresh, contentDescription = "Recargar", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
            },
            colors = themedTextFieldColors(),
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
                Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.padding(end = 4.dp), tint = DiscordColors.Blurple)
                Text(if (allVisibleSelected) "Quitar todo" else "Selec. Todo", color = DiscordColors.Blurple)
            }
        }

        if (!hasPerm) {
            DiscordCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Conecta tus contactos", fontWeight = FontWeight.Bold)
                    Text("Concede acceso a la agenda para buscar y marcar chats.", style = MaterialTheme.typography.bodySmall)
                    Button(onClick = { launcher.launch(Manifest.permission.READ_CONTACTS) }) {
                        Text("Conectar agenda", color = Color.White)
                    }
                }
            }
        } else if (isLoading) {
            Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = DiscordColors.Blurple)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(filtered, key = { "${it.id}_${it.displayName}" }) { contact ->
                    val isChecked = activeSet.any { it.equals(contact.displayName, ignoreCase = true) }
                    val customCd = settings.perContactCooldownSeconds.entries
                        .firstOrNull { it.key.equals(contact.displayName, ignoreCase = true) }?.value
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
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
                                    .background(DiscordColors.Blurple.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(contact.displayName.take(1).uppercase(), fontWeight = FontWeight.Bold, color = DiscordColors.Blurple)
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
                                Icon(Icons.Default.Timer, contentDescription = "Cooldown individual", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    colors = themedTextFieldColors(),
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
                }) { Text("Guardar", color = Color.White) }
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
    var text by remember { mutableStateOf("") }
    var isGroup by remember { mutableStateOf(false) }
    var selectedChannel by remember { mutableStateOf(KNOWN_APPS.first().first) }
    val history = remember { mutableStateListOf<SimChatBubble>() }

    LaunchedEffect(simResult) {
        simResult?.let { res ->
            val meta = buildList {
                add(res.decision)
                if (!res.matchedRuleName.isNullOrBlank()) add("Regla: ${res.matchedRuleName}")
            }.joinToString(" • ")
            history.add(
                SimChatBubble(
                    fromBot = true,
                    author = "NexoBot",
                    text = res.replyText ?: "Sin respuesta enviada.",
                    meta = meta
                )
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DiscordCard {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Entorno de prueba", fontWeight = FontWeight.Bold)
                    TextButton(onClick = { history.clear() }) { Text("Limpiar chat") }
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    KNOWN_APPS.take(4).forEach { (pkg, label) ->
                        FilterChip(
                            selected = selectedChannel == pkg,
                            onClick = { selectedChannel = pkg },
                            colors = blurpleChipColors(),
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = sender,
                        onValueChange = { sender = it },
                        label = { Text("Remitente") },
                        colors = themedTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Grupo", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(4.dp))
                        Switch(checked = isGroup, onCheckedChange = { isGroup = it })
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (history.isEmpty()) {
                item {
                    Text(
                        "Escribe un mensaje abajo para ver qué regla se activa y qué respondería NexoBot.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            items(history) { msg ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (msg.fromBot) DiscordColors.Blurple.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(msg.author, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            if (msg.fromBot) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(DiscordColors.Blurple)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text("BOT", color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text(msg.text, style = MaterialTheme.typography.bodyMedium)
                        if (msg.meta.isNotBlank()) {
                            Text(msg.meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Escribe un mensaje como $sender...") },
                colors = themedTextFieldColors(),
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                enabled = !isSimulating && text.isNotBlank(),
                onClick = {
                    val sentText = text.trim()
                    val label = KNOWN_APPS.firstOrNull { it.first == selectedChannel }?.second ?: selectedChannel
                    history.add(SimChatBubble(fromBot = false, author = sender.ifBlank { "Prueba" }, text = sentText, meta = "Vía $label${if (isGroup) " • Grupo" else ""}"))
                    text = ""
                    vm.runSimulation(sender, sentText, isGroup, selectedChannel)
                }
            ) {
                if (isSimulating) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.Send, contentDescription = "Enviar", tint = Color.White)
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
                containerColor = DiscordColors.Blurple,
                contentColor = Color.White,
                onClick = {
                    isNewRule = true
                    editingRule = ReplyRule(name = "Nueva regla")
                }
            ) { Icon(Icons.Default.Add, contentDescription = "Añadir", tint = Color.White) }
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
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nombre") }, colors = themedTextFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MatchType.entries.forEach { t ->
                        FilterChip(selected = matchType == t, onClick = { matchType = t }, colors = blurpleChipColors(), label = { Text(t.label) })
                    }
                }
                if (matchType != MatchType.DEFAULT) {
                    OutlinedTextField(value = pattern, onValueChange = { pattern = it }, label = { Text("Patrón / palabras") }, colors = themedTextFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Distinguir mayúsculas")
                        Switch(checked = caseSensitive, onCheckedChange = { caseSensitive = it })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ChatScope.entries.forEach { sc ->
                        FilterChip(selected = chatScope == sc, onClick = { chatScope = sc }, colors = blurpleChipColors(), label = { Text(sc.label) })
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
                    colors = themedTextFieldColors(),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = delaySeconds, onValueChange = { delaySeconds = it.filter(Char::isDigit) }, label = { Text("Delay (s)") }, colors = themedTextFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = overrideCooldown, onValueChange = { overrideCooldown = it.filter(Char::isDigit) }, label = { Text("Cooldown") }, colors = themedTextFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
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
            }) { Text("Guardar", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun AIPersonalizationScreen(
    settings: AppSettings,
    vm: MainViewModel,
    onOpenApiSettings: () -> Unit
) {
    val context = LocalContext.current
    val saved = settings.aiConfig

    var draftContext by remember(saved.userContext) { mutableStateOf(saved.userContext) }
    var draftStyle by remember(saved.responseStyle) { mutableStateOf(saved.responseStyle) }
    var draftInstructions by remember(saved.customInstructions) { mutableStateOf(saved.customInstructions) }
    var draftContextEnabled by remember(saved.enableConversationContext) { mutableStateOf(saved.enableConversationContext) }

    val hasChanges = draftContext != saved.userContext ||
        draftStyle != saved.responseStyle ||
        draftInstructions != saved.customInstructions ||
        draftContextEnabled != saved.enableConversationContext

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "¿Qué debe saber NexoBot sobre ti?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
            value = draftContext,
            onValueChange = { if (it.length <= 500) draftContext = it },
            placeholder = { Text("Ej: Soy diseñador freelance. Atiendo de 9am a 6pm...") },
            colors = themedTextFieldColors(),
            minLines = 3,
            supportingText = {
                Text("${draftContext.length}/500", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            },
            modifier = Modifier.fillMaxWidth()
        )

        Text(
            "¿Cómo te gustaría que respondiera?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AIResponseStyle.entries.chunked(2).forEach { rowItems ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowItems.forEach { st ->
                        val sel = draftStyle == st
                        Card(
                            modifier = Modifier.weight(1f).clickable { draftStyle = st },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                if (sel) 2.dp else 1.dp,
                                if (sel) DiscordColors.Blurple else MaterialTheme.colorScheme.outlineVariant
                            ),
                            colors = CardDefaults.cardColors(
                                containerColor = if (sel) DiscordColors.Blurple.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(st.title, fontWeight = FontWeight.Bold)
                                Text(st.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        Text(
            "Instrucción personalizada (Voz)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        OutlinedTextField(
            value = draftInstructions,
            onValueChange = { if (it.length <= 4000) draftInstructions = it },
            placeholder = { Text("VOZ\nHabla cercano y natural, evita frases robóticas...") },
            colors = themedTextFieldColors(),
            minLines = 5,
            supportingText = {
                Text("${draftInstructions.length}/4000", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mantener contexto en la conversación", color = MaterialTheme.colorScheme.onSurface)
            Switch(checked = draftContextEnabled, onCheckedChange = { draftContextEnabled = it })
        }

        Button(
            onClick = {
                vm.updateAIConfig {
                    it.copy(
                        userContext = draftContext,
                        responseStyle = draftStyle,
                        customInstructions = draftInstructions,
                        enableConversationContext = draftContextEnabled
                    )
                }
                Toast.makeText(context, "Personalización guardada", Toast.LENGTH_SHORT).show()
            },
            enabled = hasChanges,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(
                if (hasChanges) "Guardar cambios" else "Cambios guardados",
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        OutlinedButton(
            onClick = onOpenApiSettings,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.padding(end = 6.dp), tint = DiscordColors.Blurple)
            Text("Configurar API y modelo de IA en Ajustes", color = DiscordColors.Blurple)
        }
    }
}

@Composable
private fun LogsScreen(logs: List<LogEntry>, vm: MainViewModel) {
    val formatter = remember { SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()) }
    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Historial SQLite (${logs.size})", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            TextButton(onClick = { vm.clearLogs() }) { Text("Limpiar", color = DiscordColors.Blurple) }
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
                        LogLevel.INFO -> DiscordColors.Blurple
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
private fun SettingsScreen(
    settings: AppSettings,
    testStatus: String?,
    isTesting: Boolean,
    vm: MainViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val ai = settings.aiConfig
    var showKey by remember { mutableStateOf(false) }
    var showImport by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Configuración técnica de la API de IA (movida aquí desde #ia)
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Motor de IA (API)", fontWeight = FontWeight.Bold)
                    Switch(checked = ai.enabled, onCheckedChange = { en -> vm.updateAIConfig { it.copy(enabled = en) } })
                }
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AIProviderPreset.entries.forEach { p ->
                        FilterChip(
                            selected = ai.provider == p,
                            onClick = { vm.updateAIConfig { it.copy(provider = p, baseUrl = p.defaultBaseUrl, model = p.defaultModel) } },
                            colors = blurpleChipColors(),
                            label = { Text(p.displayName) }
                        )
                    }
                }
                OutlinedTextField(value = ai.model, onValueChange = { v -> vm.updateAIConfig { it.copy(model = v) } }, label = { Text("Modelo") }, colors = themedTextFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = ai.baseUrl, onValueChange = { v -> vm.updateAIConfig { it.copy(baseUrl = v) } }, label = { Text("Base URL") }, colors = themedTextFieldColors(), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = ai.apiKey,
                    onValueChange = { v -> vm.updateAIConfig { it.copy(apiKey = v) } },
                    label = { Text("API Key (cifrada)") },
                    colors = themedTextFieldColors(),
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Ocultar" else "Ver", color = DiscordColors.Blurple) } },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Temperatura: ${"%.1f".format(ai.temperature)}", style = MaterialTheme.typography.bodySmall)
                Slider(value = ai.temperature.toFloat(), onValueChange = { v -> vm.updateAIConfig { it.copy(temperature = v.toDouble()) } }, valueRange = 0f..1.5f)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ai.maxTokens.toString(), onValueChange = { raw -> vm.updateAIConfig { it.copy(maxTokens = raw.filter(Char::isDigit).toIntOrNull() ?: 180) } }, label = { Text("Max tokens") }, colors = themedTextFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = ai.historySize.toString(), onValueChange = { raw -> vm.updateAIConfig { it.copy(historySize = (raw.filter(Char::isDigit).toIntOrNull() ?: 4).coerceIn(0, 20)) } }, label = { Text("Historial") }, colors = themedTextFieldColors(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = ai.fallbackReply, onValueChange = { v -> vm.updateAIConfig { it.copy(fallbackReply = v) } }, label = { Text("Mensaje de respaldo si falla la IA") }, colors = themedTextFieldColors(), minLines = 2, modifier = Modifier.fillMaxWidth())
                Button(onClick = { vm.testAIConnection() }, enabled = !isTesting, modifier = Modifier.fillMaxWidth()) {
                    if (isTesting) CircularProgressIndicator(modifier = Modifier.size(18.dp).padding(end = 8.dp), color = Color.White, strokeWidth = 2.dp)
                    Text("Probar conexión con IA", color = Color.White)
                }
                if (!testStatus.isNullOrBlank()) {
                    Text(testStatus, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Apariencia (solo Oscuro / Claro / Sistema; color único Blurple)
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Apariencia", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { vm.updateSettings { it.copy(themeMode = mode) } },
                            colors = blurpleChipColors(),
                            label = { Text(mode.label) }
                        )
                    }
                }
            }
        }

        // Cooldown global
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Cooldown global", fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = settings.cooldownSeconds.toString(),
                    onValueChange = { raw -> vm.updateSettings { it.copy(cooldownSeconds = raw.filter(Char::isDigit).toIntOrNull() ?: 0) } },
                    label = { Text("Segundos entre respuestas") },
                    colors = themedTextFieldColors(),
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

        // Permisos y respaldo
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sistema y copia de seguridad", fontWeight = FontWeight.Bold)
                OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) {
                    Text("Acceso a notificaciones", color = MaterialTheme.colorScheme.onSurface)
                }
                OutlinedButton(modifier = Modifier.fillMaxWidth(), onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) } }) {
                    Icon(Icons.Default.BatteryChargingFull, contentDescription = null, modifier = Modifier.padding(end = 6.dp), tint = DiscordColors.Blurple)
                    Text("Optimización de batería", color = MaterialTheme.colorScheme.onSurface)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(modifier = Modifier.weight(1f), onClick = {
                        clipboard.setText(AnnotatedString(vm.exportConfigJson(includeApiKey = false)))
                        Toast.makeText(context, "JSON copiado", Toast.LENGTH_SHORT).show()
                    }) { Text("Exportar JSON", color = MaterialTheme.colorScheme.onSurface) }
                    OutlinedButton(modifier = Modifier.weight(1f), onClick = { showImport = true }) {
                        Text("Importar JSON", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }

    if (showImport) {
        var jsonInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImport = false },
            title = { Text("Importar JSON") },
            text = { OutlinedTextField(value = jsonInput, onValueChange = { jsonInput = it }, colors = themedTextFieldColors(), minLines = 5, modifier = Modifier.fillMaxWidth()) },
            confirmButton = {
                Button(onClick = {
                    val ok = vm.importConfigJson(jsonInput)
                    Toast.makeText(context, if (ok) "Importado" else "JSON inválido", Toast.LENGTH_SHORT).show()
                    if (ok) showImport = false
                }) { Text("Importar", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showImport = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun HelpScreen() {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("1. Primeros pasos", fontWeight = FontWeight.Bold)
                Text("Activa el acceso a notificaciones en #inicio y desactiva la optimización de batería.", style = MaterialTheme.typography.bodySmall)
            }
        }
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("2. Configurar IA y voz", fontWeight = FontWeight.Bold)
                Text("Configura tu proveedor, modelo (ej. gemini-3.5-flash-lite) y API Key en Ajustes (ícono de engranaje abajo). Luego personaliza tu tono y pulsa Guardar cambios en #ia.", style = MaterialTheme.typography.bodySmall)
            }
        }
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("3. Simulador", fontWeight = FontWeight.Bold)
                Text("En #simulador puedes chatear con NexoBot como si fueras otra persona para ver qué regla responde y por qué.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun AboutScreen() {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Spacer(Modifier.height(16.dp))
        AnimatedNexoBotLogo(
            lineColor = MaterialTheme.colorScheme.onSurface,
            fillColor = DiscordColors.Blurple,
            modifier = Modifier.size(160.dp)
        )
        Text("NexoBot", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.onSurface)
        Text("Versión 6.0.0 (Debug / Pruebas)", color = MaterialTheme.colorScheme.onSurfaceVariant)
        DiscordCard {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Arquitectura Hexagonal", fontWeight = FontWeight.Bold)
                Text(
                    "Núcleo puro desacoplado de Android, logs persistentes en SQLite, cruce de contactos con caché, soporte multi-proveedor de IA y credenciales cifradas localmente.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun isNotificationListenerEnabled(context: Context): Boolean {
    val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
    val cn = ComponentName(context, AutoReplyNotificationListener::class.java)
    return flat.contains(cn.flattenToString())
}

private fun hasPostNotificationsPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}
