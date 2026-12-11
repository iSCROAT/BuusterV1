package com.scroat.buuster.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scroat.buuster.data.DeviceMetrics
import com.scroat.buuster.data.RunningApp
import com.scroat.buuster.data.RunningApps
import com.scroat.buuster.data.SystemMetrics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---- Palette (dark + lime accent, inspired by the reference UI) ----
val Bg = Color(0xFF0B0F0C)
val Card = Color(0xFF151A16)
val CardAlt = Color(0xFF1D241F)
val Accent = Color(0xFFB6F34A)
val TextPri = Color(0xFFEDF2EA)
val TextSec = Color(0xFF8B968C)
val Hot = Color(0xFFFF8A3D)

class BoostState {
    var metrics by mutableStateOf<DeviceMetrics?>(null)
    var cpu by mutableIntStateOf(0)
    var thermal by mutableFloatStateOf(1f)
    var freedMb by mutableLongStateOf(0L)
    var apps by mutableStateOf<List<RunningApp>>(emptyList())
}

@Composable
fun BoostApp() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { BoostState() }

    LaunchedEffect(Unit) {
        while (true) {
            state.metrics = SystemMetrics.read(ctx)
            state.cpu = SystemMetrics.cpuUsagePct()
            state.thermal = SystemMetrics.thermalStatus(ctx)
            delay(2000)
        }
    }
    LaunchedEffect(Unit) { state.apps = RunningApps.scan(ctx) }

    var tab by remember { mutableIntStateOf(0) }
    Surface(color = Bg) {
        Column(Modifier.fillMaxSize()) {
            Header(state)
            when (tab) {
                0 -> HomeTab(state, scope, ctx)
                1 -> AppsTab(state)
                2 -> BoostTab(state, scope, ctx)
            }
            BottomNav(tab) { tab = it }
        }
    }
}

// ---- Header: live device stats strip (adapted from the reference header) ----
@Composable
fun Header(s: BoostState) {
    val m = s.metrics
    Column(
        Modifier
            .fillMaxWidth()
            .background(Card)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.RocketLaunch, null, tint = Accent, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text("Buuster", color = TextPri, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.weight(1f))
            if (m != null) {
                Text("${m.batteryPct}%", color = Accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCell(if (m != null) "${m.ramUsagePct}%" else "—", "RAM", Modifier.weight(1f))
            StatCell(if (m != null) "${(100 - s.thermal * 100).toInt()}°" else "—", "TERMICO", Modifier.weight(1f))
            StatCell("${s.cpu}%", "CPU", Modifier.weight(1f))
        }
    }
}

@Composable
fun StatCell(value: String, label: String, mod: Modifier = Modifier) {
    Column(
        mod
            .background(CardAlt, RoundedCornerShape(14.dp))
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, color = Accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, color = TextSec, fontSize = 10.sp, letterSpacing = 1.5.sp)
    }
}

// ---- Home: big circular gauge + quick actions ----
@Composable
fun HomeTab(s: BoostState, scope: kotlinx.coroutines.CoroutineScope, ctx: android.content.Context) {
    val m = s.metrics
    LazyColumn(
        Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Card, RoundedCornerShape(20.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { (m?.ramUsagePct ?: 0) / 100f },
                        modifier = Modifier.size(140.dp),
                        color = if ((m?.ramUsagePct ?: 0) > 80) Hot else Accent,
                        trackColor = CardAlt,
                        strokeWidth = 10.dp
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            if (m != null) "${m.ramUsedMb / 1024}" else "—",
                            color = TextPri, fontSize = 34.sp, fontWeight = FontWeight.Bold
                        )
                        Text("GB EM USO", color = TextSec, fontSize = 11.sp, letterSpacing = 1.5.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { scope.launch { s.freedMb = RunningApps.freeMemory(ctx) } },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Accent,
                        contentColor = Color(0xFF0B0F0C)
                    ),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(52.dp)
                ) {
                    Icon(Icons.Filled.Bolt, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (s.freedMb > 0) "Liberei ${s.freedMb} MB de novo" else "Otimizar agora",
                        fontWeight = FontWeight.Bold, fontSize = 16.sp
                    )
                }
            }
        }
        item { Text("SISTEMA", color = TextSec, fontSize = 12.sp, letterSpacing = 2.sp) }
        item {
            MetricRow(
                Icons.Filled.BatteryChargingFull, "Bateria",
                m?.let { "${it.batteryPct}% · ${it.batteryTempC}°C" } ?: "—",
                Accent
            )
        }
        item {
            MetricRow(
                Icons.Filled.Storage, "Armazenamento",
                m?.let { "%.1f GB livres de %.0f GB (%d%% usados)".format(it.storageFreeGb, it.storageTotalGb, it.storageUsagePct) }
                    ?: "—",
                Accent
            )
        }
        item {
            MetricRow(
                Icons.Filled.DeviceThermostat, "Termico",
                if (s.thermal > 0.6f) "Normal" else if (s.thermal > 0.3f) "Aquecendo" else "Quente",
                if (s.thermal > 0.6f) Accent else Hot
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
fun MetricRow(icon: ImageVector, title: String, value: String, tint: Color) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Card, RoundedCornerShape(16.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = TextPri, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = TextSec, fontSize = 13.sp)
        }
    }
}

// ---- Apps: real running apps list ----
@Composable
fun AppsTab(s: BoostState) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("APPS EM EXECUCAO", color = TextSec, fontSize = 12.sp, letterSpacing = 2.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { }) { Text("REORDER", color = Accent, fontSize = 12.sp) }
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(s.apps, key = { it.packageName }) { app ->
                val bmp = remember(app.packageName) { app.icon?.toImageBitmapSafe() }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Card, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = app.label.toString(),
                            modifier = Modifier.size(40.dp)
                        )
                    } else {
                        Box(
                            Modifier
                                .size(40.dp)
                                .background(CardAlt, androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Apps, null, tint = TextSec)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(app.label.toString(), color = TextPri, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(app.packageName, color = TextSec, fontSize = 12.sp)
                    }
                    Text("PID ${app.pid}", color = TextSec, fontSize = 11.sp)
                }
            }
        }
    }
}

private fun android.graphics.drawable.Drawable.toImageBitmapSafe() =
    runCatching {
        val w = intrinsicWidth.coerceAtLeast(1)
        val h = intrinsicHeight.coerceAtLeast(1)
        val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bmp)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        bmp.asImageBitmap()
    }.getOrNull()

// ---- Boost tab: one-tap real optimization ----
@Composable
fun BoostTab(s: BoostState, scope: kotlinx.coroutines.CoroutineScope, ctx: android.content.Context) {
    Column(
        Modifier.fillMaxSize().padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val m = s.metrics
        Text("MODO TURBO", color = TextSec, fontSize = 14.sp, letterSpacing = 2.sp)
        Spacer(Modifier.height(8.dp))
        Text(
            if (m != null) "${m.ramUsagePct}% RAM em uso" else "Carregando…",
            color = TextPri, fontSize = 26.sp, fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { scope.launch { s.freedMb = RunningApps.freeMemory(ctx) } },
            colors = ButtonDefaults.buttonColors(
                containerColor = Accent,
                contentColor = Color(0xFF0B0F0C)
            ),
            shape = RoundedCornerShape(50),
            modifier = Modifier.size(170.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Bolt, null, modifier = Modifier.size(48.dp))
                Text("BOOST", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
            }
        }
        Spacer(Modifier.height(20.dp))
        Text(
            if (s.freedMb > 0) "Memoria liberada: ${s.freedMb} MB (real)" else "Toque para liberar memoria real",
            color = TextSec, fontSize = 13.sp
        )
    }
}

// ---- Bottom navigation (Home / Apps / Boost) ----
@Composable
fun BottomNav(current: Int, onSelect: (Int) -> Unit) {
    NavigationBar(containerColor = Card) {
        listOf(
            Icons.Filled.Home to "Inicio",
            Icons.Filled.Apps to "Apps",
            Icons.Filled.Bolt to "Boost"
        ).forEachIndexed { i, (icon, label) ->
            NavigationBarItem(
                selected = current == i,
                onClick = { onSelect(i) },
                icon = { Icon(icon, null) },
                label = { Text(label) }
            )
        }
    }
}
