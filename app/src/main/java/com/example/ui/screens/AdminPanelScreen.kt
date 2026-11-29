package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.festival.FestivalCatalog
import com.example.data.model.AdminAuditLog
import com.example.data.model.FestivalThemeConfig
import com.example.data.model.SafetyReport
import com.example.ui.components.GlassCard
import com.example.ui.theme.DangerRose
import com.example.ui.theme.KannadaFontFamily
import com.example.ui.theme.OnlineMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    festivalConfig: FestivalThemeConfig?,
    previewFestivalId: String?,
    reports: List<SafetyReport>,
    auditLogs: List<AdminAuditLog>,
    onPreviewFestival: (String?) -> Unit,
    onSaveFestivalConfig: (FestivalThemeConfig) -> Unit,
    onResolveReport: (reportId: String, status: String, note: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) }

    var enabled by remember(festivalConfig) { mutableStateOf(festivalConfig?.enabled ?: false) }
    var mode by remember(festivalConfig) { mutableStateOf(festivalConfig?.mode ?: "auto") }
    var selectedFestivalId by remember(festivalConfig) { mutableStateOf(festivalConfig?.selectedFestivalId ?: "diwali") }
    var scheduleStartIso by remember(festivalConfig) { mutableStateOf(festivalConfig?.scheduleStartIso ?: "") }
    var scheduleEndIso by remember(festivalConfig) { mutableStateOf(festivalConfig?.scheduleEndIso ?: "") }
    var animationIntensity by remember(festivalConfig) { mutableStateOf(festivalConfig?.animationIntensity ?: "medium") }
    var decorationDensity by remember(festivalConfig) { mutableStateOf(festivalConfig?.decorationDensity ?: "balanced") }
    var soundEnabled by remember(festivalConfig) { mutableStateOf(festivalConfig?.soundEnabled ?: false) }
    var soundVolume by remember(festivalConfig) { mutableDoubleStateOf(festivalConfig?.soundVolume ?: 0.4) }
    var prideEnabled by remember(festivalConfig) { mutableStateOf(festivalConfig?.prideEnabled ?: false) }

    var customPrimaryHex by remember(festivalConfig) { mutableStateOf(festivalConfig?.customPrimaryHex ?: "") }
    var customSecondaryHex by remember(festivalConfig) { mutableStateOf(festivalConfig?.customSecondaryHex ?: "") }
    var customAccentHex by remember(festivalConfig) { mutableStateOf(festivalConfig?.customAccentHex ?: "") }
    var customBgHex by remember(festivalConfig) { mutableStateOf(festivalConfig?.customBgHex ?: "") }
    var customCardHex by remember(festivalConfig) { mutableStateOf(festivalConfig?.customCardHex ?: "") }
    var customIncomingHex by remember(festivalConfig) { mutableStateOf(festivalConfig?.customIncomingBubbleHex ?: "") }
    var customOutgoingHex by remember(festivalConfig) { mutableStateOf(festivalConfig?.customOutgoingBubbleHex ?: "") }

    fun buildConfig(): FestivalThemeConfig = FestivalThemeConfig(
        id = "festivalTheme",
        enabled = enabled,
        mode = mode,
        selectedFestivalId = selectedFestivalId,
        scheduleStartIso = scheduleStartIso,
        scheduleEndIso = scheduleEndIso,
        timezone = "Asia/Kolkata",
        animationIntensity = animationIntensity,
        decorationDensity = decorationDensity,
        soundEnabled = soundEnabled,
        soundVolume = soundVolume,
        prideEnabled = prideEnabled,
        customPrimaryHex = customPrimaryHex,
        customSecondaryHex = customSecondaryHex,
        customAccentHex = customAccentHex,
        customBgHex = customBgHex,
        customCardHex = customCardHex,
        customIncomingBubbleHex = customIncomingHex,
        customOutgoingBubbleHex = customOutgoingHex
    )

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Admin Panel") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                modifier = Modifier.widthIn(max = 720.dp)
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Festival Themes") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Reports (${reports.count { it.status == "open" }})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Audit Log") })
            }

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Festival Theme Engine (31 Presets)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("Asia/Kolkata timezone with automatic year-boundary handling", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Activation Mode", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = mode == "auto", onClick = { mode = "auto" }, label = { Text("Auto Schedule") })
                                    FilterChip(selected = mode == "manual", onClick = { mode = "manual" }, label = { Text("Manual Override") })
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Allow Pride Celebration Theme", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = prideEnabled, onCheckedChange = { prideEnabled = it })
                                }
                            }
                        }

                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Select Festival (${FestivalCatalog.allFestivals.size} Supported)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(8.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(FestivalCatalog.allFestivals, key = { it.id }) { preset ->
                                        val isSel = selectedFestivalId == preset.id
                                        FilterChip(
                                            selected = isSel,
                                            onClick = {
                                                selectedFestivalId = preset.id
                                                onPreviewFestival(preset.id)
                                            },
                                            label = {
                                                Column {
                                                    Text(preset.name)
                                                    preset.kannadaTitle?.let { k ->
                                                        Text(k, fontFamily = KannadaFontFamily, style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onPreviewFestival(selectedFestivalId) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text(if (previewFestivalId == selectedFestivalId) "Previewing" else "Preview")
                                    }
                                    OutlinedButton(
                                        onClick = { onPreviewFestival(null) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Exit Preview")
                                    }
                                }
                            }
                        }

                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Schedule & Particle Controls", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = scheduleStartIso,
                                        onValueChange = { scheduleStartIso = it },
                                        label = { Text("Start (YYYY-MM-DD)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = scheduleEndIso,
                                        onValueChange = { scheduleEndIso = it },
                                        label = { Text("End (YYYY-MM-DD)") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Animation Intensity", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("low", "medium", "high").forEach { lvl ->
                                        FilterChip(selected = animationIntensity == lvl, onClick = { animationIntensity = lvl }, label = { Text(lvl.uppercase()) })
                                    }
                                }
                                Text("Decoration Density", style = MaterialTheme.typography.labelLarge)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("minimal", "balanced", "rich").forEach { d ->
                                        FilterChip(selected = decorationDensity == d, onClick = { decorationDensity = d }, label = { Text(d.uppercase()) })
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Festival Sound Effects (Off by default)", style = MaterialTheme.typography.bodyMedium)
                                    Switch(checked = soundEnabled, onCheckedChange = { soundEnabled = it })
                                }
                                if (soundEnabled) {
                                    Slider(
                                        value = soundVolume.toFloat(),
                                        onValueChange = { soundVolume = it.toDouble() },
                                        valueRange = 0f..1f
                                    )
                                }
                            }
                        }

                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("Custom Hex Color Overrides (Optional)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = customPrimaryHex, onValueChange = { customPrimaryHex = it }, label = { Text("Primary Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = customSecondaryHex, onValueChange = { customSecondaryHex = it }, label = { Text("Secondary Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = customAccentHex, onValueChange = { customAccentHex = it }, label = { Text("Accent Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = customBgHex, onValueChange = { customBgHex = it }, label = { Text("Background Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(value = customCardHex, onValueChange = { customCardHex = it }, label = { Text("Card Hex") }, singleLine = true, modifier = Modifier.weight(1f))
                                    OutlinedTextField(value = customIncomingHex, onValueChange = { customIncomingHex = it }, label = { Text("Incoming Bubble") }, singleLine = true, modifier = Modifier.weight(1f))
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                OutlinedTextField(value = customOutgoingHex, onValueChange = { customOutgoingHex = it }, label = { Text("Outgoing Bubble Hex") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            customPrimaryHex = ""
                                            customSecondaryHex = ""
                                            customAccentHex = ""
                                            customBgHex = ""
                                            customCardHex = ""
                                            customIncomingHex = ""
                                            customOutgoingHex = ""
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("Restore Colors")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            enabled = false
                                            mode = "auto"
                                            onPreviewFestival(null)
                                            onSaveFestivalConfig(FestivalThemeConfig(id = "festivalTheme", enabled = false))
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Reset Default")
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { onSaveFestivalConfig(buildConfig()) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_festival_config_button")
                                ) {
                                    Text("Apply & Save Theme Globally")
                                }
                            }
                        }
                    }

                    1 -> {
                        if (reports.isEmpty()) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("Moderation queue is clean. No safety reports found.")
                                }
                            }
                        } else {
                            items(reports, key = { it.id }) { report ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(report.targetLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Surface(
                                            color = if (report.status == "open") DangerRose.copy(alpha = 0.16f) else OnlineMint.copy(alpha = 0.16f),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = report.status.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (report.status == "open") DangerRose else OnlineMint,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text("Context: ${report.contextType} • ${report.reason}", style = MaterialTheme.typography.bodySmall)
                                    if (report.status == "open") {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onResolveReport(report.id, "resolved", "Reviewed & actioned by admin") },
                                                modifier = Modifier.weight(1f),
                                                colors = ButtonDefaults.buttonColors(containerColor = OnlineMint)
                                            ) { Text("Resolve") }
                                            OutlinedButton(
                                                onClick = { onResolveReport(report.id, "dismissed", "Dismissed by admin") },
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Dismiss") }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        if (auditLogs.isEmpty()) {
                            item {
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text("No admin audit events recorded yet.")
                                }
                            }
                        } else {
                            items(auditLogs, key = { it.id }) { entry ->
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Text(entry.action.uppercase(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text(entry.summary, style = MaterialTheme.typography.bodyMedium)
                                    Text("By ${entry.adminEmail}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
