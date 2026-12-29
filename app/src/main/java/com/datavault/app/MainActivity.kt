package com.datavault.app

import android.net.TrafficStats
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

private val Navy = Color(0xFF081426)
private val Panel = Color(0xFF11243B)
private val Cyan = Color(0xFF42D9E8)
private val Muted = Color(0xFF9CB2C9)

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { DataVaultApp() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataVaultApp() {
 var tracking by remember { mutableStateOf(false) }
 var rxRate by remember { mutableLongStateOf(0L) }
 var txRate by remember { mutableLongStateOf(0L) }
 var total by remember { mutableLongStateOf(0L) }
 var lastRx by remember { mutableLongStateOf(TrafficStats.getTotalRxBytes()) }
 var lastTx by remember { mutableLongStateOf(TrafficStats.getTotalTxBytes()) }
 var menu by remember { mutableStateOf(false) }
 var notice by remember { mutableStateOf("Tap Recharge Now to begin monitoring device traffic.") }
 var page by remember { mutableStateOf("Home") }

 LaunchedEffect(tracking) {
  while (tracking) {
   delay(1000)
   val rx = TrafficStats.getTotalRxBytes()
   val tx = TrafficStats.getTotalTxBytes()
   if (rx >= 0 && tx >= 0) {
    rxRate = (rx-lastRx).coerceAtLeast(0); txRate = (tx-lastTx).coerceAtLeast(0)
    total = rx+tx; lastRx = rx; lastTx = tx
   }
  }
 }
 Scaffold(
  containerColor = Navy,
  topBar = {
   TopAppBar(
    title = { Column { Text("DataVault", color=Color.White, fontWeight=FontWeight.Bold, fontSize=22.sp); Text("Your data usage companion", color=Muted, fontSize=11.sp) } },
    actions = {
     IconButton(onClick={menu=true}) { Icon(Icons.Default.MoreVert,"More",tint=Color.White) }
     DropdownMenu(expanded=menu,onDismissRequest={menu=false}) {
      listOf("All Data Details","Daily Usage","Saved Data History","Recharge History","Network Settings","Notifications","Help & About").forEach { item ->
       DropdownMenuItem(text={Text(item)},onClick={page=item; notice=if(item=="Saved Data History") "No carrier-confirmed rollover records yet." else "$item: carrier details need operator support."; menu=false})
      }
     }
    }, colors=TopAppBarDefaults.topAppBarColors(containerColor=Navy)
   )
  },
  bottomBar = {
   NavigationBar(containerColor=Panel) {
    listOf("Home","Usage","History","Settings").forEach { item ->
     NavigationBarItem(selected=page==item,onClick={page=item},
      icon={Icon(when(item){"Usage"->Icons.Default.BarChart;"History"->Icons.Default.History;"Settings"->Icons.Default.Settings;else->Icons.Default.Home},item)},
      label={Text(item)},colors=NavigationBarItemDefaults.colors(selectedIconColor=Cyan,selectedTextColor=Cyan,indicatorColor=Color(0xFF1D4059),unselectedIconColor=Muted,unselectedTextColor=Muted))
    }
   }
  }
 ) { padding ->
  Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).background(Brush.verticalGradient(listOf(Navy,Color(0xFF0B1C30)))).padding(18.dp), verticalArrangement=Arrangement.spacedBy(16.dp)) {
   Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
    Column { Text("Good day!",color=Muted,fontSize=14.sp); Text(if(page=="Home") "Your network at a glance" else page,color=Color.White,fontSize=20.sp,fontWeight=FontWeight.SemiBold) }
    Surface(color=Color(0xFF123A43),shape=CircleShape) { Row(Modifier.padding(horizontal=12.dp,vertical=8.dp),verticalAlignment=Alignment.CenterVertically) { Box(Modifier.size(7.dp).background(if(tracking) Cyan else Muted,CircleShape)); Spacer(Modifier.width(7.dp)); Text(if(tracking) "Tracking" else "Paused",color=Color.White,fontSize=12.sp) } }
   }
   Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(26.dp)) {
    Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally) {
     Text("LIVE NETWORK SPEED",color=Muted,fontSize=11.sp,letterSpacing=1.5.sp); Spacer(Modifier.height(10.dp))
     Text(speed(rxRate),color=Cyan,fontSize=42.sp,fontWeight=FontWeight.Bold); Text("DOWNLOAD / sec",color=Muted,fontSize=10.sp)
     Spacer(Modifier.height(18.dp)); Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly) { MiniSpeed("↓ Download",speed(rxRate)); MiniSpeed("↑ Upload",speed(txRate)) }
    }
   }
   Row(horizontalArrangement=Arrangement.spacedBy(12.dp)) {
    InfoCard("SIM DATA","Device usage",bytes(total),Icons.Default.SimCard,Modifier.weight(1f))
    InfoCard("PREMIUM WI-FI","Connection","Auto detect",Icons.Default.Wifi,Modifier.weight(1f))
   }
   Card(colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(24.dp)) {
    Column(Modifier.padding(18.dp)) {
     Row(verticalAlignment=Alignment.CenterVertically) { Icon(Icons.Default.Savings,null,tint=Cyan); Spacer(Modifier.width(8.dp)); Text("Saved Data Bank",color=Color.White,fontWeight=FontWeight.SemiBold,fontSize=17.sp) }
     Spacer(Modifier.height(8.dp)); Text("0.00 GB",color=Cyan,fontSize=32.sp,fontWeight=FontWeight.Bold)
     Text("No carrier-confirmed rollover data",color=Muted,fontSize=12.sp); Spacer(Modifier.height(12.dp))
     Text("Unused mobile data can roll over only when your telecom operator supports it. This app tracks device traffic; it cannot store or recreate internet quota.",color=Muted,fontSize=12.sp,lineHeight=18.sp)
    }
   }
   Row(horizontalArrangement=Arrangement.spacedBy(10.dp)) {
    Button(onClick={tracking=true; notice="Monitoring started. This measures device traffic; it does not save unused SIM quota.";lastRx=TrafficStats.getTotalRxBytes();lastTx=TrafficStats.getTotalTxBytes()},modifier=Modifier.weight(1f).height(52.dp),colors=ButtonDefaults.buttonColors(containerColor=Cyan,contentColor=Navy),shape=RoundedCornerShape(16.dp)) { Text("Recharge Now",fontWeight=FontWeight.Bold) }
    OutlinedButton(onClick={tracking=false;notice="Monitoring paused."},modifier=Modifier.weight(1f).height(52.dp),border=androidx.compose.foundation.BorderStroke(1.dp,Cyan),shape=RoundedCornerShape(16.dp)) { Text("Pause",color=Cyan) }
   }
   Button(onClick={notice="Saved data requires carrier authorization. Check with your operator whether your plan supports rollover."},modifier=Modifier.fillMaxWidth().height(52.dp),colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF1B3852)),shape=RoundedCornerShape(16.dp)) { Icon(Icons.Default.PlayArrow,null,tint=Cyan); Spacer(Modifier.width(8.dp)); Text("Use Saved Data",color=Color.White) }
   Card(colors=CardDefaults.cardColors(containerColor=Color(0xFF102B3A)),shape=RoundedCornerShape(16.dp)) { Text(notice,Modifier.padding(14.dp),color=Color(0xFFBCEAF0),fontSize=12.sp,lineHeight=18.sp) }
   Text("Usage figure is total device traffic since boot, not your carrier billing-cycle balance.",color=Muted,fontSize=10.sp)
   Spacer(Modifier.height(12.dp))
  }
 }
}

@Composable private fun MiniSpeed(label:String,value:String) { Column(horizontalAlignment=Alignment.CenterHorizontally) { Text(label,color=Muted,fontSize=11.sp); Text(value,color=Color.White,fontSize=16.sp,fontWeight=FontWeight.SemiBold) } }
@Composable private fun InfoCard(title:String,subtitle:String,value:String,icon:androidx.compose.ui.graphics.vector.ImageVector,modifier:Modifier=Modifier) {
 Card(modifier,colors=CardDefaults.cardColors(containerColor=Panel),shape=RoundedCornerShape(20.dp)) { Column(Modifier.padding(14.dp)) { Icon(icon,null,tint=Cyan); Spacer(Modifier.height(10.dp)); Text(title,color=Muted,fontSize=10.sp,fontWeight=FontWeight.Bold); Text(value,color=Color.White,fontSize=17.sp,fontWeight=FontWeight.Bold); Text(subtitle,color=Muted,fontSize=10.sp) } }
}
private fun speed(n:Long)=when { n<1024 -> "$n B"; n<1048576 -> String.format(Locale.US,"%.1f KB",n/1024.0); else -> String.format(Locale.US,"%.2f MB",n/1048576.0) }
private fun bytes(n:Long)=when { n<=0 -> "0 MB"; n<1048576 -> String.format(Locale.US,"%.0f KB",n/1024.0); n<1073741824 -> String.format(Locale.US,"%.2f MB",n/1048576.0); else -> String.format(Locale.US,"%.2f GB",n/1073741824.0) }
