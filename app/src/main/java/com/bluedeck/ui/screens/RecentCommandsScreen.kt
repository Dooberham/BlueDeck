package com.bluedeck.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bluedeck.ui.theme.ErrorRed
import com.bluedeck.viewmodel.VehicleViewModel

/** The commands sent from this app, newest first. Healthy results stay neutral; only failures are coloured. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentCommandsScreen(
    vehicleViewModel: VehicleViewModel,
    onNavigateBack: () -> Unit
) {
    val history by vehicleViewModel.commandHistory.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Recent commands") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
                actions = {
                    if (history.isNotEmpty()) TextButton(onClick = { vehicleViewModel.clearCommandHistory() }) { Text("Clear") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (history.isEmpty()) {
                Text(
                    "No commands yet. Locks, climate starts and other commands you send from BlueDeck appear here.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(24.dp).semantics { heading() }
                )
            } else {
                LazyColumn(Modifier.widthIn(max = 560.dp).fillMaxHeight(), contentPadding = PaddingValues(bottom = 24.dp)) {
                    items(history) { entry ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 24.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Icon(
                                if (entry.successful) Icons.Filled.Check else Icons.Filled.ErrorOutline,
                                contentDescription = if (entry.successful) "Succeeded" else "Failed",
                                tint = if (entry.successful) MaterialTheme.colorScheme.onSurfaceVariant else ErrorRed,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val detail = listOf(entry.vehicleName, entry.detail).filter { it.isNotBlank() }.joinToString(" · ")
                                if (detail.isNotBlank()) {
                                    Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(
                                formatCommandTime(entry.timestampMillis),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

internal fun formatCommandTime(timestampMillis: Long): String =
    if (timestampMillis <= 0L) "—" else java.text.SimpleDateFormat("h:mm a", java.util.Locale.US).format(java.util.Date(timestampMillis))
