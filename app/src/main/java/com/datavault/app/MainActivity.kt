package com.datavault.app

import android.content.Intent
import android.net.TrafficStats
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF17243A)
private val Muted = Color(0xFF7C899B)
private val Blue = Color(0xFF4778F5)
private val PaleBlue = Color(0xFFEAF0FF)
private val Line = Color(0xFFE8EDF4)
private val Green = Color(0xFF18A878)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DataVaultApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataVaultApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("datavault", 0) }
    var tracking by remember { mutableStateOf(prefs.getBoolean("tracking", false)) }
    var page by remember { mutableStateOf("Home") }
    var menu by remember { mutableStateOf(false) }
    var rechargeDialog by remember { mutableStateOf(false) }
    var infoDialog by remember { mutableStateOf("") }
    var rxRate by remember { mutableLongStateOf(0L) }
    var txRate by remember { mutableLongStateOf(0L) }
    var totalBytes by remember { mutableLongStateOf(TrafficStats.getTotalRxBytes().coerceAtLeast(0) + TrafficStats.getTotalTxBytes().coerceAtLeast(0)) }
    var lastRx by remember { mutableLongStateOf(TrafficStats.getTotalRxBytes()) }
    var lastTx by remember { mutableLongStateOf(TrafficStats.getTotalTxBytes()) }
    var sessionBytes by remember { mutableLongStateOf(prefs.getLong("sessionBytes", 0L)) }
    var darkMode by remember { mutableStateOf(prefs.getBoolean("dark", false)) }
    var notifications by remember { mutableStateOf(prefs.getBoolean("notifications", true)) }
    var notice by remember { mutableStateOf("Ready to monitor this phone's network activity.") }

    LaunchedEffect(tracking) {
        prefs.edit().putBoolean("tracking", tracking).apply()
        while (tracking) {
            delay(1000)
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            if (rx >= 0 && tx >= 0 && lastRx >= 0 && lastTx >= 0) {
                rxRate = (rx - lastRx).coerceAtLeast(0)
                txRate = (tx - lastTx).coerceAtLeast(0)
                val delta = rxRate + txRate
                sessionBytes += delta
                totalBytes = rx + tx
                prefs.edit().putLong("sessionBytes", sessionBytes).apply()
                lastRx = rx
                lastTx = tx
            }
        }
    }

    val bg = if (darkMode) Color(0xFF101827) else Color(0xFFF7F9FD)
    val surface = if (darkMode) Color(0xFF1B2638) else Color.White
    val text = if (darkMode) Color(0xFFF4F7FC) else Ink
    val sub = if (darkMode) Color(0xFFACB8C9) else Muted

    Scaffold(
        containerColor = bg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("DataVault", color = text, fontWeight = FontWeight.ExtraBold, fontSize = 23.sp)
                        Text("Your data, clearly understood", color = sub, fontSize = 11.sp)
                    }
                },
                actions = {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More", tint = text) }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        listOf("All Data Details", "Daily Usage", "Saved Data History", "Recharge History", "Network Settings", "Notifications", "Help & About").forEach { item ->
                            DropdownMenuItem(
                                text = { Text(item) },
                                leadingIcon = { Icon(menuIcon(item), null, tint = Blue) },
                                onClick = {
                                    menu = false
                                    when (item) {
                                        "Network Settings" -> runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) }.onFailure { infoDialog = "Open your phone Settings and choose Connections or Network & Internet." }
                                        "Notifications" -> { page = "Settings"; infoDialog = "Notification preferences are saved in DataVault. Android notification delivery can be enabled in App info > Notifications." }
                                        "Help & About" -> infoDialog = "DataVault tracks network traffic on this device. It cannot create, store, transfer, or recharge SIM data. Rollover and recharge transactions must be provided by your mobile operator."
                                        else -> page = item
                                    }
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = bg)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = surface, tonalElevation = 8.dp) {
                listOf("Home", "Usage", "History", "Settings").forEach { item ->
                    NavigationBarItem(
                        selected = page == item,
                        onClick = { page = item },
                        icon = { Icon(when (item) { "Usage" -> Icons.Default.BarChart; "History" -> Icons.Default.History; "Settings" -> Icons.Default.Settings; else -> Icons.Default.Home }, item) },
                        label = { Text(item) },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = Blue, selectedTextColor = Blue, indicatorColor = PaleBlue, unselectedIconColor = sub, unselectedTextColor = sub)
                    )
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (page) {
                "Home" -> {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Good day", color = sub, fontSize = 13.sp)
                            Text("Your network at a glance", color = text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        }
                        Surface(color = if (tracking) Color(0xFFE5F8F1) else Color(0xFFEEF1F6), shape = CircleShape) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(7.dp).background(if (tracking) Green else Muted, CircleShape))
                                Spacer(Modifier.width(7.dp))
                                Text(if (tracking) "Live tracking" else "Paused", color = if (tracking) Green else Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                    SpeedHero(rxRate, txRate, surface, text, sub)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MetricCard("DEVICE TRAFFIC", bytes(totalBytes), "Since phone boot", Icons.Default.SimCard, surface, text, sub, Modifier.weight(1f))
                        MetricCard("THIS SESSION", bytes(sessionBytes), "Since tracking began", Icons.Default.QueryStats, surface, text, sub, Modifier.weight(1f))
                    }
                    Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(24.dp)) {
                        Column(Modifier.fillMaxWidth().padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = PaleBlue, shape = RoundedCornerShape(13.dp)) { Icon(Icons.Default.Savings, null, tint = Blue, modifier = Modifier.padding(10.dp).size(22.dp)) }
                                Spacer(Modifier.width(10.dp))
                                Column { Text("Saved Data Bank", color = text, fontWeight = FontWeight.Bold, fontSize = 16.sp); Text("Carrier rollover status", color = sub, fontSize = 11.sp) }
                                Spacer(Modifier.weight(1f))
                                Text("0 GB", color = Blue, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Spacer(Modifier.height(14.dp))
                            Text("Unused quota can roll over only when your operator supports it. This app cannot store SIM data or turn it into internet later.", color = sub, fontSize = 12.sp, lineHeight = 18.sp)
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = { infoDialog = "No carrier connection is configured. Contact your operator to confirm whether your plan supports data rollover. DataVault does not claim any saved quota without operator confirmation." }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Default.VerifiedUser, null, tint = Blue); Spacer(Modifier.width(8.dp)); Text("Check rollover eligibility", color = Blue)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(onClick = {
                            lastRx = TrafficStats.getTotalRxBytes(); lastTx = TrafficStats.getTotalTxBytes()
                            tracking = true; notice = "Monitoring started. Device traffic is now being measured."
                        }, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Blue)) {
                            Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(5.dp)); Text("Start tracking", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { tracking = false; notice = "Monitoring paused."; rxRate = 0; txRate = 0 }, modifier = Modifier.weight(1f).height(52.dp), shape = RoundedCornerShape(16.dp)) {
                            Icon(Icons.Default.Pause, null); Spacer(Modifier.width(5.dp)); Text("Pause")
                        }
                    }
                    Button(onClick = { rechargeDialog = true }, modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF17243A))) {
                        Icon(Icons.Default.Bolt, null); Spacer(Modifier.width(8.dp)); Text("Recharge mobile data")
                    }
                    Button(onClick = { infoDialog = "There is no stored data to activate. Only your telecom operator can provide rollover data. If your plan includes a data bank, activate it in the operator's official app." }, modifier = Modifier.fillMaxWidth().height(50.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = PaleBlue, contentColor = Blue)) {
                        Icon(Icons.Default.PlayCircle, null); Spacer(Modifier.width(8.dp)); Text("Use saved data")
                    }
                    Text(notice, color = sub, fontSize = 11.sp)
                }
                "Usage", "All Data Details", "Daily Usage" -> {
                    PageHeading(page, text, sub)
                    MetricCard("TOTAL DEVICE TRAFFIC", bytes(totalBytes), "Traffic since device boot (not carrier balance)", Icons.Default.DataUsage, surface, text, sub, Modifier.fillMaxWidth())
                    MetricCard("TRACKING SESSION", bytes(sessionBytes), "Measured while DataVault tracking is on", Icons.Default.Timeline, surface, text, sub, Modifier.fillMaxWidth())
                    MetricCard("DOWNLOAD SPEED", speed(rxRate) + "/s", "Current device receive rate", Icons.Default.Download, surface, text, sub, Modifier.fillMaxWidth())
                    MetricCard("UPLOAD SPEED", speed(txRate) + "/s", "Current device send rate", Icons.Default.Upload, surface, text, sub, Modifier.fillMaxWidth())
                    Button(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_DATA_USAGE_SETTINGS)) }.onFailure { infoDialog = "Open Android Settings > Connections > Data usage to see your carrier's data usage." } }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.OpenInNew, null); Spacer(Modifier.width(8.dp)); Text("Open Android data usage") }
                    Text("Android may report device-wide traffic differently from your operator's billing counter.", color = sub, fontSize = 11.sp)
                }
                "History", "Saved Data History", "Recharge History" -> {
                    PageHeading(page, text, sub)
                    Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(18.dp)) {
                            Icon(Icons.Default.History, null, tint = Blue, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.height(8.dp))
                            Text(if (page == "Recharge History") "No recharge transactions recorded" else "No confirmed rollover history", color = text, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text("DataVault does not process payments or receive carrier transaction records. Recharges completed in your operator's app will appear there.", color = sub, fontSize = 12.sp, lineHeight = 18.sp)
                            Spacer(Modifier.height(12.dp))
                            OutlinedButton(onClick = { rechargeDialog = true }, shape = RoundedCornerShape(12.dp)) { Text("Open recharge options") }
                        }
                    }
                    Text("Current tracking session: " + bytes(sessionBytes), color = sub, fontSize = 12.sp)
                }
                "Settings" -> {
                    PageHeading("Settings", text, sub)
                    SettingRow("Dark appearance", "Switch between light and dark themes", darkMode, { darkMode = it; prefs.edit().putBoolean("dark", it).apply() }, surface, text, sub)
                    SettingRow("In-app notifications", "Show DataVault status messages", notifications, { notifications = it; prefs.edit().putBoolean("notifications", it).apply() }, surface, text, sub)
                    Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(18.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Network & privacy", color = text, fontWeight = FontWeight.Bold)
                            Text("Open Android network settings to manage SIM and Wi-Fi connections. DataVault does not read your SMS, contacts, or carrier account.", color = sub, fontSize = 12.sp, lineHeight = 18.sp)
                            TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_WIRELESS_SETTINGS)) } }) { Text("Open network settings") }
                            TextButton(onClick = { infoDialog = "DataVault reads Android device traffic counters. It does not collect passwords, SMS, contacts, or payment details." }) { Text("Privacy information") }
                        }
                    }
                    Text("DataVault • Version 1.1", color = sub, fontSize = 11.sp)
                }
                else -> { PageHeading(page, text, sub); Text("Choose an option from the menu or bottom navigation.", color = sub) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (rechargeDialog) {
        AlertDialog(
            onDismissRequest = { rechargeDialog = false },
            title = { Text("Choose your mobile operator") },
            text = { Text("Select your operator to open its recharge page. Payment is completed securely on the operator's website; DataVault does not take payment.") },
            confirmButton = {
                Column {
                    listOf(
                        "Jio" to "https://www.jio.com/selfcare/recharge/mobility/",
                        "Airtel" to "https://www.airtel.in/recharge/",
                        "Vi" to "https://www.myvi.in/prepaid/online-mobile-recharge",
                        "BSNL" to "https://www.bsnl.co.in/"
                    ).forEach { (name, url) ->
                        TextButton(onClick = {
                            rechargeDialog = false
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                                .onFailure { infoDialog = "Could not open the recharge page. Check your internet connection and try again." }
                        }, modifier = Modifier.fillMaxWidth()) { Text(name + "  ·  Open official page", color = Blue) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { rechargeDialog = false }) { Text("Cancel") } }
        )
    }
    if (infoDialog.isNotBlank()) {
        AlertDialog(onDismissRequest = { infoDialog = "" }, title = { Text("DataVault") }, text = { Text(infoDialog) }, confirmButton = { TextButton(onClick = { infoDialog = "" }) { Text("OK") } })
    }
}

@Composable
private fun SpeedHero(rx: Long, tx: Long, surface: Color, text: Color, sub: Color) {
    val transition = rememberInfiniteTransition(label = "speedPulse")
    val pulse by transition.animateFloat(initialValue = 0.96f, targetValue = 1.04f, animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(26.dp), elevation = CardDefaults.cardElevation(5.dp)) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFFEAF0FF), Color.White, Color(0xFFF2F8FF)))).padding(20.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Surface(color = Color.White, shape = CircleShape, shadowElevation = 5.dp, modifier = Modifier.scale(pulse)) {
                    Icon(Icons.Default.WifiTethering, null, tint = Blue, modifier = Modifier.padding(15.dp).size(30.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text("LIVE NETWORK SPEED", color = Muted, fontSize = 10.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Bold)
                Text(speed(rx) + "/s", color = Blue, fontSize = 38.sp, fontWeight = FontWeight.ExtraBold)
                Text("DOWNLOAD", color = Muted, fontSize = 10.sp)
                Spacer(Modifier.height(18.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("↓  Download", color = Muted, fontSize = 11.sp); Text(speed(rx) + "/s", color = text, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text("↑  Upload", color = Muted, fontSize = 11.sp); Text(speed(tx) + "/s", color = text, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, caption: String, icon: ImageVector, surface: Color, text: Color, sub: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(20.dp), elevation = CardDefaults.cardElevation(2.dp)) {
        Column(Modifier.padding(15.dp)) {
            Surface(color = PaleBlue, shape = RoundedCornerShape(11.dp)) { Icon(icon, null, tint = Blue, modifier = Modifier.padding(8.dp).size(20.dp)) }
            Spacer(Modifier.height(10.dp))
            Text(title, color = sub, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
            Text(value, color = text, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            Text(caption, color = sub, fontSize = 10.sp, lineHeight = 14.sp)
        }
    }
}

@Composable
private fun PageHeading(title: String, text: Color, sub: Color) {
    Text(title, color = text, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
    Text("A clear view of your mobile network activity", color = sub, fontSize = 12.sp)
}

@Composable
private fun SettingRow(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit, surface: Color, text: Color, sub: Color) {
    Card(colors = CardDefaults.cardColors(containerColor = surface), shape = RoundedCornerShape(17.dp)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(title, color = text, fontWeight = FontWeight.SemiBold); Text(subtitle, color = sub, fontSize = 11.sp) }
            Switch(checked = checked, onCheckedChange = onChecked, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = Blue))
        }
    }
}

private fun menuIcon(item: String): ImageVector = when (item) {
    "All Data Details" -> Icons.Default.DataUsage
    "Daily Usage" -> Icons.Default.CalendarMonth
    "Saved Data History" -> Icons.Default.Savings
    "Recharge History" -> Icons.Default.ReceiptLong
    "Network Settings" -> Icons.Default.Wifi
    "Notifications" -> Icons.Default.Notifications
    else -> Icons.Default.Help
}

private fun speed(n: Long): String = when {
    n < 1024 -> "$n B"
    n < 1048576 -> String.format(Locale.US, "%.1f KB", n / 1024.0)
    else -> String.format(Locale.US, "%.2f MB", n / 1048576.0)
}

private fun bytes(n: Long): String = when {
    n <= 0 -> "0 MB"
    n < 1048576 -> String.format(Locale.US, "%.0f KB", n / 1024.0)
    n < 1073741824 -> String.format(Locale.US, "%.2f MB", n / 1048576.0)
    else -> String.format(Locale.US, "%.2f GB", n / 1073741824.0)
}
