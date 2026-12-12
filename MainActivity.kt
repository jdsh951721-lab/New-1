package com.cybershr1k.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NeonBlue = Color(0xFF62D9FF)
private val NeonPurple = Color(0xFF9C83FF)
private val Night = Color(0xFF080D1B)
private val CardNight = Color(0xCC17233A)
private val SoftText = Color(0xFFB6C4DA)

data class LaunchableApp(
    val label: String,
    val packageName: String,
    val icon: Drawable,
    val launchIntent: Intent
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { CyberLauncher() }
    }
}

@Composable
private fun CyberLauncher() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("cyber_launcher", Context.MODE_PRIVATE) }
    var darkMode by rememberSaveable { mutableStateOf(prefs.getBoolean("dark_mode", true)) }
    var showDrawer by rememberSaveable { mutableStateOf(false) }
    var showControlCenter by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedApp by remember { mutableStateOf<LaunchableApp?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    val apps = remember(refreshKey) { loadLaunchableApps(context) }
    val filteredApps = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
    }
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { refreshKey++ }

    val background = if (darkMode) Night else Color(0xFFF2F6FC)
    val foreground = if (darkMode) Color.White else Color(0xFF172033)
    val panel = if (darkMode) CardNight else Color(0xEFFFFFFF)

    MaterialTheme(
        colorScheme = if (darkMode) darkColorScheme(
            primary = NeonBlue, secondary = NeonPurple, background = Night,
            surface = CardNight, onSurface = Color.White
        ) else lightColorScheme(
            primary = Color(0xFF087EA4), secondary = Color(0xFF6750A4),
            background = Color(0xFFF2F6FC), surface = Color.White
        )
    ) {
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    if (darkMode) listOf(Color(0xFF101B35), Night, Color(0xFF15102B))
                    else listOf(Color(0xFFE7F5FF), Color(0xFFF2F6FC), Color(0xFFEDEBFF))
                )
            )
        ) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                StatusHeader(
                    foreground = foreground,
                    onControlCenter = { showControlCenter = true }
                )

                if (showSettings) {
                    SettingsPanel(
                        darkMode = darkMode,
                        panel = panel,
                        foreground = foreground,
                        onDarkMode = {
                            darkMode = it
                            prefs.edit().putBoolean("dark_mode", it).apply()
                        },
                        onSetDefault = {
                            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                val roleManager = context.getSystemService(RoleManager::class.java)
                                roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                            } else {
                                Intent(Settings.ACTION_HOME_SETTINGS)
                            }
                            roleLauncher.launch(intent)
                        },
                        onBack = { showSettings = false }
                    )
                } else {
                    HomeHeader(foreground = foreground)
                    SearchBar(
                        query = query,
                        onQueryChange = { query = it },
                        onClear = { query = "" }
                    )

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (showDrawer) "App Library" else "Your Apps",
                            color = foreground, fontSize = 17.sp, fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = { showDrawer = !showDrawer }) {
                            Text(if (showDrawer) "Home" else "All Apps", color = NeonBlue)
                        }
                    }

                    val visible = if (showDrawer || query.isNotBlank()) filteredApps else filteredApps.take(16)
                    if (visible.isEmpty()) {
                        EmptyApps(foreground)
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 72.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(visible, key = { it.packageName }) { app ->
                                AppIcon(
                                    app = app,
                                    foreground = foreground,
                                    onClick = { launchApp(context, app) },
                                    onLongClick = { selectedApp = app }
                                )
                            }
                        }
                    }

                    if (!showDrawer && query.isBlank()) {
                        Dock(
                            apps = apps,
                            panel = panel,
                            foreground = foreground,
                            onLaunch = { launchApp(context, it) },
                            onLibrary = { showDrawer = true },
                            onSettings = { showSettings = true }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showControlCenter,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                ControlCenter(
                    darkMode = darkMode,
                    onDismiss = { showControlCenter = false },
                    onSettings = {
                        showControlCenter = false
                        showSettings = true
                    }
                )
            }

            selectedApp?.let { app ->
                AlertDialog(
                    onDismissRequest = { selectedApp = null },
                    title = { Text(app.label) },
                    text = { Text("Open this app or view its Android application settings.") },
                    confirmButton = {
                        TextButton(onClick = {
                            launchApp(context, app)
                            selectedApp = null
                        }) { Text("Open") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = android.net.Uri.parse("package:${app.packageName}")
                            }
                            context.startActivity(intent)
                            selectedApp = null
                        }) { Text("App info") }
                    }
                )
            }
        }
    }
}

private fun loadLaunchableApps(context: Context): List<LaunchableApp> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .mapNotNull { info: ResolveInfo ->
            val activity = info.activityInfo ?: return@mapNotNull null
            val launch = pm.getLaunchIntentForPackage(activity.packageName) ?: return@mapNotNull null
            LaunchableApp(
                label = info.loadLabel(pm)?.toString() ?: activity.packageName,
                packageName = activity.packageName,
                icon = info.loadIcon(pm),
                launchIntent = launch
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun launchApp(context: Context, app: LaunchableApp) {
    try {
        context.startActivity(app.launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        // The app may have been removed or disabled since the launcher list was loaded.
    }
}

@Composable
private fun StatusHeader(foreground: Color, onControlCenter: () -> Unit) {
    val time = remember {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(time, color = foreground, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.SignalCellularAlt, null, tint = foreground, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Icon(Icons.Default.Wifi, null, tint = foreground, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Icon(Icons.Default.BatteryFull, null, tint = foreground, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = onControlCenter, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Tune, "Open quick panel", tint = NeonBlue)
            }
        }
    }
}

@Composable
private fun HomeHeader(foreground: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("CYBER SHR 1K", color = NeonBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.5.sp)
        Text("Good day.", color = foreground, fontSize = 32.sp, fontWeight = FontWeight.Bold)
        Text("Your world, one tap away.", color = SoftText, fontSize = 14.sp)
    }
}

@Composable
private fun SearchBar(query: String, onQueryChange: (String) -> Unit, onClear: () -> Unit) {
    Surface(
        color = Color(0x331D3555),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = .28f))
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 15.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, null, tint = NeonBlue)
            Spacer(Modifier.width(10.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Color.White, fontSize = 14.sp),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) Text("Search apps", color = SoftText, fontSize = 14.sp)
                        inner()
                    }
                }
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, "Clear search", tint = SoftText)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppIcon(
    app: LaunchableApp,
    foreground: Color,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val bitmap: ImageBitmap? = remember(app.packageName) {
        runCatching { app.icon.toBitmap(96, 96).asImageBitmap() }.getOrNull()
    }
    Column(
        Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Surface(
            modifier = Modifier.size(56.dp),
            shape = RoundedCornerShape(17.dp),
            color = Color(0x552C4568),
            border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = .18f)),
            shadowElevation = 5.dp
        ) {
            if (bitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = bitmap,
                    contentDescription = app.label,
                    modifier = Modifier.padding(7.dp)
                )
            } else {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Android, null, tint = NeonBlue)
                }
            }
        }
        Text(
            app.label,
            color = foreground,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun Dock(
    apps: List<LaunchableApp>,
    panel: Color,
    foreground: Color,
    onLaunch: (LaunchableApp) -> Unit,
    onLibrary: () -> Unit,
    onSettings: () -> Unit
) {
    val common = listOf("phone", "camera", "messages", "chrome", "contacts", "settings")
    val favorites = apps.filter { app ->
        common.any { key -> app.label.contains(key, true) }
    }.take(3)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = panel,
        shape = RoundedCornerShape(26.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = .30f)),
        shadowElevation = 12.dp
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 13.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            favorites.forEach { app ->
                DockApp(app) { onLaunch(app) }
            }
            DockAction(Icons.Default.Apps, "Library", onLibrary)
            DockAction(Icons.Default.Settings, "Settings", onSettings)
        }
    }
}

@Composable
private fun DockApp(app: LaunchableApp, onClick: () -> Unit) {
    val bitmap = remember(app.packageName) {
        runCatching { app.icon.toBitmap(88, 88).asImageBitmap() }.getOrNull()
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(48.dp)) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = Color.Transparent,
            modifier = Modifier.size(42.dp)
        ) {
            if (bitmap != null) {
                androidx.compose.foundation.Image(bitmap, app.label, modifier = Modifier.padding(3.dp))
            } else {
                Icon(Icons.Default.Android, null, tint = NeonBlue)
            }
        }
        Text(app.label, color = SoftText, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockAction(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(48.dp).clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onClick)
    ) {
        Icon(icon, null, tint = NeonBlue, modifier = Modifier.size(28.dp).padding(2.dp))
        Text(label, color = SoftText, fontSize = 9.sp)
    }
}

@Composable
private fun EmptyApps(foreground: Color) {
    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.SearchOff, null, tint = NeonBlue, modifier = Modifier.size(36.dp))
            Text("No matching apps", color = foreground)
        }
    }
}

@Composable
private fun SettingsPanel(
    darkMode: Boolean,
    panel: Color,
    foreground: Color,
    onDarkMode: (Boolean) -> Unit,
    onSetDefault: () -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, null, tint = foreground) }
            Text("Launcher Settings", color = foreground, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        }
        Surface(color = panel, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("APPEARANCE", color = NeonBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Dark mode", color = foreground, fontWeight = FontWeight.Medium)
                        Text("Midnight neon interface", color = SoftText, fontSize = 12.sp)
                    }
                    Switch(checked = darkMode, onCheckedChange = onDarkMode)
                }
            }
        }
        Surface(color = panel, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("DEFAULT LAUNCHER", color = NeonBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Set Cyber SHR 1K as your Android Home app to use it when you press Home.", color = SoftText, fontSize = 13.sp)
                Button(onClick = onSetDefault, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Home, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Set as default launcher")
                }
            }
        }
        Surface(color = panel, shape = RoundedCornerShape(22.dp)) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ABOUT", color = NeonBlue, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("CYBER SHR 1K iPhone-style Launcher", color = foreground, fontWeight = FontWeight.SemiBold)
                Text("Version 2.0.0 • Android launcher concept. Not affiliated with Apple.", color = SoftText, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun ControlCenter(
    darkMode: Boolean,
    onDismiss: () -> Unit,
    onSettings: () -> Unit
) {
    var focus by rememberSaveable { mutableStateOf(false) }
    var airplane by rememberSaveable { mutableStateOf(false) }
    var battery by rememberSaveable { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().background(Color(0xCC050914)),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(Modifier.fillMaxSize().clickable { onDismiss() })
        Surface(
            modifier = Modifier.fillMaxWidth().padding(16.dp).statusBarsPadding(),
            shape = RoundedCornerShape(30.dp),
            color = Color(0xF21B2942),
            border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = .45f)),
            shadowElevation = 20.dp
        ) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Control Center", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, null, tint = Color.White) }
                }
                Text("QUICK CONTROLS", color = NeonBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickToggle("Focus", Icons.Default.DoNotDisturbOn, focus, Modifier.weight(1f)) { focus = !focus }
                    QuickToggle("Airplane", Icons.Default.Flight, airplane, Modifier.weight(1f)) { airplane = !airplane }
                    QuickToggle("Battery", Icons.Default.BatterySaver, battery, Modifier.weight(1f)) { battery = !battery }
                }
                Text("These are launcher demo toggles. They do not change Android system radios or battery settings.", color = SoftText, fontSize = 11.sp)
                Button(onClick = onSettings, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Settings, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Launcher settings")
                }
            }
        }
    }
}

@Composable
private fun QuickToggle(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = if (checked) NeonBlue.copy(alpha = .25f) else Color(0xFF273751),
        shape = RoundedCornerShape(18.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, NeonBlue.copy(alpha = .25f))
    ) {
        Column(
            Modifier.padding(vertical = 15.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, tint = if (checked) NeonBlue else Color.White)
            Text(label, color = Color.White, fontSize = 11.sp)
            Text(if (checked) "ON" else "OFF", color = NeonBlue, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
    }
}
