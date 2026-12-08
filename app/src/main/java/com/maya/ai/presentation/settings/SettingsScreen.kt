package com.maya.ai.presentation.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.maya.ai.data.datastore.PreferencesManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val preferencesManager = remember { PreferencesManager(context) }
    val scope = rememberCoroutineScope()

    val mayaActive by preferencesManager.mayaActive.collectAsState(initial = false)
    val autoReadSms by preferencesManager.autoReadSms.collectAsState(initial = false)
    val floatingBubble by preferencesManager.floatingBubbleEnabled.collectAsState(initial = false)
    val autoStart by preferencesManager.autoStartOnBoot.collectAsState(initial = false)
    val rootAccessEnabled by preferencesManager.rootAccessEnabled.collectAsState(initial = false)
    val ttsEnabledPref by preferencesManager.ttsEnabled.collectAsState(initial = true)

    var wakeWordEnabled by remember { mutableStateOf(true) }
    var ttsEnabled by remember(ttsEnabledPref) { mutableStateOf(ttsEnabledPref) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { ApiKeyCard() }

        item {
            Text(
                text = "General Settings",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            SettingCard {
                SettingSwitchRow(
                    title = "Dholi Active",
                    subtitle = "Enable Dholi AI assistant",
                    icon = Icons.Default.Power,
                    checked = mayaActive,
                    onCheckedChange = { enabled ->
                        scope.launch {
                            preferencesManager.setMayaActive(enabled)
                        }
                    }
                )
            }
        }

        item {
            Text(
                text = "Voice Settings",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        item {
            SettingCard {
                Column {
                    SettingSwitchRow(
                        title = "Wake Word Detection",
                        subtitle = "Listen for \"Hey Dholi\"",
                        icon = Icons.Default.RecordVoiceOver,
                        checked = wakeWordEnabled,
                        onCheckedChange = { wakeWordEnabled = it }
                    )

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    SettingSwitchRow(
                        title = "Text-to-Speech",
                        subtitle = "Enable voice responses",
                        icon = Icons.Default.VolumeUp,
                        checked = ttsEnabled,
                        onCheckedChange = { enabled ->
                            ttsEnabled = enabled
                        }
                    )
                }
            }
        }

        item {
            Text(
                text = "AI Provider",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        item {
            SettingCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Current Provider",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "OpenAI GPT-4",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { /* Open provider selection */ },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Change Provider")
                    }
                }
            }
        }

        item {
            Text(
                text = "Automation",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        item {
            SettingCard {
                Column {
                    SettingSwitchRow(
                        title = "Auto-read SMS",
                        subtitle = "Read incoming SMS aloud",
                        icon = Icons.Default.Message,
                        checked = autoReadSms,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                preferencesManager.setAutoReadSms(enabled)
                            }
                        }
                    )

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    SettingSwitchRow(
                        title = "Floating Bubble",
                        subtitle = "Show floating assistant bubble",
                        icon = Icons.Default.BubbleChart,
                        checked = floatingBubble,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                preferencesManager.setFloatingBubbleEnabled(enabled)
                            }
                        }
                    )

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    SettingSwitchRow(
                        title = "Auto-start on Boot",
                        subtitle = "Start Dholi when device boots",
                        icon = Icons.Default.PowerSettingsNew,
                        checked = autoStart,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                preferencesManager.setAutoStartOnBoot(enabled)
                            }
                        }
                    )

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    SettingSwitchRow(
                        title = "Root Access",
                        subtitle = "Enable advanced root automation",
                        icon = Icons.Default.Security,
                        checked = rootAccessEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                preferencesManager.setRootAccessEnabled(enabled)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        content()
    }
}

@Composable
fun SettingSwitchRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun SettingClickableRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Navigate",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}
